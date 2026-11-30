# JAR replacement behavior matrix

> **Status (2026-11-30): normative evidence matrix; all runtime rows are `NOT RUN`.** This document
> records what may be claimed about replacing a loaded plugin JAR. It is not a support tier and does
> not change the empty matrix in [`support-matrix.md`](support-matrix.md). The normative contract is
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
| Paper | `SOURCE_DOCUMENTED` | `FORBIDDEN` | `NOT RUN` | `UPDATE_FOLDER` only after host capability confirmation; otherwise `RESTART_TIME_SWAP` or `REFUSE` |
| Folia | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Spigot | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| CraftBukkit | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| BungeeCord | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Waterfall | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Velocity | `UNVERIFIED` | `FORBIDDEN` | `NOT RUN` | `RESTART_TIME_SWAP` or `REFUSE` until runtime evidence exists |
| Standalone | `HOST_CONTROLLED` | `FORBIDDEN` | `NOT RUN` | Host-controlled restart-time swap or `REFUSE` |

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
