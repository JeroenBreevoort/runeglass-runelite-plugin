package com.runeglass.runelite;

import net.runelite.client.config.ConfigManager;

final class SyncConsent
{
	static final String VERSION_KEY = "acceptedSyncConsentVersion";
	static final String VERSION = "3";

	private SyncConsent() {}

	static boolean requiresRenewal(boolean enabled, String acceptedVersion)
	{
		return enabled && !VERSION.equals(acceptedVersion);
	}

	static void requireCurrent(ConfigManager manager, boolean enabled)
	{
		if (requiresRenewal(enabled, manager.getConfiguration(RuneGlassConfig.GROUP, VERSION_KEY)))
		{
			manager.setConfiguration(RuneGlassConfig.GROUP, RuneGlassConfig.SYNC_ENABLED_KEY, false);
		}
	}

	static void acceptCurrent(ConfigManager manager)
	{
		manager.setConfiguration(RuneGlassConfig.GROUP, VERSION_KEY, VERSION);
	}
}
