# Changelog

All notable changes to **Cunning Creepers** are documented in this file.

## [1.0.0] - 2026-12-05

Initial public release for Minecraft `1.21.1` (NeoForge `21.1.0+`, `[21.1.0,21.2)`).

### Added
- **Running fuse (`running_fuse.enabled`, `running_fuse.speed_multiplier`):** Ignited creepers keep chasing their target while fusing instead of stopping in place.
- **Explosion on contact (`contact.enabled`, `contact.extra_reach`):** Creepers explode immediately when their hitbox touches a Survival/Adventure target's hitbox, replacing vanilla's unused melee swing.
- **See-through sight (`see_through.targeting`, `see_through.ignition`, `#cunningcreepers:see_through`):** Creepers target, chase, ignite, and stay ignited through transparent blocks (glass, panes, leaves, ice, iron bars, slime, honey) while keeping vanilla blast shielding behind glass.
- **Tinted glass counterplay (`see_through.tinted_glass = false`):** Tinted glass blocks creeper sight by default, giving amethyst and tinted glass creeper-proof utility for bases and mob farms.
- **Configurable fuse & radius (`creeper.fuse_ticks`, `creeper.explosion_radius`, `#cunningcreepers:affected`):** Overrides vanilla defaults and follows config changes per field while preserving custom `/summon` NBT creepers.
- **In-game configuration screen:** Client-only NeoForge `ConfigurationScreen` integration (**Mods → Cunning Creepers → Config**) with full `en_us` labels and tooltips, while remaining strictly server-side compatible (0 mixins).
