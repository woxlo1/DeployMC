# JAR replacement behavior matrix

> **Status (2026-12-01): normative evidence matrix; Paper has real loaded-JAR CI evidence on Ubuntu
> and Windows, and all other runtime rows remain `NOT RUN`.** This document records what may be
> claimed about replacing a loaded plugin JAR. It is not a support tier and does not change the empty
> matrix in [`support-matrix.md`](support-matrix.md). The normative contract is
> [`specification/deployment/staging.md`](../../specification/deployment/staging.md).

## Design constraints

A running server holds an open handle on its plugin JARs. On Windows an open handle commonly
prevents overwrite or delete; on Linux in-place replacement can still break a lazy classloader.
DeployMC therefore never treats in-place replacement of a loaded JAR as safe. The default order is
`UPDATE_FOLDER`, then `RESTART_TIME_SWAP`, then `DIRECT_UNLOADED` only for an authoritatively
unloaded target, otherwise `REFUSE`.

Sources consulted 2026-11-23:

- [Microsoft: Moving and Replacing Files](https://learn.microsoft.com/en-us/windows/win32/fileio/moving-and-replacing-files)
  and [ReplaceFileW](https://learn.microsoft.com/en-us/windows/win32/api/winbase/nf-winbase-replacefilew):
  replacement of an open destination depends on the destination's sharing mode and delete permission.
- [Paper: Updating](https://docs.papermc.io/paper/updating/) and
  [bukkit.yml reference](https://docs.papermc.io/paper/reference/bukkit-configuration): Paper documents
  `plugins/update/` and `settings.update-folder`.
- [Velocity plugin descriptor reference](https://docs.papermc.io/velocity/dev/velocity-plugin-json):
  no update-folder field is documented there; absence is not runtime proof.

Local file-sharing evidence is in
[spike 2](../research/spikes/02-windows-jar-replacement.md); update-folder source evidence is in
[spike 3](../research/spikes/03-update-folder-semantics.md). Neither spike ran a real server.

## Matrix

| Platform | Update folder | Direct replace while loaded | Runtime evidence | Allowed v1 strategy |
|---|---|---|---|---|
| Paper | `SOURCE_DOCUMENTED` | `FORBIDDEN` | `PASS` — [CI 46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442) at `124e372`, Ubuntu + Windows, Paper 26.3 build 256, `2026-12-01` | `UPDATE_FOLDER` only after host capability confirmation; otherwise `RESTART_TIME_SWAP` or `REFUSE` |
| Folia | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Spigot | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| CraftBukkit | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| BungeeCord | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Waterfall | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Velocity | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Standalone | `HOST_CONTROLLED` | `FORBIDDEN` | `NOT RUN` | Host-controlled restart-time swap or `REFUSE` |

### Paper runtime evidence

The runtime harness ran at merged commit `124e37273e1b4f18f8ba05c38abc648fed0f66c7` in
[CI run 46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442) on
`ubuntu-latest` and `windows-latest` at `2026-12-01T06:48:14Z`, using Paper 26.3 build 256. Both
`staging-v1` results were `status=pass` with all 15 checks `true`. The loaded fixture plugin logged
`version=1.0.0`; the real `core.staging` boundary refused the direct-replace-only observation with
`deployments.application-unsupported`, selected `UPDATE_FOLDER` when the update-folder capability was
declared, and left the active JAR digest unchanged at
`sha256:bd4f60e69505505b1a18916623285d491d3e2048027ec5c89b93cf1a3823eb17`. The harness placed the
staged 1.1.0 bytes in `plugins/update/`, shut Paper down cleanly, restarted it, observed
`version=1.1.0`, confirmed the active digest matched the staged upload, and found no `.part`
leftovers before or after the restart. `inPlaceWriteOpen=allowed` on both operating systems is an
OS sharing observation only; it does not make direct replacement a supported strategy.

The update-folder copy and restart were performed by the harness. They are not a DeployMC restart
command, host apply path, REST route, Web action, CLI command, or in-game command. Folia and all
other platform rows remain `NOT RUN`.

## Required CI evidence

A platform row may be updated only from a recorded CI run that uses a real versioned plugin JAR:

| Check | Evidence |
|---|---|
| `loaded-before-staging` | Server output identifies the old fixture version while the process is running |
| `staged-digest-match` | The staged copy's SHA-256 equals the fixture's SHA-256 |
| `active-jar-unchanged` | The active JAR digest is identical before and after staging |
| `direct-replace-refused` | The product or harness refuses a loaded target instead of writing it |
| `clean-shutdown` | Server stops cleanly with no `.part` file under a final artifact name |
| `restart-observed` | Optional harness-driven restart observes the new version; never a DeployMC restart-mode claim |

The suite must run on both Ubuntu and Windows. A Windows result with `FileShare.None` is expected to
show a sharing violation for in-place replacement, but that is a probe result, not proof of every
server's handle mode. A loaded JAR must never be replaced merely because one Windows probe passed
with a share-delete handle.

## Update policy

- Replace `NOT RUN` with the exact CI run, commit, OS, server build, and UTC date.
- A failure demotes the row; it is not explained away.
- No row grants a support tier. Tier rules remain in [`support-matrix.md`](support-matrix.md).
