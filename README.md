# Cunning Creepers

**Vanilla+ NeoForge 1.21.1 mod that makes creepers brutal and scary again — without changing what makes them feel like vanilla Minecraft.**

No mixins, zero client install required, and every tweak is individually configurable.

---

## Features

1. **Keeps moving while fusing**
   Ignited creepers no longer politely stand still while hissing. They keep chasing their target at full speed (or at a configurable `speed_multiplier`).
2. **Explodes instantly on contact**
   If a creeper's hitbox touches yours (optionally widened by `extra_reach`), it detonates immediately instead of swinging a melee hit or waiting out the fuse.
3. **Sees and breaches through transparent blocks**
   Creepers spot, chase, ignite, and blow open transparent barriers such as glass, glass panes, leaves, ice, iron bars, slime blocks, and honey blocks (`#cunningcreepers:see_through`). Vanilla explosion occlusion still applies: glass shields you from direct blast damage while shattering to let other monsters in.
4. **Tinted glass counterplay**
   **Tinted glass blocks creeper sight by default** (`see_through.tinted_glass = false`), giving amethyst and tinted glass real survival value for creeper-proof windows and mob farms.

---

## Vanilla Comparison

| Behavior | Vanilla | Cunning Creepers (defaults) |
|---|---|---|
| Movement while fusing | Stops moving | Keeps chasing target |
| Contact with player | Swings empty melee / waits for fuse | Explodes immediately when hitboxes touch |
| Sight through glass / leaves / ice | Blocked | Targets, chases, ignites, and breaches within 3 blocks |
| Sight through tinted glass | Blocked | Blocked (counterplay; optional via config) |
| Sight through solid walls | Blocked | Blocked |
| Blast damage behind glass | – | Vanilla (glass shields damage even as it shatters) |
| Flint & steel, charged creepers, cat fleeing, `mobGriefing` | Vanilla | Vanilla |

---

## Installation & Server-Side Compatibility

- **Requires:** Minecraft `1.21.1` and NeoForge `21.1.0+` (`[21.1.0,21.2)`).
- **Server-side only:** Install on a dedicated server and unmodded clients can join without installing anything.
- **Optional on clients:** Install on the client for singleplayer and to edit settings in-game via **Mods → Cunning Creepers → Config**.

---

## Configuration

- **Global server config:** `config/cunningcreepers-server.toml`
- **Per-world override:** `<world>/serverconfig/cunningcreepers-server.toml`
- **In-game UI:** **Mods → Cunning Creepers → Config** (when installed on the client)

Setting all toggles to `false` and keeping numeric values at their vanilla defaults restores 100% vanilla creeper behavior.

| Key | Default | Range | Applies | Description |
|---|---|---|---|---|
| `running_fuse.enabled` | `true` | `true` / `false` | On join | Creepers keep moving toward their target while fusing. |
| `running_fuse.speed_multiplier` | `1.0` | `0.0` – `4.0` | Live | Movement speed multiplier while fusing (`1.0` = normal walking speed). |
| `ignition.ignite_radius` | `3.0` | `0.0` – `16.0` | Live | Fuse starts when the target is closer than this distance (vanilla `3`). |
| `ignition.defuse_radius` | `7.0` | `0.0` – `32.0` | Live | Fuse cancels when the target is farther away than this distance (vanilla `7`). |
| `contact.enabled` | `true` | `true` / `false` | On join | Explode immediately when hitboxes touch. |
| `contact.extra_reach` | `0.0` | `0.0` – `4.0` | Live | Extra reach in blocks around the creeper's hitbox (`0.0` = hitboxes must touch). |
| `see_through.targeting` | `true` | `true` / `false` | On join | Target players through `#cunningcreepers:see_through` blocks. |
| `see_through.ignition` | `true` | `true` / `false` | Live | Ignite and stay ignited through `#cunningcreepers:see_through` blocks. |
| `see_through.tinted_glass` | `false` | `true` / `false` | Live | Whether tinted glass counts as see-through (`false` excludes it even when tagged). |
| `creeper.fuse_ticks` | `30` | `1` – `600` | On join | Fuse duration in ticks (vanilla `30`). |
| `creeper.explosion_radius` | `3` | `0` – `32` | On join | Explosion radius (vanilla `3`). |

*Note: Settings marked **On join** apply when a creeper spawns or is loaded from a chunk; **Live** settings take effect immediately.*

---

## Datapacks & Custom NBT

- **See-through blocks (`#cunningcreepers:see_through`)**
  Default entries: `#c:glass_blocks`, `#c:glass_panes`, `minecraft:tinted_glass`, `#minecraft:leaves`, `minecraft:ice`, `minecraft:iron_bars`, `minecraft:slime_block`, and `minecraft:honey_block`.
  When `see_through.tinted_glass` is `false`, `#c:glass_blocks/tinted` and `minecraft:tinted_glass` are excluded even if present in the tag.
- **Affected entities (`#cunningcreepers:affected`)**
  Defaults to `minecraft:creeper`. Modded creepers extending Minecraft's `Creeper` class can be added via datapack (non-`Creeper` entity types are skipped with a one-time warning log).
- **Custom NBT preservation**
  `creeper.fuse_ticks` and `creeper.explosion_radius` only overwrite values that are still at vanilla defaults (`30` / `3`) or were previously set by Cunning Creepers (tracked per field via `cunningcreepers:configured`). Custom `/summon` creepers keep their custom `Fuse` and `ExplosionRadius`.

---

## Known Behavior & FAQ

- **Why didn't the creeper damage me when it blew up my window?**
  By design. Vanilla Minecraft computes blast occlusion before removing destroyed blocks, so the glass breaks and lets nearby mobs through without cheap one-shots through walls.
- **Why does the creeper flash slower/faster than it explodes when `creeper.fuse_ticks` is changed?**
  To remain strictly server-side only without requiring clients to install the mod, `maxSwell` is not synced to clients. Explosion timing on the server is exact; only the client's swell flash animation still assumes 30 ticks.

---

## Future Ideas

Under consideration for future releases (not committed):
- Additional tactical and cunning creeper behaviors
- Optional client-side swell-timer sync for custom `fuse_ticks`
- Broader compatibility with modded creeper subclasses that replace vanilla targeting goals

---

## Development & License

- **Build requirements:** Java 21, Gradle wrapper (`./gradlew`)
- **Run unit tests:** `./gradlew test`
- **Run headless NeoForge GameTests:** `./gradlew runGameTestServer`
- **Build release JAR:** `./gradlew build`
- **Source & Issue Tracker:** [GitHub (`daniel-osipov/cunning-creepers`)](https://github.com/daniel-osipov/cunning-creepers) · [Issues](https://github.com/daniel-osipov/cunning-creepers/issues)
- **License:** `LGPL-3.0-or-later` (see [LICENSE](LICENSE) and [COPYING.LESSER](COPYING.LESSER))
