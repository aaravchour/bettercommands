# /attribute limits

Vanilla clamps every ranged attribute to a fixed range (`RangedAttribute#sanitizeValue`),
so `/attribute @s minecraft:max_health base set 5000` silently gives you 1024. This
module replaces those fixed ranges with configurable ones.

## Defaults

These attributes are lifted out of the box. Every value stays inside a hard ceiling that
config and commands can't exceed.

| Attribute | Vanilla range | Default range | Ceiling |
| --- | --- | --- | --- |
| `max_health` | 1 to 1024 | 1 to 1,000,000 | 1 to 10⁹ |
| `max_absorption` | 0 to 2048 | 0 to 1,000,000 | 0 to 10⁹ |
| `attack_damage` | 0 to 2048 | 0 to 1,000,000 | 0 to 10⁹ |
| `armor` | 0 to 30 | 0 to 1024 | 0 to 10⁶ |
| `armor_toughness` | 0 to 20 | 0 to 1024 | 0 to 10⁶ |
| `attack_knockback` | 0 to 5 | 0 to 64 | 0 to 256 |
| `scale` | 0.0625 to 16 | 0.01 to 64 | 0.001 to 256 |
| `step_height` | 0 to 10 | 0 to 64 | 0 to 256 |
| `jump_strength` | 0 to 32 | 0 to 64 | 0 to 256 |
| `block_interaction_range` | 0 to 64 | 0 to 256 | 0 to 1024 |
| `entity_interaction_range` | 0 to 64 | 0 to 256 | 0 to 1024 |

Any other ranged attribute, including modded ones, can be added with a command or in the
config. Those are bounded to ±10⁹. A range always keeps the attribute's default value inside
it, as vanilla requires.

Normal survival play is unchanged: vanilla gear and mobs never reach the old caps. The new
ranges only matter for values set by commands, data packs or mods.

## Locked attributes

These are fractions or probabilities whose game logic breaks outside vanilla's range, so they
can't be overridden: `knockback_resistance`, `explosion_knockback_resistance`, `gravity`,
`movement_efficiency`, `water_movement_efficiency`, `sneaking_speed`, `burning_time`,
`oxygen_bonus` and `spawn_reinforcements`.

## Commands

Operators only (permission level 2, like vanilla `/attribute`). Changes save to
`config/bettercommands.json` and apply to every loaded entity immediately.

| Command | Effect |
| --- | --- |
| `/bettercommands attribute` | List the ranges in force. |
| `/bettercommands attribute enabled [true\|false]` | Turn the module on or off (toggles with no argument). |
| `/bettercommands attribute <attribute>` | Show its range, vanilla range and ceiling. |
| `/bettercommands attribute <attribute> min <value>` | Set the minimum. |
| `/bettercommands attribute <attribute> max <value>` | Set the maximum. |
| `/bettercommands attribute <attribute> reset` | Back to vanilla's range. |
| `/bettercommands attribute <attribute> default` | Back to this mod's default range. |

## Multiplayer

The server's settings are the ones that count. When a player with this mod joins, the server
sends its ranges so the client predicts movement, reach and hitbox size exactly like the
server. Clients without the mod still connect, but they clamp synced attributes to vanilla
locally. For example, a `scale` of 40 looks like 16 to them, and step height or reach above
vanilla can rubber-band. Server-only attributes such as `attack_damage` and `max_health`
behave the same for everyone.

## Config

```json
"attributes": {
  "enabled": true,
  "limits": {
    "minecraft:max_health": { "min": 1.0, "max": 1000000.0 },
    "minecraft:scale": { "min": 0.01, "max": 64.0 }
  }
}
```

Leave out `min` or `max` to keep vanilla's bound for that side. An empty `limits` object
means every attribute uses vanilla's range.
