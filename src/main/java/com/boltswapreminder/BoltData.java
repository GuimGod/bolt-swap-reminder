/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The bundled table of monsters: defence against crossbows, hitpoints, and what kind of monster it is. From the OSRS Wiki. */
final class BoltData
{
	static final class Monster
	{
		final String name;
		final int defenceLevel;
		final int heavyDefence;
		final int hitpoints;
		final int flatArmour;
		final boolean undead;
		/** A demon: Arclight's and Emberlight's special attacks lower its levels more (OSRS Wiki). */
		final boolean demon;
		/** A dragon: the Dragon hunter crossbow is stronger against it. */
		final boolean dragon;
		/** What it does to the hits it takes. */
		final BoltCalc.Rule rule;
		/** The Slayer categories it belongs to, as {@link #taskKey} writes them. */
		final Set<String> slayer;

		Monster(String[] c)
		{
			name = c[1];
			defenceLevel = Integer.parseInt(c[2]);
			heavyDefence = Integer.parseInt(c[3]);
			hitpoints = Integer.parseInt(c[4]);
			flatArmour = c.length > 5 && !c[5].isEmpty() ? Integer.parseInt(c[5]) : 0;
			undead = c.length > 6 && c[6].contains("u");
			demon = c.length > 6 && c[6].contains("d");
			dragon = c.length > 6 && c[6].contains("r");
			rule = c.length > 8 && !c[8].isEmpty() ? BoltCalc.Rule.valueOf(c[8]) : BoltCalc.Rule.NONE;
			Set<String> categories = new HashSet<>();
			if (c.length > 7)
			{
				for (String category : c[7].split(";"))
				{
					String key = taskKey(category);
					if (!key.isEmpty())
					{
						categories.add(key);
					}
				}
			}
			slayer = Collections.unmodifiableSet(categories);
		}
	}

	private final Map<Integer, Monster> monsters = new HashMap<>();
	private final Set<String> categories = new HashSet<>();

	BoltData() throws IOException
	{
		InputStream in = BoltData.class.getResourceAsStream("monsters.tsv");
		if (in == null)
		{
			throw new IOException("missing resource monsters.tsv");
		}
		try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = r.readLine()) != null)
			{
				if (!line.isEmpty() && !line.startsWith("#"))
				{
					Monster m = new Monster(line.split("\t", -1));
					monsters.put(Integer.parseInt(line.substring(0, line.indexOf('\t'))), m);
					categories.addAll(m.slayer);
				}
			}
		}
	}

	Monster monster(int npcId)
	{
		return monsters.get(npcId);
	}

	/**
	 * The tasks given by the last monster of a cave, which are of all the cave's (OSRS Wiki, Slayer task/TzHaar: "every
	 * volcanic creature killed in their respective area", with the helmet's bonus "for the entire run").
	 */
	private static final Map<String, Set<String>> CAVES = Map.of(
		"tztok-jad", Set.of("Tz-Kih", "Tz-Kek", "Tok-Xil", "Yt-MejKot", "Ket-Zek", "Yt-HurKot", "TzTok-Jad"),
		"tzkal-zuk", Set.of("Jal-Nib", "Jal-MejRah", "Jal-Ak", "Jal-AkRek-Mej", "Jal-AkRek-Xil", "Jal-AkRek-Ket", "Jal-ImKot",
			"Jal-Xil", "Jal-Zek", "JalTok-Jad", "Yt-HurKot", "Jal-MejJak", "TzKal-Zuk"));

	/**
	 * Whether a monster is of the player's Slayer task: TRUE or FALSE when the task is a known
	 * category or a cave's, null when it is not (then nothing is assumed).
	 */
	Boolean onTask(String taskName, Monster monster)
	{
		String key = taskKey(taskName);
		if (monster != null && CAVES.containsKey(key))
		{
			return CAVES.get(key).contains(monster.name);
		}
		if (key.isEmpty() || key.equals("boss") || key.equals("bosse") || !categories.contains(key) || monster == null)
		{
			return null;
		}
		return monster.slayer.contains(key);
	}

	/**
	 * The monsters a boss task is done on, by the task's name ({@link #bossKey}), when they are not just the one named: the
	 * bosses the OSRS Wiki (Boss Slayer, 2026-12-24) lets kill instead, the brothers, kings and guardians of a task named for
	 * all of them, and the Kraken of "The Cave Kraken Boss". The task names are those of RuneLite's Slayer plugin.
	 */
	private static final Map<String, List<String>> BOSS_TASK_TARGETS = new HashMap<>();

	static
	{
		BOSS_TASK_TARGETS.put("barrows brothers", Arrays.asList("ahrim the blighted", "dharok the wretched",
			"guthan the infested", "karil the tainted", "torag the corrupted", "verac the defiled"));
		BOSS_TASK_TARGETS.put("callisto", Arrays.asList("callisto", "artio"));
		BOSS_TASK_TARGETS.put("venenatis", Arrays.asList("venenatis", "spindel"));
		BOSS_TASK_TARGETS.put("vet'ion", Arrays.asList("vet'ion", "calvar'ion"));
		BOSS_TASK_TARGETS.put("crazy archaeologists", Arrays.asList("crazy archaeologist", "deranged archaeologist"));
		BOSS_TASK_TARGETS.put("dagannoth kings", Arrays.asList("dagannoth rex", "dagannoth prime", "dagannoth supreme"));
		BOSS_TASK_TARGETS.put("grotesque guardians", Arrays.asList("dusk", "dawn"));
		BOSS_TASK_TARGETS.put("cave kraken boss", Collections.singletonList("kraken"));
		BOSS_TASK_TARGETS.put("abyssal sire", Arrays.asList("abyssal sire", "respiratory system"));
	}

	/** A boss's or a boss task's name as compared here: lower case, without a leading "the". */
	static String bossKey(String name)
	{
		String key = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
		return key.startsWith("the ") ? key.substring(4) : key;
	}

	/**
	 * Whether a monster is of the player's boss task: the boss named, or one the wiki lets kill instead.
	 *
	 * @param konar whether Konar gave the task: on hers the Deranged archaeologist does not stand in for the Crazy one
	 */
	static boolean onBossTask(String bossTaskName, Monster monster, boolean konar)
	{
		String task = bossKey(bossTaskName);
		String name = bossKey(monster == null ? null : monster.name);
		if (task.isEmpty() || konar && name.equals("deranged archaeologist"))
		{
			return false;
		}
		return BOSS_TASK_TARGETS.getOrDefault(task, Collections.singletonList(task)).contains(name);
	}

	/** A Slayer task or category name as compared here: lower case, without the plural "s". */
	static String taskKey(String name)
	{
		if (name == null)
		{
			return "";
		}
		String key = name.trim().toLowerCase(Locale.ROOT);
		return key.endsWith("s") && !key.endsWith("ss") ? key.substring(0, key.length() - 1) : key;
	}
}
