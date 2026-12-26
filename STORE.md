# Build Capture - store copy (1.3.0)

Ready-to-paste text for CurseForge. Keep it in sync with the released jar.

## Metadata

| Field | Value |
| --- | --- |
| Name | Build Capture |
| Version | 1.3.0 |
| Minecraft | 1.16.5 |
| Loader | Forge 36.2.42 or newer (1.16.x) |
| License | MIT |
| Environment | Client and server |
| CurseForge categories | Server Utility, Utility & QoL |
| File | `buildcapture-1.3.0+mc1.16.5+forge.jar` |
| Mod id | `buildcapture` |

Short summary (CurseForge "Summary", under 256 characters):

> Save Minecraft builds as vanilla .nbt structures, preview and place them across worlds, or rebuild them by hand with live blueprints. Includes interactive selection, a shared library, version history and undo.

---

## Description

### Turn a build into a datapack structure

Build Capture saves any part of your world as a normal Minecraft structure
template. Select two corners, run `/capture save castle/tower`, and the build is
written to `world/datapacks/buildcapture_captures/`. Use it immediately with
`/capture place`, or run `/capture reload` to make it available to structure
blocks and vanilla commands. The output is vanilla NBT with entities and jigsaw
blocks preserved, so the mod is not needed to *use* a capture.

It is a small, focused tool: no schematic format, no external editor, no
dependency on WorldEdit.

### Live blueprints

Want to rebuild a creative design in survival? Press `C`, pick the capture and
choose **Blueprint**. Rotate and position the ghost, then right-click to pin it.
You place the blocks yourself. The guide works through one layer at a time and
returns to an earlier layer if a finished block breaks.

- **Cyan** marks missing blocks, **red** marks the wrong material and **amber**
  flags placement mistakes such as a sideways log. A white outline and coordinates
  point to the next block. Correct blocks disappear from the guide.
- Press `B` for a map of the current layer and a list of remaining blocks next
  to your inventory counts. Use `Page Up` / `Page Down` to switch layers and
  `Home` to resume automatic mode.
- The guide needs the client mod, operator access and a full block preview.
  It only counts loaded chunks towards progress. Your pinned build, materials
  and layer mode reopen when you return to the world and dimension.

### Quick start

1. Install the mod on a Forge 1.16.5 server (and on your client if you want the
   visible box and mouse editing).
2. Aim at a block and run `/capture pos1`. Aim at the opposite corner and run
   `/capture pos2`.
3. Run `/capture save mybase/tower`. The name is free-form: a namespace is added
   automatically, and `castle/tower` keeps its folder.
4. Press `C` (rebindable) or run `/capture gui` to open the browser, pick the
   capture and press Place to preview it in the world; right-click confirms.
   `/capture reload` makes the datapack available to structure blocks.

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
shows the size, the coordinates, the gestures and the last step. The box behaves
like an object:

- drag it with the left mouse button: it slides on the ground plane under the
  cursor and keeps its height;
- `V`+wheel moves it up or down (rebindable, like every wheel modifier);
- the arrow keys nudge it one block, `Page Up` / `Page Down` move it vertically;
- `Shift` gives five-block steps.

Resizing needs a face: scroll over it to push that side in or out, or `Shift`+
drag the face for a freehand resize. The face under the crosshair is highlighted,
through terrain if necessary.

When you look at a face almost straight on, the crosshair cannot express depth,
so the face is pushed or pulled by moving the mouse up and down while dragging.
Every step is sent to the server, which clamps it to the build height, so the
selection cannot end up invalid or outside the world.

The selection is dropped after a successful save, so the box does not stay on
screen. Set `capture.clearAfterSave` to `false` to keep it for saving the same
area under several names.

### In-game browser

Press `C` or run `/capture gui`. The screen lists every capture from the world
datapack and the shared library with its dimensions and file size, has a search
box, and marks world-only, library-only and mirrored entries with a coloured dot.
Switch between isometric thumbnails and a compact list. Choose **Palette** to
swap compatible materials before placing or building by hand. Changing oak
stairs to spruce keeps their orientation and leaves the original file intact.

**Place** does not drop the build immediately: the structure is shown as
translucent block models inside a green footprint box at the target spot (red
when it does not fit the build height), and only the nearest surface is drawn,
so you can still see the world behind it. Structures over 150,000 blocks fall
back to the box alone. A plain scroll moves it five blocks, `Alt`+scroll turns it
a quarter turn, `V`+scroll changes the height and the arrow keys move it a
block. Right-click (or Enter) places it; middle-click or Escape cancels. Nothing
is written until you confirm, and the server re-checks the id, distance and
build height.

Choose **Skip air** to leave existing terrain in the gaps. **Undo placement**
restores your last placement, including block inventories, provided nobody has
changed the affected blocks since. This works in the same dimension until logout.

**Import .nbt** opens the system file dialog. You can also drop one or more
`.nbt` files onto the game window. The client uploads the file to the server in
chunks (the serverbound packet limit is 32 KiB), the server validates it as a
structure and writes it to both the world datapack and the shared library under
a free id: `castle.nbt` becomes `buildcapture:castle`, or `buildcapture:castle_2`
if that name is taken. Files saved by a newer Minecraft are accepted with a
DataVersion warning. Only operators can import.

**Delete** removes the entry from both places, keeping a backup, and asks for a
second click first. **Undo file** reverts your last file operation — a save goes back to
the version it replaced, an import is removed, a delete is restored — and is
disabled when there is nothing to revert. **Open library folder** opens
`buildcapture_structures` in the file manager — only meaningful when the server
runs on your own machine.

### Library, backups and undo

Every capture is written twice: into the world datapack, and into a shared
library in the game directory (`buildcapture_structures/` by default, config
`capture.libraryDir`). The library is a valid datapack too and is visible from
every world, which makes it a practical place to keep a personal kit of parts.
`/capture list` marks library-only entries with `*`, and `/capture place` falls
back to the library when the world copy does not exist.

Open **History** to restore a timestamped version. Up to 20 previous versions
per source are kept under `world/buildcapture_backups/`. Use `/capture history
castle/tower` to recover a deleted capture. `/capture undo` checks both current
copies and their backups before reverting your last file operation.

### Commands

`/capture` requires permission level 2 (operator).

| Command | Description |
| --- | --- |
| `/capture pos1` / `pos2` | Set a corner to the targeted block (up to 16 blocks away). |
| `/capture expand <dir> [n]` | Grow the box on one side. |
| `/capture shrink <dir> [n]` | Shrink it from one side. |
| `/capture move <dir> [n]` | Move the whole box without changing its size. |
| `/capture save <name>` | Save the box as a datapack structure. |
| `/capture place <name> [90\|180\|270] [noair]` | Place a structure. Add `noair` to skip air. |
| `/capture unplace` | Undo your last placement. |
| `/capture history <name>` | List available backups. Click a version to fill in a restore command. |
| `/capture restore <name> <version>` | Restore a backup to the world and configured library. |
| `/capture info <name>` | Show a structure's size, file size and the copies in the world and the library. |
| `/capture gui` | Open the structure browser (same as the `C` key). |
| `/capture list` | List captures from the world and the library. |
| `/capture undo` | Revert your last save, import, delete or version restore. |
| `/capture status` | Show both corners, the box size and the library folder. |
| `/capture clear` | Drop the selection. |
| `/capture reload` | Rescan and enable the capture datapack. |

### Keys

Everything is rebindable under Controls, category "Build Capture". The corner
and save keys run the same server code as the commands, so the chat window is
not needed for the normal flow.

| Key | Action |
| --- | --- |
| `[` / `]` | Set corner 1 / 2 at the targeted block. |
| `Enter` | Save the selection; the name dialog is pre-filled with a timestamp. Places the preview while one is active. |
| `C` | Open the structure browser. |
| `B` / `Home` | Open the blueprint checklist / resume automatic layers. |
| `Left Alt` (hold) | Edit the selection: move with the wheel, resize by dragging a face. Turns the placement preview with the wheel. |
| `R` | Turn the placement preview. |
| Arrows / `Page Up` / `Page Down` | Move the preview one block. |
| `V` (hold) + wheel | Change the preview's height. |

Every one of these can be rebound, including key combinations (for example
`Ctrl+R`): Forge records the modifier held when the new key is pressed. The
scroll wheel itself cannot be bound by Minecraft, so the preview uses the edit
key and the height key to decide what a scroll means; a plain scroll moves the
build five blocks.

### Configuration

| Option | Default | Meaning |
| --- | --- | --- |
| `capture.libraryDir` | `buildcapture_structures` | Shared library folder; empty string disables it. |
| `capture.clearAfterSave` | `true` | Drop the selection after a successful save. |
| `capture.importMaxMb` | 16 | Largest `.nbt` file the browser accepts (1–64 MB). |
| `capture.previewMaxBlocks` | `150000` | Largest preview drawn block by block (1000–150000). |
| `capture.undoMaxBlocks` | `150000` | Changed blocks remembered per player for placement undo. |
| `capture.previewTranslucent` | `true` | Draw the preview as translucent block models; off is solid. |

### Multiplayer and permissions

The selection lives on the server, per player, and survives relogging. The
commands work with only the server mod installed; the client mod adds the
outline, the face highlight, mouse editing, the browser and the placement
preview. The ghost block list is sent by the server when the preview starts, so
it also works on multiplayer servers. Imports are uploaded to the server and
checked there, so they work on multiplayer servers — the client never writes
files directly. Players without the mod can join a server that has it and play
normally — they just do not see the box or the browser.

### Compatibility and limits

- Minecraft 1.16.5, Forge 36.2.42+.
- A 1.20.1 version is not available yet.
- The box is limited only by the build height; there is no per-side cap.
- Imported files are capped by `capture.importMaxMb`; there is no per-side cap.
  The preview only ghosts structures up to 1024 blocks per axis or 150000
  blocks; larger ones still place, with just the footprint box shown.
- A capture containing a structure block is refused, to avoid recursive
  structure placement.
- Network protocol 9: update both sides if the client also runs Build Capture.
  File undo records from 1.1.8 or earlier cannot be verified; use History instead.

### License

MIT. Minecraft is not affiliated with and does not endorse this
mod.

---

## Screenshots

The gallery follows one build from selection to completion: a watermill and bridge in a river valley. All 12 images are 1920×1080 JPEGs in `gallery/Riverbend/Media/`, with a contact sheet at `gallery/Riverbend/Preview.jpg` and captions in `gallery/Riverbend/Captions.txt`.

1. `01-select-a-build.jpg` — a watermill selected with a translucent blue capture box.
2. `02-resize-the-box.jpg` — Left Alt held, resizing the box; the corner panel shows dimensions, coordinates and the last edit.
3. `03-save-a-structure.jpg` — naming the selection `watermill` in the save dialog.
4. `04-structure-library.jpg` — the in-game browser listing saved structures, with the watermill selected and Skip air enabled.
5. `05-version-history.jpg` — History listing five World backups for the watermill.
6. `06-preview-a-bridge.jpg` — translucent bridge preview with a green outline, lined up across the river.
7. `07-place-the-bridge.jpg` — the same view after confirming placement.
8. `08-pin-a-blueprint.jpg` — the full watermill blueprint positioned before pinning.
9. `09-live-blueprint.jpg` — live blueprint at 36% with missing blocks in cyan, a wrong block in red and a sideways log in amber.
10. `10-materials-and-map.jpg` — block checklist comparing carried and needed blocks, beside a north-up map of the current layer.
11. `11-automatic-layers.jpg` — the guide at 71%, showing the next roof layer automatically.
12. `12-blueprint-complete.jpg` — the completed watermill at sunset: 767/767 blocks matched and the guide cleared.
