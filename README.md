# Bolt Swap Reminder

Ruby bolts (e) deal a share of the monster's **current** health when their effect goes off, so they are worth less and less as the fight goes on. At some point diamond bolts (e) deal more. Where that point is depends on your own gear, on the crossbow and on the monster.

With a crossbow in hand, one of the two kinds in the ammunition slot (or in the Dizana's quiver you wear, when the slot holds no bolts the crossbow can fire) and the other in your inventory (loose, or in a bolt pouch, which cannot swap them in while you have a Dizana's quiver on you), this plugin works out which of the two deals more to the monster you are fighting **at the health it has now**, and shows you the other bolts as soon as they are the better ones: their icon, their name and how much more they would deal ("Diamond +12%"), and an outline in the inventory.

With a crossbow in hand and no bolts on at all, the bolts to put on are shown the same way: the better of the ruby and diamond bolts in your inventory against the monster you are fighting, or, with no monster yet, the ruby ones first, then the diamond ones, then any others.

## What goes into the figure

- Your boosted Ranged level, your prayers, the ranged attack and strength of everything you wear, and the strength of each of the two bolts (so ruby and diamond, plain or dragon, in any mix).
- The crossbow: a Zaryte crossbow makes both effects stronger.
- The Kandarin hard diary, which makes either effect a tenth more likely.
- The monster's defence against crossbows and its hitpoints, from a bundled table, and its health from the bar the game draws.
- The monster's Defence **after special attacks**: a Bandos godsword, Dragon warhammer, Elder maul, Arclight or Emberlight, Accursed sceptre, Bone dagger, Dorgeshuun crossbow or Barrelchest anchor that lands lowers it, each one from what the one before left, never below the monster's floor, and it comes back with time. The Corporeal Beast keeps what you took off while you go and restore your special attack, up to the three minutes it takes to heal (one that someone else killed meanwhile cannot be told apart). Your own special attacks are read from the game; your party's come through RuneLite's Special Attack Counter (it must be on for them and for you, in the same party). The rules are the Combat Check plugin's, checked against the OSRS Wiki DPS calculator. A fight immune to drains (the awakened Desert Treasure II bosses, the Moons of Peril, Demonic Brutus) keeps its Defence, and a monster that changes into a form with another Defence starts again from it.
- An imbued Slayer helmet (or V's helm, which acts as one) on a monster of your task, a boss task's boss included, and all of the Fight Caves or the Inferno when the task is TzTok-Jad or TzKal-Zuk; on a task of Krystilia's only inside the Wilderness, and never in the awakened Desert Treasure II fights. A Salve amulet (i) or (ei) against the undead, and an Amulet of avarice against revenants.
- The Void Knight ranged set, plain or elite, the Dragon hunter crossbow against dragons, and a charged Dizana's quiver.
- What the monster does to the hits it takes: flat armour, the Kraken's seventh, the third of the Great Olm's hands, of the Ice demon and of Slagilith, the quarter of zogres and skogres, the limits of Zulrah, the Fragment of Seren, the Hueycoatl's tail and Verzik Vitur's first phase, the Wardens' second phase and the Respiratory systems. Vardorvis' Defence falls with his hitpoints, and the awakened Desert Treasure II bosses have their own Defence.
- The Corporeal Beast's halving of ranged damage, the ruby effect included: halved before its limit of 100, as the OSRS Wiki's strategy page says (the wiki's calculator leaves the effect whole).

The two effects, as the OSRS Wiki gives them:

| Bolts | Chance | Effect |
|---|---|---|
| Ruby (e) | 6% (6.6% with the diary) | 20% of the monster's current health, at most 100. With a Zaryte crossbow: 22%, at most 110. On the Gemstone Crab: at most 60 (66). Nothing under 10 hitpoints of your own |
| Diamond (e) | 10% (11% with the diary) | The shot cannot miss and rolls up to 115% of your max hit. With a Zaryte crossbow: 126% |

The tests compare the figure with the OSRS Wiki calculator over 1,344 cases (three crossbows, both tiers of bolt, eight monsters at seven healths, with and without the diary) and check that the better bolt is the same one wherever the two are not all but tied. Another 3,120 cases cover the gear and the monsters with a rule of their own listed above, except the Corporeal Beast, and must match it to a twentieth of a percent.

## What it never does

- It does not click, equip or change anything. It only draws.
- It says nothing about what a monster is going to do. It reads the health bar the game already shows.
- It says nothing in a fight with another player, in the Wilderness or wherever players can attack each other (a friend following you is no fight), and it compares nothing until the monster's health bar has shown (while it hides, the last health it showed counts).
- It says nothing against a monster that takes no damage from these bolts: Tekton, Dusk, the Guardians and glowing crystals of the Chambers of Xeric, the cyclopes and animated armour of the Warriors' Guild, turoths and kurasks, vyrewatch and the other vampyres of their tier (Vampyre Juvinates too, unless you wear Efaritay's aid), the Mage Arena II bosses, the Penance Queen, the Tanglefoot, Fareed and the Fire Warrior of Lesarkus.
- It shows nothing unless the weapon you wear is a crossbow that fires ruby or diamond bolts (e): the Adamant crossbow and up (Rune, Dragon, Dragon hunter, Armadyl, Zaryte). Not the Dorgeshuun crossbow, Karil's crossbow, the hunters' crossbows, the ascension crossbows or the crossbows below adamant, and not while a grapple is in your ammunition slot (a shortcut, not a fight). It never points at bolts your crossbow cannot fire, such as dragon bolts with a Rune crossbow.

## Settings

The other bolts are pointed out as soon as they deal more, by any margin and with no wait. The monster stays the one being fought for 15 seconds after your last attack on it, so the reminder does not go away when you step aside or wait out a phase. When the other bolts are in Dizana's quiver, under the ones in the ammunition slot, the reminder says "(quiver)": taking the slot's bolts off switches to them. When they are in the bolt pouch it says "(pouch)", and the outline is the pouch's.

| Setting | What it is | Default |
|---|---|---|
| Show the difference all the time | Show the other bolts and the difference even while yours are still better ("Diamond -5%", in red), so you can see the switch coming | off |
| Mark them in the inventory | Outline the better bolts in your inventory | on |
| Colour | Colour of the outline | cyan |
| Flash the box | In a fight, the box and the outline in the inventory flash while the other bolts are the better ones, so the switch is hard to miss. Not for the difference shown only for information, nor for the bolts to put on with no monster around | off |
| Flash colour | The colour the box and the outline flash to | bright green |

## Limits

- Ruby and diamond bolts (e) only. The other enchanted bolts are not compared.
- The monster must be in the bundled table, and you must be attacking it.
- The health comes from the health bar, which the game gives in steps: on a monster with a lot of hitpoints it is off by a few. Right at the point where the two bolts tie the reminder may come and go for a moment.
- Not counted: the raid level of the Tombs of Amascut, and the size of the party in the other raids where the game shows no health display of its own; the Royal Titans' distance (ranged is six times as accurate while they are out of melee distance); Bork's flat armour as the Smorks lose health (the 8 of the start is counted; it goes up to 14, and to none while he is stunned); the area of a Konar task; the health the ruby effect costs you; special attacks of players outside your party; the Tonalztics of Ralos' drain (the table has no Magic level); on the Alchemical Hydra, the damage its shield takes off a Bandos godsword hit (the drain counted is the hitsplat's); the Pestilent Bloat's stomp and the Wardens' enrage, which give the Defence back; and a party member's special attack on a monster outside your view.

## Data

Monster defence and hitpoints come from the [OSRS Wiki](https://oldschool.runescape.wiki) through its DPS calculator project, or from its monster infoboxes where those are newer; each monster's Slayer category comes from the wiki's monster infoboxes.

## Bug or suggestion

Click "Bug or suggestion" in the plugin's settings: it opens a window where you write what is wrong or what you would like. Under your words it shows exactly what goes with them: the plugin's name, the monster you are fighting or the last one you fought, the ids and amounts of the items you wear and carry, and the map region. No name of yours or of your account.

- "Send the report" sends it to the author's Google Form. Nothing is sent until you press it, and it can be pressed once you have written something.
- "Open the report on GitHub" opens a new issue with the text filled in, for you to post.
- "Copy the report" puts it on the clipboard.
