<p align="center"><img src="src/main/resources/logo.png" width="160" alt="Blue Boundary logo"></p>

# Blue Boundary

A NeoForge mod for Minecraft **1.21.1** that lets you draw invisible-to-the-world, blue "redstone-style" lines and points on the ground that **villagers cannot cross**. Villagers path around the lines when they can, and simply stop when there is no way around.

It is meant for admins and builders: villager halls, pens, farms, markets, or any area where you want villagers kept in or kept out without building fences.

> **Status: beta (0.1.0).** Tested on NeoForge 21.1.252 for Minecraft 1.21.1, in singleplayer and on a dedicated server, in the Overworld and the Nether.

## How it works

- Hold the **Boundary Pencil** and right-click the top face of a block to place a **point**.
- Points automatically join their neighbours, like redstone dust: straight neighbours first, then diagonals, and they follow 1-block height differences up the side of the block.
- A **lone point** blocks its whole block; **lines** block anything trying to cross them, from either side.
- **Right-click an existing point or line** to erase it. It works even if the block underneath is gone.
- The lines are only **visible while you hold the pencil** in either hand.

Lines only reach so far vertically (by default 2.5 blocks above and 1.5 below their floor), so a line on one floor does not trap villagers on the floor above or below. This is configurable.

## Boundary Lamp

A lantern that gives no light. Place it and it **reveals the lines around it** to everyone nearby, without needing the pencil in hand.

- **Right-click a placed lamp** to cycle its radius between three settings. The new radius is shown above the hotbar.
- New lamps start at the setting chosen in the config (`MEDIUM` by default: 16 blocks). The three radii default to 8, 16 and 32 blocks.
- `/bb locate` finds the nearest lamp, like vanilla `/locate`, and `/bb locate list` shows the ten nearest.
- The lamp uses the vanilla lantern model and texture for now.

## Getting the items

The pencil and the lamp have no crafting recipe on purpose. Find them at the end of the vanilla **Tools & Utilities** creative tab, or run:

```
/bb pen
```

## Commands

All commands need operator level 2. `/blueboundary` works as an alias of `/bb`.

| Command | What it does |
|---|---|
| `/bb pen` | Gives you a Boundary Pencil |
| `/bb info` | Shows how many points, lines and lamps exist in the current dimension |
| `/bb view [on\|off]` | Shows every line without holding the pencil (`true` / `false` also work; with no argument it toggles). Only for you, and it switches off when you leave the world |
| `/bb locate` | Shows the nearest Boundary Lamp, with clickable coordinates |
| `/bb locate list` | Shows the ten nearest Boundary Lamps |
| `/bb erase <radius>` | Erases every point (and its lines) within the radius around you |
| `/bb erase all` | Erases everything in the current dimension |

## Configuration

The file is `config/blue_boundary-common.toml`.

| Option | Default | Description |
|---|---|---|
| `heightAbove` | `2.5` | Blocks above a line's floor that it keeps blocking |
| `depthBelow` | `1.5` | Blocks below a line's floor that it keeps blocking |
| `extraSurfaces` | `dirt_path`, `farmland` | Whitelist: blocks (or `#tags`) that accept lines even though their top is not a full face |
| `blockedSurfaces` | *(empty)* | Blacklist: blocks (or `#tags`) that never accept lines |
| `lampRadiusSmall` / `lampRadiusMedium` / `lampRadiusLarge` | `8` / `16` / `32` | The three radii of the Boundary Lamp, in blocks |
| `lampDefaultSize` | `MEDIUM` | Setting a newly placed lamp starts with: `SMALL`, `MEDIUM` or `LARGE` |
| `pencilPermission` | `CREATIVE_OR_OP` | Who may use the pencil and change a lamp's radius: `EVERYONE`, `CREATIVE_OR_OP` or `OP` |
| `affectedEntities` | *(empty)* | Extra entities (ids or `#tags`) that are also stopped by the lines |
| `unaffectedEntities` | *(empty)* | Entities that ignore the lines, even villagers |

By default only villagers and wandering traders are affected. Like redstone dust, lines only go on blocks with a full top face, plus the blocks in `extraSurfaces`.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1 or newer
- Needed on **both** the server and the clients (clients draw the lines).

## Building from source

Requires Java 21.

```
./gradlew build      # the jar ends up in build/libs/
./gradlew test       # unit tests
./gradlew runClient  # development client
```

## How this mod was made

The idea, the design, the behaviour and the textures are by the author (the Boundary Lamp temporarily uses the vanilla lantern model and texture). Most of the code was written with the help of an AI assistant (Claude, by Anthropic), directed and tested in the game by the author. This is stated openly because some mod platforms ask for it.

## License

[MIT](LICENSE). Minecraft is a trademark of Mojang Studios; this project is not affiliated with Mojang or Microsoft.
