# Player guide

Critfall turns Minecraft fights into tabletop rolls: every attack rolls a d20 to hit, and damage comes from
dice.

## What changes when I install Critfall?

- Every attack, yours and the mobs', rolls a d20 plus an attack bonus against the target's Armor Class (AC).
  Equal or higher hits. Lower misses and does no damage, but the target still turns on whoever attacked it,
  as after a hit, even when the attack came from far away.
- A hit rolls its damage from dice, such as `1d8+2`, instead of dealing a fixed amount.
- A natural 20 is a critical hit. A natural 1 always misses and can be a fumble.
- Falling, fire, drowning, starving, wither and similar damage don't roll. They work as in vanilla.
- Fights take a little longer, since some attacks miss.

## What do I need to play?

- Minecraft 1.21.1 with NeoForge, or with Fabric and Fabric API.
- On a server, only the server needs Critfall. Without it in your own game you still see every roll as a line
  above your hotbar. With it you also get flavor lines in chat, sounds and particles.
- On Fabric, Mod Menu is optional. It adds a button that opens Critfall's settings.

## How likely am I to hit?

- Your attack bonus is half your weapon's attack damage, rounded down, plus 5. An iron sword (6 attack damage)
  gives +8, a bare hand +5.
- Your AC is 10, plus a quarter of your armor points and a quarter of your armor toughness, each rounded down.
  No armor is AC 10, full iron armor AC 13. Armor still reduces the damage of hits that land, as in vanilla.
- Every vanilla mob has its own AC, attack bonus and damage dice from Critfall; a ravager, for one, has AC 15
  and +7. A mob from another mod gets them from its armor and attack damage, unless your modpack set its own.
- A jump attack, a critical hit in vanilla, rolls with advantage instead: two d20, keep the higher.

## What does the roll on my screen mean?

After each attack a line above your hotbar shows the roll:

`d20 13+8=21 vs AC 12 — HIT 1d8+2 = 6`

- `d20 13+8=21`: the die showed 13, plus an attack bonus of 8, for 21.
- `vs AC 12`: the target's Armor Class.
- `HIT 1d8+2 = 6`: the damage dice and what they rolled. A miss shows `MISS`.
- An arrow after the damage, such as `= 12 → 7`, is the health the hit really took after Protection,
  Resistance or absorption.
- With advantage both dice show: `d20 adv 7/18 → 18+8=26`.

You see the rolls of your own attacks and of attacks on you.

## What happens on a natural 20 or a natural 1?

- A natural 20 always hits and is a critical hit, `CRIT!`. Its damage dice count as their highest roll. With a
  vanilla weapon or tool, it may also slow the target for 3 seconds or knock it back.
- A natural 1 always misses. It becomes a fumble, `FUMBLE!`, only if a second d20 rolls under 10. Otherwise it is
  a plain miss and the line says `NAT 1 — no fumble`.
- A fumble with a vanilla sword, axe, pickaxe, shovel, hoe, mace or trident may turn your swing onto someone
  within 4 blocks, another player included, though the server's PvP rules still apply. A fumble with a bare hand
  does nothing more. Fumbles don't damage your weapon unless the server turns that on.
- After a fumble, your natural 1s are plain misses for 10 seconds.

## Which keys and commands do I use?

None. Critfall adds no keys, and you fight as you always do. Its `/critfall` commands are for server operators
and modpack makers; see [commands](commands.md).

## Can I change the rules?

- In single player, open Mods, then Critfall, then Config. On Fabric, use Mod Menu's config button. The main page
  has the three [presets](presets.md), Tempered (the default), Classic and Lite, and switches for attack rolls,
  damage dice, crits and fumbles. Every rule is in [rules config](rules-config.md).
- On a server, the server's owner sets the rules.
- What your own game shows is yours to set: `config/critfall/client.json` turns the roll line, flavor lines,
  sounds and particles on or off. See [client feedback](client-feedback.md).

## How does Critfall work with the other Modroll mods?

Each of these needs Critfall. Critfall works without them.

- [Checks](https://modroll.studio/mods/checks/docs) gives you ability scores and skills, and Critfall's attack,
  damage and saving rolls and your AC use them.
- [Initiative](https://modroll.studio/mods/initiative/docs) turns a fight into turns, and you act on your own
  turn.
- [Headless Horseman](https://modroll.studio/mods/headless-horseman/docs) adds a boss whose attacks roll
  through Critfall.

## Where can I read more?

- [FAQ](faq.md): fire that doesn't roll, armor, fumbles, slower fights and more.
- [Dice expressions](dice-expressions.md): what notation like `2d6+3` means.
- [Client feedback](client-feedback.md): every kind of roll line, and what a game without Critfall shows.
