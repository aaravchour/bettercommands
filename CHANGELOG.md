# Changelog

## 2.0.0 (unreleased)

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
