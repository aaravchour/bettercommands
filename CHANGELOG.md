# Changelog

## Unreleased

### Added
- **`/attribute` module:** configurable ranges replace vanilla's attribute caps (max health,
  attack damage, armor, scale, step height, jump strength, knockback and reach), with hard
  safety ceilings and locked fractions/probabilities. The server sends its ranges to modded
  clients. Manage them with `/bettercommands attribute ...` or the new Attributes settings tab.
  See `docs/attribute-limits.md`.
- New logo and Mod Menu icon: a pixel-art command block with a green upgrade arrow.
- `docs/command-audit.md`: every vanilla command's limits, verified against the 26.2 jar.
- GitHub Actions build, contributing guide, issue and pull request templates.

### Changed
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
