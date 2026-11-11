package com.runeglass.runelite;

import java.util.Objects;

final class BankItem
{
	private final int slot;
	private final int itemId;
	private final String itemName;
	private final int quantity;
	private final boolean members;
	private final boolean tradeable;
	private final boolean geTradeable;
	private final boolean stackable;
	private final int highAlch;

	BankItem(int slot, int itemId, String itemName, int quantity, boolean members,
		boolean tradeable, boolean geTradeable, boolean stackable, int highAlch)
	{
		if (slot < 0 || slot >= BankSnapshot.MAX_ITEMS || itemId < 0 || quantity <= 0
			|| itemName == null || itemName.isBlank() || itemName.length() > 80
			|| !itemName.equals(itemName.strip())
			|| Character.isSpaceChar(itemName.charAt(0)) || Character.isSpaceChar(itemName.charAt(itemName.length() - 1))
			|| itemName.codePoints().anyMatch(character -> Character.isISOControl(character)
				|| Character.getType(character) == Character.FORMAT || character == '<' || character == '>')
			|| highAlch < 0)
		{
			throw new IllegalArgumentException("Invalid bank item");
		}
		this.slot = slot;
		this.itemId = itemId;
		this.itemName = itemName;
		this.quantity = quantity;
		this.members = members;
		this.tradeable = tradeable;
		this.geTradeable = geTradeable;
		this.stackable = stackable;
		this.highAlch = highAlch;
	}

	int getSlot() { return slot; }
	int getItemId() { return itemId; }
	String getItemName() { return itemName; }
	int getQuantity() { return quantity; }

	@Override
	public boolean equals(Object other)
	{
		if (!(other instanceof BankItem)) return false;
		BankItem item = (BankItem) other;
		return slot == item.slot && itemId == item.itemId && quantity == item.quantity
			&& members == item.members && tradeable == item.tradeable && geTradeable == item.geTradeable
			&& stackable == item.stackable && highAlch == item.highAlch && itemName.equals(item.itemName);
	}

	@Override
	public int hashCode()
	{
		return Objects.hash(slot, itemId, itemName, quantity, members, tradeable, geTradeable, stackable, highAlch);
	}
}
