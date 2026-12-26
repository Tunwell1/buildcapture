**Minecraft 1.16.5 · Forge 36.2.42+ · Client & server**

## Build from a live blueprint

Bring a design from a creative world into survival and build it yourself. Press **C**, choose a capture, click **Blueprint** and right-click to pin the ghost. Pinning doesn't place a single block.

![A live blueprint in progress, showing a wrong block and a sideways log](https://raw.githubusercontent.com/Tunwell1/buildcapture/v1.2.0/screenshots/06-live-blueprint.png)

- **Cyan** outlines show missing blocks. **Red** means the wrong material. **Amber** flags a placement issue, like a log facing the wrong way. The white outline points to your next block.
- Finish a layer to move up automatically. Break a finished block and the guide returns to it. **Page Up / Page Down** switch layers manually; **Home** resumes automatic mode.
- Press **B** for a top-down layer map and a checklist comparing the blocks you still need with your inventory. Counts refer to block positions in loaded chunks, not crafting ingredients.

![Inventory checklist and a colour-coded map of the current layer](https://raw.githubusercontent.com/Tunwell1/buildcapture/v1.2.0/screenshots/07-blueprint-materials.png)

[Position the ghost](https://github.com/Tunwell1/buildcapture/blob/v1.2.0/screenshots/08-pin-blueprint.png) · [See the finished cabin](https://github.com/Tunwell1/buildcapture/blob/v1.2.0/screenshots/09-blueprint-complete.png)

## Also new since 1.1.8

- **Skip air** keeps terrain in the gaps of a pasted structure. Try `/capture place castle/tower 90 noair`.
- **Undo placement** (`/capture unplace`) restores the blocks and inventories replaced by your last paste in this session. It stops if those blocks have changed. The default limit is 150,000 changed blocks per player.
- **History** lets you restore up to 20 backups per source, including deleted captures via `/capture history <name>`. `/capture undo` also works after a version restore.
- File undo now checks both copies and their backups before changing anything. A missing backup or another player's save can no longer cause an accidental deletion. The browser shows the world copy's dimensions when the library differs.

## Updating

Network protocol **8**: update both the server and any clients running Build Capture when upgrading from 1.1.8. Clients without the mod can still join. Blueprints need the client mod, operator access and a full block preview. For older file undo records, use **History**.

`buildcapture-1.2.0+mc1.16.5+forge.jar` · 245,011 bytes

SHA-256: `4c6354d737cbf66b0acd2728f2801df5746da048927a4d6efaff2754335e15d6`
