/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

/**
 * Expected damage per game tick of a crossbow with ruby or diamond bolts (e) against a monster at a
 * given health. The standard ranged accuracy and max hit formulas (OSRS Wiki), plus the two effects:
 *
 * <ul>
 * <li>Ruby, "Blood Forfeit": 6% of the shots deal 20% of the monster's current health, at most 100
 * (22% and 110 with a Zaryte crossbow), whatever the accuracy roll.</li>
 * <li>Diamond, "Armour Piercing": 10% of the shots cannot miss and roll up to 115% of the max hit
 * (126% with a Zaryte crossbow).</li>
 * </ul>
 *
 * The Kandarin hard diary makes either effect a tenth more likely. So ruby bolts are worth less and
 * less as the monster's health falls, and at some health the diamond ones overtake them: where
 * depends on the player's own max hit and accuracy, on the crossbow and on the monster's defence.
 *
 * <p>The order of the bonuses and what each monster does to a hit are the OSRS Wiki DPS calculator's, except for the
 * ruby effect on the Corporeal Beast ({@link #rubyHit(Target, boolean)}).
 */
final class BoltCalc
{
	enum Bolt
	{
		RUBY, DIAMOND
	}

	/** The player's side of a shot. */
	static final class Shot
	{
		/** Boosted Ranged level. */
		int rangedLevel;
		/** Prayer multipliers as percentages: 100 for none, 120 and 123 for Rigour. */
		int prayerAccuracy = 100;
		int prayerStrength = 100;
		/** Ranged attack bonus of everything worn. */
		int rangedAttack;
		/** Ranged strength of everything worn, with the bolts being compared in the ammunition slot. */
		int rangedStrength;
		/** Ticks between attacks on Accurate, as on the item (Rapid is one less). */
		int speed = 6;
		boolean zaryte;
		boolean kandarinDiary;
		/** Slayer helmet (i) on a task or Salve amulet (i) on the undead: multiplies the roll and the max hit. */
		int bonusNumerator = 1;
		int bonusDenominator = 1;
		/** The Void Knight ranged set: 0 for none, 1 for the set, 2 with the elite top and robe. */
		int voidSet;
		/** A Dragon hunter crossbow: 30% more accuracy and 25% more damage against dragons. */
		boolean dragonHunter;
		/** The ruby effect costs the player a tenth of their health and does nothing under 10 hitpoints. */
		int playerHitpoints = 99;
	}

	/** What a monster does to the hits it takes, before its flat armour. */
	enum Rule
	{
		NONE,
		/** The Corporeal Beast: every hit is halved. */
		HALF,
		/** The Great Olm's hands, the Ice demon and Slagilith take a third. */
		THIRD,
		/** Slash Bash, zogres and skogres take a quarter. */
		QUARTER,
		/** The Kraken and cave krakens take a seventh, at least 1. */
		SEVENTH,
		/** Zulrah: a hit over 50 becomes 45 to 50. */
		ZULRAH,
		/** The Fragment of Seren: a hit over 22 becomes at most 22 to 24. */
		SEREN,
		/** Verzik Vitur's first phase: at most a random 0 to 3. */
		LIMIT_3,
		/** The Hueycoatl's tail: at most a random 0 to 4. */
		LIMIT_4,
		/** The Respiratory systems: a hit rolls from half the max hit up. */
		LEAST_HALF,
		/** The Wardens' second phase: every shot lands, for a share of the max hit that grows with the accuracy. */
		WARDENS,
		/** Takes nothing from these bolts at all (Tekton, Dusk, a vyrewatch, a kurask): nothing is shown against it. */
		IMMUNE,
		/** A vampyre of the second tier: nothing either, unless the player wears Efaritay's aid. */
		VAMPYRE
	}

	/** The monster's side. */
	static final class Target
	{
		int defenceLevel;
		/** Defence against heavy ranged weapons (crossbows). */
		int heavyDefence;
		/** Hitpoints it has now. */
		int hitpoints;
		/** Taken off every hit that lands, down to 0; a negative one adds to it. */
		int flatArmour;
		/** What the Dragon hunter crossbow is stronger against. */
		boolean dragon;
		Rule rule = Rule.NONE;
		/** True for the Gemstone Crab, whose health never runs out: the ruby effect stops at 60 (66 with a Zaryte crossbow). */
		boolean endlessHealth;
	}

	private BoltCalc()
	{
	}

	/** Expected damage per tick with these bolts, on the better of Rapid and Accurate. */
	static double perTick(Bolt bolt, Shot s, Target t)
	{
		double best = 0;
		for (int accurate = 0; accurate <= 1; accurate++)
		{
			long effective = (long) s.rangedLevel * s.prayerAccuracy / 100 + 8 + (accurate == 1 ? 3 : 0);
			long effectiveStrength = (long) s.rangedLevel * s.prayerStrength / 100 + 8 + (accurate == 1 ? 3 : 0);
			if (s.voidSet > 0)
			{
				// the set raises the effective levels, rounded down
				effective = effective * 11 / 10;
				effectiveStrength = s.voidSet == 2 ? effectiveStrength * 9 / 8 : effectiveStrength * 11 / 10;
			}
			long roll = effective * (s.rangedAttack + 64) * s.bonusNumerator / s.bonusDenominator;
			long max = (effectiveStrength * (s.rangedStrength + 64) + 320) / 640;
			boolean hunter = s.dragonHunter && t.dragon;
			if (hunter && s.bonusNumerator == 23 && s.bonusDenominator == 20)
			{
				// with an imbued Slayer helmet the crossbow's damage adds to the helmet's 15% instead of multiplying it
				max = max * 28 / 20;
			}
			else
			{
				max = max * s.bonusNumerator / s.bonusDenominator;
				max = hunter ? max * 5 / 4 : max;
			}
			roll = hunter ? roll * 13 / 10 : roll;
			long defenceRoll = (long) (t.defenceLevel + 9) * (t.heavyDefence + 64);
			long min = t.rule == Rule.LEAST_HALF ? max / 2 : 0;
			double chance = chance(roll, defenceRoll);
			if (t.rule == Rule.WARDENS)
			{
				// from 15% to 40% of the max hit by what a third of the defence leaves of the roll, up to 20% more than that
				long share = Math.min(40, 15 + 25 * Math.max(0, roll - defenceRoll / 3) / 42000);
				min = max * share / 100;
				max = max * (share + 20) / 100;
				chance = 1;
			}
			double normal = chance * landed(min, max, t);
			double perShot = withEffect(bolt, s, t, max, normal);
			int speed = accurate == 1 ? s.speed : Math.max(1, s.speed - 1);
			best = Math.max(best, perShot / speed);
		}
		return best;
	}

	/** Expected damage of one shot: the effect on its share of the shots, the ordinary hit on the rest. */
	static double withEffect(Bolt bolt, Shot s, Target t, long max, double normal)
	{
		double diary = s.kandarinDiary ? 1.1 : 1.0;
		if (bolt == Bolt.DIAMOND)
		{
			double p = 0.10 * diary;
			long effectMax = max * (s.zaryte ? 126 : 115) / 100;
			return p * landed(0, effectMax, t) + (1 - p) * normal;
		}
		if (s.playerHitpoints < 10)
		{
			return normal;
		}
		double p = 0.06 * diary;
		return p * taken(rubyHit(t, s.zaryte), t) + (1 - p) * normal;
	}

	/**
	 * What the ruby effect rolls against a monster with this much health, before the monster's own rules. The
	 * Corporeal Beast halves it before the limit of 100 (OSRS Wiki, Corporeal Beast/Strategies), which leaves 75 at 750
	 * hitpoints; the OSRS Wiki DPS calculator leaves the effect whole there instead.
	 */
	static long rubyHit(Target t, boolean zaryte)
	{
		long share = (long) t.hitpoints * (zaryte ? 22 : 20) / 100;
		long limit = t.endlessHealth ? (zaryte ? 66 : 60) : zaryte ? 110 : 100;
		return Math.min(limit, t.rule == Rule.HALF ? share / 2 : share);
	}

	/** How much more {@code b} deals than {@code a}, in percent; 0 when {@code a} deals nothing. */
	static double gain(double a, double b)
	{
		return a <= 0 ? 0 : (b / a - 1) * 100;
	}

	/** Mean damage of a hit rolled evenly from min to max that landed: a 0 counts as 1, then the monster's rules. */
	static double landed(long min, long max, Target t)
	{
		if (max <= 0)
		{
			return 0;
		}
		double sum = 0;
		for (long h = min; h <= max; h++)
		{
			long hit = Math.max(1, h);
			sum += taken(t.rule == Rule.HALF ? hit / 2 : hit, t);
		}
		return sum / (max - min + 1);
	}

	/** Mean of what a hit of this much deals once the monster's rule and its flat armour are applied. */
	static double taken(long hit, Target t)
	{
		double left = hit;
		switch (t.rule)
		{
			case THIRD:
				left = hit / 3;
				break;
			case QUARTER:
				left = hit / 4;
				break;
			case SEVENTH:
				left = hit > 0 ? Math.max(1, hit / 7) : 0;
				break;
			case ZULRAH:
				left = hit > 50 ? 47.5 : hit;
				break;
			case SEREN:
				left = atMost(hit, 22, 24);
				break;
			case LIMIT_3:
				left = atMost(hit, 0, 3);
				break;
			case LIMIT_4:
				left = atMost(hit, 0, 4);
				break;
			default:
				break;
		}
		return Math.max(0, left - t.flatArmour);
	}

	/** Mean of a hit kept at or under a limit rolled evenly from {@code from} to {@code to}. */
	private static double atMost(long hit, int from, int to)
	{
		double sum = 0;
		for (int limit = from; limit <= to; limit++)
		{
			sum += Math.min(hit, limit);
		}
		return sum / (to - from + 1);
	}

	/** The standard chance for an attack roll to beat a defence roll. */
	static double chance(long attack, long defence)
	{
		if (attack < 0 || defence < 0)
		{
			return attack >= 0 ? 1 : 0;
		}
		return attack > defence
			? 1 - (defence + 2) / (2.0 * (attack + 1))
			: attack / (2.0 * (defence + 1));
	}
}
