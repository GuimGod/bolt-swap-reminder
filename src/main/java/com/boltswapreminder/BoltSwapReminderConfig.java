/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("boltswapreminder")
public interface BoltSwapReminderConfig extends Config
{
	@ConfigItem(
		keyName = "alwaysShow",
		name = "Show the difference all the time",
		description = "Show the other bolts and the difference even while the ones you have on are still the better ones (\"-5%\"), so you can see the switch coming and be ready for it. Off: only once the other bolts deal more",
		position = 1
	)
	default boolean alwaysShow()
	{
		return false;
	}

	@ConfigItem(
		keyName = "markInventory",
		name = "Mark them in the inventory",
		description = "Outline the better bolts in your inventory",
		position = 3
	)
	default boolean markInventory()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "colour",
		name = "Colour",
		description = "Colour of the outline in the inventory",
		position = 4
	)
	default Color colour()
	{
		return new Color(0, 255, 255);
	}

	@ConfigItem(
		keyName = "flash",
		name = "Flash the box",
		description = "In a fight, make the box (and the outline in the inventory) flash while the other bolts are the better ones, so the switch is hard to miss. "
			+ "It does not flash for the difference shown only for information, nor out of a fight",
		position = 5
	)
	default boolean flash()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "flashColour",
		name = "Flash colour",
		description = "The colour the box and the outline in the inventory flash to",
		position = 6
	)
	default Color flashColour()
	{
		return new Color(40, 200, 40, 220);
	}

	@ConfigItem(
		keyName = "reportBug",
		name = "Bug or suggestion",
		description = "Click to open a window where you write what is wrong or what you would like. It shows what goes with your words (the monster and the items you wear and carry) and sends it to the plugin's author only when you press Send",
		position = 100
	)
	default boolean reportBug()
	{
		return false;
	}
}
