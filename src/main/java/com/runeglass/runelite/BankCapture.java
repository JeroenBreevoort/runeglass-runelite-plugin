package com.runeglass.runelite;

import java.util.List;
import java.util.Optional;

final class BankCapture
{
	private BankSnapshot confirmed;
	private BankSnapshot awaitingOpen;
	private List<BankItem> lastItems;

	void observe(BankSnapshot snapshot, boolean bankVisible)
	{
		if (bankVisible)
		{
			confirmed = snapshot;
			awaitingOpen = null;
		}
		else
		{
			awaitingOpen = snapshot;
		}
	}

	void opened()
	{
		lastItems = null;
	}

	void closed()
	{
		lastItems = null;
		awaitingOpen = null;
	}

	Optional<BankSnapshot> poll(boolean bankVisible)
	{
		if (bankVisible && awaitingOpen != null) confirmed = awaitingOpen;
		awaitingOpen = null;
		BankSnapshot snapshot = confirmed;
		confirmed = null;
		if (!bankVisible) lastItems = null;
		if (snapshot == null || snapshot.getItems().equals(lastItems)) return Optional.empty();
		if (bankVisible) lastItems = snapshot.getItems();
		return Optional.of(snapshot);
	}

	void reset()
	{
		confirmed = null;
		awaitingOpen = null;
		lastItems = null;
	}
}
