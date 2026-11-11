package com.runeglass.runelite;

import net.runelite.client.util.Text;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DisplayNamesTest
{
	@Test
	public void separatorsAndCaseMatchRuneLiteJagexNameEquivalence()
	{
		String[] spellings = {"Gim Dapha", "gim_dapha", "GIM-DAPHA", "Gim Dapha", "gIm_DaPhA"};
		for (String left : spellings)
		{
			for (String right : spellings)
			{
				assertTrue(left + " ~ " + right, DisplayNames.equivalent(left, right));
			}
		}
		assertTrue(DisplayNames.equivalent("Lynx Titan", "Lynx-Titan"));
		assertTrue(DisplayNames.equivalent("Lynx_Titan", "lynx titan"));
		assertTrue(DisplayNames.equivalent(" Foo Bar ", "foo-bar"));
	}

	@Test
	public void canonicalFormIsTheLowercasedRuneLiteJagexName()
	{
		for (String name : new String[]{"Gim Dapha", "Foo-Bar", "a_b_c", "Iron Man 7", "Zezima"})
		{
			assertEquals(Text.toJagexName(name).toLowerCase(java.util.Locale.ROOT), DisplayNames.canonical(name));
		}
		assertEquals("foo bar", DisplayNames.canonical("Foo-_Bar"));
	}

	@Test
	public void differentOrMissingNamesAreNeverEquivalent()
	{
		assertFalse(DisplayNames.equivalent("Gim Dapha", "Gim Daphb"));
		assertFalse(DisplayNames.equivalent("Foo Bar", "FooBar"));
		assertFalse(DisplayNames.equivalent("Foo Bar", "Foo Bar 2"));
		assertFalse(DisplayNames.equivalent(null, null));
		assertFalse(DisplayNames.equivalent("", ""));
		assertFalse(DisplayNames.equivalent("   ", "_"));
		assertFalse(DisplayNames.equivalent(null, "Foo"));
	}
}
