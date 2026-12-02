/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/** Outlines, in the inventory, the bolts the reminder is about; it flashes with the box ({@link BoltSwapReminderOverlay#flashNow}). */
class BoltInventoryOverlay extends WidgetItemOverlay
{
	/** How opaque the flash colour is over the item's slot, so the bolts stay visible under it. */
	static final int FILL_ALPHA = 90;

	private final BoltSwapReminderPlugin plugin;
	private final BoltSwapReminderConfig config;
	private final ItemManager itemManager;
	private final Client client;

	@Inject
	BoltInventoryOverlay(BoltSwapReminderPlugin plugin, BoltSwapReminderConfig config, ItemManager itemManager, Client client)
	{
		this.plugin = plugin;
		this.config = config;
		this.itemManager = itemManager;
		this.client = client;
		showOnInventory();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		BoltSwapReminderPlugin.Reminder reminder = plugin.reminder();
		if (reminder == null || !reminder.better || !config.markInventory() || itemManager.canonicalize(itemId) != reminder.markedItem())
		{
			return;
		}
		Rectangle bounds = widgetItem.getCanvasBounds();
		if (BoltSwapReminderOverlay.flashNow(reminder, config.flash(), client.getGameCycle()))
		{
			// with the box's flash: the slot is tinted with the flash colour, and the outline takes it
			Color flash = config.flashColour();
			graphics.setColor(new Color(flash.getRed(), flash.getGreen(), flash.getBlue(), Math.min(flash.getAlpha(), FILL_ALPHA)));
			graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
			graphics.setColor(flash);
			graphics.setStroke(new BasicStroke(2));
			graphics.drawRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1);
			return;
		}
		graphics.setColor(config.colour());
		graphics.setStroke(new BasicStroke(2));
		graphics.drawRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1);
	}
}
