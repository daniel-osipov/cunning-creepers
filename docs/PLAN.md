# Cunning Creepers – Implementation Plan (decisions 2026-12-03)

Complements `Specification.md` v1.0. Where they differ, this file wins.

## Scaffold
- BVE setup: moddev 2.0.149, NeoForge 21.1.268, Gradle 9.2.1, Parchment 2024.11.17, Java 21. License LGPL-3.0-or-later.
- Group `dev.danielosipov.cunningcreepers`. `_refs` → symlink to `../bve/_refs` (decompiled MC sources, gitignored).
- Test template `data/cunningcreepers/structure/flat.nbt` (BVE's spike_flat, 16x10x16).
- Commit per green milestone, then update HANDOFF.md.

## Spikes (answered from source)
- S1: `registerGoals()` runs in the `Mob` constructor → goals exist at `EntityJoinLevelEvent` (also chunk loads).
- S2: `makeMockServerPlayerInLevel()` is hard-coded creative → own survival copy (`TestPlayers`). It is targetable via `level.players()`; moves only by teleport.
- S3: `canPerformAttack = isTimeToAttack && isWithinMeleeAttackRange && getSensing().hasLineOfSight` (vanilla sight). Cooldown 0 at start.

## Config semantics (hybrid)
- On join: `running_fuse.enabled`, `contact.enabled`, `see_through.targeting`, `creeper.fuse_ticks`, `creeper.explosion_radius`.
- Live: radii, `extra_reach`, `speed_multiplier`, `see_through.ignition`, `see_through.tinted_glass`.

## Config screen (decision 2026-12-03, after M1 playtest)
- Client-only `@Mod(dist = CLIENT)` class registers NeoForge's `ConfigurationScreen`; `assets/cunningcreepers/lang/en_us.json` holds the labels (only asset, deviates from spec "no assets"). Server-side-only stays intact.
- Server config lives in `run/config/` (global), per-world override in `<world>/serverconfig/` (NeoForge 21.1).

## Goals
- `RunningSwellGoal(creeper, running)`: `running=false` keeps the vanilla `MOVE` flag + `navigation.stop()`, but config radii and extended sight still apply. Speed: transient `movement_speed` modifier only while `swellDir > 0`.
- Chase goal (replaces `MeleeAttackGoal`, swapped if `contact.enabled` OR `see_through.targeting`):
  - contact → `checkAndPerformAttack` calls `explodeCreeper()` when the hitboxes touch (box inflated by `extra_reach` on all axes, not vanilla melee range; decision after M2 playtest) and vanilla sight (no contact explosion through glass);
  - targeting → keeps chasing and re-paths (4–10 ticks) only while the target is seen through glass but not by vanilla sight; vanilla `followingTargetEvenIfNotSeen` stays `false`, since it would also re-path to targets behind solid walls (decision after M3 review, T18/T19).
- `SeeThroughTargetGoal` extends `NearestAttackableTargetGoal<Player>`: `mustSee=false` + extended-sight predicate, and overrides `canContinueToUse` to restore 60-tick forgetting with extended sight (vanilla checks sight in both places).
- Entities in `affected` that are not a `Creeper`: skipped, one log warning.

## 3.7 Fuse time and radius
- Apply config if the creeper still has vanilla values OR carries the persistent flag `cunningcreepers:configured`; then set the flag. Untagged custom NBT values stay. New T15b: config back to vanilla → flagged creeper reverts.
- Flag is per value (decision M4): compound `cunningcreepers:configured` in NeoForge persistent data with booleans `fuse_ticks` / `explosion_radius`. A single flag would let a later load overwrite a custom radius on a creeper whose fuse was vanilla (T15/T15b "mixed" creeper).
- Client keeps `maxSwell` 30 (not synced): the swell flash animation is off for non-vanilla fuse times, the explosion timing is server-side and correct.

## Tests
- JUnit (pure, MC-free): ignite/defuse decision (M1), 3.7 apply rule (M4).
- GameTests T1–T22 (plus T05f airborne contact) in the main source set, excluded from the release jar (`jar` task); shared layout in `GameTestSupport`. **Each test in its own batch** (creepers' follow range 16 would see players in neighbouring tests); config/gamerule tests restore defaults in `@AfterBatch`. T7 uses an immobile creeper (speed 0).

## Milestones
1. M1 – `RunningSwellGoal`, config skeleton, JUnit swell logic, T1–T4, T11
2. M2 – AT, contact/chase goal, T5, T5b, T12
3. M3 – `SeeThroughSight`, tag, tinted toggle, `SeeThroughTargetGoal`, re-pathing, T6–T10, T13, T14
4. M4 – 3.7 + flag, entity tag `affected`, JUnit apply rule, T15, T15b, playtest
