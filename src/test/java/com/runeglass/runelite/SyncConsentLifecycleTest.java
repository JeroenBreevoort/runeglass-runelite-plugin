package com.runeglass.runelite;

import com.google.gson.Gson;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import net.runelite.api.Client;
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
