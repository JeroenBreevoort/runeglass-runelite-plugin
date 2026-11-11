package com.runeglass.runelite;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

final class AccountModeTracker
{
	static final int STABLE_TICKS = 2;
	static final Duration HEARTBEAT_INTERVAL = Duration.ofMinutes(5);

	private AccountMode candidate;
	private int candidateTicks;
	private AccountMode lastReported;
	private Instant lastReportedAt;
	private boolean manualRequested;

	void reset()
	{
		candidate = null;
		candidateTicks = 0;
		lastReported = null;
		lastReportedAt = null;
		manualRequested = false;
	}

	void requestManual()
	{
		manualRequested = true;
	}

	Optional<AccountModeObservation> observe(AccountMode mode, Instant now)
	{
		Objects.requireNonNull(mode, "mode");
		Objects.requireNonNull(now, "now");
		if (mode == candidate)
		{
			candidateTicks = Math.min(candidateTicks + 1, STABLE_TICKS);
		}
		else
		{
			candidate = mode;
			candidateTicks = 1;
		}
		if (candidateTicks < STABLE_TICKS)
		{
			return Optional.empty();
		}

		final AccountModeObservation.Trigger trigger;
		if (lastReported == null)
		{
			trigger = AccountModeObservation.Trigger.FIRST;
		}
		else if (mode != lastReported)
		{
			trigger = AccountModeObservation.Trigger.CHANGE;
		}
		else if (manualRequested)
		{
			trigger = AccountModeObservation.Trigger.MANUAL;
		}
		else if (heartbeatDue(now))
		{
			trigger = AccountModeObservation.Trigger.HEARTBEAT;
		}
		else
		{
			return Optional.empty();
		}
		manualRequested = false;
		lastReported = mode;
		lastReportedAt = now;
		return Optional.of(new AccountModeObservation(now, mode, trigger));
	}

	private boolean heartbeatDue(Instant now)
	{
		Duration elapsed = Duration.between(lastReportedAt, now);
		return elapsed.isNegative() || elapsed.compareTo(HEARTBEAT_INTERVAL) >= 0;
	}
}
