package com.runeglass.runelite;

import java.time.Instant;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class BankCaptureTest
{
	private static final Instant NOW = Instant.parse("2026-10-30T12:00:00Z");
	private final BankCapture capture = new BankCapture();

	@Test
	public void openingWithoutAFreshContainerNeverInventsASnapshot()
	{
		capture.opened();
		assertFalse(capture.poll(true).isPresent());
		assertFalse(capture.poll(true).isPresent());
	}

	@Test
	public void bankEventMayPrecedeTheVisibleWidgetWithinOneTick()
	{
		BankSnapshot snapshot = bank(20);
		capture.observe(snapshot, false);
		capture.opened();
		assertSame(snapshot, capture.poll(true).get());
	}

	@Test
	public void closedPinAndDepositBoxEventsExpireWithoutPublishing()
	{
		capture.observe(bank(20), false);
		assertFalse(capture.poll(false).isPresent());
		capture.opened();
		assertFalse(capture.poll(true).isPresent());
	}

	@Test
	public void onlyLatestCompleteObservationInATickIsPublished()
	{
		capture.observe(bank(20), true);
		BankSnapshot latest = bank(10);
		capture.observe(latest, true);
		assertSame(latest, capture.poll(true).get());
		assertFalse(capture.poll(true).isPresent());
	}

	@Test
	public void confirmedFinalWithdrawalSurvivesClosingBeforeTheNextTick()
	{
		capture.observe(bank(20), true);
		capture.poll(true);
		BankSnapshot finalObservation = bank(10);
		capture.observe(finalObservation, true);
		capture.closed();
		capture.observe(bank(5), false);
		assertSame(finalObservation, capture.poll(false).get());
		assertFalse(capture.poll(false).isPresent());
	}

	@Test
	public void emptyBankReplacesPreviousContents()
	{
		capture.observe(bank(20), true);
		capture.poll(true);
		BankSnapshot empty = new BankSnapshot(NOW, List.of());
		capture.observe(empty, true);
		assertEquals(0, capture.poll(true).get().getItems().size());
	}

	@Test
	public void reopeningRefreshesObservationTimeEvenWithUnchangedContents()
	{
		capture.observe(bank(20), true);
		capture.poll(true);
		capture.observe(bank(20), true);
		assertFalse(capture.poll(true).isPresent());
		capture.closed();
		capture.opened();
		assertFalse(capture.poll(true).isPresent());
		BankSnapshot fresh = new BankSnapshot(NOW.plusSeconds(30), bank(20).getItems());
		capture.observe(fresh, true);
		assertSame(fresh, capture.poll(true).get());
	}

	@Test
	public void resetForAccountSwitchOrConsentDropsAllUnsentState()
	{
		capture.observe(bank(20), true);
		capture.observe(bank(30), false);
		capture.reset();
		assertFalse(capture.poll(true).isPresent());
		capture.observe(bank(20), true);
		assertTrue(capture.poll(true).isPresent());
	}

	private static BankSnapshot bank(int quantity)
	{
		return new BankSnapshot(NOW, List.of(new BankItem(3, 995, "Coins", quantity,
			false, true, false, true, 0)));
	}
}
