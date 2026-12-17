# Changelog

## Unreleased

### Changed
- Settings now live in one file, `config/bettercommands.json`. On first launch the old
  `bettereffectcommand.json` and `betterenchantcommand.json` are migrated automatically
  and renamed to `*.migrated`.
- Numeral style is a single setting shared by enchantment levels and effect amplifiers,
  in a new **Display** tab.
- Internal cleanup: one package tree, one mixin config, one language file; removed
  leftover entrypoints and a duplicate Roman-numeral helper.

### Added
- `docs/command-audit.md`: every vanilla command's limits, verified against the 26.2 jar.
- GitHub Actions build, contributing guide, issue and pull request templates.

## 1.0.0

- First merged release of Better Enchant Command and Better Effect Command.
