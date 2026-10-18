# Changelog

## 0.1.0 (beta)

First public beta, for Minecraft 1.21.1 and NeoForge 21.1+.

### Added
- **Boundary Pencil**: right-click the top face of a block to place a point; points join their neighbours like redstone dust (straight first, then diagonals, following 1-block height differences up block sides).
- Right-click an existing point or line to erase it, even when it floats.
- Lines are drawn in the world only while you hold the pencil in either hand (or after `/bb view on`); dots are shown only at ends, corners, junctions and lone points.
- Villagers and wandering traders cannot cross the lines, and path around them when a way exists.
- Commands (operator level 2): `/bb pen`, `/bb info`, `/bb erase <radius>` and `/bb erase all` (aliases `/BB`, `/blueboundary`).
- Configuration: vertical reach of the lines, surface whitelist and blacklist (dirt path and farmland allowed by default), who may use the pencil, and extra or excluded entities.
- `/bb view [on|off]` shows every line without holding the pencil, only for the player who runs it.
- Translations: English, Spanish and Venezuelan Spanish.
- Works in every dimension; data is saved per dimension with the world.

### Fixed
- Lines and points can now be seen from above the surface of water, not only from below it.

### Known limitations
- Avoiding the lines while pathfinding only works for walking mobs; flying or swimming ones are only stopped when they hit a line.
- No undo, and no per-player ownership of lines.
- Not tested with other mods that change villager pathfinding.
