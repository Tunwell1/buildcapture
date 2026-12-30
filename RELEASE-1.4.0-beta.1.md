**Minecraft 1.16.5 · Forge 36.2.42+ · Client and server · Beta pre-release**

Prepared release notes; this file is not a publication record. Back up worlds
and structure files before testing. The stable-release gates are tracked in
[RELEASE-PLAN-1.4.0.md](RELEASE-PLAN-1.4.0.md).

## Organize the library

- Select a build and use **☆ / ★** to favorite it. **All builds / ★ Only**
  combines with search and the current folder.
- **Folders…** browses namespaces and recursive folders. Use **Rename / move**
  or `/capture rename bridge castle/bridge` to organize a build by its path.
- Cycle name A–Z / Z–A, newest / oldest and largest file. Choices and favorites
  persist locally per player, shared between local worlds and separated by
  multiplayer address. Templates carry no browser metadata.

Rename backs up both existing copies before moving either, never overwrites
an occupied destination, and preserves different world/library copies exactly.
Earlier moves roll back if a later operation fails; backups remain under the
old name. To move back, rename in reverse. File undo does not undo rename.
Other worlds' datapacks and existing blueprint snapshots are not modified.
Connected modded operators receive rename notifications; offline favorites
do not migrate automatically.

## Undo more than one placement

**Undo (N)** or repeated `/capture unplace` steps back newest first. A tiled
paste remains one step; each repeat confirmation creates another. Default
limits are **10 edits sharing 150,000 changed blocks per player**, rather than
multiplying the old memory budget by ten. Configure `capture.undoMaxEdits`
(1–32) and `capture.undoMaxBlocks` to adjust retention.

Oldest edits are evicted first. Conflicts, wrong dimensions, unloaded areas and
rejected/unchanged pastes do not consume history. Successful explicitly allowed
over-limit pastes clear it. `/capture unplace clear` forgets the history without
changing terrain. History ends at logout/server stop; there is no redo. File
undo remains an independent single step.

## Reliability and limits

- Managed child paths cannot redirect operations through symlinks or outside
  the configured root through Windows junctions. A deliberately configured
  linked root is still supported.
- Refreshes during a catalog scan request a new snapshot instead of losing the
  update. Replies recheck the connected player and operator permission. Old
  server reservations are cleared on shutdown, including queued scans during
  a singleplayer world change.
- Catalog packets are bounded to 4096 visible structures; larger catalogs show
  a warning. Commands still accept other ids. Up to 4096 local favorites persist.
- Reusable isolated client checks now accompany the unit and Forge server suites.

## Updating

Network protocol **13**: update the server and every modded client together.
Alpha.5 and earlier modded peers are incompatible. Players without the client
mod can still join. Structure `.nbt`, version backups and pinned blueprint
formats are unchanged.

All alpha tools remain included: snap and mirrors, paste-impact outlines,
protected containers, air modes, repeat/grids, palettes and live blueprint
supplies with stack packing and per-layer shortages.

## CurseForge changelog

Build Capture 1.4.0-beta.1 is a beta pre-release for Minecraft 1.16.5 and Forge
36.2.42+. Back up worlds and structures. Protocol 13 requires updating the
server and all modded clients together.

- Local favorites, recursive folders and persistent name/date/size sorting.
- Rename/move in the browser or /capture rename <old> <new>. Both existing
  copies retain their original NBT bytes. Backups remain under the old name;
  occupied destinations are refused and partial moves are rolled back.
- Multi-step placement undo: 10 edits by default within one shared 150,000-block
  budget per player. Grids remain one step; repeated pastes are separate steps.
- /capture unplace clear forgets history without editing terrain. Conflicts,
  invalid/empty pastes and dimension/load mismatches preserve the history.
- Hardened managed paths, bounded catalog packets and refreshed scan replies.
- Existing placement, palette, blueprint and supply-list tools remain included.

## Verification and artifact

Verified locally on Windows on 2026-12-30:

- Normal build: **45 unit tests passed, 0 failed, 1 skipped**. The symlink test
  needs privileges unavailable on this machine; the Windows junction test passed.
- Isolated Forge server: **161 checks passed, 0 failed**, including locked-file
  rollback, disabled/aliased libraries, byte-identical copies and bounded undo.
- Real Minecraft client: **PASS**, including network rename, two placement undo
  steps, preference persistence, English/Russian, narrow layout and reconnect
  while an old world's catalog request remained deliberately queued.
- Reviewed four English screenshots and all 281 translation keys/placeholders.
- JAR: version `1.4.0-beta.1`, protocol `13`, Java 8 bytecode (major 52), no
  server/client probe or JUnit classes.

Commands (Gradle uses JDK 17; the game/checks use the detected JDK 8):

```text
gradlew.bat build --no-daemon
gradlew.bat runServer -PserverChecks --no-daemon --project-cache-dir build/server-checks/gradle-cache
gradlew.bat runClient -PclientChecks --no-daemon --project-cache-dir build/client-checks/gradle-cache
```

| File | Bytes | SHA-256 |
| --- | --- | --- |
| `buildcapture-1.4.0-beta.1+mc1.16.5+forge.jar` | 349854 | `b5a1180644294e6d818f862bb4906964b879892abfed0535c64ecc959f95fb16` |

No stable release, remote CI run or public beta publication is implied by this
local verification. Real multi-client, upgrade, stress and independent beta
play-test gates remain open in the release plan.
