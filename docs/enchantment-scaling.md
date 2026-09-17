# Enchantment coverage — Minecraft Java 26.2

Audited against all 43 enchantment definitions and their consumers in the downloaded 26.2 game sources. `L` is the applied level. “Native” means Minecraft already uses the level in its calculation; it does not mean a new effect was invented. Equipment slots, immunities, target predicates, and activation conditions remain in force.

| Enchantment | Numeric behavior and endpoint |
| --- | --- |
| Aqua Affinity | Native `4L` multiplied-total submerged-mining modifier. The old attribute cap is lifted for enchantment effects; mining ultimately reaches the one-tick limit. |
| Bane of Arthropods | Native `2.5L` extra damage to eligible targets and increasing maximum slowness duration; slowness amplifier remains III as defined by vanilla. |
| Blast Protection | Native `2L` explosion protection points feed the extended protection curve. Explosion knockback resistance tops out at 100%. |
| Breach | Native `0.15L` reduction of armor effectiveness; bottoms out at zero effective armor. It cannot remove more than all armor. |
| Channeling | Preserved on/off lightning effect, including weather and target requirements. |
| Curse of Binding | Preserved on/off restriction. |
| Curse of Vanishing | Preserved on/off disappearance. |
| Density | Native `0.5L` extra smash damage per fallen block. |
| Depth Strider | Native water efficiency `L/3`; above 1, increase propulsion without extrapolating drag into negative values. Subject to movement budget. |
| Efficiency | `L² + 1`, calculated without integer overflow; removes enchanted mining-efficiency attribute cap. Instant mining is the natural endpoint. |
| Feather Falling | Native `3L` fall protection points feed the extended protection curve. |
| Fire Aspect | Native `4L` seconds of ignition; the engine's signed integer tick duration is the storage endpoint. |
| Fire Protection | Native `2L` fire protection points; native burning-duration reduction bottoms out at zero. |
| Flame | Projectile burns for `100L` seconds; a successful arrow hit ignites the victim for `5L` seconds. Engine fire-duration limits apply. |
| Fortune | Native ore/uniform/binomial formulas use safe arithmetic and bounded sampling/output. Bonus chance tables continue their final slope after the last entry, within 0–100%; flat tables stay flat. Loot table-specific limits are still honored. |
| Frost Walker | Radius `L + 2`, extending beyond the vanilla 16-block cap, up to `maxEffectRadius`. The magma immunity remains on/off. |
| Impaling | Native `2.5L` extra damage to eligible targets. |
| Infinity | Preserved zero ordinary-arrow consumption. No extra effects for additional levels. |
| Knockback | Native increasing knockback, subject to the impulse budget and target resistance. |
| Looting | Native extra item count and increasing equipment-drop probability; count arithmetic/output is bounded. Probability naturally tops out at 100%; explicit loot limits still apply. |
| Loyalty | Full integer server return strength, including levels above 127. Vertical and overall movement cannot overshoot the owner; reaching the owner in one tick is the endpoint. The byte field remains a compatibility marker. |
| Luck of the Sea | Native increasing loot luck. Large weight totals use long arithmetic. Once fishing's available positive-weight outcomes are all treasure, extra luck cannot improve the category further. Open-water requirements remain. |
| Lunge | Native `0.458L` impulse, subject to impulse budget. Native exhaustion also increases with level; food and other activation requirements remain. |
| Lure | Native `5L` seconds of wait reduction; a completed reduction leaves a one-tick wait instead of rerolling forever. Fish approach/nibble animations remain vanilla. |
| Mending | `2L` durability repaired per XP, limited by actual item damage and integer repair storage. |
| Multishot | Native `1 + 2L` projectiles, up to `maxProjectiles`. Spread increases to at most 180 degrees in either direction. Weapon durability/ammunition behavior remains vanilla. |
| Piercing | Full level used for collision capacity; levels above the signed byte range no longer wrap. The extended value survives projectile save/reload; block impacts reset piercing normally. Integer collision counters remain finite. |
| Power | Native arrow damage addition `1 + 0.5(L - 1)`. Final arrow damage saturates at Minecraft's integer damage endpoint. |
| Projectile Protection | Native `2L` projectile protection points feed the extended protection curve. |
| Protection | Native `L` general protection points feed the extended curve. |
| Punch | Native increasing projectile knockback, subject to impulse budget and target resistance. |
| Quick Charge | Native `1.25 - 0.25L` seconds, with a minimum charge duration of one tick. |
| Respiration | Native oxygen bonus `L`, with the old enchanted attribute cap lifted; air-loss chance remains `1/(L+1)`. |
| Riptide | Native strength `1.5 + 0.75(L - 1)`, subject to impulse budget and wet-weather requirements. |
| Sharpness | Native `1 + 0.5(L - 1)` extra damage. |
| Silk Touch | Preserved alternate-drop behavior and suppression of block XP. |
| Smite | Native `2.5L` extra damage to eligible targets. |
| Soul Speed | Native movement modifier `0.0405 + 0.0105(L - 1)` on eligible terrain, subject to movement budget. Movement-efficiency immunity and durability activation costs remain vanilla. |
| Sweeping Edge | Native ratio `L/(L+1)` approaches 100% of the main attack's damage. This is an asymptote, not a removable arbitrary cap. |
| Swift Sneak | Native sneak factor `0.3 + 0.15L`, extending beyond the attribute and client-input caps, subject to movement budget. |
| Thorns | Original trigger chance `0.15L` up to 100%. Damage range stays 1–5 through level III, then becomes `L-2` through `L+2`. Existing item-damage cost remains. |
| Unbreaking | Tools retain native prevention chance `L/(L+1)`. Armor keeps I–III unchanged; above III, prevention becomes `1 - 2.8/(L+1)`, approaching 100%. Large, near-certain durability trials avoid linear-time sampling. |
| Wind Burst | Native lookup strengths 1.2, 1.75, 2.2; native fallback `1.5 + 0.35(L - 1)` above III, subject to impulse budget. Explosion radius remains 3.5. |

## Protection curve

For combined protection `P <= 20`, Minecraft's original damage multiplier `1 - P/25` is unchanged. For `P > 20`, the multiplier is `4/P`: 20 points leave 20% damage, 40 leave 10%, 100 leave 4%. This also benefits combinations of normal-level protection enchantments that exceed 20 points. The curve approaches immunity without producing negative damage. Ordinary armor, damage-bypass rules, and other immunity checks are unchanged.

## Numerical and compatibility boundaries

Finite integer and floating-point representations mean that sufficiently large neighboring levels become indistinguishable. Duration, damage, and count representations saturate. Probabilities cannot exceed one; zero delay, zero armor, instant mining, and one-tick travel are real endpoints. Work/movement budgets deliberately stop resource-intensive effects sooner and can be adjusted within documented ranges.

Only identified numeric attribute consumers are extended automatically. Standard modded enchantment effects using those attributes work through the same registration path, including client registry loading. The configurable extra attribute list is opt-in because an arbitrary attribute's maximum might encode a probability or another mandatory invariant.

General clamped formulas, constant values, and modded lookup fallbacks are not globally rewritten. Changing all constants would also scale sound volume, ammunition cost, curse flags, and other unrelated mechanics. The four supplied vanilla enchantment JSON definitions explicitly own the intentional constant/formula changes.

The large Fortune binomial sampler skips failures using geometric waiting times and stops once the configured output limit is reached. Ordinary small binomial rolls retain vanilla's sampling path. Ore/uniform draws use the original bounded-int path when representable and rejection-sampled long bounds otherwise.
