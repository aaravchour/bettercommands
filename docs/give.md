# `/give` improvements

Everything here works on a server with only the server having the mod. Players don't need
it installed. Tab completion comes from the server, so it works for them too.

## Bigger gives, packed into shulker boxes

Vanilla refuses more than 100 stacks in one `/give` (6400 for most items, 100 for
unstackables). This mod raises that cap to **100,000 items per player** by default.

What doesn't fit in the player's inventory is dropped at their feet, like vanilla. The
difference is that it's **packed into shulker boxes, 27 stacks to a box**. So
`/give @s stone 100000` drops about 58 boxes instead of 1,563 separate stacks.

- Items that can't go in a shulker box (such as shulker boxes themselves) drop as loose stacks.
- A stack never holds more than its normal maximum, because worlds can't save bigger stacks.
- In creative mode the inventory throws away what doesn't fit, exactly as in vanilla. Nothing drops.
- **Max dropped items per player** guards against lag. If a `/give` above vanilla's cap could
  drop more items than this, it's refused with a message instead of running. Anything vanilla
  allows is always allowed.

| Setting | Default | Range | Command |
| --- | --- | --- | --- |
| Raise /give limits | on | toggle | `/bettercommands give enabled [true\|false]` |
| Pack overflow into shulker boxes | on | toggle | `/bettercommands give packIntoShulkerBoxes [true\|false]` |
| Max items per /give | 100,000 | 1 to 10,000,000 | `/bettercommands give maxTotalCount <count>` |
| Max dropped items per player | 128 | 1 to 4096 | `/bettercommands give maxDropsPerPlayer <count>` |

The effective cap is never lower than vanilla's. Turning the module off restores vanilla's
cap and loose drops. Plain-word options, old NBT and copy keep working either way.

## Plain-word options

Add `with` after the item (or after the count) and list options in plain words:

```
/give @s diamond_sword with enchant sharpness 10 name "&6Excalibur" unbreakable
/give @s leather_chestplate with color red lore "Made by the village tailor"
/give @s potion with effect speed 120 3 effect jump_boost infinite
/give @s netherite_axe 1 with attribute attack_damage 50 add_value mainhand glint
/give @a enchanted_book with enchant mending enchant unbreaking 5
```

| Option | Takes | Notes |
| --- | --- | --- |
| `enchant <enchantment> [level]` | level defaults to 1 | Repeat it for more enchantments. Levels above 255 work. Enchanted books get stored enchantments. |
| `name <text>` | text | Not italic. Use quotes for spaces. |
| `lore <text>` | text | Adds one line; repeat it for more lines. |
| `unbreakable` | nothing | |
| `glint` / `noglint` | nothing | Forces the enchantment shine on or off. |
| `damage <number>` | 0 or more | Durability used. |
| `color <color>` | a dye name (`red`, `light_blue`, ...), `#RRGGBB`, or a number | For leather armor and other dyeable items. |
| `potion <potion>` | a potion ID | For potions, splash and lingering potions, and tipped arrows. |
| `effect <effect> [seconds] [level]` | 30 seconds, level 1 by default; `infinite` works | Adds a custom effect. |
| `attribute <attribute> <amount> [operation] [slot]` | `add_value` and `any` by default | Added alongside the item's own modifiers, so a sword keeps its normal damage. |

Text in `name` and `lore` takes `&` color and format codes: `&0`–`&9` and `&a`–`&f` for
colors, `&l` bold, `&o` italic, `&n` underline, `&m` strikethrough, `&k` obfuscated, `&r`
reset. Write `&&` for a plain `&`.

Every option tab-completes: keywords first, then the IDs or values the open option expects.

## Old NBT syntax

Commands written before 1.20.5 work again. NBT in curly braces after the item ID is
converted to components with the game's own upgrader, the same one that updates old worlds:

```
/give @s diamond_sword{Enchantments:[{id:"minecraft:sharpness",lvl:5s}],Unbreakable:1b}
/give @s player_head{SkullOwner:"Notch"}
/give @s potion{Potion:"minecraft:strong_healing"}
```

This works anywhere an item is typed, such as `/item replace` and `/clear`. If the NBT can't
be converted, the error says what went wrong. Players without the mod may see the old syntax
marked as an error in the chat box, because their game checks it locally. The command still
runs on the server.

## Suggestions inside brackets

In the component syntax, vanilla suggests component names but nothing after the `=`. Now
values are suggested too:

- `enchantments` and `stored_enchantments`: enchantment IDs.
- `potion_contents`: potion IDs, its keys, and effect IDs inside `custom_effects`.
- `attribute_modifiers`: attribute IDs after `type:`, operations after `operation:`, and slot
  groups after `slot:`.
- `dyed_color`: the 16 dye colors, with their names in the tooltip.

## Copy the item in your hand

`/bettercommands give copy` writes a `/give` command for the item in your main hand. Click
the green **[Copy /give command]** in chat to copy it. Hover it to see the command. Commands
longer than 256 characters don't fit in chat. The mod warns you, so paste those into a
command block instead.
