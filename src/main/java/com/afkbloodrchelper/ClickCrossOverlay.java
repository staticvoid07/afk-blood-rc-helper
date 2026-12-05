package com.afkbloodrchelper;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Redraws the game's yellow/red click cross on top of the screen tint and the next-action
 * highlight. The game draws it inside the viewport, under both, so it would otherwise be covered.
 */
class ClickCrossOverlay extends Overlay
{
	/** The game advances the cross by 20 per client cycle, shows frame state / 100 and hides it at 400. */
	private static final int CROSS_CYCLES_PER_FRAME = 5;
	private static final int CROSS_FRAMES = 4;

	private final Client client;
	private final AfkBloodRcHelperPlugin plugin;
	private final AfkBloodRcHelperConfig config;

	/** Cross sprites converted once: frames 0-3 are yellow, 4-7 red. */
	private BufferedImage[] crossImages;
	/** Where each frame's pixels sit relative to the click point, as the game draws them. */
	private int[] crossDrawX;
	private int[] crossDrawY;

	@Inject
	private ClickCrossOverlay(Client client, AfkBloodRcHelperPlugin plugin, AfkBloodRcHelperConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;

		setPosition(OverlayPosition.DYNAMIC);
		// Same layer as the next-action highlight (PRIORITY_HIGH), drawn after it.
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(PRIORITY_HIGHEST);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		// This layer is above the right-click menu, which the game's cross never covers.
		if (!plugin.isInArea() || client.isMenuOpen()
			|| !config.redrawClickCross().draws(plugin.currentTintColor() != null))
		{
			return null;
		}

		int frame = (client.getGameCycle() - plugin.getCrossCycle()) / CROSS_CYCLES_PER_FRAME;
		if (plugin.getCrossCycle() < 0 || frame < 0 || frame >= CROSS_FRAMES)
		{
			return null;
		}
		BufferedImage[] images = crossImages();
		if (images == null)
		{
			return null;
		}
		int i = (plugin.isCrossRed() ? CROSS_FRAMES : 0) + frame;
		graphics.drawImage(images[i], plugin.getCrossX() + crossDrawX[i], plugin.getCrossY() + crossDrawY[i], null);
		return null;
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
			int[] drawX = new int[images.length];
			int[] drawY = new int[images.length];
			for (int i = 0; i < images.length; i++)
			{
				SpritePixels sprite = sprites[i];
				if (sprite == null)
				{
					return null;
				}
				images[i] = sprite.toBufferedImage();
				// The game draws the full (untrimmed) sprite centred on the click; the stored
				// pixels start at the sprite's offset within it.
				drawX[i] = sprite.getOffsetX() - sprite.getMaxWidth() / 2;
				drawY[i] = sprite.getOffsetY() - sprite.getMaxHeight() / 2;
			}
			crossDrawX = drawX;
			crossDrawY = drawY;
			crossImages = images;
		}
		return crossImages;
	}
}
