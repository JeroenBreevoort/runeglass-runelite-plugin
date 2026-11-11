package com.runeglass.runelite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;

final class DiarySnapshotReader
{
	static Map<String, Object> readFacts(Client client)
	{
		Map<String, Object> facts = new LinkedHashMap<>();
		facts.put("bonesToPeaches", client.getVarbitValue(VarbitID.MAGICTRAINING_BONESPEACHES) == 1);
		facts.put("museumKudos", nonNegative(client.getVarbitValue(VarbitID.VM_KUDOS)));
		facts.put("nightmareZonePoints", nonNegative(client.getVarpValue(VarPlayerID.NZONE_REWARDPOINTS)));
		int max = client.getVarbitValue(VarbitID.QP_MAX);
		facts.put("allQuestsCompleted", max > 0 && client.getVarpValue(VarPlayerID.QP) == max);
		facts.put("fairytaleIIStage", nonNegative(client.getVarbitValue(VarbitID.FAIRY2_QUEENCURE_QUEST)));
		facts.put("elementalWorkshopAccess", (client.getVarpValue(VarPlayerID.ELEMENTAL_WORKSHOP_BITS) & (1 << 15)) != 0
			|| Quest.ELEMENTAL_WORKSHOP_I.getState(client) == QuestState.FINISHED);
		return Collections.unmodifiableMap(facts);
	}

	private static int nonNegative(int value)
	{
		if (value < 0) throw new IllegalArgumentException("Unreadable diary fact");
		return value;
	}

	static List<Map<String, Object>> readTiers(Client client)
	{
		List<Map<String, Object>> tiers = new ArrayList<>();
		for (DiaryCatalog.Tier tier : DiaryCatalog.TIERS)
		{
			int completedCount;
			try { completedCount = client.getVarbitValue(tier.countVarbit); }
			catch (RuntimeException exception) { continue; }
			if (completedCount < 0 || completedCount > tier.tasks.length) continue;
			List<String> completed = new ArrayList<>();
			boolean readable = true;
			try
			{
				for (DiaryCatalog.Task task : tier.tasks)
				{
					boolean done = false;
					for (DiaryCatalog.Rule rule : task.rules)
					{
						int observed = rule.varp ? client.getVarpValue(rule.id) : client.getVarbitValue(rule.id);
						done |= rule.completed(observed);
					}
					if (done) completed.add(task.id);
				}
			}
			catch (RuntimeException exception) { readable = false; }
			boolean verified = readable && completed.size() == completedCount;
			Map<String, Object> value = new LinkedHashMap<>();
			value.put("id", tier.id);
			value.put("completedCount", completedCount);
			value.put("taskCoverage", verified ? "complete" : "unverified");
			value.put("completedTaskIds", verified ? Collections.unmodifiableList(completed) : Collections.emptyList());
			tiers.add(Collections.unmodifiableMap(value));
		}
		return Collections.unmodifiableList(tiers);
	}
}
