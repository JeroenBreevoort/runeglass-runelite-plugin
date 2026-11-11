package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.account.SessionManager;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigClient;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ProfileManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.util.Filepath;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class SyncRecoveryTest
{
	private static final String PROFILE = "fixture-profile";
	private static final String CONNECTION_ID = "pcn_" + "c".repeat(43);
	private static final String RAW_CREDENTIAL = "r".repeat(43);
	private static final PairingClient.Credentials CREDENTIALS = new PairingClient.Credentials(CONNECTION_ID, RAW_CREDENTIAL);
	private static final String BATCHES = "/runelite/v1/batches";
	private static final String ACCOUNT_MODE = "/runelite/v1/account-mode";

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private final Gson gson = new Gson();
	private final Queue<Runnable> clientThreadTasks = new ConcurrentLinkedQueue<>();
	private final Map<String, BlockingQueue<MockResponse>> responses = new ConcurrentHashMap<>();
	private final BlockingQueue<RecordedRequest> batchRequests = new LinkedBlockingQueue<>();
	private final BlockingQueue<RecordedRequest> accountModeRequests = new LinkedBlockingQueue<>();
	private final AtomicInteger accountModeReads = new AtomicInteger();
	private volatile String playerName = "Gim Dapha";
	private volatile int accountModeVarbit = 4;
	private volatile boolean syncEnabled = true;
	private volatile GameState gameState = GameState.LOGGED_IN;
	private MockWebServer server;
	private ScheduledExecutorService executor;
	private RuneGlassPlugin plugin;
	private RuneGlassPanel panel;
	private ConnectionStateStore store;
	private Path storage;

	@Before
	public void setUp() throws Exception
	{
		server = new MockWebServer();
		server.setDispatcher(new Dispatcher()
		{
			@Override
			public MockResponse dispatch(RecordedRequest request)
			{
				String path = request.getPath();
				if (BATCHES.equals(path))
				{
					JsonObject body = new JsonParser().parse(request.getBody().clone().readUtf8()).getAsJsonObject();
					batchRequests.add(request);
					MockResponse configured = queue(path).poll();
					if (configured != null)
					{
						return configured;
					}
					return json(200, "{\"protocolVersion\":1,\"status\":\"accepted\",\"acceptedSequence\":\""
						+ body.get("sequence").getAsString()
						+ "\",\"serverTime\":\"2026-11-03T10:00:01Z\",\"nextUploadAfterSeconds\":1}");
				}
				if (ACCOUNT_MODE.equals(path))
				{
					accountModeRequests.add(request);
					MockResponse configured = queue(path).poll();
					return configured != null ? configured : json(200, "{\"protocolVersion\":1,\"status\":\"accepted\","
						+ "\"serverTime\":\"2026-11-03T10:00:01Z\",\"nextUploadAfterSeconds\":300}");
				}
				return new MockResponse().setResponseCode(404);
			}
		});
		server.start();
		executor = Executors.newSingleThreadScheduledExecutor();
		storage = temporaryFolder.newFolder("plugin-data").toPath();
		Filepath directory = TestStorage.rooted(storage);
		store = new ConnectionStateStore(directory.joinSegment("profiles"), PROFILE, gson);
		assertTrue(store.save(CREDENTIALS, BigInteger.ONE));

		Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
			(proxy, method, args) -> "getName".equals(method.getName()) ? playerName : defaultValue(method.getReturnType()));
		Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
			(proxy, method, args) ->
			{
				switch (method.getName())
				{
					case "getGameState": return gameState;
					case "getLocalPlayer": return player;
					case "getWorldType": return EnumSet.noneOf(WorldType.class);
					case "getRevision": return 231;
					case "getSkillExperience": return 1_000;
					case "getRealSkillLevel":
					case "getBoostedSkillLevel": return 10;
					case "getVarbitValue":
						if ((Integer) args[0] == VarbitID.IRONMAN)
						{
							accountModeReads.incrementAndGet();
							return accountModeVarbit;
						}
						return 0;
					default: return defaultValue(method.getReturnType());
				}
			});
		RuneGlassConfig config = new RuneGlassConfig()
		{
			@Override public boolean syncEnabled() { return syncEnabled; }
		};
		Constructor<ConfigManager> constructor = ConfigManager.class.getDeclaredConstructor(String.class,
			ScheduledExecutorService.class, EventBus.class, Client.class, Gson.class,
			ConfigClient.class, ProfileManager.class, SessionManager.class);
		constructor.setAccessible(true);
		ConfigManager configManager = constructor.newInstance(null, executor, new EventBus(), client, gson, null, null, null);
		setField(configManager, "rsProfileKey", PROFILE);
		SwingUtilities.invokeAndWait(() -> panel = new RuneGlassPanel(() -> { }, () -> { }, () -> { }));

		OkHttpClient http = new OkHttpClient();
		plugin = new RuneGlassPlugin();
		setField(plugin, "client", client);
		setField(plugin, "config", config);
		setField(plugin, "configManager", configManager);
		setField(plugin, "executor", executor);
		setField(plugin, "gson", gson);
		setField(plugin, "httpClient", http);
		setField(plugin, "clientThread", new ClientThread()
		{
			@Override public void invokeLater(Runnable runnable) { clientThreadTasks.add(runnable); }
		});
		setField(plugin, "panel", panel);
		setField(plugin, "pairingClient", PairingClient.create(http, gson, executor));
		setField(plugin, "snapshotClient", new SnapshotClient(http, gson, executor, server.url("/"), Clock.systemUTC(), 1, () -> 0L));
		setField(plugin, "accountModeClient", new AccountModeClient(http, gson, executor, server.url("/"), Clock.systemUTC(), 1, () -> 0L));
		setField(plugin, "storageDirectory", directory);
		setField(plugin, "storageSettled", true);
		setField(plugin, "connectionStateStore", store);
		setField(plugin, "activeProfileKey", PROFILE);
		setField(plugin, "activeCredentials", CREDENTIALS);
		setField(plugin, "syncSessionId", UUID.randomUUID());
		((SkillsSyncSession) getField(plugin, "session")).start();
		((LoginBaselineGate) getField(plugin, "baselineGate")).arm();
	}

	@After
	public void tearDown() throws Exception
	{
		((SnapshotClient) getField(plugin, "snapshotClient")).cancel();
		AccountModeClient accountModeClient = (AccountModeClient) getField(plugin, "accountModeClient");
		if (accountModeClient != null)
		{
			accountModeClient.discard();
		}
		executor.shutdownNow();
		server.shutdown();
	}

	@Test
	public void bindingMismatchPausesWithTheCredentialAndRetrySyncsWithoutRePairing() throws Exception
	{
		respond(BATCHES, error(403, "binding_mismatch"));
		respond(ACCOUNT_MODE, json(404, "missing"));
		tick(2);
		RecordedRequest rejected = takeBatch();
		assertEquals("Bearer " + RAW_CREDENTIAL, rejected.getHeader("Authorization"));
		assertEquals("1", body(rejected).get("sequence").getAsString());
		pumpUntil(() -> getField(plugin, "pausedCredentials") != null);

		assertSame(CREDENTIALS, getField(plugin, "pausedCredentials"));
		assertNull(getField(plugin, "activeCredentials"));
		ConnectionStateStore.State retained = store.load().orElseThrow(AssertionError::new);
		assertTrue(CREDENTIALS.sameConnection(retained.getCredentials()));
		assertEquals(BigInteger.ONE, retained.getNextSequence());
		assertEquals(0, queueSize());
		assertPanel("Sync paused", "Retry sync", "Forget client");
		assertTrue(detail().contains("This connection is kept"));

		tick(5);
		requestManualSyncWhileAwaitingNothing();
		assertNull(batchRequests.poll(300, TimeUnit.MILLISECONDS));

		requestManualSync();
		RecordedRequest retried = takeBatch();
		assertEquals("Bearer " + RAW_CREDENTIAL, retried.getHeader("Authorization"));
		JsonObject retriedBody = body(retried);
		assertEquals("1", retriedBody.get("sequence").getAsString());
		assertEquals(CONNECTION_ID, retriedBody.get("connectionId").getAsString());
		assertEquals("manual_sync", retriedBody.getAsJsonArray("records").get(0).getAsJsonObject().get("reason").getAsString());
		pumpUntil(() -> BigInteger.valueOf(2).equals(store.load().get().getNextSequence()) && "SYNCED".equals(code()));
		assertNull(getField(plugin, "pausedCredentials"));
		assertSame(CREDENTIALS, getField(plugin, "activeCredentials"));
		assertPanel("Connected · up to date", "Sync now", "Forget client");
	}

	@Test
	public void unsupportedProfilePausesInsteadOfForgettingTheConnection() throws Exception
	{
		respond(BATCHES, error(422, "unsupported_profile"));
		tick(2);
		takeBatch();
		pumpUntil(() -> getField(plugin, "pausedCredentials") != null);
		assertTrue(store.load().isPresent());
		assertPanel("Sync paused", "Retry sync", "Forget client");
		assertTrue(detail().contains("standard-profile worlds only"));
	}

	@Test
	public void lateCallbacksFromCancelledTransportsCannotOverwriteThePauseOrTheRetry() throws Exception
	{
		respond(BATCHES, error(403, "binding_mismatch"));
		tick(2);
		takeBatch();
		long connectedEpoch = (Long) getField(plugin, "transportEpoch");
		pumpUntil(() -> getField(plugin, "pausedCredentials") != null);

		assertFalse(plugin.isCurrentTransport(connectedEpoch, CREDENTIALS));
		invoke("showTransportStatus", new Class<?>[]{long.class, PairingClient.Credentials.class, java.util.function.Consumer.class},
			connectedEpoch, CREDENTIALS, (java.util.function.Consumer<RuneGlassPanel>) current -> current.showSynced(Instant.now()));
		invoke("reconnectAfterSessionDrain", new Class<?>[]{long.class}, connectedEpoch);
		pump();
		assertSame(CREDENTIALS, getField(plugin, "pausedCredentials"));
		assertPanel("Sync paused", "Retry sync", "Forget client");

		requestManualSync();
		takeBatch();
		pumpUntil(() -> "SYNCED".equals(code()));
		assertTrue(plugin.handleSharedSemanticFailure(connectedEpoch, CREDENTIALS,
			SemanticSnapshotClient.Failure.BINDING_MISMATCH, "bird_houses"));
		pump();
		assertNull(getField(plugin, "pausedCredentials"));
		assertSame(CREDENTIALS, getField(plugin, "activeCredentials"));
		assertEquals("SYNCED", code());
	}

	@Test
	public void revokedCredentialsStillResetHardEvenWhilePaused() throws Exception
	{
		respond(BATCHES, error(403, "binding_mismatch"));
		tick(2);
		takeBatch();
		pumpUntil(() -> getField(plugin, "pausedCredentials") != null);

		invoke("handleSnapshotFailure", new Class<?>[]{PairingClient.Credentials.class, SnapshotClient.Failure.class},
			CREDENTIALS, SnapshotClient.Failure.INVALID_CONNECTION);
		pump();
		assertNull(getField(plugin, "pausedCredentials"));
		assertNull(getField(plugin, "activeCredentials"));
		assertFalse(store.load().isPresent());
		assertPanel("Sync stopped", "Sync now", "Generate code");
		assertTrue(detail().contains("no longer valid"));
	}

	@Test
	public void revokedCredentialDuringSyncResetsHard() throws Exception
	{
		respond(BATCHES, error(401, "invalid_connection_credential"));
		tick(2);
		takeBatch();
		pumpUntil(() -> getField(plugin, "activeCredentials") == null);
		assertNull(getField(plugin, "pausedCredentials"));
		assertFalse(store.load().isPresent());
		assertTrue(detail().contains("no longer valid"));
	}

	@Test
	public void forgettingAPausedClientDiscardsItsRetainedQueueAndCredential() throws Exception
	{
		respond(BATCHES, json(503, "{\"protocolVersion\":1,\"error\":\"temporarily_unavailable\"}").setHeader("Retry-After", "300"));
		tick(2);
		takeBatch();
		pumpUntil(() -> queueSize() == 1);
		long epoch = (Long) getField(plugin, "transportEpoch");
		assertTrue(plugin.handleSharedSemanticFailure(epoch, CREDENTIALS,
			SemanticSnapshotClient.Failure.BINDING_MISMATCH, "bird_houses"));
		assertSame(CREDENTIALS, getField(plugin, "pausedCredentials"));
		drainExecutor();
		assertEquals(1, queueSize());
		assertTrue(store.load().isPresent());

		invoke("stopPairing", new Class<?>[0]);
		drainExecutor();
		assertEquals(0, queueSize());
		assertFalse(store.load().isPresent());
		assertNull(getField(plugin, "pausedCredentials"));
		assertPanel("Ready to pair", "Sync now", "Generate code");
	}

	@Test
	public void turningSyncOffWhilePausedDiscardsRetainedState() throws Exception
	{
		respond(BATCHES, json(503, "{\"protocolVersion\":1,\"error\":\"temporarily_unavailable\"}").setHeader("Retry-After", "300"));
		tick(2);
		takeBatch();
		pumpUntil(() -> queueSize() == 1);
		long epoch = (Long) getField(plugin, "transportEpoch");
		plugin.handleSharedSemanticFailure(epoch, CREDENTIALS, SemanticSnapshotClient.Failure.UNSUPPORTED_PROFILE, "farming_patches");
		assertSame(CREDENTIALS, getField(plugin, "pausedCredentials"));

		syncEnabled = false;
		invoke("handleConfigChanged", new Class<?>[]{String.class}, "syncEnabled");
		drainExecutor();
		assertEquals(0, queueSize());
		assertFalse(store.load().isPresent());
		assertNull(getField(plugin, "pausedCredentials"));
		assertPanel("Sync is off", "Sync now", "Generate code");
	}

	@Test
	public void unreadableCharacterPausesInsteadOfForgettingTheConnection() throws Exception
	{
		playerName = "Bad Name";
		tick(2);
		pumpUntil(() -> getField(plugin, "pausedCredentials") != null);
		assertSame(SyncPause.CHARACTER_UNAVAILABLE, getField(plugin, "pauseReason"));
		assertTrue(store.load().isPresent());
		assertNull(batchRequests.poll(300, TimeUnit.MILLISECONDS));
		assertTrue(detail().contains("could not read the logged-in character"));
	}

	@Test
	public void accountModeIsReadFreshlyOnConnectChangeAndManualSync() throws Exception
	{
		tick(2);
		takeBatch();
		tick(1);
		JsonObject first = body(takeAccountMode());
		assertEquals("group_ironman", first.get("accountMode").getAsString());
		assertEquals("ironman", first.getAsJsonObject("character").get("accountType").getAsString());
		assertEquals("Gim Dapha", first.getAsJsonObject("character").get("displayName").getAsString());
		assertEquals(CONNECTION_ID, first.get("connectionId").getAsString());

		tick(3);
		assertNull(accountModeRequests.poll(300, TimeUnit.MILLISECONDS));

		accountModeVarbit = 6;
		tick(1);
		assertNull(accountModeRequests.poll(200, TimeUnit.MILLISECONDS));
		tick(1);
		JsonObject change = body(takeAccountMode());
		assertEquals("unranked_group_ironman", change.get("accountMode").getAsString());
		assertEquals("ironman", change.getAsJsonObject("character").get("accountType").getAsString());
		assertTrue(Instant.parse(change.get("observedAt").getAsString())
			.isAfter(Instant.parse(first.get("observedAt").getAsString())));

		accountModeVarbit = 5;
		tick(2);
		JsonObject hardcore = body(takeAccountMode());
		assertEquals("hardcore_group_ironman", hardcore.get("accountMode").getAsString());
		assertEquals("hardcore", hardcore.getAsJsonObject("character").get("accountType").getAsString());

		requestManualSync();
		JsonObject manual = body(takeAccountMode());
		assertEquals("hardcore_group_ironman", manual.get("accountMode").getAsString());
		assertFalse(manual.get("snapshotId").getAsString().equals(hardcore.get("snapshotId").getAsString()));
	}

	@Test
	public void unknownAccountModesAreReportedAsUnknownWithTheSafeLegacyProjection() throws Exception
	{
		accountModeVarbit = 11;
		tick(2);
		JsonObject baseline = body(takeBatch());
		assertEquals("regular", baseline.getAsJsonObject("character").get("accountType").getAsString());
		tick(1);
		JsonObject observation = body(takeAccountMode());
		assertEquals("unknown", observation.get("accountMode").getAsString());
		assertEquals("regular", observation.getAsJsonObject("character").get("accountType").getAsString());
	}

	@Test
	public void accountModeIsNeverReadForADifferentCharacterOrWithoutConsent() throws Exception
	{
		tick(2);
		takeBatch();
		tick(1);
		takeAccountMode();

		playerName = "Someone Else";
		int reads = accountModeReads.get();
		accountModeVarbit = 0;
		tick(3);
		requestManualSync();
		assertEquals(reads, accountModeReads.get());
		assertNull(accountModeRequests.poll(300, TimeUnit.MILLISECONDS));

		playerName = "gim_dapha";
		syncEnabled = false;
		tick(3);
		assertEquals(reads, accountModeReads.get());
		assertNull(accountModeRequests.poll(300, TimeUnit.MILLISECONDS));

		syncEnabled = true;
		tick(2);
		assertEquals("regular", body(takeAccountMode()).get("accountMode").getAsString());
	}

	@Test
	public void unavailableAccountModeEndpointLeavesSkillsSyncConnected() throws Exception
	{
		respond(ACCOUNT_MODE, json(404, "No matching routes found"));
		tick(2);
		takeBatch();
		tick(1);
		takeAccountMode();
		pumpUntil(() -> "SYNCED".equals(code()));
		AccountModeClient accountModeClient = (AccountModeClient) getField(plugin, "accountModeClient");
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
		while (accountModeClient.isConnected() && System.nanoTime() < deadline)
		{
			Thread.sleep(10);
		}
		assertFalse(accountModeClient.isConnected());

		requestManualSync();
		assertEquals("manual_sync", body(takeBatch()).getAsJsonArray("records").get(0).getAsJsonObject()
			.get("reason").getAsString());
		assertNull(accountModeRequests.poll(300, TimeUnit.MILLISECONDS));
		assertSame(CREDENTIALS, getField(plugin, "activeCredentials"));
		assertNull(getField(plugin, "pausedCredentials"));
		assertTrue(store.load().isPresent());
	}

	@Test
	public void queuedBatchesFromThePublishedPluginReplayByteForByte() throws Exception
	{
		String batchId = "2f5e8a37-3c1f-4a55-9b84-1c7b5e1f0d6a";
		SyncContext published = new SyncContext("eec7d765-0f2f-4f5d-840a-403835e63a0f", "Gim Dapha", "ironman",
			"standard", "1.2.0", "1.13.1", 231);
		long[] experience = new long[SkillCatalog.VECTOR_SIZE];
		int[] levels = new int[SkillCatalog.VECTOR_SIZE];
		for (int index = 1; index < SkillCatalog.VECTOR_SIZE; index++)
		{
			experience[index] = 1_000;
			experience[0] += 1_000;
			levels[index] = 10;
			levels[0] += 10;
		}
		String payload = gson.toJson(new SyncBatch(batchId, CONNECTION_ID, "1", Instant.parse("2026-11-03T09:00:00Z"),
			published, List.of(new SkillsSnapshot(Instant.now().minusSeconds(60), SnapshotReason.LOGOUT_FLUSH,
				experience, levels, levels.clone()))));
		DurableSnapshotQueue queue = new DurableSnapshotQueue(TestStorage.rooted(storage).joinSegment(CONNECTION_ID),
			gson, Clock.systemUTC());
		assertTrue(queue.enqueue(batchId, payload).wasAdded());
		assertTrue(store.save(CREDENTIALS, BigInteger.valueOf(2)));

		tick(2);
		assertEquals(payload, takeBatch().getBody().clone().readUtf8());
		JsonObject next = body(takeBatch());
		assertEquals("2", next.get("sequence").getAsString());
		assertEquals("ironman", next.getAsJsonObject("character").get("accountType").getAsString());
	}

	private void requestManualSyncWhileAwaitingNothing() throws Exception
	{
		gameState = GameState.LOGIN_SCREEN;
		requestManualSync();
		gameState = GameState.LOGGED_IN;
		assertSame(CREDENTIALS, getField(plugin, "pausedCredentials"));
	}

	private void requestManualSync() throws Exception
	{
		invoke("requestManualSync", new Class<?>[0]);
	}

	private void tick(int count) throws Exception
	{
		for (int index = 0; index < count; index++)
		{
			pump();
			plugin.onGameTick(null);
			pump();
		}
	}

	private void pump()
	{
		Runnable task;
		while ((task = clientThreadTasks.poll()) != null)
		{
			task.run();
		}
	}

	private void pumpUntil(ThrowingCondition condition) throws Exception
	{
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (System.nanoTime() < deadline)
		{
			pump();
			SwingUtilities.invokeAndWait(() -> { });
			if (condition.getAsBoolean())
			{
				return;
			}
			Thread.sleep(10);
		}
		throw new AssertionError("Condition was not reached");
	}

	private interface ThrowingCondition
	{
		boolean getAsBoolean() throws Exception;
	}

	private void drainExecutor() throws Exception
	{
		executor.submit(() -> { }).get(5, TimeUnit.SECONDS);
		pump();
		SwingUtilities.invokeAndWait(() -> { });
	}

	private int queueSize() throws Exception
	{
		Path file = storage.resolve(CONNECTION_ID).resolve(DurableSnapshotQueue.FILE_NAME);
		if (!Files.exists(file))
		{
			return 0;
		}
		String text = new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
		return new JsonParser().parse(text).getAsJsonObject().getAsJsonArray("entries").size();
	}

	private RecordedRequest takeBatch() throws Exception
	{
		RecordedRequest request = batchRequests.poll(5, TimeUnit.SECONDS);
		assertNotNull("Expected a skills batch", request);
		return request;
	}

	private RecordedRequest takeAccountMode() throws Exception
	{
		RecordedRequest request = accountModeRequests.poll(5, TimeUnit.SECONDS);
		assertNotNull("Expected an account mode observation", request);
		return request;
	}

	private void assertPanel(String status, String manualLabel, String actionLabel) throws Exception
	{
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals(status, ((JLabel) getField(panel, "statusLabel")).getText());
		assertEquals(manualLabel, ((JButton) getField(panel, "manualButton")).getText());
		assertEquals(actionLabel, ((JButton) getField(panel, "actionButton")).getText());
	}

	private String detail() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> { });
		return ((JTextArea) getField(panel, "detailText")).getText();
	}

	private String code() throws Exception
	{
		return ((JLabel) getField(panel, "codeLabel")).getText();
	}

	private void respond(String path, MockResponse response)
	{
		queue(path).add(response);
	}

	private BlockingQueue<MockResponse> queue(String path)
	{
		return responses.computeIfAbsent(path, ignored -> new LinkedBlockingQueue<>());
	}

	private Object invoke(String name, Class<?>[] types, Object... args) throws Exception
	{
		Method method = RuneGlassPlugin.class.getDeclaredMethod(name, types);
		method.setAccessible(true);
		return method.invoke(plugin, args);
	}

	private static JsonObject body(RecordedRequest request)
	{
		return new JsonParser().parse(request.getBody().clone().readUtf8()).getAsJsonObject();
	}

	private static MockResponse json(int code, String body)
	{
		return new MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body);
	}

	private static MockResponse error(int code, String error)
	{
		return json(code, "{\"protocolVersion\":1,\"error\":\"" + error + "\"}");
	}

	private static Object defaultValue(Class<?> type)
	{
		if (type == boolean.class) return false;
		if (type == int.class) return 0;
		if (type == long.class) return 0L;
		if (type == double.class) return 0d;
		if (type == float.class) return 0f;
		if (type == short.class) return (short) 0;
		if (type == byte.class) return (byte) 0;
		if (type == char.class) return (char) 0;
		return null;
	}

	private static void setField(Object target, String name, Object value) throws Exception
	{
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}

	private static Object getField(Object target, String name) throws Exception
	{
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(target);
	}
}
