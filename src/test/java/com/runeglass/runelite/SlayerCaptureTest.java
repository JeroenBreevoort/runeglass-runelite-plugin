package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;
import static org.junit.Assert.*;

public class SlayerCaptureTest
{
	static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");
	static final SyncContext CONTEXT = new SyncContext("0b54873e-c169-4de7-9bd0-abc879f84d2f",
		"Fixture", "regular", "standard", "1.2.0", "1.13.6", 242);
	static final String CONNECTION = "pcn_" + "c".repeat(43);
	private static final Gson GSON = new Gson();
	private final SlayerCapture capture = new SlayerCapture();
	private final Map<Integer, Integer> bits = new HashMap<>();
	private final Map<Integer, Integer> varps = new HashMap<>();
	private int reads;
	private int lookups;
	private String demonName = "<col=ff0000>Abyssal Demons</col>";
	private String areaName = "Catacombs\u00a0of Kourend";
	private final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
		new Class<?>[]{Client.class}, (proxy, method, args) ->
		{
			reads++;
			switch (method.getName())
			{
				case "getVarpValue": return varps.getOrDefault(args[0], 0);
				case "getVarbitValue": return bits.getOrDefault(args[0], 0);
				case "getDBRowsByValue":
					lookups++;
					int value = (int) args[3];
					if ((int) args[0] == DBTableID.SlayerArea.ID && value == 1) return List.of(1000);
					if ((int) args[0] == DBTableID.SlayerTaskSublist.ID && value == 21) return List.of(1001);
					if ((int) args[0] == DBTableID.SlayerTask.ID && (value == 42 || value == 31)) return List.of(value);
					return List.of();
				case "getDBTableField":
					switch ((int) args[0])
					{
						case 1000: return new Object[]{areaName};
						case 1001: return new Object[]{1002};
						case 1002: return new Object[]{"The Abyssal Sire"};
						case 42: return new Object[]{demonName};
						case 31: return new Object[]{"Hellhounds"};
						default: throw new AssertionError("Unexpected task row " + args[0]);
					}
				default: throw new AssertionError("Unexpected client access " + method);
			}
		});

	@Test
	public void currentAssignmentMatchesTheNodeContractFixture() throws Exception
	{
		assign(42, 120, 150, 8);
		varps.put(VarPlayerID.SLAYER_AREA, 1);
		bits.put(VarbitID.SLAYER_TASKS_COMPLETED, 32);
		bits.put(VarbitID.SLAYER_POINTS, 400);
		bits.put(VarbitID.SLAYER_BLOCKED_DURADEL_1, 31);
		bits.put(VarbitID.SLAYER_LONGER_ABYSSALDEMONS, 1);
		bits.put(VarbitID.SLAYER_UNLOCK_REDDRAGONS, 1);
		JsonObject body = body(capture.poll(client, NOW, false).orElseThrow());
		try (InputStreamReader reader = new InputStreamReader(getClass().getResourceAsStream("/slayer.json"), StandardCharsets.UTF_8))
		{
			JsonObject expected = GSON.fromJson(reader, JsonObject.class);
			expected.add("snapshotId", body.get("snapshotId"));
			assertEquals(expected, body);
		}
	}

	@Test
	public void idleIsSilentAndKillsCoalesceUntilTwoMinutesWithNoListResends()
	{
		assign(42, 250, 0, 5);
		bits.put(VarbitID.SLAYER_BLOCKED_DURADEL_DIARY, 31);
		assertEquals(250, send(0).getAsJsonObject("task").get("assigned").getAsInt());
		for (int second = 1; second < 120; second++)
		{
			count(250 - second);
			assertTrue(capture.poll(client, NOW.plusSeconds(second), false).isEmpty());
		}
		JsonObject progress = send(120);
		assertFalse(progress.has("blocked"));
		assertFalse(progress.has("extended"));
		assertFalse(progress.has("unlocked"));
		assertEquals(131, progress.getAsJsonObject("task").get("remaining").getAsInt());
		assertEquals(250, progress.getAsJsonObject("task").get("assigned").getAsInt());
		assertTrue(progress.getAsJsonObject("task").get("assignedEstimated").getAsBoolean());
		int before = reads;
		for (int tick = 1; tick <= 6000; tick++)
		{
			capture.onVariableChanged(123, -1);
			assertTrue(capture.poll(client, NOW.plusMillis(120000 + tick * 600L), false).isEmpty());
		}
		assertEquals(before, reads);
	}

	@Test
	public void taskChangesAndCompletionByStreakAreUrgentEvenIfMasterWasCleared()
	{
		assertFalse(send(0).has("task"));
		assign(42, 130, 150, 8);
		assertEquals("Konar", send(1).getAsJsonObject("task").get("master").getAsString());
		assign(31, 90, 100, 7);
		bits.put(VarbitID.SLAYER_TASKS_COMPLETED, 140);
		bits.put(VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED, 8);
		assertEquals(8, send(2).get("streak").getAsInt());
		count(0);
		bits.put(VarbitID.SLAYER_MASTER, 0);
		bits.put(VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED, 9);
		JsonObject done = send(3);
		assertEquals(9, done.get("streak").getAsInt());
		assertEquals("Krystilia", done.getAsJsonObject("task").get("master").getAsString());
		assertEquals(0, done.getAsJsonObject("task").get("remaining").getAsInt());
		assertEquals(100, done.getAsJsonObject("task").get("assigned").getAsInt());
		assertTrue(capture.poll(client, NOW.plusSeconds(300), false).isEmpty());
	}

	@Test
	public void skipDoesNotBecomeCompletionAndLateGameMessageCanConfirmTheLastKill()
	{
		assign(42, 30, 40, 5);
		send(0);
		capture.onGameMessage("You've completed a quest.");
		count(0);
		assertTrue(capture.poll(client, NOW.plusSeconds(1), false).isEmpty());
		assertTrue(capture.poll(client, NOW.plusSeconds(2), false).isEmpty());
		assertFalse(send(3).has("task"));
		assign(42, 1, 20, 6);
		send(4);
		count(0);
		assertTrue(capture.poll(client, NOW.plusSeconds(5), false).isEmpty());
		capture.onGameMessage("You've completed <col=ffff00>1,000</col> tasks. Return to a Slayer master for another task.");
		JsonObject done = send(6);
		assertEquals(0, done.getAsJsonObject("task").get("remaining").getAsInt());
		assertFalse(done.toString().contains("Return"));
	}

	@Test
	public void opaqueActiveTargetNeverClearsTaskAndBossRequiresAValidSubrow()
	{
		assign(501, 30, 30, 0);
		assertTrue(capture.poll(client, NOW, false).isEmpty());
		assign(98, 30, 30, 5);
		assertTrue(capture.poll(client, NOW, false).isEmpty());
		bits.put(VarbitID.SLAYER_TARGET_BOSSID, 21);
		capture.onVariableChanged(-1, VarbitID.SLAYER_TARGET_BOSSID);
		bits.put(VarbitID.WGS_HERO_PART_1_VIS, 1);
		JsonObject boss = send(2).getAsJsonObject("task");
		assertTrue(boss.get("boss").getAsBoolean());
		assertEquals("The Abyssal Sire", boss.get("monster").getAsString());
		assertEquals("Kuradal", boss.get("master").getAsString());
		assertFalse(boss.has("partner"));
		assertFalse(boss.has("xpBonusPercent"));
	}

	@Test
	public void unresolvableReplacementCannotCompleteThePreviousMonster()
	{
		assign(31, 12, 90, 5);
		send(0);
		assign(255, 10, 10, 5);
		assertTrue(capture.poll(client, NOW.plusSeconds(1), false).isEmpty());
		count(0);
		bits.put(VarbitID.SLAYER_TASKS_COMPLETED, 2);
		assertFalse(send(2).has("task"));
	}

	@Test
	public void unknownTargetAllowsOtherFieldsAndRecoveryWithoutBusyLooping()
	{
		assign(31, 10, 50, 5);
		send(0);
		assign(255, 35, 0, 5);
		bits.put(VarbitID.SLAYER_POINTS, 100);
		bits.put(VarbitID.SLAYER_UNLOCK_REDDRAGONS, 1);
		capture.onVariableChanged(-1, VarbitID.SLAYER_UNLOCK_REDDRAGONS);
		assertTrue(capture.poll(client, NOW.plusSeconds(1), false).isEmpty());
		for (int tick = 0; tick < 10; tick++)
		{
			assertTrue(capture.poll(client, NOW.plusSeconds(tick + 2), false).isEmpty());
		}
		JsonObject fallback = send(12);
		assertEquals(100, fallback.get("points").getAsInt());
		assertEquals("[\"Red Dragons\"]", fallback.get("unlocked").toString());
		JsonObject task = fallback.getAsJsonObject("task");
		assertEquals("Unknown task", task.get("monster").getAsString());
		assertEquals(35, task.get("remaining").getAsInt());
		assertTrue(task.get("assignedEstimated").getAsBoolean());
		assertEquals(3, lookups);
		for (int tick = 1; tick <= 100; tick++)
		{
			count(34);
			assertTrue(capture.poll(client, NOW.plusSeconds(12 + tick), false).isEmpty());
		}
		assertEquals(3, lookups);
		assign(42, 32, 45, 5);
		task = send(113).getAsJsonObject("task");
		assertEquals("Abyssal Demons", task.get("monster").getAsString());
		assertFalse(task.has("assignedEstimated"));
	}

	@Test
	public void unknownBossRecoversWithTheCorrectSubrow()
	{
		assign(98, 20, 30, 5);
		bits.put(VarbitID.SLAYER_TARGET_BOSSID, 91);
		assertTrue(capture.poll(client, NOW, false).isEmpty());
		count(19);
		JsonObject fallback = send(1).getAsJsonObject("task");
		assertEquals("Unknown task", fallback.get("monster").getAsString());
		assertTrue(fallback.get("boss").getAsBoolean());
		assertEquals(30, fallback.get("assigned").getAsInt());
		bits.put(VarbitID.SLAYER_TARGET_BOSSID, 21);
		capture.onVariableChanged(-1, VarbitID.SLAYER_TARGET_BOSSID);
		assertEquals("The Abyssal Sire", send(2).getAsJsonObject("task").get("monster").getAsString());
	}

	@Test
	public void invalidLabelsAreNeverUploadedAndTheSameTargetCanRecover()
	{
		assign(42, 40, 50, 8);
		varps.put(VarPlayerID.SLAYER_AREA, 1);
		areaName = "Unknown [area]";
		for (String bad : List.of("Abyssal  Demons", "1234!", "Abyssal_Demons", "A".repeat(81), "Invalid\nName"))
		{
			demonName = bad;
			SlayerCapture reader = new SlayerCapture();
			assertTrue(reader.poll(client, NOW, false).isEmpty());
			reader.onVariableChanged(VarPlayerID.SLAYER_COUNT, -1);
			JsonObject task = body(reader.poll(client, NOW.plusSeconds(1), false).orElseThrow())
				.getAsJsonObject("slayer").getAsJsonObject("task");
			assertEquals("Unknown task", task.get("monster").getAsString());
			assertFalse(task.has("area"));
			reader.accepted();
			demonName = "Démons (K’ril’s)!";
			reader.onVariableChanged(VarPlayerID.SLAYER_COUNT, -1);
			task = body(reader.poll(client, NOW.plusSeconds(121), false).orElseThrow())
				.getAsJsonObject("slayer").getAsJsonObject("task");
			assertEquals(demonName, task.get("monster").getAsString());
		}
	}

	@Test
	public void achtrynOnlyReplacesMazchnaAtTheFirstVisibilityStage()
	{
		assign(31, 8, 8, 2);
		bits.put(VarbitID.WGS_HERO_PART_1_VIS, 1);
		assertEquals("Achtryn", send(0).getAsJsonObject("task").get("master").getAsString());
		bits.put(VarbitID.WGS_HERO_PART_1_VIS, 2);
		capture.onVariableChanged(-1, VarbitID.WGS_HERO_PART_1_VIS);
		assertEquals("Mazchna", send(1).getAsJsonObject("task").get("master").getAsString());
	}

	@Test
	public void mortimerStreakPartnerFlagAndSignedModifiersStaySeparate()
	{
		assign(42, 50, 90, 10);
		varps.put(VarPlayerID.SLAYER_MORTIMER_TASKS_COMPLETED, 47);
		bits.put(VarbitID.SLAYER_TASK_IS_PARTNER, 1);
		bits.put(VarbitID.SLAYER_MODIFIER_ID, 2);
		bits.put(VarbitID.SLAYER_MODIFIER_NEGATIVE, 1);
		bits.put(VarbitID.SLAYER_MODIFIER_VALUE, 20);
		JsonObject slayer = send(0);
		assertEquals(47, slayer.get("streak").getAsInt());
		JsonObject task = slayer.getAsJsonObject("task");
		assertTrue(task.get("partner").getAsBoolean());
		assertEquals(70, task.get("assigned").getAsInt());
		assertFalse(task.has("xpBonusPercent"));
		bits.put(VarbitID.SLAYER_MODIFIER_ID, 5);
		capture.onVariableChanged(VarPlayerID.SLAYER_MODIFIERS, -1);
		assertFalse(send(1).getAsJsonObject("task").has("xpBonusPercent"));
		bits.put(VarbitID.SLAYER_MODIFIER_NEGATIVE, 0);
		capture.onVariableChanged(VarPlayerID.SLAYER_MODIFIERS, -1);
		task = send(2).getAsJsonObject("task");
		assertEquals(20, task.get("xpBonusPercent").getAsInt());
		assertEquals(90, task.get("assigned").getAsInt());
	}

	@Test
	public void noTaskUsesRegularStreakEvenIfThePreviousMasterIsStillSet()
	{
		bits.put(VarbitID.SLAYER_MASTER, 7);
		bits.put(VarbitID.SLAYER_TASKS_COMPLETED, 57);
		bits.put(VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED, 6);
		assertEquals(57, send(0).get("streak").getAsInt());
	}

	@Test
	public void retiredMetalDragonRewardsAreNotSeparateTasks()
	{
		bits.put(VarbitID.SLAYER_LONGER_ADAMANTDRAGONS, 1);
		bits.put(VarbitID.SLAYER_LONGER_MITHRILDRAGONS, 1);
		bits.put(VarbitID.SLAYER_LONGER_RUNEDRAGONS, 1);
		bits.put(VarbitID.SLAYER_UNLOCK_MITHRILDRAGONS, 1);
		bits.put(VarbitID.SLAYER_LONGER_METALDRAGONS, 1);
		capture.rewardsInterfaceChanged();
		JsonObject observed = send(0);
		assertEquals("[\"Metal Dragons\"]", observed.getAsJsonArray("extended").toString());
		assertEquals(0, observed.getAsJsonArray("unlocked").size());
	}

	@Test
	public void loginWithUnlocksCannotClearUnconfirmedEmptyBlocksOrExtensions()
	{
		bits.put(VarbitID.SLAYER_UNLOCK_REDDRAGONS, 1);
		JsonObject login = send(0);
		assertFalse(login.has("blocked"));
		assertFalse(login.has("extended"));
		assertEquals("[\"Red Dragons\"]", login.getAsJsonArray("unlocked").toString());
		bits.put(VarbitID.SLAYER_LONGER_BLOODVELD, 1);
		capture.onVariableChanged(-1, VarbitID.SLAYER_LONGER_BLOODVELD);
		JsonObject progress = send(1);
		assertFalse(progress.has("blocked"));
		assertEquals("[\"Bloodveld\"]", progress.getAsJsonArray("extended").toString());
		assertTrue(progress.has("unlocked"));
		capture.rewardsInterfaceChanged();
		JsonObject confirmed = send(2);
		assertEquals(0, confirmed.getAsJsonArray("blocked").size());
		assertTrue(confirmed.has("extended"));
		assertTrue(confirmed.has("unlocked"));
	}

	@Test
	public void blockAndUnblockReplaceAllThreeListsEvenAfterRewardsClose()
	{
		assertFalse(send(0).has("blocked"));
		capture.rewardsInterfaceChanged();
		assertEquals(0, send(1).getAsJsonArray("blocked").size());
		bits.put(VarbitID.SLAYER_BLOCKED_DURADEL_6, 31);
		bits.put(VarbitID.SLAYER_BLOCKED_MORTIMER_2, 31);
		bits.put(VarbitID.SLAYER_BLOCKED_TURAEL_DIARY, 42);
		bits.put(VarbitID.SLAYER_UNLOCK_FOSSILWYVERNBLOCK, 1);
		bits.put(VarbitID.SLAYER_LONGER_REVENANTS, 1);
		bits.put(VarbitID.SLAYER_UNLOCK_WILDY_EXTRATASKS, 1);
		capture.onVariableChanged(VarPlayerID.SLAYER_REWARDS_BLOCKED_14, -1);
		JsonObject block = send(2);
		assertEquals("[\"All: Fossil Island Wyverns\",\"Duradel: Hellhounds\",\"Mortimer: Hellhounds\",\"Turael/Spria: Abyssal Demons\"]",
			block.getAsJsonArray("blocked").toString());
		assertEquals("[\"Revenants\"]", block.getAsJsonArray("extended").toString());
		assertEquals(4, block.getAsJsonArray("unlocked").size());
		bits.clear();
		bits.put(VarbitID.SLAYER_UNLOCK_FOSSILWYVERNBLOCK, 1);
		bits.put(VarbitID.SLAYER_TOGGLEOFF_FOSSILWYVERNBLOCK, 1);
		bits.put(VarbitID.SLAYER_LONGER_REVENANTS, 1);
		bits.put(VarbitID.SLAYER_TOGGLEOFF_LONGERREVENANTS, 1);
		capture.onVariableChanged(-1, VarbitID.SLAYER_TOGGLEOFF_LONGERREVENANTS);
		JsonObject empty = send(3);
		for (String key : List.of("blocked", "extended", "unlocked")) assertEquals(0, empty.getAsJsonArray(key).size());
		capture.rewardsInterfaceChanged();
		assertTrue(capture.poll(client, NOW.plusSeconds(4), false).isEmpty());
	}

	@Test
	public void unresolvedBlockOmitsTheEntireRosterInsteadOfClaimingPartialFreshness()
	{
		bits.put(VarbitID.SLAYER_BLOCKED_KONAR_1, 251);
		bits.put(VarbitID.SLAYER_LONGER_ABYSSALDEMONS, 1);
		capture.rewardsInterfaceChanged();
		JsonObject state = send(0);
		assertFalse(state.has("blocked"));
		assertFalse(state.has("extended"));
		assertFalse(state.has("unlocked"));
	}

	private void assign(int target, int remaining, int assigned, int master)
	{
		varps.put(VarPlayerID.SLAYER_TARGET, target);
		varps.put(VarPlayerID.SLAYER_COUNT_ORIGINAL, assigned);
		bits.put(VarbitID.SLAYER_MASTER, master);
		count(remaining);
	}

	private void count(int value)
	{
		varps.put(VarPlayerID.SLAYER_COUNT, value);
		capture.onVariableChanged(VarPlayerID.SLAYER_COUNT, -1);
	}

	private JsonObject send(int seconds)
	{
		SlayerSnapshot snapshot = capture.poll(client, NOW.plusSeconds(seconds), false).orElseThrow();
		capture.accepted();
		return body(snapshot).getAsJsonObject("slayer");
	}

	private static JsonObject body(SlayerSnapshot snapshot)
	{
		return GSON.toJsonTree(SlayerSnapshot.payload(CONTEXT, CONNECTION, snapshot)).getAsJsonObject();
	}
}
