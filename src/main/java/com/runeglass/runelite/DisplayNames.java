package com.runeglass.runelite;

import java.util.Locale;
import net.runelite.client.util.Text;

final class DisplayNames
{
	private DisplayNames()
	{
	}

	static String canonical(String displayName)
	{
		if (displayName == null)
		{
			return "";
		}
		return Text.toJagexName(displayName)
			.replaceAll(" {2,}", " ")
			.toLowerCase(Locale.ROOT);
	}

	static boolean equivalent(String left, String right)
	{
		String canonicalLeft = canonical(left);
		return !canonicalLeft.isEmpty() && canonicalLeft.equals(canonical(right));
	}
}
