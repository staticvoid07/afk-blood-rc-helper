package com.afkbloodrchelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import static net.runelite.api.MenuAction.RUNELITE_OVERLAY;
import static net.runelite.api.MenuAction.RUNELITE_OVERLAY_CONFIG;
import net.runelite.client.ui.overlay.OverlayLayer;
import static net.runelite.client.ui.overlay.OverlayManager.OPTION_CONFIGURE;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;
import net.runelite.client.util.QuantityFormatter;

/**
 * Overlay panel displaying blood runecrafting session statistics with a right-click reset option.
 */
class StatsOverlay extends OverlayPanel
{
	private static final Color TITLE_COLOR = new Color(70, 140, 255);
	private static final String OPTION_RESET = "Reset session";
	private static final String TARGET_OVERLAY = "Blood RC stats";

	private final AfkBloodRcHelperPlugin plugin;
	private final AfkBloodRcHelperConfig config;

	@Inject
	private StatsOverlay(AfkBloodRcHelperPlugin plugin, AfkBloodRcHelperConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;

		setPosition(OverlayPosition.TOP_LEFT);
		// Above the full-screen tint (which draws on ABOVE_WIDGETS), so the panel stays untinted.
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(PRIORITY_LOW);
		addMenuEntry(RUNELITE_OVERLAY_CONFIG, OPTION_CONFIGURE, TARGET_OVERLAY);
		addMenuEntry(RUNELITE_OVERLAY, OPTION_RESET, TARGET_OVERLAY, e -> plugin.resetStatsSession());
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showStats())
		{
			return null;
		}
		if (config.statsOnlyInArea() && !plugin.isInArea())
		{
			return null;
		}

		buildPanel();
		return super.render(graphics);
	}

	private void buildPanel()
	{
		panelComponent.getChildren().clear();
		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Blood RC Stats")
			.color(TITLE_COLOR)
			.build());

		SessionStats.Snapshot stats = plugin.getStatsSnapshot();

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Time:")
			.right(SessionStats.formatDuration(stats.getElapsedMillis()))
			.build());

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Runes:")
			.right(formatRate(stats.getRunesCrafted(), stats.getRunesPerHour()))
			.build());

		if (config.statsShowProfit())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Profit:")
				.right(formatRate(stats.getProfit(), stats.getProfitPerHour()))
				.build());
		}

		if (config.statsShowXp())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("RC XP:")
				.right(formatRate(stats.getRcXpGained(), stats.getRcXpPerHour()))
				.build());
		}

		if (config.statsShowTrips())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Trips:")
				.right(formatRate(stats.getTrips(), stats.getTripsPerHour()))
				.build());
		}
	}

	private static String formatRate(long total, long perHour)
	{
		return QuantityFormatter.quantityToStackSize(total)
			+ " (" + QuantityFormatter.quantityToStackSize(perHour) + "/hr)";
	}
}
