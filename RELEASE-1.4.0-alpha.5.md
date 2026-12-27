**Minecraft 1.16.5 · Forge 36.2.42+ · Client and server · Pre-release**

Build Capture 1.4.0-alpha.5 completes the planned alpha features for the 1.4.0
line. It keeps the 1.3.0 thumbnail browser, material palette and persistent
blueprints, and makes large builds easier to place and plan. This is an alpha
pre-release: back up worlds and structure files before trying it, and use 1.3.0
if you need a stable build.

## Plan supplies from a live blueprint

Press `B` on a pinned blueprint to compare your inventory with what the build
needs. Switch between **All layers** and the current layer, **Remaining** work
and **Full design**, and show **Shortages only**. The list packs shortages using
each item's own stack limit: for example, 71 dark oak stairs need one stack of
64 plus 7, in two slots.

![Blueprint supplies and stack packing for the watermill](https://raw.githubusercontent.com/Tunwell1/buildcapture/v1.4.0-alpha.5/screenshots/18-blueprint-supplies.jpg)

Counts follow material swaps, update while you build, and handle paired
doors and beds, double slabs, snow layers, sea pickles, turtle eggs and potted
plants. [See per-layer supplies](https://github.com/Tunwell1/buildcapture/blob/v1.4.0-alpha.5/screenshots/19-layer-supplies.jpg).

## Rows, walls and floors

Press `U` during a placement preview to size a grid with the arrow and page
keys, then `U` again to move it. Up to 64 copies go down as one edit, with one
combined survey and one undo. Press `Y` to step one full footprint along your
view, or `K` to keep advancing in that direction after each confirmed paste.

![Repeating garden wall sections](https://raw.githubusercontent.com/Tunwell1/buildcapture/v1.4.0-alpha.5/screenshots/16-repeat-wall.jpg)

Extend along a second axis to make a floor, or use `Page Up` / `Page Down`
to build a wall. [See the six-tile courtyard](https://github.com/Tunwell1/buildcapture/blob/v1.4.0-alpha.5/screenshots/17-tiled-courtyard.jpg).
From the command line, try `/capture place garden_wall west=4 up=2 mirrorx noair`.

## Safer placement and better previews

Before you confirm a paste, the server surveys loaded chunks and shows red
outlines for replacements or clears and purple outlines for protected block
entities. `J` cycles **Include air**, **Skip air** and **Air only**. Existing
chests, barrels and other block entities are protected by default; only the
`replacecontainers` command option overrides that. If an edit would exceed the
undo limit, a normal confirmation stops. Hold `Shift` and right-click or add
`noundo`; if the work grows past the limit after the survey, the server stops
before writing any blocks.

![Red replacement outlines and purple protected storage](https://raw.githubusercontent.com/Tunwell1/buildcapture/v1.4.0-alpha.5/screenshots/14-paste-impact.jpg)

Press `G` to snap a preview against any targeted block face, `H` to choose a
center or corner anchor, `M` to cycle X and Z mirroring, and `R` to rotate.
Mirroring, palette swaps and undo work together. [See the mirrored bridge
preview](https://github.com/Tunwell1/buildcapture/blob/v1.4.0-alpha.5/screenshots/12-snap-bridge.jpg).

## Also in the 1.4.0 alpha line

- A live preview panel shows rotation, mirror axis, size, coordinates, air mode
  and terrain counts. `Home` resets snap, grid and repeat while keeping the
  other preview settings.
- Palette swaps can be tried on placements and pinned blueprints without
  changing the saved `.nbt` file.
- Grid directions such as `west=4 up=2` are accepted by `/capture place` with
  Tab completion. Grids are limited to two axes, 64 copies and 262,144 cells
  including template air.
- Thumbnail and list views, search, version history, file undo, shared library
  and multi-world blueprint persistence remain available.

## Updating

Network protocol **12**: update the server and every client running Build
Capture together. Players without the client mod can still join. This alpha
uses the same protocol as alpha.4; it cannot talk to 1.3.0 or earlier modded
clients and servers. Pinned blueprints are stored locally per player and
dimension and are checked against the world when you return.

## CurseForge changelog

Build Capture 1.4.0-alpha.5 is a pre-release for Minecraft 1.16.5 and Forge
36.2.42+. Back up worlds before trying it. Network protocol 12: update the
server and all modded clients together.

- Blueprint supplies: press B to compare your inventory with needed items for
  all layers or the current layer. Switch between remaining work and the full
  design, filter shortages, and pack them using each item's own stack limit.
- Rows, walls and floors: press U to size a placement grid, Y to step one
  footprint, and K to repeat along a look direction after each confirmed paste.
  Undo the whole grid once.
- Safer placement: red replacement outlines, purple protected containers,
  Include air / Skip air / Air only modes, snap to faces with G, anchors with H,
  and mirror with M. Existing block entities are protected by default.
- Commands can place grids with direction counts such as east=4 up=2. Up to 64
  copies and 262,144 cells are allowed per grid including template air.
- Thumbnail browser, material palette, persistent blueprints, history, shared
  library and undo remain included.

## Download

| File | Size | SHA-256 |
| --- | --- | --- |
| `buildcapture-1.4.0-alpha.5+mc1.16.5+forge.jar` | 320 517 bytes | `e393a53125c5dd199e20e7093c4b0a13ca3460d4437af37967abde01c83cb5d2` |

Verified with 28 unit tests, 126 Forge server integration checks and an
in-game Minecraft client run covering the new placement and supply screens.
License: MIT. Source, full documentation and more screenshots are on
[GitHub](https://github.com/Tunwell1/buildcapture).
