# Web Accessibility Verification Record (WP-4.7)

Date: 2026-11-29. Scope: the Web UI shell, its 11 hash routes, the three `?state=loading|empty|error`
preview states, the file explorer tree, dialogs, diff views, and theme tokens.

This record separates **automated server-free evidence** from **manual assistive-technology work**.
No screen reader, real browser, running server, real WebSocket endpoint, E2E run, full integration
suite, or in-game command was used. Every manual row below is `NOT RUN`; this document does not claim
an accessibility conformance audit.

## Automated evidence actually run

Commands were run from `web/` unless noted otherwise. Results are the observed output at the date
above.

| Command | Result |
|---|---|
| `pnpm typecheck` | exit 0 |
| `pnpm lint` | exit 0 |
| `pnpm format:check` | all matched files use Prettier style |
| `pnpm test` | 34 test files passed, 186 tests passed |
| `pnpm test -- src/a11y.test.tsx` | 2 tests passed |
| `pnpm test -- src/themeAccessibility.test.ts` | 4 tests passed |
| `pnpm test -- src/components/FileExplorer.test.tsx` | 10 tests passed |
| `pnpm test -- src/components/SnapshotHistory.test.tsx` | 7 tests passed |
| `pnpm build` | Vite production build and precompression succeeded |
| `node tools/i18n/check` (repository root) | 0 errors, 0 warnings |
| `node --test tools/i18n/test/check.test.cjs` (repository root) | 8 tests passed |

`src/a11y.test.tsx` runs `axe-core@4.14.1` against all 11 routes in each of the three preview states
and against the explicit dark theme. It disables only `color-contrast` and
`label-content-name-mismatch` because jsdom has no layout or canvas rendering; those rules are not
reported as passed by that suite. Deterministic design-token ratio assertions in
`src/themeAccessibility.test.ts` cover light and dark text pairs and focus indicators instead.

The full `pnpm test` log contains a known jsdom exception from the `ErrorBoundary.test.tsx` fixture
(`secret-host.example/token`). The run still reports 34/34 files and 186/186 tests passed.

## Automated coverage boundaries

- Tree rows have ARIA tree semantics, roving focus, and pure arrow/Home/End/Enter/Space/Shift+F10
  action tests. These are jsdom tests, not keyboard operation in a real browser.
- Dialogs use a shared focus trap with opener restore, initial focus, and Escape close. The move
  destination picker provides a keyboard-reachable alternative to drag-and-drop.
- Added, removed, and unchanged diff rows have catalog-backed visually-hidden labels. Upload
  progress bars have catalog-backed accessible names.
- Both themes' declared tokens are checked against WCAG AA text (4.5:1) and focus (3:1) ratios; the
  reduced-motion CSS block is asserted statically.

## Manual assistive-technology smoke work

All rows are `NOT RUN`. They remain open until an owner or a qualified tester records the exact
environment, steps, observed output, and date.

| Environment | Core workflow | Status | Evidence |
|---|---|---|---|
| Windows / NVDA / current Firefox | Sign in, browse the file tree, open the action menu, create/rename/move/delete, edit and save | NOT RUN | none |
| Windows / JAWS / current Chrome | Sign in, browse the file tree, compare and restore a snapshot, read the doctor panel | NOT RUN | none |
| macOS / VoiceOver / current Safari | Sign in, browse the file tree, use the theme selector and shortcut dialog | NOT RUN | none |
| iOS / VoiceOver / current Safari | Navigate the shell, file tree, and dialogs by touch gestures | NOT RUN | none |
| Android / TalkBack / current Chrome | Navigate the shell, file tree, and dialogs by touch gestures | NOT RUN | none |
| Any environment | 200% browser zoom and reflow of every preview state | NOT RUN | none |
| Any environment | Keyboard-only completion of file move, editor save, and snapshot restore | NOT RUN | none |

## Open limits

- No real-browser screen-reader announcement, focus order, or zoom/reflow behavior is verified.
- The axe jsdom suite cannot establish color contrast or icon-ligature name matching.
- Japanese strings remain AI-assisted drafts; no native speaker review is recorded here.
- WP-4.7 automated evidence does not close the v1 checklist item by itself; the final evidence PR must
  update the status pages separately.
