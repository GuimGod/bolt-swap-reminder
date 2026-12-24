package com.boltswapreminder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.plugins.specialcounter.SpecialWeapon;
import org.junit.Test;

/** The plugin's whole path in a fake game ({@link FakeGame}): from what the game shows to the reminder. */
public class WholeFightTest
{
	private static final int DURADEL = 1;
	private static final int VORKATH = 8061;
	private static final int KING_BLACK_DRAGON = 239;
	private static final int CORPOREAL_BEAST = 319;
	/** The Dragon hunter crossbow, the elite Void set and the Salve amulet(ei): everything that counts at Vorkath. */
	private static final int[] HUNTER = {11664, 22109, 12018, 21012, 13072, 21000, 13073, 8842, 13237, 28310, FakeGame.RUBY};
	private static final int[] HELMET = {11865, 22109, 19547, 26374, 27238, 27241, 26235, 13237, 28310, FakeGame.RUBY};
	private static final int[] MASORI = {27235, 22109, 19547, 26374, 27238, 27241, 26235, 13237, 28310, FakeGame.RUBY};

	@Test
	public void vorkathWithEveryBonus() throws Exception
	{
		assertEquals(259, new FakeGame(VORKATH, HUNTER).switchAt(750));
	}

	@Test
	public void theHelmetCountsOnItsTaskOnly() throws Exception
	{
		int without = new FakeGame(KING_BLACK_DRAGON, HELMET).switchAt(255);
		int with = new FakeGame(KING_BLACK_DRAGON, HELMET).task("Black dragons", DURADEL).switchAt(255);
		assertNotEquals(without, with);
		assertEquals("the boss's own task", with,
			new FakeGame(KING_BLACK_DRAGON, HELMET).bossTask("The King Black Dragon", DURADEL).switchAt(255));
		assertEquals("another boss's", without, new FakeGame(KING_BLACK_DRAGON, HELMET).bossTask("Vorkath", DURADEL).switchAt(255));
		FakeGame krystilias = new FakeGame(KING_BLACK_DRAGON, HELMET).task("Black dragons", BoltSwapReminderPlugin.KRYSTILIA);
		assertEquals("Krystilia's, out of the Wilderness", without, krystilias.switchAt(255));
		krystilias.varbits.put(VarbitID.INSIDE_WILDERNESS, 1);
		assertEquals("Krystilia's, in it", with, krystilias.switchAt(255));
	}

	@Test
	public void theCavesMonstersAreOfTheirLastOnesTask() throws Exception
	{
		int jalZek = 7699;
		int without = new FakeGame(jalZek, HELMET).switchAt(220);
		int with = new FakeGame(jalZek, HELMET).task("TzHaar", DURADEL).switchAt(220);
		assertNotEquals(without, with);
		assertEquals(with, new FakeGame(jalZek, HELMET).task("TzKal-Zuk", DURADEL).switchAt(220));
		assertEquals(without, new FakeGame(jalZek, HELMET).task("TzTok-Jad", DURADEL).switchAt(220));
	}

	@Test
	public void aFriendFollowingIsNoFightWithAPlayer() throws Exception
	{
		FakeGame game = new FakeGame(VORKATH, HUNTER);
		game.health(100, 750);
		game.followed = true;
		assertEquals("Diamond +7.1%", game.tick());
		game.varbits.put(VarbitID.PVP_AREA_CLIENT, 1);
		assertEquals("", game.tick());
	}

	@Test
	public void theBoltsLeftInAQuiverCountWhileItIsWorn() throws Exception
	{
		int[] gear = {11664, 22109, 12018, 21012, 13072, 21000, 13073, 8842, 13237, 28310, 20220};
		FakeGame banked = new FakeGame(VORKATH, gear);
		banked.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO, FakeGame.RUBY);
		banked.varps.put(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT, 500);
		banked.health(700, 750);
		assertEquals("nothing loaded, diamond bolts carried", "Diamond", banked.tick());
		gear[1] = 28955;
		FakeGame wearing = new FakeGame(VORKATH, gear);
		wearing.varps.putAll(banked.varps);
		wearing.health(700, 750);
		assertEquals("Diamond -8.7% not yet", wearing.tick());
	}

	@Test
	public void theHealthOfTheBarStaysWhileItIsHidden() throws Exception
	{
		FakeGame game = new FakeGame(VORKATH, HUNTER);
		assertEquals("not seen yet", "", game.tick());
		game.healthRatio = 4;
		game.healthScale = 30;
		String shown = game.tick();
		assertEquals("Diamond", shown.split(" ")[0]);
		game.healthRatio = -1;
		game.healthScale = -1;
		assertEquals(shown, game.tick());
		game.attackAnother();
		assertEquals("another monster's is not known", "", game.tick());
	}

	@Test
	public void theMonsterIsTheOneFoughtFor15SecondsAfterTheLastAttack() throws Exception
	{
		FakeGame game = new FakeGame(VORKATH, HUNTER);
		game.health(100, 750);
		String shown = game.tick();
		assertEquals("Diamond +7.1%", shown);
		game.attacking = false;
		game.tick += 24;
		assertEquals("25 ticks later", shown, game.tick());
		assertEquals("and one more", "", game.tick());
		game.attacking = true;
		assertEquals(shown, game.tick());
		game.attacking = false;
		assertEquals(shown, game.tick());
		game.dead = true;
		assertEquals("dead", "", game.tick());
	}

	/** Against a monster that takes nothing from the bolts neither kind is pointed out, nor any to put on. */
	@Test
	public void nothingIsShownAgainstAMonsterImmuneToTheBolts() throws Exception
	{
		int[] none = MASORI.clone();
		none[none.length - 1] = 20220;
		// Tekton, Dusk, a Guardian, a kurask, a vyrewatch
		for (int npc : new int[]{7540, 7888, 7569, 410, 8252})
		{
			for (int[] gear : new int[][]{MASORI, none})
			{
				FakeGame game = new FakeGame(npc, gear);
				assertEquals(npc + " before its health shows", "", game.tick());
				game.health(20, 300);
				assertEquals(String.valueOf(npc), "", game.tick());
				game.attacking = false;
				assertEquals(npc + " a step aside", "", game.tick());
			}
		}
		FakeGame gone = new FakeGame(7540, none);
		gone.health(20, 300);
		gone.tick();
		gone.attacking = false;
		gone.tick += BoltSwapReminderPlugin.REMEMBER_TICKS;
		assertEquals("the fight over, bolts to put on as ever", "Diamond", gone.tick());
	}

	/** A Vampyre Juvinate takes damage from the bolts only with Efaritay's aid on. */
	@Test
	public void efaritaysAidLetsTheBoltsHurtAVampyre() throws Exception
	{
		int juvinate = 5636;
		int[] gear = MASORI.clone();
		FakeGame without = new FakeGame(juvinate, gear);
		without.health(20, 150);
		assertEquals("", without.tick());
		gear[8] = 21140;
		FakeGame with = new FakeGame(juvinate, gear);
		with.health(20, 150);
		assertEquals("Diamond", with.tick().split(" ")[0]);
	}

	/** The report still says which monster it was once the fight is over. */
	@Test
	public void theLastMonsterFoughtGoesWithAReport() throws Exception
	{
		FakeGame game = new FakeGame(VORKATH, HUNTER);
		assertNull(game.plugin.reportMonster());
		game.tick();
		assertEquals(VORKATH, game.plugin.reportMonster().id);
		game.attacking = false;
		game.tick += 1000;
		game.tick();
		assertEquals("long after", VORKATH, game.plugin.reportMonster().id);
		assertEquals("monster", game.plugin.reportMonster().name);
		// talking to a banker is no fight
		game.harmless = true;
		game.attacking = true;
		game.tick();
		assertEquals("with a banker", VORKATH, game.plugin.reportMonster().id);
		game.attacking = false;
		game.tick += 1000;
		game.tick();
		assertEquals("after a banker", VORKATH, game.plugin.reportMonster().id);
	}

	@Test
	public void theCorporealBeastKeepsItsDrainsWhileThePlayerIsAway() throws Exception
	{
		int full = new FakeGame(CORPOREAL_BEAST, MASORI).switchAt(2000);
		FakeGame game = new FakeGame(CORPOREAL_BEAST, MASORI);
		game.health(2000, 2000);
		game.tick();
		for (int i = 0; i < 3; i++)
		{
			game.specialAttack(SpecialWeapon.ELDER_MAUL, 30);
		}
		int drained = game.switchAt(2000);
		assertNotEquals(full, drained);
		game.leaveFor(15);
		assertEquals(drained, game.switchAt(2000));
		game.leaveFor(299);
		assertNotEquals("just under three minutes", full, game.switchAt(2000));
		game.leaveFor(301);
		assertEquals("just over", full, game.switchAt(2000));
	}
}
