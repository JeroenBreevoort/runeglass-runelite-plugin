package com.runeglass.runelite;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(RuneGlassConfig.GROUP)
public interface RuneGlassConfig extends Config
{
	String GROUP = "runeglass-sync";
	String SYNC_ENABLED_KEY = "syncEnabled";
	String THIRD_PARTY_WARNING = "Sends character name/type, skills/XP, bird house and farming timers,\n"
		+ "quests, diaries/facts, Slayer progress, bank items, 3D appearance,\n"
		+ "valuable drops, kill counts, collection-log evidence, versions and IP address\n"
		+ "to RuneGlass, a third-party service\n"
		+ "not controlled or verified by RuneLite developers.";

	@ConfigItem(
		keyName = SYNC_ENABLED_KEY,
		name = "Enable RuneGlass sync",
		description = "Share this character's name/type, skills and XP, bird house and farming timers, quest states and quest points, "
			+ "achievement diary progress and six unlock facts (Bones to Peaches, museum Kudos, Nightmare Zone points, all quests completed, Fairytale II stage and Elemental Workshop access), bank item IDs, names, quantities and item details, 3D appearance, and valuable drops with RuneGlass. "
			+ "Slayer includes task monster, master, assigned area and counts, completion, streak, points, blocks, extensions and task unlocks, boss/partner task flags and XP bonus. "
			+ "Bank contents sync only after opening the bank in game; no inventory, seed vault or potion storage is included. "
			+ "Drops are Loot Tracker rewards with an item stack worth at least "
			+ "50,000 GP or a curated notable reward, with their kill count, raid mode, collection-log evidence and notification "
			+ "settings; Loot Tracker must be enabled. No raw varbits, game messages, location history, other players or screenshots are sent. "
			+ "Turning this off stops all uploads and discards unsent data; delete stored data in RuneGlass settings.",
		warning = THIRD_PARTY_WARNING
	)
	default boolean syncEnabled()
	{
		return false;
	}
}
