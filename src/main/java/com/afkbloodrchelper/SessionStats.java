package com.afkbloodrchelper;

import lombok.Value;

/**
 * Tracks session statistics for blood runecrafting (runes crafted, XP, profit, trips, and active time).
 */
final class SessionStats
{
	private static final long MILLIS_PER_HOUR = 3_600_000L;

	private boolean started;
	private long accumulatedMillis;
	private long activeSegmentStartMillis = -1;
	private long runesCrafted;
	private long rcXpGained;
	private int trips;
	private int binds;

	private int lastRcXp = -1;
	private int previousTotalRunes = -1;
	private int pendingBindTicks;

	@Value
	static class Snapshot
	{
		boolean started;
		long elapsedMillis;
		long runesCrafted;
		long runesPerHour;
		long profit;
		long profitPerHour;
		long rcXpGained;
		long rcXpPerHour;
		int trips;
		long tripsPerHour;
		int binds;
	}

	synchronized void update(
		InventoryState previous,
		InventoryState current,
		int totalBloodRunes,
		int currentRcXp,
		boolean inArea,
		long nowMillis)
	{
		if (currentRcXp >= 0)
		{
			if (lastRcXp >= 0 && inArea && currentRcXp > lastRcXp)
			{
				rcXpGained += currentRcXp - lastRcXp;
				ensureActive(nowMillis);
			}
			lastRcXp = currentRcXp;
		}

		if (!inArea || current == null)
		{
			return;
		}

		if (previous != null)
		{
			if (isRcActivity(previous, current))
			{
				ensureActive(nowMillis);
			}

			if (TripState.bound(previous, current))
			{
				binds++;
				if (current.getDark() == 0 && current.getFragments() == 0)
				{
					trips++;
				}
				pendingBindTicks = 2;
			}
		}

		if (pendingBindTicks > 0)
		{
			if (previousTotalRunes >= 0 && totalBloodRunes > previousTotalRunes)
			{
				runesCrafted += totalBloodRunes - previousTotalRunes;
				pendingBindTicks = 0;
			}
			else
			{
				pendingBindTicks--;
			}
		}

		previousTotalRunes = totalBloodRunes;
	}

	private static boolean isRcActivity(InventoryState previous, InventoryState current)
	{
		return current.getDense() > previous.getDense()
			|| current.getDark() < previous.getDark()
			|| TripState.venerated(previous, current)
			|| TripState.bound(previous, current)
			|| TripState.finishedChiseling(previous, current);
	}

	private void ensureActive(long nowMillis)
	{
		if (!started)
		{
			started = true;
			accumulatedMillis = 0;
			activeSegmentStartMillis = nowMillis;
		}
		else if (activeSegmentStartMillis < 0)
		{
			activeSegmentStartMillis = nowMillis;
		}
	}

	synchronized void pause(long nowMillis)
	{
		if (activeSegmentStartMillis >= 0)
		{
			accumulatedMillis += Math.max(0, nowMillis - activeSegmentStartMillis);
			activeSegmentStartMillis = -1;
		}
		previousTotalRunes = -1;
		lastRcXp = -1;
		pendingBindTicks = 0;
	}

	synchronized void resume(long nowMillis)
	{
		if (started && activeSegmentStartMillis < 0)
		{
			activeSegmentStartMillis = nowMillis;
		}
	}

	synchronized void reset(int currentRcXp, int currentTotalRunes)
	{
		started = false;
		accumulatedMillis = 0;
		activeSegmentStartMillis = -1;
		runesCrafted = 0;
		rcXpGained = 0;
		trips = 0;
		binds = 0;
		pendingBindTicks = 0;
		lastRcXp = currentRcXp;
		previousTotalRunes = currentTotalRunes;
	}

	synchronized void reset()
	{
		reset(-1, -1);
	}

	synchronized Snapshot snapshot(long nowMillis, long bloodRunePrice)
	{
		long elapsed = accumulatedMillis;
		if (activeSegmentStartMillis >= 0)
		{
			elapsed += Math.max(0, nowMillis - activeSegmentStartMillis);
		}
		long safePrice = Math.max(0L, bloodRunePrice);
		long profit = runesCrafted * safePrice;
		return new Snapshot(
			started,
			elapsed,
			runesCrafted,
			perHour(runesCrafted, elapsed),
			profit,
			perHour(profit, elapsed),
			rcXpGained,
			perHour(rcXpGained, elapsed),
			trips,
			perHour(trips, elapsed),
			binds
		);
	}

	static long perHour(long amount, long elapsedMillis)
	{
		if (amount <= 0 || elapsedMillis <= 0)
		{
			return 0;
		}
		return Math.round((double) amount * MILLIS_PER_HOUR / elapsedMillis);
	}

	static String formatDuration(long millis)
	{
		long totalSeconds = Math.max(0L, millis / 1000L);
		long hours = totalSeconds / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;
		if (hours > 0)
		{
			return String.format("%d:%02d:%02d", hours, minutes, seconds);
		}
		return String.format("%d:%02d", minutes, seconds);
	}
}
