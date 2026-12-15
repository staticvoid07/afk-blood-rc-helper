package com.afkbloodrchelper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class SessionStatsTest
{
	private static InventoryState inv(int dense, int dark, int fragments, int bloodRunes)
	{
		int used = 2 + dense + dark + (fragments > 0 ? 1 : 0) + (bloodRunes > 0 ? 1 : 0);
		return new InventoryState(dense, dark, fragments, 0, 1, Math.max(0, 28 - used), bloodRunes);
	}

	@Test
	public void tracksRunesXpTripsAndRatesAcrossFullLoop()
	{
		SessionStats stats = new SessionStats();
		long t = 1_000_000L;

		// Initial tick in area before any action does not start the clock.
		InventoryState empty = inv(0, 0, 0, 0);
		stats.update(null, empty, 0, 100_000, true, t);
		assertFalse(stats.snapshot(t + 60_000, 200).isStarted());
		assertEquals(0L, stats.snapshot(t + 60_000, 200).getElapsedMillis());

		// Mining dense essence starts the session clock.
		t += 60_000;
		InventoryState mining = inv(1, 0, 0, 0);
		stats.update(empty, mining, 0, 100_000, true, t);
		assertTrue(stats.snapshot(t, 200).isStarted());

		// Non-bind rune change (e.g. withdrawing runes) is ignored.
		InventoryState withdrew = inv(25, 0, 104, 500);
		stats.update(inv(25, 0, 104, 0), withdrew, 500, 100_065, true, t + 60_000);
		assertEquals(0L, stats.snapshot(t + 60_000, 200).getRunesCrafted());
		assertEquals(65L, stats.snapshot(t + 60_000, 200).getRcXpGained());

		// First bind at Blood Altar: +180 runes, dark blocks remain -> 1 bind, 0 completed trips.
		InventoryState beforeFirstBind = inv(0, 25, 104, 500);
		stats.update(withdrew, beforeFirstBind, 500, 100_128, true, t + 120_000);
		InventoryState afterFirstBind = inv(0, 25, 0, 680);
		stats.update(beforeFirstBind, afterFirstBind, 680, 102_603, true, t + 180_000);

		SessionStats.Snapshot mid = stats.snapshot(t + 180_000, 200);
		assertEquals(180L, mid.getRunesCrafted());
		assertEquals(1, mid.getBinds());
		assertEquals(0, mid.getTrips());

		// Final bind: fragments bound on tick T, rune stack updates on tick T+1.
		InventoryState beforeSecondBind = inv(0, 0, 100, 680);
		stats.update(afterFirstBind, beforeSecondBind, 680, 102_603, true, t + 240_000);
		InventoryState afterSecondBindPending = inv(0, 0, 0, 680);
		stats.update(beforeSecondBind, afterSecondBindPending, 680, 104_983, true, t + 240_600);
		InventoryState afterSecondBindRunes = inv(0, 0, 0, 850);
		stats.update(afterSecondBindPending, afterSecondBindRunes, 850, 104_983, true, t + 1_800_000);

		// At t + 1,800,000 (30 minutes elapsed): 350 runes -> 700/hr, 4,983 XP -> 9,966/hr, 1 trip -> 2/hr.
		SessionStats.Snapshot halfHour = stats.snapshot(t + 1_800_000, 200);
		assertEquals(350L, halfHour.getRunesCrafted());
		assertEquals(700L, halfHour.getRunesPerHour());
		assertEquals(70_000L, halfHour.getProfit());
		assertEquals(140_000L, halfHour.getProfitPerHour());
		assertEquals(4_983L, halfHour.getRcXpGained());
		assertEquals(9_966L, halfHour.getRcXpPerHour());
		assertEquals(1, halfHour.getTrips());
		assertEquals(2L, halfHour.getTripsPerHour());
		assertEquals(2, halfHour.getBinds());
	}

	@Test
	public void pauseFreezeElapsedTimeAndResetClearsSession()
	{
		SessionStats stats = new SessionStats();
		InventoryState empty = inv(0, 0, 0, 0);
		InventoryState mining = inv(1, 0, 0, 0);
		stats.update(empty, mining, 0, 50_000, true, 10_000);

		stats.pause(70_000);
		assertEquals(60_000L, stats.snapshot(300_000, 200).getElapsedMillis());

		stats.resume(300_000);
		assertEquals(90_000L, stats.snapshot(330_000, 200).getElapsedMillis());

		stats.reset(55_000, 900);
		SessionStats.Snapshot cleared = stats.snapshot(400_000, 200);
		assertFalse(cleared.isStarted());
		assertEquals(0L, cleared.getElapsedMillis());
		assertEquals(0L, cleared.getRunesCrafted());
		assertEquals(0L, cleared.getRcXpGained());
		assertEquals(0, cleared.getTrips());
	}

	@Test
	public void formatsDurationsWithOptionalHours()
	{
		assertEquals("0:00", SessionStats.formatDuration(0));
		assertEquals("4:05", SessionStats.formatDuration(245_999));
		assertEquals("1:01:09", SessionStats.formatDuration(3_669_000));
	}
}
