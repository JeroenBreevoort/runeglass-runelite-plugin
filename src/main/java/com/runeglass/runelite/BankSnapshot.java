package com.runeglass.runelite;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class BankSnapshot
{
	static final int MAX_ITEMS = 2_048;
	private final String snapshotId = UUID.randomUUID().toString();
	private final String observedAt;
	private final List<BankItem> items;

	BankSnapshot(Instant observedAt, List<BankItem> items)
	{
		if (items.size() > MAX_ITEMS) throw new IllegalArgumentException("Bank is too large");
		this.observedAt = observedAt.toString();
		this.items = List.copyOf(items);
	}

	String getSnapshotId() { return snapshotId; }
	String getObservedAt() { return observedAt; }
	List<BankItem> getItems() { return items; }

	static Map<String, Object> payload(SyncContext context, String connectionId, BankSnapshot snapshot)
	{
		Map<String, Object> payload = SemanticSnapshotPayload.create(context, connectionId,
			snapshot.snapshotId, snapshot.observedAt, "items", snapshot.items);
		payload.put("consentVersion", 1);
		return payload;
	}
}
