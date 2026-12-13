package com.runeglass.runelite;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.gameval.DBTableID.SlayerArea;
import net.runelite.api.gameval.DBTableID.SlayerTask;
import net.runelite.api.gameval.DBTableID.SlayerTaskSublist;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;
import static java.util.Map.entry;

final class SlayerSnapshotReader
{
	private static final int BOSS_TASK = 98;
	private static final int KRYSTILIA = 7;
	private static final int MORTIMER = 10;
	private static final Pattern LABEL = Pattern.compile("[\\p{L}\\d '’(),.!?&/:-]+");
	private static final int[] BLOCK_MASTERS = {1, 2, 3, 4, 8, 6, 5, KRYSTILIA};
	private static final Map<Integer, String> EXTENSIONS = Map.ofEntries(
		entry(VarbitID.SLAYER_LONGER_ABERRANTSPECTRES, "Aberrant Spectres"),
		entry(VarbitID.SLAYER_LONGER_ABYSSALDEMONS, "Abyssal Demons"),
		entry(VarbitID.SLAYER_LONGER_ANKOU, "Ankou"),
		entry(VarbitID.SLAYER_LONGER_AQUANITES, "Aquanites"),
		entry(VarbitID.SLAYER_LONGER_ARAXYTES, "Araxytes"),
		entry(VarbitID.SLAYER_LONGER_AVIANSIES, "Aviansies"),
		entry(VarbitID.SLAYER_LONGER_BASILISK, "Basilisks"),
		entry(VarbitID.SLAYER_LONGER_BLACKDEMONS, "Black Demons"),
		entry(VarbitID.SLAYER_LONGER_BLACKDRAGONS, "Black Dragons"),
		entry(VarbitID.SLAYER_LONGER_BLOODVELD, "Bloodveld"),
		entry(VarbitID.SLAYER_LONGER_CAVEHORRORS, "Cave Horrors"),
		entry(VarbitID.SLAYER_LONGER_CAVEKRAKEN, "Cave Kraken"),
		entry(VarbitID.SLAYER_LONGER_CUSTODIANS, "Custodian Stalkers"),
		entry(VarbitID.SLAYER_LONGER_DARKBEASTS, "Dark Beasts"),
		entry(VarbitID.SLAYER_LONGER_DUSTDEVILS, "Dust Devils"),
		entry(VarbitID.SLAYER_LONGER_FOSSILWYVERNS, "Fossil Island Wyverns"),
		entry(VarbitID.SLAYER_UNLOCK_LONGER_FROST_DRAGONS, "Frost Dragons"),
		entry(VarbitID.SLAYER_LONGER_GARGOYLES, "Gargoyles"),
		entry(VarbitID.SLAYER_LONGER_GREATERDEMONS, "Greater Demons"),
		entry(VarbitID.SLAYER_UNLOCK_LONGER_GRYPHON, "Gryphons"),
		entry(VarbitID.SLAYER_LONGER_METALDRAGONS, "Metal Dragons"),
		entry(VarbitID.SLAYER_LONGER_NECHRYAEL, "Nechryael"),
		entry(VarbitID.SLAYER_LONGER_REVENANTS, "Revenants"),
		entry(VarbitID.SLAYER_LONGER_SCABARITES, "Scabarites"),
		entry(VarbitID.SLAYER_LONGER_SKELETALWYVERNS, "Skeletal Wyverns"),
		entry(VarbitID.SLAYER_LONGER_SPIRITUALGWD, "Spiritual Creatures"),
		entry(VarbitID.SLAYER_LONGER_SUQAH, "Suqahs"),
		entry(VarbitID.SLAYER_LONGER_VAMPYRES, "Vampyres"),
		entry(VarbitID.SLAYER_LONGER_WYRMS, "Wyrms"));
	private static final Map<Integer, String> TASK_UNLOCKS = Map.ofEntries(
		entry(VarbitID.SLAYER_UNLOCK_AQUANITES, "Aquanites"),
		entry(VarbitID.SLAYER_UNLOCK_AVIANSIES, "Aviansies"),
		entry(VarbitID.SLAYER_UNLOCK_BASILISK, "Basilisks"),
		entry(VarbitID.SLAYER_UNLOCK_BOSSES, "Bosses"),
		entry(VarbitID.SLAYER_UNLOCK_GRYPHONS, "Gryphons"),
		entry(VarbitID.SLAYER_UNLOCK_LIZARDMEN, "Lizardmen"),
		entry(VarbitID.SLAYER_UNLOCK_REDDRAGONS, "Red Dragons"),
		entry(VarbitID.SLAYER_UNLOCK_TZHAAR, "TzHaar"),
		entry(VarbitID.SLAYER_UNLOCK_VAMPYRES, "Vampyres"),
		entry(VarbitID.SLAYER_UNLOCK_WARPED_CREATURES, "Warped Creatures"));

	private Integer missingTarget;
	private int missingBoss;
	private int missingArea;
	private Instant nextLookup = Instant.EPOCH;

	static int streak(Client client, int master)
	{
		if (master == KRYSTILIA) return client.getVarbitValue(VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED);
		if (master == MORTIMER) return client.getVarpValue(VarPlayerID.SLAYER_MORTIMER_TASKS_COMPLETED);
		return client.getVarbitValue(VarbitID.SLAYER_TASKS_COMPLETED);
	}

	void resetMissingTarget()
	{
		missingTarget = null;
		nextLookup = Instant.EPOCH;
	}

	SlayerSnapshot.Task task(Client client, int master, int remaining, SlayerSnapshot.Task previous, Instant now)
	{
		Map<String, Object> assignment = new LinkedHashMap<>();
		int target = client.getVarpValue(VarPlayerID.SLAYER_TARGET);
		int boss = target == BOSS_TASK ? client.getVarbitValue(VarbitID.SLAYER_TARGET_BOSSID) : 0;
		boolean sameMiss = missingTarget != null && target == missingTarget && boss == missingBoss;
		boolean skipLookup = sameMiss && now.isBefore(nextLookup);
		String monster = skipLookup ? null : monsterName(client, target, boss);
		if (monster == null)
		{
			if (!sameMiss)
			{
				missingTarget = target;
				missingBoss = boss;
				nextLookup = Instant.EPOCH;
				return null;
			}
			if (!skipLookup) nextLookup = now.plusSeconds(120);
			monster = "Unknown task";
		}
		else
		{
			resetMissingTarget();
		}
		if (target == BOSS_TASK) assignment.put("boss", true);
		assignment.put("monster", monster);
		String masterName = masterName(client, master);
		if (masterName != null) assignment.put("master", masterName);
		if (client.getVarbitValue(VarbitID.SLAYER_TASK_IS_PARTNER) == 1) assignment.put("partner", true);
		int areaId = client.getVarpValue(VarPlayerID.SLAYER_AREA);
		if (areaId > 0 && (!skipLookup || areaId != missingArea))
		{
			String area = areaName(client, areaId);
			if (area != null) assignment.put("area", area);
		}
		else if (areaId > 0 && previous != null && previous.assignment.containsKey("area"))
		{
			assignment.put("area", previous.assignment.get("area"));
		}
		missingArea = areaId;
		int original = client.getVarpValue(VarPlayerID.SLAYER_COUNT_ORIGINAL);
		int modifier = client.getVarbitValue(VarbitID.SLAYER_MODIFIER_ID);
		if (original > 0 && modifier == 2)
		{
			int delta = client.getVarbitValue(VarbitID.SLAYER_MODIFIER_VALUE);
			original += client.getVarbitValue(VarbitID.SLAYER_MODIFIER_NEGATIVE) == 1 ? -delta : delta;
		}
		if (master == MORTIMER && modifier == 5 && client.getVarbitValue(VarbitID.SLAYER_MODIFIER_NEGATIVE) == 0)
		{
			int bonus = client.getVarbitValue(VarbitID.SLAYER_MODIFIER_VALUE);
			if (bonus > 0 && bonus <= 100) assignment.put("xpBonusPercent", bonus);
		}
		if (original < remaining || original > 65_535)
		{
			assignment.put("assignedEstimated", true);
			original = previous != null && remaining <= previous.remaining && assignment.equals(previous.assignment)
				? previous.assigned : remaining;
		}
		return new SlayerSnapshot.Task(assignment, remaining, original);
	}

	private static String monsterName(Client client, int target, int boss)
	{
		try
		{
			if (target != BOSS_TASK) return taskName(client, target);
			if (boss <= 0) return null;
			List<Integer> rows = client.getDBRowsByValue(SlayerTaskSublist.ID, SlayerTaskSublist.COL_TASK_SUBTABLE_ID, 0, boss);
			if (rows.isEmpty()) return null;
			Object[] link = client.getDBTableField(rows.get(0), SlayerTaskSublist.COL_TASK, 0);
			if (link == null || link.length == 0 || !(link[0] instanceof Integer)) return null;
			return name(client, (Integer) link[0], SlayerTask.COL_NAME_UPPERCASE);
		}
		catch (RuntimeException unavailable)
		{
			return null;
		}
	}

	private static String areaName(Client client, int areaId)
	{
		try
		{
			List<Integer> rows = client.getDBRowsByValue(SlayerArea.ID, SlayerArea.COL_AREA_ID, 0, areaId);
			return rows.isEmpty() ? null : name(client, rows.get(0), SlayerArea.COL_AREA_NAME_IN_HELPER);
		}
		catch (RuntimeException unavailable)
		{
			return null;
		}
	}

	private static String masterName(Client client, int master)
	{
		switch (master)
		{
			case 1: return client.getVarbitValue(VarbitID.WGS_HERO_PART_1_VIS) != 0 ? "Aya" : "Turael";
			case 2: return client.getVarbitValue(VarbitID.WGS_HERO_PART_1_VIS) == 1 ? "Achtryn" : "Mazchna";
			case 3: return "Vannaka";
			case 4: return "Chaeldar";
			case 5: return client.getVarbitValue(VarbitID.WGS_HERO_PART_1_VIS) != 0 ? "Kuradal" : "Duradel";
			case 6: return client.getVarbitValue(VarbitID.MM2_SLAYER_MASTER) == 1 ? "Steve" : "Nieve";
			case KRYSTILIA: return "Krystilia";
			case 8: return "Konar";
			case 9: return "Spria";
			case MORTIMER: return "Mortimer";
			default: return null;
		}
	}

	private static String taskName(Client client, int id)
	{
		if (id <= 0) return null;
		List<Integer> rows = client.getDBRowsByValue(SlayerTask.ID, SlayerTask.COL_ID, 0, id);
		return rows.isEmpty() ? null : name(client, rows.get(0), SlayerTask.COL_NAME_UPPERCASE);
	}

	private static String name(Client client, int row, int column)
	{
		Object[] values = client.getDBTableField(row, column, 0);
		if (values == null || values.length == 0 || !(values[0] instanceof String)) return null;
		String name = Text.removeTags((String) values[0]).replace('\u00a0', ' ').trim();
		return name.length() <= 80 && !name.contains("  ") && LABEL.matcher(name).matches()
			&& name.codePoints().anyMatch(Character::isLetter) ? name : null;
	}

	static boolean isRewardBit(int bit)
	{
		return bit >= VarbitID.SLAYER_BLOCKED_TURAEL_1 && bit <= VarbitID.SLAYER_BLOCKED_KRYSTILIA_DIARY
			|| bit == VarbitID.SLAYER_BLOCKED_MORTIMER_1 || bit == VarbitID.SLAYER_BLOCKED_MORTIMER_2
			|| bit == VarbitID.SLAYER_UNLOCK_FOSSILWYVERNBLOCK || bit == VarbitID.SLAYER_UNLOCK_WILDY_EXTRATASKS
			|| bit == VarbitID.SLAYER_TOGGLEOFF_FOSSILWYVERNBLOCK || bit == VarbitID.SLAYER_TOGGLEOFF_LONGERREVENANTS
			|| bit == VarbitID.WGS_HERO_PART_1_VIS || bit == VarbitID.MM2_SLAYER_MASTER
			|| EXTENSIONS.containsKey(bit) || TASK_UNLOCKS.containsKey(bit);
	}

	static Map<String, List<String>> lists(Client client)
	{
		Map<String, List<String>> lists = new LinkedHashMap<>();
		TreeSet<String> extended = enabled(client, EXTENSIONS);
		if (client.getVarbitValue(VarbitID.SLAYER_TOGGLEOFF_LONGERREVENANTS) == 1) extended.remove("Revenants");
		lists.put("extended", List.copyOf(extended));
		TreeSet<String> unlocked = enabled(client, TASK_UNLOCKS);
		if (client.getVarbitValue(VarbitID.SLAYER_UNLOCK_WILDY_EXTRATASKS) == 1)
		{
			unlocked.addAll(List.of("Krystilia: Abyssal Demons", "Krystilia: Dust Devils", "Krystilia: Jellies", "Krystilia: Nechryael"));
		}
		lists.put("unlocked", List.copyOf(unlocked));
		TreeSet<String> blocked = new TreeSet<>();
		if (client.getVarbitValue(VarbitID.SLAYER_UNLOCK_FOSSILWYVERNBLOCK) == 1
			&& client.getVarbitValue(VarbitID.SLAYER_TOGGLEOFF_FOSSILWYVERNBLOCK) == 0)
		{
			blocked.add("All: Fossil Island Wyverns");
		}
		for (int index = 0; index < BLOCK_MASTERS.length; index++)
		{
			String group = masterName(client, BLOCK_MASTERS[index]) + (index == 0 ? "/Spria" : "");
			for (int slot = 0; slot < 7; slot++)
			{
				int bit = slot == 6 ? VarbitID.SLAYER_BLOCKED_TURAEL_DIARY + index
					: VarbitID.SLAYER_BLOCKED_TURAEL_1 + 6 * index + slot;
				if (!addBlock(client, blocked, group, bit)) return Map.of();
			}
		}
		if (!addBlock(client, blocked, "Mortimer", VarbitID.SLAYER_BLOCKED_MORTIMER_1)
			|| !addBlock(client, blocked, "Mortimer", VarbitID.SLAYER_BLOCKED_MORTIMER_2))
		{
			return Map.of();
		}
		lists.put("blocked", List.copyOf(blocked));
		return Map.copyOf(lists);
	}

	private static TreeSet<String> enabled(Client client, Map<Integer, String> names)
	{
		TreeSet<String> values = new TreeSet<>();
		names.forEach((bit, name) ->
		{
			if (client.getVarbitValue(bit) == 1) values.add(name);
		});
		return values;
	}

	private static boolean addBlock(Client client, TreeSet<String> blocked, String group, int bit)
	{
		int id = client.getVarbitValue(bit);
		if (id == 0) return true;
		String name = taskName(client, id);
		if (name == null || group.length() + 2 + name.length() > 80) return false;
		blocked.add(group + ": " + name);
		return true;
	}
}
