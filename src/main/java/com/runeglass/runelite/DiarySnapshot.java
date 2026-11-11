package com.runeglass.runelite;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class DiarySnapshot
{
	private final String snapshotId = UUID.randomUUID().toString();
	private final String observedAt;
	private final Map<String, Object> progress;
	private final Map<String, Object> facts;

	DiarySnapshot(Instant observedAt, List<Map<String, Object>> tiers)
	{
		this(observedAt, tiers, Collections.emptyMap());
	}

	DiarySnapshot(Instant observedAt, List<Map<String, Object>> tiers, Map<String, Object> facts)
	{
		this.facts = Collections.unmodifiableMap(new LinkedHashMap<>(facts));
		if (tiers.isEmpty()) throw new IllegalArgumentException("No diary observations available");
		this.observedAt = observedAt.toString();
		Map<String, Object> value = new LinkedHashMap<>();
		value.put("catalogVersion", DiaryCatalog.VERSION);
		value.put("tiers", Collections.unmodifiableList(new ArrayList<>(tiers)));
		progress = Collections.unmodifiableMap(value);
	}

	Map<String, Object> getFacts() { return facts; }

	String getSnapshotId() { return snapshotId; }
	String getObservedAt() { return observedAt; }
	Map<String, Object> getProgress() { return progress; }

	Map<String, Object> toPayload(SyncContext context, String connectionId)
	{
		Map<String, Object> payload = SemanticSnapshotPayload.create(context, connectionId,
			snapshotId, observedAt, "progress", progress);
		payload.put("consentVersion", 2);
		if (!facts.isEmpty()) payload.put("facts", facts);
		return payload;
	}
}
