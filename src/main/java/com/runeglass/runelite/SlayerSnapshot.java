package com.runeglass.runelite;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class SlayerSnapshot
{
	static final String PATH = "runelite/v1/slayer";
	private final String snapshotId = UUID.randomUUID().toString();
	private final Instant observedAt;
	private final Map<String, Object> slayer = new LinkedHashMap<>();

	SlayerSnapshot(Instant observedAt, Task task, int streak, int points, Map<String, List<String>> lists)
	{
		this.observedAt = observedAt;
		if (task != null) slayer.put("task", task.toPayload());
		slayer.put("streak", streak);
		slayer.put("points", points);
		slayer.putAll(lists);
	}

	static Map<String, Object> payload(SyncContext context, String connectionId, SlayerSnapshot snapshot)
	{
		Map<String, Object> payload = SemanticSnapshotPayload.create(context, connectionId,
			snapshot.snapshotId, snapshot.observedAt.toString(), "slayer", snapshot.slayer);
		payload.put("consentVersion", 4);
		return payload;
	}

	static final class Task
	{
		final Map<String, Object> assignment;
		final int remaining;
		final int assigned;

		Task(Map<String, Object> assignment, int remaining, int assigned)
		{
			this.assignment = Map.copyOf(assignment);
			this.remaining = remaining;
			this.assigned = assigned;
		}

		boolean sameAssignment(Task other)
		{
			return other != null && assignment.equals(other.assignment);
		}

		Task completed()
		{
			return new Task(assignment, 0, assigned);
		}

		private Map<String, Object> toPayload()
		{
			Map<String, Object> task = new LinkedHashMap<>(assignment);
			task.put("remaining", remaining);
			task.put("assigned", assigned);
			return task;
		}
	}
}
