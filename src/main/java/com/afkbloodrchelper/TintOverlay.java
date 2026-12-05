package com.afkbloodrchelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Area;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Tints the entire client canvas, including the inventory, chatbox and minimap.
 * <p>
 * The old plugin drew this after the inventory widget layer, so anything rendered later
 * (the side panel around the inventory, tabs, etc.) was left untinted. Drawing it after the
 * top-level interface (ABOVE_WIDGETS) covers every interface, while tooltips, the right-click
 * menu and positioned overlay panels still draw on top of it.
 */
class TintOverlay extends Overlay
{
	private final Client client;
	private final AfkBloodRcHelperPlugin plugin;
	private final AfkBloodRcHelperConfig config;

	@Inject
	private TintOverlay(Client client, AfkBloodRcHelperPlugin plugin, AfkBloodRcHelperConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		// Draw after other dynamic overlays in this layer so they're tinted too. Positioned
		// overlays and tooltips always draw after dynamic ones.
		setPriority(PRIORITY_HIGHEST);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Color color = plugin.isInArea() ? plugin.currentTintColor() : null;
		if (color != null)
		{
			tint(graphics, color);
		}
		return null;
	}

	private void tint(Graphics2D graphics, Color color)
	{
		graphics.setColor(color);
		Rectangle canvas = new Rectangle(0, 0, client.getCanvasWidth(), client.getCanvasHeight());
		Rectangle inventory = config.inventoryTint().tints(plugin.getStage()) ? null : inventoryBounds();
		if (inventory == null)
		{
			graphics.fill(canvas);
			return;
		}
		Area area = new Area(canvas);
		area.subtract(new Area(inventory));
		graphics.fill(area);
	}

	/** Bounds of the inventory item grid, or null when the inventory tab isn't showing. */
	private Rectangle inventoryBounds()
	{
		Widget inventory = client.getWidget(InterfaceID.Inventory.ITEMS);
		if (inventory == null || inventory.isHidden())
		{
			return null;
		}
		Rectangle bounds = inventory.getBounds();
		return bounds.isEmpty() ? null : bounds;
	}
}
