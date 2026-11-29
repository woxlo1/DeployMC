# DeployMC Web UI

React + TypeScript + Vite skeleton for the DeployMC web interface.

## Commands

Run from `web/`:

```powershell
pnpm install
pnpm lint
pnpm format:check
pnpm test
pnpm build
```

`pnpm build` runs the TypeScript compiler in check-only mode before the Vite production build. The
Gradle build also invokes this script automatically before embedding `dist/` in the plugin JAR;
[embedding and budgets](../docs/development/embedding-and-budgets.md) records the chunk strategy,
deterministic-build evidence, and enforced size thresholds.

## Shell routes

The UI uses hash routes such as `#/dashboard` and `#/files`, so static hosting needs no rewrite
rules. All screens from the Web UI screen inventory are present in the sidebar. The doctor screen
hosts the existing authenticated, redacted diagnostics panel and the files screen hosts the
authenticated file explorer. Other screens are shell placeholders until their work packages connect
real API clients.

Every screen accepts a view-state preview query for shell verification:

- `#/files?state=loading`
- `#/files?state=empty` (the default when the query is absent or invalid)
- `#/files?state=error`

For `files`, the preview is rendered by the shared shell while the explorer host remains mounted.
Without a verified token and `files.read`, no directory listing is requested; with them, the
explorer may fetch from the authenticated file API even while a preview state is present. This query
is a rendering contract, not a simulated API response.

## File explorer

The files screen provides a bounded, sandbox-relative tree. Directories load lazily one level at a
time; rows are virtualized for scrolling. Filename search is limited to the first 200 matching names
within the first four directory levels. Selection supports click, Ctrl/Cmd-click, and Shift-click
ranges. The context menu offers edit, create, rename, and delete; delete and move require
confirmation.
Rename and move send the current ETag as `If-Match`, and a stale write opens the shared conflict
notice instead of replaying automatically.

Files can be uploaded with the toolbar picker or by dropping files onto a directory. Progress shows
a real local `FileReader` percentage followed by an indeterminate sending phase; native `fetch` does
not expose an upload percentage, so no network percentage is invented. Uploads can be canceled.
Permission gates and protected/readonly badges are derived from the verified identity and the
server's `GET /api/v1/me?explain=` decision. The UI never constructs an absolute path, `..`, or a
backslash path from user input.

## Editor

The context menu's **Edit** action opens a bounded text editor on the files screen. Content is read
lazily as strict UTF-8, capped at 2 MiB / 1,000,000 code points / 50,000 lines, and rendered in a
plain `textarea`; no CodeMirror or Monaco dependency is added. Language mode is a closed set of
`auto`, `yaml`, `json`, `toml`, `properties`, and `text`; wrap and font size are local preferences.

A same-origin module worker produces local hints with a deterministic fallback when `Worker` is
unavailable. Those hints are advisory only: the authenticated `POST /api/v1/files/validate` result
is authoritative, and ERROR findings block saving. There is no "save despite errors" action. A save
validates content first, then writes with the full-file revision from the read as `If-Match`. A stale
write opens yours/theirs/merged text areas for manual resolution; no automatic merge or blind
overwrite is performed.

Read/write capability comes from the server's `/api/v1/me?explain=` decision, so protected or
out-of-scope files open read-only. Unsaved changes are confirmed before switching files, leaving the
files screen through the sidebar or hash navigation, or unloading the page. `presence.changed`
events are parsed before state and shown only as bounded viewing/editing/idle counts; display names
and raw event text are discarded.

These paths are verified server-free with jsdom, fetch mocks, and fake sockets/workers. No real
browser, running server, WebSocket endpoint, E2E run, full integration suite, or in-game command was
used for this evidence.

## Theme and keyboard shortcuts

The theme selector supports `light`, `dark`, and `system`. `system` follows
`prefers-color-scheme`; a manual choice is persisted in local storage. Design tokens are CSS custom
properties in `src/index.css`.

`Alt` plus a digit opens a sidebar section (`Alt+1` dashboard through `Alt+9` doctor, `Alt+0`
about, `Alt+I` identity). `?` opens the shortcut dialog; `Escape` closes it. Shortcuts are ignored
while typing in form fields. The dialog traps focus while open and restores it on close.

## Accessibility

The file tree uses ARIA tree semantics and roving focus with arrow/Home/End/Enter/Space/Shift+F10
navigation. Its action menu and confirmation dialogs trap focus and restore it on close. The move
menu item opens a keyboard-reachable destination picker as an alternative to drag-and-drop. Diff rows
and upload progress bars have catalog-backed accessible names.

Automated evidence is server-free (jsdom, axe-core, and deterministic token checks); the exact
commands, results, and explicitly `NOT RUN` manual screen-reader rows are in the
[accessibility verification record](../docs/development/accessibility-smoke.md). No real browser,
running server, or screen reader was used for that evidence.

## Security notes

The shell does not store bearer tokens, render raw exception text, or expose host paths. The error
boundary and error view display only a generated `req_…` correlation id and a closed machine code.
Global toasts accept catalog keys, not free-form strings, so user-visible text stays localized.

## Localization

User-facing strings live in `src/locales/en.json` (canonical) and `src/locales/ja.json`.
`src/i18n` provides catalog loading, English fallback for missing keys, ICU plural messages, and
placeholder interpolation. Japanese content is an AI-assisted draft until the status metadata in the
catalog records a native review.
