# Easier commands

Helpers that make vanilla commands easier to type, read and recover from. Each one can be
turned off in the **Easier Commands** settings tab or with `/bettercommands usability ...`.

## Did you mean...?

Mistype a command, an ID or a name, and the error is followed by a hint with a green **[Fix]**
button. Clicking it puts the corrected command in the chat box.

```
/give @s minecraft:diamon_sword      → Did you mean minecraft:diamond_sword? [Fix]
/gamrule keep_inventory               → Did you mean gamerule? [Fix]
/summon minecraft:zombei              → Did you mean minecraft:zombie? [Fix]
```

Hints only go to players. Suggestions come from the same list as tab completion, so they
never offer something the player can't run.

## Old game rule names

26.4 renamed every game rule (`keepInventory` is now `keep_inventory`, `doDaylightCycle` is
now `advance_time`). The old names still work under `/gamerule` and keep their old meaning,
even for rules that were flipped (`disableRaids true` turns `raids` off). A short note says the
new name.

## Time units

`/effect give` and `/weather` take durations with units: `30s`, `5m`, `1h30m`, `2d`
(a day is 24000 ticks, as in vanilla). Plain numbers mean what they always did.

```
/effect give @s speed 5m 1
/weather rain 10m
```

## /summon options

Plain words after `with`, with tab completion:

```
/summon zombie ~ ~ ~ with name "&cBob" baby noai armor diamond hand iron_sword health 50
/summon villager with invulnerable persistent silent count 5
```

| Option | Effect |
| --- | --- |
| `name TEXT` | Custom name, shown above the entity. `&` color codes work. |
| `baby`, `adult` | Age, for mobs that have one. |
| `noai`, `persistent` | Mobs only. |
| `silent`, `invulnerable`, `glowing`, `nogravity` | Any entity. |
| `health N`, `scale N` | Sets the attribute and, for health, fills it. |
| `attribute ID N` | Any attribute's base value. |
| `armor MATERIAL` | A full set: `leather`, `chainmail`, `copper`, `iron`, `golden`, `diamond`, `netherite`. |
| `hand ITEM`, `offhand ITEM`, `head ITEM` | Equipment. |
| `effect ID [SECONDS\|infinite] [LEVEL]` | An effect; infinite by default. |
| `fire SECONDS`, `tag WORD` | |
| `count N` | Summons up to 100 at once. |

If an option doesn't fit the entity (for example `baby` on a creeper), nothing is summoned
and the error says why.

## Copy what you look at

`/bettercommands copy` turns the entity or block you're looking at into a command that
recreates it: `/summon` with its data, or `/setblock` with its contents (a chest keeps its
items). With nothing in sight it copies the held item as `/give`. Click the green button to
copy the command.

## Clickable results

`/data get` results can be clicked to copy the data.

## /help examples

`/help <command>` shows a few real examples after the syntax, for the commonly used commands.
Click one to put it in the chat box.

## Undo

`/bettercommands undo` puts back the blocks changed by your last `/fill`, `/clone` or
`/setblock`, including chest contents and other block data. Run it again to go further back.

- Each player has their own history, kept in memory until the server stops.
- Only commands players type are saved; functions and command blocks are not.
- Entities are not part of undo.
- Edits above the size limit are not saved, and the player is told so.

## Confirming risky commands

These ask the player to run the same command again within 10 seconds:

- `/kill` that hits another player, or more entities than the limit (50).
- `/fill` that changes more blocks than the limit (50,000).

Functions, command blocks and the console are never asked.

## Settings

| Command | Default | Effect |
| --- | --- | --- |
| `/bettercommands usability didYouMean [true\|false]` | true | Hints for mistyped names. |
| `/bettercommands usability oldGameRuleNames [true\|false]` | true | Pre-26.4 game rule names. |
| `/bettercommands usability timeUnits [true\|false]` | true | `5m`, `1h30m` in durations. |
| `/bettercommands usability clickableResults [true\|false]` | true | Click `/data get` results to copy. |
| `/bettercommands usability helpExamples [true\|false]` | true | Examples in `/help`. |
| `/bettercommands usability undoSteps <0-100>` | 10 | Undo steps per player; 0 turns undo off. |
| `/bettercommands usability undoMaxBlocks <blocks>` | 1,000,000 | Largest edit saved for undo. |
| `/bettercommands usability confirmRiskyCommands [true\|false]` | true | Ask before risky commands. |
| `/bettercommands usability confirmKillAbove <entities>` | 50 | `/kill` above this asks first. |
| `/bettercommands usability confirmFillAbove <blocks>` | 50,000 | `/fill` above this asks first. |
