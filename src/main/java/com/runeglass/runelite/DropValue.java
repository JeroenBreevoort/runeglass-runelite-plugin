package com.runeglass.runelite;

final class DropValue
{
	static final long MAX_SAFE = 9_007_199_254_740_991L;

	private DropValue() { }

	static long stack(long price, int quantity)
	{
		if (price < 0 || quantity <= 0 || price > MAX_SAFE / quantity)
			throw new IllegalArgumentException("Reward value overflow");
		return price * quantity;
	}

	static long add(long total, long stack)
	{
		if (total < 0 || total > MAX_SAFE || stack < 0 || stack > MAX_SAFE - total)
			throw new IllegalArgumentException("Reward value overflow");
		return total + stack;
	}
}
