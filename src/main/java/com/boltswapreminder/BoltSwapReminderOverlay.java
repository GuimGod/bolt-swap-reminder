/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/** A small movable box, one line high: the icon of the other bolts and the difference. */
class BoltSwapReminderOverlay extends Overlay
{
	/**
	 * The flash: the box changes colour every 20 client cycles (0.4 seconds), as the reminder box of the Plugin Hub's
	 * Thrall Helper does.
	 */
	static final int FLASH_CYCLES = 20;

	private static final int ICON_H = 22;
	private static final int PAD = 3;
	private static final Color BACK = new Color(40, 0, 0, 200);
	private static final Color BETTER_BACK = new Color(0, 40, 0, 200);
	private static final Color BETTER = new Color(60, 220, 60);
	private static final Color NOT_YET = new Color(220, 60, 60);

	private final BoltSwapReminderPlugin plugin;
	private final ItemManager itemManager;
	private final Client client;
	private final BoltSwapReminderConfig config;

	@Inject
	BoltSwapReminderOverlay(BoltSwapReminderPlugin plugin, ItemManager itemManager, Client client, BoltSwapReminderConfig config)
	{
		this.plugin = plugin;
		this.itemManager = itemManager;
		this.client = client;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	/**
	 * Whether the box shows the flash colour now: only with the option on, in a fight, while the other bolts are the better
	 * ones, and on every other stretch of {@link #FLASH_CYCLES} client cycles.
	 */
	static boolean flashNow(BoltSwapReminderPlugin.Reminder reminder, boolean flash, int gameCycle)
	{
		return flash && reminder.better && reminder.fight && Math.floorMod(gameCycle, 2 * FLASH_CYCLES) >= FLASH_CYCLES;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		BoltSwapReminderPlugin.Reminder reminder = plugin.reminder();
		if (reminder == null)
		{
			return null;
		}
		graphics.setFont(FontManager.getRunescapeFont());
		FontMetrics fm = graphics.getFontMetrics();
		BufferedImage icon = itemManager.getImage(reminder.itemId);
		// bolts that are in the quiver, under the ones in the slot: taking the slot's off switches to them; or in the bolt pouch
		String text = reminder.inQuiver ? reminder.text + " (quiver)" : reminder.inPouch ? reminder.text + " (pouch)" : reminder.text;
		int iconW = icon == null ? 0 : icon.getWidth() * ICON_H / Math.max(1, icon.getHeight());
		int h = Math.max(ICON_H, fm.getHeight()) + 2 * PAD;
		int w = PAD + iconW + (iconW > 0 ? PAD : 0) + fm.stringWidth(text) + PAD;
		// green once the other bolts are the better ones; red while they are still worse and the difference is only shown for information
		Color colour = reminder.better ? BETTER : NOT_YET;
		boolean flashing = flashNow(reminder, config.flash(), client.getGameCycle());
		graphics.setColor(flashing ? config.flashColour() : reminder.better ? BETTER_BACK : BACK);
		graphics.fillRect(0, 0, w, h);
		// while flashing the border turns white: the default flash colour is close to the green border
		graphics.setColor(flashing ? Color.WHITE : colour);
		graphics.drawRect(0, 0, w - 1, h - 1);
		int x = PAD;
		if (icon != null)
		{
			graphics.drawImage(icon, x, (h - ICON_H) / 2, iconW, ICON_H, null);
			x += iconW + PAD;
		}
		int baseline = (h - fm.getHeight()) / 2 + fm.getAscent();
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 1, baseline + 1);
		graphics.setColor(Color.YELLOW);
		graphics.drawString(text, x, baseline);
		return new Dimension(w, h);
	}
}
