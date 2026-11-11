package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class AccountModeClient
{
	static final String PATH = "runelite/v1/account-mode";
	static final int MAX_ATTEMPTS = 4;
	static final Duration MAX_OBSERVATION_AGE = Duration.ofMinutes(6);

	private static final int MAX_RESPONSE_CHARACTERS = 8 * 1_024;
	private static final int MAX_RETRY_AFTER_SECONDS = 300;
	private static final int MAX_NEXT_UPLOAD_SECONDS = 3_600;
	private static final int STALE_OBSERVATION_COOLDOWN_SECONDS = 5;
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

	enum Stop
	{
		ENDPOINT_UNAVAILABLE,
		BINDING_MISMATCH,
		UNSUPPORTED_PROFILE,
		REJECTED,
		PROTOCOL_ERROR
	}

	enum Drop
	{
		STALE,
		RETRIES_EXHAUSTED,
		SUPERSEDED
	}

	interface Listener
	{
		void onAccepted(AccountModeObservation observation, Instant serverTime);

		void onDropped(AccountModeObservation observation, Drop reason);

		void onStopped(Stop reason);

		void onInvalidConnection();
	}

	private final Object lock = new Object();
	private final OkHttpClient httpClient;
	private final Gson gson;
	private final ScheduledExecutorService executor;
	private final HttpUrl baseUrl;
	private final Clock clock;
	private final int baseRetrySeconds;
	private final LongSupplier retryJitterMillis;

	private long generation;
	private PairingClient.Credentials credentials;
	private SyncContext context;
	private Listener listener;
	private AccountModeObservation pending;
	private InFlight inFlight;
	private Call activeCall;
	private ScheduledFuture<?> scheduledDispatch;
	private Instant nextUploadAt = Instant.EPOCH;
	private Instant retryNotBefore = Instant.EPOCH;
	private int failureStreak;

	static AccountModeClient create(OkHttpClient httpClient, Gson gson, ScheduledExecutorService executor)
	{
		return new AccountModeClient(
			httpClient,
			gson,
			executor,
			Objects.requireNonNull(HttpUrl.parse(PairingClient.BASE_URL), "RuneGlass base URL"),
			Clock.systemUTC(),
			5,
			() -> java.util.concurrent.ThreadLocalRandom.current().nextLong(1_001));
	}

	AccountModeClient(
		OkHttpClient httpClient,
		Gson gson,
		ScheduledExecutorService executor,
		HttpUrl baseUrl,
		Clock clock,
		int baseRetrySeconds,
		LongSupplier retryJitterMillis)
	{
		this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
		this.gson = Objects.requireNonNull(gson, "gson");
		this.executor = Objects.requireNonNull(executor, "executor");
		this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl");
		this.clock = Objects.requireNonNull(clock, "clock");
		if (baseRetrySeconds <= 0 || baseRetrySeconds > MAX_RETRY_AFTER_SECONDS)
		{
			throw new IllegalArgumentException("Invalid base retry interval");
		}
		this.baseRetrySeconds = baseRetrySeconds;
		this.retryJitterMillis = Objects.requireNonNull(retryJitterMillis, "retryJitterMillis");
	}

	static Map<String, Object> payload(SyncContext context, String connectionId, AccountModeObservation observation)
	{
		return SemanticSnapshotPayload.create(
			context.withLegacyAccountType(observation.getMode().legacyAccountType()),
			connectionId,
			observation.getSnapshotId(),
			observation.getObservedAt().toString(),
			"accountMode",
			observation.getMode().wireValue());
	}

	void connect(PairingClient.Credentials nextCredentials, SyncContext nextContext, Listener nextListener)
	{
		synchronized (lock)
		{
			generation++;
			resetLocked();
			credentials = Objects.requireNonNull(nextCredentials, "credentials");
			context = Objects.requireNonNull(nextContext, "context");
			listener = Objects.requireNonNull(nextListener, "listener");
		}
	}

	boolean isConnected()
	{
		synchronized (lock)
		{
			return connectedLocked();
		}
	}

	boolean publish(AccountModeObservation observation)
	{
		Objects.requireNonNull(observation, "observation");
		final Listener currentListener;
		final AccountModeObservation superseded;
		synchronized (lock)
		{
			if (!connectedLocked())
			{
				return false;
			}
			if (inFlight != null && activeCall == null)
			{
				superseded = inFlight.observation;
				inFlight = null;
				cancelScheduledLocked();
			}
			else
			{
				superseded = pending;
			}
			pending = observation;
			if (observation.isUrgent() && inFlight == null)
			{
				cancelScheduledLocked();
			}
			currentListener = listener;
		}
		if (superseded != null)
		{
			currentListener.onDropped(superseded, Drop.SUPERSEDED);
		}
		dispatchAsync();
		return true;
	}

	void discard()
	{
		synchronized (lock)
		{
			generation++;
			resetLocked();
		}
	}

	private boolean connectedLocked()
	{
		return credentials != null && context != null && listener != null;
	}

	private void dispatch()
	{
		final long requestGeneration;
		final Listener currentListener;
		AccountModeObservation dropped = null;
		boolean scheduleFailed = false;
		Call call = null;
		synchronized (lock)
		{
			if (!connectedLocked() || activeCall != null || scheduledDispatch != null)
			{
				return;
			}
			Instant now = clock.instant();
			currentListener = listener;
			requestGeneration = generation;
			if (inFlight == null && pending != null)
			{
				Instant notBefore = retryNotBefore;
				if (!pending.isUrgent() && nextUploadAt.isAfter(notBefore))
				{
					notBefore = nextUploadAt;
				}
				long waitMillis = notBefore.toEpochMilli() - now.toEpochMilli();
				if (waitMillis > 0)
				{
					if (scheduleLocked(requestGeneration, waitMillis))
					{
						return;
					}
					scheduleFailed = true;
				}
				else
				{
					AccountModeObservation next = pending;
					pending = null;
					if (stale(next, now))
					{
						dropped = next;
					}
					else
					{
						inFlight = new InFlight(next, gson.toJson(payload(context, credentials.getConnectionId(), next)));
					}
				}
			}
			if (!scheduleFailed && inFlight != null)
			{
				if (stale(inFlight.observation, now))
				{
					dropped = inFlight.observation;
					inFlight = null;
				}
				else
				{
					inFlight.attempts++;
					call = httpClient.newCall(request(inFlight.body, credentials.getRawCredential()));
					activeCall = call;
				}
			}
		}
		if (scheduleFailed)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
			return;
		}
		if (dropped != null)
		{
			currentListener.onDropped(dropped, Drop.STALE);
		}
		if (call == null)
		{
			return;
		}

		try
		{
			call.enqueue(new Callback()
			{
				@Override
				public void onFailure(Call ignored, IOException exception)
				{
					retry(requestGeneration, null);
				}

				@Override
				public void onResponse(Call ignored, Response response)
				{
					try (Response closedResponse = response)
					{
						handleResponse(requestGeneration, closedResponse);
					}
					catch (IOException | RuntimeException exception)
					{
						stop(requestGeneration, Stop.PROTOCOL_ERROR);
					}
				}
			});
		}
		catch (RuntimeException exception)
		{
			retry(requestGeneration, null);
		}
	}

	private void handleResponse(long requestGeneration, Response response) throws IOException
	{
		int code = response.code();
		if (code == 200)
		{
			handleAccepted(requestGeneration, response);
			return;
		}
		if (code == 429 || code == 500 || code == 502 || code == 503 || code == 504)
		{
			retry(requestGeneration, retryAfterSeconds(response));
			return;
		}
		if (code == 404 || code == 405 || code == 501)
		{
			stop(requestGeneration, Stop.ENDPOINT_UNAVAILABLE);
			return;
		}

		JsonObject body = ProtocolJson.readObject(response, MAX_RESPONSE_CHARACTERS);
		if (!ProtocolJson.hasExactKeys(body, "protocolVersion", "error")
			|| ProtocolJson.intValue(body, "protocolVersion") != 1)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
			return;
		}
		String error = ProtocolJson.stringValue(body, "error");
		if (code == 401 && "invalid_connection_credential".equals(error))
		{
			invalidate(requestGeneration);
		}
		else if (code == 403 && ("binding_mismatch".equals(error) || "scope_denied".equals(error)))
		{
			stop(requestGeneration, Stop.BINDING_MISMATCH);
		}
		else if (code == 422 && "unsupported_profile".equals(error))
		{
			stop(requestGeneration, Stop.UNSUPPORTED_PROFILE);
		}
		else if (code == 409 && "stale_observation".equals(error))
		{
			settle(requestGeneration, clock.instant(), STALE_OBSERVATION_COOLDOWN_SECONDS);
		}
		else if (code == 400 || code == 413 || code == 422)
		{
			stop(requestGeneration, Stop.REJECTED);
		}
		else
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
		}
	}

	private void handleAccepted(long requestGeneration, Response response) throws IOException
	{
		JsonObject body = ProtocolJson.readObject(response, MAX_RESPONSE_CHARACTERS);
		if (!ProtocolJson.hasExactKeys(body, "protocolVersion", "status", "serverTime", "nextUploadAfterSeconds")
			|| ProtocolJson.intValue(body, "protocolVersion") != 1)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
			return;
		}
		String status = ProtocolJson.stringValue(body, "status");
		int nextUploadAfterSeconds = ProtocolJson.intValue(body, "nextUploadAfterSeconds");
		final Instant serverTime;
		try
		{
			serverTime = Instant.parse(ProtocolJson.stringValue(body, "serverTime"));
		}
		catch (DateTimeParseException exception)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
			return;
		}
		if (!("accepted".equals(status) || "duplicate".equals(status))
			|| nextUploadAfterSeconds <= 0
			|| nextUploadAfterSeconds > MAX_NEXT_UPLOAD_SECONDS)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
			return;
		}
		settle(requestGeneration, serverTime, nextUploadAfterSeconds);
	}

	private void settle(long requestGeneration, Instant serverTime, int nextUploadAfterSeconds)
	{
		final Listener currentListener;
		final AccountModeObservation settled;
		synchronized (lock)
		{
			if (requestGeneration != generation || inFlight == null)
			{
				return;
			}
			settled = inFlight.observation;
			activeCall = null;
			inFlight = null;
			failureStreak = 0;
			retryNotBefore = Instant.EPOCH;
			nextUploadAt = clock.instant().plusSeconds(nextUploadAfterSeconds);
			currentListener = listener;
		}
		currentListener.onAccepted(settled, serverTime);
		dispatchAsync();
	}

	private void retry(long requestGeneration, Integer serverDelaySeconds)
	{
		final Listener currentListener;
		AccountModeObservation dropped = null;
		Drop dropReason = null;
		boolean scheduled = true;
		synchronized (lock)
		{
			if (requestGeneration != generation || inFlight == null)
			{
				return;
			}
			activeCall = null;
			failureStreak++;
			int exponent = Math.min(failureStreak - 1, 6);
			int delaySeconds = Math.min(MAX_RETRY_AFTER_SECONDS, baseRetrySeconds * (1 << exponent));
			if (serverDelaySeconds != null)
			{
				delaySeconds = Math.max(delaySeconds, serverDelaySeconds);
			}
			long jitterMillis = Math.max(0L, Math.min(1_000L, retryJitterMillis.getAsLong()));
			long delayMillis = TimeUnit.SECONDS.toMillis(delaySeconds) + jitterMillis;
			retryNotBefore = clock.instant().plusMillis(delayMillis);
			if (pending != null)
			{
				dropped = inFlight.observation;
				dropReason = Drop.SUPERSEDED;
				inFlight = null;
			}
			else if (inFlight.attempts >= MAX_ATTEMPTS
				|| stale(inFlight.observation, retryNotBefore))
			{
				dropped = inFlight.observation;
				dropReason = inFlight.attempts >= MAX_ATTEMPTS ? Drop.RETRIES_EXHAUSTED : Drop.STALE;
				inFlight = null;
			}
			if (inFlight != null || pending != null)
			{
				scheduled = scheduleLocked(requestGeneration, delayMillis);
			}
			currentListener = listener;
		}
		if (dropped != null)
		{
			currentListener.onDropped(dropped, dropReason);
		}
		if (!scheduled)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
		}
	}

	private void stop(long requestGeneration, Stop reason)
	{
		final Listener currentListener;
		synchronized (lock)
		{
			if (requestGeneration != generation)
			{
				return;
			}
			currentListener = listener;
			stopLocked();
		}
		if (currentListener != null)
		{
			currentListener.onStopped(reason);
		}
	}

	private void invalidate(long requestGeneration)
	{
		final Listener currentListener;
		synchronized (lock)
		{
			if (requestGeneration != generation)
			{
				return;
			}
			currentListener = listener;
			stopLocked();
		}
		if (currentListener != null)
		{
			currentListener.onInvalidConnection();
		}
	}

	private void stopLocked()
	{
		generation++;
		resetLocked();
	}

	private boolean scheduleLocked(long requestGeneration, long delayMillis)
	{
		try
		{
			scheduledDispatch = executor.schedule(() ->
			{
				synchronized (lock)
				{
					if (requestGeneration != generation)
					{
						return;
					}
					scheduledDispatch = null;
				}
				dispatch();
			}, Math.max(0L, delayMillis), TimeUnit.MILLISECONDS);
			return true;
		}
		catch (RuntimeException exception)
		{
			scheduledDispatch = null;
			return false;
		}
	}

	private void dispatchAsync()
	{
		final long requestGeneration;
		synchronized (lock)
		{
			requestGeneration = generation;
		}
		try
		{
			executor.execute(() ->
			{
				synchronized (lock)
				{
					if (requestGeneration != generation)
					{
						return;
					}
				}
				dispatch();
			});
		}
		catch (RuntimeException exception)
		{
			stop(requestGeneration, Stop.PROTOCOL_ERROR);
		}
	}

	private Request request(String body, String rawCredential)
	{
		HttpUrl url = Objects.requireNonNull(baseUrl.resolve(PATH), "RuneGlass account mode route");
		return new Request.Builder()
			.url(url)
			.header("Accept", "application/json")
			.header("Authorization", "Bearer " + rawCredential)
			.post(RequestBody.create(JSON, body))
			.build();
	}

	private static boolean stale(AccountModeObservation observation, Instant now)
	{
		return Duration.between(observation.getObservedAt(), now).compareTo(MAX_OBSERVATION_AGE) > 0;
	}

	private static Integer retryAfterSeconds(Response response)
	{
		String header = response.header("Retry-After");
		if (header == null || !header.matches("^[1-9][0-9]{0,2}$"))
		{
			return null;
		}
		int value = Integer.parseInt(header);
		return value <= MAX_RETRY_AFTER_SECONDS ? value : null;
	}

	private void cancelScheduledLocked()
	{
		if (scheduledDispatch != null)
		{
			scheduledDispatch.cancel(false);
			scheduledDispatch = null;
		}
	}

	private void resetLocked()
	{
		if (activeCall != null)
		{
			activeCall.cancel();
		}
		cancelScheduledLocked();
		credentials = null;
		context = null;
		listener = null;
		pending = null;
		inFlight = null;
		activeCall = null;
		nextUploadAt = Instant.EPOCH;
		retryNotBefore = Instant.EPOCH;
		failureStreak = 0;
	}

	private static final class InFlight
	{
		private final AccountModeObservation observation;
		private final String body;
		private int attempts;

		private InFlight(AccountModeObservation observation, String body)
		{
			this.observation = observation;
			this.body = body;
		}
	}
}
