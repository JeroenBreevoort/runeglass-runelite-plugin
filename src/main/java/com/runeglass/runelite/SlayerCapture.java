package com.runeglass.runelite;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

final class SlayerCapture
{
	private static final Pattern COMPLETE = Pattern.compile(
		"^You've completed (?:at least )?[\\d,]+ (?:Wilderness )?tasks?\\b.+Slayer [Mm]aster");
	private static final int PROGRESS_INTERVAL_SECONDS = 120;
	private final SlayerSnapshotReader reader = new SlayerSnapshotReader();
	private boolean dirty = true;
	private boolean rewardsDirty = true;
	private boolean rewardsOpened;
	private boolean manual;
	private boolean awaitingAcceptance;
	private int completionTicks;
	private int clearedTicks;
	private int retryTicks;
	private Instant observedAt;
	private int master;
	private int streak;
	private int points;
	private SlayerSnapshot.Task task;
	private Map<String, List<String>> lists = Map.of();
	private SlayerSnapshot.Task sentTask;
	private Map<String, List<String>> sentLists = Map.of();
	private int sentStreak = -1;
	private int sentPoints = -1;
	private Instant nextProgress = Instant.EPOCH;

	void onVariableChanged(int varp, int bit)
	{
		if (varp == VarPlayerID.SLAYER_COUNT || varp == VarPlayerID.SLAYER_COUNT_ORIGINAL
			|| varp == VarPlayerID.SLAYER_TARGET || varp == VarPlayerID.SLAYER_AREA
			|| varp == VarPlayerID.SLAYER_MODIFIERS || varp == VarPlayerID.SLAYER_KILLERWATT_VAR
			|| varp == VarPlayerID.SLAYER_TASKS_COMPLETED_1 || varp == VarPlayerID.SLAYER_TASKS_COMPLETED_2
			|| varp == VarPlayerID.SLAYER_MORTIMER_TASKS_COMPLETED || bit == VarbitID.SLAYER_TASK_IS_PARTNER
			|| bit == VarbitID.SLAYER_MASTER || bit == VarbitID.SLAYER_POINTS || bit == VarbitID.SLAYER_TARGET_BOSSID
			|| bit == VarbitID.SLAYER_TASKS_COMPLETED || bit == VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED
			|| bit == VarbitID.SLAYER_MODIFIER_ID || bit == VarbitID.SLAYER_MODIFIER_VALUE
			|| bit == VarbitID.SLAYER_MODIFIER_NEGATIVE)
		{
			dirty = true;
			retryTicks = 0;
		}
		if (SlayerSnapshotReader.isRewardBit(bit)
			|| varp == VarPlayerID.SLAYER_REWARDS_UNLOCKS || varp == VarPlayerID.SLAYER_REWARDS_UNLOCKS1
			|| varp == VarPlayerID.SLAYER_REWARDS_UNLOCKS2 || varp == VarPlayerID.SLAYER_REWARDS_BLOCKED_14
			|| varp >= VarPlayerID.SLAYER_REWARDS_BLOCKED_2 && varp <= VarPlayerID.SLAYER_REWARDS_BLOCKED_DIARY_2)
		{
			rewardsChanged();
		}
	}

	void rewardsInterfaceChanged()
	{
		rewardsOpened = true;
		rewardsChanged();
	}

	private void rewardsChanged()
	{
		dirty = true;
		retryTicks = 0;
		rewardsDirty = true;
	}

	void onGameMessage(String message)
	{
		if (task != null && task.remaining > 0 && message != null && message.length() <= 512
			&& COMPLETE.matcher(Text.removeTags(message)).find())
		{
			completionTicks = 3;
			retryTicks = 0;
			dirty = true;
		}
	}

	void accepted()
	{
		awaitingAcceptance = false;
	}

	Optional<SlayerSnapshot> poll(Client client, Instant now, boolean force)
	{
		if (force)
		{
			manual = true;
			reader.resetMissingTarget();
			rewardsChanged();
		}
		if (dirty)
		{
			if (retryTicks > 0)
			{
				retryTicks--;
				return Optional.empty();
			}
			boolean available;
			try
			{
				available = read(client, now);
			}
			catch (RuntimeException unavailable)
			{
				available = false;
			}
			if (!available)
			{
				if (clearedTicks == 0)
				{
					task = null;
					completionTicks = 0;
					retryTicks = 10;
				}
				return Optional.empty();
			}
			observedAt = now;
			dirty = false;
		}
		if (completionTicks > 0) completionTicks--;
		if (awaitingAcceptance) return Optional.empty();
		boolean listChange = !lists.isEmpty() && !lists.equals(sentLists);
		boolean urgent = manual || listChange || points != sentPoints || streak != sentStreak || taskChanged();
		if (!urgent && (task == null || task.remaining == sentTask.remaining || now.isBefore(nextProgress)))
		{
			return Optional.empty();
		}
		SlayerSnapshot snapshot = new SlayerSnapshot(observedAt, task, streak, points, listChange || manual ? lists : Map.of());
		sentTask = task;
		sentPoints = points;
		sentStreak = streak;
		if (listChange) sentLists = lists;
		manual = false;
		awaitingAcceptance = true;
		nextProgress = now.plusSeconds(PROGRESS_INTERVAL_SECONDS);
		return Optional.of(snapshot);
	}

	private boolean taskChanged()
	{
		if (task == null) return sentTask != null;
		return !task.sameAssignment(sentTask) || task.assigned != sentTask.assigned
			|| task.remaining > sentTask.remaining || task.remaining == 0 && sentTask.remaining != 0;
	}

	private boolean read(Client client, Instant now)
	{
		int remaining = client.getVarpValue(VarPlayerID.SLAYER_COUNT);
		if (remaining < 0 || remaining > 65_535) return false;
		if (remaining == 0) reader.resetMissingTarget();
		int currentMaster = client.getVarbitValue(VarbitID.SLAYER_MASTER);
		int currentPoints = client.getVarbitValue(VarbitID.SLAYER_POINTS);
		int streakMaster = remaining > 0 ? currentMaster : task == null ? 0 : master;
		int currentStreak = SlayerSnapshotReader.streak(client, streakMaster);
		if (currentStreak < 0 || currentPoints < 0) return false;
		if (remaining > 0)
		{
			SlayerSnapshot.Task active = reader.task(client, currentMaster, remaining, task, now);
			if (active == null) return false;
			if (!active.sameAssignment(task) || remaining > task.remaining) completionTicks = 0;
			task = active;
			master = currentMaster;
			clearedTicks = 0;
		}
		else if (task != null && task.remaining > 0)
		{
			if (currentStreak > streak || completionTicks > 0)
			{
				task = task.completed();
			}
			else if (++clearedTicks <= 2)
			{
				return false;
			}
			else
			{
				task = null;
				currentStreak = SlayerSnapshotReader.streak(client, 0);
			}
			completionTicks = 0;
			clearedTicks = 0;
		}
		points = currentPoints;
		streak = currentStreak;
		if (rewardsDirty)
		{
			try
			{
				Map<String, List<String>> observed = new LinkedHashMap<>(SlayerSnapshotReader.lists(client));
				if (!rewardsOpened)
				{
					observed.entrySet().removeIf(entry -> entry.getValue().isEmpty()
						&& !lists.containsKey(entry.getKey()) && !sentLists.containsKey(entry.getKey()));
				}
				lists = Map.copyOf(observed);
			}
			catch (RuntimeException unavailable)
			{
				lists = Map.of();
			}
			rewardsDirty = false;
		}
		return true;
	}
}
