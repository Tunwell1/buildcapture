## Save and reuse Minecraft builds across worlds

**Build Capture** is a Minecraft Forge mod that lets you select a build, save it as a vanilla `.nbt` structure and keep it in a library shared across your worlds. Everything happens in-game, from adjusting the selection to previewing a copy. No WorldEdit or external editor required.

Save a watermill once, preview a bridge on both banks before placing it, or rebuild the mill by hand with a live blueprint. Browse thumbnails, organize your library, try different materials and plan what to bring before you start building.

The screenshots below follow the process from selecting the first box to finishing the 767-block watermill, with examples of the library, placement tools and supply lists along the way.

![A watermill selected with a translucent blue capture box](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/01-select-a-build.jpg)

_Selecting the watermill: the translucent box and blue outline show exactly which blocks will be saved._

## Getting started

Install **Forge 36.2.42+ for Minecraft 1.16.5**, use **Java 8**, and put the mod JAR in your `mods` folder. Enable cheats in singleplayer or use an account with operator permission level 2 on a server. Commands, the browser and blueprints all require that permission.

1. Aim at one corner of your build and press `[` or run `/capture pos1`.
2. Aim at the opposite corner and press `]` or run `/capture pos2`.
3. Press **Enter** to name the build, or run `/capture save castle/tower`.
4. Press **C** to find it in the browser. Optionally open **Palette** to change materials, then choose **Blueprint** to build by hand or **Place** to paste a copy.

For multiplayer, install the mod on the server and on clients that want the visual tools. Players without the client mod can still join and use authorized text commands.

## Adjust the selection

Hold **Left Alt** to see the dimensions and corner coordinates. Drag the box to move it along the ground, scroll over a face to resize it, or hold **Shift** and drag a face. The arrow keys move the box one block at a time. Use **Page Up / Page Down** or **V + wheel** to change height. Hold **Shift** for five-block steps where applicable.

Prefer commands? Run `/capture expand up 3` to include three more blocks above the selection without picking the corners again. You can rebind the keys under **Controls → Build Capture**.

![Resizing the east face of the capture box with Left Alt held and the corner panel visible](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/02-resize-the-box.jpg)

_Resizing the east face: the corner panel shows the dimensions, coordinates and the last edit._

## Save and browse the shared library

Press **Enter** to name the selection, or run `/capture save watermill`. The build is written to the world datapack and, by default, to a shared library that is available in every world on that installation.

![The Save selection dialog naming the watermill](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/03-save-a-structure.jpg)

_Naming the watermill in the save dialog. A timestamp is pre-filled, so Enter saves it immediately._

Press **C** or run `/capture gui` to browse saved builds as isometric thumbnails or compact list rows. Search by name, check dimensions and file sizes, and see which copies are in the current world or the shared library.

- **World datapack:** captures go into `world/datapacks/buildcapture_captures/`. Run `/capture reload` to make them available to vanilla structure blocks.
- **Shared library:** a second copy goes into `buildcapture_structures/` by default. Open another world on the same installation to reuse the build. The library itself is a datapack you can copy to another installation.
- **Import .nbt:** choose a file in the browser or drag one or more `.nbt` files onto the game window. The server validates each structure and picks an unused name so an import cannot overwrite an existing build.
- **Delete:** remove the current world and library copies after a second confirmation, keeping a backup.

![The Build Capture browser listing saved structures, with the watermill selected and Skip air enabled](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/04-structure-library.jpg)

_The shared library in-game: saved structures, their sizes and the actions available for the selected build._

### Favorites, folders and sorting

Keep a large collection manageable without leaving the game:

- Click **☆ / ★** on a selected build to add or remove a favorite. Switch between **All builds** and **★ Only**.
- Open **Folders…** to choose a namespace or folder, including its subfolders.
- Sort by **Name A–Z**, **Name Z–A**, **Newest first**, **Oldest first** or **Largest file**.
- Combine search, favorites and folder filters in either thumbnail or list view. Browser choices and favorites are remembered locally per player; singleplayer worlds share them, while multiplayer server addresses have separate choices.

![Two starred builds filtered in the thumbnail library and sorted by reverse name](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/20-library-favorites.png)

_Find a favorite quickly, narrow the list to a folder, or sort a collection without changing the saved structures._

### Rename and move builds

Choose **Rename / move**, or run `/capture rename bridge castle/bridge`, to change a build's name or move it into a folder. Both current copies are moved without changing their NBT contents, and an occupied destination is refused.

The old copies are backed up under the old name before moving. Other worlds' datapacks and existing pinned blueprints are not changed. **Undo file** does not undo a rename; rename in reverse to move a build back.

![Moving a bridge into a new folder without overwriting an existing name](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/21-rename-structure.png)

_Organize builds by their paths while keeping the saved NBT data intact._

## Try different materials

Select a build and open **Palette** before placing it or pinning a blueprint. Choose a source such as **Spruce Planks**, search for a compatible replacement and click **Apply**. **All wood** includes matching vanilla logs, planks, stairs, slabs and other wood pieces present in the capture, keeping compatible block-state properties such as facing, stair shape and half.

Up to 64 material swaps can apply together. Right-click a source to clear its change. Air and containers are excluded, and the original `.nbt` file is never rewritten. A pinned blueprint keeps the material choices you confirmed with it.

![The watermill palette with spruce pieces swapped for birch](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/11-material-palette.png)

_Try a birch version of the watermill without editing the saved structure._

## Preview and place a copy

Choose **Place** to see a translucent copy in the world. The footprint outline turns red if the build would extend beyond the height limit or its origin is too far away. Nothing changes until you confirm.

- **Move:** scroll for five-block steps, use the arrows for single blocks, or use **Page Up / Page Down** to adjust height.
- **Rotate:** press **R** or hold **Left Alt** and scroll to turn the preview a quarter turn.
- **Mirror:** press **M** to cycle through X mirror, Z mirror and off. Mirroring applies before rotation and works with material swaps.
- **Confirm:** right-click or press **Enter**. To cancel, middle-click or press **Esc**.

![A translucent bridge preview with a green outline lined up across the river](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/06-preview-a-bridge.jpg)

_A saved bridge previewed across the river: the green outline shows where it will sit on both banks._

![The bridge placed in the same view, joining both banks](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/07-place-the-bridge.jpg)

_The same view after confirming the placement. Placement undo can restore the replaced blocks and inventories if the site has not changed since._

### Snap to a block face

Aim at the top, side or underside of a block up to 64 blocks away and press **G**. The build snaps flush against that face. **H** cycles between the center and distinct corner anchors, and **R** rotates around the marked contact point. Snapping and mirroring work for both placements and blueprints.

Press **Home** during a preview to return to one copy in front of you and clear snap, grid and repeat settings, while keeping rotation, mirror, palette and air settings.

![Stone bridge preview snapped to the riverbank with an amber corner anchor](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/12-snap-bridge.jpg)

_Snap the bridge against the riverbank, then choose the contact point before confirming._

### See what a paste will change

Pause over a spot to let the server survey loaded chunks. The preview reports additions, replacements, protected blocks and skipped cells. **Red outlines** mark existing blocks that would change or disappear. **Purple outlines** mark protected block entities such as chests, barrels and furnaces. Missing chunks are reported as unchecked, not assumed empty.

Press **J** to compare placement modes:

| Mode | Template air | Occupied destination |
| --- | --- | --- |
| **Include air** | Clears gaps | Replaces ordinary blocks |
| **Skip air** (`noair`) | Ignored | Replaces ordinary blocks under the build |
| **Air only** (`aironly`) | Ignored | Keeps every occupied cell, including water and plants |

For example, `/capture place castle/tower 90 noair` rotates the tower and preserves the ground in its empty corners. Use `aironly` to fill empty space without replacing existing terrain; this mode also skips template entities.

All modes protect existing block entities by default. Only the command can opt into replacing them with `replacecontainers`, which cannot be combined with `aironly`. The server rechecks the destination when you confirm.

![Red replacement outlines and purple protected storage under a bridge preview](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/14-paste-impact.jpg)

_Inspect the terrain before pasting: red marks replacements and purple marks storage that will be left alone._

## Repeat sections and tile rows, walls or floors

Reuse a short garden wall or a patterned floor tile without lining up every copy by hand:

1. Start **Place**, position the first copy and press **U** to edit the grid.
2. Use the arrow keys to extend a row or floor, and **Page Up / Page Down** to add a vertical direction. The opposite direction shortens it. The amber outline marks the first copy.
3. Press **U** again to move the whole grid instead of resizing it, check the combined paste survey, then confirm once.

A grid is one paste and one placement-undo step. It can extend along up to two world axes, with a maximum of **64 copies** and **262,144 template cells**, including air. Every copy must fit within the build height and start within 256 blocks of you.

![Six copies of a patterned floor tile in a three-by-two grid, with 54 blocks to add](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/17-tiled-courtyard.jpg)

_Cover a courtyard with six copies of one tile, then undo the whole group as a single edit._

For the next adjacent copy, look along an axis and press **Y** to move by one full footprint, including rotation and any grid. Press **K** to lock a repeat direction: after each successful paste, the preview advances and waits for a **fresh confirmation**. Look around freely without changing that direction. Press **K** again to disable repeat or **Esc** to finish.

From chat, use counts such as `/capture place garden_wall west=4 up=2 mirrorx noair`. Counts include the first copy. Grids and repeat apply to **Place**, not blueprints; each repeat confirmation is a separate undo step.

## Build by hand with a live blueprint

Choose **Blueprint** in the browser. Position, rotate, mirror or snap the preview, then right-click or press **Enter** to pin the guide. Pinning places no blocks and uses no items. You gather the materials and build one layer at a time.

![The full watermill blueprint positioned in the world before pinning](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/08-pin-a-blueprint.jpg)

_Positioning the watermill blueprint before pinning it to the chosen spot._

**Cyan** marks missing blocks. **Red** means the wrong block. **Amber** flags a placement mistake, such as a log lying on its side or stairs facing the wrong way. The white outline points to your next unfinished block. Correct blocks disappear from the guide.

![Live blueprint at 36 percent with missing blocks in cyan, a wrong block in red and a sideways log in amber](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/09-live-blueprint.jpg)

_At 36%: cyan outlines show missing blocks, red marks a wrong block and amber marks a sideways log._

### Plan your next supply trip

Press **B** or open **My blueprint** to see a north-up map of the current layer and a live materials list:

- **Have** shows your inventory, **Need** shows the required items and **Bring** subtracts what you already carry once per item type.
- **Pack as** breaks shortages into stacks; **Slots** totals the space needed. Stack sizes are item-specific, including signs that stack to 16 and beds that stack to 1. Hover an item icon or name for the exact breakdown.
- Choose **All layers** or just the displayed layer. The list follows manual and automatic layer changes.
- Switch **Remaining** work to **Full design** quantities from scratch, or show **Shortages only**.

If the roof needs 95 stairs and you carry 24, **Bring** shows 71 and **Pack as** shows `1×64 + 7`: two slots for that shortage.

![Watermill supplies showing inventory, required items, shortages and stack packing](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/18-blueprint-supplies.jpg)

_Plan what to bring for the whole build instead of counting stacks by hand._

![Materials for layer six of the watermill, with the matching floor map and inventory shortages](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/19-layer-supplies.jpg)

_Pack for one layer at a time, with the matching floor map beside the supply list._

The map and progress bar count **block positions**; the supply list counts **items to place**, not crafting ingredients. Paired doors, beds and tall plants count once per pair, double slabs need two slabs, and a potted flower needs a pot plus a plant. A stair that only needs turning costs no extra stair. Blocks without a direct item are marked **No item** and excluded from item and slot totals.

**Remaining** uses checked chunks and warns about unchecked positions. **Full design** uses the saved blueprint, including material swaps, even when parts of the world are not loaded. Viewing the list never consumes inventory items.

### Resume where you left off

Finish a layer and the guide moves up automatically. Break a block below and it takes you back to the gap. Use **Page Up / Page Down** to pick a layer or **Home** to resume automatic mode.

![The blueprint at 71 percent, showing the next roof layer automatically](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/11-automatic-layers.jpg)

_At 71%: the guide has moved up to the roof layer and highlights the next block._

The pinned design remembers its position, rotation, mirror, material choices and layer mode when you return to that dimension, including after a restart. Progress is checked against the world again. Replacing or renaming the library file does not change a build already in progress. One guide is kept locally per player and dimension; **Remove blueprint** deletes it.

The guide compares non-air block types and placement properties, not container contents, entities or changing states such as redstone power. Unchecked chunks never count as complete.

When every block matches, the guide clears its outlines and reports 100%. The watermill in this gallery is 767 blocks in total.

![The completed watermill at sunset with the blueprint at 100% and 767 of 767 blocks matched](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/12-blueprint-complete.jpg)

_The finished watermill at sunset: 767/767 blocks matched and the guide cleared._

## Undo and version history

- **Undo (N)** shows the number of retained placement steps. Click it or repeat `/capture unplace` to undo newest first. By default, keep up to **10 edits** sharing one **150,000 changed-block budget per connected player**, not 150,000 per step. Oldest edits are evicted when needed. A grid is one step; each repeat confirmation is another.
- Placement undo restores direct block changes and block inventories. Return to the newest step's dimension and load its area. If the affected blocks or inventories have changed, the whole undo stops without consuming that step. Rejected or unchanged pastes keep existing history.
- Placement history ends at logout or server shutdown. `/capture unplace clear` forgets it without changing the world. There is no redo; later physics and unloaded entities are not fully rolled back.
- **Undo file** is separate: it reverts your last save, import, deletion or version restore, checking both current copies and their backups first. It does not undo rename/move.
- **History** keeps up to 20 backups per structure for each source. Pick a timestamp in the World or Library tab and choose **Restore**. To recover a deleted build, run `/capture history castle/tower` and click a version to fill in the restore command.

![The library showing two retained placement undo steps](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/screenshots/23-placement-history.png)

_Step back through retained placements without mixing them up with file-operation undo._

![The History screen listing World backups for the watermill](https://raw.githubusercontent.com/Tunwell1/buildcapture/master/gallery/Riverbend/Media/05-version-history.jpg)

_Version history: choose a World or Library backup and restore it without losing the current copy._

## Multiplayer

Install Build Capture on the server. Players can join without the mod and operators can use the text commands. Install the same version on your client for the selection overlay, mouse controls, browser, previews, palettes and blueprints. The server checks permissions, validates imports and placements, and keeps a separate selection for each player.

The shared library belongs to the server installation; it is not a cloud library shared between unrelated servers. Favorites and browser choices are client-local. Rename notifications migrate favorites for connected modded operators; offline favorites are not updated automatically. Pinned blueprints remain independent local snapshots.

When updating, back up worlds and structure files and update the server and modded clients together to avoid network-protocol mismatches.

## Command reference

All `/capture` commands require operator permission level 2. Use `north`, `south`, `east`, `west`, `up` or `down` for a direction. The default step is one block. Press **Tab** for command options and structure names.

| Command | Action |
| --- | --- |
| `/capture pos1` and `/capture pos2` | Set the two corners by looking at blocks up to 16 blocks away. |
| `/capture expand <direction> [blocks]` | Grow one side of the selection. |
| `/capture shrink <direction> [blocks]` | Move one face inward, keeping at least one block. |
| `/capture move <direction> [blocks]` | Move the entire selection. |
| `/capture status` | Show the corners, dimensions and library folder. |
| `/capture clear` | Clear the selection. |
| `/capture save <name>` | Save the selection as a structure. |
| `/capture gui` | Open the structure browser on a modded client. |
| `/capture list` | List world and library captures. |
| `/capture info <name>` | Show dimensions, file size and storage locations. |
| `/capture place <name> [options]` | Paste directly with optional rotation, mirroring, air mode, container replacement, undo-limit override or grid counts. |
| `/capture unplace` | Undo the newest retained placement; repeat for older steps. |
| `/capture unplace clear` | Forget placement history without changing terrain. |
| `/capture rename <old_name> <new_name>` | Rename or move current world and library copies without overwriting a destination. |
| `/capture undo` | Undo your last file operation, except rename/move. |
| `/capture history <name>` | List backups, including those of deleted captures. |
| `/capture restore <name> <version>` | Restore a backup from history. |
| `/capture reload` | Rescan and enable the capture datapack. |

Placement options include `90`, `180`, `270`, `mirrorx`, `mirrorz`, `noair`, `aironly`, `replacecontainers`, `noundo` and counts such as `east=4`. Use counts on one or two different world axes; each count includes the first copy and starts at 2.

```text
/capture place castle/tower 90 mirrorx noair
/capture place garden_wall west=4 up=2 mirrorx noair
/capture place courtyard_tile 90 west=3 south=2 aironly
```

## Configuration and limits

Settings are in `config/buildcapture-common.toml`. The selection has no per-side limit, but must fit within the world's build height. Structures containing a structure block cannot be captured.

| Option | Default | Purpose |
| --- | --- | --- |
| `capture.libraryDir` | `buildcapture_structures` | Shared library folder. An absolute path moves it; an empty string disables it. |
| `capture.clearAfterSave` | `true` | Clear the selection after a successful save. |
| `capture.importMaxMb` | 16 | Maximum import size in MB (1–64). |
| `capture.previewMaxBlocks` | 150,000 | Maximum size of a full block preview (1,000–150,000). |
| `capture.previewTranslucent` | `true` | Show a translucent preview instead of solid blocks. |
| `capture.undoMaxBlocks` | 150,000 | Total changed blocks retained across each player's placement history (1–1,000,000). |
| `capture.undoMaxEdits` | 10 | Maximum retained placement steps per connected player (1–32), also limited by the shared block budget. |

- Structures above the preview limit, longer than 1,024 blocks on any axis or containing more than 1,536 palette entries show a bounding box instead. Blueprints and palette editing require a full block preview.
- The browser lists at most 4,096 structures and warns if the catalog is larger. Commands can still use ids outside that list.
- A paste too large to fit within `capture.undoMaxBlocks` needs explicit confirmation: hold **Shift** and right-click, or add `noundo` to the command. A successful over-limit paste cannot be undone and clears the entire placement history. This override does not remove other placement checks.
- Large pastes run synchronously and can pause the server. A successful large paste is not a promise of uninterrupted tick rate.
- Saved captures use vanilla `.nbt` structure data. Load them with a vanilla structure block or include them in a datapack without installing Build Capture; the mod is required only for its own commands and visual tools. Previews, material swaps and mirroring do not rewrite the original structure file.

## Made with AI

This mod was built with the help of an AI assistant: the code, documentation and text were produced in an AI-assisted workflow, then reviewed and play-tested by the author.

## License

MIT. Minecraft is not affiliated with and does not endorse this mod.
