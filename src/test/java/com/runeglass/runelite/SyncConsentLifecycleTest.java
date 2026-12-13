package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.account.SessionManager;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigClient;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.config.ProfileManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SyncConsentLifecycleTest
{
	@Rule public TemporaryFolder folder = new TemporaryFolder();
	private ScheduledExecutorService executor;
	private ConfigManager manager;
	private RuneGlassPlugin plugin;
	private RuneGlassConfig config;
	private EventBus eventBus;
	private int slayerReads;
	private int remaining = 10;
	private boolean streakChanges = true;
	private int block;
	private final BlockingQueue<Runnable> callbacks = new LinkedBlockingQueue<>();

	@Before
	public void setUp() throws Exception
	{
		executor = Executors.newSingleThreadScheduledExecutor();
		Constructor<ConfigManager> constructor = ConfigManager.class.getDeclaredConstructor(String.class,
			ScheduledExecutorService.class, EventBus.class, Client.class, Gson.class,
			ConfigClient.class, ProfileManager.class, SessionManager.class);
		constructor.setAccessible(true);
		eventBus = new EventBus();
		manager = constructor.newInstance(null, executor, eventBus, null, new Gson(), null, null, null);
		installProfile(1);
		config = manager.getConfig(RuneGlassConfig.class);
		plugin = new RuneGlassPlugin();
		set(plugin, "configManager", manager);
		set(plugin, "config", config);
		set(plugin, "consentProfileId", manager.getProfile().getId());
		set(plugin, "clientThread", new ClientThread()
		{
			@Override public void invokeLater(Runnable task) { }
		});
	}

	@After public void tearDown() { executor.shutdownNow(); }

	@Test
	public void enabledLegacyProfileIsDisabledBeforeCollectionCanStart()
	{
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		SyncConsent.requireCurrent(manager, config.syncEnabled());
		assertFalse(config.syncEnabled());
		assertNull(manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
	}

	@Test
	public void upgradingFromDiariesRequiresFreshSlayerConsent()
	{
		manager.setConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY, "3");
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		SyncConsent.requireCurrent(manager, config.syncEnabled());
		assertFalse(config.syncEnabled());
		assertEquals("3", manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		plugin.onConfigChanged(enabledEvent());
		assertEquals("5", manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
	}

	@Test
	public void slayerRequiresFreshConsentBeforeReadsAndCancelsRetryImmediately() throws Exception
	{
		try (MockWebServer server = new MockWebServer())
		{
			SemanticSnapshotClient<SlayerSnapshot> transport = setupSlayer(server);
			manager.setConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY, "4");
			connectSlayer();
			assertFalse(transport.isConnected());
			plugin.captureSlayer(true);
			assertEquals(0, slayerReads);
			SyncConsent.acceptCurrent(manager);
			connectSlayer();
			assertTrue(transport.isConnected());
			LoginBaselineGate gate = (LoginBaselineGate) DropHandlerFixture.getField(plugin, "baselineGate");
			gate.arm();
			plugin.captureSlayer(true);
			assertEquals(0, slayerReads);
			gate.cancel();
			server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "1"));
			plugin.captureSlayer(false);
			RecordedRequest request = server.takeRequest(3, TimeUnit.SECONDS);
			assertNotNull(request);
			assertEquals("POST", request.getMethod());
			assertEquals("/runelite/v1/slayer", request.getPath());
			assertEquals("Bearer " + "r".repeat(43), request.getHeader("Authorization"));
			assertTrue(slayerReads > 0);
			int before = slayerReads;
			eventBus.register(plugin);
			manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", false);
			assertFalse(transport.isConnected());
			plugin.captureSlayer(true);
			assertEquals(before, slayerReads);
			assertNull(server.takeRequest(1200, TimeUnit.MILLISECONDS));
		}
	}

	@Test
	public void slayerCompletionChatIsSubscribedWithLootTrackerOffAndStopsOnRevocation() throws Exception
	{
		try (MockWebServer server = new MockWebServer())
		{
			setupSlayer(server);
			streakChanges = false;
			assertFalse((Boolean) DropHandlerFixture.getField(plugin, "lootTrackerRunning"));
			plugin.advanceDropEvidence();
			assertFalse((Boolean) DropHandlerFixture.getField(plugin, "dropChatSubscribed"));
			SyncConsent.acceptCurrent(manager);
			connectSlayer();
			plugin.advanceDropEvidence();
			assertTrue((Boolean) DropHandlerFixture.getField(plugin, "dropChatSubscribed"));
			for (int i = 0; i < 2; i++)
			{
				server.enqueue(new MockResponse().setBody("{\"protocolVersion\":1,\"status\":\"accepted\","
					+ "\"serverTime\":\"2026-12-13T12:00:00Z\",\"nextUploadAfterSeconds\":1}"));
			}
			plugin.captureSlayer(false);
			assertNotNull(server.takeRequest(3, TimeUnit.SECONDS));
			callbacks.poll(3, TimeUnit.SECONDS).run();
			remaining = 0;
			VarbitChanged changed = new VarbitChanged();
			changed.setVarpId(VarPlayerID.SLAYER_COUNT);
			plugin.onVarbitChanged(changed);
			String message = "You've completed 1 task. Return to a Slayer master for another task.";
			eventBus.post(new ChatMessage(null, ChatMessageType.PUBLICCHAT, "", message, null, 0));
			plugin.captureSlayer(false);
			assertNull(server.takeRequest(100, TimeUnit.MILLISECONDS));
			eventBus.post(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", message, null, 0));
			plugin.captureSlayer(false);
			RecordedRequest completion = server.takeRequest(3, TimeUnit.SECONDS);
			assertNotNull(completion);
			JsonObject body = new Gson().fromJson(completion.getBody().readUtf8(), JsonObject.class);
			assertEquals(0, body.getAsJsonObject("slayer").getAsJsonObject("task").get("remaining").getAsInt());
			eventBus.register(plugin);
			manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", false);
			assertFalse((Boolean) DropHandlerFixture.getField(plugin, "dropChatSubscribed"));
		}
	}

	@Test
	public void logoutAndWorldHopDiscardTheSlayerSession() throws Exception
	{
		try (MockWebServer server = new MockWebServer())
		{
			SemanticSnapshotClient<SlayerSnapshot> transport = setupSlayer(server);
			SyncConsent.acceptCurrent(manager);
			for (GameState state : List.of(GameState.HOPPING, GameState.LOGIN_SCREEN))
			{
				((SkillsSyncSession) DropHandlerFixture.getField(plugin, "session")).start();
				connectSlayer();
				assertTrue(transport.isConnected());
				server.enqueue(new MockResponse().setResponseCode(503));
				plugin.captureSlayer(false);
				assertNotNull(server.takeRequest(3, TimeUnit.SECONDS));
				GameStateChanged event = new GameStateChanged();
				event.setGameState(state);
				plugin.onGameStateChanged(event);
				assertFalse(transport.isConnected());
				assertNull(server.takeRequest(1200, TimeUnit.MILLISECONDS));
			}
		}
	}

	@Test
	public void retryIsIdenticalAndLatestCompletionAndBlockSurviveUntilAcknowledged() throws Exception
	{
		try (MockWebServer server = new MockWebServer())
		{
			SemanticSnapshotClient<SlayerSnapshot> transport = setupSlayer(server);
			SyncConsent.acceptCurrent(manager);
			connectSlayer();
			server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "1"));
			for (int i = 0; i < 2; i++)
			{
				server.enqueue(new MockResponse().setBody("{\"protocolVersion\":1,\"status\":\"accepted\","
					+ "\"serverTime\":\"2026-12-13T12:00:00Z\",\"nextUploadAfterSeconds\":1}"));
			}
			plugin.captureSlayer(false);
			RecordedRequest first = server.takeRequest(3, TimeUnit.SECONDS);
			assertNotNull(first);
			WidgetLoaded opened = new WidgetLoaded();
			opened.setGroupId(InterfaceID.SLAYER_REWARDS);
			plugin.onWidgetLoaded(opened);
			plugin.onWidgetClosed(new WidgetClosed(InterfaceID.SLAYER_REWARDS, 0, true));
			block = 31;
			remaining = 0;
			VarbitChanged changed = new VarbitChanged();
			changed.setVarpId(VarPlayerID.SLAYER_COUNT);
			plugin.onVarbitChanged(changed);
			plugin.captureSlayer(false);
			RecordedRequest retry = server.takeRequest(3, TimeUnit.SECONDS);
			assertNotNull(retry);
			assertEquals(first.getBody().readUtf8(), retry.getBody().readUtf8());
			callbacks.poll(3, TimeUnit.SECONDS).run();
			plugin.captureSlayer(false);
			RecordedRequest latest = server.takeRequest(3, TimeUnit.SECONDS);
			assertNotNull(latest);
			JsonObject body = new Gson().fromJson(latest.getBody().readUtf8(), JsonObject.class);
			JsonObject slayer = body.getAsJsonObject("slayer");
			assertEquals(0, slayer.getAsJsonObject("task").get("remaining").getAsInt());
			assertEquals("Duradel: Hellhounds", slayer.getAsJsonArray("blocked").get(0).getAsString());
			callbacks.poll(3, TimeUnit.SECONDS).run();
			plugin.captureSlayer(false);
			assertEquals(3, server.getRequestCount());
			transport.discard();
		}
	}

	private void connectSlayer() throws Exception
	{
		Method method = RuneGlassPlugin.class.getDeclaredMethod("connectSlayerTransport",
			long.class, PairingClient.Credentials.class, SyncContext.class);
		method.setAccessible(true);
		method.invoke(plugin, 0L, DropHandlerFixture.getField(plugin, "activeCredentials"), SlayerCaptureTest.CONTEXT);
	}

	private SemanticSnapshotClient<SlayerSnapshot> setupSlayer(MockWebServer server) throws Exception
	{
		server.start();
		OkHttpClient http = new OkHttpClient();
		Clock clock = Clock.systemUTC();
		Gson gson = new Gson();
		SemanticSnapshotClient<SlayerSnapshot> transport = new SemanticSnapshotClient<>(http, gson, executor,
			server.url("/"), clock, 1, () -> 0L, SlayerSnapshot.PATH, SlayerSnapshot::payload, 16 * 1024);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		set(manager, "rsProfileKey", "fixture-profile");
		set(plugin, "activeProfileKey", "fixture-profile");
		set(plugin, "eventBus", eventBus);
		set(plugin, "slayerClient", transport);
		set(plugin, "pairingClient", new PairingClient(http, gson, executor, server.url("/"), clock));
		set(plugin, "snapshotClient", new SnapshotClient(http, gson, executor, server.url("/"), clock, 1, () -> 0L));
		set(plugin, "activeCredentials", new PairingClient.Credentials(SlayerCaptureTest.CONNECTION, "r".repeat(43)));
		set(plugin, "clientThread", new ClientThread()
		{
			@Override public void invokeLater(Runnable task) { callbacks.add(task); }
		});
		Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
			(proxy, method, args) -> { throw new AssertionError("No player details required"); });
		set(plugin, "client", Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
			(proxy, method, args) ->
			{
				switch (method.getName())
				{
					case "getGameState": return GameState.LOGGED_IN;
					case "getLocalPlayer": return player;
					case "getVarpValue":
						slayerReads++;
						if ((int) args[0] == VarPlayerID.SLAYER_COUNT) return remaining;
						if ((int) args[0] == VarPlayerID.SLAYER_TARGET) return 42;
						return 0;
					case "getVarbitValue":
						slayerReads++;
						if ((int) args[0] == VarbitID.SLAYER_TASKS_COMPLETED) return streakChanges && remaining == 0 ? 2 : 1;
						if ((int) args[0] == VarbitID.SLAYER_BLOCKED_DURADEL_1) return block;
						return 0;
					case "getDBRowsByValue": return List.of((int) args[3]);
					case "getDBTableField": return new Object[]{(int) args[0] == 42 ? "Abyssal Demons" : "Hellhounds"};
					default: throw new AssertionError("Unexpected read " + method);
				}
			}));
		((SkillsSyncSession) DropHandlerFixture.getField(plugin, "session")).start();
		return transport;
	}

	@Test
	public void manualEnableAcceptsCurrentWarningAndSurvivesRestart()
	{
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		plugin.onConfigChanged(enabledEvent());
		assertEquals(SyncConsent.VERSION, manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
		SyncConsent.requireCurrent(manager, config.syncEnabled());
		assertTrue(config.syncEnabled());
	}

	@Test
	public void refreshingTheSameProfileObjectPreservesManualConsentThroughEventBus() throws Exception
	{
		ConfigProfile previous = manager.getProfile();
		replaceProfile(1);
		assertNotSame(previous, manager.getProfile());
		assertEquals(previous.getId(), manager.getProfile().getId());
		ConsentEvents events = new ConsentEvents();
		eventBus.register(events);
		eventBus.register(plugin);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		assertTrue(config.syncEnabled());
		assertEquals(SyncConsent.VERSION, manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
		assertEquals(1, events.enabled);
		assertEquals(0, events.disabled);
		assertEquals(1, events.accepted);
		SyncConsent.requireCurrent(manager, config.syncEnabled());
		assertTrue(config.syncEnabled());
	}

	@Test
	public void switchingToAnotherEnabledProfileDisablesItThroughNestedEventBusEvents() throws Exception
	{
		installProfile(2);
		ConsentEvents events = new ConsentEvents();
		eventBus.register(events);
		eventBus.register(plugin);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		assertFalse(config.syncEnabled());
		assertNull(manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
		assertEquals(1, events.enabled);
		assertEquals(1, events.disabled);
		assertEquals(0, events.accepted);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		assertTrue(config.syncEnabled());
		assertEquals(SyncConsent.VERSION, manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
	}

	@Test
	public void configurationProfileSwitchMustNotLookLikeManualConsent() throws Exception
	{
		installProfile(2);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		plugin.onConfigChanged(enabledEvent());
		assertFalse(config.syncEnabled());
		assertNull(manager.getConfiguration(RuneGlassConfig.GROUP, SyncConsent.VERSION_KEY));
	}

	@Test
	public void sameValueProfileSwitchStillRequiresRenewal() throws Exception
	{
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		SyncConsent.acceptCurrent(manager);
		installProfile(2);
		manager.setConfiguration(RuneGlassConfig.GROUP, "syncEnabled", true);
		plugin.onProfileChanged(new ProfileChanged());
		assertFalse(config.syncEnabled());
	}

	private ConfigChanged enabledEvent()
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(RuneGlassConfig.GROUP);
		event.setKey("syncEnabled");
		event.setOldValue("false");
		event.setNewValue("true");
		return event;
	}

	private void installProfile(long id) throws Exception
	{
		Class<?> dataClass = Class.forName("net.runelite.client.config.ConfigData");
		Constructor<?> data = dataClass.getDeclaredConstructor(File.class);
		data.setAccessible(true);
		set(manager, "configProfile", data.newInstance(folder.newFile("profile-" + id + ".properties")));
		replaceProfile(id);
	}

	private void replaceProfile(long id) throws Exception
	{
		Constructor<ConfigProfile> profile = ConfigProfile.class.getDeclaredConstructor(long.class);
		profile.setAccessible(true);
		set(manager, "profile", profile.newInstance(id));
	}

	public static final class ConsentEvents
	{
		private int enabled;
		private int disabled;
		private int accepted;

		@Subscribe
		public void onConfigChanged(ConfigChanged event)
		{
			if (!RuneGlassConfig.GROUP.equals(event.getGroup())) return;
			if ("syncEnabled".equals(event.getKey()))
			{
				if ("true".equals(event.getNewValue())) enabled++;
				if ("false".equals(event.getNewValue())) disabled++;
			}
			if (SyncConsent.VERSION_KEY.equals(event.getKey())) accepted++;
		}
	}

	private static void set(Object target, String name, Object value) throws Exception
	{
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}
}
