package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class AccountModeClientTest
{
	private static final String RAW_CREDENTIAL = "rrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrr";
	private static final String CONNECTION_ID = "pcn_ccccccccccccccccccccccccccccccccccccccccccc";
	private static final String SESSION_ID = "0b54873e-c169-4de7-9bd0-abc879f84d2f";

	private final BlockingQueue<AccountModeObservation> accepted = new LinkedBlockingQueue<>();
	private final BlockingQueue<AccountModeClient.Drop> dropped = new LinkedBlockingQueue<>();
	private final BlockingQueue<AccountModeClient.Stop> stopped = new LinkedBlockingQueue<>();
	private final BlockingQueue<Boolean> invalidated = new LinkedBlockingQueue<>();
	private MockWebServer server;
	private ScheduledExecutorService executor;
	private AccountModeClient client;

	@Before
	public void setUp() throws IOException
	{
		server = new MockWebServer();
		server.start();
		executor = Executors.newSingleThreadScheduledExecutor();
		client = new AccountModeClient(
			new OkHttpClient(),
			new Gson(),
			executor,
			server.url("/"),
			Clock.systemUTC(),
			1,
			() -> 0L);
	}

	@After
	public void tearDown() throws IOException
	{
		client.discard();
		executor.shutdownNow();
		server.shutdown();
	}

	@Test
	public void sendsTheExactSemanticEnvelopeWithThePreciseModeAndLegacyProjection() throws Exception
	{
		assertPayload(AccountMode.GROUP_IRONMAN, "group_ironman", "ironman");
		assertPayload(AccountMode.HARDCORE_GROUP_IRONMAN, "hardcore_group_ironman", "hardcore");
		assertPayload(AccountMode.UNRANKED_GROUP_IRONMAN, "unranked_group_ironman", "ironman");
		assertPayload(AccountMode.UNKNOWN, "unknown", "regular");
		assertPayload(AccountMode.ULTIMATE, "ultimate", "ultimate");
	}

	@Test
	public void acceptsDuplicateAcknowledgementsForOlderObservations() throws Exception
	{
		connect();
		server.enqueue(ok("duplicate", 300));
		AccountModeObservation observation = observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST);
		assertTrue(client.publish(observation));
		assertNotNull(takeRequest());
		assertSame(observation, accepted.poll(3, TimeUnit.SECONDS));
		assertTrue(client.isConnected());
		assertNull(stopped.poll());
	}

	@Test
	public void unavailableEndpointStopsOnlyAccountModeReporting() throws Exception
	{
		connect();
		server.enqueue(new MockResponse().setResponseCode(404).setBody("No matching routes found"));
		assertTrue(client.publish(observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());

		assertSame(AccountModeClient.Stop.ENDPOINT_UNAVAILABLE, stopped.poll(3, TimeUnit.SECONDS));
		assertNull(invalidated.poll());
		assertFalse(client.isConnected());
		assertFalse(client.publish(observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.MANUAL)));
		assertNull(server.takeRequest(300, TimeUnit.MILLISECONDS));
	}

	@Test
	public void metadataValidationAndBindingErrorsStopOnlyAccountModeReporting() throws Exception
	{
		assertStop(error(400, "invalid_payload"), AccountModeClient.Stop.REJECTED);
		assertStop(error(422, "unsupported_protocol"), AccountModeClient.Stop.REJECTED);
		assertStop(error(413, "payload_too_large"), AccountModeClient.Stop.REJECTED);
		assertStop(error(403, "binding_mismatch"), AccountModeClient.Stop.BINDING_MISMATCH);
		assertStop(error(403, "scope_denied"), AccountModeClient.Stop.BINDING_MISMATCH);
		assertStop(error(422, "unsupported_profile"), AccountModeClient.Stop.UNSUPPORTED_PROFILE);
		assertStop(new MockResponse().setResponseCode(200).setBody("{\"protocolVersion\":1,\"status\":\"accepted\"}"),
			AccountModeClient.Stop.PROTOCOL_ERROR);
		assertStop(new MockResponse().setResponseCode(200).setBody("{\"protocolVersion\":1,\"status\":\"stored\","
			+ "\"serverTime\":\"2026-11-03T10:00:00Z\",\"nextUploadAfterSeconds\":300}"), AccountModeClient.Stop.PROTOCOL_ERROR);
		assertStop(new MockResponse().setResponseCode(401).setBody("<html>unauthorized</html>"),
			AccountModeClient.Stop.PROTOCOL_ERROR);
		assertNull(invalidated.poll());
	}

	@Test
	public void revokedCredentialIsReportedAsAnInvalidConnection() throws Exception
	{
		connect();
		server.enqueue(error(401, "invalid_connection_credential"));
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		assertNotNull(invalidated.poll(3, TimeUnit.SECONDS));
		assertNull(stopped.poll());
		assertFalse(client.isConnected());
	}

	@Test
	public void staleObservationConflictSettlesWithoutStopping() throws Exception
	{
		connect();
		server.enqueue(error(409, "stale_observation"));
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		assertNotNull(accepted.poll(3, TimeUnit.SECONDS));
		assertTrue(client.isConnected());
		assertNull(stopped.poll());
	}

	@Test
	public void temporaryFailuresRetryTheSameObservationAWithinBoundedNumberOfAttempts() throws Exception
	{
		connect();
		for (int attempt = 0; attempt < AccountModeClient.MAX_ATTEMPTS; attempt++)
		{
			server.enqueue(attempt % 2 == 0
				? new MockResponse().setResponseCode(503).setBody("{\"protocolVersion\":1,\"error\":\"temporarily_unavailable\"}")
				: new MockResponse().setResponseCode(429).setHeader("Retry-After", "1"));
		}
		AccountModeObservation observation = observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.FIRST);
		assertTrue(client.publish(observation));
		String firstBody = takeRequest().getBody().readUtf8();
		for (int attempt = 1; attempt < AccountModeClient.MAX_ATTEMPTS; attempt++)
		{
			RecordedRequest retry = server.takeRequest(10, TimeUnit.SECONDS);
			assertNotNull("Expected bounded retry " + attempt, retry);
			assertEquals(firstBody, retry.getBody().readUtf8());
		}
		assertSame(AccountModeClient.Drop.RETRIES_EXHAUSTED, dropped.poll(10, TimeUnit.SECONDS));
		assertNull(server.takeRequest(1_500, TimeUnit.MILLISECONDS));
		assertTrue(client.isConnected());
		assertNull(stopped.poll());

		server.enqueue(ok("accepted", 300));
		AccountModeObservation fresh = observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.HEARTBEAT);
		assertTrue(client.publish(fresh));
		JsonObject body = body(server.takeRequest(10, TimeUnit.SECONDS));
		assertEquals(fresh.getSnapshotId(), body.get("snapshotId").getAsString());
		assertSame(fresh, accepted.poll(3, TimeUnit.SECONDS));
	}

	@Test
	public void aFresherObservationReplacesAWaitingRetryInsteadOfReplayingIt() throws Exception
	{
		connect();
		server.enqueue(new MockResponse().setResponseCode(503).setHeader("Retry-After", "2"));
		server.enqueue(ok("accepted", 300));
		AccountModeObservation old = observation(AccountMode.HARDCORE_GROUP_IRONMAN, AccountModeObservation.Trigger.FIRST);
		assertTrue(client.publish(old));
		assertEquals(old.getSnapshotId(), body(takeRequest()).get("snapshotId").getAsString());
		waitForRetryToBeScheduled();

		AccountModeObservation fresh = observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.CHANGE);
		assertTrue(client.publish(fresh));
		assertSame(AccountModeClient.Drop.SUPERSEDED, dropped.poll(3, TimeUnit.SECONDS));
		JsonObject body = body(server.takeRequest(10, TimeUnit.SECONDS));
		assertEquals(fresh.getSnapshotId(), body.get("snapshotId").getAsString());
		assertEquals("group_ironman", body.get("accountMode").getAsString());
		assertSame(fresh, accepted.poll(3, TimeUnit.SECONDS));
		assertNull(server.takeRequest(500, TimeUnit.MILLISECONDS));
	}

	@Test
	public void staleObservationsAreDroppedInsteadOfSent() throws Exception
	{
		connect();
		AccountModeObservation stale = new AccountModeObservation(
			Instant.now().minus(AccountModeClient.MAX_OBSERVATION_AGE).minusSeconds(1),
			AccountMode.IRONMAN,
			AccountModeObservation.Trigger.MANUAL);
		assertTrue(client.publish(stale));
		assertSame(AccountModeClient.Drop.STALE, dropped.poll(3, TimeUnit.SECONDS));
		assertNull(server.takeRequest(300, TimeUnit.MILLISECONDS));
		assertTrue(client.isConnected());
	}

	@Test
	public void heartbeatsHonorTheServerCooldownButModeChangesDoNot() throws Exception
	{
		connect();
		server.enqueue(ok("accepted", 2));
		server.enqueue(ok("accepted", 2));
		server.enqueue(ok("accepted", 2));
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		assertNotNull(accepted.poll(3, TimeUnit.SECONDS));

		long heartbeatAt = System.nanoTime();
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.HEARTBEAT)));
		assertNull(server.takeRequest(700, TimeUnit.MILLISECONDS));
		assertNotNull(server.takeRequest(5, TimeUnit.SECONDS));
		assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - heartbeatAt) >= 1_500);
		assertNotNull(accepted.poll(3, TimeUnit.SECONDS));

		long changeAt = System.nanoTime();
		assertTrue(client.publish(observation(AccountMode.REGULAR, AccountModeObservation.Trigger.CHANGE)));
		RecordedRequest change = server.takeRequest(5, TimeUnit.SECONDS);
		assertNotNull(change);
		assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - changeAt) < 1_500);
		assertEquals("regular", body(change).get("accountMode").getAsString());
	}

	@Test
	public void discardCancelsAWaitingRetryAndSuppressesLateCallbacks() throws Exception
	{
		connect();
		server.enqueue(new MockResponse().setResponseCode(503).setHeader("Retry-After", "1"));
		server.enqueue(ok("accepted", 300));
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		waitForRetryToBeScheduled();
		client.discard();

		assertFalse(client.isConnected());
		assertFalse(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.MANUAL)));
		assertNull(server.takeRequest(2_500, TimeUnit.MILLISECONDS));
		assertNull(accepted.poll());
		assertNull(stopped.poll());
		assertNull(invalidated.poll());
	}

	@Test
	public void reconnectingStartsFreshWithoutReplayingThePreviousConnectionsObservation() throws Exception
	{
		connect();
		server.enqueue(new MockResponse().setResponseCode(503).setHeader("Retry-After", "1"));
		assertTrue(client.publish(observation(AccountMode.HARDCORE, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		waitForRetryToBeScheduled();

		PairingClient.Credentials next = new PairingClient.Credentials(
			"pcn_" + "d".repeat(43), "s".repeat(43));
		client.connect(next, context("Other Name"), listener());
		assertNull(server.takeRequest(2_000, TimeUnit.MILLISECONDS));
		server.enqueue(ok("accepted", 300));
		assertTrue(client.publish(observation(AccountMode.IRONMAN, AccountModeObservation.Trigger.FIRST)));
		RecordedRequest request = takeRequest();
		assertEquals("Bearer " + "s".repeat(43), request.getHeader("Authorization"));
		JsonObject body = body(request);
		assertEquals("pcn_" + "d".repeat(43), body.get("connectionId").getAsString());
		assertEquals("Other Name", body.getAsJsonObject("character").get("displayName").getAsString());
		assertEquals("ironman", body.get("accountMode").getAsString());
	}

	private void assertPayload(AccountMode mode, String wireMode, String legacyType) throws Exception
	{
		connect();
		server.enqueue(ok("accepted", 300));
		AccountModeObservation observation = observation(mode, AccountModeObservation.Trigger.FIRST);
		assertTrue(client.publish(observation));

		RecordedRequest request = takeRequest();
		assertEquals("POST", request.getMethod());
		assertEquals("/runelite/v1/account-mode", request.getPath());
		assertEquals("Bearer " + RAW_CREDENTIAL, request.getHeader("Authorization"));
		assertEquals("application/json", request.getHeader("Accept"));
		assertTrue(request.getHeader("Content-Type").startsWith("application/json"));
		String text = request.getBody().readUtf8();
		assertFalse(text.contains(RAW_CREDENTIAL));
		JsonObject body = new JsonParser().parse(text).getAsJsonObject();
		assertExactKeys(body, "protocolVersion", "snapshotId", "connectionId", "sessionId", "observedAt",
			"client", "character", "accountMode");
		assertEquals(1, body.get("protocolVersion").getAsInt());
		assertEquals(observation.getSnapshotId(), body.get("snapshotId").getAsString());
		assertEquals(CONNECTION_ID, body.get("connectionId").getAsString());
		assertEquals(SESSION_ID, body.get("sessionId").getAsString());
		assertEquals(observation.getObservedAt(), Instant.parse(body.get("observedAt").getAsString()));
		JsonObject clientMetadata = body.getAsJsonObject("client");
		assertExactKeys(clientMetadata, "pluginVersion", "runeliteVersion", "gameRevision");
		assertEquals("1.2.0", clientMetadata.get("pluginVersion").getAsString());
		assertEquals("1.13.3", clientMetadata.get("runeliteVersion").getAsString());
		assertEquals(231, clientMetadata.get("gameRevision").getAsInt());
		JsonObject character = body.getAsJsonObject("character");
		assertExactKeys(character, "displayName", "accountType", "profileType");
		assertEquals("Gim Dapha", character.get("displayName").getAsString());
		assertEquals(legacyType, character.get("accountType").getAsString());
		assertEquals("standard", character.get("profileType").getAsString());
		assertEquals(wireMode, body.get("accountMode").getAsString());
		assertSame(observation, accepted.poll(3, TimeUnit.SECONDS));
		client.discard();
	}

	private void assertStop(MockResponse response, AccountModeClient.Stop expected) throws Exception
	{
		connect();
		server.enqueue(response);
		assertTrue(client.publish(observation(AccountMode.GROUP_IRONMAN, AccountModeObservation.Trigger.FIRST)));
		assertNotNull(takeRequest());
		assertSame(expected, stopped.poll(3, TimeUnit.SECONDS));
		assertFalse(client.isConnected());
	}

	private void connect()
	{
		client.connect(new PairingClient.Credentials(CONNECTION_ID, RAW_CREDENTIAL), context("Gim Dapha"), listener());
	}

	private void waitForRetryToBeScheduled() throws Exception
	{
		java.lang.reflect.Field scheduled = AccountModeClient.class.getDeclaredField("scheduledDispatch");
		java.lang.reflect.Field active = AccountModeClient.class.getDeclaredField("activeCall");
		scheduled.setAccessible(true);
		active.setAccessible(true);
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
		while (System.nanoTime() < deadline)
		{
			if (scheduled.get(client) != null && active.get(client) == null)
			{
				return;
			}
			Thread.sleep(5);
		}
		throw new AssertionError("Retry was not scheduled");
	}

	private AccountModeClient.Listener listener()
	{
		return new AccountModeClient.Listener()
		{
			@Override
			public void onAccepted(AccountModeObservation observation, Instant serverTime)
			{
				accepted.add(observation);
			}

			@Override
			public void onDropped(AccountModeObservation observation, AccountModeClient.Drop reason)
			{
				dropped.add(reason);
			}

			@Override
			public void onStopped(AccountModeClient.Stop reason)
			{
				stopped.add(reason);
			}

			@Override
			public void onInvalidConnection()
			{
				invalidated.add(true);
			}
		};
	}

	private static SyncContext context(String displayName)
	{
		return new SyncContext(SESSION_ID, displayName, "regular", "standard", "1.2.0", "1.13.3", 231);
	}

	private static AccountModeObservation observation(AccountMode mode, AccountModeObservation.Trigger trigger)
	{
		return new AccountModeObservation(Instant.now(), mode, trigger);
	}

	private RecordedRequest takeRequest() throws Exception
	{
		RecordedRequest request = server.takeRequest(3, TimeUnit.SECONDS);
		assertNotNull("Expected an account mode request", request);
		return request;
	}

	private static JsonObject body(RecordedRequest request)
	{
		assertNotNull(request);
		return new JsonParser().parse(request.getBody().readUtf8()).getAsJsonObject();
	}

	private static MockResponse ok(String status, int nextUploadAfterSeconds)
	{
		return new MockResponse()
			.setResponseCode(200)
			.setHeader("Content-Type", "application/json")
			.setBody("{\"protocolVersion\":1,\"status\":\"" + status + "\","
				+ "\"serverTime\":\"2026-11-03T10:00:01Z\","
				+ "\"nextUploadAfterSeconds\":" + nextUploadAfterSeconds + "}");
	}

	private static MockResponse error(int code, String error)
	{
		return new MockResponse()
			.setResponseCode(code)
			.setHeader("Content-Type", "application/json")
			.setBody("{\"protocolVersion\":1,\"error\":\"" + error + "\"}");
	}

	private static void assertExactKeys(JsonObject body, String... keys)
	{
		assertEquals(keys.length, body.size());
		for (String key : keys)
		{
			assertTrue(key, body.has(key));
		}
	}
}
