# ravistarr's better commands

**ravistarr's better commands** combines [Better Enchant Command](#enchantment-features)
and [Better Effect Command](#effect-features) into a single Fabric mod for
**Minecraft Java 26.2** (Java 25+, Fabric Loader 0.19.5+, Fabric API 0.160.0+26.2).
It widens `/enchant` and `/effect give` far beyond vanilla limits and makes the
underlying numeric effects behave safely at extreme levels.

This is the merged successor of two separate projects. **Do not install it
alongside either original mod** — the mod declares `breaks` entries so Fabric
Loader refuses to load duplicates on the same classpath. Remove the old
`betterenchantcommand` / `bettereffectcommand` jars when installing this one.

## Supported target

| Minecraft | Loader | Java | Fabric API |
| --- | --- | --- | --- |
| 26.2 | Fabric | 25+ | 0.160.0+26.2 |

Other Minecraft versions and loaders (the old 1.21.1 / 1.21.11 / 26.1.2 /
26.2 Forge and NeoForge ports) are **not** part of this merged mod.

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

## Configuration

All settings are in **one screen** (Mod Menu → *ravistarr's better commands*) with
a tab per section: **Display** (numeral style for enchantment levels and effect
amplifiers) and **Enchantments**. If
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

Running a setting name alone shows its current value; toggles flip when run
without an argument. Changes persist to `config/bettercommands.json`
immediately. These commands follow normal server permission rules, so they
work from the console, command blocks, and `/execute` for operators.

Numeral style is a client display setting, so it lives in the Display tab only.
The effect module's gameplay limits are fixed in the jar (see above).

## Build and test

Requires Java 25 (Gradle provisions the toolchain).

```sh
./gradlew build            # compile, unit tests, production + sources jars
./gradlew runGameTest      # server GameTests (42 tests; also run by build)
./gradlew runClientGameTest
```

The distributable is `build/libs/bettercommands-26.2-fabric-1.0.0.jar`.
Test sources are excluded from the distributable.

Cloth Config is compiled against for the tabbed settings screen but is an
optional runtime dependency (`suggests`): install it for the tabbed UI, or
play without it and use the plain fallback screen.

## Roadmap: improving every command

`/enchant` and `/effect` are done. [`docs/command-audit.md`](docs/command-audit.md)
lists every vanilla command with its exact limits (read from the 26.2 jar),
what lifting each one would cost, and a ranked shortlist of what's next
(`/attribute`, `/give`, `/execute if blocks`, `/locate`, `/forceload`, ...).
Requests and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).

## Credits

Developed by **ravistarr**. The enchantment feature set is MIT-licensed
(see [`licenses/BetterEnchantCommand-MIT.txt`](licenses/BetterEnchantCommand-MIT.txt));
the combined work is distributed under GPL-3.0-only
(see [`LICENSE`](LICENSE)).
