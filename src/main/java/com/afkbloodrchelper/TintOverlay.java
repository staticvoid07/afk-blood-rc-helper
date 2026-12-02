package com.afkbloodrchelper;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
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
 * <p>
 * The game draws its yellow/red click cross inside the viewport, under the tint, so the cross
 * is redrawn here on top of it.
 */
class TintOverlay extends Overlay
{
	/** The game advances the cross by 20 per client cycle, shows frame state / 100 and hides it at 400. */
	private static final int CROSS_CYCLES_PER_FRAME = 5;
	private static final int CROSS_FRAMES = 4;

	private final Client client;
	private final AfkBloodRcHelperPlugin plugin;
	private final AfkBloodRcHelperConfig config;

	/** Cross sprites converted once: frames 0-3 are yellow, 4-7 red. */
	private BufferedImage[] crossImages;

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
		if (!plugin.isInArea() || plugin.isLevelUpOpen() || plugin.isTintPaused())
		{
			return null;
		}

		Color color = null;
		if (plugin.isIdle())
		{
			if (config.idleTint())
			{
				color = plugin.currentIdleTintColor();
			}
		}
		else if (config.activeTint() && (!config.activeTintOnlyMining() || plugin.getStage() == Stage.MINE))
		{
			color = config.activeTintColor();
		}

		if (color != null)
		{
			tint(graphics, color);
			drawClickCross(graphics);
		}
		return null;
	}

	private void drawClickCross(Graphics2D graphics)
	{
		int frame = (client.getGameCycle() - plugin.getCrossCycle()) / CROSS_CYCLES_PER_FRAME;
		if (plugin.getCrossCycle() < 0 || frame < 0 || frame >= CROSS_FRAMES)
		{
			return;
		}
		BufferedImage[] images = crossImages();
		if (images == null)
		{
			return;
		}
		BufferedImage image = images[(plugin.isCrossRed() ? CROSS_FRAMES : 0) + frame];
		graphics.drawImage(image, plugin.getCrossX() - image.getWidth() / 2, plugin.getCrossY() - image.getHeight() / 2, null);
	}

	private BufferedImage[] crossImages()
	{
		if (crossImages == null)
		{
			SpritePixels[] sprites = client.getCrossSprites();
			if (sprites == null || sprites.length < CROSS_FRAMES * 2)
			{
				return null;
			}
			BufferedImage[] images = new BufferedImage[CROSS_FRAMES * 2];
			for (int i = 0; i < images.length; i++)
			{
				if (sprites[i] == null)
				{
					return null;
				}
				images[i] = sprites[i].toBufferedImage();
			}
			crossImages = images;
		}
		return crossImages;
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
