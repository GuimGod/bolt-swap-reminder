package com.boltswapreminder;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** The box flashes in a fight while the other bolts are the better ones, when the option is on. */
public class FlashTest
{
	private static final int ON = BoltSwapReminderOverlay.FLASH_CYCLES;

	@Test
	public void theBoxFlashesInAFightWhenTheOtherBoltsAreBetter()
	{
		BoltSwapReminderPlugin.Reminder switchNow = new BoltSwapReminderPlugin.Reminder(9243, "Diamond +12%", true, false);
		// one stretch in the box's own colour, the next in the flash colour, and so on
		assertFalse(BoltSwapReminderOverlay.flashNow(switchNow, true, 0));
		assertFalse(BoltSwapReminderOverlay.flashNow(switchNow, true, ON - 1));
		assertTrue(BoltSwapReminderOverlay.flashNow(switchNow, true, ON));
		assertTrue(BoltSwapReminderOverlay.flashNow(switchNow, true, 2 * ON - 1));
		assertFalse(BoltSwapReminderOverlay.flashNow(switchNow, true, 2 * ON));
		// the client's cycle counter may wrap round to negative numbers
		assertTrue(BoltSwapReminderOverlay.flashNow(switchNow, true, -1));
		// the option off: never
		assertFalse(BoltSwapReminderOverlay.flashNow(switchNow, false, ON));
	}

	@Test
	public void theFlashIsOffUntilTurnedOn()
	{
		// the box does not flash unless the player turns it on
		assertFalse(new BoltSwapReminderConfig()
		{
		}.flash());
	}

	@Test
	public void itDoesNotFlashForInformationOrOutOfAFight()
	{
		// "Show the difference all the time": the other bolts still worse, in red
		BoltSwapReminderPlugin.Reminder notYet = new BoltSwapReminderPlugin.Reminder(9243, "Diamond -5.0%", false, false);
		assertFalse(BoltSwapReminderOverlay.flashNow(notYet, true, ON));
		// the bolts to put on, with no monster to compare against (in the bank, walking)
		BoltSwapReminderPlugin.Reminder putOn = new BoltSwapReminderPlugin.Reminder(9242, "Ruby", true, false, false, false);
		assertFalse(BoltSwapReminderOverlay.flashNow(putOn, true, ON));
		// with the bolts in the quiver or the pouch it flashes the same
		assertTrue(BoltSwapReminderOverlay.flashNow(new BoltSwapReminderPlugin.Reminder(9243, "Diamond +3.0%", true, true), true, ON));
		assertTrue(BoltSwapReminderOverlay.flashNow(new BoltSwapReminderPlugin.Reminder(9243, "Diamond +3.0%", true, false, true),
			true, ON));
	}
}
