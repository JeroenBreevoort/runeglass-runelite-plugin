package com.runeglass.runelite;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.client.util.Text;

final class BankSnapshotReader
{
	private BankSnapshotReader() {}

	static List<BankItem> read(Item[] container, IntFunction<ItemComposition> definitions)
	{
		if (container == null || container.length > BankSnapshot.MAX_ITEMS)
			throw new IllegalArgumentException("Invalid bank container");
		List<BankItem> items = new ArrayList<>();
		for (int slot = 0; slot < container.length; slot++)
		{
			Item item = container[slot];
			if (item == null) throw new IllegalArgumentException("Incomplete bank container");
			if (item.getId() < 0 || item.getQuantity() == 0) continue;
			ItemComposition definition = definitions.apply(item.getId());
			if (definition == null) throw new IllegalArgumentException("Missing bank item definition");
			if (definition.getPlaceholderTemplateId() != -1) continue;
			String name = definition.getMembersName();
			if (name == null) throw new IllegalArgumentException("Missing bank item name");
			items.add(new BankItem(slot, item.getId(), Text.removeTags(name).trim(), item.getQuantity(),
				definition.isMembers(), definition.isTradeable(), definition.isGeTradeable(),
				definition.isStackable(), definition.getHaPrice()));
		}
		return List.copyOf(items);
	}
}
