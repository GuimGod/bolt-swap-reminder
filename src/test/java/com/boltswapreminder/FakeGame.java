package com.boltswapreminder;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Function;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

/**
 * A fake game for the plugin's whole path (onGameTick to the reminder), with RuneLite's own ItemManager: the client, the
 * local player and the monster fought, all as plain proxies over the fields here. The player has 112 Ranged, Rigour and the
 * Kandarin hard diary.
 */
final class FakeGame
{
	static final int RUBY = 21944;
	static final int DIAMOND = 21946;

	private static final int BOSS_TASKS = 98;

	private static final Map<Integer, String> NAMES = new HashMap<>();
	private static final Map<Integer, ItemStats> STATS = new HashMap<>();

	static
	{
		item(11664, "Void ranger helm", 0, 0, 0, 0);
		item(11865, "Slayer helmet (i)", 0, 3, 0, 0);
		item(27235, "Masori mask (f)", 0, 12, 2, 0);
		item(22109, "Ava's assembler", 1, 8, 2, 0);
		item(28902, "Dizana's max cape", 1, 18, 3, 0);
		item(28955, "Blessed Dizana's quiver", 1, 18, 3, 0);
		item(12018, "Salve amulet(ei)", 2, 0, 0, 0);
		item(19547, "Necklace of anguish", 2, 15, 5, 0);
		item(21012, "Dragon hunter crossbow", 3, 95, 0, 6);
		item(26374, "Zaryte crossbow", 3, 110, 0, 6);
		item(13072, "Elite void top", 4, 0, 0, 0);
		item(27238, "Masori body (f)", 4, 43, 4, 0);
		item(21000, "Twisted buckler", 5, 18, 10, 0);
		item(13073, "Elite void robe", 7, 0, 0, 0);
		item(27241, "Masori chaps (f)", 7, 27, 2, 0);
		item(8842, "Void knight gloves", 9, 0, 0, 0);
		item(26235, "Zaryte vambraces", 9, 18, 2, 0);
		item(13237, "Pegasian boots", 10, 12, 1, 0);
		item(28310, "Venator ring", 12, 10, 2, 0);
		item(21140, "Efaritay's aid", 12, 0, 0, 0);
		item(20220, "Holy blessing", 13, 0, 0, 0);
		item(RUBY, "Ruby dragon bolts (e)", 13, 0, 122, 0);
		item(DIAMOND, "Diamond dragon bolts (e)", 13, 0, 122, 0);
	}

	final Map<Integer, Integer> varps = new HashMap<>();
	final Map<Integer, Integer> varbits = new HashMap<>();
	final BoltSwapReminderPlugin plugin = new BoltSwapReminderPlugin();
	int tick = 100;
	/** The bar over the monster, -1 while it does not show. */
	int healthRatio = -1;
	int healthScale = -1;
	/** Whether another player has the local one as their target. */
	boolean followed;
	/** Whether the player is attacking the monster now, and whether it has died. */
	boolean attacking = true;
	boolean dead;

	/** Whether the target is a banker, say: no row in the table and no combat level. */
	boolean harmless;

	private final int npcId;
	private final int[] worn = new int[14];
	private final int[] carried = {DIAMOND};
	private String task;
	private NPC npc;
	private final Player me = proxy(Player.class, Collections.singletonMap("getInteracting", a -> attacking ? npc : null));
	private final Player other = proxy(Player.class, Collections.singletonMap("getInteracting", a -> followed ? me : null));
	private final WorldView view = proxy(WorldView.class, Map.of("players",
		a -> proxy(IndexedObjectSet.class, Map.of("iterator", b -> Arrays.asList(me, other).iterator()))));

	FakeGame(int npcId, int... gear) throws Exception
	{
		this.npcId = npcId;
		for (int id : gear)
		{
			worn[STATS.get(id).getEquipment().getSlot()] = id;
		}
		varbits.put(VarbitID.KANDARIN_DIARY_HARD_COMPLETE, 1);
		npc = monster();
		Client client = client();
		set(plugin, "client", client);
		set(plugin, "itemManager", items(client));
		set(plugin, "data", new BoltData());
		set(plugin, "config", proxy(BoltSwapReminderConfig.class, Map.of("alwaysShow", a -> true)));
	}

	/** A Slayer task, by the name the game gives it. */
	FakeGame task(String name, int master)
	{
		task = name;
		varps.put(VarPlayerID.SLAYER_COUNT, 20);
		varps.put(VarPlayerID.SLAYER_TARGET, 1);
		varbits.put(VarbitID.SLAYER_MASTER, master);
		return this;
	}

	/** A boss task, by the name the game gives the boss's. */
	FakeGame bossTask(String name, int master)
	{
		task(name, master);
		varps.put(VarPlayerID.SLAYER_TARGET, BOSS_TASKS);
		varbits.put(VarbitID.SLAYER_TARGET_BOSSID, 5);
		return this;
	}

	/** The game's own display of a boss's health. */
	void health(int now, int full)
	{
		varps.put(VarPlayerID.HPBAR_HUD_NPC, npcId);
		varbits.put(VarbitID.HPBAR_HUD_BASEHP, full);
		varbits.put(VarbitID.HPBAR_HUD_HP, now);
	}

	/** One tick more: what the plugin shows then, with a "not yet" where it is not to be done now; "" for nothing. */
	String tick()
	{
		tick++;
		plugin.onGameTick(new GameTick());
		BoltSwapReminderPlugin.Reminder r = plugin.reminder();
		return r == null ? "" : r.text + (r.better ? "" : " not yet");
	}

	/** The highest health at which the plugin asks for the diamond bolts, one hitpoint at a time from {@code full} down. */
	int switchAt(int full)
	{
		int now = tick;
		for (int hitpoints = full; hitpoints > 0; hitpoints--)
		{
			health(hitpoints, full);
			tick = now;
			String shown = tick();
			if (shown.startsWith("Diamond") && !shown.endsWith("not yet"))
			{
				return hitpoints;
			}
		}
		return 0;
	}

	/** A special attack that landed on the monster, for this much damage. */
	void specialAttack(net.runelite.client.plugins.specialcounter.SpecialWeapon weapon, int damage) throws ReflectiveOperationException
	{
		Field f = BoltSwapReminderPlugin.class.getDeclaredField("drains");
		f.setAccessible(true);
		((DrainTracker) f.get(plugin)).add(npc.getIndex(), npc, weapon, damage, false, tick);
	}

	/** The player goes out of the monster's sight and is back this many ticks later. */
	void leaveFor(int ticks)
	{
		plugin.onNpcDespawned(new NpcDespawned(npc));
		tick += ticks;
		npc = monster();
		plugin.onNpcSpawned(new NpcSpawned(npc));
	}

	/** The player turns to another monster of the same kind, whose health bar has not shown yet. */
	void attackAnother()
	{
		npc = monster();
		healthRatio = -1;
		healthScale = -1;
	}

	private NPC monster()
	{
		Map<String, Function<Object[], Object>> m = new HashMap<>();
		m.put("getId", a -> harmless ? 1613 : npcId);
		m.put("getCombatLevel", a -> 0);
		m.put("getIndex", a -> 7);
		m.put("getName", a -> "monster");
		m.put("getHealthRatio", a -> healthRatio);
		m.put("getHealthScale", a -> healthScale);
		m.put("isDead", a -> dead);
		return proxy(NPC.class, m);
	}

	private Client client()
	{
		Map<String, Function<Object[], Object>> m = new HashMap<>();
		m.put("getTickCount", a -> tick);
		m.put("getGameState", a -> GameState.LOGGED_IN);
		m.put("isClientThread", a -> true);
		m.put("getLocalPlayer", a -> me);
		m.put("getTopLevelWorldView", a -> view);
		m.put("getItemContainer", a -> container(a[0].equals(InventoryID.WORN) ? worn : carried));
		m.put("getVarpValue", a -> varps.getOrDefault(a[0], 0));
		m.put("getVarbitValue", a -> varbits.getOrDefault(a[0], 0));
		m.put("getBoostedSkillLevel", a -> a[0] == Skill.RANGED ? 112 : 99);
		m.put("getRealSkillLevel", a -> 99);
		m.put("isPrayerActive", a -> a[0] == Prayer.RIGOUR);
		m.put("getItemDefinition", a -> composition((int) a[0]));
		// the game's tables of Slayer tasks: a boss's row points at the row of the task with its name
		m.put("getDBRowsByValue", a -> Collections.singletonList(a[0].equals(DBTableID.SlayerTaskSublist.ID) ? 500 : 1));
		m.put("getDBTableField", a -> new Object[]{a[0].equals(500) ? (Object) 77 : task});
		// what the bolt pouch holds in each of its places
		m.put("getEnum", a -> proxy(EnumComposition.class, Map.of("getIntValue", b -> -1)));
		return proxy(Client.class, m);
	}

	private static ItemManager items(Client client) throws ReflectiveOperationException
	{
		Constructor<?> made = ItemManager.class.getDeclaredConstructors()[0];
		made.setAccessible(true);
		Object[] with = Arrays.stream(made.getParameterTypes()).map(type -> type == Client.class ? client
			: type == ScheduledExecutorService.class ? proxy(ScheduledExecutorService.class, Map.of())
			: type == ClientThread.class ? new ClientThread() : type == EventBus.class ? new EventBus() : null).toArray();
		ItemManager items = (ItemManager) made.newInstance(with);
		set(items, "itemStats", STATS);
		return items;
	}

	private static ItemContainer container(int[] ids)
	{
		Item[] items = Arrays.stream(ids).mapToObj(id -> new Item(id > 0 ? id : -1, 1)).toArray(Item[]::new);
		return proxy(ItemContainer.class, Map.of("getItems", a -> items,
			"getItem", a -> (int) a[0] < items.length && items[(int) a[0]].getId() > 0 ? items[(int) a[0]] : null));
	}

	private static ItemComposition composition(int id)
	{
		String name = NAMES.getOrDefault(id, "null");
		return proxy(ItemComposition.class, Map.of("getId", a -> id, "getName", a -> name, "getNote", a -> -1,
			"getPlaceholderTemplateId", a -> -1,
			"getIntValue", a -> a[0].equals(ParamID.QUIVER_AMMO_AVAILABLE) && name.contains("Dizana") ? 1 : 0));
	}

	private static void item(int id, String name, int slot, int attack, int strength, int speed)
	{
		NAMES.put(id, name);
		STATS.put(id, new ItemStats(true, 1, 0,
			ItemEquipmentStats.builder().slot(slot).arange(attack).rstr(strength).aspeed(speed).build()));
	}

	private static void set(Object on, String field, Object value) throws ReflectiveOperationException
	{
		Field f = (on instanceof ItemManager ? ItemManager.class : BoltSwapReminderPlugin.class).getDeclaredField(field);
		f.setAccessible(true);
		f.set(on, value);
	}

	/** An object of this interface that answers as given, a default method as written, and anything else with nothing. */
	@SuppressWarnings("unchecked")
	private static <T> T proxy(Class<T> type, Map<String, Function<Object[], Object>> answers)
	{
		InvocationHandler h = (p, method, given) ->
		{
			Object[] args = given == null ? new Object[0] : given;
			Function<Object[], Object> answer = answers.get(method.getName());
			if (answer != null)
			{
				return answer.apply(args);
			}
			switch (method.getName())
			{
				case "equals":
					return p == args[0];
				case "hashCode":
					return System.identityHashCode(p);
				case "toString":
					return type.getSimpleName();
				default:
			}
			if (method.isDefault())
			{
				Class<?> in = method.getDeclaringClass();
				return MethodHandles.privateLookupIn(in, MethodHandles.lookup()).unreflectSpecial(method, in).bindTo(p)
					.invokeWithArguments(args);
			}
			Class<?> r = method.getReturnType();
			return !r.isPrimitive() || r == void.class ? null : r == boolean.class ? (Object) false : r == int.class ? (Object) 0
				: r == long.class ? (Object) 0L : r == float.class ? (Object) 0f : (Object) 0d;
		};
		return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, h);
	}
}
