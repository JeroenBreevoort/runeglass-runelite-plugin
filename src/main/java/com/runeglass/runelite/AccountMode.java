package com.runeglass.runelite;

enum AccountMode
{
	REGULAR("regular", "regular"),
	IRONMAN("ironman", "ironman"),
	ULTIMATE("ultimate", "ultimate"),
	HARDCORE("hardcore", "hardcore"),
	GROUP_IRONMAN("group_ironman", "ironman"),
	HARDCORE_GROUP_IRONMAN("hardcore_group_ironman", "hardcore"),
	UNRANKED_GROUP_IRONMAN("unranked_group_ironman", "ironman"),
	UNKNOWN("unknown", "regular");

	private final String wireValue;
	private final String legacyAccountType;

	AccountMode(String wireValue, String legacyAccountType)
	{
		this.wireValue = wireValue;
		this.legacyAccountType = legacyAccountType;
	}

	String wireValue()
	{
		return wireValue;
	}

	String legacyAccountType()
	{
		return legacyAccountType;
	}

	static AccountMode fromVarbit(int value)
	{
		switch (value)
		{
			case 0:
				return REGULAR;
			case 1:
				return IRONMAN;
			case 2:
				return ULTIMATE;
			case 3:
				return HARDCORE;
			case 4:
				return GROUP_IRONMAN;
			case 5:
				return HARDCORE_GROUP_IRONMAN;
			case 6:
				return UNRANKED_GROUP_IRONMAN;
			default:
				return UNKNOWN;
		}
	}
}
