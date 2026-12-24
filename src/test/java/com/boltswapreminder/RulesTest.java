package com.boltswapreminder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * The gear and the monsters with a rule of their own, compared with the OSRS Wiki DPS calculator: the
 * Dragon hunter crossbow on dragons, the Void set, a charged Dizana's quiver, V's helm, the Salve amulets, the Amulet of
 * avarice, and what each monster does to the hits it takes.
 */
public class RulesTest
{
	private final Map<String, String[]> sets = new HashMap<>();

	private List<String[]> cases() throws IOException
	{
		List<String[]> out = new ArrayList<>();
		try (BufferedReader r = new BufferedReader(new InputStreamReader(
			RulesTest.class.getResourceAsStream("rules.tsv"), StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = r.readLine()) != null)
			{
				String[] c = line.split("\t", -1);
				if (line.startsWith("="))
				{
					sets.put(c[0].substring(1), c[1].split(";"));
				}
				else if (!line.isEmpty() && !line.startsWith("#"))
				{
					out.add(c);
				}
			}
		}
		return out;
	}

	private double perTick(String[] c, BoltData data)
	{
		BoltData.Monster m = data.monster(Integer.parseInt(c[1]));
		BoltCalc.Shot s = new BoltCalc.Shot();
		s.rangedLevel = Integer.parseInt(c[7]);
		s.prayerAccuracy = "1".equals(c[8]) ? 120 : 100;
		s.prayerStrength = "1".equals(c[8]) ? 123 : 100;
		s.kandarinDiary = "1".equals(c[9]);
		s.rangedAttack = Integer.parseInt(c[11]);
		s.rangedStrength = Integer.parseInt(c[12]);
		s.speed = Integer.parseInt(c[13]);
		String[] worn = sets.get(c[0]);
		BoltSwapReminderPlugin.gearEffects(s, worn[worn.length - 1], worn, m, "1".equals(c[10]));
		int hitpoints = Integer.parseInt(c[5]);
		int defence = BoltSwapReminderPlugin.fullDefence(m, c[3].startsWith("Awakened"), Integer.parseInt(c[4]), hitpoints);
		BoltCalc.Target t = BoltSwapReminderPlugin.target(Integer.parseInt(c[1]), m, defence, hitpoints);
		return BoltCalc.perTick("ruby".equals(c[6]) ? BoltCalc.Bolt.RUBY : BoltCalc.Bolt.DIAMOND, s, t);
	}

	@Test
	public void everyFigureIsTheCalculators() throws IOException
	{
		BoltData data = new BoltData();
		List<String> off = new ArrayList<>();
		List<String[]> cases = cases();
		for (String[] c : cases)
		{
			double expected = Double.parseDouble(c[14]);
			double got = perTick(c, data);
			if (Math.abs(got - expected) > 0.0005 * expected + 0.00001)
			{
				off.add(String.format("%s, %s %s at %s, %s: %.4f, calculator %.4f", c[0], c[2], c[3], c[5], c[6], got, expected));
			}
		}
		assertTrue(cases.size() > 2500);
		assertTrue(off.size() + " of " + cases.size() + " off: " + off, off.isEmpty());
	}

	/** The "elite hunter salve" set of the table at Vorkath, with the ranged bonuses of its item stats. */
	private static BoltCalc.Shot hunter(BoltData.Monster vorkath)
	{
		BoltCalc.Shot s = new BoltCalc.Shot();
		s.rangedLevel = 112;
		s.prayerAccuracy = 120;
		s.prayerStrength = 123;
		s.kandarinDiary = true;
		s.rangedAttack = 143;
		s.rangedStrength = 137;
		BoltSwapReminderPlugin.gearEffects(s, "Dragon hunter crossbow", new String[]{"Void ranger helm", "Ava's assembler",
			"Salve amulet(ei)", "Dragon hunter crossbow", "Elite void top", "Twisted buckler", "Elite void robe",
			"Void knight gloves", "Pegasian boots", null, "Venator ring"}, vorkath, false);
		return s;
	}

	/** The highest health at which diamond bolts deal more. */
	private static int switchAt(BoltCalc.Shot s, BoltData.Monster m, int npc, int defence)
	{
		for (int hitpoints = m.hitpoints; hitpoints > 0; hitpoints--)
		{
			BoltCalc.Target t = BoltSwapReminderPlugin.target(npc, m, defence, hitpoints);
			if (BoltCalc.perTick(BoltCalc.Bolt.DIAMOND, s, t) > BoltCalc.perTick(BoltCalc.Bolt.RUBY, s, t))
			{
				return hitpoints;
			}
		}
		return 0;
	}

	@Test
	public void theVorkathSwitchIsTheCalculators() throws IOException
	{
		BoltData.Monster vorkath = new BoltData().monster(8061);
		assertTrue(vorkath.dragon);
		assertEquals(264, switchAt(hunter(vorkath), vorkath, 8061, vorkath.defenceLevel));
	}

	@Test
	public void theCorporealBeastHalvesTheShotAndTheRubyEffect() throws IOException
	{
		BoltData.Monster corp = new BoltData().monster(319);
		// OSRS Wiki, Corporeal Beast/Strategies: 75 at 750 hitpoints, and 100 from 1,000 up
		assertEquals(75, BoltCalc.rubyHit(BoltSwapReminderPlugin.target(319, corp, 310, 750), false));
		assertEquals(99, BoltCalc.rubyHit(BoltSwapReminderPlugin.target(319, corp, 310, 999), false));
		assertEquals(100, BoltCalc.rubyHit(BoltSwapReminderPlugin.target(319, corp, 310, 2000), false));
		// a hit rolled from 0 to 3: the 0 and the 1 end as nothing, the 2 and the 3 as 1
		assertEquals(0.5, BoltCalc.landed(0, 3, BoltSwapReminderPlugin.target(319, corp, 310, 2000)), 1e-9);
	}

	/**
	 * The monsters that take nothing from the bolts (OSRS Wiki and its DPS calculator's isImmune), every form of them, and
	 * some of the same name or kind that do take damage.
	 */
	@Test
	public void theMonstersImmuneToTheBolts() throws IOException
	{
		BoltData data = new BoltData();
		String[] worn = {"Zaryte crossbow", null, "Venator ring"};
		String[] aid = {"Zaryte crossbow", null, "Efaritay's aid"};
		for (int npc : new int[]{7540, 7541, 7542, 7543, 7544, 7545, 7851, 7854, 7855, 7882, 7883, 7886, 7887, 7888, 7889, 7568,
			7569, 7570, 7571, 7572, 2137, 2142, 2463, 2468, 2450, 2456, 410, 411, 7405, 427, 430, 10397, 3709, 8252, 11169, 9756,
			15760, 5775, 5848, 7515, 7513, 5977, 3448, 3456})
		{
			assertTrue(npc + " " + data.monster(npc).name, BoltSwapReminderPlugin.immune(data.monster(npc).rule, worn));
			assertTrue(String.valueOf(npc), BoltSwapReminderPlugin.immune(data.monster(npc).rule, aid));
		}
		// a Vampyre Juvinate only without Efaritay's aid
		assertTrue(BoltSwapReminderPlugin.immune(data.monster(5636).rule, worn));
		assertFalse(BoltSwapReminderPlugin.immune(data.monster(5636).rule, aid));
		// Dawn, cyclopes out of the Warriors' Guild, Vorkath, a Vampyre Juvenile, a Vespine soldier, the Doom of Mokhaiotl
		for (int npc : new int[]{7852, 2235, 7270, 8061, 4436, 7538, 14707})
		{
			assertFalse(npc + " " + data.monster(npc).name, BoltSwapReminderPlugin.immune(data.monster(npc).rule, worn));
		}
	}

	@Test
	public void theGearIsReadByItsNames()
	{
		String[] elite = {"Void ranger helm (or)", "Elite void top (or)", "Elite void robe (l)", "Void knight gloves"};
		assertEquals(2, BoltSwapReminderPlugin.voidSet(elite));
		assertEquals(1, BoltSwapReminderPlugin.voidSet(new String[]{"Void ranger helm", "Elite void top", "Void knight robe",
			"Void knight gloves"}));
		assertEquals(0, BoltSwapReminderPlugin.voidSet(new String[]{"Void melee helm", "Elite void top", "Elite void robe",
			"Void knight gloves"}));
		assertEquals(0, BoltSwapReminderPlugin.voidSet(new String[]{"Void ranger helm", "Elite void top", "Elite void robe", null}));
		assertTrue(BoltSwapReminderPlugin.chargedQuiver(new String[]{null, "Dizana's quiver (l)"}));
		assertTrue(BoltSwapReminderPlugin.chargedQuiver(new String[]{"Dizana's max cape"}));
		assertFalse(BoltSwapReminderPlugin.chargedQuiver(new String[]{"Dizana's quiver (uncharged)", "Dizana's max hood"}));
	}
}
