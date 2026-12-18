# Vanilla command limit audit (Minecraft Java 26.2)

This document lists every command vanilla registers in Minecraft Java 26.2, the numeric caps each one enforces, and whether lifting a cap is worth doing in ravistarr's better commands. The mod already handles `/enchant` and `/effect`. Those rows are marked **done** and are kept for reference.

## Method

- **Source:** the Mojang-mapped jar `minecraft-merged-deobf-26.2.jar` from the Loom cache. Classes were decompiled with Vineflower 1.12.0, which was already in the Gradle cache. Nothing was downloaded.
- **Classes read:** `net.minecraft.commands.Commands` (the list of registered commands), every class in `net.minecraft.server.commands` (including `data/`), `net.minecraft.gametest.framework.TestCommand`, the argument types in `net.minecraft.commands.arguments`, `GameRules`, `Attributes` and `RangedAttribute`, `ItemStack`, `Item`, `DataComponents`, `ItemEnchantments`, `Level`, `Entity`, `Player`, `CustomBossEvent`, `JigsawStructure`, `JigsawPlacement` and `ClientboundLevelParticlesPacket`.
- **What counts as a limit:** Brigadier argument bounds (`IntegerArgumentType.integer(min,max)`, `FloatArgumentType`, `DoubleArgumentType`, `TimeArgument.time(min)`), explicit checks that throw "too large", "too many" or "too far" errors, `Mth.clamp` and `Math.min`, game-rule-backed limits, codec ranges that apply when the result is saved, and `RangedAttribute` clamps.
- **Where it's enforced:** each limit is cited as `Class#method` or `Class#register` (argument definition).
- **Verified vs. reasoned:** the "If lifted" column is engineering judgment, not verified behaviour. Every value in the "Limit(s)" column was read from the decompiled bytecode.

### Limits shared across commands

These limits apply to several commands, so the table refers back to them.

| ID | Limit | Where |
|---|---|---|
| G1 | Game rule `max_block_modifications`: default **32768**, min 1, max `Integer.MAX_VALUE`. | `GameRules.MAX_BLOCK_MODIFICATIONS` |
| G2 | Game rule `max_command_forks`: default **65536**, min 0. | `GameRules.MAX_COMMAND_FORKS` |
| G3 | Game rule `max_command_sequence_length`: default **65536**, min 0. | `GameRules.MAX_COMMAND_SEQUENCE_LENGTH` |
| W1 | Spawnable and teleportable position: **x and z in [-30,000,000, 30,000,000)**, **y in [-20,000,000, 20,000,000]**. | `Level#isInSpawnableBounds`, `Level.MAX_LEVEL_SIZE`, `Level.MAX_ENTITY_SPAWN_Y` |
| I1 | Item stack size: the `max_stack_size` component codec is `intRange(1, 99)`, and `Item.ABSOLUTE_MAX_STACK_SIZE = 99`. The `ItemStack` save codec's `count` is `intRange(1, 99)`, and `ItemStack#validateStrict` rejects a count above `getMaxStackSize()`. | `DataComponents.MAX_STACK_SIZE`, `ItemStack.CODEC`, `ItemStack#validateStrict` |
| I2 | `ItemInput#createItemStack(count)` throws `arguments.item.overstacked` when count is above the stack's max size. | `ItemInput#createItemStack` |
| M1 | `MessageArgument`: remaining text above **256** chars throws `argument.message.too_long`. | `MessageArgument.Message#parseText` |
| T1 | `TimeArgument`: ticks = `Math.round(float * unit)` (d = 24000, s = 20, t = 1). The result saturates at `Integer.MAX_VALUE`. Only a minimum is checked, and it's set per command. | `TimeArgument#parse` |
| N1 | NBT path set/merge: depth **512** throws `arguments.nbtpath.too_deep`. | `NbtPathArgument#isTooDeep`, `NbtPathArgument$NbtPath#set` |
| S1 | Entity selector `limit=` must be **>= 1** and has no upper bound. | `EntitySelectorOptions` "limit" |

## Per-command table

Difficulty: **low** means a bound change or a redirect in the command tree, **med** means logic changes or one mixin into gameplay code, and **high** means client changes, new execution models or serialization work.

| Command | Limit(s): exact values and where enforced | If lifted: what breaks or gets expensive | Suggested improvement | Diff. | Worth it? |
|---|---|---|---|---|---|
| `/advancement` | none | n/a | none | n/a | No |
| `/attribute` **(done, see [attribute-limits.md](attribute-limits.md))** | The `base set` / `modifier add` values are unbounded doubles (`AttributeCommand#register`), but the effective value is clamped by `RangedAttribute#sanitizeValue` (`Mth.clamp(min, max)`, NaN becomes min). Selected maxima: `max_health` 1..**1024**, `attack_damage` **2048**, `armor` **30**, `armor_toughness` **20**, `attack_knockback` **5**, `attack_speed` 1024, `movement_speed` 1024, `flying_speed` 1024, `scale` **0.0625..16**, `step_height` **10**, `jump_strength` **32**, `gravity` **-1..1**, `block_interaction_range` / `entity_interaction_range` **64**, `safe_fall_distance` ±1024, `fall_damage_multiplier` 100, `knockback_resistance` -2..1, `luck` ±1024, `max_absorption` 2048, `follow_range` 2048, `tempt_range` 2048, `camera_distance` 32, `submerged_mining_speed` 20, `waypoint_*_range` 6.0E7. Most are `setSyncable(true)` (`Attributes`). | Synced attributes are sent to the client, and the client runs the same `RangedAttribute`, so it re-clamps. Lifting on the server only causes desync: movement prediction, hitbox and render size for `scale`, `step_height`, `jump_strength` and interaction range. A very large `scale` means huge AABBs, expensive collision and entity lookups, and possible lighting or culling issues. `max_health` above 1024 is safe as a float. Non-synced attributes (`attack_damage`, `follow_range`, `knockback_resistance`, `spawn_reinforcements`, `tempt_range`, `attack_knockback`) are server-only and safe to lift. | Per-attribute configurable max via a mixin on `RangedAttribute#sanitizeValue` or the getter for its max. Ship server-only lifts first. Gate synced attributes behind the mod's client side, which already exists for effects and enchants, and send the configured caps to the client. | med (server-only), high (synced) | **Yes**, the strongest fit |
| `/ban`, `/ban-ip`, `/banlist`, `/pardon`, `/pardon-ip` | `reason` is subject to M1 (256 chars). | Reasons are saved in `banned-players.json` and length doesn't matter there. | none needed | low | No |
| `/bossbar` | `set max` takes `integer(1)` and `set value` takes `integer(0)`. Progress is `Mth.clamp(value / max, 0, 1)` (`CustomBossEvent#setValue`, `#setMax`). There is no upper bound. | n/a | none | n/a | No |
| `/clear` | `maxCount` takes `integer(0)` with no upper bound (`ClearInventoryCommands#register`). | n/a | none | n/a | No |
| `/clone` | Volume must be <= **G1**, otherwise `commands.clone.toobig` (`CloneCommands#clone`). Source and destination chunks must be loaded (`hasChunksAt`, `BlockPosArgument.ERROR_NOT_LOADED`). Source and destination can't overlap unless `force` is used. | The cap is already a game rule. The real problem is that a huge clone runs synchronously in one tick, so the server watchdog can kill it, and it causes a big neighbour-update and lighting burst plus chunk resend. | A "batched / async-over-ticks" mode that spreads work across ticks and optionally force-loads chunks. | high | Yes (see shortlist) |
| `/damage` | `amount` takes `floatArg(0.0F)` and is uncapped (`DamageCommand#register`). | n/a | none | n/a | No |
| `/data` (get/merge/modify/remove) | `index`, `start` and `end` are unbounded ints. N1 (depth 512) applies on set/insert (`DataCommands`, `NbtPathArgument`). | Deeper NBT risks stack overflow and very large chunk or packet NBT. | none | n/a | No |
| `/datapack` | none (string args) | n/a | none | n/a | No |
| `/debug`, `/perf`, `/jfr` | none | n/a | none | n/a | No |
| `/defaultgamemode`, `/gamemode`, `/difficulty` | none (enum args) | n/a | none | n/a | No |
| `/dialog` | none | n/a | none | n/a | No |
| `/effect` | `seconds` is `integer(1, 1000000)`, `amplifier` is `integer(0, 255)` (`EffectCommands#register`). | | Already handled by the mod. | n/a | **done** |
| `/enchant` | `level` takes `integer(0)`, then `level > enchantment.getMaxLevel()` throws `commands.enchant.failed.level` (`EnchantCommand#enchant`). Underneath that, `ItemEnchantments` clamps to **255** (`LEVEL_CODEC = intRange(1,255)`, `Math.min(level,255)`). | | Already handled by the mod. | n/a | **done** |
| `/execute` | `if/unless blocks` compares regions up to **32768** blocks, a **hardcoded** constant that is not G1 (`ExecuteCommand.MAX_TEST_AREA`, `ExecuteCommand#checkRegions`, `commands.execute.blocks.toobig`). Forking is bounded by **G2**, sequence length by **G3**. `store ... scale` doubles are unbounded. | Comparison is O(volume) on the main thread, and with block entities it also does NBT compares. That's the same cost profile as `/clone`. | Tie `MAX_TEST_AREA` to G1 or to a mod config value. A one-constant redirect. | low | **Done in 2.1.0**: see `docs/execute.md` |
| `/experience` (`/xp`) | `add` takes `integer()`, `set` takes `integer(0)`. `set points` must be < `getXpNeededForNextLevel()`, otherwise `commands.experience.set.points.invalid` (`ExperienceCommand.Type.POINTS`). Levels use `IntMath.saturatedAdd` and floor at 0 (`Player#giveExperienceLevels`). | Points above the bar would break the progress float invariant (progress > 1). | Optional: make `set points N` spill into levels instead of failing. Quality-of-life only. | low | Marginal |
| `/fill` | Volume must be <= **G1**, otherwise `commands.fill.toobig` (`FillCommand#fillBlocks`). Corners must be in loaded chunks (`getLoadedBlockPos`). | Same as `/clone`: the limit is already configurable, but big fills are single-tick work that freezes the server and floods updates. | Batched or async fill across ticks, chunk auto-load, and progress messages. | high | Yes (see shortlist) |
| `/fillbiome` | Volume must be <= **G1**, otherwise `commands.fillbiome.toobig` (`FillBiomeCommand#fill`). | Cost is lower than `/fill` (4x4x4 biome cells), but every affected chunk is resent. | Fold into the same batching work. | med | With fill |
| `/forceload` | At most **256** chunks per `add`/`remove` invocation (`ForceLoadCommand.MAX_CHUNK_LIMIT`, `#changeForceLoad`, `commands.forceload.toobig`). Coordinates must be within ±30,000,000. | Each forced chunk stays loaded and ticking, which costs memory and tick time. The 256 cap is per call, not a global cap: you can already loop it. | Raise or remove the per-call cap through config, and add a confirmation for very large areas. | low | Yes |
| `/function` | Execution is bounded by **G3** (`max_command_sequence_length`). Macro `arguments` are compound NBT. | n/a, already a game rule | none | n/a | No |
| `/gamerule` | Integer rules use `IntegerArgumentType.integer(min, max)` per rule (`GameRules#registerInteger`), for example `max_snow_accumulation_height` 0..8. | Per-rule. | none | n/a | No |
| `/give` | `count` takes `integer(1)`, but `count > maxStackSize * 100` fails with `commands.give.failed.toomanyitems` (`GiveCommand.MAX_ALLOWED_ITEMSTACKS = 100`, `GiveCommand#giveItem`). That works out to **6400** for 64-stack items, **1600** for 16-stack items, **100** for unstackables, and **9900** with `max_stack_size=99`. Per-stack size is capped by I1 and I2. | Raising the total cap only creates more stacks. Overflow is dropped as one `ItemEntity` per stack per player, so a huge count times many players means many entities. Per-stack counts above 99 are not possible: the save codec `intRange(1,99)` rejects them, which means data loss on save or load. | A configurable total cap. When the inventory is full, merge or cap the dropped entities (or put overflow into a bundle or shulker box). Never raise per-stack size. | low | **Done in 2.1.0**: see `docs/give.md` |
| `/help`, `/list`, `/seed`, `/version`, `/reload` | none | n/a | none | n/a | No |
| `/item` (replace/modify) | `replace ... with <item> [count]` takes `integer(1, 99)` and then I2 (`ItemCommands#register`). `modify` truncates the result with `limitSize(getMaxStackSize())` (`ItemCommands#applyModifier`). | Same as I1: you can't persist stacks above 99. | none (bounded by storage format) | n/a | No |
| `/kick`, `/msg` (`/tell`, `/w`), `/say`, `/me`, `/teammsg` (`/tm`) | Message is subject to **M1** (256 chars). | Longer chat messages go through signed-chat validation, and vanilla clients are built around 256 (client-side behaviour not verified here). From command blocks and functions only the parser limit applies. | Raise M1 for unsigned, server-originated sources (command blocks, functions, console) only. | med | Maybe |
| `/kill` | none | n/a | none | n/a | No |
| `/locate` | Structure search radius **100** (passed to `ChunkGenerator#findNearestMapStructure`). Biome search radius **6400** blocks, horizontal step **32**, vertical step **64** (`Level#findClosestBiome3d`). POI radius **256** (`LocateCommand.POI_SEARCH_RADIUS`, `PoiManager#findClosestWithType`). | Searches run synchronously on the main thread. A larger biome radius grows quadratically, and a larger structure radius queries more placements and may generate structure starts. Both risk watchdog timeouts. | Configurable radii (and steps), ideally running off-thread with a completion message. | med | **Done in 2.1.0**: see `docs/locate.md` |
| `/loot` | `count` takes `integer(0)` (`LootCommand#register`). Insertion respects `getMaxStackSize()` (`LootCommand` stacking helpers). | n/a | none | n/a | No |
| `/op`, `/deop`, `/whitelist`, `/save-all`, `/save-on`, `/save-off`, `/stop` | none | n/a | none | n/a | No |
| `/particle` | `speed` takes `floatArg(0)`, `count` takes `integer(0)`. **No upper bound.** The packet writes count as a raw int (`ClientboundLevelParticlesPacket`). | This is the opposite problem. A huge count makes each client spawn that many particles and can freeze or crash clients. | Optional **safety cap** (configurable max count per call or per tick), useful on public servers. | low | Maybe (safety) |
| `/place` | `jigsaw ... max_depth` is `integer(1, 20)` (`PlaceCommand#register`), matching `JigsawStructure.MAX_DEPTH = 20` (codec `intRange(0,20)`). Jigsaw placement uses `MaxDistance(128)` (`JigsawPlacement`, `JigsawStructure.MAX_TOTAL_STRUCTURE_RANGE = 128`). `template ... integrity` is `floatArg(0, 1)`. | Piece count can grow exponentially with depth. Placement is synchronous, and the 128-block range keeps pieces inside pre-loaded chunks, so lifting range means writes into unloaded chunks. | Allow `max_depth` above 20 for `/place jigsaw` only (not world-gen codecs), with a configurable cap and optionally a bigger range. | med | Maybe |
| `/playsound` | `volume` takes `floatArg(0)`, `pitch` takes `floatArg(0, 2)`, `minVolume` takes `floatArg(0, 1)`. Listeners outside range with `minVolume <= 0` are skipped, and if none remain it fails with `commands.playsound.failed` (`PlaySoundCommand#playSound`). | The client sound engine clamps pitch (0.5..2), so a lifted pitch has no audible effect. | none | n/a | No |
| `/publish` | `port` is `integer(0, 65535)`. | Protocol limit. | none | n/a | No |
| `/random` | The range span must be > 0 and **< 2,147,483,647**, otherwise `commands.random.error.range_too_large` (`RandomCommand#randomSample`). `seed` takes `integer()`. | Results are returned as int command results, so a long range can't be represented. | none | n/a | No |
| `/recipe` | none | n/a | none | n/a | No |
| `/return` | `value` takes `integer()`. | n/a | none | n/a | No |
| `/ride` | No numeric limit. It refuses players as vehicles, loops, and cross-dimension mounts (`RideCommand#mount`). | Not a numeric cap. | none | n/a | No |
| `/rotate`, `/setworldspawn`, `/spawnpoint` | `/spawnpoint` clamps pitch to **-90..90** (`SetSpawnCommand`, `Mth.clamp`). | Vanilla clamps pitch everywhere. | none | n/a | No |
| `/schedule` | `time` is `TimeArgument.time()` (min 0), but `time == 0` fails with `commands.schedule.same_tick` (`ScheduleCommand#schedule`). The schedule tick is wrapped with `Math.floorMod(..., Integer.MAX_VALUE)`. | n/a | none | n/a | No |
| `/scoreboard` | Scores are `integer()` (set/add use `integer()`, `add`/`remove` use `integer(0)`). There's no name length check in the command (`ScoreboardCommand`). | Int overflow wraps, which is vanilla behaviour. | none | n/a | No |
| `/setblock` | No numeric limit. It requires a loaded position. | n/a | none | n/a | No |
| `/setidletimeout` | `minutes` takes `integer(0)`. | n/a | none | n/a | No |
| `/spectate` | none | n/a | none | n/a | No |
| `/spreadplayers` | `spreadDistance` takes `floatArg(0)`, `maxRange` takes `floatArg(1)`, and `maxHeight` must be >= world min Y. The spread algorithm gives up after **10000** iterations, which raises `commands.spreadplayers.failed.*` (`SpreadPlayersCommand.MAX_ITERATION_COUNT`, `#spreadPositions`). | More iterations means O(iterations × n²) on the main thread with many targets. | Configurable iteration cap. Niche. | low | Marginal |
| `/stopsound` | none | n/a | none | n/a | No |
| `/stopwatch` | `scale` is an unbounded double. | n/a | none | n/a | No |
| `/summon` | Position must satisfy **W1**, otherwise `commands.summon.invalidPosition`. Also fails in Peaceful for hostile mobs and on duplicate UUIDs (`SummonCommand#createEntity`). | Beyond ±30M you hit float and double precision problems and chunk-position overflow. | none | n/a | No |
| `/swing`, `/emote` | none | n/a | none | n/a | No |
| `/tag` | No limit in the command, but `Entity#addTag` refuses once an entity has **1024** tags. The command then reports `commands.tag.add.failed` without saying why. | More tags means more NBT per entity, and tag selectors cost O(tags). | Better error message, or a configurable cap. Rarely hit. | low | No |
| `/team` | none (bool, color and component args) | n/a | none | n/a | No |
| `/teleport` (`/tp`) | Destination must satisfy **W1**, otherwise `commands.teleport.invalidPosition` (`TeleportCommand#performTeleport`). | Same as `/summon`. | none | n/a | No |
| `/tellraw`, `/title` | `/title` `fadeIn`, `stay` and `fadeOut` are `TimeArgument.time()` (min 0, T1 saturation). | n/a | none | n/a | No |
| `/test` (GameTest; always registered) | `create` size must be **<= 48** per axis, otherwise `commands.test.error.too_large` (`TestCommand#createNewStructure`). `clear` radius is `Mth.clamp(radius, 0, 1024)` (`TestCommand.MAX_CLEAR_RADIUS`). `runmultiple numberOfTimes` takes `integer(0)`. | Only matters to GameTest authors. | none | low | No |
| `/tick` | `rate` is `floatArg(1.0, 10000.0)` (`TickCommand.MAX_TICKRATE`). `sprint` and `step` time use `TimeArgument.time(1)`. | Above 10k TPS the tick budget is < 0.1 ms, so there's nothing to gain. | none | n/a | No |
| `/time` | `set` uses `time()` (min 0), `add` uses `time(Integer.MIN_VALUE)`. Clock `rate` is `floatArg(1.0E-5, 1000.0)` (`TimeCommand.MAX_CLOCK_RATE = 1000`). Query results wrap with `% Integer.MAX_VALUE`. | At a rate above 1000 the day-night cycle mostly flickers, and the sky and light update cost grows. | Optional configurable max rate. Novelty. | low | No |
| `/transfer` | `port` is `integer(1, 65535)`, default 25565. | Protocol limit. | none | n/a | No |
| `/trigger` | `value` takes `integer()`. | n/a | none | n/a | No |
| `/waypoint` | none (colour and style args) | n/a | none | n/a | No |
| `/weather` | `duration` is `TimeArgument.time(1)` (min 1 tick, T1 saturation at `Integer.MAX_VALUE`). | n/a | none | n/a | No |
| `/worldborder` | `set`/`add` distance is `doubleArg(-5.999997E7, 5.999997E7)`. Size must be >= 1 and <= **5.999997E7**, otherwise `commands.worldborder.set.failed.big`. Center must be within **±2.9999984E7**, otherwise `...failed.far`. `damage amount` and `buffer` take `floatArg(0)`, `warning distance` takes `integer(0)`, times are `time(0)` (`WorldBorderCommand`). | These are tied to the ±30M world limit (W1). | none | n/a | No |
| `/fetchprofile` | none | n/a | none | n/a | No |
| **Dev-only** (registered only when `SharedConstants.DEBUG_DEV_COMMANDS` or `IS_RUNNING_IN_IDE`): `/raid` (`omenlvl` and `setomen` take `integer(0)`), `/warden_spawn_tracker` (`warning_level` is `integer(0, 4)`), `/debugpath`, `/debugmobspawning`, `/spawn_armor_trims`, `/serverpack`, `/debugconfig`; `/chase` (needs `DEBUG_CHASE_COMMAND`; follow port is `integer(1, 65535)`, lead port is `integer(1024, 65535)`) | See left (`Commands#<init>`). | Not available on normal servers. | none | n/a | No |

## Usability (not limits)

Separately from limits, 2.1.0 adds helpers that work across commands; see
[`usability.md`](usability.md): did-you-mean hints, old game rule names, time units in
`/effect give` and `/weather`, plain-word `/summon` options, copying what you look at,
clickable `/data get` results, `/help` examples, undo for `/fill` / `/clone` / `/setblock`,
and confirmation for risky `/kill` and `/fill`.

## Ranked shortlist

1. **`/attribute`: configurable attribute caps (done: see `attribute-limits.md`).** This is the closest match to what the mod already does for effects and enchantments. Users already ask for it: more than 1024 max health, more than 2048 attack damage, scale above 16 or below 0.0625, step height above 10, and more than 64 interaction range. Every clamp is in one place, `RangedAttribute#sanitizeValue`, so a single mixin with a per-attribute config map covers all of them. The catch is syncing. Most attributes are `setSyncable(true)` and the client re-clamps them with its own copy of the registry, so lifting a synced attribute on the server alone causes rubber-banding and wrong hitboxes. Ship non-synced attributes (attack damage, follow range, knockback resistance, tempt range, spawn reinforcements, attack knockback) as server-only. Put synced attributes behind the mod's existing client component, and send the configured caps to the client on join.

2. **Done in 2.1.0. `/give`: configurable total-count cap (6400 for a typical item).** The `maxStackSize * 100` check in `GiveCommand#giveItem` is the only thing stopping large gives, and changing it is a one-line redirect. Two things to watch. Don't touch per-stack size: the item save codec only accepts 1 to 99, so bigger stacks are lost on save or load. Overflow becomes one dropped entity per stack per player, so a config cap plus merging or bundling the overflow keeps a huge give from spawning thousands of entities. Low effort and very visible to players.

3. **Done in 2.1.0. `/execute if|unless blocks`: replace the hardcoded 32768.** `ExecuteCommand.MAX_TEST_AREA` is a literal constant, unlike `/fill` and `/clone`, which already read `max_block_modifications`. Map makers who raise that game rule still hit 32768 here, which looks like a bug. Redirect the constant to the game rule (or a mod config value) and the behaviour is consistent. The cost is the same per-block comparison that `/clone` already pays. Very low effort.

4. **Done in 2.1.0. `/locate`: configurable search radii.** The structure radius of 100, the biome radius of 6400 blocks (with steps of 32 horizontal and 64 vertical) and the POI radius of 256 blocks are all constants in `LocateCommand`. They are often too small for rare biomes and structures on big worlds or with modded world generation. A plain config raise is low-medium effort. The better version runs the search off the main thread, or across ticks, and reports when it's done, because large radii otherwise block the server tick.

5. **`/forceload`: raise the 256-chunks-per-call cap.** `MAX_CHUNK_LIMIT = 256` is checked per invocation, not globally, so operators already work around it by repeating the command. Making it configurable, with a confirmation prompt above some threshold, removes that busywork. Every forced chunk keeps ticking, so write the real cost in the config comment. Low effort.

6. **`/fill`, `/clone`, `/fillbiome`: batched execution for huge volumes.** The size limit is already a game rule (`max_block_modifications`), so raising it isn't the problem. The problem is that raising it makes these commands do all their work in one tick, which can trip the watchdog and floods neighbour, lighting and chunk updates. A "batched" mode that applies N blocks per tick, auto-loads chunks and shows progress would be a real upgrade and set the mod apart. This is the hardest item on the list: you need undo-safe ordering, block-entity handling, and a decision on how `strict` and `destroy` modes interact with batching.

7. **`/place jigsaw`: allow `max_depth` above 20.** Structure builders and datapack authors hit the 1–20 depth limit and the 128-block placement range. Lifting both only inside `PlaceCommand` leaves world-generation codecs alone. Generation still runs synchronously, piece count can grow exponentially with depth, and pieces past 128 blocks need chunks loaded, so keep a configurable cap. Medium effort and a niche but enthusiastic audience.

8. **`/particle`: an optional safety cap (the opposite direction).** Vanilla puts no upper bound on `count`, and the packet carries a raw int, so one command can freeze every nearby client. A configurable maximum count per call (and maybe per tick) is a cheap protection for public servers. It fits a mod about sensible, configurable command limits, even though here the limit goes down. Low effort.

Honourable mentions: raising the 256-character message limit for unsigned sources such as command blocks, functions and the console (medium effort, because chat signing makes player-sent messages risky), and a configurable iteration cap for `/spreadplayers`.

## Not verified

- The client-side behaviour in the `/attribute` row (the client re-clamping synced attributes) is reasoned from the shared `RangedAttribute` code, not tested in game.
- Behaviour of the vanilla client chat box and signed chat with messages longer than 256 characters was not checked. Only the server-side `MessageArgument` limit was verified.
- The unit of the `/locate` structure radius (100) is what the call site passes to `findNearestMapStructure`. Its exact meaning inside `ChunkGenerator` (chunks vs. placement-grid steps) was not traced.
- Costs in the "If lifted" column are engineering estimates and were not benchmarked.
