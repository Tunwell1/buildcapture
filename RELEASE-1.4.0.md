# Build Capture 1.4.0

**Minecraft 1.16.5 · Forge 36.2.42+ · Java 8 · Stable**

Version 1.4.0 promotes the verified RC code without product-code changes or new
features. This is the stable build's release record, not evidence that a tag,
GitHub Release or CurseForge upload has already been published.

Back up worlds and structure files before upgrading.

## Highlights

- **Organize builds:** local favorites, recursive namespace/folder browsing,
  persistent name/date/file-size sorting and byte-preserving rename/move.
- **Undo several placements:** newest first, up to 10 edits by default within
  one shared 150000 changed-block budget per player. A grid remains one step.
- **Plan and place:** snap, mirror, palette swaps, paste-impact surveys,
  protected containers, air modes, repeat and 64-copy tiled grids.
- **Build by hand:** persistent live blueprints with material shortages,
  inventory comparison, per-layer lists and item-specific stack packing.

Rename backs up both current copies under the old id before moving them,
refuses occupied destinations and rolls back earlier moves on a later failure.
Other worlds' files and existing blueprint snapshots are not rewritten.

## Compatibility

- Protocol **13**, unchanged from beta.1 and RC.1. Update alpha.5 and earlier
  servers and all modded clients together. Clients without the mod may join
  and use commands when authorized by the server.
- Existing vanilla structure `.nbt`, backup and pinned-blueprint formats are
  unchanged. Original templates are not rewritten by previews or material swaps.
- Game runtime: Java 8; build tooling: JDK 17 plus a Java 8 toolchain.
- Minecraft 1.20.1 is not supported by this build.

## Verification

The RC baseline passed 45 unit tests (one Windows symlink test skipped), 161
Forge server checks, the real GUI workflow, a dedicated server with two real
clients, actual protocol-12 rejection, an authorized mod-free session, and
upgrades from worlds opened with actual 1.3.0 and alpha.5 mod classes.
See [RC verification and stress measurements](RELEASE-1.4.0-rc.1.md).

The RC baseline's exact commit `8e62bbed8693fd2d4ec469f41c41dc02fdc0ad05`
also passed [Linux build/tests and Forge server CI](https://github.com/Tunwell1/buildcapture/actions/runs/52654303834).

Final 1.4.0 packaging checks on Windows, 2026-12-30:

- Fresh normal build: **45 unit tests passed, 0 failed, 1 skipped**. The skipped
  Windows symlink test needs unavailable privileges; the junction test passed.
- Fresh isolated Forge server run: **161 checks passed, 0 failed**.
- All **123 production class files inside the final JAR are byte-identical to
  the verified RC JAR**. The promotion changes version metadata, not game code.
- JAR metadata is **1.4.0**, without a pre-release suffix; protocol **13**,
  Java 8 bytecode (major 52), no test probes or JUnit classes.

The broader GUI/network/upgrade and stress evidence above is explicitly the RC
baseline for this identical production code, not silently relabeled as new runs.

### Artifact

| File | Bytes | SHA-256 |
| --- | --- | --- |
| `buildcapture-1.4.0+mc1.16.5+forge.jar` | 349845 | `c9eaa92a0fe46968724bce6f2e602739906d1d441563f7fc192bdcb9cb0a1181` |

### Re-run

```text
gradlew.bat build --no-daemon
gradlew.bat runServer -PserverChecks --no-daemon --project-cache-dir build/server-checks/gradle-cache
gradlew.bat runClient -PclientChecks --no-daemon --project-cache-dir build/client-checks/gradle-cache
gradlew.bat releaseLaunches -PreleaseChecks --no-daemon --project-cache-dir build/release-checks/gradle-cache
python scripts/release-network.py --java <java8-executable>
python scripts/release-upgrade.py --java <java8-executable> --candidate 1.4.0
```

GUI checks need desktop/OpenGL. Network checks bind only to loopback and use
offline-mode test identities, never a public server. Upgrade/old-peer drivers
require archived legacy class/resource/world fixtures under `build/verify13/`
and `build/verify14/`; they fail if these are missing. They open copies only.

## Known limits and coverage

- Placement runs synchronously: large edits can pause the server. This version
  does not promise uninterrupted 20 TPS during a large paste.
- Placement undo is bounded and session-only; no redo. Wrong dimensions,
  unloaded areas and conflicts preserve history. Later physics and unloaded
  spawned entities are not fully rolled back.
- The browser lists at most 4096 structures and warns about larger catalogs.
  Offline favorites are not automatically migrated after a server-side rename.
- Local checks cover Forge **36.2.42**, Java **8u181 / 8u504**, Windows 11.
  No second Forge build or independent player feedback is claimed. These
  planned follow-up checks remain open, rather than being marked passed.
- Linux CI results belong to the exact commit's Actions run, not to the local
  Windows artifact. See [the verification plan](RELEASE-PLAN-1.4.0.md).

## Publication metadata

- Version: **1.4.0**, no pre-release suffix.
- File: `buildcapture-1.4.0+mc1.16.5+forge.jar`.
- CurseForge type: **Release**. GitHub Release: not a pre-release.
- Creating tags/releases or uploading files still needs separate author approval.
- Revoke publishing credentials previously shared in chat; never commit or log them.

### Short changelog

Build Capture 1.4.0 for Minecraft 1.16.5 / Forge is the stable promotion of the
verified release candidate. Organize the library with favorites, folders,
sorting and rename/move; undo multiple placements within a shared history budget.
Includes snap, mirror, palette, paste-impact previews, repeat/grids and live
blueprint supply lists. No new features after the RC. Protocol remains 13;
existing structure, backup and blueprint formats are unchanged. Back up worlds
and structure files before upgrading.
