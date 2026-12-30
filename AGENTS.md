# Build Capture: agent instructions

These repository-wide instructions apply to work on Build Capture, including
new chat sessions. Do not rely on earlier conversation history for release rules.

## Communication

- Communicate with the user in Russian.
- Keep repository documentation, store copy and screenshot text in English.

## Publication naming: preserve the established format

The GitHub Release title (`name`) and CurseForge file display name
(`displayName`) must use the **same exact format**:

```text
buildcapture-<mod_version>+mc<minecraft_version>+forge
```

Read `mod_version` and `minecraft_version` from `gradle.properties` before
preparing a release. Preserve any alpha/beta/RC suffix inside `mod_version`.
Use lowercase `buildcapture`, lowercase `mc` and `forge`, and literal `+`
separators. Do not add spaces, parentheses or a `.jar` extension to the title.

For stable 1.4.0, the exact values are:

| Item | Value |
| --- | --- |
| GitHub Release title | `buildcapture-1.4.0+mc1.16.5+forge` |
| CurseForge file display name | `buildcapture-1.4.0+mc1.16.5+forge` |
| Git tag | `v1.4.0` |
| JAR asset | `buildcapture-1.4.0+mc1.16.5+forge.jar` |
| Checksum asset | `buildcapture-1.4.0+mc1.16.5+forge.jar.sha256` |

- Do not replace release titles with prose such as
  `Build Capture 1.4.0 (Minecraft 1.16.5, Forge)` or
  `Build Capture 1.4.0 - Minecraft 1.16.5 / Forge`.
- The **project name** remains `Build Capture`. README headings, descriptions
  and changelog prose do not need to use the machine-style release title.
- CurseForge may normalize a downloadable filename. That is not permission to
  change its display name, rebuild the JAR or upload a duplicate.
- Keep `STORE.md`, upload metadata and publishing scripts consistent with this
  convention. Change the naming scheme only if the user explicitly requests it.
- Verify the exact title after an API update. If a public API is cached or the
  file is still awaiting approval, distinguish API acceptance from public visibility.

## Publication safety

- Use APIs for publication and release metadata updates; do not switch to browser
  automation unless the user explicitly requests it.
- A title correction changes only the existing GitHub Release `name` or
  CurseForge file `displayName`. Do not move tags, replace assets, upload another
  file, or change versions/release types just to correct a title.
- Documentation edits alone do not authorize a new release or upload. Obtain
  user authorization for publication and check for duplicates before uploading.
- Never commit, print or log credentials or authentication headers. Use local
  environment variables or existing credential helpers, not secrets in chat.

## Preserve existing work

- Do not discard unrelated changes or rewrite saved structure/backup/blueprint
  formats as part of release metadata work.
- Preserve `.qoder/worktrees/agent-general-purpose-0661c21e` and
  `refs/archive/minecraft-1.20.1-wip`.
