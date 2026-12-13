package com.runeglass.runelite;

import org.junit.Test;
import static org.junit.Assert.*;

public class SyncConsentTest
{
	@Test
	public void upgradesWithEnabledSyncRequireAReviewedNewWarning()
	{
		assertTrue(SyncConsent.requiresRenewal(true, null));
		assertTrue(SyncConsent.requiresRenewal(true, "1"));
		assertTrue(SyncConsent.requiresRenewal(true, "2"));
		assertTrue(SyncConsent.requiresRenewal(true, "3"));
		assertTrue(SyncConsent.requiresRenewal(true, "4"));
		assertTrue(SyncConsent.requiresRenewal(true, "invalid"));
	}

	@Test
	public void acceptingCurrentVersionPersistsAcrossPluginRestarts()
	{
		assertFalse(SyncConsent.requiresRenewal(true, SyncConsent.VERSION));
	}

	@Test
	public void freshInstallAndAlreadyDisabledSyncRemainOff()
	{
		assertFalse(SyncConsent.requiresRenewal(false, null));
		assertFalse(SyncConsent.requiresRenewal(false, "1"));
		assertFalse(SyncConsent.requiresRenewal(false, SyncConsent.VERSION));
	}
}
