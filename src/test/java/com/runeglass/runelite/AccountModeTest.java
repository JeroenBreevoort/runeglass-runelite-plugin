package com.runeglass.runelite;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class AccountModeTest
{
	private static final Set<String> LEGACY_TYPES = new HashSet<>(Arrays.asList("regular", "ironman", "hardcore", "ultimate"));

	@Test
	public void mapsEveryDocumentedRuneLiteAccountModeVarbitToAPreciseMode()
	{
		assertSame(AccountMode.REGULAR, AccountMode.fromVarbit(0));
		assertSame(AccountMode.IRONMAN, AccountMode.fromVarbit(1));
		assertSame(AccountMode.ULTIMATE, AccountMode.fromVarbit(2));
		assertSame(AccountMode.HARDCORE, AccountMode.fromVarbit(3));
		assertSame(AccountMode.GROUP_IRONMAN, AccountMode.fromVarbit(4));
		assertSame(AccountMode.HARDCORE_GROUP_IRONMAN, AccountMode.fromVarbit(5));
		assertSame(AccountMode.UNRANKED_GROUP_IRONMAN, AccountMode.fromVarbit(6));
	}

	@Test
	public void undocumentedVarbitValuesBecomeUnknownWithoutThrowing()
	{
		for (int value : new int[]{-1, 7, 8, 64, Integer.MAX_VALUE, Integer.MIN_VALUE})
		{
			assertSame(AccountMode.UNKNOWN, AccountMode.fromVarbit(value));
		}
	}

	@Test
	public void wireValuesAreTheExactBoundedSnakeCaseContractStrings()
	{
		assertEquals("regular", AccountMode.REGULAR.wireValue());
		assertEquals("ironman", AccountMode.IRONMAN.wireValue());
		assertEquals("ultimate", AccountMode.ULTIMATE.wireValue());
		assertEquals("hardcore", AccountMode.HARDCORE.wireValue());
		assertEquals("group_ironman", AccountMode.GROUP_IRONMAN.wireValue());
		assertEquals("hardcore_group_ironman", AccountMode.HARDCORE_GROUP_IRONMAN.wireValue());
		assertEquals("unranked_group_ironman", AccountMode.UNRANKED_GROUP_IRONMAN.wireValue());
		assertEquals("unknown", AccountMode.UNKNOWN.wireValue());
		Set<String> wireValues = new HashSet<>();
		for (AccountMode mode : AccountMode.values())
		{
			assertTrue(mode.wireValue(), mode.wireValue().matches("^[a-z][a-z0-9_]{0,63}$"));
			assertTrue(wireValues.add(mode.wireValue()));
		}
		assertEquals(8, wireValues.size());
	}

	@Test
	public void legacyProjectionKeepsTheExistingFourValueV1Mapping()
	{
		assertEquals("regular", AccountMode.REGULAR.legacyAccountType());
		assertEquals("ironman", AccountMode.IRONMAN.legacyAccountType());
		assertEquals("ultimate", AccountMode.ULTIMATE.legacyAccountType());
		assertEquals("hardcore", AccountMode.HARDCORE.legacyAccountType());
		assertEquals("ironman", AccountMode.GROUP_IRONMAN.legacyAccountType());
		assertEquals("hardcore", AccountMode.HARDCORE_GROUP_IRONMAN.legacyAccountType());
		assertEquals("ironman", AccountMode.UNRANKED_GROUP_IRONMAN.legacyAccountType());
		assertEquals("regular", AccountMode.UNKNOWN.legacyAccountType());
		for (AccountMode mode : AccountMode.values())
		{
			assertTrue(mode.name(), LEGACY_TYPES.contains(mode.legacyAccountType()));
		}
	}
}
