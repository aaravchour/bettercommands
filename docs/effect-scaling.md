# Effect amplifier and scaling contract

Better Effect Command separates an effect's **stored amplifier** from the
amplifier used to perform gameplay work. The stored value is always the full
non-negative signed integer and remains visible to commands, predicates,
packets, saves, comparisons, and numeral formatting. A bounded effective value
is calculated only at a numeric consumer.

This keeps `/effect ... 2147483647` truthful while preventing wrapped shifts,
negative multiplications, non-finite motion, or work proportional to an
attacker-controlled integer.

## Complete 26.4.1 vanilla policy table

| Effect | Policy | Effective behavior at high levels |
| --- | --- | --- |
| Speed | Numeric | Attribute and knockback inputs stop at the shared movement amplifier (64). |
| Slowness | Numeric | Stops at both the movement cap and its zero-speed endpoint (amplifier 6). |
| Haste | Numeric | Mining and attack-speed inputs stop at the movement/work cap. |
| Mining Fatigue | Numeric | Mining retains vanilla's level-IV endpoint; swing arithmetic stops at the movement/work cap. |
| Strength | Numeric | Additive attack damage stops once the attribute's legal range is covered (amplifier 682). |
| Instant Health | Numeric | Final heal magnitude stops at the fixed instant amount (1,000,000). |
| Instant Damage | Numeric | Final damage magnitude stops at the same fixed instant amount cap. |
| Jump Boost | Numeric | Jump, auto-jump, and safe-fall inputs stop at the movement cap. |
| Nausea | Binary | Presence controls the visual state; callback amplifier is zero. |
| Regeneration | Endpoint | Tick interval halves normally and bottoms out at once per tick. |
| Resistance | Endpoint | Damage reduction reaches 100% at amplifier 4 and cannot wrap past it. |
| Fire Resistance | Binary | Presence controls immunity; callback amplifier is zero. |
| Water Breathing | Binary | Presence controls breathing; callback amplifier is zero. |
| Invisibility | Binary | Presence controls visibility; its attribute modifier uses level I. |
| Blindness | Binary | Presence controls the visual state; callback amplifier is zero. |
| Night Vision | Binary | Presence controls the visual state; callback amplifier is zero. |
| Hunger | Numeric | Per-tick exhaustion stops at FoodData's natural 40-point ceiling. |
| Weakness | Numeric | Additive damage reduction stops once the full attack-damage range is covered (amplifier 511). |
| Poison | Endpoint | Tick interval halves normally and bottoms out at once per tick. |
| Wither | Endpoint | Tick interval halves normally and bottoms out at once per tick. |
| Health Boost | Numeric | The modifier stops at amplifier 255, which already covers the 1,024-health attribute ceiling. |
| Absorption | Numeric | Hearts stop at the fixed amount cap (2,048). |
| Saturation | Endpoint | Food gain stops at the natural 20-point food ceiling. |
| Glowing | Binary | Presence controls outline rendering; callback amplifier is zero. |
| Levitation | Numeric | Vertical motion stops at the shared movement amplifier. |
| Luck | Numeric | Stops at the attribute's positive 1,024 endpoint (amplifier 1,023). |
| Unluck | Numeric | Stops at the attribute's negative 1,024 endpoint (amplifier 1,023). |
| Slow Falling | Binary | Presence controls gravity behavior; callback amplifier is zero. |
| Conduit Power | Numeric | Binary breathing remains unchanged; its mining-speed input stops at the work cap. |
| Dolphin's Grace | Binary | Presence controls swimming behavior; callback amplifier is zero. |
| Bad Omen | Omen | Raw level is forwarded to bounded raid/trial challenge scaling. |
| Hero of the Village | Numeric | Discount/reward behavior uses its independent fixed level cap (10). |
| Darkness | Binary | Presence controls the visual state; callback amplifier is zero. |
| Trial Omen | Omen | Raw level is retained for bounded trial-spawner challenge scaling. |
| Raid Omen | Omen | Raw level is retained until bounded raid creation. |
| Wind Charged | Triggered | One fixed vanilla death trigger; amplifier never multiplies explosions. |
| Weaving | Triggered | One fixed bounded vanilla cobweb trigger; amplifier never multiplies placements. |
| Oozing | Triggered | One fixed gamerule-bounded vanilla slime trigger; amplifier never multiplies spawns. |
| Infested | Triggered | One fixed chance/count roll per hurt event; amplifier never multiplies spawns. |
| Breath of the Nautilus | Binary | Presence controls air behavior; callback amplifier is zero. |
| Freezing | Binary | New in 26.4. Presence freezes the entity each tick and raises freeze damage to 1.5; vanilla never reads its amplifier. |

The server GameTest suite enumerates the live registry and fails if any
Minecraft effect is absent from this table.

## Numeric consumer audit

| Consumer | Failure without adaptation | Adaptation |
| --- | --- | --- |
| `MobEffectInstance` callbacks | Arbitrary values reach shifts, products, and event hooks. | Policy-derived callback amplifier; raw field/getter unchanged. |
| Attribute templates | `amplifier + 1` wraps at maximum int. | Convert level to `long`, then finite `double`; effect-specific endpoint caps are applied at entity/tooltip call sites. |
| Regeneration, Poison, Wither | Java masks large shift distances, producing non-monotonic intervals. | Shared interval calculation with a one-tick floor. |
| Instant Health/Damage | Left shifts wrap to zero or negative damage/healing. | Exponential `double` calculation with an exact fixed final cap. |
| Hunger and Saturation | `amplifier + 1` wraps negative. | Natural FoodData exhaustion/food endpoints. |
| Absorption | Integer product wraps and can become negative. | Long-safe fixed amount plus a matching max-absorption modifier. |
| Resistance | Percentage product wraps beyond level V. | Natural 100% reduction endpoint. |
| Jump Boost and Levitation | Unbounded vertical velocity and client/server divergence. | One shared movement cap on living entities, squid movement, and auto-jump. |
| Haste/Conduit and Mining Fatigue | Swing duration and mining multipliers can overflow or become excessive. | One shared work cap, with vanilla Mining Fatigue's existing endpoint retained. |
| Ram/charge knockback | Two wrapped `amplifier + 1` values can reverse or explode knockback. | Both speed and slowness use bounded effective inputs. |
| Hero discounts | A command-created extreme reward amplifier can overflow price arithmetic. | Independent Hero level cap, separate from challenge scaling. |
| Potion colors | Weighted RGB integer sums wrap. | Long-safe weighted sums; ordinary colors remain identical. |
| Diagnostic strings | Maximum amplifier displays as a negative level. | Long level conversion, yielding 2,147,483,648. |

Omen consumers intentionally retain the raw value here. Raids and trial
spawners apply logarithmic challenge tiers, hard population/interval/stat caps,
and separately capped reward rolls at their encounter boundaries.

## Raid challenge contract

Raid Omen accumulation saturates at `Integer.MAX_VALUE` instead of wrapping or
stopping at V. Levels I–V retain Minecraft's base waves, single vanilla bonus
wave, spawn counts, and enchantment odds. Above V, the logarithmic challenge
tier adds at most eight extra waves; every generated wave is marked as a
bonus wave so Minecraft reads the final legal entry of each fixed composition
array.

Each positive per-type spawn count grows by 25% per tier and is bounded by
3× (plus a defensive ceiling of 64 entities of one raider
type per wave). Raider maximum health grows by 37.5% per tier and attack damage
by 25% per tier, bounded independently at 4× health and 3× damage. Stable
permanent attribute IDs make those adjustments idempotent across save/reload
and repeated raid joins, and health is adjusted before boss-bar accounting.

Equipment-enchantment probability continues from vanilla's 75% at level V,
rises five percentage points per high-omen tier, and stops at 100%. Victory
still grants Hero of the Village from the actual omen level, but its effective
level is independently capped at X.

## Trial challenge contract

Bad Omen conversion retains its raw amplifier in Trial Omen. The duration is
still 18,000 ticks per one-based level, with the multiplication saturating at
`Integer.MAX_VALUE` ticks. On ominous activation, a spawner records the highest
Trial Omen amplifier among the same nearby, visible player set used by its
detector. The value is saved as `bettereffectcommand_trial_omen_amplifier`;
older saves without the field load as amplifier zero.

Levels I–V return the original data-pack-owned spawner configuration object.
Above V, a cached immutable copy keeps all spawn potentials and loot-table keys
while scaling total mobs by 25% per logarithmic tier (bounded at 3×), adding at
most six live slots, and reducing the mob interval no lower than 10 ticks.
Changing or clearing the challenge invalidates that cache. Successfully spawned
living entities and passengers receive the same bounded health/damage curve as
raid mobs, under distinct stable modifier IDs.

Completion reward ejection continues to use the selected vanilla or data-pack
loot table. High challenge adds at most three calls to that same table (four
total rolls).
Ominous combat-item spawners are deliberately not treated as completion reward
rolls.

## Configuration boundary

Only numeral presentation is stored in `config/bettereffectcommand.json`.
Every value that affects gameplay, client prediction, entity work, or rewards
is a fixed constant shared by every matching server and client jar. This avoids
movement and attribute divergence without requiring local configuration files
to agree. Legacy gameplay-limit JSON fields are ignored.
