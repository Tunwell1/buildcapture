# Build Capture 1.4.0 verification and publication

Target: Minecraft 1.16.5, Forge 36.2.42+, Java 8 runtime. Documentation and
showcase images are English; the UI supports English and Russian.

## Scope frozen for beta.1

- Alpha placement tools and blueprint supplies remain in scope.
- Local favorites, recursive folders, name/date/size sorting and rename/move.
- Bounded, multi-step placement undo; file undo remains a separate single step.
- No 1.20.1 port, redo, offline favorite migration or new template format.

## Automated and local acceptance

- [x] Normal `build` passes with zero failed unit tests; record skips explicitly.
- [x] Isolated Forge server suite passes, including different-copy rename,
      backup/rename failures, inventory protection, conflict checks, overlapping
      multi-step undo, player isolation, bounds and byte-identical templates.
- [x] Isolated real client suite passes: grid/list, favorites, folders, sort,
      rename validation, actual network rename and undo, English/Russian,
      narrow layout, preference persistence and disconnect/reconnect.
- [x] Review screenshots and translation keys/placeholders.
- [x] Inspect release JAR version, protocol, Java bytecode and absence of probes.
- [x] Hash the final JAR and record reproducible commands/results.

Local verification on Windows, 2026-12-30: **45 unit tests passed, 1 skipped**
(symbolic-link creation requires privileges unavailable on this machine; the
Windows junction test passed), **161 Forge server checks passed**, and the real
client workflow passed, including reload while an old server's catalog request
was deliberately held in the worker queue. These suites also pass on RC.1.
Stable 1.4.0 repeats the unit/server checks and its 123 production JAR classes
match RC.1 byte-for-byte. The current artifact and packaging checks are in
[RELEASE-1.4.0.md](RELEASE-1.4.0.md); the RC network/upgrade/stress baseline is in
[RELEASE-1.4.0-rc.1.md](RELEASE-1.4.0-rc.1.md); historical beta results remain in
[RELEASE-1.4.0-beta.1.md](RELEASE-1.4.0-beta.1.md).

## Release verification and open follow-up checks

The author requested promoting the verified RC code to stable 1.4.0 without
new features. This is a version promotion, not a claim that every originally
planned check has been completed. Independent feedback and a second Forge build
remain explicitly open below. Public tagging/upload still requires approval.

- [x] Upgrade a backed-up real 1.3.0 world and an alpha.5 world. Verify existing
      captures and histories by byte comparison, and resume pinned blueprints.
- [x] Run a real dedicated server with at least two connected clients. Check
      concurrent edits, rename notifications, permission revocation, reconnect,
      dimension changes and unloading/reloading an undo area. Fake players do
      not substitute for this network test.
- [x] Confirm protocol-12 modded peers are rejected cleanly and players without
      the client mod can still join and use their authorized commands.
- [x] Stress 64-copy / 262144-cell grids and near-limit previews and histories.
      Record hardware, heap, timing, server tick delay and client frame time;
      measure a large catalog rather than inferring speed from a successful build.
- [ ] Exercise the minimum supported Forge/Java runtime and a current compatible
      Forge 1.16.5 version. Repeat server checks on Linux through CI.
      Local RC checks cover Forge 36.2.42 with Java 8u181 and 8u504; another
      Forge build remains untested. RC commit `8e62bbe` also passed Linux CI
      ([run 52654303834](https://github.com/Tunwell1/buildcapture/actions/runs/52654303834));
      the stable commit needs its own successful run.
- [ ] Collect independent beta play-test feedback. Resolve every reproducible
      crash, data-loss/duplication bug and permission bypass with regression tests.
- [x] Produce `1.4.0-rc.1` without new features. Repeat checks against the final
      candidate; changes after verification require another verification pass.
- [x] Build and verify stable `1.4.0`, preserving the RC's production code and
      recording a new artifact checksum in [RELEASE-1.4.0.md](RELEASE-1.4.0.md).

## Publishing (requires author approval)

- [x] Update version, README, changelog, store text and final release notes.
- [ ] Ensure `master` is committed and clean; CI passes for the exact commit.
- [ ] Create stable tag and GitHub release; upload and re-download the JAR to
      verify its checksum. Record outstanding coverage accurately.
- [ ] Upload the same JAR to CurseForge with the correct release type and verify
      approval, supported game versions, changelog and live project description.
- [ ] Revoke credentials previously shared in chat. Use local authentication or
      protected CI secrets; never put credentials into commands, files or logs.

The earlier alpha.5 CurseForge upload still needs its live status and changelog
checked through an authenticated author session. No RC/stable publication is
implied by a local build or this checklist.
