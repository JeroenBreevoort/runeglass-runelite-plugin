package com.runeglass.runelite;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

final class AccountModeObservation
{
	enum Trigger
	{
		FIRST,
		CHANGE,
		MANUAL,
		HEARTBEAT
	}

	private final String snapshotId;
	private final Instant observedAt;
	private final AccountMode mode;
	private final Trigger trigger;

	AccountModeObservation(Instant observedAt, AccountMode mode, Trigger trigger)
	{
		this(UUID.randomUUID().toString(), observedAt, mode, trigger);
	}

	AccountModeObservation(String snapshotId, Instant observedAt, AccountMode mode, Trigger trigger)
	{
		this.snapshotId = UUID.fromString(Objects.requireNonNull(snapshotId, "snapshotId")).toString();
		this.observedAt = Objects.requireNonNull(observedAt, "observedAt");
		this.mode = Objects.requireNonNull(mode, "mode");
		this.trigger = Objects.requireNonNull(trigger, "trigger");
	}

	String getSnapshotId()
	{
		return snapshotId;
	}

	Instant getObservedAt()
	{
		return observedAt;
	}

	AccountMode getMode()
	{
		return mode;
	}

	Trigger getTrigger()
	{
		return trigger;
	}

	boolean isUrgent()
	{
		return trigger != Trigger.HEARTBEAT;
	}
}
