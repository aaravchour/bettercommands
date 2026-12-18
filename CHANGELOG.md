# Changelog

## 2.1.0 (2026-12-18)

### Added
- **`/give` module** (see `docs/give.md`):
  - Gives up to 100,000 items per player by default (vanilla stops at 100 stacks). What doesn't
    fit drops packed into shulker boxes, 27 stacks to a box, with a limit on drops per player.
    All of it is configurable, and never stricter than vanilla.
  - Plain-word options: `/give @s diamond_sword with enchant sharpness 10 name "&6Excalibur" unbreakable`,
    with tab completion for every option.
  - Pre-1.20.5 NBT works again (`diamond_sword{Enchantments:[...]}`), converted by the game's
    own upgrader, anywhere an item is typed.
  - Value suggestions inside `[...]` for enchantments, potions, attribute modifiers and dye colors.
  - `/bettercommands give copy` turns the held item into a clickable, copyable `/give` command.
  - A Give settings tab and `/bettercommands give ...` settings commands.
- **`/execute` module** (see `docs/execute.md`):
  - `if|unless blocks` follows the `max_block_modifications` game rule instead of a hardcoded
    32768 blocks, or a limit of its own from the config. Never below vanilla's 32768.
  - New conditions for `if` and `unless`: `entities <targets> <count range>`,
    `chance <0-1>` and `gamerule <rule> <value>` (number rules take a range).
  - An Execute settings tab and `/bettercommands execute ...` settings commands.
- **`/locate` module** (see `docs/locate.md`):
  - An optional range after the target (`/locate biome mushroom_fields 20000`), up to a
    server-set maximum. The default ranges are configurable. Never below vanilla.
  - Biome searches typed by players run on a background thread and report when done.
  - Results say which way to head, and distances no longer overflow past ~46,000 blocks.
  - A Locate settings tab and `/bettercommands locate ...` settings commands.
- **Easier commands** (see `docs/usability.md`):
  - "Did you mean ...?" hints with a click-to-fix button for mistyped commands, IDs and names.
  - Pre-26.4 game rule names (`keepInventory`, `disableRaids`, ...) still work, with their old meaning.
  - Durations with units (`5m`, `1h30m`) in `/effect give` and `/weather`.
  - `/summon <entity> [pos] with name "Bob" baby noai armor diamond ...`, with tab completion.
  - `/bettercommands copy` turns what you look at into a `/summon` or `/setblock` command.
  - `/data get` results copy on click; `/help <command>` shows clickable examples.
  - `/bettercommands undo` for `/fill`, `/clone` and `/setblock`.
  - `/kill` on other players or many entities, and very big `/fill`, ask to be run again first.
  - An Easier Commands settings tab and `/bettercommands usability ...` settings commands.

## 2.0.0 (2026-12-18)

### Changed
- **Now targets Minecraft 26.4.1** (Fabric Loader 0.20.1+, Fabric API 0.169.5+26.4.1).
  26.2 is no longer supported; use 1.0.0 there.
- Published to the existing Better Enchant Command project on Modrinth and CurseForge,
  which now hosts the merged mod.

### Added
- Policy for 26.4's new Freezing effect (binary: its level has no effect in vanilla).
- Release workflow that publishes to Modrinth and CurseForge when a GitHub release is published.
- **`/attribute` module:** configurable ranges replace vanilla's attribute caps (max health,
  attack damage, armor, scale, step height, jump strength, knockback and reach), with hard
  safety ceilings and locked fractions/probabilities. The server sends its ranges to modded
  clients. Manage them with `/bettercommands attribute ...` or the new Attributes settings tab.
  See `docs/attribute-limits.md`.
- New logo and Mod Menu icon: a pixel-art command block with a green upgrade arrow.
- `docs/command-audit.md`: every vanilla command's limits, verified against the 26.2 jar.
- GitHub Actions build, contributing guide, issue and pull request templates.

### Changed (since 1.0.0)
- Settings now live in one file, `config/bettercommands.json`. On first launch the old
  `bettereffectcommand.json` and `betterenchantcommand.json` are migrated automatically
  and renamed to `*.migrated`.
- Numeral style is a single setting shared by enchantment levels and effect amplifiers,
  in a new **Display** tab.
- Internal cleanup: one package tree, one mixin config, one language file; removed
  leftover entrypoints and a duplicate Roman-numeral helper.

### Fixed
- `/bettercommands` had no permission check, so any player could change server settings.
  It now needs operator permission (level 2), like vanilla `/attribute`.

## 1.0.0

- First merged release of Better Enchant Command and Better Effect Command.
