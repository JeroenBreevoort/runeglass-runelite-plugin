package com.runeglass.runelite;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DiarySnapshotReaderTest
{
	private int questStatus = 1;
	private final Map<Integer, Integer> varps = new HashMap<>();
	private final Map<Integer, Integer> varbits = new HashMap<>();
	private final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class}, (proxy, method, args) ->
	{
		if ("getVarpValue".equals(method.getName())) return varps.getOrDefault((Integer) args[0], 0);
		if ("getVarbitValue".equals(method.getName())) return varbits.getOrDefault((Integer) args[0], 0);
		if ("runScript".equals(method.getName())) return null;
		if ("getIntStack".equals(method.getName())) return new int[]{questStatus};
		throw new AssertionError("Unexpected client read: " + method.getName());
	});

	@Test
	public void everyTaskAndAlternativeDecodesWithoutCompletingAnotherTask()
	{
		int total = 0;
		for (DiaryCatalog.Tier tier : DiaryCatalog.TIERS)
		{
			for (DiaryCatalog.Task task : tier.tasks)
			{
				total++;
				for (DiaryCatalog.Rule rule : task.rules)
				{
					varps.clear();
					varbits.clear();
					varbits.put(tier.countVarbit, 1);
					if (rule.varp) varps.put(rule.id, 1 << rule.value);
					else varbits.put(rule.id, rule.value);
					Map<String, Object> value = read(tier.id);
					assertEquals(task.id, "complete", value.get("taskCoverage"));
					assertEquals(task.id, List.of(task.id), value.get("completedTaskIds"));
				}
			}
		}
		assertEquals(492, total);
		assertEquals(48, DiaryCatalog.TIERS.size());
	}

	@Test
	public void partialKaramjaCountersAreNotCompletions()
	{
		for (int value = 1; value < 5; value++)
		{
			varbits.put(3566, value);
			varbits.put(3573, value);
			varbits.put(3607, value);
			assertEquals(List.of(), read("karamja_easy").get("completedTaskIds"));
			assertEquals(List.of(), read("karamja_hard").get("completedTaskIds"));
		}
		varbits.put(3566, 5);
		varbits.put(3573, 5);
		varbits.put(3607, 5);
		varbits.put(2423, 2);
		varbits.put(6289, 1);
		assertEquals(List.of("karamja_easy_01", "karamja_easy_08"), read("karamja_easy").get("completedTaskIds"));
		assertEquals(List.of("karamja_hard_08"), read("karamja_hard").get("completedTaskIds"));
	}

	@Test
	public void ironmanHouseAlternativeAndSignBitAreReadCorrectly()
	{
		varps.put(1199, 1 << 9);
		varbits.put(6296, 1);
		assertEquals(List.of("desert_medium_11"), read("desert_medium").get("completedTaskIds"));
		assertTrue(new DiaryCatalog.Rule(true, 1, 31).completed(Integer.MIN_VALUE));
		assertFalse(new DiaryCatalog.Rule(true, 1, 31).completed(Integer.MAX_VALUE));
	}

	@Test
	public void disagreementRetainsCountButNeverGuessesIndividualStates()
	{
		varbits.put(6291, 1);
		Map<String, Object> value = read("ardougne_easy");
		assertEquals(1, value.get("completedCount"));
		assertEquals("unverified", value.get("taskCoverage"));
		assertEquals(List.of(), value.get("completedTaskIds"));
		varbits.put(6291, 11);
		assertFalse(DiarySnapshotReader.readTiers(client).stream().anyMatch(t -> "ardougne_easy".equals(t.get("id"))));
	}

	@Test
	public void semanticSnapshotsDeduplicateAndAlwaysCarryRenewedConsent()
	{
		DiarySnapshotReducer reducer = new DiarySnapshotReducer();
		Instant now = Instant.parse("2026-11-03T12:00:00Z");
		List<Map<String, Object>> tiers = DiarySnapshotReader.readTiers(client);
		assertTrue(reducer.observe(now, tiers).isPresent());
		assertFalse(reducer.observe(now.plusSeconds(30), tiers).isPresent());
		DiarySnapshot manual = reducer.observeManual(now.plusSeconds(60), tiers);
		Map<String, Object> payload = manual.toPayload(new SyncContext("0b54873e-c169-4de7-9bd0-abc879f84d2f", "Fixture", "regular", "standard", "1.2.0", "1.13.3", 241), "connection");
		assertEquals(2, payload.get("consentVersion"));
		assertFalse(payload.toString().contains("varbit"));
		assertFalse(payload.toString().contains("varp"));
		reducer.reset();
		assertTrue(reducer.observe(now, tiers).isPresent());
	}

	@Test
	public void factsUseNamedValuesAndQuestFallback()
	{
		assertEquals(false, DiarySnapshotReader.readFacts(client).get("allQuestsCompleted"));
		assertEquals(false, DiarySnapshotReader.readFacts(client).get("elementalWorkshopAccess"));
		varps.put(299, 1 << 15);
		varps.put(101, 343);
		varps.put(1060, 812000);
		varbits.put(1782, 343);
		varbits.put(1505, 1);
		varbits.put(3637, 153);
		varbits.put(2326, 40);
		Map<String, Object> facts = DiarySnapshotReader.readFacts(client);
		assertEquals(Map.of("bonesToPeaches", true, "museumKudos", 153,
			"nightmareZonePoints", 812000, "allQuestsCompleted", true,
			"fairytaleIIStage", 40, "elementalWorkshopAccess", true), facts);
		varps.put(299, 0);
		questStatus = 2;
		assertEquals(true, DiarySnapshotReader.readFacts(client).get("elementalWorkshopAccess"));
		DiarySnapshotReducer reducer = new DiarySnapshotReducer();
		Instant now = Instant.now();
		List<Map<String, Object>> tiers = DiarySnapshotReader.readTiers(client);
		assertTrue(reducer.observe(now, tiers, facts).isPresent());
		assertFalse(reducer.observe(now, tiers, facts).isPresent());
		varps.put(1060, 812001);
		assertFalse(reducer.observe(now, tiers, DiarySnapshotReader.readFacts(client)).isPresent());
		varps.put(1060, 799999);
		assertTrue(reducer.observe(now, tiers, DiarySnapshotReader.readFacts(client)).isPresent());
		varps.put(1060, 650000);
		assertFalse(reducer.observe(now, tiers, DiarySnapshotReader.readFacts(client)).isPresent());
		varbits.put(3637, 154);
		DiarySnapshot sent = reducer.observe(now, tiers, DiarySnapshotReader.readFacts(client)).orElseThrow();
		assertEquals(650000, sent.getFacts().get("nightmareZonePoints"));
	}

	@Test
	public void nightmareZoneAloneDoesNotScheduleCapture()
	{
		DiarySnapshotReducer reducer = new DiarySnapshotReducer();
		for (int i = 0; i < 3; i++) reducer.shouldCapture();
		for (int i = 0; i < 100; i++)
		{
			reducer.onVariableChanged(1060);
			assertFalse(reducer.shouldCapture());
		}
		reducer.onVariableChanged(101);
		assertFalse(reducer.shouldCapture());
		assertFalse(reducer.shouldCapture());
		assertTrue(reducer.shouldCapture());
	}

	private Map<String, Object> read(String tierId)
	{
		return DiarySnapshotReader.readTiers(client).stream().filter(t -> tierId.equals(t.get("id"))).findFirst().orElseThrow();
	}
}
