<img src="docs/logo.png" alt="Pixel-art command block with a green upgrade arrow" width="128" align="right">

# ravistarr's better commands

[![Modrinth downloads](https://img.shields.io/modrinth/dt/idLZenKH?logo=modrinth&label=Modrinth)](https://modrinth.com/mod/idLZenKH)
[![Build](https://github.com/aaravchour/bettercommands/actions/workflows/build.yml/badge.svg)](https://github.com/aaravchour/bettercommands/actions/workflows/build.yml)

**ravistarr's better commands** combines [Better Enchant Command](#enchantment-features)
and [Better Effect Command](#effect-features) into a single Fabric mod for
**Minecraft Java 26.4.1** (Java 25+, Fabric Loader 0.20.1+, Fabric API 0.169.5+26.4.1).
It widens `/enchant`, `/effect give` and `/attribute` far beyond vanilla limits, makes the
underlying numeric effects behave safely at extreme levels, makes `/give` far easier to use,
gives `/execute` new conditions, lets `/locate` search farther without freezing the server,
and makes every command easier to use: typo fixes, undo, examples and plain-word `/summon`.

This is the merged successor of two separate projects. **Do not install it
alongside either original mod** — the mod declares `breaks` entries so Fabric
Loader refuses to load duplicates on the same classpath. Remove the old
`betterenchantcommand` / `bettereffectcommand` jars when installing this one.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.4.1.
2. Put these in your `mods` folder:
   - **ravistarr's better commands**, from [Modrinth](https://modrinth.com/mod/idLZenKH),
     [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-enchant-commands) or [GitHub releases](https://github.com/aaravchour/bettercommands/releases)
   - [Fabric API](https://modrinth.com/mod/fabric-api) (required)
   - [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config](https://modrinth.com/mod/cloth-config)
     (optional: a settings button and the tabbed settings screen)
3. Remove any old `betterenchantcommand` or `bettereffectcommand` jars.

On a server, install the mod and Fabric API on the server. Players don't need the mod to
join, but players who have it see raised attribute limits (reach, step height, scale)
without rubber-banding; see [`docs/attribute-limits.md`](docs/attribute-limits.md).

The [Modrinth](https://modrinth.com/mod/idLZenKH) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-enchant-commands) pages used to host Better Enchant Command alone; from 2.0.0 they
host this merged mod.

## Supported versions

| Mod version | Minecraft | Loader | Java | Fabric API |
| --- | --- | --- | --- | --- |
| 2.1.0 | 26.4.1 | Fabric 0.20.1+ | 25+ | 0.169.5+26.4.1 |
| 2.0.0 | 26.4.1 | Fabric 0.20.1+ | 25+ | 0.169.5+26.4.1 |
| 1.0.0 | 26.2 | Fabric 0.19.5+ | 25+ | 0.160.0+26.2 |

Only the newest Minecraft version gets updates. Forge and NeoForge are not supported; the
old Forge, NeoForge, 1.21.x and 26.1.2 ports of the original mods are not part of this
merged mod.

## Enchantment features

- `/enchant` accepts levels up to **2,147,483,647**; values survive saving,
  loading, and network serialization.
- Overflow-safe numeric scaling for Efficiency, Mending, Thorns, Unbreaking,
  Protection (with a diminishing-returns curve above 20 combined points),
  Depth Strider, Swift Sneak, Lure, Quick Charge, Piercing, Loyalty, Flame,
  and more — the full coverage table for all 43 vanilla enchantments is in
  [`docs/enchantment-scaling.md`](docs/enchantment-scaling.md).
- Configurable workload budgets (Frost Walker radius, Multishot projectile
  count, Fortune/Looting drops, movement and impulse caps) keep gameplay cost
  bounded.
- Silk Touch, Infinity, Channeling, and the curses keep their original
  on/off behavior; probabilities stop at 100%.
- Supplied vanilla enchantment data overrides: Flame, Mending, Thorns,
  Unbreaking (a higher-priority data pack may replace them).

## Effect features

- `/effect give` accepts amplifiers up to `2,147,483,647` (displayed levels up
  to 2,147,483,648) and `infinite` durations, through the ordinary vanilla
  command path — chat, command blocks, functions, `/execute run`, console,
  and RCON all share the widened representation.
- Every registered vanilla effect is covered by a documented scaling policy:
  periodic effects accelerate to at most once per tick, probability and
  percentage effects stop at natural endpoints, and movement/instant/absorption
  effects use explicit finite caps. See
  [`docs/effect-scaling.md`](docs/effect-scaling.md).
- Bad Omen, Raid Omen, and Trial Omen follow normal Minecraft conversion flows
  with logarithmically harder, strictly capped raid and trial-chamber scaling;
  reward rolls are independently capped.
- Gameplay and reward limits are fixed in the jar so client prediction and
  server enforcement always agree.

## Attribute features

- `/attribute` goes past vanilla's fixed caps: max health up to 1,000,000 (was 1024),
  attack damage up to 1,000,000 (was 2048), scale from 0.01 to 64 (was 0.0625 to 16),
  step height, jump strength, knockback, armor, and block/entity reach up to 256 (was 64).
- Every range is configurable per attribute, modded attributes included, within hard safety
  ceilings. Fractions and probabilities such as knockback resistance stay locked.
- The server sends its ranges to clients with the mod, so movement, reach and hitboxes don't
  rubber-band. Full table, commands and multiplayer notes:
  [`docs/attribute-limits.md`](docs/attribute-limits.md).

## Give features

- Give up to 100,000 items at once (vanilla stops at 100 stacks). What doesn't fit drops
  packed into shulker boxes instead of hundreds of loose stacks. Configurable.
- Plain-word options with tab completion:
  `/give @s diamond_sword with enchant sharpness 10 name "&6Excalibur" unbreakable`.
- Old pre-1.20.5 NBT commands work again: `diamond_sword{Enchantments:[{id:"sharpness",lvl:5s}]}`.
- Suggestions inside `[...]` for enchantment, potion, effect and attribute IDs.
- `/bettercommands give copy` turns the item in your hand into a copyable `/give` command.
- Everything, settings included: [`docs/give.md`](docs/give.md).

## Execute features

- `if|unless blocks` follows the `max_block_modifications` game rule, like `/fill` and
  `/clone`, instead of a hardcoded 32768 blocks. You can also set a limit for `/execute` alone.
- `execute if entities @e[type=zombie] 10.. run ...` checks how many entities match.
- `execute if chance 0.25 run ...` passes at random.
- `execute if gamerule keep_inventory true run ...` checks a game rule.
- All of these work with `unless` too. Details: [`docs/execute.md`](docs/execute.md).

## Locate features

- Search farther for one search: `/locate biome mushroom_fields 20000`. The server sets the
  maximum, and the default ranges are configurable too.
- Biome searches typed by players run in the background, so the server doesn't freeze.
- Results say which way to head ("Head south-west") as well as the distance.
- Details: [`docs/locate.md`](docs/locate.md).

## Easier commands

- Typos get a "Did you mean ...?" hint with a **[Fix]** button.
- Old game rule names like `keepInventory` still work.
- Durations take units: `/effect give @s speed 5m`, `/weather rain 10m`.
- `/summon zombie ~ ~ ~ with name "Bob" baby armor diamond`: plain words instead of NBT.
- `/bettercommands copy` turns what you look at into a command; `/data get` results copy on click.
- `/help give` shows clickable examples.
- `/bettercommands undo` reverts your last `/fill`, `/clone` or `/setblock`.
- `/kill` on other players and huge `/fill` ask you to confirm.
- Details: [`docs/usability.md`](docs/usability.md).

## Configuration

All settings are in **one screen** (Mod Menu → *ravistarr's better commands*) with
a tab per section: **Display** (numeral style for enchantment levels and effect
amplifiers), **Enchantments**, **Attributes**, **Give**, **Execute**, **Locate** and **Easier Commands**. If
[Cloth Config](https://modrinth.com/project/cloth-config) is installed it
provides the tabbed interface (recommended, optional); without it the mod falls
back to a plain screen with a button per section.

Everything is stored in one file, `config/bettercommands.json`. Upgrading from
1.0.0 or from the original mods? Your old `bettereffectcommand.json` and
`betterenchantcommand.json` are migrated automatically on first launch and
renamed to `*.migrated`.

The enchantment module's settings can also be changed from the server with
`/bettercommands enchant ...`, without editing files or restarting:

| Command | Range | Effect |
| --- | --- | --- |
| `/bettercommands enchant removeAnvilCostLimit [true\|false]` | toggle | Removes the "Too Expensive!" anvil threshold. |
| `/bettercommands enchant forceEnchantAnyItem [true\|false]` | toggle | Bypasses `/enchant`'s item applicability check. |
| `/bettercommands enchant maxEffectRadius <blocks>` | 16–256 | Frost Walker disk radius. |
| `/bettercommands enchant maxProjectiles <count>` | 3–4096 | Multishot projectile cap. |
| `/bettercommands enchant maxEnchantedDrops <count>` | 64–65536 | Enchanted loot function output cap. |
| `/bettercommands enchant maxMovementMultiplier <value>` | 1–64 | Movement/sneak/water attribute cap. |
| `/bettercommands enchant maxEnchantmentImpulse <value>` | 4–256 | Knockback/Riptide/Lunge/Wind Burst cap. |

Attribute ranges are managed with `/bettercommands attribute ...`; see
[`docs/attribute-limits.md`](docs/attribute-limits.md#commands). `/give` settings use
`/bettercommands give ...`; see [`docs/give.md`](docs/give.md). `/execute` settings use
`/bettercommands execute ...`; see [`docs/execute.md`](docs/execute.md#settings). `/locate`
settings use `/bettercommands locate ...`; see [`docs/locate.md`](docs/locate.md#settings). The
easier-commands helpers use `/bettercommands usability ...`; see [`docs/usability.md`](docs/usability.md#settings).

All `/bettercommands` commands need operator permission (level 2, the same as vanilla
`/attribute`). Running a setting name alone shows its current value; toggles flip when run
without an argument. Changes persist to `config/bettercommands.json`
immediately. They work from the console, command blocks, and `/execute`.

Numeral style is a client display setting, so it lives in the Display tab only.
The effect module's gameplay limits are fixed in the jar (see above).

## Build and test

Requires Java 25 (Gradle provisions the toolchain).

```sh
./gradlew build            # compile, unit tests, production + sources jars
./gradlew runGameTest      # server GameTests (72 tests; also run by build)
./gradlew runClientGameTest
```

The distributable is `build/libs/bettercommands-26.4-fabric-2.1.0.jar`.
Test sources are excluded from the distributable.

Cloth Config is compiled against for the tabbed settings screen but is an
optional runtime dependency (`suggests`): install it for the tabbed UI, or
play without it and use the plain fallback screen.

Releases are published to Modrinth and CurseForge by a GitHub Action when a
`v<version>` GitHub release is published; see
[CONTRIBUTING.md](CONTRIBUTING.md#releasing).

## Roadmap: improving every command

`/enchant`, `/effect`, `/attribute`, `/give`, `/execute` and `/locate` are done, and
the easier-commands helpers cover every command (hints, undo, examples). [`docs/command-audit.md`](docs/command-audit.md)
lists every vanilla command with its exact limits (audited against 26.2; re-check a command
against 26.4.1 before working on it),
what lifting each one would cost, and a ranked shortlist of what's next
(`/forceload`, ...).
Requests and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).

## Credits

Developed by **ravistarr**. The enchantment feature set is MIT-licensed
(see [`licenses/BetterEnchantCommand-MIT.txt`](licenses/BetterEnchantCommand-MIT.txt));
the combined work is distributed under GPL-3.0-only
(see [`LICENSE`](LICENSE)).
