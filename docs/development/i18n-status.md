# Localization Status

Last updated: 2026-11-29.

The generated source of truth is [docs/i18n/STATUS.md](../i18n/STATUS.md). Do not edit that file by
hand; regenerate it with `node tools/i18n/check --write-status`.

| Locale | Keys | Missing | Structural errors | Review status |
|---|---:|---:|---:|---|
| en | 397 | 0 | 0 | source |
| ja | 397 | 0 | 0 | machine-translated-draft, no native review |

Structural checks cover placeholder parity, ICU syntax, plural `other` branches, and locale
formatting directives. Missing or stale translations warn and fall back to English at runtime;
structural errors fail CI.

Verified commands on 2026-11-29:

```text
node tools/i18n/check
i18n check passed: 0 error(s), 0 warning(s)

node --test tools/i18n/test/check.test.cjs
8 tests, 8 pass, 0 fail
```

WP-4.6 completed the UI localization tasks. English remains bundled as the fail-closed fallback;
Japanese is loaded on demand as a separate Vite chunk. The translator supports `date`, `time`,
`number`, and `relative` directives through `Intl` with UTC. `pseudo` and `rtl` are derived test-only
catalogs accepted from persisted storage for verification; they are not exposed in the language
switcher and are not production translations. Missing keys fall back through English to the cataloged
generic message and emit a warning only in development builds. A local ESLint rule rejects
sentence-like JSX text and user-facing attributes in source components. The Web tests use jsdom and
fetch mocks only; no browser or running server rendered these paths, and Japanese strings remain an
AI-assisted draft with no native-review claim.

WP-4.7 added 13 catalog keys for accessible dialog and tree actions, diff line kinds, and upload
progress. `docs/i18n/STATUS.md` reports 397 keys per catalog with 0 missing and 0 structural errors;
`node tools/i18n/check` and its 8 tool tests were rerun with the results shown above. Japanese entries
remain an AI-assisted draft with no native-review claim.

WP-4.8 changed build and packaging only: no user-facing string or catalog key was added, removed, or
changed. `node tools/i18n/check` was rerun for the final evidence PR and again reported 0 errors,
0 warnings, and 397 keys per catalog with 0 missing and 0 structural errors, so the table above is
unchanged. Japanese entries remain an AI-assisted draft with no native-review claim.

## Plugin messages

WP-1.6 added the Bukkit-family [plugin message runtime](../i18n/plugin-messages.md). Its Java
`.properties` catalogs are not included in the table above: the Node checker covers Web catalogs
only. `LocalizedMessagesTest` enforces catalog completeness, named placeholders, diagnostics,
per-key fallback, and JVM-default-locale isolation. `SenderLocaleResolverTest` and
`LegacyColorFormatterTest` cover feature-detected sender locales and legacy color output. All are
server-free tests; no real-server locale behavior is claimed.

Declared policy: English is canonical and Japanese is the first maintained translation. Additional
languages should not be started without native reviewers; this is an open owner decision (D-005 in
[decisions pending](decisions-pending.md)). Translation style guides and the reviewer workflow are
tracked in #125.

These counts cover the Web message catalog only. Plugin messages are implemented for the Bukkit
runtime and documented separately above; CLI output, API error text, and documentation translations
are not yet implemented or translated.
