# Build Capture - store copy (1.4.0)

Ready-to-paste text for stable 1.4.0. The verified JAR is published on
[GitHub](https://github.com/Tunwell1/buildcapture/releases/tag/v1.4.0);
CurseForge publication is a separate author action.

## Metadata

| Field | Value |
| --- | --- |
| Name | Build Capture |
| Version | 1.4.0 (stable) |
| CurseForge display name | Build Capture 1.4.0 (Minecraft 1.16.5, Forge) |
| CurseForge release type | Release |
| Minecraft | 1.16.5 |
| Loader | Forge 36.2.42 or newer (1.16.x) |
| Java runtime | Java 8 |
| License | MIT |
| Environment | Client and server |
| CurseForge categories | Server Utility, Utility & QoL |
| File | `buildcapture-1.4.0+mc1.16.5+forge.jar` |
| Mod id | `buildcapture` |
| Network protocol | 13 |

Short summary (CurseForge "Summary", under 256 characters):

> Save builds as vanilla .nbt structures. Organize your library, swap materials, preview and undo multiple placements, or rebuild by hand with live blueprints and per-layer supply lists.

---

## Description

### Save, place or rebuild your Minecraft builds

Build Capture saves a Minecraft build as a normal vanilla `.nbt` structure.
Take it to another world and either place it at once or rebuild it by hand
with a live blueprint. No WorldEdit or additional mod dependencies are required.

### Features

- **Capture and reuse builds:** select two corners and save a structure to the
  world datapack and a shared library outside the world.
- **Organize your library:** thumbnail browsing, search, favorites, recursive
  folders, sorting and rename/move without rewriting saved NBT data.
- **Swap materials:** replace compatible blocks in the palette without changing
  the original structure file.
- **Preview before placing:** rotate, mirror and snap builds to block faces;
  inspect additions, replacements and protected containers. Choose whether to
  include air, skip air or place only into empty cells.
- **Repeat and tile:** place repeated sections or grids of up to 64 copies.
- **Build by hand:** persistent blueprints show live progress, layer controls,
  materials, inventory shortages and supply lists with stack counts.
- **Backups and undo:** version history, file-operation undo and multi-step
  placement undo. By default, retain up to 10 placements sharing a total budget
  of 150,000 changed blocks per player; a grid counts as one step.

Saved structures can also be loaded with vanilla structure blocks or used in
datapacks without Build Capture. The mod is needed for its own commands and
visual tools, not for the vanilla structure format.

### Requirements and multiplayer

**Minecraft 1.16.5, Forge 36.2.42 or newer for that Minecraft version, Java 8.**

For singleplayer, put the JAR in your Forge installation's `mods` folder.
For multiplayer, install it on the server and on clients that want the browser,
previews and blueprints. Players without the client mod can still join and use
authorized commands, but do not get the visual tools.

All `/capture` commands, the browser and blueprints require **operator permission
level 2**. In singleplayer, enable cheats to use them.

### Quick start

1. Aim at opposite corners and run `/capture pos1` and `/capture pos2`.
2. Run `/capture save castle/tower`.
3. Press `C`, select the build and choose **Place** or **Blueprint**.
4. Position the preview and right-click to place the build or pin the guide.

### Stable 1.4.0 and upgrading

Back up worlds and structure files before updating. Structure, backup and
pinned-blueprint formats are unchanged. Network protocol **13** is unchanged
from beta.1 and RC.1; update alpha.5 or earlier servers and all modded clients
together.

Placement undo is limited to the current session and has no redo. Large pastes
run synchronously and can pause the server. This file does not support
Minecraft 1.20.1.

[Full documentation and controls](https://github.com/Tunwell1/buildcapture#readme)

---

## Detailed reference (optional)

The Description above is the recommended project-page text. The sections below
provide a longer reference and may be added if desired. Publication instructions
at the end are for the author, not part of the public Description.

### Organized library and multi-step undo

Version 1.4.0 includes favorites, folders, sorting and rename/move in the thumbnail
browser. Click **☆ / ★** on a selected build and **All builds / ★ Only** to
filter favorites. **Folders…** selects a namespace or recursive folder. Cycle
the sort button through name, newest/oldest and largest file. These filters
combine with search and work in both grid and list views.

The stable version promotes the verified RC code without adding features or
changing file formats. Back up worlds and structures before upgrading.

**Rename / move** or `/capture rename bridge castle/bridge` moves the current
world and shared-library copies without changing their NBT bytes or overwriting
an existing destination. Different copies remain different. Both are backed up
under the old id first; earlier moves roll back if a later move fails. Backups
remain available if external filesystem changes prevent rollback. Rename in
reverse to move back; file undo does not undo rename. Other worlds' datapacks
and pinned blueprint snapshots are not changed.

**Undo (N)** shows retained placement steps. Repeated `/capture unplace` undoes
them newest first. By default, keep up to 10 edits sharing a total budget of
150000 changed blocks per connected player, not 150000 per step. Each grid is
one step and each repeat confirmation is another. The oldest edits are evicted
when needed. `/capture unplace clear` forgets history without changing terrain.

Favorites and browser choices live separately under `buildcapture_browser/`
in the client game directory, per player. Local worlds share them; multiplayer
addresses have separate choices. Connected modded operators receive rename
notifications that migrate their favorites. Offline favorites do not migrate.

### Blueprint supplies and safer building

Version 1.4.0 builds on the 1.3.0 foundation
of thumbnail browsing, material swaps and blueprints that remember your build,
and adds planning and placement tools for larger projects.

**Plan every trip from a live blueprint.** Pin a **Blueprint** and press `B`.
The materials screen compares your inventory with what the build still needs,
for all layers or just the layer on screen. Switch between **Remaining** work
and **Full design** from scratch, or show **Shortages only**.

- **Have**, **Need**, **Bring** and **Pack as** use the final saved blueprint,
  including any material swaps. **Bring** subtracts what you already carry once
  per item type. **Slots** rounds up the stacks needed for that shortage using
  each item's own stack limit, such as 64 for blocks, 16 for signs and 1 for
  beds.
- The list follows layer changes and updates while you build. Hover an item
  icon or name for the exact counts and stack breakdown. On narrow screens the
  stack breakdown moves into that tooltip.
- Doors, tall plants and beds count once per pair, on the lower layer or at the
  foot. Double slabs need two slabs; snow layers, sea pickles and turtle eggs
  account for the units already in a cell. A potted flower needs a pot and a
  plant. Standing and wall variants that share an item share your inventory
  count. Blocks without a direct item are marked **No item** and excluded from
  item and slot totals.
- **Remaining** counts missing or incorrect blocks in checked chunks and warns
  about unchecked positions. A stair that only needs turning costs no extra
  stair. **Full design** does not depend on which chunks are loaded. The list
  never removes anything from your inventory.

**Preview what a paste will change.** Select **Place** and pause over a spot.
The server surveys loaded chunks and reports additions, replacements, protected
blocks and skipped cells. **Red** outlines mark existing blocks that would
change or disappear. **Purple** marks protected block entities such as chests,
barrels and furnaces.

- Press `J` to compare **Include air**, **Skip air** (`noair`) and **Air only**
  (`aironly`). Skip air leaves terrain in the gaps. Air only fills empty cells
  only, leaves water and plants alone, and does not spawn template entities.
- Existing block entities are protected in every mode by default. Only the
  command can opt into replacing them with `replacecontainers`, which cannot
  be combined with `aironly`.
- The survey covers rotation, mirroring and palette changes. If an edit would
  exceed the server's undo limit, normal confirmation stops: hold `Shift` and
  right-click or add `noundo`. If the work grows past the limit after the
  survey, the server stops before writing any blocks. A paste that changes
  nothing keeps your previous undo.

**Snap and mirror.** Start **Place** or **Blueprint**, aim at a block face and
press `G` to snap the preview against it, up to 64 blocks away. Press `H` to
cycle the center and distinct corners of the contact face. Press `M` to cycle
mirroring along X, along Z and off; `R` rotates around the marked contact cell.
Mirroring applies before rotation and works with palette changes, pinned guides
and placement undo. `Home` brings the preview back in front of you and resets
snap, grid and repeat while keeping rotation, mirror, palette and air settings.

**Build rows, walls and floors.** Press `U` during a paste preview to size a
grid with the arrow keys and `Page Up` / `Page Down`. The amber outline marks
the first copy. Press `U` again to move the whole grid; press the opposite
direction to shorten it. Then confirm once to place the group and use
**Undo (N)** or `/capture unplace` to restore it as one edit.

- Grids can extend along up to two world axes and contain up to 64 copies and
  262,144 cells including template air. Every copy must fit the build height
  and start within 256 blocks of you. The preview shows a combined survey and
  the server checks the combined undo budget before writing the first copy.
- Look along an axis and press `Y` to step exactly one full footprint in that
  direction, including any rotation and grid. Press `K` to lock a repeat
  direction: after each successful paste the preview advances and waits for a
  fresh confirmation. Look around freely while the direction stays fixed.
  Press `K` again to switch repeat off or `Esc` to finish. Each confirmation is
  a separate step within the retained undo history.
- From chat, use `direction=count` on one or two axes, for example
  `/capture place garden_wall west=4 up=2 mirrorx noair`. Counts include the
  first copy. Grids and repeat apply to **Place**, not blueprints.

### Turn a build into a datapack structure

Build Capture saves any part of your world as a normal Minecraft structure
template. Select two corners, run `/capture save castle/tower`, and the build is
written to `world/datapacks/buildcapture_captures/`. Use it immediately with
`/capture place`, or run `/capture reload` to make it available to structure
blocks and vanilla commands. The output is vanilla NBT with entities and jigsaw
blocks preserved, so the mod is not needed to *use* a capture. Saved `.nbt`
files are never rewritten by previews, palettes, mirrors or undo.

It is a small, focused tool: no schematic format, no external editor, no
dependency on WorldEdit.

### Quick start

1. Install the JAR in your Forge 1.16.5 singleplayer installation, or on the
   server and clients that want the visual tools. Commands, the browser and
   blueprints require operator permission level 2 (enable cheats in singleplayer).
2. Aim at a block and run `/capture pos1`. Aim at the opposite corner and run
   `/capture pos2`.
3. Run `/capture save mybase/tower`. Use lowercase letters, digits, `_`, `-`,
   `.` and `/`. A namespace is added automatically, and `castle/tower` keeps
   its folder.
4. Press `C` (rebindable) or run `/capture gui` to open the browser. Select a
   capture and choose **Place** to preview it, then right-click or press
   `Enter` to confirm. Choose **Blueprint** to pin a guide instead.

### Editing the box

Commands resize the selection without reselecting the corners:

- `/capture expand <direction> [blocks]`
- `/capture shrink <direction> [blocks]`
- `/capture move <direction> [blocks]`

Directions are `north`, `south`, `east`, `west`, `up` and `down`; the step
defaults to one block. The box always keeps at least one block and stays inside
the build height.

With the client mod installed you can also edit the box directly. Hold the
face-edit key (left Alt by default; rebindable under Controls) and a small panel
shows the size, coordinates, gestures and the last step. The box behaves like
an object:

- drag it with the left mouse button: it slides on the ground plane under the
  cursor and keeps its height;
- `V`+wheel moves it up or down (rebindable, like every wheel modifier);
- the arrow keys nudge it one block, `Page Up` / `Page Down` move it vertically;
- `Shift` gives five-block steps.

Resizing needs a face: scroll over it to push that side in or out, or
`Shift`+drag the face for a freehand resize. The face under the crosshair is
highlighted, through terrain if necessary. When you look at a face almost
straight on, the face is pushed or pulled by moving the mouse up and down while
dragging. Every step is sent to the server, which clamps it to the build
height, so the selection cannot end up invalid or outside the world.

The selection is dropped after a successful save. Set `capture.clearAfterSave`
to `false` to keep it for saving the same area under several names.

### In-game browser

Press `C` or run `/capture gui`. Browse captures from the world datapack and
the shared library as isometric thumbnails or compact list rows. Both views
have search. Only visible cards request thumbnails, drawn on the server's
catalog worker. Select a build to preview or place it, or to open **Palette**
and swap compatible materials before placing or following a blueprint.

Choose **Palette**, pick a source such as Spruce Planks, search for a
replacement such as Birch Planks, and click **Apply**. **All wood** includes
matching vanilla wood pieces present in the capture while preserving stairs
shape, facing and half. Right-click a source to clear its change. Up to 64
swaps apply together to the current selection. Blocks must have matching state
properties; air and containers are excluded. The original `.nbt` is untouched.

**Import .nbt** opens the system file dialog; you can also drop one or more
`.nbt` files onto the game window. The file is uploaded in chunks, validated on
the server as a structure, and written to both the world datapack and the
shared library under a free id (`castle.nbt` becomes `buildcapture:castle`, or
`buildcapture:castle_2` if taken). Files saved by a newer Minecraft are
accepted with a `DataVersion` warning. Only operators can import.

**Delete** removes the entry from both places, keeping a backup, and asks for
a second click first. **Undo file** reverts your last save, import, delete or
version restore. **Open library folder** opens `buildcapture_structures` in the
file manager; this is only meaningful when the server runs on your machine.

### Live blueprints

Choose **Blueprint**, position and rotate the ghost, then right-click or press
`Enter` to pin it. Pinning is client-side: it never places blocks or consumes
items. Press `B` or **My blueprint** in the browser for the layer map, packing
list and layer controls.

- **Cyan** outlines mark missing blocks, **red** marks a different block and
  **amber** marks a placement mismatch such as a sideways log, wrong stair
  direction or slab half. The white outline and HUD coordinates point to the
  nearest unfinished position. Correct blocks disappear from the guide.
- Auto mode follows the lowest unfinished layer in loaded chunks and returns to
  a lower layer if a finished block breaks. `Page Up` / `Page Down` select
  layers manually; `Home` resumes auto mode.
- The pinned design reopens when you return to that dimension, including after
  a restart. Position, rotation, material choices and manual/automatic layer
  selection are saved locally; progress is checked against the world again.
  Replacing a library file does not change a build in progress.
- One guide is kept per player and dimension, under `buildcapture_blueprints/`
  in the singleplayer save or, for multiplayer, in the client game directory
  keyed by server address. **Remove blueprint** deletes the local guide.
- The guide compares non-air block types and placement properties, ignoring
  container contents, entities and dynamic states such as redstone power.
  Unknown chunks never count as complete. A blueprint requires a full block
  preview and the same operator access as the browser.

### Library, backups and undo

Every capture is mirrored into a library outside the world
(`buildcapture_structures/` in the game directory by default). The library is
laid out like a datapack, is shared by every world, and can be copied into
`datapacks` or a mod jar as-is. `/capture list` marks library-only entries with
`*`, and `/capture place` falls back to the library when the world copy is
missing. Set `capture.libraryDir` to an absolute path to move the library, or to
an empty string to disable it.

Before a capture overwrites an existing structure, the old file is copied to
`<world>/buildcapture_backups/<world|library>/<namespace>/<path>/`; the newest
20 backups per structure and source are kept. `/capture history castle/tower`
lists version tokens starting with `w` (world) or `l` (library). Choose one even
if the capture has since been deleted. Version timestamps use the server clock.

`/capture undo` checks both files and their backups before changing anything.
It stops if a copy has changed, a required backup is gone or the undo record
predates 1.1.9. Use **History** to deliberately select an older version.

`/capture unplace` is separate from the single-step file undo: it retains up to
`capture.undoMaxEdits` placements until logout or server shutdown, within the
shared block budget. Return to the newest step's dimension and load its area.
Changed blocks or inventories stop the whole undo without consuming that step.
Loaded entities spawned by that placement are removed. Unloaded entities and
later physics such as flowing water are not rolled back. There is no redo.
Rejected and empty pastes preserve history; a successful, explicitly confirmed
over-limit paste clears the entire placement history.

### Commands

`/capture` requires permission level 2 (operator).

| Command | Description |
| --- | --- |
| `/capture pos1` / `pos2` | Set a corner to the targeted block (up to 16 blocks away). |
| `/capture expand <direction> [blocks]` | Grow the box on one side (default 1). |
| `/capture shrink <direction> [blocks]` | Shrink it from one side. |
| `/capture move <direction> [blocks]` | Move the whole box without changing its size. |
| `/capture save <name>` | Save the box as a datapack structure. |
| `/capture place <name> [90\|180\|270] [mirrorx\|mirrorz] [noair\|aironly] [replacecontainers] [noundo] [direction=count] [direction=count]` | Place a capture or grid in front of you. Mirror before rotation. Press Tab for options. |
| `/capture unplace` | Undo the newest retained placement; repeat for older steps. |
| `/capture unplace clear` | Forget your placement history without changing terrain. |
| `/capture rename <old_name> <new_name>` | Rename/move both current copies without overwriting; backups stay under the old name. |
| `/capture history <name>` | List up to 20 world and 20 library backups, newest first in each group. Click to fill in a restore command. |
| `/capture restore <name> <version>` | Restore a version from history to the world and configured library. Works for deleted structures too. |
| `/capture info <name>` | Show the size, the file size and where the copies of a structure live. |
| `/capture gui` | Open the structure browser (same as the `C` key). |
| `/capture list` | List captures from the world and the shared library. |
| `/capture undo` | Revert your last save, import, delete or version restore. |
| `/capture status` | Show both corners, the box size and the library folder. |
| `/capture clear` | Drop the selection. |
| `/capture reload` | Rescan and enable the capture datapack. |

**Tiling examples.** Counts include the first copy. Use `direction=count` on
one or two different world axes, in any order. Each count starts at 2. Omit an
axis for a single copy along it.

```text
/capture place garden_wall east=4 noair
/capture place garden_wall west=4 up=2 mirrorx noair
/capture place courtyard_tile 90 west=3 south=2 aironly
```

### Keys

Everything is rebindable under Controls, category "Build Capture". The corner
and save keys run the same server code as the commands.

| Key | Action |
| --- | --- |
| `[` / `]` | Set corner 1 / 2 at the targeted block. |
| `Enter` | Save the selection; while a preview is active, place it (or pin a blueprint). |
| `C` | Open the structure browser. |
| `G` | Snap the preview to any block face up to 64 blocks away. |
| `H` | After snapping, cycle the center and distinct corners of the contact face. |
| `J` | Cycle **Include air**, **Skip air** and **Air only** during a paste preview. |
| `U` | Switch the paste movement keys between resizing the grid and moving it. |
| `Y` | Step by one full preview footprint in the look direction, including up or down. |
| `K` | Toggle repeat in the current look direction. Each paste still needs confirmation. |
| `M` | Cycle the placement or blueprint preview through X mirror, Z mirror and off. |
| `B` | Open materials and layer controls for a pinned blueprint. |
| `Home` | Return the preview to one copy in front of you and clear snap, grid and repeat. On a pinned blueprint, resume automatic layers. |
| `Left Alt` (hold) | Edit the selection: move with the wheel, resize by dragging a face. Turns the placement preview with the wheel. |
| `R` | Turn the placement preview. |
| Arrows / `Page Up` / `Page Down` | Move the preview one block; in grid edit mode, resize the grid. |
| `V` (hold) + wheel | Change the preview's height. |

The scroll wheel itself cannot be bound by Minecraft, so the preview uses the
edit key and the height key to decide what a scroll means; a plain scroll moves
the build five blocks. `Shift` gives five-block preview steps where applicable.

### Configuration

`config/buildcapture-common.toml`:

| Option | Default | Meaning |
| --- | --- | --- |
| `capture.libraryDir` | `buildcapture_structures` | Shared library folder; an empty string disables it. |
| `capture.clearAfterSave` | `true` | Drop the selection after a successful save. |
| `capture.importMaxMb` | 16 | Largest `.nbt` file the browser accepts (1–64 MB). |
| `capture.previewMaxBlocks` | 150000 | Largest build drawn block by block in the preview (1000–150000); bigger builds show only the box. |
| `capture.undoMaxBlocks` | 150000 | Total changed blocks across each player's placement history (1–1000000). Larger single pastes require explicit confirmation and clear history. |
| `capture.undoMaxEdits` | 10 | Maximum placement undo steps per connected player (1–32), within the shared block budget. |
| `capture.previewTranslucent` | `true` | Draw the ghost as translucent models; `false` makes it solid. |

There is no per-side cap on the selection: the box is limited only by the build
height.

### Multiplayer and permissions

Commands and the structure browser require operator permission level 2. The
server sends the blocks for a preview when you select a build and checks
permissions again before placement. The selection lives on the server, per
player, and survives relogging.

The commands work with only the server mod installed; the client mod adds the
outline, face highlight, mouse editing, browser, previews, palettes and live
blueprints. The ghost block list is sent by the server, so previews work on
multiplayer servers. Imports are uploaded and checked on the server, so the
client never writes files directly. Players without the mod can join a server
that has it and play normally; they just do not see the visual tools and get
plain English command feedback.

### Compatibility and limits

- Minecraft 1.16.5, Forge 36.2.42+ (1.16.x), Java 8.
- 1.4.0 is the stable version of this feature set. Back up worlds and structure
  files before upgrading. Large pastes run synchronously and can pause the server.
- Network protocol **13**, unchanged from beta.1 and RC.1: update alpha.5 or
  earlier servers and all clients running Build Capture together. Players
  without the client mod can still join.
- A 1.20.1 version is not available yet.
- The browser shows at most 4096 structures and warns if more exist. Commands
  still accept ids outside that list. Up to 4096 local favorites are kept.
- The box is limited only by the build height; there is no per-side cap.
- Imported files are capped by `capture.importMaxMb`. A full block preview is
  limited to structures within 1024 blocks per axis, 1536 palette entries and
  `capture.previewMaxBlocks` blocks; larger captures still place with only the
  footprint box shown.
- A capture containing a structure block is refused, to avoid recursive
  structure placement.
- Grids are limited to two axes, 64 copies and 262144 cells including template
  air. All tile origins must be within 256 blocks of the player and every copy
  must fit inside the build height.
- Placement previews inspect loaded chunks only. Unchecked chunks are reported
  as incomplete counts rather than assumed empty. Undo restores direct block
  edits and block inventories; it does not simulate later physics or mob AI.
- File undo records from 1.1.8 or earlier cannot be verified; use History
  instead.

### License

MIT. Minecraft is not affiliated with and does not endorse this mod.

---

## Screenshots

The browser screenshots retained from beta.1 are 1280×720 PNGs:

- `screenshots/20-library-favorites.png` — local favorites in the thumbnail gallery, with reverse name sorting.
- `screenshots/21-rename-structure.png` — moving a bridge into a new folder without overwriting existing names.
- `screenshots/22-library-folders.png` — namespace and recursive-folder picker with build counts.
- `screenshots/23-placement-history.png` — the library showing two retained placement undo steps.

The existing showcase files below are 1920×1080 JPEGs or PNGs. Prepend the new
browser screenshots for 1.4.0; the 12-image Riverbend story remains a
complete walkthrough from selection to finished build.

1. `screenshots/18-blueprint-supplies.jpg` — blueprint supplies for the whole watermill: inventory, needed items, shortages and stack packing.
2. `screenshots/19-layer-supplies.jpg` — materials for layer 6 only, with the matching floor map and inventory shortages.
3. `screenshots/16-repeat-wall.jpg` — repeat preview placing the next garden wall sections, with 16 blocks to add.
4. `screenshots/17-tiled-courtyard.jpg` — six copies of a patterned floor tile in one three-by-two grid, with 54 blocks to add.
5. `screenshots/14-paste-impact.jpg` — red replacement outlines and purple protected storage under a bridge preview.
6. `screenshots/15-air-only.jpg` — the same bridge in Air only mode with zero replacements and four skipped cells.
7. `screenshots/12-snap-bridge.jpg` — stone bridge preview snapped to the riverbank with an amber corner anchor.
8. `screenshots/13-mirrored-blueprint.jpg` — watermill blueprint mirrored along X and aligned to its base before pinning.
9. `screenshots/10-library-grid.png` — library thumbnail grid with the watermill selected.
10. `screenshots/11-material-palette.png` — palette swapping spruce pieces for birch without editing the saved file.
11. `gallery/Riverbend/Media/01-select-a-build.jpg` — watermill selected with a translucent blue capture box.
12. `gallery/Riverbend/Media/02-resize-the-box.jpg` — resizing the selection with Left Alt held.
13. `gallery/Riverbend/Media/03-save-a-structure.jpg` — the Save selection dialog naming the watermill.
14. `gallery/Riverbend/Media/04-structure-library.jpg` — browser listing the saved watermill and library.
15. `gallery/Riverbend/Media/05-version-history.jpg` — History screen with World backups for the watermill.
16. `gallery/Riverbend/Media/06-preview-a-bridge.jpg` — translucent bridge preview lined up across the river.
17. `gallery/Riverbend/Media/07-place-the-bridge.jpg` — the bridge placed in the same view.
18. `gallery/Riverbend/Media/08-pin-a-blueprint.jpg` — the watermill blueprint positioned before pinning.
19. `gallery/Riverbend/Media/09-live-blueprint.jpg` — live guide showing missing blocks, a wrong block and a sideways log.
20. `gallery/Riverbend/Media/11-automatic-layers.jpg` — the guide following the next roof layer automatically.
21. `gallery/Riverbend/Media/12-blueprint-complete.jpg` — completed watermill at sunset with the guide cleared.

The older `gallery/Riverbend/Media/10-materials-and-map.jpg` shows the 1.2
checklist. Prefer screenshots 18 and 19 for the current supplies screen when
updating the store gallery. Contact sheet: `gallery/Riverbend/Preview.jpg`.

---

## Publishing on CurseForge (author checklist)

Use the existing **Build Capture** project; do not create a duplicate project
or relabel the old alpha.5 file as stable.

1. Revoke any exposed publishing credentials before uploading. Log in directly
   on CurseForge; no API token is needed for a manual upload. Never paste credentials
   into documentation, logs or chat.
2. Open the [Author Dashboard](https://authors.curseforge.com/#/projects), select
   **Build Capture**, and update the project's **Summary** and **Description**
   with the text above. Keep the name **Build Capture** and license **MIT**.
   Summary and Description are project fields, not the file changelog.
3. Open **Files → Upload file** and select the verified
   `build/libs/buildcapture-1.4.0+mc1.16.5+forge.jar`, or the identical JAR from
   [GitHub release v1.4.0](https://github.com/Tunwell1/buildcapture/releases/tag/v1.4.0).
   Upload the JAR itself, not a ZIP, source archive, development JAR or checksum.
4. Set **Display Name** to `Build Capture 1.4.0 (Minecraft 1.16.5, Forge)`,
   **Release Type** to **Release**, **Game Version** to **1.16.5** only, and
   **Mod Loader** to **Forge** only. If shown, set **Java** to **Java 8** and
   **Environment** to **Client and server**. Do not tag Fabric, NeoForge or 1.20.1.
5. No other mod is a required dependency. Check that project-level default
   relations do not add unrelated dependencies; Forge is the loader tag.
6. Paste the file changelog below. Choose automatic publication after approval
   if the release should go live as soon as moderation passes. Submit the file.
7. Wait for approval/publication: **Under Review** is not yet a public release.
   Check the public project page and Files tab for the **Release** label,
   **1.16.5 / Forge** tags and default download. Download that file and compare
   its SHA-256 with the verified value below. Keep older files as historical
   versions; there is no need to delete them.

If the project is marked **Experimental**, submit it for non-experimental status
as well; a Release file alone does not remove that restriction on app/search
visibility.

Verified JAR: **349845 bytes**. SHA-256:

```text
c9eaa92a0fe46968724bce6f2e602739906d1d441563f7fc192bdcb9cb0a1181
```

### File changelog (paste into the upload form)

```text
Build Capture 1.4.0 — stable release for Minecraft 1.16.5 / Forge.

- Organize the structure library with favorites, recursive folders, sorting and rename/move.
- Undo multiple placements: up to 10 steps by default within one shared 150,000 changed-block budget per player. A grid is one step.
- Includes palette swaps, snap and mirror, paste-impact previews, protected containers, air modes, repeat placement and tiled grids.
- Persistent live blueprints include per-layer materials, inventory shortages and supply lists with stack counts.
- Promotes the verified release candidate without new features or production-code changes.

Protocol remains 13, unchanged from beta.1 and RC.1. Update alpha.5 or earlier servers and all modded clients together. Existing structure, backup and pinned-blueprint formats are unchanged.

Back up worlds and structure files before upgrading. Placement undo is session-only; large pastes can pause the server.
```

Official guidance: [adding files and release types](https://support.curseforge.com/en/support/solutions/articles/9000197242-file-project-types-and-additional-fields)
and [project metadata and submission](https://support.curseforge.com/en/support/solutions/articles/9000197241-creating-and-submitting-a-project).
