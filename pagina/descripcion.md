# Texto de la página (Modrinth y CurseForge)

Notas para Otacon21 (esto no se copia en la página):
- Copia en la página solo lo que está entre las dos líneas `=====`.
- El GIF se muestra desde el repositorio público de GitHub (`media/blue_boundary_demo.gif`).
  Las capturas se suben aparte, en la galería de cada página.
- Resumen corto (el campo «summary» de Modrinth y CurseForge):

  Draw blue lines with a pencil that villagers will not cross. Keep them in, keep them out, no fences needed, easy to use.

=====

![Blue Boundary: a villager walks around the blue lines](https://raw.githubusercontent.com/otto021/blue-boundary-MC/main/media/blue_boundary_demo.gif)

# Blue Boundary

**Draw lines on the ground that villagers will not cross.**

Hold the **Boundary Pencil**, click the ground and draw blue lines, a bit like redstone dust. Villagers walk around them when there is a way, and stop when there is none. No fences, no trapdoors, no blocks in the way of your build.

Good for villager halls, trading markets, pens, farms, or any village where you want villagers kept in a place or kept out of one.

## How it works

- **Right-click** the top of a block with the pencil to place a point.
- Points **join their neighbours on their own**, like redstone dust, and follow 1-block steps up and down.
- A line stops villagers **from both sides**. A single point blocks its own block.
- **Right-click** a point or a line again to erase it.
- The lines are **only visible while you hold the pencil**, so they don't spoil your build. Use `/bb view on` to see them without it.
- A line on one floor doesn't trap villagers on the floor above or below.

## Getting the pencil

The pencil has no recipe on purpose: it's a tool for builders and server admins. Find it at the end of the **Tools & Utilities** creative tab, or use `/bb pen`.

## Commands

All commands need operator permission (level 2). `/blueboundary` also works.

| Command | What it does |
|---|---|
| `/bb pen` | Gives you a Boundary Pencil |
| `/bb info` | How many points and lines exist in this dimension |
| `/bb view on` / `off` | Shows every line without holding the pencil (only for you) |
| `/bb erase <radius>` | Erases every point and line within that radius |
| `/bb erase all` | Erases everything in this dimension |

## Configuration

In `config/blue_boundary-common.toml` you can change:

- How high above and how far below a line it keeps blocking (2.5 and 1.5 blocks by default).
- Which blocks accept lines (dirt path and farmland are allowed by default) and which never do.
- Who may use the pencil: everyone, creative players and operators (default), or operators only.
- Which other mobs are also stopped by the lines, and which ones ignore them.

By default only **villagers and wandering traders** are affected.

## Good to know

- **Beta (0.1.0).** Tested in singleplayer and on a dedicated server, in the Overworld and the Nether.
- Install it on **both the server and every client** (the clients draw the lines).
- Only walking mobs plan their route around the lines. Flying or swimming mobs that you add are only stopped when they reach a line.
- There is no undo yet.
- Not tested yet with other mods that change how villagers find their way.

## Languages

English, Spanish and Venezuelan Spanish.

## How this mod was made

The idea, the design, the behaviour and the textures are by Otacon21. Most of the code was written with the help of an AI assistant (Claude, by Anthropic), directed and tested in game by the author.

=====
