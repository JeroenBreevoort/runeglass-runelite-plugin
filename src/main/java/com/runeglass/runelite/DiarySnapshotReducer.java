package com.runeglass.runelite;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

final class DiarySnapshotReducer
{
	private static final long MIN_CAPTURE_TICKS = 50;
	private static final long QUIET_TICKS = 3;
	private static final long MAX_DIRTY_TICKS = 10;
	private static final int NIGHTMARE_ZONE_DIARY_POINTS = 800_000;
	private long tick;
	private long lastCapture = -MIN_CAPTURE_TICKS;
	private long dirtySince;
	private long lastChange;
	private boolean dirty = true;
	private Map<String, Object> lastProgress;
	private Map<String, Object> lastFacts;

	void onVariableChanged(int varp)
	{
		if (varp != net.runelite.api.gameval.VarPlayerID.NZONE_REWARDPOINTS) markDirty();
	}

	void markDirty()
	{
		if (!dirty) dirtySince = tick;
		dirty = true;
		lastChange = tick;
	}

	boolean shouldCapture()
	{
		tick++;
		if (!dirty || tick - lastCapture < MIN_CAPTURE_TICKS
			|| (tick - lastChange < QUIET_TICKS && tick - dirtySince < MAX_DIRTY_TICKS)) return false;
		dirty = false;
		lastCapture = tick;
		return true;
	}

	Optional<DiarySnapshot> observe(Instant observedAt, List<Map<String, Object>> tiers)
	{
		return observe(observedAt, tiers, java.util.Collections.emptyMap());
	}

	Optional<DiarySnapshot> observe(Instant observedAt, List<Map<String, Object>> tiers, Map<String, Object> facts)
	{
		DiarySnapshot snapshot = new DiarySnapshot(observedAt, tiers, facts);
		Map<String, Object> factsKey = changeKey(snapshot.getFacts());
		if (snapshot.getProgress().equals(lastProgress) && factsKey.equals(lastFacts)) return Optional.empty();
		lastProgress = snapshot.getProgress();
		lastFacts = factsKey;
		return Optional.of(snapshot);
	}

	DiarySnapshot observeManual(Instant observedAt, List<Map<String, Object>> tiers)
	{
		return observeManual(observedAt, tiers, java.util.Collections.emptyMap());
	}

	DiarySnapshot observeManual(Instant observedAt, List<Map<String, Object>> tiers, Map<String, Object> facts)
	{
		DiarySnapshot snapshot = new DiarySnapshot(observedAt, tiers, facts);
		lastProgress = snapshot.getProgress();
		lastFacts = changeKey(snapshot.getFacts());
		return snapshot;
	}

	private static Map<String, Object> changeKey(Map<String, Object> facts)
	{
		Object points = facts.get("nightmareZonePoints");
		if (!(points instanceof Integer)) return facts;
		Map<String, Object> key = new LinkedHashMap<>(facts);
		key.put("nightmareZonePoints", (Integer) points >= NIGHTMARE_ZONE_DIARY_POINTS);
		return key;
	}

	void reset()
	{
		tick = 0;
		lastCapture = -MIN_CAPTURE_TICKS;
		dirtySince = 0;
		lastChange = 0;
		dirty = true;
		lastProgress = null;
		lastFacts = null;
	}
}
