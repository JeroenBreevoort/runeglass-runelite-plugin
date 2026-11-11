package com.runeglass.runelite;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import org.junit.Test;
import static org.junit.Assert.*;

public class BankSnapshotReaderTest
{
	@Test
	public void readsEveryContainerSlotWithoutDependingOnSelectedTabOrSearch()
	{
		List<BankItem> items = BankSnapshotReader.read(new Item[]{new Item(-1, 0), new Item(4151, 4),
			new Item(-1, 0), new Item(21907, 1)}, id -> definition(id, id == 4151 ? "Abyssal whip" : "Vorkath's head", false));
		assertEquals(2, items.size());
		assertEquals(1, items.get(0).getSlot());
		assertEquals(3, items.get(1).getSlot());
		assertEquals("Vorkath's head", items.get(1).getItemName());
	}

	@Test
	public void ignoresEmptySlotsZeroQuantitiesAndPlaceholders()
	{
		List<BankItem> items = BankSnapshotReader.read(new Item[]{new Item(-1, 0), new Item(123, 0), new Item(124, 1)},
			id -> { assertEquals(124, id); return definition(id, "Placeholder", true); });
		assertTrue(items.isEmpty());
	}

	@Test
	public void itemZeroIsDwarfRemainsRatherThanAnEmptySlot()
	{
		List<BankItem> items = BankSnapshotReader.read(new Item[]{new Item(0, 1)},
			id -> definition(id, "Dwarf remains", false));
		assertEquals(1, items.size());
		assertEquals(0, items.get(0).getItemId());
	}

	@Test
	public void preservesObservedVariantAndMaximumStack()
	{
		List<BankItem> items = BankSnapshotReader.read(new Item[]{new Item(4710, Integer.MAX_VALUE)},
			id -> definition(id, "<col=ff00ff>Ahrim's staff</col>", false));
		assertEquals(4710, items.get(0).getItemId());
		assertEquals(Integer.MAX_VALUE, items.get(0).getQuantity());
		assertEquals("Ahrim's staff", items.get(0).getItemName());
	}

	@Test
	public void rejectsIncompleteOrInvalidContainersInsteadOfPublishingAPartialBank()
	{
		assertThrows(IllegalArgumentException.class, () -> BankSnapshotReader.read(null, id -> null));
		assertThrows(IllegalArgumentException.class, () -> BankSnapshotReader.read(new Item[]{null}, id -> null));
		assertThrows(IllegalArgumentException.class, () -> BankSnapshotReader.read(new Item[]{new Item(1, 1)}, id -> null));
		assertThrows(IllegalArgumentException.class, () -> BankSnapshotReader.read(new Item[]{new Item(1, -1)},
			id -> definition(id, "Broken", false)));
		assertThrows(IllegalArgumentException.class, () -> BankSnapshotReader.read(new Item[BankSnapshot.MAX_ITEMS + 1], id -> null));
	}

	@Test
	public void maximumBankRemainsWithinTheWireLimit()
	{
		Item[] container = new Item[BankSnapshot.MAX_ITEMS];
		for (int index = 0; index < container.length; index++) container[index] = new Item(index + 1, Integer.MAX_VALUE);
		List<BankItem> items = BankSnapshotReader.read(container, id -> definition(id, "Item " + id, false));
		assertEquals(BankSnapshot.MAX_ITEMS, items.size());
		assertTrue(new Gson().toJson(items).getBytes(StandardCharsets.UTF_8).length < 512 * 1024 - 1024);
	}

	@Test
	public void malformedNamesCannotPauseTransportWithAServerRejectedSnapshot()
	{
		for (String name : List.of(" ", "A".repeat(81), "Coins\u200b", "Coins\n", " Coins", "Coins\u00a0"))
		{
			assertThrows(name, IllegalArgumentException.class,
				() -> new BankItem(0, 995, name, 1, false, true, false, true, 0));
		}
	}

	@Test
	public void payloadIncludesConsentAndUsefulUntradeableMetadataWithoutIdentitySecrets()
	{
		List<BankItem> items = BankSnapshotReader.read(new Item[]{new Item(21907, 1)},
			id -> definition(id, "Vorkath's head", false));
		Map<String, Object> payload = BankSnapshot.payload(new SyncContext(
			"0b54873e-c169-4de7-9bd0-abc879f84d2f", "Fixture", "regular", "standard", "1.2.0", "1.13.3", 231),
			"pcn_" + "c".repeat(43), new BankSnapshot(Instant.parse("2026-10-30T12:00:00Z"), items));
		JsonObject json = new Gson().toJsonTree(payload).getAsJsonObject();
		assertEquals(1, json.get("consentVersion").getAsInt());
		JsonObject item = json.getAsJsonArray("items").get(0).getAsJsonObject();
		assertFalse(item.get("geTradeable").getAsBoolean());
		assertEquals(1, item.get("quantity").getAsInt());
		assertTrue(item.get("members").getAsBoolean());
		assertEquals(0, item.get("highAlch").getAsInt());
		assertFalse(json.has("accountHash"));
		assertFalse(json.has("userId"));
		assertFalse(json.has("credential"));
	}

	static ItemComposition definition(int id, String name, boolean placeholder)
	{
		return (ItemComposition) Proxy.newProxyInstance(ItemComposition.class.getClassLoader(),
			new Class<?>[]{ItemComposition.class}, (proxy, method, args) ->
			{
				switch (method.getName())
				{
					case "getId": return id;
					case "getMembersName": return name;
					case "getPlaceholderTemplateId": return placeholder ? 14401 : -1;
					case "isMembers": return true;
					case "isTradeable":
					case "isGeTradeable": return id != 21907;
					case "isStackable": return false;
					case "getHaPrice": return 0;
					default: throw new AssertionError("Unexpected definition read " + method.getName());
				}
			});
	}
}
