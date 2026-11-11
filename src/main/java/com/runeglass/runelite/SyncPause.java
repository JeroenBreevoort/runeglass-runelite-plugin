package com.runeglass.runelite;

enum SyncPause
{
	CHARACTER_MISMATCH,
	UNSUPPORTED_PROFILE,
	CHARACTER_UNAVAILABLE;

	static SyncPause from(SnapshotClient.Failure failure)
	{
		return failure == SnapshotClient.Failure.UNSUPPORTED_PROFILE ? UNSUPPORTED_PROFILE : CHARACTER_MISMATCH;
	}
}
