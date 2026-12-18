# `/locate` improvements

Everything here works on a server with only the server having the mod. Players don't need it
installed.

## Search farther

Vanilla `/locate` gives up after a fixed range: 100 steps of the structure placement grid
for structures, 6400 blocks for biomes and 256 blocks for points of interest. Rare biomes and
structures, big worlds and modded world generation often need more.

Add a range after the target to search farther for one search:

```mcfunction
locate biome minecraft:mushroom_fields 20000
locate structure minecraft:mansion 250
locate poi minecraft:meeting 1000
```

The server sets the most a single search may use (the max ranges below). You can also change
the range used when no range is given. Neither can go below vanilla's range.

When nothing is found, the message says how far it searched and how to search farther:

> Could not find a biome of type "minecraft:mushroom_fields" within a reasonable distance
> (searched 6400 blocks; try /locate biome minecraft:mushroom_fields <range>, up to 25600)

A structure "step" is one cell of that structure's placement grid, so its length in blocks
depends on the structure. For villages one step is 34 chunks.

## Biome searches don't freeze the server

A long biome search can take seconds. In vanilla the whole server waits. With this mod, a
biome search typed by a player runs on a background thread:

1. The player sees "Searching for minecraft:cherry_grove within 25600 blocks...".
2. The server keeps running.
3. The result arrives in chat when the search is done.

Each player can run one background search at a time.

Biome searches from functions and command blocks still run immediately, so
`execute store result ... run locate biome ...` keeps working. Structure and POI searches
always run immediately: structure searches can load chunks, and that is only safe on the
server thread.

## Which way to go

Results now also say which way to head, after vanilla's clickable coordinates:

> The nearest minecraft:village_plains is at [-512, ~, 1376] (1468 blocks away) Head south-west.

North is toward negative Z and east toward positive X, the same as the F3 screen. Distances no
longer go wrong beyond about 46,000 blocks; vanilla's calculation overflows there.

## Settings

| Setting | Default | Range | Command |
| --- | --- | --- | --- |
| Better /locate | on | toggle | `/bettercommands locate enabled [true\|false]` |
| Search biomes in the background | on | toggle | `/bettercommands locate biomeSearchInBackground [true\|false]` |
| Structure range (steps) | 100 | 100 to max | `/bettercommands locate structureRadius <steps>` |
| Max structure range per search | 300 | 100 to 500 | `/bettercommands locate maxStructureRadius <steps>` |
| Biome range (blocks) | 6400 | 6400 to max | `/bettercommands locate biomeRadius <blocks>` |
| Max biome range per search | 25600 | 6400 to 50000 | `/bettercommands locate maxBiomeRadius <blocks>` |
| POI range (blocks) | 256 | 256 to max | `/bettercommands locate poiRadius <blocks>` |
| Max POI range per search | 1024 | 256 to 2048 | `/bettercommands locate maxPoiRadius <blocks>` |

Running a range setting with no number shows the value in effect.

Biome searches take time roughly in proportion to the area: doubling the range takes about
four times as long. Searches from functions and command blocks block the server for that
long, so raise the default biome range with care.

Turning the module off restores vanilla's ranges and messages. With it off, the range
argument is refused.

All settings are also in the **Locate** tab of the settings screen. Without Cloth Config that
tab has only the two switches; set the ranges with the commands.
