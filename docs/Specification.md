# Cunning Creepers – Specification v1.0

Date: 2026-12-03 · Status: fully decided, ready for planning and TDD

---

## 0. Name and Identifiers

| | |
|---|---|
| **Name** | Cunning Creepers (decision, formerly working title "Creeper Buff") |
| **Mod ID** | `cunningcreepers` |
| **Data namespace** | `data/cunningcreepers/` |
| **Tags** | `cunningcreepers:see_through` (block), `cunningcreepers:affected` (entity type) |

Check name and mod ID on Modrinth and CurseForge before release (a web search on 2026-12-03 found no mod with this name).

## 1. Vision

**Core fantasy:** An ignited creeper doesn't politely stand still. It keeps chasing you and explodes the moment it touches you. Hiding behind glass won't save you: the creeper sees you, blows out the pane and opens the way for other monsters.

**Guiding principles:**
- **Stay as close to vanilla as possible.** Only three things change: moving while fusing, exploding on contact, seeing through transparent blocks. Everything else (ignition radius, defusing, `mobGriefing`, explosion damage) stays vanilla.
- **Everything sensible is configurable**, every feature can be toggled individually. Everything off = vanilla.

**Differentiation:** Some mods have similar individual features, e.g. "Creeper Insta Boom" (never stops, explodes on contact, no fuse time) and "Creeper AI Updated" (blasts through walls). What's different here: vanilla ignition is kept, and the creeper only breaches blocks it can actually see through.

## 2. Constraints

- NeoForge 1.21.1
- **No mixins.** Access transformers are allowed when they are cleaner and simpler than a workaround (decision).
- No assets needed
- No hard dependencies
- TDD with GameTests, logic in small, testable classes where possible
- **Server-side only:** clients don't need the mod (`displayTest = "IGNORE_SERVER_VERSION"`)

## 3. Behavior

### 3.1 Comparison with Vanilla

| Aspect | Vanilla | Cunning Creepers |
|---|---|---|
| Ignition starts | player within 3 blocks and in sight | same, but sight includes transparent blocks (3.4) |
| Movement while fusing | stands still | **keeps moving toward the target** (3.2) |
| Explosion | after 30 ticks (1.5 s) fuse time | after fuse time **or instantly on contact** (3.3) |
| Melee hit | practically never happens | removed, contact = explosion |
| Targeting behind glass | no (glass blocks sight) | **yes** (3.4) |
| Player behind glass, within 3 blocks | nothing happens | **ignites and blows out the pane** (3.4) |
| Explosion damage behind glass | – | vanilla: glass shields from damage even though it shatters (3.4) |
| Player behind solid wall | no target, no ignition | same |
| Defusing | beyond 7 blocks or no sight | same (sight includes transparent blocks) |
| `mobGriefing=false` | damage, no block destruction | same |
| Flint-and-steel ignition, charged creeper, fleeing from cats | vanilla | unchanged |

### 3.2 Moving While Fusing
- Vanilla's `SwellGoal` claims the `MOVE` flag and calls `navigation.stop()`. This blocks the `MeleeAttackGoal`, which moves the creeper toward its target.
- Replacement: custom `RunningSwellGoal` with the same priority (2) but **no flags**. Ignition logic identical to vanilla, only radii from config and sight per 3.4.
- Optional: speed multiplier while fusing (config, default 1.0 = vanilla walking speed), applied as a temporary attribute modifier on `movement_speed`.

### 3.3 Explosion on Contact (decision)
- **Contact = the hitboxes touch** (decision 2026-12-03, after M2 playtest), optionally widened on all axes by an extra reach from the config. Vanilla melee range (`Mob#isWithinMeleeAttackRange`) was dropped: it reaches ~0.83 blocks past the hitbox (farther diagonally) and felt like "near", not "touching".
- Applies regardless of whether the fuse is already running.
- Implementation: the creeper's `MeleeAttackGoal` is replaced by a subclass that calls `explodeCreeper()` in `checkAndPerformAttack` instead of attacking. Contact detection thus runs where vanilla would otherwise hit, with the hitbox check instead of melee range.
- `Creeper#explodeCreeper()` is private → **access transformer** (cleaner than recreating explosion, cloud and removal; the cloud method `spawnLingeringCloud` is private as well).
- Consequence: anyone who doesn't run gets hit before the 1.5 s are up almost every time. The creeper becomes noticeably more dangerous. This is intended.

### 3.4 Seeing Through Transparent Blocks (decision)
- Vanilla sight (`hasLineOfSight`) uses block collision shapes. That's why glass blocks it.
- **Extended sight** = vanilla sight **or** a custom ray (eye to eye) that ignores blocks in the `see_through` tag. Implementation: subclass of `ClipContext` overriding `getBlockShape` to return an empty shape for these blocks.
- Extended sight applies in three places:
  1. **Targeting:** custom target goal instead of `NearestAttackableTargetGoal<Player>`, same range (follow range), same forgetting as vanilla (60 ticks without sight).
  2. **Ignition:** within 3 blocks and in extended sight.
  3. **Defusing:** only once extended sight is lost. Otherwise the creeper would immediately defuse behind glass.
- **Breaching only within 3 blocks** (decision). There is no separate breach radius and no pathfinding check. Breaching is simply the vanilla ignition rule with extended sight.
- **Explosion damage stays vanilla** (decision): the explosion checks its line of sight to entities before the blocks disappear. Glass therefore shields the player from damage. The creeper only tears a hole that other monsters can get through. The mod doesn't change this.
- Solid walls stay safe: no target, no ignition.

### 3.5 Block Tag `cunningcreepers:see_through` (default)
`#c:glass_blocks` (incl. tinted glass), `#c:glass_panes`, `minecraft:tinted_glass` (explicit, in case it isn't in the `c` tag), `#minecraft:leaves`, `minecraft:ice`, `minecraft:iron_bars`, `minecraft:slime_block`, `minecraft:honey_block`.
- **Leaves are transparent; tinted glass is excluded by default** (decision 2026-12-05, giving amethyst/tinted glass creeper-proof value in bases and mob farms).
- **Tinted glass can be enabled via config** (`see_through.tinted_glass`, default `false`). The config can only exclude tinted glass when `false`; if a datapack removes it from the tag, it stays excluded even with `true`.
- Tinted glass is detected via `#c:glass_blocks/tinted` and `minecraft:tinted_glass`.
- **No barrier** (decision): indestructible and common in adventure maps, the creeper would blow itself up there for nothing.
- Changeable via datapack.

### 3.6 Affected Mobs
Entity tag `cunningcreepers:affected`, default `minecraft:creeper`. Modded creepers that extend `Creeper` can be added via datapack.

### 3.7 Fuse Time and Explosion Radius from Config (decision)
- Only set on join if the creeper still has the **vanilla value** (30 ticks or radius 3).
- Creepers with custom values (e.g. via `/summon` with NBT) stay unchanged.
- Existing creepers with vanilla values receive the config values the next time they are loaded.

## 4. Config (server config `config/cunningcreepers-server.toml`, per-world override in `<world>/serverconfig/`; editable in-game via Mods → Config)

| Key | Default | Meaning |
|---|---|---|
| `running_fuse.enabled` | true | Keep moving while fusing |
| `running_fuse.speed_multiplier` | 1.0 | Movement speed while fusing |
| `ignition.ignite_radius` | 3.0 | Ignition starts below this distance (vanilla 3) |
| `ignition.defuse_radius` | 7.0 | Defuses above this distance (vanilla 7) |
| `contact.enabled` | true | Explode on contact |
| `contact.extra_reach` | 0.0 | Extra reach around the hitbox (0 = hitboxes must touch) |
| `see_through.targeting` | true | Target through transparent blocks |
| `see_through.ignition` | true | Ignite and stay ignited through transparent blocks |
| `see_through.tinted_glass` | false | Tinted glass counts as transparent (false by default for counterplay) |
| `creeper.fuse_ticks` | 30 | Fuse time (vanilla 30), see 3.7 |
| `creeper.explosion_radius` | 3 | Explosion radius (vanilla 3), see 3.7 |

All toggles off and all values at vanilla = vanilla behavior (tested).

## 5. Architecture (0 mixins)

- **`EntityJoinLevelEvent`** (server, entity in tag `affected`): swap goals
  - `SwellGoal` → `RunningSwellGoal`
  - `MeleeAttackGoal` → `CreeperChaseGoal` (if `contact.enabled` or `see_through.targeting`, see PLAN.md)
  - `NearestAttackableTargetGoal<Player>` → `SeeThroughTargetGoal` (only if `see_through.targeting`)
  - Removal via `goalSelector.removeAllGoals(predicate)`. Also applies to creepers loaded from chunks.
  - Fuse time and explosion radius per 3.7
- **`SeeThroughSight`**: static helper for extended sight (3.4) incl. the tinted glass toggle, testable on its own.
- **Access transformer** (`META-INF/accesstransformer.cfg`):
  - `public net.minecraft.world.entity.monster.Creeper explodeCreeper()V`
  - `public net.minecraft.world.entity.monster.Creeper maxSwell` and `explosionRadius` (for 3.7)
- **Config:** `ModConfigSpec`, type SERVER

## 6. Tests (GameTests, TDD)

| # | Setup | Expectation |
|---|---|---|
| T1 | Player 2 blocks in front of creeper, clear sight | ignites (vanilla parity) |
| T2 | as T1, player slowly backs away | creeper moves while fusing |
| T3 | player moves beyond 7 blocks | defuses |
| T4 | player disappears behind stone wall | defuses |
| T5 | creeper reaches player before fuse time is up | explodes instantly, no melee hit |
| T5b | creeper can't move, 0.5 blocks between the hitboxes | no contact explosion |
| T6 | player behind glass, 2 blocks | target acquired, ignites, glass destroyed |
| T7 | player behind glass, 5 blocks | target acquired, no ignition |
| T8 | player behind stone, 2 blocks | no target, no ignition |
| T9 | as T6, `mobGriefing=false` | explosion, glass stays |
| T10 | as T6, player behind glass steps out of sight (stone wall) | defuses |
| T11 | all toggles off | creeper stops while fusing, no target behind glass (vanilla) |
| T12 | player in creative mode | ignored |
| T13 | `SeeThroughSight` with glass, tinted glass, leaves, ice, stone, barrier in between | tagged blocks pass, stone and barrier don't |
| T14 | as T6 with tinted glass (default `see_through.tinted_glass=false`) | no target, no ignition |
| T15 | creeper with vanilla values and creeper with custom NBT values, config `fuse_ticks=20` | first gets 20, second keeps its value |
| T15b | creeper got config values (flagged), saved, config back to vanilla, reloaded | reverts to vanilla; unflagged custom value stays |
| T20 | `speed_multiplier=2`, creeper fusing, then defuses | speed doubled while fusing (modifier set once, not every tick), removed on defuse |

## 7. Open Points

- [x] Double-check name and mod ID on Modrinth and CurseForge (2026-12-03: Modrinth API 0 hits, slugs `cunningcreepers`/`cunning-creepers` free; CurseForge web search no match, direct check blocked by Cloudflare → glance manually at upload). Closest concept: "Sneaky Creepers" (Forge 1.19.4, chases and explodes on top of you).
- [x] Playtest: is contact + moving while fusing too strong? (2026-12-03: balance fine with defaults, no change)

## 8. Spikes

1. **Goal swap on join:** Are the goals already registered at `EntityJoinLevelEvent` (also for creepers loaded from chunks)? Does `removeAllGoals` work cleanly?
2. **Mock players in GameTests:** Does the creeper target a mock player, or does the test have to set the target?
3. **Contact goal:** Signature of `checkAndPerformAttack` / `canPerformAttack` in 1.21.1, dependency on the sight cache (`Sensing`).

## 9. Milestones

1. **M1 – Moving while fusing:** `RunningSwellGoal`, config skeleton, T1–T4, T11
2. **M2 – Contact:** access transformer, `CreeperChaseGoal`, T5, T12
3. **M3 – Seeing through glass:** `SeeThroughSight`, tag, tinted glass toggle, `SeeThroughTargetGoal`, T6–T10, T13, T14
4. **M4 – Wrap-up:** fuse time and explosion radius (3.7), entity tag `affected`, T15, playtest
