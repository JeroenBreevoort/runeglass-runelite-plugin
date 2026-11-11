package com.runeglass.runelite;

import java.util.EnumSet;
import net.runelite.api.WorldType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

public class SyncContextTest
{
	@Test
	public void projectsEveryRuneLiteAccountModeOntoTheFourV1CharacterTypes()
	{
		assertEquals("regular", SyncContext.accountType(0));
		assertEquals("ironman", SyncContext.accountType(1));
		assertEquals("ultimate", SyncContext.accountType(2));
		assertEquals("hardcore", SyncContext.accountType(3));
		assertEquals("ironman", SyncContext.accountType(4));
		assertEquals("hardcore", SyncContext.accountType(5));
		assertEquals("ironman", SyncContext.accountType(6));
	}

	@Test
	public void unknownAccountModesUseTheTransportOnlyRegularProjectionWithoutThrowing()
	{
		for (int value : new int[]{-1, 7, 8, 255, Integer.MAX_VALUE, Integer.MIN_VALUE})
		{
			assertEquals("regular", SyncContext.accountType(value));
		}
	}

	@Test
	public void legacyAccountTypeOverrideKeepsEveryOtherBindingField()
	{
		SyncContext context = new SyncContext(
			"0b54873e-c169-4de7-9bd0-abc879f84d2f", "Gim Dapha", "regular", "standard", "1.2.0", "1.13.3", 231);
		SyncContext projected = context.withLegacyAccountType("hardcore");

		assertNotSame(context, projected);
		assertEquals("regular", context.getAccountType());
		assertEquals("hardcore", projected.getAccountType());
		assertEquals(context.getSessionId(), projected.getSessionId());
		assertEquals(context.getDisplayName(), projected.getDisplayName());
		assertEquals(context.getProfileType(), projected.getProfileType());
		assertEquals(context.getPluginVersion(), projected.getPluginVersion());
		assertEquals(context.getRuneLiteVersion(), projected.getRuneLiteVersion());
		assertEquals(context.getGameRevision(), projected.getGameRevision());
	}

	@Test
	public void keepsStandardLeagueAndDeadmanProfilesSeparate()
	{
		assertEquals("standard", SyncContext.profileType(EnumSet.of(WorldType.MEMBERS)));
		assertEquals("league", SyncContext.profileType(EnumSet.of(WorldType.SEASONAL)));
		assertEquals("deadman", SyncContext.profileType(EnumSet.of(WorldType.DEADMAN)));
	}
}
