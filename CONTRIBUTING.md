# Contributing

Thanks for helping improve ravistarr's better commands.

## Setup

You need Java 25 (Gradle provisions the toolchain if it's missing).

```sh
./gradlew build              # compile, unit tests, server game tests, jars
./gradlew runClientGameTest  # client game tests (opens a game window)
./gradlew runClient          # play with the mod in a dev client
```

## Layout

Everything lives under `com.ravistarr.bettercommands`:

| Package | What's in it |
| --- | --- |
| `command` | The `/bettercommands` settings command tree |
| `config` | `BetterCommandsConfig` (`config/bettercommands.json`) and the settings screens |
| `effect` | `/effect` scaling policies and math |
| `enchant` | `/enchant` scaling math |
| `attribute` | `/attribute` limits and the server-to-client sync |
| `client` | Client entrypoint (receives synced limits) |
| `mixin.effect`, `mixin.enchant`, `mixin.attribute` | Mixins, one subpackage per command module |
| `util` | Helpers shared by modules (numeral formatting) |

All mixins are registered in `src/main/resources/bettercommands.mixins.json`.

## Adding a command module

`docs/command-audit.md` lists every vanilla command, its limits, and a ranked
shortlist of what to improve next. A new module (say `/give`) should:

1. Put its logic in a new package (`give/`) and its mixins in `mixin/give/`.
2. Add a settings section to `BetterCommandsConfig` if it needs any, plus a tab in
   `BetterCommandsConfigScreen` and nodes under `/bettercommands <module> ...`.
3. Keep every lifted limit bounded by a documented budget, so one command can't
   freeze a server or a client.
4. Add server game tests under `src/gametest`, register them in
   `src/gametest/resources/fabric.mod.json`, and document the behavior in `docs/`.

## Rules worth knowing

- Never rename strings that are saved into worlds. They're marked "legacy" in the
  code (`bettereffectcommand` attribute IDs, `bettereffectcommand_trial_omen_amplifier`,
  `betterenchantcommand:piercing`).
- Cloth Config is optional at runtime: anything that touches its classes must stay
  behind `ClothConfigPresent.available`.
- Mixin members use the `bettercommands$` prefix.

## Releasing

1. Set `mod_version` in `gradle.properties` and move the changelog's entries under that version.
2. Merge to `main`, then publish a GitHub release tagged `v<mod_version>` (for example `v2.0.0`),
   with the changelog entries as its notes.
3. The **Publish** workflow checks the tag matches `mod_version`, runs the tests, and uploads
   the jar to Modrinth and CurseForge. It needs the `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN`
   secrets and the `CURSEFORGE_PROJECT_ID` variable; see the top of
   `.github/workflows/publish.yml`.

To refresh the Modrinth and CurseForge screenshots, run

```sh
BETTERCOMMANDS_GALLERY=1 ./gradlew runClientGameTest
```

`GalleryCapture` builds a world, runs the showcase commands and saves the shots to
`build/run/clientGameTest/gallery`. It also saves one frame every other tick to `gallery/frames`,
which `ffmpeg -framerate 12 -i frame_%05d.png -c:v libx264 -pix_fmt yuv420p demo.mp4` turns into
a video. Without the variable the test does nothing, so normal test runs are unaffected.

When porting to a new Minecraft version, run `./gradlew runClientGameTest` too, and check every
mixin still applies: a failed injection stops the game test server at startup.
