package com.boltswapreminder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** Nothing is shown unless the weapon worn is a crossbow that fires ruby or diamond bolts (e). */
public class CompatibleWeaponTest
{
	@Test
	public void aDorgeshuunCrossbowWornForAGrappleGetsNothing()
	{
		// a Dorgeshuun crossbow and a Hallowed grapple on, Adamant bolts in the inventory: the crossbow fires bolts up to
		// iron and is worn for the grapple, so the adamant bolts must not be pointed at as the ones to put on
		String[] inventory = {"Adamant bolts", null, null};
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Dorgeshuun crossbow", "Hallowed grapple", null, inventory));
		// the grapple alone, on a crossbow that does fire them: still a shortcut, not a fight
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Rune crossbow", "Mith grapple", null, new String[]{"Ruby bolts (e)"}));
		assertTrue(BoltSwapReminderPlugin.holdsGrapple("Hallowed grapple"));
		assertFalse(BoltSwapReminderPlugin.holdsGrapple("Rada's blessing 4"));
		assertFalse(BoltSwapReminderPlugin.holdsGrapple(null));
		// with nothing in the slot, the same crossbow still gets nothing: it fires no ruby or diamond bolts (e)
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Dorgeshuun crossbow", null, null, new String[]{"Ruby bolts (e)"}));
		// and a crossbow that does, with nothing in the slot, is still told what to put on
		assertEquals(0, BoltSwapReminderPlugin.toPutOn("Rune crossbow", null, null, inventory));
		assertEquals(1, BoltSwapReminderPlugin.toPutOn("Armadyl crossbow", "Rada's blessing 4", null,
			new String[]{"Adamant bolts", "Ruby dragon bolts (e)"}));
		// bolts on, in the slot or in Dizana's quiver: nothing to put on
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Armadyl crossbow", "Runite bolts", null, inventory));
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Armadyl crossbow", null, "Ruby dragon bolts (e)", inventory));
	}

	@Test
	public void onlyTheCrossbowsThatFireRubyOrDiamondBoltsCount()
	{
		// OSRS Wiki, Crossbow (weapon), ammunition table
		for (String none : new String[]{"Crossbow", "Phoenix crossbow", "Bronze crossbow", "Blurite crossbow", "Iron crossbow",
			"Dorgeshuun crossbow", "Steel crossbow", "Mithril crossbow", "Hunters' crossbow", "Hunters' sunlight crossbow",
			"Karil's crossbow", "Karil's crossbow 100", "Ascension crossbows", "Twisted bow", "Toxic blowpipe", null})
		{
			assertEquals(none, -1, BoltSwapReminderPlugin.crossbowTier(none));
			assertFalse(none, BoltSwapReminderPlugin.firesGemBolts(none));
		}
		assertEquals(BoltSwapReminderPlugin.ADAMANT, BoltSwapReminderPlugin.crossbowTier("Adamant crossbow"));
		assertEquals(BoltSwapReminderPlugin.RUNITE, BoltSwapReminderPlugin.crossbowTier("Rune crossbow"));
		assertEquals(BoltSwapReminderPlugin.RUNITE, BoltSwapReminderPlugin.crossbowTier("Rune crossbow (or)"));
		for (String dragon : new String[]{"Dragon crossbow", "Dragon hunter crossbow", "Dragon hunter crossbow (t)",
			"Armadyl crossbow", "Zaryte crossbow"})
		{
			assertEquals(dragon, BoltSwapReminderPlugin.DRAGON, BoltSwapReminderPlugin.crossbowTier(dragon));
		}
	}

	@Test
	public void boltsOnThatTheCrossbowCannotFireCountAsNone()
	{
		// Rune crossbow with Ruby dragon bolts (e) in the slot: the game fires none of them, so the diamonds carried
		// are the ones to put on, and the diamonds in Dizana's quiver are the ones shot
		assertEquals(0, BoltSwapReminderPlugin.toPutOn("Rune crossbow", "Ruby dragon bolts (e)", null,
			new String[]{"Diamond bolts (e)"}));
		assertTrue(BoltSwapReminderPlugin.shotFromQuiver("Rune crossbow", "Ruby dragon bolts (e)", "Diamond bolts (e)"));
		assertFalse(BoltSwapReminderPlugin.shotFromQuiver("Zaryte crossbow", "Ruby dragon bolts (e)", "Diamond bolts (e)"));
		// bone bolts or dragon bolts on a Rune crossbow: the rubies carried are the ones to put on
		assertEquals(1, BoltSwapReminderPlugin.toPutOn("Rune crossbow", "Bone bolts", null, new String[]{"Shark", "Ruby bolts (e)"}));
		assertEquals(1, BoltSwapReminderPlugin.toPutOn("Rune crossbow", "Dragon bolts", null, new String[]{"Shark", "Ruby bolts (e)"}));
		// ascension bolts on a Zaryte crossbow with nothing in the quiver: the rubies carried are the ones to put on
		assertEquals(0, BoltSwapReminderPlugin.toPutOn("Zaryte crossbow", "Diamond ascension bolts (e)", null,
			new String[]{"Ruby dragon bolts (e)"}));
		// a quiver with bolts the crossbow fires is bolts on
		assertEquals(-1, BoltSwapReminderPlugin.toPutOn("Rune crossbow", "Ruby dragon bolts (e)", "Diamond bolts (e)",
			new String[]{"Ruby bolts (e)"}));
	}

	@Test
	public void theTiersOfTheTrickierBoltNames()
	{
		assertEquals(BoltSwapReminderPlugin.DRAGON, BoltSwapReminderPlugin.boltTier("Onyx dragon bolts (e)"));
		assertEquals(BoltSwapReminderPlugin.DRAGON, BoltSwapReminderPlugin.boltTier("Dragonstone dragon bolts (e)"));
		assertEquals(BoltSwapReminderPlugin.RUNITE, BoltSwapReminderPlugin.boltTier("Onyx bolts (e)"));
		assertEquals(BoltSwapReminderPlugin.RUNITE, BoltSwapReminderPlugin.boltTier("Dragonstone bolts (e)"));
		assertEquals(BoltSwapReminderPlugin.RUNITE, BoltSwapReminderPlugin.boltTier("Runite bolts(p++)"));
		assertEquals(BoltSwapReminderPlugin.ADAMANT, BoltSwapReminderPlugin.boltTier("Barbed bolts"));
		assertEquals(BoltSwapReminderPlugin.ADAMANT, BoltSwapReminderPlugin.boltTier("Diamond bolts (e)"));
		assertFalse(BoltSwapReminderPlugin.isBolts("Mith grapple"));
	}

	@Test
	public void boltsTheCrossbowCannotFireAreNeverPointedAt()
	{
		// ruby and diamond bolts (e) are adamant bolts; their dragon versions need a dragon crossbow or better (OSRS Wiki)
		assertTrue(BoltSwapReminderPlugin.fires("Adamant crossbow", "Ruby bolts (e)"));
		assertFalse(BoltSwapReminderPlugin.fires("Adamant crossbow", "Ruby dragon bolts (e)"));
		assertFalse(BoltSwapReminderPlugin.fires("Rune crossbow", "Diamond dragon bolts (e)"));
		assertTrue(BoltSwapReminderPlugin.fires("Rune crossbow", "Broad bolts"));
		assertFalse(BoltSwapReminderPlugin.fires("Adamant crossbow", "Amethyst broad bolts"));
		assertTrue(BoltSwapReminderPlugin.fires("Zaryte crossbow", "Diamond dragon bolts (e)"));
		assertFalse(BoltSwapReminderPlugin.fires("Zaryte crossbow", "Bone bolts"));
		assertFalse(BoltSwapReminderPlugin.fires("Dorgeshuun crossbow", "Bone bolts"));
		assertFalse(BoltSwapReminderPlugin.fires("Zaryte crossbow", "Shark"));
		assertNull(BoltSwapReminderPlugin.kind("Rune crossbow", "Ruby dragon bolts (e)"));
		assertEquals(BoltCalc.Bolt.RUBY, BoltSwapReminderPlugin.kind("Rune crossbow", "Ruby bolts (e)"));
		// with a Rune crossbow the plain diamond bolts are the ones to put on, not the dragon rubies it cannot fire
		assertEquals(1, BoltSwapReminderPlugin.preferred("Rune crossbow", new String[]{"Ruby dragon bolts (e)", "Diamond bolts (e)"}));
		assertEquals(-1, BoltSwapReminderPlugin.preferred("Adamant crossbow", new String[]{"Runite bolts", "Dragon bolts"}));
	}
}
