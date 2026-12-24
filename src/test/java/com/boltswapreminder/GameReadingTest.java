/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import java.io.IOException;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/** What the plugin makes of what the game tells it: the Slayer task, a fight with a player, the quiver, the Corporeal Beast's trips. */
public class GameReadingTest
{
	private static final int DURADEL = 5;

	private static boolean onTask(BoltData data, boolean bossTask, int master, boolean wilderness, String task, int npcId)
	{
		return BoltSwapReminderPlugin.onTask(data, 20, bossTask, master, wilderness, task, data.monster(npcId), false);
	}

	/** The Slayer helmet counts on the boss of a boss task (OSRS Wiki, Boss Slayer), whose name the game gives apart. */
	@Test
	public void aBossTaskIsOfTheBossTheGameNames() throws IOException
	{
		BoltData data = new BoltData();
		// the task's name in the game's table, a boss it counts on
		String[][] tasks = {{"The Kalphite Queen", "963"}, {"The Kalphite Queen", "965"}, {"Vorkath", "8061"}, {"Zulrah", "2042"},
			{"The Alchemical Hydra", "8615"}, {"Kree'arra", "3162"}, {"General Graardor", "2215"}, {"The Leviathan", "12214"},
			{"The King Black Dragon", "239"}, {"The Phantom Muspah", "12077"}, {"Cerberus", "5862"}, {"The Giant Mole", "5779"},
			{"The Cave Kraken Boss", "494"}, {"The Abyssal Sire", "5886"}, {"The Abyssal Sire", "5914"},
			{"Dagannoth Kings", "2265"}, {"Dagannoth Kings", "2266"}, {"Dagannoth Kings", "2267"},
			{"Barrows Brothers", "1672"}, {"The Grotesque Guardians", "7852"}, {"Callisto", "6609"}, {"Callisto", "11992"},
			{"Venenatis", "6610"}, {"Venenatis", "11998"}, {"Vet'ion", "6611"}, {"Vet'ion", "11993"},
			{"Crazy Archaeologists", "6618"}, {"Crazy Archaeologists", "7806"}};
		StringBuilder wrong = new StringBuilder();
		for (String[] t : tasks)
		{
			BoltData.Monster monster = data.monster(Integer.parseInt(t[1]));
			if (monster == null || !onTask(data, true, DURADEL, true, t[0], Integer.parseInt(t[1])))
			{
				wrong.append(t[0]).append(" (").append(monster == null ? "no row " + t[1] : monster.name).append("); ");
			}
		}
		assertEquals("", wrong.toString());
		// another boss, the smaller krakens and a monster of the boss's room are not the task
		assertFalse(onTask(data, true, DURADEL, true, "Vorkath", 239));
		assertFalse(onTask(data, true, DURADEL, true, "The Cave Kraken Boss", 492));
		assertFalse(onTask(data, true, DURADEL, true, "Kree'arra", 3163));
		// on Konar's task the Deranged archaeologist does not stand in for the Crazy one
		assertFalse(onTask(data, true, BoltSwapReminderPlugin.KONAR, true, "Crazy Archaeologists", 7806));
		// a boss whose name cannot be read, and no task left
		assertFalse(onTask(data, true, DURADEL, true, null, 8061));
		assertFalse(BoltSwapReminderPlugin.onTask(data, 0, true, DURADEL, true, "Vorkath", data.monster(8061), false));
		// an ordinary task goes by the monster's category, as before
		assertTrue(onTask(data, false, DURADEL, false, "Blue dragons", 8061));
		assertFalse(onTask(data, false, DURADEL, false, "Black dragons", 8061));
	}

	/**
	 * The Fight Caves and the Inferno: "While completing these tasks, the player will obtain slayer experience from every
	 * volcanic creature killed in their respective area and benefits from the slayer helmet's bonus for the entire run"
	 * (OSRS Wiki, Slayer task/TzHaar, revision 15439493).
	 */
	@Test
	public void aCavesTaskIsOfAllItsMonsters() throws IOException
	{
		BoltData data = new BoltData();
		// Tz-Kih, Tz-Kek, Tok-Xil, Yt-MejKot, Ket-Zek and TzTok-Jad
		for (int npc : new int[]{3116, 3118, 3121, 3123, 3125, 3127})
		{
			assertTrue("Fight Caves, " + npc, onTask(data, false, DURADEL, false, "TzTok-Jad", npc));
			assertFalse("not the Inferno, " + npc, onTask(data, false, DURADEL, false, "TzKal-Zuk", npc));
		}
		// Jal-Nib, Jal-MejRah, the Jal-Aks, Jal-ImKot, Jal-Xil, Jal-Zek, JalTok-Jad, TzKal-Zuk and Jal-MejJak
		for (int npc : new int[]{7691, 7692, 7693, 7694, 7695, 7696, 7697, 7698, 7699, 7700, 7706, 7708})
		{
			assertTrue("Inferno, " + npc, onTask(data, false, DURADEL, false, "TzKal-Zuk", npc));
			assertFalse("not the Fight Caves, " + npc, onTask(data, false, DURADEL, false, "TzTok-Jad", npc));
		}
		// both have healers, and the city's TzHaar are of neither
		assertTrue(onTask(data, false, DURADEL, false, "TzTok-Jad", 3128));
		assertTrue(onTask(data, false, DURADEL, false, "TzKal-Zuk", 7701));
		assertFalse(onTask(data, false, DURADEL, false, "TzTok-Jad", 2173));
		assertFalse(onTask(data, false, DURADEL, false, "TzKal-Zuk", 2173));
	}

	/** The helmet does nothing in the awakened fights of Desert Treasure II's bosses (OSRS Wiki, Slayer helmet). */
	@Test
	public void theAwakenedBossesAreNeverOnTask() throws IOException
	{
		BoltData data = new BoltData();
		assertTrue(BoltSwapReminderPlugin.onTask(data, 5, true, DURADEL, false, "The Leviathan", data.monster(12214), false));
		assertFalse(BoltSwapReminderPlugin.onTask(data, 5, true, DURADEL, false, "The Leviathan", data.monster(12214), true));
	}

	/** Krystilia's tasks count only inside the Wilderness (OSRS Wiki, Slayer helmet). */
	@Test
	public void krystiliasTaskCountsOnlyInTheWilderness() throws IOException
	{
		BoltData data = new BoltData();
		assertTrue(onTask(data, false, BoltSwapReminderPlugin.KRYSTILIA, true, "Black dragons", 239));
		assertFalse(onTask(data, false, BoltSwapReminderPlugin.KRYSTILIA, false, "Black dragons", 239));
		assertTrue(onTask(data, false, DURADEL, false, "Black dragons", 239));
	}

	/** A player following or trading is no fight with a player: only where players can attack each other is it one. */
	@Test
	public void aFriendFollowingIsNoFightWithAPlayer()
	{
		assertFalse(BoltSwapReminderPlugin.playerFightNow(false, false, true));
		assertFalse(BoltSwapReminderPlugin.playerFightNow(false, true, false));
		assertTrue(BoltSwapReminderPlugin.playerFightNow(true, false, true));
		assertTrue(BoltSwapReminderPlugin.playerFightNow(true, true, false));
		assertFalse(BoltSwapReminderPlugin.playerFightNow(true, false, false));
	}

	/** The bolts kept in Dizana's quiver are shot only with the quiver worn. */
	@Test
	public void theQuiversBoltsNeedTheQuiverWorn()
	{
		assertFalse(BoltSwapReminderPlugin.quiverInUse(false, 500));
		assertTrue(BoltSwapReminderPlugin.quiverInUse(true, 1));
		assertFalse(BoltSwapReminderPlugin.quiverInUse(true, 0));
	}

	/** Dizana's max cape is the blessed quiver in another dress (OSRS Wiki): the bolt pouch does not swap with it either. */
	@Test
	public void thePouchDoesNotSwapWithDizanasMaxCape()
	{
		String[] pouch = {"Bolt pouch", null};
		assertTrue(BoltSwapReminderPlugin.pouchSwaps(new String[]{"Ava's assembler"}, pouch));
		assertFalse(BoltSwapReminderPlugin.pouchSwaps(new String[]{"Dizana's max cape"}, pouch));
		assertFalse(BoltSwapReminderPlugin.pouchSwaps(new String[]{"Dizana's max cape (l)"}, pouch));
		assertFalse(BoltSwapReminderPlugin.pouchSwaps(new String[]{null}, new String[]{"Bolt pouch", "Dizana's max cape"}));
	}

	/** The Corporeal Beast wins a level back every 20 ticks, not the usual 100 (OSRS Wiki, Corporeal Beast/Strategies). */
	@Test
	public void theCorporealBeastWinsALevelBackEveryTwentyTicks()
	{
		assertEquals(0, DefenceDrains.recovered(DefenceDrains.CORPOREAL_BEAST, 19));
		assertEquals(1, DefenceDrains.recovered(DefenceDrains.CORPOREAL_BEAST, 20));
		assertEquals(29, DefenceDrains.recovered(DefenceDrains.CORPOREAL_BEAST, 599));
	}

	/**
	 * The Corporeal Beast left alive to restore the special attack: the one seen again at its index within three minutes
	 * takes over what was counted, with the clock of the last special attack as it was. Later, or another monster at that
	 * index, it starts again.
	 */
	@Test
	public void theCorporealBeastKeepsItsDrainsWhileThePlayerIsAway()
	{
		int corp = DefenceDrains.CORPOREAL_BEAST;
		int kept = DefenceDrains.KEPT_OUT_OF_SIGHT_TICKS;
		DefenceDrains.Levels full = DefenceDrains.full(310);
		DrainTracker t = new DrainTracker();
		Object left = new Object();
		t.add(7, left, SpecialWeapon.ELDER_MAUL, 20, false, 1000);
		t.add(7, left, SpecialWeapon.ELDER_MAUL, 25, false, 1004);
		t.park(7, left, corp, 1010);
		assertNull(t.of(7, left));
		Object back = new Object();
		assertTrue(t.resume(7, back, corp, 1010 + kept, kept));
		// 310 after two Elder mauls: 202, then 132; the third takes it to 86
		assertEquals(132, DefenceDrains.left(corp, false, false, full, t.of(7, back), 0).defence);
		assertEquals(1010 + kept - 1004, t.ticksSince(7, back, 1010 + kept));
		t.add(7, back, SpecialWeapon.ELDER_MAUL, 30, false, 1010 + kept);

		t.park(7, back, corp, 1400);
		assertFalse("more than three minutes away", t.resume(7, new Object(), corp, 1401 + kept, kept));
		t.add(8, left, SpecialWeapon.ELDER_MAUL, 20, false, 2000);
		t.park(8, left, corp, 2010);
		assertFalse("another monster at its index", t.resume(8, new Object(), 2215, 2020, kept));
		assertFalse("and nothing is kept after it", t.resume(8, new Object(), corp, 2030, kept));
		assertTrue(DefenceDrains.keptOutOfSight(corp));
		assertFalse(DefenceDrains.keptOutOfSight(2215));
	}
}
