package com.runeglass.runelite;

import java.time.Instant;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class AccountModeTrackerTest
{
	private static final Instant START = Instant.parse("2026-11-03T10:00:00Z");

	private final AccountModeTracker tracker = new AccountModeTracker();

	@Test
	public void firstObservationWaitsForAStableModeThenReportsFreshly()
	{
		assertFalse(tracker.observe(AccountMode.REGULAR, START).isPresent());
		assertFalse(tracker.observe(AccountMode.GROUP_IRONMAN, START.plusMillis(600)).isPresent());
		AccountModeObservation first = tracker.observe(AccountMode.GROUP_IRONMAN, START.plusMillis(1_200)).get();

		assertSame(AccountMode.GROUP_IRONMAN, first.getMode());
		assertSame(AccountModeObservation.Trigger.FIRST, first.getTrigger());
		assertEquals(START.plusMillis(1_200), first.getObservedAt());
		assertTrue(first.isUrgent());
		assertFalse(tracker.observe(AccountMode.GROUP_IRONMAN, START.plusSeconds(2)).isPresent());
	}

	@Test
	public void midSessionTransitionsAreReportedOnceStable()
	{
		stableFirst(AccountMode.HARDCORE_GROUP_IRONMAN);
		assertFalse(tracker.observe(AccountMode.GROUP_IRONMAN, START.plusSeconds(30)).isPresent());
		AccountModeObservation change = tracker.observe(AccountMode.GROUP_IRONMAN, START.plusSeconds(31)).get();

		assertSame(AccountModeObservation.Trigger.CHANGE, change.getTrigger());
		assertSame(AccountMode.GROUP_IRONMAN, change.getMode());
		assertTrue(change.isUrgent());
		assertFalse(tracker.observe(AccountMode.GROUP_IRONMAN, START.plusSeconds(32)).isPresent());
	}

	@Test
	public void aSingleTickFlickerIsNotReported()
	{
		stableFirst(AccountMode.IRONMAN);
		assertFalse(tracker.observe(AccountMode.REGULAR, START.plusSeconds(10)).isPresent());
		assertFalse(tracker.observe(AccountMode.IRONMAN, START.plusSeconds(11)).isPresent());
		assertFalse(tracker.observe(AccountMode.IRONMAN, START.plusSeconds(12)).isPresent());
	}

	@Test
	public void manualSyncReportsAFreshObservationOfTheCurrentStableMode()
	{
		AccountModeObservation first = stableFirst(AccountMode.UNRANKED_GROUP_IRONMAN);
		tracker.requestManual();
		AccountModeObservation manual = tracker.observe(AccountMode.UNRANKED_GROUP_IRONMAN, START.plusSeconds(20)).get();

		assertSame(AccountModeObservation.Trigger.MANUAL, manual.getTrigger());
		assertNotEquals(first.getSnapshotId(), manual.getSnapshotId());
		assertEquals(START.plusSeconds(20), manual.getObservedAt());
		assertFalse(tracker.observe(AccountMode.UNRANKED_GROUP_IRONMAN, START.plusSeconds(21)).isPresent());
	}

	@Test
	public void manualSyncDuringATransitionWaitsForTheNewModeToSettle()
	{
		stableFirst(AccountMode.IRONMAN);
		tracker.requestManual();
		assertFalse(tracker.observe(AccountMode.REGULAR, START.plusSeconds(5)).isPresent());
		AccountModeObservation settled = tracker.observe(AccountMode.REGULAR, START.plusSeconds(6)).get();

		assertSame(AccountMode.REGULAR, settled.getMode());
		assertSame(AccountModeObservation.Trigger.CHANGE, settled.getTrigger());
	}

	@Test
	public void heartbeatRefreshesTheObservationEveryFiveMinutes()
	{
		AccountModeObservation first = stableFirst(AccountMode.ULTIMATE);
		Instant beforeDue = first.getObservedAt().plus(AccountModeTracker.HEARTBEAT_INTERVAL).minusMillis(1);
		assertFalse(tracker.observe(AccountMode.ULTIMATE, beforeDue).isPresent());
		Instant due = first.getObservedAt().plus(AccountModeTracker.HEARTBEAT_INTERVAL);
		AccountModeObservation heartbeat = tracker.observe(AccountMode.ULTIMATE, due).get();

		assertSame(AccountModeObservation.Trigger.HEARTBEAT, heartbeat.getTrigger());
		assertFalse(heartbeat.isUrgent());
		assertEquals(due, heartbeat.getObservedAt());
		assertFalse(tracker.observe(AccountMode.ULTIMATE, due.plusSeconds(1)).isPresent());
	}

	@Test
	public void aClockMovingBackwardsRefreshesInsteadOfStallingTheHeartbeat()
	{
		stableFirst(AccountMode.REGULAR);
		Optional<AccountModeObservation> observation = tracker.observe(AccountMode.REGULAR, START.minusSeconds(60));
		assertSame(AccountModeObservation.Trigger.HEARTBEAT, observation.get().getTrigger());
	}

	@Test
	public void resetForgetsThePreviousSessionsModeSoNothingStaleIsReportedAsCurrent()
	{
		stableFirst(AccountMode.HARDCORE);
		tracker.requestManual();
		tracker.reset();
		assertFalse(tracker.observe(AccountMode.IRONMAN, START.plusSeconds(60)).isPresent());
		AccountModeObservation first = tracker.observe(AccountMode.IRONMAN, START.plusSeconds(61)).get();
		assertSame(AccountModeObservation.Trigger.FIRST, first.getTrigger());
		assertSame(AccountMode.IRONMAN, first.getMode());
		assertFalse(tracker.observe(AccountMode.IRONMAN, START.plusSeconds(62)).isPresent());
	}

	@Test
	public void unknownModesAreReportedRatherThanGuessed()
	{
		AccountModeObservation first = stableFirst(AccountMode.fromVarbit(9));
		assertSame(AccountMode.UNKNOWN, first.getMode());
	}

	private AccountModeObservation stableFirst(AccountMode mode)
	{
		assertFalse(tracker.observe(mode, START.minusMillis(600)).isPresent());
		AccountModeObservation first = tracker.observe(mode, START).get();
		assertSame(AccountModeObservation.Trigger.FIRST, first.getTrigger());
		return first;
	}
}
