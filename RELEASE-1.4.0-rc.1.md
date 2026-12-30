# Build Capture 1.4.0-rc.1

**Minecraft 1.16.5 · Forge 36.2.42 · Java 8 · Release candidate**

Prepared release notes, not a publication record. RC.1 is a pre-release, not
stable. Back up worlds and structure files before testing. Independent player
feedback is still needed before stable; automation does not replace it.

## Scope and updating

- No product features added after beta.1: favorites, folders, sorting,
  byte-preserving rename/move and bounded multi-step placement undo are frozen.
- All alpha placement, palette, mirror, grid and blueprint-supply tools remain.
- Network protocol **13**, unchanged from beta.1. Update the server and all
  modded clients together when upgrading from alpha.5 or earlier.
- Existing structure `.nbt`, backup and pinned-blueprint formats are unchanged.
- Undo history is session-only, not migrated across logout/server restart.

For feature details and limits, see [README.md](README.md) and the
[beta.1 notes](RELEASE-1.4.0-beta.1.md).

## Verification

Local Windows verification, 2026-12-30:

- Normal build: **45 unit tests passed, 0 failed, 1 skipped**. The skipped
  symbolic-link check requires Windows privileges; the junction check passed.
- JAR inspection: RC version, protocol 13, Java 8 bytecode (major 52), no
  release/server/client probes or JUnit classes.
- Isolated Forge server suite: **161 checks passed, 0 failed**.
- Upgrade from **1.3.0** and **1.4.0-alpha.5**: **PASS**. Each archived
  world/library set retained all **11 NBT files** byte-for-byte, including
  captures, backup history and a blueprint saved by the actual legacy code.
  Candidate clients resumed the blueprint's materials, origin and manual
  layer. The original legacy fixtures were untouched.
- Real GUI workflow: **PASS**, including English/Russian, small-screen layout,
  preference persistence, two network placements and undo steps, disconnect
  and reload with an old catalog request deliberately queued.
- Dedicated server plus **two independent real modded clients**: **PASS**.
  Covers favorites, rename notifications, independent undo ownership,
  conflicting edits, revoked operator permission, dimensions, reconnect and
  unloaded-area refusal without consuming history, followed by successful undo
  after returning and loading the area again.
- Actual alpha.5/protocol-12 client: clean rejection with
  `Connection closed - mismatched mod channel list`.
- Standard 1.16.5 session without Forge/mod channels: login and authorized
  `/capture status` **PASS** on the isolated offline-mode loopback server.
- All 281 English/Russian translation keys and format placeholders match.
- All 123 production class files in the server, GUI and dedicated-release
  check builds match the final normal build byte-for-byte.

### Stress methodology

Machine: Windows 11, Ryzen 7 7435HS (8 cores / 16 threads), 16 GB RAM,
RTX 3050 Laptop GPU. Dedicated checks use Temurin Java 8u504; the isolated
Forge suite also passes on Oracle Java 8u181. Forge is 36.2.42 in both.

The grid case covers **64 copies / 262144 template cells**, including air,
but changes only 64 blocks. The separate dense case changes and undoes
**150000 blocks** within the default shared history budget. Paste and undo
timings are synchronous server-thread work, not a promise of uninterrupted
20 TPS during a large edit. Catalog scans are measured directly by the harness;
normal browser scans run on the catalog worker rather than blocking that thread.

GUI clients use 800×450 windows, render distance 3 and a 120 FPS cap. Frame
samples are intervals between Forge RenderTick events while the large preview
is active, not GPU timestamps or a general hardware benchmark. Heap figures
describe JVM heap, not total process/driver memory. All figures are local
observations and may differ substantially on other worlds and hardware.

Final passing dedicated run:

| Scenario | Observed result |
| --- | --- |
| 64-copy / 262144-cell sparse grid | Paste 76 ms; undo 2 ms |
| 150000 changed-block dense edit | Paste 1345 ms; undo 1046 ms |
| Catalog with 1003 visible entries | Cold scan 5299 ms; warm scan 2955 ms |
| Server JVM heap | Maximum 1244 MiB; 450 MiB used at dense-result sampling |
| Alice, 150000-block preview | 342 frame samples; P50 8.3978 ms, P95 9.6307 ms |
| Bob, 150000-block preview | 509 frame samples; P50 8.3790 ms, P95 9.3874 ms |
| Client JVM heap | Maximum 978 MiB per client |

The deliberately synchronous stress batch, including fixture creation and two
catalog scans, produced a **15867 ms / 317 ticks behind** server warning.
This is not the latency of a normal async browser refresh. Large pastes still
pause the server thread; this RC does not introduce background placement.

An earlier network attempt exposed a probe timing race: a preview that arrived
after its age threshold was checked before collecting render samples. The probe
now waits for at least 60 samples; the entire network suite was rerun and passed.
No production-code change was needed.

### Re-run

Gradle uses JDK 17 and a detected Java 8 toolchain. GUI checks require a desktop
and OpenGL. Use separate Gradle caches for each isolated check variant.

```text
gradlew.bat build --no-daemon
gradlew.bat runServer -PserverChecks --no-daemon --project-cache-dir build/server-checks/gradle-cache
gradlew.bat runClient -PclientChecks --no-daemon --project-cache-dir build/client-checks/gradle-cache
gradlew.bat releaseLaunches -PreleaseChecks --no-daemon --project-cache-dir build/release-checks/gradle-cache
python scripts/release-network.py --java <java8-executable>
python scripts/release-upgrade.py --java <java8-executable> --candidate 1.4.0-rc.1
```

The network driver starts a loopback-only offline-mode test server and real
independent GUI clients. Never expose that test server to a public interface.
It also uses a minimal standard-protocol client without Forge/mod channels.

The upgrade and old-peer checks require the archived 1.3.0 and alpha.5 class,
resource and test-world fixtures under `build/verify13/` and `build/verify14/`.
These local fixtures are not distributed in the repository. The driver copies
them before opening anything, creates pinned blueprints using the actual old
mod classes, then opens copies with the candidate. It compares SHA-256 hashes
of capture, backup and blueprint NBT and verifies the original sources remain
untouched. Missing legacy fixtures fail the check instead of silently skipping.

## Artifact

| File | Bytes | SHA-256 |
| --- | --- | --- |
| `buildcapture-1.4.0-rc.1+mc1.16.5+forge.jar` | 349852 | `7fc65fa4b4f8621d2c854e88e0f1e40fb6981d923aa59a7efc95088638547ce9` |

## Before stable / publication

Remaining gates and exact verification status are tracked in
[RELEASE-PLAN-1.4.0.md](RELEASE-PLAN-1.4.0.md). No independent beta feedback,
alternate Forge version or remote CI success is implied by a local build.
Tagging, GitHub Releases and CurseForge uploads require separate author approval.
On CurseForge this RC should use **Beta**, not the stable **Release** type.

Previously shared publishing credentials must be revoked; never include them
in source, scripts, commands or logs.

## Short publication changelog

Build Capture 1.4.0-rc.1 is a release candidate for Minecraft 1.16.5 / Forge.
No new features after beta.1. Includes the organized library, byte-preserving
rename/move, bounded multi-step undo and all 1.4.0 alpha building tools.
Protocol remains 13; update alpha-era servers and modded clients together.
Existing structure, backup and pinned-blueprint formats are unchanged.
Back up worlds and structures. This is not yet a stable release.
