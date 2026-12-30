# Build Capture 1.4.0 release gates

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
The current artifact, upgrade/network results and commands are recorded in
[RELEASE-1.4.0-rc.1.md](RELEASE-1.4.0-rc.1.md); historical beta results remain in
[RELEASE-1.4.0-beta.1.md](RELEASE-1.4.0-beta.1.md).

## RC verification / before stable

RC.1 freezes beta.1 without new features. Results below distinguish completed
local verification from outstanding stable-release gates; cutting a candidate
does not imply independent feedback, alternate-platform coverage or publication.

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
      Forge build and Linux CI status are not claimed by these local results.
- [ ] Collect independent beta play-test feedback. Resolve every reproducible
      crash, data-loss/duplication bug and permission bypass with regression tests.
- [x] Produce `1.4.0-rc.1` without new features. Repeat checks against the final
      candidate; changes after verification require another verification pass.

## Publishing (requires author approval)

- [x] Update version, README, changelog, store text and final release notes.
- [ ] Ensure `master` is committed and clean; CI passes for the exact commit.
- [ ] Create stable tag and GitHub release; upload and re-download the JAR to
      verify its checksum. Mark it stable only after the gates above pass.
- [ ] Upload the same JAR to CurseForge with the correct release type and verify
      approval, supported game versions, changelog and live project description.
- [ ] Revoke credentials previously shared in chat. Use local authentication or
      protected CI secrets; never put credentials into commands, files or logs.

The earlier alpha.5 CurseForge upload still needs its live status and changelog
checked through an authenticated author session. No RC/stable publication is
implied by a local build or this checklist.
