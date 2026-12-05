# Cunning Creepers

**Creepers are scary again: they chase while hissing, blow up on contact, and can see you through your windows.**

Cunning Creepers is a vanilla+ mod for NeoForge 1.21.1 that makes creepers dangerous again while keeping them recognizably vanilla. It runs entirely on the server, uses no mixins, and every change can be configured or turned off individually.

---

## Features

### 🏃 They keep moving while fusing
Ignited creepers no longer freeze in place while they hiss. They keep chasing you at full speed, or at whatever speed you set with `speed_multiplier`. Backing away is no longer a guaranteed escape.

### 💥 They explode on contact
If a creeper's hitbox touches yours, it detonates immediately instead of waiting for its fuse to run out. You can widen the trigger zone with `extra_reach`.

### 🪟 They see through glass and break in
Creepers can spot, chase, and ignite near players behind transparent blocks such as glass, glass panes, leaves, ice, iron bars, slime blocks, and honey blocks. They can then blow those barriers open. Vanilla blast rules still apply: the glass shields you from the explosion's direct damage, but it shatters, and other monsters can get in through the gap.

### 🔮 Tinted glass is your counter
**Tinted glass blocks creeper vision by default.** That gives amethyst a real survival use: creeper-proof windows, safe bases, and mob farms.

---

## Compared to Vanilla

| Behavior | Vanilla | Cunning Creepers (default) |
|---|---|---|
| Movement while fusing | Stands still | Keeps chasing its target |
| Touching the player | Waits for the fuse | Explodes immediately |
| Vision through glass, leaves, ice, etc. | Blocked | Targets, chases, ignites within 3 blocks, and breaks through |
| Vision through tinted glass | Blocked | Blocked (configurable) |
| Vision through solid walls | Blocked | Blocked |
| Blast damage behind glass | Glass shields you | Unchanged: glass shields you even as it shatters |
| Flint and steel, charged creepers, fleeing from cats, `mobGriefing` | Vanilla | Unchanged |

---

## Installation

- **Requires:** Minecraft `1.21.1` and NeoForge `21.1.0` or newer (`[21.1.0,21.2)`)
- **Servers:** Install it on the server only. Unmodded clients can join without installing anything.
- **Clients (optional):** Install it on your client for singleplayer, or to edit settings in-game under **Mods → Cunning Creepers → Config**.

---

## Configuration

| Location | Purpose |
|---|---|
| `config/cunningcreepers-server.toml` | Global defaults |
| `<world>/serverconfig/cunningcreepers-server.toml` | Per-world override |
| **Mods → Cunning Creepers → Config** | In-game editor (requires the mod on your client) |

To get fully vanilla creepers back, set every toggle to `false` and leave the numeric values at their vanilla defaults.

| Key | Default | Range | Applies | Description |
|---|---|---|---|---|
| `running_fuse.enabled` | `true` | `true` / `false` | On spawn/load | Creepers keep moving toward their target while fusing. |
| `running_fuse.speed_multiplier` | `1.0` | `0.0` – `4.0` | Instantly | Speed multiplier while fusing (`1.0` = normal walking speed). |
| `ignition.ignite_radius` | `3.0` | `0.0` – `16.0` | Instantly | Distance at which the fuse starts (vanilla: `3`). |
| `ignition.defuse_radius` | `7.0` | `0.0` – `32.0` | Instantly | Distance at which the fuse cancels (vanilla: `7`). |
| `contact.enabled` | `true` | `true` / `false` | On spawn/load | Explode immediately when hitboxes touch. |
| `contact.extra_reach` | `0.0` | `0.0` – `4.0` | Instantly | Extra trigger distance around the creeper's hitbox, in blocks (`0.0` = the hitboxes must touch). |
| `see_through.targeting` | `true` | `true` / `false` | On spawn/load | Target players through `#cunningcreepers:see_through` blocks. |
| `see_through.ignition` | `true` | `true` / `false` | Instantly | Ignite, and stay ignited, through `#cunningcreepers:see_through` blocks. |
| `see_through.tinted_glass` | `false` | `true` / `false` | Instantly | Whether tinted glass counts as see-through. When `false`, it is excluded even if it is in the tag. |
| `creeper.fuse_ticks` | `30` | `1` – `600` | On spawn/load | Fuse length in ticks (vanilla: `30`). |
| `creeper.explosion_radius` | `3` | `0` – `32` | On spawn/load | Explosion radius (vanilla: `3`). |

**On spawn/load** settings apply to creepers when they spawn or when their chunk is loaded. **Instantly** settings take effect right away.

---

## Datapacks and NBT

### See-through blocks: `#cunningcreepers:see_through`
Default entries: `#c:glass_blocks`, `#c:glass_panes`, `minecraft:tinted_glass`, `#minecraft:leaves`, `minecraft:ice`, `minecraft:iron_bars`, `minecraft:slime_block`, `minecraft:honey_block`.

While `see_through.tinted_glass` is `false`, `minecraft:tinted_glass` and `#c:glass_blocks/tinted` are ignored even if they appear in the tag.

### Affected mobs: `#cunningcreepers:affected`
Contains `minecraft:creeper` by default. You can add modded creepers through a datapack as long as they extend Minecraft's `Creeper` class. Entity types that don't extend it are skipped, and a warning is logged once.

### Custom creepers are left alone
`creeper.fuse_ticks` and `creeper.explosion_radius` only overwrite values that are still at the vanilla defaults (`30` / `3`) or that Cunning Creepers set earlier. The mod tracks this per field in `cunningcreepers:configured`. Creepers created with a custom `Fuse` or `ExplosionRadius` via `/summon` keep their values.

---

## FAQ

**A creeper blew out my window but didn't hurt me. Is that a bug?**
No, that's intended. Vanilla Minecraft calculates blast damage before it removes the destroyed blocks, so the glass still protects you from that explosion. The danger comes afterwards, when other mobs walk through the hole.

**I changed `creeper.fuse_ticks`, and the flashing no longer matches the explosion. Why?**
So that clients don't need the mod installed, the fuse length isn't sent to them. The explosion timing on the server is exact; only the white flashing animation on the client still assumes the vanilla 30 ticks.

---

## Possible Future Features

These ideas are being considered but not promised:
- More tactical creeper behaviors
- Optional client-side sync, so the flashing matches a custom `fuse_ticks`
- Better support for modded creepers that replace the vanilla targeting goals

---

## Development

- **Requirements:** Java 21 and the included Gradle wrapper (`./gradlew`)
- **Unit tests:** `./gradlew test`
- **NeoForge GameTests (headless):** `./gradlew runGameTestServer`
- **Release build:** `./gradlew build`
- **Source code and issue tracker:** [GitHub](https://github.com/daniel-osipov/cunning-creepers) · [Report an issue](https://github.com/daniel-osipov/cunning-creepers/issues)

## License

[LGPL-3.0-or-later](https://github.com/daniel-osipov/cunning-creepers/blob/main/LICENSE). See also [COPYING.LESSER](https://github.com/daniel-osipov/cunning-creepers/blob/main/COPYING.LESSER).
