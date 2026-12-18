# `/execute` improvements

Everything here works on a server with only the server having the mod. Players don't need
it installed: the new conditions use vanilla argument types, so their clients understand
and tab-complete them.

## A real limit for `if|unless blocks`

Vanilla refuses to compare more than **32768 blocks** in `/execute if|unless blocks`, and
that number is hardcoded. `/fill` and `/clone` follow the `max_block_modifications` game
rule instead, so raising that rule used to leave `/execute` behind.

With this mod, `if|unless blocks` follows `max_block_modifications` too:

```mcfunction
gamerule max_block_modifications 200000
execute if blocks 0 -60 0 99 40 99 200 -60 0 all run say The two builds match
```

You can also set a limit for `/execute` alone. The limit is never below vanilla's 32768,
whatever the game rule or setting says.

Comparing blocks runs on the server thread, at about the same cost per block as `/clone`.
Raise the limit as far as your server can handle.

## New conditions

All three work with both `if` and `unless`. Like vanilla's conditions they can continue the
chain (`... run ...`), or end the command and report "Test passed" or "Test failed".

### `entities <targets> <count>`

Checks **how many** entities match, not just whether any do. The count is a range:
`3` means exactly 3, `5..` means 5 or more, `..2` means 2 or fewer, `2..4` means between 2 and 4.

```mcfunction
execute if entities @e[type=zombie,distance=..32] 10.. run say Too many zombies nearby!
execute unless entities @a[team=red] 1.. run say Red team is out
execute store result score zombies counter if entities @e[type=zombie] 0..
```

Vanilla needs `execute store` into a scoreboard and then `if score ... matches` for this.
When `if entities` ends the command it returns the count, so `execute store result` saves it.

### `chance <probability>`

Passes at random, with a probability from `0` (never) to `1` (always).

```mcfunction
execute if chance 0.25 run summon lightning_bolt ~ ~ ~
execute as @a if chance 0.1 run give @s diamond
```

Each source rolls on its own: in the second example every player has a 10% chance.
Vanilla needs an inline predicate for this: `if predicate {condition:"random_chance",chance:0.25}`.

### `gamerule <rule> <value>`

Checks a game rule's current value. Rule names tab-complete, in short (`keep_inventory`) or
namespaced (`minecraft:keep_inventory`) form.

```mcfunction
execute if gamerule keep_inventory false run say Careful, you'll drop your items
execute if gamerule random_tick_speed 10.. run say Crops grow fast here
```

True/false rules take `true` or `false`. Number rules take a range like `entities` does,
and `if` returns the rule's value.

## Settings

| Setting | Default | Range | Command |
| --- | --- | --- | --- |
| Better /execute | on | toggle | `/bettercommands execute enabled [true\|false]` |
| Max blocks for `if\|unless blocks` | 0 (follow the game rule) | 0 to 100,000,000 | `/bettercommands execute maxBlocksCompared <blocks>` |

`/bettercommands execute maxBlocksCompared` with no number shows the limit in effect in the
current world.

Turning the module off restores vanilla's 32768. The new conditions stay in the command
tree but refuse to run, with a message that says how to turn them back on.

Both settings are also in the **Execute** tab of the settings screen. Without Cloth Config
that tab has only the on/off switch; set the limit with the command.
