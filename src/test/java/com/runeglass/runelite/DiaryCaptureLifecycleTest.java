package com.runeglass.runelite;

import com.google.gson.Gson;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DiaryCaptureLifecycleTest
{
	private static final Instant NOW = Instant.parse("2026-10-07T12:00:00Z");
	private MockWebServer server;
	private ScheduledExecutorService executor;
	private SemanticSnapshotClient<DiarySnapshot> transport;
	private RuneGlassPlugin plugin;
	private boolean masterEnabled;
	private CountDownLatch retryScheduled;
	private int reads;
	private GameState gameState = GameState.LOGGED_IN;

	@Before
	public void setUp() throws Exception
	{
		server = new MockWebServer();
		server.start();
		executor = Executors.newSingleThreadScheduledExecutor();
		OkHttpClient http = new OkHttpClient();
		Gson gson = new Gson();
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		transport = new SemanticSnapshotClient<>(http, gson, executor, server.url("/"), clock, 1, () -> 0L,
			"runelite/v1/diaries", (context, connectionId, snapshot) -> snapshot.toPayload(context, connectionId));
		plugin = new RuneGlassPlugin();
		masterEnabled = true;
		RuneGlassConfig config = (RuneGlassConfig) Proxy.newProxyInstance(RuneGlassConfig.class.getClassLoader(), new Class<?>[]{RuneGlassConfig.class}, (proxy, method, args) ->
		{
			if ("syncEnabled".equals(method.getName())) return masterEnabled;
			throw new AssertionError("Unexpected config read " + method.getName());
		});
		setField("config", config);
		setField("diaryClient", transport);
		setField("pairingClient", new PairingClient(http, gson, executor, server.url("/"), clock));
		setField("snapshotClient", new SnapshotClient(http, gson, executor, server.url("/"), clock, 1, () -> 0L));
		retryScheduled = new CountDownLatch(1);
		transport.connect(new PairingClient.Credentials("pcn_" + "c".repeat(43), "r".repeat(43)),
			new SyncContext("0b54873e-c169-4de7-9bd0-abc879f84d2f", "Fixture", "regular", "standard", "1.2.0", "1.13.1", 231),
			new SemanticSnapshotClient.Listener()
			{
				@Override public void onAccepted(Instant serverTime) {}
				@Override public void onRetryScheduled() { retryScheduled.countDown(); }
				@Override public void onFailure(SemanticSnapshotClient.Failure failure) {}
			});
	}

	@After
	public void tearDown() throws Exception
	{
		transport.discard();
		executor.shutdownNow();
		server.shutdown();
	}

	@Test
	public void masterOffDiscardsAnAlreadyQueuedRetry() throws Exception
	{
		queueRetry();
		masterEnabled = false;
		invoke("handleConfigChanged", String.class, RuneGlassConfig.SYNC_ENABLED_KEY);
		assertDiscarded();
	}

	@Test
	public void profileSwitchDiscardsAnAlreadyQueuedRetry() throws Exception
	{
		queueRetry();
		invoke("finishSession", SnapshotReason.class, SnapshotReason.PROFILE_SWITCH);
		assertDiscarded();
	}

	@Test
	public void captureHonorsConsentLoginSessionAndBaselineBeforeReadingVariables() throws Exception
	{
		Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
			(proxy, method, args) -> { throw new AssertionError("Other player data must not be read"); });
		Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class}, (proxy, method, args) ->
		{
			switch (method.getName())
			{
				case "runScript": return null;
				case "getIntStack": return new int[]{1};
				case "getGameState": return gameState;
				case "getLocalPlayer": return player;
				case "getVarpValue":
				case "getVarbitValue": reads++; return 0;
				default: throw new AssertionError("Unexpected client read " + method.getName());
			}
		});
		setField("client", client);
		setField("activeCredentials", new PairingClient.Credentials("pcn_" + "c".repeat(43), "r".repeat(43)));
		SkillsSyncSession session = (SkillsSyncSession) getField("session");
		session.start();
		masterEnabled = false;
		invoke("captureDiaries", boolean.class, true);
		masterEnabled = true;
		gameState = GameState.LOGIN_SCREEN;
		invoke("captureDiaries", boolean.class, true);
		gameState = GameState.LOGGED_IN;
		session.cancel();
		invoke("captureDiaries", boolean.class, true);
		session.start();
		LoginBaselineGate gate = (LoginBaselineGate) getField("baselineGate");
		gate.arm();
		invoke("captureDiaries", boolean.class, true);
		assertEquals(0, reads);
		assertNull(server.takeRequest(100, TimeUnit.MILLISECONDS));
		gate.cancel();
		server.enqueue(new MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
			.setBody("{\"protocolVersion\":1,\"status\":\"accepted\",\"serverTime\":\"2026-10-07T12:00:00Z\",\"nextUploadAfterSeconds\":1}"));
		invoke("captureDiaries", boolean.class, true);
		okhttp3.mockwebserver.RecordedRequest request = server.takeRequest(3, TimeUnit.SECONDS);
		assertNotNull(request);
		assertEquals("/runelite/v1/diaries", request.getPath());
		String body = request.getBody().readUtf8();
		assertTrue(body.contains("\"consentVersion\":2"));
		assertTrue(body.contains("\"id\":\"ardougne_easy\""));
		assertTrue(reads > 0);
	}

	@Test
	public void profileBecomingReadyRestartsThePreviouslyUnboundSession() throws Exception
	{
		assertFalse(plugin.needsProfileRestart(null));
		assertTrue(plugin.needsProfileRestart("ready-profile"));
		setField("activeProfileKey", "ready-profile");
		assertFalse(plugin.needsProfileRestart("ready-profile"));
		assertTrue(plugin.needsProfileRestart("other-profile"));
		assertTrue(plugin.needsProfileRestart(null));
	}

	private void queueRetry() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "1"));
		assertTrue(transport.publish(snapshot()));
		assertTrue(server.takeRequest(3, TimeUnit.SECONDS) != null);
		assertTrue(retryScheduled.await(3, TimeUnit.SECONDS));
		DiarySnapshotReducer reducer = (DiarySnapshotReducer) getField("diaryReducer");
		assertTrue(reducer.observe(NOW, java.util.List.of(Map.of("id", "ardougne_easy", "completedCount", 0, "taskCoverage", "complete", "completedTaskIds", java.util.List.of()))).isPresent());
		assertFalse(reducer.observe(NOW, java.util.List.of(Map.of("id", "ardougne_easy", "completedCount", 0, "taskCoverage", "complete", "completedTaskIds", java.util.List.of()))).isPresent());
	}

	private void assertDiscarded() throws Exception
	{
		assertFalse(transport.publish(snapshot()));
		assertNull(server.takeRequest(1200, TimeUnit.MILLISECONDS));
		DiarySnapshotReducer reducer = (DiarySnapshotReducer) getField("diaryReducer");
		assertTrue(reducer.observe(NOW, java.util.List.of(Map.of("id", "ardougne_easy", "completedCount", 0, "taskCoverage", "complete", "completedTaskIds", java.util.List.of()))).isPresent());
	}

	private DiarySnapshot snapshot()
	{
		return new DiarySnapshot(NOW, java.util.List.of(Map.of("id", "ardougne_easy", "completedCount", 0, "taskCoverage", "complete", "completedTaskIds", java.util.List.of())));
	}

	private void invoke(String name, Class<?> type, Object argument) throws Exception
	{
		Method method = RuneGlassPlugin.class.getDeclaredMethod(name, type);
		method.setAccessible(true);
		method.invoke(plugin, argument);
	}

	private void setField(String name, Object value) throws Exception
	{
		Field field = RuneGlassPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}

	private Object getField(String name) throws Exception
	{
		Field field = RuneGlassPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(plugin);
	}
}
