# Build Capture 1.4.0

![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5-62B47A?style=flat-square)
![Forge](https://img.shields.io/badge/Forge-36.2.42%2B-orange?style=flat-square)
![Environment](https://img.shields.io/badge/environment-client%20%2B%20server-4C8DFF?style=flat-square)
![License](https://img.shields.io/badge/license-MIT-green?style=flat-square)
[![CurseForge](https://img.shields.io/badge/CurseForge-build--capture-F16436?style=flat-square)](https://www.curseforge.com/minecraft/mc-mods/build-capture)
[![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-24292F?style=flat-square&logo=github)](https://github.com/Tunwell1/buildcapture/releases)

Save a Minecraft build as a vanilla `.nbt` structure, take it to another world and either place it at once or rebuild it by hand with a live blueprint. You can also load the file with a structure block or ship it in a datapack without installing Build Capture.

**[Quick start](#quick-start) · [Library and palette](#in-game-browser) · [Live blueprints](#live-blueprints) · [Commands](#commands) · [Build from source](#building-from-source)**

## New in 1.4.0: organized library and multi-step undo

**Stable version for Minecraft 1.16.5 / Forge. Back up worlds and structures before upgrading.**

1.4.0 promotes the verified RC code without adding features or changing file formats.
See [release notes and verification](RELEASE-1.4.0.md) for results and known limits.

- Select a build and click **☆ / ★** to add or remove a local favorite. **All builds / ★ Only** filters the browser.
- **Folders…** selects a namespace or folder, including its subfolders. Search and favorites combine with the folder filter.
- Click the ordering button to cycle **Name A–Z**, **Name Z–A**, **Newest first**, **Oldest first** and **Largest file**. Equal dates and sizes sort by full id.
- **Rename / move** accepts `namespace:folder/name`, or use `/capture rename bridge castle/bridge`. It moves the current world's and shared library's files without changing their contents or overwriting a destination. Other worlds' datapacks are not changed. Existing pinned blueprints remain independent snapshots.
- **Undo (N)** or repeated `/capture unplace` steps back through retained placements, newest first. A tiled paste is one step; each repeat confirmation is another. By default, keep up to **10 edits** within a **shared 150,000 changed-block budget** per connected player.

Browser choices and up to 4096 favorites are saved under `buildcapture_browser/` in the client game directory, per player. Local worlds share these choices; multiplayer servers are separated by their exact address. Successful rename notifications migrate favorites for connected modded operators. Offline favorites are not rewritten automatically. The browser lists at most 4096 structures and warns if the catalog is larger; commands still accept ids outside that list.

Rename makes backups under the **old id** before moving either copy. Different world and library copies stay different. If a later move fails, earlier moves are rolled back; backups remain available if external filesystem changes prevent rollback. To move back, rename in reverse. **Undo file** does not undo a rename, and restoring an old-id backup creates that old id again.

<p align="center">
  <img src="screenshots/20-library-favorites.png" width="49%" alt="Two starred builds filtered in the thumbnail library, sorted by reverse name">
  <img src="screenshots/21-rename-structure.png" width="49%" alt="Moving a bridge from beta/bridge into organized/bridge without overwriting files">
</p>
<p align="center"><em>Local favorites and folder-based organization, kept outside the saved structure files.</em></p>

### Blueprint supplies

Pin a **Blueprint** and press `B` to plan your next trip. If the roof needs 95 stairs and you're carrying 24, **Bring** shows 71 and **Pack as** shows `1×64 + 7`. That takes two slots. Each material uses its own stack limit, including signs (16) and beds (1).

- Click **All layers** to pack for just the displayed layer. The list follows **Layer +**, **Layer -** and automatic layer changes.
- Click **Remaining** to see **Full design** quantities from scratch, even when parts of the build are out of view.
- Click **All materials** to see **Shortages only**. Hover an icon or material name for the exact counts and stack breakdown.

<p align="center">
  <img src="screenshots/18-blueprint-supplies.jpg" width="49%" alt="Watermill supplies with 24 dark oak stairs in the inventory and 71 more to bring as one stack of 64 plus 7">
  <img src="screenshots/19-layer-supplies.jpg" width="49%" alt="Materials for layer six of the watermill, with the matching floor map and inventory shortages">
</p>
<p align="center"><em>The watermill needs 349 more items from storage. For layer six alone, bring 23 items in five slots.</em></p>

### Rows, walls and floors

Build a fence from a short section, or cover a courtyard with one patterned tile. Select **Place** and position the first copy. The amber outline marks that copy when you add more.

1. Press `U` to edit the grid. Use the arrow keys to extend a row relative to the direction you face. Press the opposite arrow to shorten it.
2. Extend along a second axis for a floor, or press `Page Up` / `Page Down` to make a wall. Press `U` again to move the whole grid without resizing it.
3. Check the combined counts and right-click once to paste. **Undo (N)** or `/capture unplace` restores the whole grid in one go.

<p align="center">
  <img src="screenshots/16-repeat-wall.jpg" width="49%" alt="Two garden wall sections already placed with the next pair lined up to the east">
  <img src="screenshots/17-tiled-courtyard.jpg" width="49%" alt="Six copies of a patterned floor tile in a three-by-two grid, with 54 blocks to add">
</p>
<p align="center"><em>Repeat advances the wall by two sections. The courtyard uses six copies of a 3×3 tile in one paste.</em></p>

**Next to the last copy.** Look along the desired axis and press `Y` to move by exactly one full footprint, including any grid and rotation. To keep going, press `K` to lock the current direction. After each successful paste, the preview steps that way and waits for a fresh confirmation. You can look around without changing direction. Press `K` again to switch repeat off, or `Esc` to finish. Each confirmation is a separate undo step within the retained history.

### Safer placement

Select **Place** and pause over a spot. The server counts additions, replacements, protected blocks and skipped cells. **Red** outlines mark existing blocks that would change or disappear. **Purple** marks protected block entities, including chests, barrels and furnaces. Press `J` to compare modes before you paste.

<p align="center">
  <img src="screenshots/14-paste-impact.jpg" width="49%" alt="Red replacement outlines and purple protected storage under the bridge preview">
  <img src="screenshots/15-air-only.jpg" width="49%" alt="The same bridge in Air only mode with zero replacements">
</p>
<p align="center"><em>Same bridge, same spot. Air only keeps the existing stonework. Both modes leave the chest and barrel alone.</em></p>

| Mode | Template air | Occupied destination |
| --- | --- | --- |
| Include air | Clears gaps | Replaces ordinary blocks |
| Skip air (`noair`) | Ignored | Replaces ordinary blocks under the build |
| Air only (`aironly`) | Ignored | Keeps every occupied cell, including water and plants |

For example, `/capture place house/wing 90 aironly` fills empty space without replacing terrain. Air only also skips template entities. All modes protect existing block entities by default. Only the command can opt into replacing them with `replacecontainers`, which cannot be combined with `aironly`.

### Snap and mirror

Line up a bridge with a riverbank or attach a balcony to a wall. Start **Place** or **Blueprint**, aim at a block face and press `G`. The preview snaps against that face, with an amber outline marking the contact point. Press `H` to try a corner instead of the center. `R` rotates the build around the marked point.

Building a second wing of a house? Press `M` to reverse the build's X coordinates, again to reverse Z instead, and once more to turn mirroring off. The preview panel shows the rotation, mirror axis, size and coordinates before you confirm.

<p align="center">
  <img src="screenshots/12-snap-bridge.jpg" width="49%" alt="Stone bridge preview snapped to the riverbank with an amber corner anchor and Skip air enabled">
  <img src="screenshots/13-mirrored-blueprint.jpg" width="49%" alt="Watermill blueprint mirrored along X and aligned by its bottom center before pinning">
</p>
<p align="center"><em>The bridge uses a corner anchor. The mirrored watermill uses the center of its base.</em></p>

You can also run `/capture place house/wing 90 mirrorx noair`. This mirrors the original along X, rotates it 90° clockwise, and leaves the terrain in the gaps. Mirroring works with the palette and placement undo. A pinned blueprint keeps its mirrored layout when you return.

## Added in 1.3.0

- **Thumbnail gallery.** Press `C` to browse saved builds by their isometric previews. Switch to **List** for a compact view.
- **Material palette.** Try a different wood species across a whole build with **All wood**, or swap individual materials before placing or following a blueprint.
- **Blueprints that remember your build.** Return to the same dimension to resume at the saved position, rotation and layer, with your chosen materials. Progress updates from the blocks in the world.

<p align="center">
  <img src="screenshots/10-library-grid.png" width="49%" alt="Build Capture 1.3.0 library with the watermill selected in the thumbnail grid">
  <img src="screenshots/11-material-palette.png" width="49%" alt="The watermill palette with spruce pieces swapped for birch">
</p>
<p align="center"><em>Choose the watermill from the library, then try a birch version without editing the saved structure.</em></p>

## From selection to finished build

<p align="center">
  <img src="gallery/Riverbend/Media/01-select-a-build.jpg" width="49%" alt="A watermill selected with a translucent blue capture box">
  <img src="gallery/Riverbend/Media/12-blueprint-complete.jpg" width="49%" alt="The completed watermill at sunset with the blueprint at 100%">
</p>
<p align="center"><em>The original selection and the finished watermill, rebuilt by hand from the blueprint.</em></p>

## Requirements

- Minecraft **1.16.5**
- Forge **36.2.42** or newer (1.16.x)
- Java 8 (the game itself; the Gradle build uses a newer JDK)
- Multiplayer: install Build Capture on the server for commands and on the client for the selection box, gallery, palette, previews and blueprints.

## Installation

1. Install Forge **36.2.42 or newer for Minecraft 1.16.5**.
2. Download `buildcapture-1.4.0+mc1.16.5+forge.jar` from the [GitHub release v1.4.0](https://github.com/Tunwell1/buildcapture/releases/tag/v1.4.0). Choose the JAR under **Assets**, not a source-code archive or the `.sha256` checksum file.
3. Put `buildcapture-1.4.0+mc1.16.5+forge.jar` in the `mods` folder of your singleplayer installation or server. Install it on multiplayer clients too for the visual tools.
4. Start the game. `/capture` needs operator (permission level 2).

Prefer to compile it yourself? See [Building from source](#building-from-source).

**Upgrading?** Version 1.4.0 uses network protocol **13**, unchanged from beta.1 and RC.1, and cannot connect to alpha.5 or earlier modded peers. Update the server and all clients running Build Capture together. Players without the client mod can still join. Existing `.nbt` captures, version backups and pinned blueprint files use their existing formats.

## Quick start

1. Aim at a block and run `/capture pos1`.
2. Aim at the opposite corner and run `/capture pos2`.
3. Run `/capture save castle/tower`. Use lowercase letters, digits, `_`, `-`, `.` and `/` in the name.
4. Press `C`, select `castle/tower` and optionally open **Palette** to change materials.
5. Choose **Place** for a paste or **Blueprint** for a guide. Aim at a block and press `G` to snap, adjust with the arrow keys, mirror with `M`, rotate with `R` and right-click to confirm.

## Commands

`/capture` requires permission level 2 (operator).

| Command | Description |
| --- | --- |
| `/capture pos1` / `pos2` | Set a corner to the targeted block (up to 16 blocks away). |
| `/capture expand <direction> [blocks]` | Grow the box on one side (default 1). |
| `/capture shrink <direction> [blocks]` | Shrink it from one side; the box keeps at least one block. |
| `/capture move <direction> [blocks]` | Move the whole box without changing its size. |
| `/capture save <name>` | Save the box as a datapack structure. |
| `/capture place <name> [90\|180\|270] [mirrorx\|mirrorz] [noair\|aironly] [replacecontainers] [noundo] [direction=count] [direction=count]` | Place a capture or grid in front of you. Mirror before rotation. Press Tab for available options. |
| `/capture unplace` | Undo the newest retained placement in this session, in its original dimension. Repeat for older steps. |
| `/capture unplace clear` | Forget all your placement undo steps without changing terrain. |
| `/capture rename <old_name> <new_name>` | Rename or move both current copies without overwriting; backups stay under the old name. |
| `/capture history <name>` | List up to 20 world and 20 library backups, newest first in each group. Click to fill in a restore command. |
| `/capture restore <name> <version>` | Restore a version from history to the world and configured library. Works for deleted structures too. |
| `/capture info <name>` | Show the size, the file size and where the copies of a structure live. |
| `/capture gui` | Open the structure browser (same as the `C` key). |
| `/capture list` | List captures from the world and the shared library. |
| `/capture undo` | Revert your last save, import, delete or version restore. |
| `/capture status` | Show both corners, the box size and the library folder. |
| `/capture clear` | Drop the selection. |
| `/capture reload` | Rescan and enable the capture datapack. |

Directions are `north`, `south`, `east`, `west`, `up` and `down` (north is `-Z`). Expanding is refused only if the result would leave the build height of the current dimension.

**Tiling examples.** Counts include the first copy. Use `direction=count` on one or two different world axes, in any order. Each count starts at 2. Omit an axis for a single copy along it.

```text
/capture place garden_wall east=4 noair
/capture place garden_wall west=4 up=2 mirrorx noair
/capture place courtyard_tile 90 west=3 south=2 aironly
```

These place a four-section row, a two-level wall of eight sections, and a rotated six-tile floor. Grids allow **64 copies** and **262,144 cells** in total, counting template air. Every copy must fit the build height and have its origin within 256 blocks of you. The server checks the combined undo limit before writing the first copy. `noundo` only overrides that undo limit.

## Keys

Everything can be rebound under **Controls → "Build Capture"**.

| Key | Action |
| --- | --- |
| `[` | Set corner 1 at the targeted block (same as `/capture pos1`). |
| `]` | Set corner 2. |
| `Enter` | Save the selection. A small dialog asks for the name, pre-filled with a timestamp: Enter confirms, Esc cancels. |
| `C` | Open the structure browser. |
| `G` | Snap the preview to any block face up to 64 blocks away. |
| `H` | After snapping, cycle through the center and distinct corners of the contact face. |
| `J` | Cycle **Include air**, **Skip air** and **Air only** during a paste preview. |
| `U` | Switch the paste movement keys between resizing the grid and moving it. |
| `Y` | Step by one full preview footprint in the direction you look, including up or down. |
| `K` | Toggle repeat in the current look direction. Each paste still needs confirmation. |
| `M` | Cycle the placement or blueprint preview through X mirror, Z mirror and off. |
| `B` | Compare [blueprint supplies](#blueprint-supplies) with your inventory and choose a layer. |
| `Home` | Return to one copy in front of you and clear snap, grid and repeat. After pinning a guide, resume automatic layers. |
| `Left Alt` (hold) | Edit the selection — see [Editing the box](#editing-the-box). |

The corner/save keys run exactly the same server code as the commands, so the checks and messages are identical and the chat window is never needed.

While a placement preview is active the same Controls category holds its own bindings: `R` turns the ghost, the arrow keys move it a block, `Page Up` / `Page Down` move it vertically, the face-edit key turns it with the wheel, and a separate *Wheel changes height* key (`V`) moves it up or down. A plain scroll moves the build five blocks. Minecraft cannot bind the wheel itself, so only the keys held with it are bound; the rest can take combinations such as `Ctrl+R`. The preview panel shows your key bindings.

## Editing the box

Hold the face-edit key (left Alt by default). A small panel appears in the corner with the size, the coordinates and the gestures, and echoes the last step ("Moved: up", "Resizing: north").

The box behaves like an object — grab it with the left mouse button and drag. It slides on the ground plane under the cursor and keeps its height.

- The arrow keys nudge it one block, `Page Up` / `Page Down` move it vertically.
- Hold `Shift` for five-block steps.

Resizing needs a face, because a side is the only unambiguous way to say which end should grow:

- scroll over a face to push that side in or out, `Shift` for five blocks;
- `Shift`+drag a face for a freehand resize.

A face you look at straight on is pushed or pulled by looking up or down while dragging. The highlight and the outline stay visible through terrain, so faces behind walls can be grabbed too. Every step is sent to the server, which clamps it to the build height and echoes the result back — the box can never end up invalid or outside the world.

The box can also be edited while standing inside it.

<p align="center">
  <img src="gallery/Riverbend/Media/02-resize-the-box.jpg" width="49%" alt="Holding Left Alt and scrolling over the east face to resize the capture box">
  <img src="gallery/Riverbend/Media/03-save-a-structure.jpg" width="49%" alt="The Save selection dialog naming the watermill">
</p>
<p align="center"><em>Resizing the watermill selection, then naming it in the save dialog.</em></p>

## Live blueprints

Press `C`, select a capture and click **Blueprint**. Move and rotate the ghost like a placement preview. **Right-click or Enter pins the guide** at the chosen position. You can then build normally, including in survival. Pinning is client-side and never pastes blocks or consumes items. Normal **Place** still pastes the whole structure.

- Cyan outlines show missing blocks on the current horizontal layer. Red marks a different block; amber marks a placement mismatch such as the direction of stairs, slab half or log axis. The white outline points to the nearest unfinished position and the HUD gives its block and coordinates.
- Correct blocks disappear from the guide. Auto mode follows the lowest unfinished layer in loaded chunks and returns to a lower layer if you break a finished block. `Page Up` / `Page Down` select layers manually. `Home` resumes auto mode. These keys are rebindable.
- `B` (or **My blueprint** in the browser) shows a north-up layer map and a live packing list. The map and progress bar count block positions. The list counts items to place, not crafting ingredients.
- The pinned design reopens when you return to that dimension, including after a restart. Its position, rotation, material choices and manual/automatic layer selection are saved locally; progress is checked against the world again. Replacing a library file won't change a build in progress. **Remove blueprint** deletes the local guide.
- One guide is kept per player and dimension, under `buildcapture_blueprints/` in the singleplayer save or, for multiplayer, in the client game directory keyed by server address.
- The guide compares non-air block types and placement properties, ignoring container contents, entities and dynamic states such as redstone power. Unknown chunks do not count as complete. A blueprint requires a full block preview and the same operator access as the browser.

### Reading the materials list

**Have** is your inventory. **Need** is the amount required for the selected scope. **Bring** subtracts what you carry once per item type. **Slots** counts the stacks needed to carry that shortage, rounded up separately for each item. On narrow screens, hover the item icon or name to see stacks.

**Remaining** counts missing and incorrect blocks in checked chunks and flags unchecked positions. A stair that only needs turning costs no extra stair. **Full design** uses the saved blueprint, including material swaps, regardless of world progress. Neither mode removes items from your inventory.

Paired doors and tall plants count on their lower layer, and beds count at the foot. Double slabs, snow layers, sea pickles and turtle eggs account for units already in the same cell. A potted flower needs a pot and a plant. Variants sharing one item, such as standing and wall signs, share an inventory count. Blocks without a direct item are listed separately as **No item** and excluded from the item and slot totals.

<p align="center">
  <img src="gallery/Riverbend/Media/08-pin-a-blueprint.jpg" width="49%" alt="Pinning the watermill blueprint before building">
  <img src="gallery/Riverbend/Media/09-live-blueprint.jpg" width="49%" alt="Live blueprint at 36 percent showing missing blocks in cyan, a wrong block in red and a sideways log in amber">
  <img src="gallery/Riverbend/Media/10-materials-and-map.jpg" width="49%" alt="Block checklist comparing inventory with remaining blocks beside a map of the current layer">
  <img src="gallery/Riverbend/Media/11-automatic-layers.jpg" width="49%" alt="The blueprint at 71 percent, guiding the next roof layer">
</p>
<p align="center"><em>Pin the watermill, build a layer, check materials and follow the guide up to the roof. The finished 767-block build is shown at the top of this page.</em></p>

## In-game browser

Press `C` (rebindable) or run `/capture gui`. Browse the world and shared library as a grid of isometric thumbnails, or click **List** for compact rows. Both views support search. Only visible cards request images, drawn from the blocks' map colours on the server's catalog worker.

### Change materials

1. Select a build and click **Palette**. Choose a block on the left, such as **Spruce Planks**.
2. Search by name or registry ID on the right and choose **Birch Planks**.
3. Click **All wood** to include matching vanilla spruce pieces such as logs, stairs, fences and slabs. Stairs keep their shape, facing and half. Right-click a source to clear its change.
4. Click **Apply**, then choose **Place** or **Blueprint** to see the result.

Up to 64 swaps apply together to the current selection; choosing another build or closing the browser drops the edits. This requires a full block preview. Blocks must have matching state properties; air and containers are excluded. The original `.nbt` is untouched.

### Library actions

- **Import .nbt** opens the system file dialog; you can also drop `.nbt` files onto the game window. The file is uploaded to the server in chunks, validated there, and written to both the world datapack and the shared library under a free id (`castle.nbt` → `buildcapture:castle`, or `buildcapture:castle_2` if taken). Only operators can import.
- **Delete** removes the entry from both places, keeping a backup, and asks for a second click first.
- **Include air / Skip air / Air only** sets the initial [placement mode](#safer-placement). You can change it with `J` during the preview.
- **Undo (N)** restores the blocks and block inventories of the newest retained placement. Repeat to undo older edits. It is independent of **Undo file**, which reverts your last save, import, delete or version restore.
- **History** lets you pick a timestamp from the World or Library tab and press **Restore**. The current version is backed up before replacement.
- **Open library folder** opens `buildcapture_structures` in the file manager (only meaningful when the server runs on your own machine).

Uploading is capped by `capture.importMaxMb`. The server validates library changes and placements. Pinned blueprint snapshots stay on the client.

## Preview and placement

**Place** starts a placement preview instead of dropping the build at once. The structure is drawn as translucent block models inside a green footprint box. A red box means the preview is outside the build height or the paste origin is more than 256 blocks from you. You can adjust it and try again. Structures over 150,000 blocks fall back to the box alone.

**Checking terrain.** The server inspects loaded chunks after you stop moving the preview. The panel flags incomplete counts when chunks are missing. It draws up to 256 outlines per color; the counts cover all checked cells. The survey includes template air, rotations, mirrors and material changes. It counts direct block edits, not entities or later physics such as flowing water. The server checks the actual destination again during placement.

**Reading a grid.** The dimensions at the top describe one copy. `3 -X × 2 +Z` means three copies to the west and two to the south, including the amber first copy. The grid directions stay in world space when you rotate the template. The spacing follows its rotated size, including any empty border. Grids and repeat apply to **Place** only.

**Undo limit.** If the edit exceeds the server's limit, normal confirmation stops. Hold `Shift` and right-click to place without undo, or add `noundo` to the command. A successful over-limit paste clears the entire placement history. If the edit grows past the limit after the survey, the server stops before writing any blocks. Rejected and unchanged pastes keep existing history. Older retained edits are evicted as needed to fit a successful undoable paste within the shared budget.

**Snapping.** Aim at the top, side or underside of a block and press `G`. The first copy sits flush against the face. The panel now shows the amber cell's coordinates instead of the minimum corner. `H` changes which part of that copy touches the cell. For even lengths, the center uses the lower of the two middle coordinates. Moving the grid moves the contact point with it. `Home` clears the snap, grid and repeat direction and restores the starting position relative to you, keeping rotation, mirror, palette and air settings.

Scroll to move it five blocks, press `M` to mirror it or `R` to rotate it, use the arrow keys to move one block, and `Page Up` / `Page Down` to adjust height. Hold `Left Alt` while scrolling to rotate, or `V` while scrolling to change height. Right-click (or Enter) places it; middle-click or Escape cancels — nothing is written until you confirm.

<p align="center">
  <img src="gallery/Riverbend/Media/06-preview-a-bridge.jpg" width="49%" alt="A translucent bridge preview with a green outline lined up across the river">
  <img src="gallery/Riverbend/Media/07-place-the-bridge.jpg" width="49%" alt="The bridge placed in the same view, joining both banks">
</p>
<p align="center"><em>Previewing a saved bridge on both banks, then confirming the placement in the same spot.</em></p>

## Shared library, backups and undo

Every capture is mirrored into a library outside the world (`buildcapture_structures/` in the game directory by default). The library is laid out like a datapack, is shared by every world, and can be copied into `datapacks` or a mod jar as-is.

- `/capture list` marks library-only entries with `*`.
- `/capture place` falls back to the library when the world copy is missing.
- Set `capture.libraryDir` to an absolute path to move it, or to an empty string to disable it.

Before a capture overwrites an existing structure, the old file is copied to `<world>/buildcapture_backups/<world|library>/<namespace>/<path>/`; the newest 20 backups per structure and source are kept. `/capture history castle/tower` lists version tokens starting with `w` (world) or `l` (library). Choose one even if the capture has since been deleted. Version timestamps use the server's clock.

`/capture undo` checks both files and their backups before making changes. It stops if a copy has changed, a required backup is gone or the undo record predates 1.1.9. Use **History** to deliberately select an older version.

`/capture unplace` is separate: it retains up to `capture.undoMaxEdits` placements per connected player until logout or server shutdown, sharing `capture.undoMaxBlocks` across all steps. Oldest edits are evicted first. Return to the dimension of the newest step and load its area to undo it. If a replaced block or its inventory has since changed, the whole undo stops without consuming that step. Skipped air is not part of this check. `/capture unplace clear` forgets history without changing the world. Loaded entities spawned by the placement are removed; unloaded entities and physics outside the template, such as flowing water, are not rolled back. There is no redo.

<p align="center">
  <img src="gallery/Riverbend/Media/05-version-history.jpg" width="72%" alt="The History screen listing World backups for the watermill">
</p>
<p align="center"><em>Version history: choose a World or Library backup and restore it without losing the current copy.</em></p>

## Configuration

`config/buildcapture-common.toml`:

| Option | Default | Meaning |
| --- | --- | --- |
| `capture.libraryDir` | `buildcapture_structures` | Shared library folder; an empty string disables it. |
| `capture.clearAfterSave` | `true` | Drop the selection after a successful save. |
| `capture.importMaxMb` | 16 | Largest `.nbt` file the browser accepts (1–64 MB). |
| `capture.previewMaxBlocks` | 150 000 | Largest build drawn block by block in the preview (1 000–150 000); bigger builds show only the box. |
| `capture.undoMaxBlocks` | 150 000 | Total changed blocks across each player's placement undo history (1–1 000 000). A larger single paste needs explicit confirmation and clears that history. |
| `capture.undoMaxEdits` | 10 | Maximum placement undo steps per connected player (1–32), also limited by the shared block budget. |
| `capture.previewTranslucent` | `true` | Draw the ghost as translucent models; `false` makes it solid. The geometry is cached either way. |

There is no per-side cap on the selection: the box is limited only by the build height.

## Multiplayer and permissions

Commands and the structure browser require operator permission level 2. The server sends the blocks for a preview when you select a build and checks permissions again before placement.

The server remembers each player's selection corners across logins and clears them on a dimension change. A pinned blueprint is separate: the client keeps it for that dimension and reopens it when you return.

## Building from source

```
gradlew.bat build
```

The jar is written to `build/libs/buildcapture-<version>.jar`. The build targets Java 8; set `JAVA_HOME` to a JDK 17 for Gradle itself (a JDK 8 is detected automatically). If yours is not, put `org.gradle.java.installations.paths=<jdk8>,<jdk17>` in `~/.gradle/gradle.properties` instead of editing the project's file.

Checks:

```
gradlew.bat test                       # unit tests for the Minecraft-free core
gradlew.bat runServer -PserverChecks    # automatic two-player Forge integration suite
gradlew.bat runClient -PclientChecks --project-cache-dir build/client-checks/gradle-cache
# The client check requires a desktop/OpenGL; the separate cache avoids stale-output cleanup between test variants.
```

The pure rules live in the `core` package with no Minecraft imports. CI also runs the server checks before uploading a jar. They start a localhost-only Forge server in `build/server-checks/run`, exercise commands, files, history and world edits with two simulated players, and stop automatically. The test subscriber is excluded from the release jar.

Client checks create a fresh disposable world under `build/client-checks/run`, click through English and Russian screens, exercise network rename and multiple undo steps, reconnect, save screenshots there and stop automatically. Test sources compile into separate build directories and are excluded from ordinary release builds. Verification coverage and open follow-up checks are tracked in [RELEASE-PLAN-1.4.0.md](RELEASE-PLAN-1.4.0.md).

Dedicated release checks use `releaseLaunches -PreleaseChecks` and the Python drivers
in `scripts/release-network.py` and `scripts/release-upgrade.py`. They require a
desktop/OpenGL, a Java 8 executable and archived legacy fixtures; see the release notes.
Only isolated copies under `build/release-checks/` are opened or modified.

## License

Released under the **MIT License** — see [LICENSE.txt](LICENSE.txt) and [CREDITS.txt](CREDITS.txt). Author: Tunwell1. Minecraft is not affiliated with and does not endorse this mod.

The code, documentation and text were produced in an AI-assisted workflow, then reviewed and play-tested by the author.
