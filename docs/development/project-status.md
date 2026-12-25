# Project Status

Last updated: 2026-12-24 (WP-7.3 final evidence prepared). GitHub merge evidence below was verified
against `main` through `124e372`; PR #215 remains recorded below. All PART 35 fixtures are merged
with local and post-merge evidence; issue #115 is complete.
All PART 33 algorithm regression suites are merged; issue #116 is complete. All PART 36 observability
baseline stages are merged with local and post-merge evidence; issue #117 closed at `83b9107`.
PART 40.3 early risk-reduction spikes merged in PR #210 at `a998f7e`; issue #118 closed at
`2026-11-23T11:04:06Z`. PART 41 quality reporting merged in PR #211 at `e0f6ddb`; issue #119 closed
at `2026-11-23T11:25:53Z`. PART 39 specification change control merged in PR #212 at `d068990`;
issue #120 closed at `2026-11-23T11:43:16Z`. PART 40.4 dependency policy merged in PR #213 at
`671a702`; issue #123 closed at `2026-11-24T07:29:03Z`. PART 40.5 individual Dependabot triage is
recorded in `docs/development/dependabot-triage.md`; PR #215 merged its final evidence at `267d690`
with passing post-merge CI/CodeQL/Scorecard, and issue #121 closed at
`2026-11-24T07:55:44Z`. Issue #122 advisory remediation merged PR #217 at `9be2fa0`, was reopened at
`2026-11-24T08:42:28Z` after a recheck found 3 open alerts, and then merged PR #218 at `ba22d03` with
Vite 6.4.5 and the AsyncAPI parser replacing the CLI and its bundled `npm` tree. Post-merge CI,
CodeQL, and Scorecard passed; the final Security-tab recheck at `2026-11-24T09:08:12Z` found 0 open
alerts, and issue #122 closed at `2026-11-24T09:04:02Z`. WP-3.1 merged in PR #222 at `41b6fee` and
`1ba834b` with passing required checks and post-merge CI/CodeQL/Scorecard; issue #56 closed through
its final evidence PR. WP-3.2 merged its core verifier in PR #224 at `d4a1576` and its host,
transport, doctor, configuration, Web, and CI wiring in PR #226 at `d075646`, with passing required
checks and post-merge CI/CodeQL/Scorecard; its final evidence PR closed issue #57. WP-3.3 merged its
normative contract in PR #228 at `72bddd2`, its core token lifecycle in PR #229 at `8056492`, and its
host and console wiring in PR #230 at `49c544e`, with passing required checks and post-merge
CI/CodeQL/Scorecard; its final evidence PR closed issue #58. WP-3.4 merged its normative contract in
PR #232 at `4bd654b`, its RBAC implementation in PR #233 at `ca1d070`, and its final evidence PR
closed issue #59. WP-3.5 merged its contract in PR #235 at `f4f89a8`, its core implementation in PR
#236 at `d6fd2b8`, its transport implementation in PR #237 at `e6538f7`, its SecureRandom fix in PR
#238 at `f085782`, and its host wiring in PR #239 at `f500486`; issue #60 closed through its final
evidence PR. WP-3.6 merged its contract in PR #241 at `1cffb46` and its enforcement in PR #242 at
`d36db83`; its final evidence PR closed issue #61. WP-3.7 merged its security documentation in PR
#244 at `0c6d70b` with five Conventional Commits; its final evidence PR closed issue #62. WP-4.1
merged its Web UI shell implementation in PR #246 at `1b16590` with three Conventional Commits; its
final evidence PR closed issue #63. WP-4.2 merged its API client implementation in PR #248 at
`eda9ceb` with six Conventional Commits; its final evidence PR closed issue #64. WP-4.3 merged its
file explorer implementation in PR #250 at `8b99a23` with five Conventional Commits; its final
evidence PR closed issue #65. WP-4.4 merged its editor implementation in PR #252 at `8b8117b`
with eight Conventional Commits; its final evidence PR closed issue #66. WP-4.5 merged its history and
diff UI implementation in PR #254 at `08284b5` with three Conventional Commits; its final evidence PR
closed issue #67. WP-4.6 merged its UI localization implementation in PR #256 at `8325797` with four
Conventional Commits; its final evidence PR closed issue #68. WP-4.7 merged accessibility and quality
in PR #258 at `272989e` with eight Conventional Commits; its final evidence PR closed issue #69. WP-4.8
merged Web embedding and size budgets in PR #260 at `aa906a2` with seven Conventional Commits; its
final evidence PR closed issue #70. WP-4.9 merged its automation contract in PR #262 at `3ef916d`,
its harness and Playwright suite in PR #263 at `c3ecaf9`, and its CI wiring and asset generator in
PR #264 at `9e1e8e9`; its final evidence PR closed issue #71. WP-5.1 merged its JAR validation
contract in PR #266 at `a5472ef` and its Java 8 core in PR #267 at `1f8a564`; its final evidence PR
closed issue #72. WP-5.2 merged its deployment contract in PR #269 at `dda88f2` and its Java 8
`core.deploy` implementation in PR #270 at `63b9301`; its final evidence closed issue #73. WP-5.3
(issue #74, milestone `0.6.0`) merged the contract in PR #272 at `602d2b2`, the Java 8 staging
boundary in PR #273 at `efd6ab9`, and the Paper loaded-JAR runtime harness in PR #280 at
`124e372`; this final evidence PR closes issue #74 without claiming a release. WP-5.4 through WP-5.7
merged with their final evidence PRs. WP-5.8 merged the deployment UI in PR #299 at `89d3086`;
issue #79 was closed by owner decision with the real-environment rows recorded as NOT RUN. WP-5.9
merged fault injection and chaos tests in PR #301 at `59a0a93`; this final evidence PR closes
issue #80 without claiming a release. WP-6.1 merged its log capture layer in PR #303 at `a08681e`;
this final evidence PR closes issue #81. WP-6.2 merged the bounded ring buffer and the shared
filter language in PR #305 at `dac0dac`; this final evidence PR closes issue #82. WP-6.3 merged the WebSocket console channel in PR #307 at
`4e0b470`; this final evidence PR closes issue #83. WP-6.4 merged command execution in PR #309 at
`933719a` and its WebSocket, Bukkit, and host wiring in PR #310 at `06f4632`; this final evidence PR
closes issue #84. WP-6.5 merged the console UI in PR #312 at `4d38764`; this final evidence PR
closes issue #85. WP-6.6 merged load and robustness tests in PR #314 at `1749cb4`; this final
evidence PR closes issue #86. WP-7.1 merged its API consolidation stages in PR #317, #318, #319, #320, #321, and #322; this final evidence PR closes issue #87. WP-7.2 merged its webhook stages in PR #324, #325, #326, #327, #328, #329, and #330; this final evidence PR closes issue #88.

WP-7.3 merged its Java API contract in PR #331, extension contracts and Bukkit registration in #333, callback and event pipelines in #334, and Javadoc, signature checks, and a sample plugin in #335. This final evidence PR closes issue #89 after merge. The `javap -public -s` signature baseline is narrower than the planned japicmp gate. Maven Central publication plumbing and dry-run remain blocked by D-003. No product deployment/host path invokes the API pipelines, and no running-server or full-integration evidence exists. No release is claimed.

This is the session-level status page. For per-component facts use
[implementation status](implementation-status.md); for intended design use the
[master specification](DeployMC_Complete_Master_Development_Specification.md). For corrections use
the [specification errata log](spec-errata.md); the milestone consistency audit below is mandatory
under Part 39.3.

## Current version and milestone

- Build version: `0.1.0-SNAPSHOT`.
- Release strategy (owner decision, 2026-12-10): intermediate version numbers in the master
  specification roadmap (for example `v0.6.0` and `v0.7.0`) are planning milestones only. No
  intermediate tag or GitHub Release will be published; the first public release is `v1.0.0`,
  gated by the PART 17 acceptance criteria, [v1 checklist](v1-checklist.md), and release gates
  #127-#130.
- Foundation milestone: `0.1.0` (Phase 0) is complete. WP-0.7 was verified as already delivered
  by PR #18, and WP-0.10 was completed by PR #132; both issues were closed on 2026-11-18.
- Active milestone: `0.2.0` (Phase 1). WP-1.3 (issue #43), the HTTP/WebSocket transport decision
  and implementation, was merged in PR #135 at `dbb32ae`; the issue closed automatically. WP-1.1
  was merged in PR #133 with issue #41 closed; WP-1.2 was merged in PR #134 with issue #42 closed.
  The post-WP-1.3 documentation PR #136 merged at `8d00fa9`. WP-1.4 (issue #44), static asset
  serving from the JAR, was merged in PR #137 at `4548b4b`; the issue closed automatically. The
  post-WP-1.4 documentation PR #138 merged at `5dd95b9`. Both WP-1.5 stages (issue #45) merged: PR
  #139 at `5fc04a1` added the configuration loader and PR #141 at `f853136` added Bukkit startup
  wiring and `/deploymc`. Evidence PR #142 merged at `682e32d`; issue #45 was closed after its
  required checks and post-merge workflows passed. WP-1.6 (issue #46), the plugin message i18n
  runtime, merged in PR #144 at `d38217f`. Evidence PR #145 merged at `e812be6`; issue #46 was closed
  after its required checks and post-merge workflows passed. WP-1.7 (issue #47), with SnakeYAML 2.7,
  mandatory relocations, the final-JAR verifier, and CI size reporting, merged in PR #147 at
  `db3e33a`; the issue closed automatically. Evidence PR #148 merged at `d4ce4c6` with all required
  checks and post-merge workflows passing. WP-1.9 (issue #49), host-provisioned SHA-256 token records
  and the fail-closed HTTP/WebSocket gate, merged in PR #149 at `3244680`; the issue closed
  automatically. WP-1.8 (issue #48), the pinned Paper compatibility smoke harness with a
  conflicting Netty fixture and before/after-disable thread dumps, merged in PR #151 at `839b789`;
  the issue closed as completed. WP-2.1 (issue #50), the canonical sandbox resolver, host-controlled
  policy, localized rejections, and security corpus, merged in PR #153 at `748bbc8`; the issue closed
  as completed. WP-2.2 (issue #51), the sandboxed file operations service, merged in PR #155 at
  `017c2ab`; the issue closed as completed. WP-2.3 first stage, the normative snapshot store
  contract, merged in PR #158 at `879bdc5`; the Java 8 `core.snapshot` implementation merged in PR
  #159 at `0425c8`, and issue #52 closed as completed. WP-2.4 first stage merged in PR #162 at
  `2a4e7f8`; the Java 8 `core.diff` implementation merged in PR #163 at `80a3f0b`, and issue #53
  closed as completed. WP-2.5 first stage merged in PR #165 at `6cd6015`; the Java 8 `core.validation`
  implementation merged in PR #166 at `9363e0c`, and issue #54 closed as completed. WP-2.6 first stage
  merged in PR #168 at `8970728`; the file/validation adapters merged in PR #169 at `08fe424`; the
  snapshot-route specification merged in PR #170 at `bf82e26`; its merge evidence merged in PR #171 at
  `88a6541`; and the authenticated snapshot REST adapters merged in PR #172 at `136ce00` with issue
  #55 closed as completed. PART 36 (issue #117) merged in five stages: the observability contract in
  PR #203 at `072feda`, the Web doctor panel in PR #204 at `2f3abfc`, the `core.doctor` service in
  PR #205 at `7555c3d`, the transport baseline in PR #206 at `d42f5d2`, and the Bukkit host wiring
  in PR #207 at `b882f95`. PR #207 was rebase-merged so all five Conventional Commits remain
  individually on `main`, and the issue stayed open through every implementation stage. WP-3.1
  (issue #56) merged in PR #222 as two Conventional Commits at `41b6fee` and `1ba834b`; its final
  evidence PR closed the issue after rebase merge.
- Later milestones: `0.3.0` through `0.10.0` exist with the remaining specification work packages
  and category 3-5 work registered as issues #42-#130. WP-2.4 (issue #53, milestone `0.3.0`) and
  WP-2.5 (issue #54) are complete through their engines and save-time gate. WP-2.6 (#55) has merged
  file/validation adapters and all six snapshot routes; issue #55 is closed as completed, and
  category 3-5 work remains open. WP-3.7 (issue #62, milestone `0.4.0`) documentation merged in PR
   #244 at `0c6d70b`; its final evidence closed the issue without tagging or publishing a release.
   WP-4.1 (issue #63, milestone `0.5.0`) merged the Web UI shell in PR #246 at `1b16590`; its final
   evidence closed the issue without claiming a release. WP-4.2 (issue #64, milestone `0.5.0`) merged
   the API client and state in PR #248 at `eda9ceb`; its final evidence closed the issue without
   claiming a release. WP-4.3 (issue #65, milestone `0.5.0`) merged the file explorer in PR #250 at
   `8b99a23`; its final evidence closed the issue without claiming a release. WP-4.4 (issue #66,
   milestone `0.5.0`) merged the editor in PR #252 at `8b8117b`; its final evidence closed the issue
   without claiming a release. WP-4.5 (issue #67, milestone `0.5.0`) merged the history and diff UI in
   PR #254 at `08284b5`; its final evidence closed the issue without claiming a release. WP-4.6
   (issue #68, milestone `0.5.0`) merged UI localization in PR #256 at `8325797`; its final evidence
   closed the issue without claiming a release. WP-4.7 (issue #69, milestone `0.5.0`) merged
   accessibility and quality in PR #258 at `272989e`; its final evidence closed the issue without
   claiming a release. WP-4.8 (issue #70, milestone `0.5.0`) merged Web embedding and size budgets in
   PR #260 at `aa906a2`; its final evidence closed the issue without claiming a release. WP-4.9
   (issue #71, milestone `0.5.0`) merged the contract in PR #262 at `3ef916d`, the harness and suite
   in PR #263 at `c3ecaf9`, and the CI wiring and asset generator in PR #264 at `9e1e8e9`; its final
   evidence closed the issue without claiming a release. WP-5.1 (issue #72, milestone `0.6.0`)
   merged the contract in PR #266 at `a5472ef` and the Java 8 validator in PR #267 at `1f8a564`;
   its final evidence closed the issue without claiming a release. WP-5.2 (issue #73, milestone
   `0.6.0`) merged the contract in PR #269 at `dda88f2` and the Java 8 deployment model in PR #270
   at `63b9301`; its final evidence closed the issue without claiming a release. WP-5.3 (issue #74,
   milestone `0.6.0`) merged the contract in PR #272 at `602d2b2`, the `core.staging` boundary in PR
   #273 at `efd6ab9`, and the loaded-JAR runtime harness in PR #280 at `124e372`; this final evidence
   closes the issue without claiming a release.
   Issue #115 (PART 35 fixtures) is complete: stage 1 merged the
  coverage map and a source-built versioned healthy plugin in PR #174 at `bdcd64a`; PRs #175-#178
  added documentation evidence, broken-enable, broken-descriptor, and slow-enable fixtures through
  `a03435`. PR #179 recorded catch-up evidence, PR #180 added the dependency fixture, PR #181
  aligned the conflicting-library fixture identity, and PR #182 added the log-noise fixture through
  `9b20b36`. PR #183 recorded catch-up evidence at `9fac5f1`, PR #184 added the source-built
  wrong-platform fixture at `4819195`, PR #185 added the versioned traversal-corpus manifest at
  `3b85de8`, PR #186 recorded catch-up evidence at `cfd47b6`, PR #187 added deterministic JWT vectors
  with a localhost mock JWKS server at `ce4fdc7`, PR #189 added hostile archive and YAML generators
  at `49f300a`, PR #190 recorded catch-up evidence at `49a9375`, PR #191 added log corpora at
  `2a253a1`, PR #192 recorded catch-up evidence at `211e57f`, PR #193 added config corpora at
  `2b6d0f5`, PR #194 recorded catch-up evidence at `706adff`, PR #195 added generated large trees at
  `3087abc`, PR #196 recorded catch-up evidence at `289b9a4`, and PR #197 added cross-implementation
  filter vectors at `9b7b5ee`. All PART 35 fixture/data stages are merged with evidence.

Verified GitHub state on 2026-11-20 after PR #151 was merged and issue #48 was closed:

```text
git log -1 --oneline origin/main
839b789 feat(compat): add Paper compatibility smoke harness (#151)

gh pr view 151 --json state,mergeCommit,url
state=MERGED mergeCommit=839b789ae8483f83dcb4b430641b7f0eafccb303
url=https://github.com/woxlo1/DeployMC/pull/151

gh issue view 48 --json state,stateReason,closedAt
state=CLOSED stateReason=COMPLETED closedAt=2026-11-20T08:42:28Z

gh pr list --state open --limit 1000
open PRs: 17   (#23-#39 Dependabot updates)

gh issue list --state open --limit 1000
open issues: 81
```

Verified GitHub state on 2026-11-20 after PR #153 was merged and the feature branch was deleted:

```text
git log -1 --oneline origin/main
748bbc8 feat(sandbox): implement sandbox path resolver (#153)

gh pr view 153 --json number,state,mergedAt,mergeCommit,url
number=153 state=MERGED mergedAt=2026-11-20T10:06:26Z
mergeCommit=748bbc8adda99e1aae9eeaca600863b44ff2f2ab
url=https://github.com/woxlo1/DeployMC/pull/153

gh issue view 50 --json number,title,state,stateReason,closedAt
number=50 title="WP-2.1: Sandbox path resolver" state=CLOSED
stateReason=COMPLETED closedAt=2026-11-20T10:06:27Z

gh pr list --state open --limit 1000
open PRs: 17 (#23-#39 Dependabot updates)

gh issue list --state open --limit 1000
open issues: 80
```

Verified GitHub state on 2026-11-20 after PR #154 merged and both WP-2.1 branches were deleted:

```text
git log -1 --oneline origin/main
7762a8f docs(docs): record WP-2.1 merge evidence (#154)

gh pr view 154 --json number,state,mergeCommit,url
number=154 state=MERGED mergeCommit=7762a8f608430397e1d9ca11c0bb169c4d480d03
url=https://github.com/woxlo1/DeployMC/pull/154

gh pr list --state open --limit 1000
open PRs: 17 (#23-#39 Dependabot updates)

gh issue list --state open --limit 1000
open issues: 80 (#51-#130)
```

Verified GitHub state on 2026-11-21 after PR #155 was merged and issue #51 was closed:

```text
git log -1 --oneline origin/main
017c2ab feat(files): add sandboxed file operations service (#155)

gh pr view 155 --json number,state,mergedAt,mergeCommit,url
number=155 state=MERGED mergedAt=2026-11-20T10:59:32Z
mergeCommit=017c2abd1549e6c3aa8f947f6324df9da97ccb59
url=https://github.com/woxlo1/DeployMC/pull/155

gh issue view 51 --json number,state,stateReason,closedAt
number=51 state=CLOSED stateReason=COMPLETED closedAt=2026-11-20T10:59:33Z

gh pr list --state open --limit 1000
open PRs: 17 (#23-#39 Dependabot updates)

gh issue list --state open --limit 1000
open issues: 79 (#52-#130)
```

Verified GitHub state on 2026-11-21 after PR #159 was merged and issue #52 was closed:

```text
git log -1 --oneline origin/main
0425c81 feat(snapshot): implement content-addressed snapshot store (#159)

gh pr view 159 --json number,state,mergedAt,mergeCommit,url
number=159 state=MERGED mergedAt=2026-11-21T02:11:52Z
mergeCommit=0425c814018091543929444042dcd6d885bd75d5
url=https://github.com/woxlo1/DeployMC/pull/159

gh issue view 52 --json number,state,stateReason,closedAt
number=52 state=CLOSED stateReason=COMPLETED closedAt=2026-11-21T02:11:54Z

gh pr list --state open --limit 1000
open PRs: 17 (#23-#39 Dependabot updates)

gh issue list --state open --limit 1000
open issues: 78 (#53-#130)
```

`git branch --list 'feature/wp-2.1-sandbox-resolver'` and the matching
`git ls-remote --heads origin` query returned no branches after cleanup. The earlier PR #149 state
is preserved in the repository history. Required branch-protection checks now also include
`Compatibility (ubuntu-latest)` and `Compatibility (windows-latest)`.

All 18 pull-request checks passed before merge (16 required). The first Windows Java check failed
only on the immediate Netty thread-termination assertion; `18eb9f7` bounded that wait, and the rerun
passed. Post-merge `main` runs passed: CI
[44693881031](https://github.com/woxlo1/DeployMC/actions/runs/44693881031), CodeQL
[44693880985](https://github.com/woxlo1/DeployMC/actions/runs/44693880985), and Scorecard
[44693881125](https://github.com/woxlo1/DeployMC/actions/runs/44693881125). Earlier WP-1.7 merge
evidence remains in the repository history.

## WP-2.1 verification (local, pre-merge)

These commands were run on 2026-11-20 on `feature/wp-2.1-sandbox-resolver` before PR #153 was merged:

```text
python tests/security/sandbox/generate_corpus.py
reject=2736 allow=29

$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii"
node tools/build/verify-all.cjs
PASS web
PASS java
PASS cli
PASS python
PASS spec
PASS i18n
PASS compat

.\gradlew.bat spotlessApply :core:test --tests '*Sandbox*' --console=plain --no-configuration-cache
BUILD SUCCESSFUL
16 tests: 15 passed, 1 skipped
```

The sandbox-only suite contains 3 corpus tests, 1 seeded fuzz test, and 12 resolver behavior tests.
The skipped test requires symlink creation, which this Windows host does not allow without elevation.
The full Gradle build in `verify-all.cjs` ran 181 Java tests with 0 failures, 0 errors, and 1 skipped
test. `DEPLOYMC_JAVA_ROOT` selected the existing ASCII junction so Gradle and Spotless saw one project
path; otherwise this host can create a second junction and fail Spotless with a path mismatch. The
PR check results and post-merge evidence are recorded in the next section.

### WP-2.1 PR and post-merge evidence

At PR head `9d52a85`, `gh pr checks 153 --watch --interval 30` ended with all checks passing. The
first Windows Java run had failed three assertions that used the configured root instead of the
canonical root; the tests were changed to use `resolver.root()`, and the rewritten history had the
same tree as the failed head (`git diff --stat d582408 HEAD` was empty). `Commit messages` had also
rejected the original docs commit for `footer must have leading blank line`; that message was
shortened. The explicit PR comment is at
<https://github.com/woxlo1/DeployMC/pull/153#issuecomment-7036766443>.

At merge commit `748bbc8`, all post-merge `main` workflows completed successfully:

```text
CI       44716375506  success
CodeQL   44716375542  success
Scorecard 44716375486 success
```

These are GitHub Actions run IDs, linked from [implementation status](implementation-status.md).
The scheduled fuzz workflow has not run on a schedule yet, and at that point no file API or server
process used `SandboxPath`; WP-2.2 later added `core.files` on top of the resolver.

## WP-2.2 verification (local and post-merge)

These commands were run on 2026-11-20 on `feature/wp-2.2-file-operations`:

```text
.\gradlew.bat spotlessApply :core:test --tests '*File*' --console=plain --no-configuration-cache
BUILD SUCCESSFUL
26 tests: 24 new WP-2.2 tests and 2 existing matching tests, all passed

.\gradlew.bat build verifyJava8 --console=plain --no-configuration-cache
BUILD SUCCESSFUL
205 Java tests: 0 failures, 0 errors, 1 skipped symlink test

node tools/i18n/check
i18n check passed: 0 error(s), 0 warning(s)

git diff --check
(no output)

$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii"
node tools/build/verify-all.cjs
PASS web
PASS java
PASS cli
PASS python
PASS spec
PASS i18n
PASS compat
```

The 24 new tests cover strong revisions, full and ranged reads, binary and CRLF preservation,
creation and directory conflicts, precondition and stale-revision rejection, streaming uploads and
limits, protected and rejected paths, confirmed recursive deletion, deletion caps, snapshot failure,
destructive-operation fail-closed behavior, move conflicts, concurrency, and deterministic crash
points before and after the atomic commit. The skipped test remains the WP-2.1 symlink test that
needs privileges unavailable on this host. At that stage no REST endpoint or transport handler
consumed `FileOperationsService`; WP-2.6 later added the file/validation REST adapter, still without
a running server or UI.

### WP-2.2 PR and post-merge evidence

At PR head `595fde0`, all required checks passed after the Linux concurrency test was updated to
accept either documented conflict reason. PR comments recorded the implementation, the CI
investigation, and the post-merge evidence:
<https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037691314>,
<https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037772338>, and
<https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7054409687>.

At merge commit `017c2ab`, all post-merge `main` workflows completed successfully:

```text
CI        44723836623  success
CodeQL    44723836580  success
Scorecard 44723836649  success
```

The local and remote `feature/wp-2.2-file-operations` branches were deleted after the merge, and
local `main` was left clean at `017c2ab`.

## WP-2.3 verification (local, pre-merge)

These commands were run on 2026-11-21 on `feature/wp-2.3-snapshot-store` before opening the
implementation PR:

```text
$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\deploymc-ascii"
.\gradlew.bat spotlessApply --console=plain --no-configuration-cache
BUILD SUCCESSFUL

node tools/build/verify-all.cjs
PASS web
PASS java
PASS cli
PASS python
PASS spec
PASS i18n
PASS compat

Java JUnit XML totals: 230 tests, 0 failures, 0 errors, 1 skipped
SnapshotStoreTest: 25 tests, 0 failures, 0 errors, 0 skipped
git diff --check
(no output)
```

The Java all-toolchain step ran `build verifyJava8 --console=plain --no-configuration-cache`, and the
single skipped test remains the WP-2.1 symlink test that needs privileges unavailable on this host.
The 25 snapshot tests cover format handling, canonical blob deduplication, index parent links,
revision and root validation, rejected paths, foreign-root requests, restore reversibility for files
and deletion markers, stale-target rejection, retention, GC guards and grace periods, verify/repair,
staging cleanup, concurrent capture, file-service integration, localized diagnostics, and the
single-instance data lock. A stale Spotless incremental cache from a different ASCII junction had to
be removed before formatting; no source file was changed by that cleanup. No REST endpoint, transport
handler, running server, UI, or in-game command consumes `SnapshotStore`.

### WP-2.3 PR and post-merge evidence

All PR checks passed at head `f0fd908`. Explicit verification comments were posted at
<https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055673480> and
<https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055770391>. Squash merge commit
`0425c814018091543929444042dcd6d885bd75d5` closed issue #52 as completed at
2026-11-21T02:11:54Z. At merge commit `0425c814`, all post-merge `main` workflows completed
successfully:

```text
CI        44854531337  success
CodeQL    44854531422  success
Scorecard 44854531350  success
```

The local and remote `feature/wp-2.3-snapshot-store` branches were deleted, and local `main` was left
clean at `0425c814`.

## WP-2.4 verification (local, pre-merge)

These commands were run on 2026-11-21 on `feature/wp-2.4-diff-engine` before opening the implementation
PR:

```text
$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\deploymc-ascii"
.\gradlew.bat :core:test --tests '*Diff*' --console=plain --no-configuration-cache
DiffEngineTest: 31 tests, 0 failures, 0 errors, 0 skipped

.\gradlew.bat spotlessApply --console=plain --no-configuration-cache
BUILD SUCCESSFUL

node tools/build/verify-all.cjs
PASS web
PASS java
PASS cli
PASS python
PASS spec
PASS i18n
PASS compat

Java JUnit XML totals: 261 tests, 0 failures, 0 errors, 1 skipped
Plugin JAR verification: 4492483 bytes, 2619 classes (0 versioned), max common bytecode 52
git diff --check
(no output)
```

The Java all-toolchain step ran `build verifyJava8 --console=plain --no-configuration-cache`, and the
single skipped test remains the WP-2.1 symlink test that needs privileges unavailable on this host.
The 31 focused tests cover the full normative evidence list: deterministic identical and empty
results, both sides of the 2 MiB boundary, preserved line endings, moved-block stability, YAML rename
and reorder, function-style pointer escaping, text fallback, word segments, JAR descriptor changes,
invalid and ZIP64 archives, and repeated-run JSON stability. The engine is not consumed by any REST
handler, transport route, running server, UI, or in-game command.

### WP-2.4 PR and post-merge evidence

All PR checks passed at head `1a01f54`. Explicit verification comments were posted at
<https://github.com/woxlo1/DeployMC/pull/163#issuecomment-7060316351> and
<https://github.com/woxlo1/DeployMC/pull/163#issuecomment-7060391484>. Squash merge commit
`80a3f0b7eb50718d85ccca3d4d5a4f71b1a97633` closed issue #53 as completed at
2026-11-21T09:06:23Z. At merge commit `80a3f0b`, all post-merge `main` workflows completed
successfully:

```text
CI        44887980566  success
CodeQL    44887980567  success
Scorecard 44887980590  success
```

The CI run includes the pinned Paper 26.3 smoke entry on Ubuntu and Windows. Verified GitHub state
after the merge: 77 open issues (#54-#130) and 17 open Dependabot PRs (#23-#39), tracked for triage by
#121. The local and remote `feature/wp-2.4-diff-engine` branches were deleted, and local `main` was
left clean at `80a3f0b`.

## WP-2.5 specification verification (local, pre-merge)

These commands were run on 2026-11-21 on `spec/wp-2.5-validation` before opening the specification PR:

```text
git diff --check
(no output)

cd tools/spec
npm run lint
npm test
OpenAPI, AsyncAPI, configuration example, and state-machine lint passed
14 tests, 0 failures, 0 cancelled, 0 skipped, 0 todo
```

The specification PR adds the normative validator contract, ADR-0016, validation error codes, and
status updates only. It adds no Java code and claims no validator implementation. It merged in PR
#165 at `6cd6015a141d8a108b7507a9f801b646679698cc`; all post-merge `main` workflows succeeded (CI
44890406029, CodeQL 44890406052, Scorecard 44890406037). The post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/165#issuecomment-7060731358>.

## WP-2.5 implementation verification (local, pre-merge)

These commands were run on 2026-11-21 on `feature/wp-2.5-validation`. Gradle commands ran through the
existing ASCII junction at `C:\Users\satos\AppData\Local\Temp\deploymc-ascii`:

```text
git diff --check
(no output, with a CRLF-to-LF normalization notice for one Japanese properties file)

.\gradlew.bat spotlessApply --console=plain --no-configuration-cache
BUILD SUCCESSFUL

.\gradlew.bat :core:test --tests '*ValidationCoreTest' --tests '*FileOperationsValidationTest'
--tests '*FormatValidatorsTest' --console=plain --no-configuration-cache
BUILD SUCCESSFUL; 27 tests, 0 failures, 0 errors

.\gradlew.bat build --console=plain --no-configuration-cache
BUILD SUCCESSFUL; JUnit XML totals: 288 tests, 0 failures, 0 errors, 1 skipped symlink test
Plugin JAR verification: 4567069 bytes, 2657 classes (0 versioned), max common bytecode 52

.\gradlew.bat verifyJava8 --console=plain --no-configuration-cache
BUILD SUCCESSFUL

node tools/i18n/check
i18n check passed: 0 error(s), 0 warning(s)

cd tools/spec && npm run lint
OpenAPI, AsyncAPI, configuration example, and state-machine lint passed
```

The 27 tests cover strict UTF-8 and NUL rejection, BOM offsets, inclusive input limits, deterministic
finding order and truncation, explicit unmatched results, path validation, registry precedence,
fail-closed validator failures, localized English/Japanese details, YAML duplicate keys, tabs, custom
tags, multiple documents, syntax positions, empty input and the code-point boundary, JSON syntax,
duplicate keys, depth, invalid UTF-8 and valid nested documents, the TOML profile with unsupported,
duplicate, and malformed cases, properties escapes, continuations, duplicate warnings and invalid
escapes, YAML alias/cycle and node boundaries, JSON scalar and array error pointers, properties path
validation, byte-preserving YAML scalar edits, write-time gate ordering for create/write/upload/move/
delete, immutable byte-array snapshots, bounded pre-validation reads, warning exposure, and repeated-run
determinism. The one-command `node tools/build/verify-all.cjs` then reported `PASS` for `web`, `java`,
`cli`, `python`, `spec`, `i18n`, and `compat`. D-008 was resolved by the owner on 2026-11-21 in
favour of one `validation.limit-exceeded` shape for every structural budget; the JSON depth path
still needs the WP-2.6 change.

## WP-2.5 implementation merge evidence

PR #166 merged to `main` at `9363e0c70c4666558959560fe8ca5fe58f80e920` and closed issue #54 as
completed. All 17 required pull-request checks passed before merge. Post-merge workflows on `main`
succeeded: CI
[44893521743](https://github.com/woxlo1/DeployMC/actions/runs/44893521743), CodeQL
[44893521769](https://github.com/woxlo1/DeployMC/actions/runs/44893521769), and Scorecard
[44893521898](https://github.com/woxlo1/DeployMC/actions/runs/44893521898). The explicit verification
comment is at <https://github.com/woxlo1/DeployMC/pull/166#issuecomment-7061084189>, and the
post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/166#issuecomment-7061152266>. The local and remote
`feature/wp-2.5-validation` branches were deleted; local `main` was left at `9363e0c`.

## WP-2.6 specification merge evidence

PR #168 merged the file/validation REST contract to `main` at
`8970728b7872ebe844c510144533485ba4b197ce`. The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/168#issuecomment-7061469819> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/168#issuecomment-7061542061>. Post-merge
workflows passed: CI [44896183648](https://github.com/woxlo1/DeployMC/actions/runs/44896183648),
CodeQL [44896183641](https://github.com/woxlo1/DeployMC/actions/runs/44896183641), and Scorecard
[44896183615](https://github.com/woxlo1/DeployMC/actions/runs/44896183615). The local and remote
`spec/wp-2.6-file-endpoints` branches were deleted after the evidence was posted.

## WP-2.6 file/validation adapter verification (local, pre-merge)

These commands were run on 2026-11-21 on `feature/wp-2.6-file-validation-endpoints`. Gradle commands
ran through the ASCII junction at `C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii`; the stale
`.gradle/configuration-cache` directory was removed before Spotless ran again.

```text
.\gradlew.bat spotlessApply --no-configuration-cache --console=plain
BUILD SUCCESSFUL

.\gradlew.bat :transport:test --tests '*ProblemDetailsTest' --tests '*FileApiHandlerTest'
--no-configuration-cache --console=plain
BUILD SUCCESSFUL; 14 tests, 0 failures, 0 errors

.\gradlew.bat :platform:bukkit:test --tests '*FileApiRuntimeTest'
--tests '*DeployMCHttpHandlerTest' --no-configuration-cache --console=plain
BUILD SUCCESSFUL; 8 tests, 0 failures, 0 errors

.\gradlew.bat build verifyJava8 --no-configuration-cache --console=plain
BUILD SUCCESSFUL; JUnit XML totals: 311 tests, 0 failures, 0 errors, 1 skipped symlink test
Plugin JAR verification: 4604278 bytes, 2665 classes (0 versioned), max common bytecode 52

node tools/i18n/check
i18n check passed: 0 error(s), 0 warning(s)

git diff --check
(no output)
```

The transport tests cover Problem serialization, create/list/read/range/write/move/delete/upload/
validate routes, ETag/`If-Match`, cursor tampering, recursive-delete confirmation, D-008 limit
mapping, localized findings, sandbox root rejection, traversal, and unsupported media types. The
Bukkit tests cover service construction from host configuration, snapshot-store close/reopen,
schema-maximum budgets, fail-closed snapshot-directory and sandbox-root settings, and exact file-route
delegation. A regression test caught and fixed a runtime bug that rejected schema-valid 2048 MiB
snapshot and 4096 MiB upload budgets. No running-server smoke test, E2E run, in-game `/deploymc`
execution, or Web UI browser check was performed after this wiring, and the full integration suite
has not run. The single provisioned token remains admin-equivalent until Phase 3 RBAC.

## WP-2.6 adapter merge evidence

PR #169 merged the adapters to `main` at
`08fe4245af2d2de474d644e71ca79339cc57dfd3`. The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/169#issuecomment-7062245147> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/169#issuecomment-7062327345>. Post-merge
workflows passed: CI [44901920780](https://github.com/woxlo1/DeployMC/actions/runs/44901920780),
CodeQL [44901920707](https://github.com/woxlo1/DeployMC/actions/runs/44901920707), and Scorecard
[44901920664](https://github.com/woxlo1/DeployMC/actions/runs/44901920664). The local and remote
`feature/wp-2.6-file-validation-endpoints` branches were deleted after the evidence was posted.

## WP-2.6 snapshot specification verification (local, pre-merge)

On 2026-11-21, the `spec/wp-2.6-snapshot-endpoints` branch added six `/api/v1/snapshots` operations
to `specification/api/openapi.yaml`: list, metadata, content, diff, restore, and prune. The contract
pins opaque `snap_` ids, quoted ETags, start-inclusive/end-exclusive ranges, host-derived restore
actors, protected-record prune invariants, path-scope checks for RBAC, and snapshot/diff error
mapping. It deliberately records that no adapter exists yet.

```text
npm run lint
OpenAPI, AsyncAPI, configuration example, and state-machine lint passed

npm test
14 tests, 0 failures
```

The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/170#issuecomment-7062418966>. PR #170 merged the contract to
`main` at `bf82e265742a36914423ff2f3d62612a4326945d`. The post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/170#issuecomment-7062501576>. Post-merge workflows passed:
CI [44903156530](https://github.com/woxlo1/DeployMC/actions/runs/44903156530), CodeQL
[44903156565](https://github.com/woxlo1/DeployMC/actions/runs/44903156565), and Scorecard
[44903156579](https://github.com/woxlo1/DeployMC/actions/runs/44903156579). The local and remote
`spec/wp-2.6-snapshot-endpoints` branches were deleted after the evidence was posted.

The contract stage claimed no adapter, contract test, running server, or UI check. The following
stage implements the adapter.

## WP-2.6 snapshot adapter verification (local, pre-merge)

These commands were run on 2026-11-22 on `feature/wp-2.6-snapshot-adapters`. Gradle commands ran
through the ASCII junction at `C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii`;
`DEPLOYMC_JAVA_ROOT` was set to the same path for the one-command verification.

```text
.\gradlew.bat spotlessApply :core:test :transport:test :platform:bukkit:test
--no-configuration-cache --console=plain
BUILD SUCCESSFUL

SnapshotApiHandlerTest: 12 tests, 0 failures, 0 errors, 0 skipped
SnapshotStoreTest: 28 tests, 0 failures, 0 errors, 0 skipped (3 new cases: verified content,
absent-revision restore conflict, and minimum-age manual-prune protection)
AuthenticationGateTest: 5 tests, 0 failures, 0 errors, 0 skipped (1 new identity case)
DeployMCHttpHandlerTest: 5 tests, 0 failures, 0 errors, 0 skipped (1 new snapshot routing case)
FileApiRuntimeTest: 4 tests, 0 failures, 0 errors, 0 skipped
FileApiHandlerTest: 12 tests, 0 failures, 0 errors, 0 skipped (1 new limit-clamp assertion)

.\gradlew.bat build verifyJava8 --no-configuration-cache --console=plain
BUILD SUCCESSFUL; JUnit XML totals: 328 tests, 0 failures, 0 errors, 1 skipped symlink test

node tools/i18n/check
i18n check passed: 0 error(s), 0 warning(s)

git diff --check
(no output)

$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii"
node tools/build/verify-all.cjs
PASS web
PASS java
PASS cli
PASS python
PASS spec
PASS i18n
PASS compat
```

Review-driven corrections were covered by the same run: absence is pinned under the store lock
during restore, records younger than `minAgeDays` are protected from path/id prune as well as
retention, `limit > 500` is clamped rather than rejected, `Accept-Language` q-values are honoured,
diff inputs are bounded before blobs are read, and internal failures are retryable.

The adapter keeps all six routes behind the bearer-token gate. The identity comes from the
authenticated Netty channel rather than a client header. Snapshot ids stay opaque, ETags are quoted,
ranges are start-inclusive and end-exclusive, restore uses the record's own path and the
authenticated actor, prune accepts one target and never starts GC, and error details never expose
host paths, tokens, or file content. No running-server smoke test, full integration suite, E2E run,
in-game `/deploymc` execution, or Web UI browser check was performed. The single provisioned token
remains admin-equivalent until Phase 3 RBAC.

## WP-2.6 snapshot adapter merge evidence

The explicit verification comment for head commit `8763082` is at
<https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072665699>. PR #172 squash-merged to
`main` at `136ce00ffc67b472872d8966306e29e1e5f36b39` on `2026-11-22T02:08:39Z`, and issue #55 closed
as completed at `2026-11-22T02:08:41Z`. The post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072756119>. Post-merge `main` workflows
passed: CI [44974693821](https://github.com/woxlo1/DeployMC/actions/runs/44974693821), CodeQL
[44974693864](https://github.com/woxlo1/DeployMC/actions/runs/44974693864), and Scorecard
[44974693855](https://github.com/woxlo1/DeployMC/actions/runs/44974693855). The local and remote
`feature/wp-2.6-snapshot-adapters` branches were deleted after the evidence was posted.

## PART 35 fixture stage 1 verification (local, pre-merge)

The coverage map is in `tests/fixtures/README.md`. The targeted Gradle clean build
`:tests:fixtures:plugins:deploymc-test-a:clean :tests:fixtures:plugins:deploymc-test-a:build` ran
through the ASCII junction with `--no-configuration-cache` and produced `deploymc-test-a-1.0.0.jar`
and `deploymc-test-a-1.1.0.jar`. ZIP inspection showed matching `plugin.yml` versions and
`fixture-message` config values, and class-byte inspection showed major 52 for both `main` and
`version110` outputs. After CI reported configuration-cache serialization failures, the descriptor
tasks were changed to use task-local values and `.\gradlew.bat build verifyJava8 --console=plain` was
rerun through the same junction with configuration cache enabled: `BUILD SUCCESSFUL` and the cache
entry was stored. No running-server, full-integration, E2E, Web UI, or in-game command execution was
performed. CI remains the merge authority.

## PART 35 fixture stage 1 merge evidence

The explicit verification comment for head commit `5f2a8be` is at
<https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073079151>, with the CI failure and fix
follow-up at <https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073148995>. PR #174
squash-merged to `main` at `bdcd64a6a329ce9c3c37a541ee850137d44b30d9` on `2026-11-22T02:56:30Z`. The
post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073263008>. Post-merge `main` workflows
passed: CI [44978349816](https://github.com/woxlo1/DeployMC/actions/runs/44978349816), CodeQL
[44978349824](https://github.com/woxlo1/DeployMC/actions/runs/44978349824), and Scorecard
[44978349870](https://github.com/woxlo1/DeployMC/actions/runs/44978349870). The local and remote
`feature/issue-115-plugin-fixtures` branches were deleted after the evidence was posted. Issue #115
remains open for the remaining PART 35 stages.

## PART 35 fixtures #175-#178 merge evidence

The follow-up PRs were merged after all required checks passed. Each local build used the ASCII
junction and `node tools/build/verify-all.cjs` reported PASS for web, java, cli, python, spec, i18n,
and compat. No running-server, harness, timeout, validator, full-integration, E2E, Web UI, or
in-game command execution was performed for these fixtures.

- PR #175 recorded the stage-1 evidence at `a5ca87345b213838f0aa7f39135390f1d4ac4d81` on
  `2026-11-22T03:12:22Z`; [verification](https://github.com/woxlo1/DeployMC/pull/175#issuecomment-7073361203)
  and [evidence](https://github.com/woxlo1/DeployMC/pull/175#issuecomment-7073504322). Post-merge
  workflows passed: CI [44979557264](https://github.com/woxlo1/DeployMC/actions/runs/44979557264),
  CodeQL [44979557228](https://github.com/woxlo1/DeployMC/actions/runs/44979557228), Scorecard
  [44979557219](https://github.com/woxlo1/DeployMC/actions/runs/44979557219).
- PR #176 added the source-built `DeployMCTestBrokenEnable` fixture at
  `7c2100e5663c68becc31110d1f4c645939241e60` on `2026-11-22T03:33:06Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/176#issuecomment-7073565824) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/176#issuecomment-7073646436). Post-merge
  workflows passed: CI [44981158073](https://github.com/woxlo1/DeployMC/actions/runs/44981158073),
  CodeQL [44981158144](https://github.com/woxlo1/DeployMC/actions/runs/44981158144), Scorecard
  [44981158056](https://github.com/woxlo1/DeployMC/actions/runs/44981158056).
- PR #177 added the source-built `DeployMCTestBrokenDescriptor` fixture at
  `250804358a3c99a8a623bc339423201ccfa7d09c` on `2026-11-22T03:44:09Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/177#issuecomment-7073702671) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/177#issuecomment-7073790173). Post-merge
  workflows passed: CI [44981967425](https://github.com/woxlo1/DeployMC/actions/runs/44981967425),
  CodeQL [44981967564](https://github.com/woxlo1/DeployMC/actions/runs/44981967564), Scorecard
  [44981967446](https://github.com/woxlo1/DeployMC/actions/runs/44981967446).
- PR #178 added the source-built `DeployMCTestSlowEnable` fixture at
  `a034352bed3b8a47d4daf5f15aaf896223ad10d0` on `2026-11-22T03:56:16Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/178#issuecomment-7073841525) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/178#issuecomment-7073916898). Post-merge
  workflows passed: CI [44982831143](https://github.com/woxlo1/DeployMC/actions/runs/44982831143),
  CodeQL [44982831147](https://github.com/woxlo1/DeployMC/actions/runs/44982831147), Scorecard
  [44982831179](https://github.com/woxlo1/DeployMC/actions/runs/44982831179).

The local and remote branches `docs/issue-115-fixture-evidence`,
`feature/issue-115-broken-enable-fixture`, `feature/issue-115-broken-descriptor-fixture`, and
`feature/issue-115-slow-enable-fixture` were deleted after evidence was posted.

## PART 35 fixtures #179-#182 merge evidence

The follow-up PRs were merged after all required checks passed. Each local verification used the
ASCII junction and `node tools/build/verify-all.cjs` reported PASS for web, java, cli, python, spec,
i18n, and compat. No running-server, harness, timeout, validator, full-integration, E2E, Web UI, or
in-game command execution was performed for these fixtures. PR #179 was documentation-only.

- PR #179 recorded catch-up evidence at `a8868d4bb5e0d9496e9bc2569cc2964da8d04e57` on
  `2026-11-22T04:07:25Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/179#issuecomment-7073956949) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/179#issuecomment-7074018596). Post-merge
  workflows passed: CI [44983645507](https://github.com/woxlo1/DeployMC/actions/runs/44983645507),
  CodeQL [44983645437](https://github.com/woxlo1/DeployMC/actions/runs/44983645437), Scorecard
  [44983645469](https://github.com/woxlo1/DeployMC/actions/runs/44983645469).
- PR #180 added the source-built `DeployMCTestDependency` fixture at
  `4bcf20f47e0fc886f9a1177ee0d11346d0ca6774` on `2026-11-22T04:16:51Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/180#issuecomment-7074056587) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/180#issuecomment-7074122174). Post-merge
  workflows passed: CI [44984348108](https://github.com/woxlo1/DeployMC/actions/runs/44984348108),
  CodeQL [44984348196](https://github.com/woxlo1/DeployMC/actions/runs/44984348196), Scorecard
  [44984348143](https://github.com/woxlo1/DeployMC/actions/runs/44984348143).
- PR #181 aligned the conflicting-library fixture identity at
  `fd92cd015cd5dcf80e0d1feaa9f5b3bf939a40a6` on `2026-11-22T04:38:11Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074199434) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074321603). A commit-message
  length failure and a temporary Maven Central 429 during CodeQL were resolved with the tree
  unchanged; [CI fix](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074235950) and
  [retry](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074255497) record both. Post-merge
  workflows passed: CI [44985927120](https://github.com/woxlo1/DeployMC/actions/runs/44985927120),
  CodeQL [44985927137](https://github.com/woxlo1/DeployMC/actions/runs/44985927137), Scorecard
  [44985927106](https://github.com/woxlo1/DeployMC/actions/runs/44985927106).
- PR #182 added the source-built `DeployMCTestLogNoise` fixture at
  `9b20b366ebf29f361d106d1fa056dd901f344b11` on `2026-11-22T04:50:09Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/182#issuecomment-7074362365) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/182#issuecomment-7074443419). Post-merge
  workflows passed: CI [44986778917](https://github.com/woxlo1/DeployMC/actions/runs/44986778917),
  CodeQL [44986778940](https://github.com/woxlo1/DeployMC/actions/runs/44986778940), Scorecard
  [44986779134](https://github.com/woxlo1/DeployMC/actions/runs/44986779134).
- PR #183 recorded merged-stage evidence for PRs #179-#182 at
  `9fac5f1a45a14a557717d34bbe749864a06c09aa` on `2026-11-22T05:06:04Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074479712),
  [commit-message fix](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074521401), and
  [evidence](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074588509). Post-merge
  workflows passed: CI [44987917059](https://github.com/woxlo1/DeployMC/actions/runs/44987917059),
  CodeQL [44987917093](https://github.com/woxlo1/DeployMC/actions/runs/44987917093), Scorecard
  [44987917097](https://github.com/woxlo1/DeployMC/actions/runs/44987917097).
- PR #184 added the source-built wrong-platform fixture at
  `4819195bea80322ae0086621a5f62f6622e2173c` on `2026-11-22T05:17:24Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/184#issuecomment-7074637223) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/184#issuecomment-7074691718). Post-merge
  workflows passed: CI [44988758023](https://github.com/woxlo1/DeployMC/actions/runs/44988758023),
  CodeQL [44988758031](https://github.com/woxlo1/DeployMC/actions/runs/44988758031), Scorecard
  [44988757990](https://github.com/woxlo1/DeployMC/actions/runs/44988757990).
- PR #185 added the versioned per-OS traversal corpus expectations at
  `3b85de8f9249e6049b2c2ea0b742c03600213184` on `2026-11-22T05:35:13Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/185#issuecomment-7074806104) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/185#issuecomment-7074871792). Post-merge
  workflows passed: CI [44990052609](https://github.com/woxlo1/DeployMC/actions/runs/44990052609),
  CodeQL [44990052604](https://github.com/woxlo1/DeployMC/actions/runs/44990052604), Scorecard
  [44990052561](https://github.com/woxlo1/DeployMC/actions/runs/44990052561).
- PR #186 recorded merged-stage evidence for PRs #183-#185 at
  `cfd47b6e365dcd74518d5c51093538fac7a17662` on `2026-11-22T05:55:58Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7074948038),
  [commit-message fix](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7075001061), and
  [evidence](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7075066136). Post-merge
  workflows passed: CI [44991495942](https://github.com/woxlo1/DeployMC/actions/runs/44991495942),
  CodeQL [44991495929](https://github.com/woxlo1/DeployMC/actions/runs/44991495929), Scorecard
  [44991495954](https://github.com/woxlo1/DeployMC/actions/runs/44991495954).
- PR #187 added deterministic JWT vectors and a localhost mock JWKS server at
  `ce4fdc7db3742c17f294813e53961eea98f02583` on `2026-11-22T06:13:36Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/187#issuecomment-7075173934) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/187#issuecomment-7075269244). Post-merge CI
  [44992769433](https://github.com/woxlo1/DeployMC/actions/runs/44992769433) and Scorecard
  [44992769504](https://github.com/woxlo1/DeployMC/actions/runs/44992769504) passed; CodeQL
  [44992769372](https://github.com/woxlo1/DeployMC/actions/runs/44992769372) first failed during
  autobuild because Maven Central returned HTTP 429, and a failed-job rerun passed.
- PR #189 added manifest-pinned hostile archive and YAML generators at
  `49f300af83b4ddee565bad4e57117963f5ac6aaa` on `2026-11-22T06:44:51Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/189#issuecomment-7075468913) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/189#issuecomment-7075543887). Post-merge
  workflows passed: CI [44995117396](https://github.com/woxlo1/DeployMC/actions/runs/44995117396),
  CodeQL [44995117319](https://github.com/woxlo1/DeployMC/actions/runs/44995117319), Scorecard
  [44995117358](https://github.com/woxlo1/DeployMC/actions/runs/44995117358). ZIP reader expectations
  are static source review; no product archive or YAML validator was exercised.
- PR #190 recorded docs-only catch-up evidence at
  `49a937516427c5dfae8986503a98aa1de4011f03` on `2026-11-22T09:42:04Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/190#issuecomment-7075562899) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/190#issuecomment-7077351053). All required
  checks passed. Post-merge workflows passed: CI
  [45008817063](https://github.com/woxlo1/DeployMC/actions/runs/45008817063), CodeQL
  [45008817174](https://github.com/woxlo1/DeployMC/actions/runs/45008817174), Scorecard
  [45008817074](https://github.com/woxlo1/DeployMC/actions/runs/45008817074).
- PR #191 added manifest-pinned log corpora at
  `2a253a1fbb228729e204bfbfb2bde486dd440e77` on `2026-11-22T09:57:14Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/191#issuecomment-7077440487) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/191#issuecomment-7077518318). Six Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Post-merge workflows passed: CI
  [45010024263](https://github.com/woxlo1/DeployMC/actions/runs/45010024263), CodeQL
  [45010024232](https://github.com/woxlo1/DeployMC/actions/runs/45010024232), Scorecard
  [45010024242](https://github.com/woxlo1/DeployMC/actions/runs/45010024242). No product console
  consumer, server, Web UI, or renderer was exercised.
- PR #192 recorded docs-only catch-up evidence at
  `211e57f54cd00e15fff187bccf29e24dca6399b4` on `2026-11-22T10:06:53Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/192#issuecomment-7077541582) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/192#issuecomment-7077623183). All required
  checks passed. Post-merge workflows passed: CI
  [45010825570](https://github.com/woxlo1/DeployMC/actions/runs/45010825570), CodeQL
  [45010825571](https://github.com/woxlo1/DeployMC/actions/runs/45010825571), Scorecard
  [45010825633](https://github.com/woxlo1/DeployMC/actions/runs/45010825633).
- PR #193 added manifest-pinned config corpora at
  `2b6d0f54cf69f32bfaa93b996914c434a53d0531` on `2026-11-22T10:26:30Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/193#issuecomment-7077762217) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/193#issuecomment-7077835172). Four Python tests
  and one Java test passed locally and in PR CI on Ubuntu and Windows; full local toolchain
  verification passed. Post-merge workflows passed: CI
  [45012455730](https://github.com/woxlo1/DeployMC/actions/runs/45012455730), CodeQL
  [45012455726](https://github.com/woxlo1/DeployMC/actions/runs/45012455726), Scorecard
  [45012455722](https://github.com/woxlo1/DeployMC/actions/runs/45012455722). No server or host
  configuration was read.
- PR #194 recorded docs-only catch-up evidence at
  `706adff74070bfdda38f9555a7bfac421cad5716` on `2026-11-22T10:37:40Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/194#issuecomment-7077872089) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/194#issuecomment-7077950671). All required
  checks passed. Post-merge workflows passed: CI
  [45013368573](https://github.com/woxlo1/DeployMC/actions/runs/45013368573), CodeQL
  [45013368614](https://github.com/woxlo1/DeployMC/actions/runs/45013368614), Scorecard
  [45013368556](https://github.com/woxlo1/DeployMC/actions/runs/45013368556).
- PR #195 added generated large directory trees at
  `3087abcaecadbebc197f0e0ef35c3a132b467493` on `2026-11-22T10:51:15Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/195#issuecomment-7078017502) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/195#issuecomment-7078102376). Four Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Post-merge workflows passed: CI
  [45014437863](https://github.com/woxlo1/DeployMC/actions/runs/45014437863), CodeQL
  [45014437845](https://github.com/woxlo1/DeployMC/actions/runs/45014437845), Scorecard
  [45014437919](https://github.com/woxlo1/DeployMC/actions/runs/45014437919). Generated output stays
  in ignored or temporary directories; no listing API, benchmark, server, or UI was exercised.
- PR #196 recorded docs-only catch-up evidence at
  `289b9a4921378b799c9895963033b65112c35a8c` on `2026-11-22T11:01:31Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/196#issuecomment-7078138567) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/196#issuecomment-7078211932). All required
  checks passed. Post-merge workflows passed: CI
  [45015259954](https://github.com/woxlo1/DeployMC/actions/runs/45015259954), CodeQL
  [45015259957](https://github.com/woxlo1/DeployMC/actions/runs/45015259957), Scorecard
  [45015259900](https://github.com/woxlo1/DeployMC/actions/runs/45015259900).
- PR #197 added cross-implementation filter vectors at
  `9b7b5eecf33a63cc25f77de7316fe67eaa641df2` on `2026-11-22T11:14:35Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/197#issuecomment-7078276953) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/197#issuecomment-7078352425). Seven Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Post-merge workflows passed: CI
  [45016345367](https://github.com/woxlo1/DeployMC/actions/runs/45016345367), CodeQL
  [45016345462](https://github.com/woxlo1/DeployMC/actions/runs/45016345462), Scorecard
  [45016345537](https://github.com/woxlo1/DeployMC/actions/runs/45016345537). No product filter
  parser consumes the manifest and no cross-implementation parity is claimed.

The local and remote branches `docs/issue-115-evidence-catchup`,
`feature/issue-115-dependency-fixture`, `feature/issue-115-conflicting-libs-alignment`,
`feature/issue-115-log-noise-fixture`, `docs/issue-115-fixture-evidence-catchup`,
`feature/issue-115-wrong-platform-fixture`, `feature/issue-115-traversal-os-expectations`,
`docs/issue-115-evidence-catchup-185`, `docs/issue-115-evidence-catchup-187`,
`test/jwt-vectors-mock-jwks`, `test/hostile-input-fixtures`, `docs/issue-115-evidence-catchup-189`,
`test/log-corpora-fixtures`, `docs/issue-115-evidence-catchup-191`,
`test/config-corpora-fixtures`, `docs/issue-115-evidence-catchup-193`,
`test/large-tree-fixtures`, `docs/issue-115-evidence-catchup-195`, and
`test/filter-vector-fixtures` were deleted after evidence was posted. The
`docs/issue-115-evidence-catchup-197` branch is temporary for this final evidence update.
Issue #115 is complete; final closure evidence is recorded in the issue.

## PART 33 algorithm regression suites (issue #116)

Three reviewed PRs added 60 dedicated PART 33 tests. Each PR has a Japanese verification comment,
and all 18 required checks passed before merge. Branches that fell behind `main` were rebased,
re-verified, and force-pushed with lease before merging. No product code, CI, build files,
documentation, or user-facing strings changed in those PRs.

- PR #199 added 24 file-safety tests (sandbox 8, atomic write 9, YAML/archive 7), merged at
  `0b831507233d007ecb1e65ccf3645d99e3e0445a` on `2026-11-23T03:55:49Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/199#issuecomment-7091088026) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/199#issuecomment-7091187865). All 18 required
  checks passed. Post-merge workflows: CI
  [45108813174](https://github.com/woxlo1/DeployMC/actions/runs/45108813174), CodeQL
  [45108813105](https://github.com/woxlo1/DeployMC/actions/runs/45108813105), Scorecard
  [45108813125](https://github.com/woxlo1/DeployMC/actions/runs/45108813125).
- PR #200 added 16 runtime-limit tests (snapshot GC 7, log attribution 4, rate limit 5), merged at
  `98b6b79c900502bcdb659c59565a1788d8f7a157` on `2026-11-23T04:20:24Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/200#issuecomment-7091107868) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/200#issuecomment-7091552631). The first merge
  attempt was rejected because #199 had advanced `main`; the branch was rebased and re-verified
  (35 core and 5 transport contract-regression tests PASSED). Post-merge workflows: CI
  [45111254553](https://github.com/woxlo1/DeployMC/actions/runs/45111254553), CodeQL
  [45111254527](https://github.com/woxlo1/DeployMC/actions/runs/45111254527), Scorecard
  [45111254520](https://github.com/woxlo1/DeployMC/actions/runs/45111254520).
- PR #201 added 20 auth/RBAC contract tests (JWT 8, RBAC 7, deployment recovery 5), merged at
  `5d279c6bd2ed1a681ebed7ef0657e85039b72633` on `2026-11-23T04:25:47Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/201#issuecomment-7091132575) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/201#issuecomment-7091634008). It was rebased
  onto the #199 and #200 merges and re-verified (55 core and 5 transport contract-regression tests PASSED).
  Post-merge workflows: CI [45111799148](https://github.com/woxlo1/DeployMC/actions/runs/45111799148),
  CodeQL [45111799132](https://github.com/woxlo1/DeployMC/actions/runs/45111799132), Scorecard
  [45111799194](https://github.com/woxlo1/DeployMC/actions/runs/45111799194).

Implemented boundaries were exercised against real code: `SandboxResolver`, `FileOperationsService`,
`YamlValidator`/`ValidatorRegistry`, `DiffEngine`/`DiffLimits`, `SnapshotStore`, the bounded
WebSocket queue, and the committed JWT, RBAC, and state-machine artifacts. Algorithms without a
product implementation were validated only as specification/fixture contracts and are recorded as
`NOT IMPLEMENTED`: existing non-NFC filename byte preservation, fstat on opened descriptors, OS
file locks, audit write events, `file.changed`, startup temp cleanup, archive path/symlink/collision
and total-size/ratio checks, product JWT verification, RBAC evaluation, deployment engine execution,
log attribution consumers, HTTP token buckets, `console.gap`, and slow-consumer close. No parity or
support claim is made. No server, harness full run, full integration suite, E2E, Web UI, or in-game
command consumed the suites. Localization was not changed because no user-facing strings were added.

The local and remote branches `test/issue-116-file-safety`, `test/issue-116-runtime-limits`, and
`test/issue-116-auth-rbac` were deleted after evidence was posted. The
`docs/issue-116-evidence-catchup` branch is temporary for this final evidence update.

## PART 36 observability baseline (issue #117)

Five stages delivered the doctor, structured logging, opt-in metrics, self-protection, Web panel, and
Bukkit host wiring. Issue #117 was closed prematurely at `2026-11-23T05:37:26Z` after PR #205; it was
reopened at `2026-11-23T05:48:28Z` with
[comment 7092748466](https://github.com/woxlo1/DeployMC/issues/117#issuecomment-7092748466) and kept
open through PR #207. Each implementation PR has a Japanese verification comment and a Japanese
post-merge evidence comment. All required PR checks passed before merge, and post-merge CI, CodeQL,
and Scorecard passed on every final merge commit.

- PR #203, normative contract, merged at `072feda50851e0fd83f3e4fe3fd3f814dcf54f2a` on
  `2026-11-23T05:03:48Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/203#issuecomment-7092311548). Locally,
  `npm run lint` and `npm test` in `tools/spec` passed. Post-merge: CI
  [45115451116](https://github.com/woxlo1/DeployMC/actions/runs/45115451116), CodeQL
  [45115451110](https://github.com/woxlo1/DeployMC/actions/runs/45115451110), Scorecard
  [45115451108](https://github.com/woxlo1/DeployMC/actions/runs/45115451108).
- PR #204, Web doctor panel, merged at `2f3abfc29fa30fbef167eb6789298482377d4ee5` on
  `2026-11-23T05:24:38Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/204#issuecomment-7092483762). Locally,
  `pnpm lint`, `pnpm format:check`, `pnpm test` (14 tests), and `pnpm build` passed. Post-merge: CI
  [45117597970](https://github.com/woxlo1/DeployMC/actions/runs/45117597970), CodeQL
  [45117598002](https://github.com/woxlo1/DeployMC/actions/runs/45117598002), Scorecard
  [45117597912](https://github.com/woxlo1/DeployMC/actions/runs/45117597912).
- PR #205, `core.doctor`, merged at `7555c3d3a3de58ca296e7cea207789dd7bb222cf` on
  `2026-11-23T05:37:23Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/205#issuecomment-7092622290). Focused core
  tests passed locally. Post-merge: CI
  [45118937861](https://github.com/woxlo1/DeployMC/actions/runs/45118937861), CodeQL
  [45118937712](https://github.com/woxlo1/DeployMC/actions/runs/45118937712), Scorecard
  [45118937628](https://github.com/woxlo1/DeployMC/actions/runs/45118937628).
- PR #206, transport observability and self-protection, merged at
  `d42f5d2aa357d47bb31fad103c83e8f3bb871718` on `2026-11-23T05:43:15Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/206#issuecomment-7092731636). The full
  `:transport:test` task passed 102 tests, and `ExecutorWatchdogTest.acknowledgementPreventsAStallRecord()`
  passed 10/10 repetitions after a timeout fix. Post-merge: CI
  [45119539417](https://github.com/woxlo1/DeployMC/actions/runs/45119539417), CodeQL
  [45119539475](https://github.com/woxlo1/DeployMC/actions/runs/45119539475), Scorecard
  [45119539516](https://github.com/woxlo1/DeployMC/actions/runs/45119539516).
- PR #207, Bukkit host wiring, rebase-merged at `b882f95fcdb324b7de7d0f69201b0bf3e88283a0` on
  `2026-11-23T10:00:33Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/207#issuecomment-7097261754),
  [commit split](https://github.com/woxlo1/DeployMC/pull/207#issuecomment-7097297218), and
  [post-merge evidence](https://github.com/woxlo1/DeployMC/pull/207#issuecomment-7097457796). The
  owner requested reviewable commits, so the single implementation commit was split into five logical
  Conventional Commits with an identical final tree; a later message-only rewrite fixed the
  `footer-leading-blank` commitlint failure. The five commits remain individually on `main`:
  `480da8c`, `b7c6d91`, `85059ba`, `7f6f3c2`, and `b882f95`. Locally, `.\gradlew.bat
  :platform:bukkit:test --console=plain --no-configuration-cache`, `.\gradlew.bat spotlessApply`,
  `.\gradlew.bat spotlessCheck :platform:bukkit:test verifyJava8 --console=plain
  --no-configuration-cache`, `node tools/i18n/check`, and `git diff --check` all passed. Post-merge:
  CI [45152141284](https://github.com/woxlo1/DeployMC/actions/runs/45152141284), CodeQL
  [45152141084](https://github.com/woxlo1/DeployMC/actions/runs/45152141084), Scorecard
  [45152141128](https://github.com/woxlo1/DeployMC/actions/runs/45152141128).

Final consolidated local verification on the merged tree ran `node tools/build/verify-all.cjs` and
reported `PASS` for all seven toolchains: `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`.
The current Gradle JUnit XML reports 473 Java tests with 0 failures, 0 errors, and 1 skipped symlink
test. `git diff --check` produced no output and exited 0.

Verified boundaries include the authenticated redacted doctor route, `DoctorService` inputs and
redaction, fail-closed host observability config, `bindPortOwnedByHost(true)`, JSON/plain request
logger selection, opt-in authenticated metrics dispatch, the executor watchdog, the Web doctor
panel build, and the 13-check localized `/deploymc doctor` report. Not verified: a running server,
a Bukkit mock, browser rendering, E2E, the full integration suite, or an in-game command execution.
The unbundled PART 36 algorithms remain specification or fixture contracts; no support tier, parity,
or running-product claim is made.

## WP-3.1 auth framework (issue #56)

PR [#222](https://github.com/woxlo1/DeployMC/pull/222) completed the WP-3.1 request-level auth
framework in two reviewable Conventional Commits and was rebase-merged at
`2026-11-24T10:19:27Z`. Both commits remain on `main`: `41b6fee` added the core boundary and
`1ba834b` wired the transport. Issue #56 stayed open through the implementation merge; this final
evidence PR carries `Closes #56`.

Verified code paths include the fail-closed filter for a missing authenticator, malformed request,
null result, and authenticator exception; immutable `AuthenticationRequest`, `Identity` claims, and
`AuthContext` attributes with explicit bounds; request-id-bound context propagation into HTTP handlers
and WebSocket sessions without thread-local identity; 401 mapping for authentication failures; and
uniform detail-free 403 `rbac.denied` responses for `AuthorizationDeniedException`. `/healthz` and
`/readyz` remain the only unauthenticated endpoints. EN and JA `rbac.denied` strings were added and
checked by the i18n tooling.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | Success; base `e6491a9` unchanged before merge |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| Local `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 1s` |
| Local `git diff --check` | Success, no output |
| Merged-tree JUnit XML | 495 tests, 0 failures, 0 errors, 1 skipped symlink test; 22 net tests above the 473-test baseline |
| PR required checks | 18/18 pass; CodeQL also pass |
| Japanese pre-merge verification | [comment 7128612929](https://github.com/woxlo1/DeployMC/pull/222#issuecomment-7128612929) |
| Japanese post-merge evidence | [comment 7128703146](https://github.com/woxlo1/DeployMC/pull/222#issuecomment-7128703146) |
| Post-merge CI | Run [45373691900](https://github.com/woxlo1/DeployMC/actions/runs/45373691900), success at `1ba834b` |
| Post-merge CodeQL | Run [45373691771](https://github.com/woxlo1/DeployMC/actions/runs/45373691771), success at `1ba834b` |
| Post-merge Scorecard | Run [45373691760](https://github.com/woxlo1/DeployMC/actions/runs/45373691760), success at `1ba834b` |

This is server-free unit and embedded-socket evidence. No running Minecraft server, Bukkit mock,
browser, E2E run, full integration suite, or in-game command exercised WP-3.1. No RBAC engine exists
yet (WP-3.4), so `AuthorizationDeniedException` is only the framework's uniform 403 signal. WP-3.2
later added the Cloudflare verifier recorded above. The temporary implementation branch
`feature/auth-56-framework` was retained until the WP-3.1 final evidence PR merged.

## WP-3.2 Cloudflare Access JWT verifier (issue #57)

WP-3.2 is complete. [PR #224](https://github.com/woxlo1/DeployMC/pull/224) merged the
`core.auth.cloudflare` verifier and its product vector tests at `d4a1576` on 2026-11-24T11:16:01Z.
[PR #226](https://github.com/woxlo1/DeployMC/pull/226) merged the Bukkit startup wiring, transport
mapping, doctor diagnostics, configuration/schema alignment, Web parser update, and CI Python setup
at `d075646` on 2026-11-25T05:03:37Z. Both were rebase-merged so their Conventional Commits remain on
`main`. This final evidence PR closes issue #57.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | Success; base unchanged before each merge |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| Local `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| Local `git diff --check` | Success, no output |
| Merged-tree JUnit XML | 516 tests, 0 failures, 0 errors, 1 skipped symlink test; 21 net tests above the WP-3.1 baseline |
| JWT fixture contract | 11 vectors and 3 keys pass through the product `CloudflareJwtVerifierTest` with a localhost mock JWKS server |
| PR required checks | 18/18 pass for PR #226; required checks for PR #224 also pass |
| Japanese pre-merge verification | [comment 7129805112](https://github.com/woxlo1/DeployMC/pull/224#issuecomment-7129805112), [comment 7153406425](https://github.com/woxlo1/DeployMC/pull/226#issuecomment-7153406425) |
| Japanese post-merge evidence | [comment 7152862204](https://github.com/woxlo1/DeployMC/pull/224#issuecomment-7152862204), [comment 7153474449](https://github.com/woxlo1/DeployMC/pull/226#issuecomment-7153474449) |
| Post-merge CI at `d4a1576` / `d075646` | [45382604464](https://github.com/woxlo1/DeployMC/actions/runs/45382604464), [45550945517](https://github.com/woxlo1/DeployMC/actions/runs/45550945517), success |
| Post-merge CodeQL at `d4a1576` / `d075646` | [45382604197](https://github.com/woxlo1/DeployMC/actions/runs/45382604197), [45550945474](https://github.com/woxlo1/DeployMC/actions/runs/45550945474), success |
| Post-merge Scorecard at `d4a1576` / `d075646` | [45382604232](https://github.com/woxlo1/DeployMC/actions/runs/45382604232), [45550945589](https://github.com/woxlo1/DeployMC/actions/runs/45550945589), success |

The verifier reads only `Cf-Access-Jwt-Assertion`, accepts RS256 with a required `kid`, validates
issuer, audience, expiry, not-before, and issued-at with bounded skew, and never uses
`Cf-Access-Authenticated-User-Email` as an identity source. JWKS access is HTTPS-only except loopback
fixtures, has bounded body/ETag/timeout, ETag revalidation, a minimum refresh interval, bounded
stale-while-error, and fail-closed unavailability. Diagnostics expose only closed rejection codes and
counts. Evidence is server-free, embedded-socket, and localhost-mock-JWKS only: no running Minecraft
server, Bukkit mock, browser, E2E run, full integration suite, or in-game command exercised WP-3.2.
Real Cloudflare compatibility and plan-specific guidance remain unclaimed until D-002 is resolved.
WP-3.4 RBAC still does not make Cloudflare JWT identities admin-equivalent, so the REST doctor route
stays host-only.

## WP-3.3 full API tokens and one-time-token modes (issue #58)

WP-3.3 is complete. [PR #228](https://github.com/woxlo1/DeployMC/pull/228) merged the normative
token contract at `72bddd2` on 2026-11-25T05:48:26Z,
[PR #229](https://github.com/woxlo1/DeployMC/pull/229) merged the core token lifecycle and auth
enforcement at `8056492` on 2026-11-25T06:09:48Z, and
[PR #230](https://github.com/woxlo1/DeployMC/pull/230) rebase-merged the host and console wiring at
`49c544e` on 2026-11-25T06:46:37Z. All three PRs were rebase-merged so their Conventional Commits
remain on `main`. [PR #231](https://github.com/woxlo1/DeployMC/pull/231) closed issue #58.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | Success; base unchanged immediately before each merge |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| Local `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, 75 actionable tasks up-to-date |
| Local `git diff --check` | Success, no output |
| Local `npm run lint` and `npm test` in `tools/spec` | Success; 19 specification tests, 0 failed |
| Merged-tree JUnit XML | 544 tests, 0 failures, 0 errors, 1 skipped symlink test; 28 net tests above the WP-3.2 baseline |
| PR required checks | 18/18 pass for each of PR #228, PR #229, and PR #230 |
| Japanese pre-merge verification | [comment 7154152926](https://github.com/woxlo1/DeployMC/pull/228#issuecomment-7154152926), [comment 7154500726](https://github.com/woxlo1/DeployMC/pull/229#issuecomment-7154500726), [comment 7155139976](https://github.com/woxlo1/DeployMC/pull/230#issuecomment-7155139976) |
| Japanese post-merge evidence | [comment 7154220471](https://github.com/woxlo1/DeployMC/pull/228#issuecomment-7154220471), [comment 7154588415](https://github.com/woxlo1/DeployMC/pull/229#issuecomment-7154588415), [comment 7155206157](https://github.com/woxlo1/DeployMC/pull/230#issuecomment-7155206157) |
| Post-merge CI at `72bddd2` / `8056492` / `49c544e` | [45556112732](https://github.com/woxlo1/DeployMC/actions/runs/45556112732), [45558568411](https://github.com/woxlo1/DeployMC/actions/runs/45558568411), [45563118640](https://github.com/woxlo1/DeployMC/actions/runs/45563118640), success |
| Post-merge CodeQL at `72bddd2` / `8056492` / `49c544e` | [45556112699](https://github.com/woxlo1/DeployMC/actions/runs/45556112699), [45558568270](https://github.com/woxlo1/DeployMC/actions/runs/45558568270), [45563118631](https://github.com/woxlo1/DeployMC/actions/runs/45563118631), success |
| Post-merge Scorecard at `72bddd2` / `8056492` / `49c544e` | [45556112758](https://github.com/woxlo1/DeployMC/actions/runs/45556112758), [45558568259](https://github.com/woxlo1/DeployMC/actions/runs/45558568259), [45563118649](https://github.com/woxlo1/DeployMC/actions/runs/45563118649), success |

The token contract stores only a SHA-256 digest of the complete 256-bit random secret and records
optional declaration-order scopes, revocation, and last-used time. Core writes use temporary files,
target re-read/byte comparison, atomic replace, and hard-link collision refusal. Revocation is
checked before expiry, last-used persistence failure is retryable `internal.error`, and transport
mappings are closed and localized. The `local-onetime` mode keeps one token in memory, prints it once,
requires a loopback bind unless explicitly overridden, bounds TTL and attempts, burns after repeated
failures, and has no fallback to another auth mode. Console create/revoke/list commands clamp TTL,
validate scopes, complete tab input, and never print a digest or raw exception. Scopes are stored and
shown but were not enforced until WP-3.4 RBAC; WP-3.4 now narrows them to the token owner's effective
permissions. Evidence is server-free unit, embedded-socket, and server-free command-output testing
only: no running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game
command exercised WP-3.3. D-001 and D-002 are unchanged.

## WP-3.4 RBAC engine (issue #59)

WP-3.4 is complete. [PR #232](https://github.com/woxlo1/DeployMC/pull/232) merged the normative
contract at `4bd654b`, and [PR #233](https://github.com/woxlo1/DeployMC/pull/233) was rebase-merged
at `ca1d070` on `2026-11-26T08:05:25Z` with all nine Conventional Commits preserved on `main`. This
final evidence PR closes issue #59. Issue #59 was auto-closed at the implementation merge because the
PR body contained the phrase "close #59"; it was reopened and kept open for this consolidated evidence
PR.

The implementation adds a closed 23-permission registry, immutable policy snapshots with
sandbox-resolved path scopes, owner-derived token scope narrowing, a reserved `local-onetime`
identity, deny-all on invalid reload, a centralized REST/WebSocket gate with authenticated
`/api/v1/me`, WebSocket close `4403` on permission loss, a redacted 15th doctor check, and console
`token create --owner`. The first implementation run `45778218708` failed both compatibility jobs
because the smoke token had no owner under `default-role: none`; commit `e948297` provisioned an
owner-scoped `server.read` token and role, and `ca1d070` removed stale no-RBAC wording. The corrected
run passed all 18 required checks, including both Paper smoke entries.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | PASS; base unchanged at `4bd654b` immediately before the implementation merge |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS |
| Local `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| Local `git diff --check` | PASS, no output |
| Local `node tools/i18n/check` | PASS via `verify-all.cjs`; 0 errors, 0 warnings |
| Merged-tree JUnit XML | 599 tests, 0 failures, 0 errors, 1 skipped symlink test; 55 net tests above the WP-3.3 baseline |
| PR required checks | 18/18 pass for PR #233 after the compatibility fix |
| Japanese pre-merge verification | [comment 7186070388](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186070388), [comment 7186169808](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186169808) |
| Japanese post-merge evidence | [comment 7186265399](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186265399) |
| Post-merge CI at `ca1d070` | [45780247527](https://github.com/woxlo1/DeployMC/actions/runs/45780247527), success |
| Post-merge CodeQL at `ca1d070` | [45780247623](https://github.com/woxlo1/DeployMC/actions/runs/45780247623), success |
| Post-merge Scorecard at `ca1d070` | [45780247530](https://github.com/woxlo1/DeployMC/actions/runs/45780247530), success |

Local evidence is server-free, embedded-socket, and server-free command-output testing only. CI
compatibility jobs did run the pinned Paper smoke on Ubuntu and Windows at `ca1d070`, but no local
running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game command
exercised WP-3.4. D-001 and D-002 are unchanged.

## WP-3.5 audit log (issue #60)

WP-3.5 is complete. PR #235 merged the normative audit contract at `f4f89a8`; PR #236 merged the
Java 8 writer, reader, bounded query, verifier, rotation, retention, and deterministic tests at
`d6fd2b8`; PR #237 merged the authenticated query/export/verify routes, mutation recorder, localized
transport messages, and RBAC
permissions at `e6538f7`; PR #238 replaced generated test randomness with `SecureRandom` at
`f085782`; and PR #239 rebase-merged the Bukkit startup/shutdown, REST, automatic snapshot, and
console wiring at `f500486` on `2026-11-27T07:42:55Z` with four Conventional Commits preserved.
Audit v1 uses JCS canonical JSON, `sha256:` chain hashes, an integer-only signed 64-bit number
profile, fail-closed pending/success/failed records, a sensitive-detail guard, rotation continuations,
anchor-covered retention, and daily plus clean-shutdown anchors. `deploymc audit verify` reports only
counts, stable failure codes, and known limitations; `actor.ip` is always null because no unverified
proxy header is accepted. Off-host anchoring is absent and always reported as a known limitation.
Cloudflare JWT identities remain non-admin-equivalent; D-001 and D-002 are unchanged.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | PASS; final evidence base `951a14a` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS |
| Local `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| Local `git diff --check` | PASS, no output |
| Local `.\gradlew.bat :platform:bukkit:test --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| Merged-tree JUnit XML | 642 tests, 0 failures, 0 errors, 1 skipped symlink test; 43 net tests above the WP-3.4 baseline |
| PR required checks | All required checks passed for PRs #235-#239; PR #239 rollup recorded 20 successes and 0 failures |
| Japanese pre-merge verification | [PR #239 verification](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212703892), [all-checks confirmation](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212743191) |
| Japanese post-merge evidence | [PR #239 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212827252) |
| Post-merge CI at `f500486` | [45960367805](https://github.com/woxlo1/DeployMC/actions/runs/45960367805), success |
| Post-merge CodeQL at `f500486` | [45960367723](https://github.com/woxlo1/DeployMC/actions/runs/45960367723), success |
| Post-merge Scorecard at `f500486` | [45960367672](https://github.com/woxlo1/DeployMC/actions/runs/45960367672), success |

Local evidence is server-free, embedded-socket, generated-descriptor, and handler-level only. No
running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game command
exercised WP-3.5. The audit REST routes are not consumed by a running server, Web UI, browser, or
in-game command, and no off-host anchor or cross-implementation parity is claimed. Issue #60 is
closed.

## WP-4.1 Web UI shell (issue #63)

WP-4.1 is complete. PR #246 rebase-merged the Web UI shell at `1b16590` on
`2026-11-28T04:31:45Z`, preserving three Conventional Commits on `main`: `f325b68`, `e48f20c`, and
`1b16590`. The shell adds hash-compatible routes for all 11 screens in the Web UI screen inventory,
sidebar/header/content/status layout on design tokens, light/dark/system themes, a keyboard-shortcut
framework with a focus-trapped help dialog, catalog-key-only global toasts, a redacted error boundary
with generated `req_…` ids, and loading/empty/error states for every view through
`?state=loading|empty|error`. At WP-4.1 the authenticated Doctor panel was the only API-connected
screen; WP-4.3 later connected the files screen while the other screens remain honest placeholders
until later work packages connect API clients.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | PASS; implementation base `fae61ed`, final evidence base `1b16590` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS after message-only rewrites of two over-long commit body lines |
| Local `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| Local `git diff --check` | PASS, no output |
| Web detail | `pnpm lint`, `pnpm format:check`, `pnpm test -- --reporter=dot` (10 files / 62 tests), and `pnpm build` passed; `node tools/i18n/check --write-status` reported 0 errors and 0 warnings |
| PR required checks | 19/19 check-runs passed for PR #246 at `2026-11-28T04:31:17Z` |
| Japanese pre-merge verification | [PR #246 verification](https://github.com/woxlo1/DeployMC/pull/246#issuecomment-7234093987) |
| Japanese post-merge evidence | [PR #246 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/246#issuecomment-7234131714) |
| Post-merge CI at `1b16590` | [46107969310](https://github.com/woxlo1/DeployMC/actions/runs/46107969310), success |
| Post-merge CodeQL at `1b16590` | [46107969337](https://github.com/woxlo1/DeployMC/actions/runs/46107969337), success |
| Post-merge Scorecard at `1b16590` | [46107969324](https://github.com/woxlo1/DeployMC/actions/runs/46107969324), success |

Evidence is server-free and jsdom-only. No running server, browser, E2E run, full integration suite,
or in-game command exercised the shell. The `?state=` previews are a rendering contract, not live
data. Japanese shell strings are an AI-assisted draft pending native review. D-001 and D-002 are
unchanged, and no `v0.5.0` tag or GitHub Release is claimed while gates #127-#130 remain open. The
WP-4.1 evidence PR closed issue #63.

## WP-4.2 API client and state (issue #64)

WP-4.2 is complete. PR #248 rebase-merged the API client and state at `eda9ceb` on
`2026-11-28T05:52:12Z`, preserving six Conventional Commits on `main`: `e2e5268`, `8353b4e`,
`13c41d7`, `1da3f5d`, `0d116c2`, and `eda9ceb`. It generates REST operations/types from OpenAPI and
WebSocket constants from AsyncAPI, checks both generated modules for drift in spec lint, and adds a
bounded REST client, strict `/api/v1/me` identity parsing, an in-memory bearer token with 401
clearing, an opaque-identity-scoped query cache, an optimistic-concurrency conflict notice, and a
WebSocket client with envelope validation, id de-duplication, per-connection gap detection, bounded
backoff, and resubscription.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | PASS; implementation base `0c3d717`, final evidence base `eda9ceb` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS for all six commits after message-only rewrites of two over-long body lines |
| Local `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL in 1s`, 74 tasks up-to-date |
| Local `git diff --check` | PASS, no output |
| Web and spec detail | `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm test -- --reporter=dot` (17 files / 98 tests) passed; spec `npm test` reported `pass 30`, `fail 0`, and `npm run lint` confirmed both generated modules current |
| i18n detail | `node tools/i18n/check` reported 0 errors, 0 warnings with 138 keys; `node --test tools/i18n/test/check.test.cjs` passed 7 tests |
| PR required checks | 18/18 required check-runs passed for PR #248 at `2026-11-28T05:50:19Z`; CodeQL and `action-semantic-pull-request` also passed, with no failed or pending check |
| Japanese pre-merge verification | [PR #248 verification](https://github.com/woxlo1/DeployMC/pull/248#issuecomment-7234921994) |
| Japanese post-merge evidence | [PR #248 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/248#issuecomment-7234977649) |
| Post-merge CI at `eda9ceb` | [46114032831](https://github.com/woxlo1/DeployMC/actions/runs/46114032831), `success` at `2026-11-28T05:54:41Z` |
| Post-merge CodeQL at `eda9ceb` | [46114032857](https://github.com/woxlo1/DeployMC/actions/runs/46114032857), `success` at `2026-11-28T05:55:14Z` |
| Post-merge Scorecard at `eda9ceb` | [46114032862](https://github.com/woxlo1/DeployMC/actions/runs/46114032862), `success` at `2026-11-28T05:52:48Z` |

Evidence is server-free and jsdom/fake-socket only. No product event publisher, file editor,
deployment screen, running server, browser, real WebSocket endpoint, E2E run, full integration suite,
or in-game command consumed these surfaces at WP-4.2. Bearer tokens remain in React memory and are
never put in browser storage, URLs, subprotocols, or logs. Native browser WebSockets cannot set
`Authorization`, so an authenticated host socket must be supplied through the factory hook; no real
upgrade endpoint was exercised. New Japanese catalog strings are an AI-assisted draft pending native
review. D-001 and D-002 are unchanged, and no `v0.5.0` tag or GitHub Release is claimed while gates
#127-#130 remain open. The WP-4.2 final evidence PR closed issue #64; WP-4.3 below uses the REST
boundary, identity-scoped cache invalidation, and conflict notice in the file explorer, and WP-4.4
uses the editor content boundary below.

## WP-4.3 File explorer (issue #65)

WP-4.3 is complete. PR #250 rebase-merged the file explorer at `8b99a23` on
`2026-11-28T06:57:36Z`, preserving five Conventional Commits on `main`: `c49789f`, `feed420`,
`6260f6b`, `87aceec`, and `8b99a23`. The `files` route now hosts a sandbox-relative explorer inside
the existing preview shell. It lazily loads one directory level at a time, virtualizes rows, provides
breadcrumbs, bounded filename search, multi-select, and file-type icons, and offers create, rename,
delete, and drag-and-drop move with confirmations and ETag conflict handling. Uploads from the toolbar
or a drop validate names first, report real local `FileReader` progress, and can be canceled.
Protected/readonly badges use the server-authoritative `/api/v1/me?explain=` decision; the server still
authorizes every mutation. The UI never constructs absolute, traversal, or backslash paths.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | PASS; implementation base `0951a53`, final evidence base `8b99a23` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS for all five commits after message-only rewrites; the first run found over-long body lines |
| Local `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL`, exit 0 |
| Local `git diff --check` | PASS, no output |
| Web and i18n detail | `pnpm lint`, `pnpm format:check`, and `pnpm typecheck` passed; `pnpm test` passed 20 files / 121 tests, including 23 focused API/tree/UI tests; `node tools/i18n/check` reported 0 errors, 0 warnings, and 214 keys |
| PR required checks | 18/18 required check-runs passed for PR #250 at `2026-11-28T06:56:59Z`; CodeQL and `action-semantic-pull-request` also passed; no failed or pending check |
| Japanese pre-merge verification | [PR #250 verification](https://github.com/woxlo1/DeployMC/pull/250#issuecomment-7235621511) |
| Japanese post-merge evidence | [PR #250 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/250#issuecomment-7235675892) |
| Post-merge CI at `8b99a23` | [46118980338](https://github.com/woxlo1/DeployMC/actions/runs/46118980338), `success` at `2026-11-28T07:00:01Z` |
| Post-merge CodeQL at `8b99a23` | [46118980310](https://github.com/woxlo1/DeployMC/actions/runs/46118980310), `success` at `2026-11-28T07:01:41Z` |
| Post-merge Scorecard at `8b99a23` | [46118980329](https://github.com/woxlo1/DeployMC/actions/runs/46118980329), `success` at `2026-11-28T06:58:15Z` |

Evidence is server-free and jsdom/fetch-mock only. No browser, running server, real WebSocket endpoint,
E2E run, full integration suite, or in-game command exercised the explorer. Upload progress is local
`FileReader` progress plus an indeterminate sending phase; no network percentage is invented. The
`?state=loading|empty|error` preview contract is preserved. New Japanese catalog strings are an
AI-assisted draft pending native review. D-001 and D-002 are unchanged, and no `v0.5.0` tag or GitHub
Release is claimed while gates #127-#130 remain open. Its final evidence PR closed issue #65.

## WP-4.4 Editor (issue #66)

WP-4.4 is complete. PR #252 rebase-merged the editor at `8b8117b` on `2026-11-29T01:06:44Z`,
preserving eight Conventional Commits on `main`: `a57d50d`, `fdc1390`, `635b2d3`, `c24df46`,
`5040571`, `bbfed26`, `244f974`, and `8b8117b`. The editor stays inside the authenticated `files`
route and preserves the `?state=loading|empty|error` preview contract. Content is read through a
strict, sandbox-relative UTF-8 boundary capped at 2 MiB / 1,000,000 code points / 50,000 lines. The
UI is a plain `textarea` with closed language modes; a same-origin lint worker offers bounded local
hints with a deterministic fallback, but the server validator is authoritative and ERROR findings
block saving. There is no save-despite-errors action.

Writes use the read revision as the unquoted `If-Match`. A stale write opens yours/theirs/merged text
areas for manual resolution, with no automatic merge or blind overwrite. Read/write capability comes
from the server's `/api/v1/me?explain=` decision, so protected or out-of-scope files open read-only.
Unsaved changes are confirmed before switching files, leaving the files screen through the sidebar or
hash navigation, or unloading the page. `presence.changed` payloads are parsed before React state;
only bounded viewing/editing/idle counts are rendered and display names or raw event text are
discarded. No CodeMirror or Monaco dependency was added and ADR-0011 remains unchanged.

| Evidence | Result |
|---|---|
| Local `git fetch origin main` | Success; implementation base `06a805b`, final evidence base `8b8117b` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, exit 0, for all eight commits after message-only rewrites; the first run found over-long body lines |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | Success, `BUILD SUCCESSFUL`, exit 0 |
| Local `git diff --check` | Success, no output |
| Web and i18n detail | `pnpm test` passed 27 files / 150 tests; `pnpm lint`, `pnpm format:check`, and `pnpm typecheck` passed; `node tools/i18n/check` reported 0 errors, 0 warnings, and 271 keys; production build emitted `assets/editorLint.worker-8hv-9P6L.js` and precompressed gzip/Brotli assets |
| PR required checks | 18/18 required check-runs passed for PR #252 at `2026-11-29T01:06:09Z`; no failed or pending required check; PR was `MERGEABLE` / `CLEAN` |
| Japanese pre-merge verification | [PR #252 verification](https://github.com/woxlo1/DeployMC/pull/252#issuecomment-7248565363) |
| Japanese post-merge evidence | [PR #252 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/252#issuecomment-7248618116) |
| Post-merge CI at `8b8117b` | [46209625993](https://github.com/woxlo1/DeployMC/actions/runs/46209625993), `success` at `2026-11-29T01:08:48Z` |
| Post-merge CodeQL at `8b8117b` | [46209625973](https://github.com/woxlo1/DeployMC/actions/runs/46209625973), `success` at `2026-11-29T01:10:30Z` |
| Post-merge Scorecard at `8b8117b` | [46209625980](https://github.com/woxlo1/DeployMC/actions/runs/46209625980), `success` at `2026-11-29T01:07:25Z` |

Evidence is server-free with jsdom, fetch mocks, and fake sockets/workers only. No browser, running
server, real WebSocket endpoint, E2E run, full integration suite, or in-game command exercised the
editor. The doctor, file explorer, and editor screens are API-connected, but the packaged UI has not
been rendered in a browser. Japanese catalog strings are an AI-assisted draft pending native review.
D-001 and D-002 are unchanged, and no `v0.5.0` tag or GitHub Release is claimed while gates #127-#130
remain open. Its final evidence PR records the consolidated evidence and closed issue #66.

## WP-4.5 History and diff UI (issue #67)

WP-4.5 is complete. PR #254 rebase-merged the history and diff UI at `08284b5` on
`2026-11-29T02:55:15Z`, preserving three Conventional Commits on `main`: `27da005`, `e5e9a8f`, and
`08284b5`. No OpenAPI change was needed because the generated snapshot, diff, and restore operations
already existed. `web/src/api/history.ts` validates sandbox-relative paths and `snap_[0-9a-z]{26}`
ids, closes diff modes to `auto`, `text`, `yaml`, `json`, and `jar`, caps pages at 50 records and the
timeline at 500 records, enforces a 2 MiB total diff-text budget, parses responses before React state,
and normalizes quoted ETags before sending an unquoted `If-Match`. Restore resolves the live entry
revision through bounded listing calls; an unreadable parent or unproven absence fails closed, and an
absent target omits `If-Match`.

The snapshots screen shows a per-file timeline with actor, time, reason, and metadata; compares any
two snapshots through closed selects in side-by-side or inline mode; renders semantic and JAR metadata
views; and confirms restore in a dialog. All read and restore decisions remain server-authoritative,
with no local permission impersonation or bypass. The `?state=loading|empty|error` preview contract is
preserved.

| Evidence | Result |
|---|---|
| Final evidence PR | [#255](https://github.com/woxlo1/DeployMC/pull/255) carries `Closes #67` and owns the status-page updates |
| Local `git fetch origin main` | Success; implementation base `4931b34`, final evidence base `08284b5` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success for the three implementation commits, with no commit-message output |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | Success, `BUILD SUCCESSFUL`, exit 0 |
| Local `git diff --check` | Success, no output |
| Web and i18n detail | `pnpm test` passed 29 files / 163 tests, including 6 API-boundary and 7 UI tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; `node tools/i18n/check` reported 0 errors, 0 warnings, and 378 keys; the i18n tool tests passed 7 cases |
| PR required checks | 20/20 required check-runs passed before merge on `2026-11-29`; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese pre-merge verification | [PR #254 verification](https://github.com/woxlo1/DeployMC/pull/254#issuecomment-7249725674) |
| Japanese post-merge evidence | [PR #254 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/254#issuecomment-7249781000) |
| Post-merge CI at `08284b5` | [46217985510](https://github.com/woxlo1/DeployMC/actions/runs/46217985510), `success` at `2026-11-29T02:57:32Z` |
| Post-merge CodeQL at `08284b5` | [46217985542](https://github.com/woxlo1/DeployMC/actions/runs/46217985542), `success` at `2026-11-29T02:58:12Z` |
| Post-merge Scorecard at `08284b5` | [46217985523](https://github.com/woxlo1/DeployMC/actions/runs/46217985523), `success` at `2026-11-29T02:55:53Z` |

Evidence is server-free and jsdom/fetch-mock only. No browser, running server, real WebSocket endpoint,
E2E run, full integration suite, or in-game command exercised the history and diff UI. The doctor,
file explorer, editor, and snapshots screens are API-connected, but the packaged UI has not been
rendered in a browser. Japanese catalog strings are an AI-assisted draft pending native review.
D-001 and D-002 are unchanged, and no `v0.5.0` tag or GitHub Release is claimed while gates #127-#130
remain open. Its final evidence PR recorded the consolidated evidence and closed issue #67.

## WP-4.6 Localization of the UI (issue #68)

WP-4.6 is complete. PR #256 rebase-merged localization at `8325797` on `2026-11-29T04:11:38Z`,
preserving four Conventional Commits on `main`: `97cada3`, `1d9080f`, `30001fb`, and `8325797`.
English is the bundled fail-closed catalog; Japanese is a separate lazy-loaded Vite chunk. ICU
`date`, `time`, `number`, and `relative` directives use `Intl` with UTC; the language choice is
persisted, and `document.documentElement.dir` is set to `rtl` for the test-only verification locale.
`pseudo` and `rtl` are derived from English and are not selectable in the UI. Missing keys fall back
to English and then to a cataloged generic message, with development-only warnings. Doctor and
snapshot records render dates and sizes through catalog formatters. A local ESLint rule rejects
hard-coded JSX prose. The `?state=loading|empty|error` preview contract is preserved.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #68` and owns the status-page updates |
| Local `git fetch origin main` | Success; implementation base `83ea2e1`, final evidence base `8325797` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success for the four implementation commits, with no commit-message output |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | Success, `BUILD SUCCESSFUL`, exit 0 |
| Local `git diff --check` | Success, no output |
| Web and i18n detail | `pnpm test` passed 30 files / 171 tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; the build emitted `assets/ja--Dh42d5m.js` as a separate chunk; `node tools/i18n/check` reported 0 errors, 0 warnings, and 384 keys per catalog; the i18n tool tests passed 8 cases with 0 failures |
| PR required checks | 18/18 required check-runs passed before merge at `2026-11-29T04:11:02Z`; all 21 listed checks passed; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese pre-merge verification | [PR #256 verification](https://github.com/woxlo1/DeployMC/pull/256#issuecomment-7250502329) |
| Japanese post-merge evidence | [PR #256 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/256#issuecomment-7250540644) |
| Post-merge CI at `8325797` | [46223709006](https://github.com/woxlo1/DeployMC/actions/runs/46223709006), `success` at `2026-11-29T04:13:53Z` |
| Post-merge CodeQL at `8325797` | [46223709056](https://github.com/woxlo1/DeployMC/actions/runs/46223709056), `success` at `2026-11-29T04:14:31Z` |
| Post-merge Scorecard at `8325797` | [46223709008](https://github.com/woxlo1/DeployMC/actions/runs/46223709008), `success` at `2026-11-29T04:12:16Z` |

Evidence is server-free with jsdom and fetch mocks only. No browser, running server, real WebSocket
endpoint, E2E run, full integration suite, or in-game command exercised localization. The pseudo and
RTL catalogs are test-only verification paths, not translated production locales. Japanese catalog
strings are an AI-assisted draft pending native review. D-001 and D-002 are unchanged, and no `v0.5.0`
tag or GitHub Release is claimed while gates #127-#130 remain open. This final evidence PR records the
consolidated evidence and closes issue #68.

## WP-4.7 Accessibility and quality (issue #69)

WP-4.7 is complete. PR #258 rebase-merged accessibility and quality at `272989e` on
`2026-11-29T05:10:03Z`, preserving eight Conventional Commits on `main`: `8a8189d`, `00ee4b4`,
`afdc6d1`, `205f313`, `4160200`, `788b2b5`, `a99bed4`, and `272989e`. Dialogs share a focus trap with
opener restore and Escape close. The file tree has ARIA tree semantics, roving focus, arrow/Home/End/
Enter/Space/Shift+F10 actions, a keyboard context menu, and a keyboard-reachable move destination
picker. Diff row kinds and upload progress bars have catalog-backed accessible names. `axe-core` runs
over all 11 routes in all three preview states and the dark theme; only `color-contrast` and
`label-content-name-mismatch` are disabled in jsdom and are not claimed as passed. Deterministic
token checks cover both themes' WCAG AA text and focus ratios plus the reduced-motion CSS block.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #69` and owns the status-page updates |
| Local `git fetch origin main` | Success; implementation base `e4c5db8`, final evidence base `272989e` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success for the eight implementation commits after a message-only rebase, with no output |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 on the final rerun |
| Local `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | Success, `BUILD SUCCESSFUL in 1s`, exit 0 |
| Local `git diff --check` | Success, no output |
| Web and i18n detail | `pnpm test` passed 34 files / 186 tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; focused axe, theme, file-tree, and snapshot tests passed 2, 4, 10, and 7 tests; `node tools/i18n/check` reported 0 errors, 0 warnings, and 397 keys per catalog; the i18n tool tests passed 8 cases with 0 failures |
| PR required checks | 18/18 required check-runs passed before merge at `2026-11-29T05:09:34Z`; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese pre-merge verification | [PR #258 verification](https://github.com/woxlo1/DeployMC/pull/258#issuecomment-7251088236) |
| Japanese post-merge evidence | [PR #258 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/258#issuecomment-7251134542) |
| Post-merge CI at `272989e` | [46227945797](https://github.com/woxlo1/DeployMC/actions/runs/46227945797), `success` at `2026-11-29T05:12:04Z` |
| Post-merge CodeQL at `272989e` | [46227945785](https://github.com/woxlo1/DeployMC/actions/runs/46227945785), `success` at `2026-11-29T05:12:51Z` |
| Post-merge Scorecard at `272989e` | [46227945775](https://github.com/woxlo1/DeployMC/actions/runs/46227945775), `success` at `2026-11-29T05:10:38Z` |

Evidence is server-free with jsdom, axe-core, fetch mocks, and deterministic token checks only. No
browser, screen reader, running server, real WebSocket endpoint, E2E run, full integration suite, or
in-game command exercised accessibility behavior. Every manual row in the
[accessibility smoke record](accessibility-smoke.md) is `NOT RUN`, and this is not a conformance audit.
Japanese catalog strings are an AI-assisted draft pending native review. D-001 and D-002 are unchanged,
and no `v0.5.0` tag or GitHub Release is claimed while gates #127-#130 remain open. The WP-4.7 final
evidence PR closed issue #69.

## WP-4.8 Embedding and size budget (issue #70)

WP-4.8 is complete. PR #260 rebase-merged the Web build and budget work at `aa906a2` on
`2026-11-29T06:07:40Z`, preserving seven Conventional Commits on `main`: `4207183`, `d968c94`,
`6cef3db`, `12f6748`, `f036f1c`, `4c69c94`, and `aa906a2`. Root Gradle installs pinned pnpm
dependencies, builds and verifies `web/dist`, and embeds it in a reproducible JAR. Vite emits a
separate `react-vendor` chunk, disables production source maps by default, and writes a deterministic
bundle report. `web/budget.json` holds the enforced gzip total, largest-chunk, and JAR limits; the
checker fails closed and runs in the `java` CI job with an uploaded report. CodeQL Java autobuild now
prepares pinned pnpm/Node because `gradlew testClasses` reaches the Web tasks.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #70` and owns the status-page updates |
| Local `git fetch origin main` | Success; implementation base `0ba086f`, final evidence base `aa906a2` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for the seven implementation commits, with no output |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 on two consecutive runs after the axe timeout fix (35 Web files / 189 tests) |
| Local `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | Success, exit 0 |
| Local `git diff --check` | Success, no output |
| Budget and determinism detail | `node tools/quality/check.cjs` reported all three budgets `PASS` with exit 0: Web JS gzip total 96,602 bytes (limit 110,000), largest chunk 45,640 bytes (limit 60,000), plugin JAR 4,981,517 bytes (limit 5,500,000). `node --test tools/quality/test/report.test.cjs` passed 8/8 tests. Sixteen Web artifact SHA-256 values matched across clean rebuilds; the plugin JAR hash `28F32B03DAA8AD0E8670DF72CF05844004B9004E837A773DAB62A51F76E9D83E` and 4,981,517-byte size were stable across repeated packaging. |
| PR required checks | 18/18 required check-runs passed before merge at `2026-11-29T06:07:01Z`; no failed or pending check; PR was `MERGEABLE` / `CLEAN`. The first CI run's CodeQL Java autobuild failed because `pnpm` was absent; the added pnpm/Node setup resolved it and the rerun passed. |
| Japanese pre-merge verification | [PR #260 verification](https://github.com/woxlo1/DeployMC/pull/260#issuecomment-7251661483) |
| Japanese post-merge evidence | [PR #260 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/260#issuecomment-7251700903) |
| Post-merge CI at `aa906a2` | [46232091592](https://github.com/woxlo1/DeployMC/actions/runs/46232091592), `success` at `2026-11-29T06:10:33Z` |
| Post-merge CodeQL at `aa906a2` | [46232091517](https://github.com/woxlo1/DeployMC/actions/runs/46232091517), `success` at `2026-11-29T06:10:49Z` |
| Post-merge Scorecard at `aa906a2` | [46232091578](https://github.com/woxlo1/DeployMC/actions/runs/46232091578), `success` at `2026-11-29T06:08:16Z` |

Evidence is local, deterministic, and server-free: no browser, running server, Bukkit mock, real
WebSocket endpoint, E2E run, full integration suite, in-game command, or screen reader exercised the
embedding or budget paths. The two full-app axe sweeps have explicit timeouts for parallel Vitest
runs; assertions are unchanged. No new dependency or user-facing string was added, so i18n catalogs
are unchanged. The `?state=loading|empty|error` preview contract is preserved. Budgets are regression
thresholds for deterministic local artifacts, not performance, support-tier, compatibility, or release
claims. D-001 and D-002 are unchanged, and no `v0.5.0` tag or GitHub Release is claimed while gates
#127-#130 remain open. This final evidence PR records the consolidated evidence and closes issue #70.

## WP-4.9 real Paper Web E2E and documentation assets (issue #71)

WP-4.9 is complete. PR #262 merged the normative automation contract at `3ef916d`, PR #263 merged the
real-Paper harness and Playwright suite at `c3ecaf9`, and PR #264 was rebase-merged at `9e1e8e9` on
`2026-11-30T07:25:38Z` with eleven Conventional Commits preserved on `main`: `0b9e27e`, `f475b30`,
`5cbd65b`, `6635f47`, `adff1ba`, `024a7ad`, `1995521`, `563a35c`, `b6ef981`, `d8958b5`, and
`9e1e8e9`. The required Ubuntu `compat` job now starts a real Paper server, provisions a
short-lived token only in the Playwright child environment, renders the authenticated Web UI in
Chromium, checks API-backed behavior, generates documentation assets, and verifies clean shutdown.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #71` and owns the status-page updates |
| Local `git fetch origin main` | Success; implementation base `c3ecaf9`, final evidence base `9e1e8e9` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for all implementation commits, with no output |
| Local `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e`; exit 0 on repeated runs |
| Local `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| Local `git diff --check` | Success, no output |
| Additional offline checks | `python -m unittest discover -s tests/compat-matrix -p 'test_*.py'`: 21 tests OK; `node tests/e2e/scripts/check-manifest.mjs`: 10 scenarios, 4 declared skips, 11 routes, 14 assets, browser not run |
| PR required checks | All reported checks passed at `2026-11-30T07:25Z`; final run [46239105583](https://github.com/woxlo1/DeployMC/actions/runs/46239105583), including Ubuntu `compat` job `141271649401` (2m20s) and Windows `compat` |
| E2E result | `status: pass`, all 13 checks `true`, `playwrightExitCode: 0`, `assetExitCode: 0`; 10 Playwright tests passed and 4 `NOT IMPLEMENTED` scenarios skipped |
| Documentation assets | Artifact `wp49-docs-assets` id `15300653660`, 1,536,722 bytes; 12 PNGs and 2 GIFs inspected structurally and recorded in [`assets/README.md`](../../assets/README.md); linked from both READMEs with no support-tier or release claim |
| Japanese pre-merge verification | [PR #264 verification](https://github.com/woxlo1/DeployMC/pull/264#issuecomment-7271718989) |
| Japanese post-merge evidence | [PR #264 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/264#issuecomment-7271811990) |
| Post-merge CI at `9e1e8e9` | [46373632185](https://github.com/woxlo1/DeployMC/actions/runs/46373632185), `success`; both `compat` jobs passed |
| Post-merge CodeQL at `9e1e8e9` | [46373632146](https://github.com/woxlo1/DeployMC/actions/runs/46373632146), `success` |
| Post-merge Scorecard at `9e1e8e9` | [46373632176](https://github.com/woxlo1/DeployMC/actions/runs/46373632176), `success` |

Local real-Paper E2E and browser capture were `NOT RUN`; the passing E2E evidence is CI-only. Image
visual review and OCR were not performed, so asset claims are structural and cryptographic. The
four skipped scenarios remain unimplemented product surfaces. No support tier, release, full
integration suite, in-game command, or real Cloudflare environment is claimed. D-001 and D-002 are
unchanged, and release gates #127-#130 remain open.

## WP-5.1 JAR inspection and validation (issue #72)

WP-5.1 is complete as a Java 8 core boundary. PR #266 merged the normative contract at `a5472ef` on
`2026-11-30T08:08:18Z` with two Conventional Commits. PR #267 rebase-merged the implementation at
`1f8a564` on `2026-11-30T08:51:57Z` with seven Conventional Commits preserved on `main`:
`e05392b`, `74716c4`, `ed052b3`, `c46a141`, `820c355`, `9cf9619`, and `1f8a564`.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #72` and owns the status-page updates |
| Local `git fetch origin main` | Success; contract and implementation bases were current at each push; final evidence branch created from `1f8a564` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Pass after a message-only rewrite to wrap over-long body lines; no violations |
| Local `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| Local `git diff --check` | Success, no output |
| Java tests | 700 tests, 0 failures, 0 errors, 1 skipped; `JarValidatorTest` 23 tests and `JarValidatorHostileFixturesTest` 7 tests pass |
| PART 35 hostile archives | All six committed archive fixtures are regenerated, hash-checked against the manifest, and passed through the real validator; `current.reader` values remain unchanged |
| Contract and implementation PR checks | 18/18 required and 21/21 listed checks passed for each PR; no failed or pending required check |
| Japanese pre-merge verification | [PR #266](https://github.com/woxlo1/DeployMC/pull/266#issuecomment-7272522463); [PR #267](https://github.com/woxlo1/DeployMC/pull/267#issuecomment-7273437716) |
| Japanese post-merge evidence | [PR #266](https://github.com/woxlo1/DeployMC/pull/266#issuecomment-7272602886); [PR #267](https://github.com/woxlo1/DeployMC/pull/267#issuecomment-7273516661) |
| Post-merge CI at `a5472ef` / `1f8a564` | [46379124180](https://github.com/woxlo1/DeployMC/actions/runs/46379124180) / [46385359026](https://github.com/woxlo1/DeployMC/actions/runs/46385359026), both `success` |
| Post-merge CodeQL at `a5472ef` / `1f8a564` | [46379124387](https://github.com/woxlo1/DeployMC/actions/runs/46379124387) / [46385358959](https://github.com/woxlo1/DeployMC/actions/runs/46385358959), both `success` |
| Post-merge Scorecard at `a5472ef` / `1f8a564` | [46379124772](https://github.com/woxlo1/DeployMC/actions/runs/46379124772) / [46385358969](https://github.com/woxlo1/DeployMC/actions/runs/46385358969), both `success` |

The validator reads only in-memory bytes through a safe central-directory reader, covers the four
closed descriptor families, returns bounded localized `jar.*` findings, and fails closed when a
required signature cannot be verified by a host-supplied verifier. Evidence is server-free and
fixture-driven. No deployment engine, REST route, Web UI, running server, Bukkit mock, browser,
E2E run, full integration suite, or in-game command consumed it. Full configuration-bound wiring,
hash-policy file parsing, verifier budget, malware detection, support tier, release, and a `v0.6.0`
tag are not claimed; D-001 and D-002 are unchanged.

## WP-5.2 deployment model and persistence (issue #73)

WP-5.2 is complete as a Java 8 core model and persistence boundary. PR #269 merged the normative
contract at `dda88f2` on `2026-11-30T09:48:20Z` with two Conventional Commits (`b7fd964`,
`dda88f2`). PR #270 rebase-merged the implementation at `63b9301` on `2026-11-30T10:30:35Z` with
five Conventional Commits preserved on `main`: `cf93ce8`, `9ec01f6`, `ae5507c`, `ea52908`, and
`63b9301`.

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #73` and owns the status-page updates |
| Local `git fetch origin main` | Success; contract and implementation bases were current at each push; final evidence branch created from `63b9301` |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Pass after a message-only rewrite to wrap over-long body lines |
| Local `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| Local `git diff --check` | Success, no output |
| Java tests | 732 tests, 0 failures, 0 errors, 1 skipped; 32 deployment-model targeted tests and the product model conformance test pass |
| Contract and implementation PR checks | 18/18 required and 21/21 listed checks passed for each PR; no failed or pending required check |
| Japanese pre-merge verification | [PR #269](https://github.com/woxlo1/DeployMC/pull/269#issuecomment-7274705346); [PR #270](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275688869) |
| Japanese post-merge evidence | [PR #269](https://github.com/woxlo1/DeployMC/pull/269#issuecomment-7274795397); [PR #270](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275779799) |
| Japanese correction | [PR #270 toolchain-count correction](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275816492) records eight passing `verify-all.cjs` toolchains |
| Post-merge CI at `dda88f2` / `63b9301` | [46394007980](https://github.com/woxlo1/DeployMC/actions/runs/46394007980) / [46400667201](https://github.com/woxlo1/DeployMC/actions/runs/46400667201), both `success` |
| Post-merge CodeQL at `dda88f2` / `63b9301` | [46394008024](https://github.com/woxlo1/DeployMC/actions/runs/46394008024) / [46400667162](https://github.com/woxlo1/DeployMC/actions/runs/46400667162), both `success` |
| Post-merge Scorecard at `dda88f2` / `63b9301` | [46394007999](https://github.com/woxlo1/DeployMC/actions/runs/46394007999) / [46400667160](https://github.com/woxlo1/DeployMC/actions/runs/46400667160), both `success` |

The model supplies closed states and transitions, bounded canonical JSON records, fault-injectable
atomic commits, hashed idempotency, a single-active lock, cancellation and approval boundaries, a
pure recovery planner, and persisted plan history. The first complete Java run exposed a
Windows-specific assertion that read the locked owner-token file; it now reads after release, and
both the targeted rerun and the full verification passed. No staging, target writes, restart
orchestration, plugin verification, rollback execution, REST/Web consumer, platform host, running
server, Bukkit mock, browser, E2E run, full integration suite, or in-game command exercised the
model. Support tier, release, and a `v0.6.0` tag are not claimed; D-001 and D-002 are unchanged.

## WP-5.3 staging and application strategy (issue #74)

WP-5.3 is complete as a bounded Java 8 staging core with a real loaded-JAR runtime check on Paper.
PR #272 merged the normative contract at `602d2b2` on `2026-11-30T11:10:11Z` with two Conventional
Commits. PR #273 rebase-merged the `core.staging` implementation at `efd6ab9` on
`2026-11-30T22:13:37Z` with five Conventional Commits. PR #280 rebase-merged the runtime harness at
`124e372` on `2026-12-01T06:50:56Z` with five Conventional Commits (`5d64814`, `2292311`,
`33ff6d1`, `7b290be`, `124e372`).

| Evidence | Result |
|---|---|
| Final evidence PR | This PR carries `Closes #74` and owns the status-page updates |
| Local `git fetch origin main` | Success; the final evidence branch was created from `124e372`, and each earlier branch was current at push |
| Local `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 after over-long commit bodies were wrapped |
| Local `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| Local `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| Local `git diff --check` | Success, no output |
| Java tests | 758 tests, 0 failures, 0 errors across the Java modules; 21 staging tests and 5 staging-probe tests pass |
| Offline harness tests | 27 tests, `OK` |
| Contract, implementation, and harness PR checks | 18/18 required and 21/21 listed for #272 and #273; 20/20 listed for #280 after the path fix; no failed or pending required check at merge |
| Japanese pre-merge verification | [PR #272](https://github.com/woxlo1/DeployMC/pull/272#issuecomment-7276630441); [PR #273](https://github.com/woxlo1/DeployMC/pull/273#issuecomment-7293541307); [PR #280](https://github.com/woxlo1/DeployMC/pull/280#issuecomment-7303258618) |
| Japanese post-merge evidence | [PR #272](https://github.com/woxlo1/DeployMC/pull/272#issuecomment-7276757234); [PR #273](https://github.com/woxlo1/DeployMC/pull/273#issuecomment-7293822391); [PR #280](https://github.com/woxlo1/DeployMC/pull/280#issuecomment-7303449576) |
| Post-merge CI at `602d2b2` / `efd6ab9` / `124e372` | [46406777764](https://github.com/woxlo1/DeployMC/actions/runs/46406777764) / [46524923000](https://github.com/woxlo1/DeployMC/actions/runs/46524923000) / [46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442), all `success` |
| Post-merge CodeQL at `602d2b2` / `efd6ab9` / `124e372` | [46406777569](https://github.com/woxlo1/DeployMC/actions/runs/46406777569) / [46524922774](https://github.com/woxlo1/DeployMC/actions/runs/46524922774) / [46593641479](https://github.com/woxlo1/DeployMC/actions/runs/46593641479), all `success` |
| Post-merge Scorecard at `602d2b2` / `efd6ab9` / `124e372` | [46406777791](https://github.com/woxlo1/DeployMC/actions/runs/46406777791) / [46524922859](https://github.com/woxlo1/DeployMC/actions/runs/46524922859) / [46593641603](https://github.com/woxlo1/DeployMC/actions/runs/46593641603), all `success` |
| Loaded-JAR runtime evidence | [CI 46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442) at `124e372`, Ubuntu and Windows, Paper 26.3 build 256, `2026-12-01T06:48:14Z`; both `staging-v1` results `pass` with 15/15 checks `true` |

The first harness CI run failed on both runners because the installed probe resolved a repository-
relative upload path against its own working directory. The harness now canonicalizes all probe
paths, and the probe records missing input paths and `IOException` details. The rerun passed on both
operating systems without weakening any check. The loaded fixture logged `version=1.0.0`, the real
`core.staging` boundary refused direct replacement for a loaded target with
`deployments.application-unsupported` and selected `UPDATE_FOLDER` with the declared capability,
and the active digest stayed
`sha256:bd4f60e69505505b1a18916623285d491d3e2048027ec5c89b93cf1a3823eb17`. The harness copied the
staged 1.1.0 bytes into `plugins/update/`, restarted Paper, observed `version=1.1.0`, confirmed the
digest match, and found no `.part` leftovers. The copy and restart are harness evidence only; no
product host apply path, restart command, REST/Web consumer, CLI, or in-game command consumed them.
Folia and all other platform rows remain `NOT RUN`. Support tier, release, and a `v0.6.0` tag are not
claimed; D-001 and D-002 are unchanged.

## PART 40.3 early risk-reduction spikes (issue #118)

PR #210 recorded the seven spiked areas from PART 40.3: transport, Windows JAR replacement,
update-folder semantics, log capture, Folia scheduling, embedded UI size, and restart behavior.
The findings are stored in [`docs/research/spikes/`](../../docs/research/spikes/README.md) and linked
from ADR-0003, ADR-0004, ADR-0008, ADR-0011, and ADR-0014. D-001 is linked to the restart,
update-folder, and log-capture gaps in [decisions pending](decisions-pending.md).

The Windows probe `tests/spikes/windows-jar-replacement.ps1` observed HResult `0x80070020` when the
destination was opened without `FILE_SHARE_DELETE`, and succeeded when that share mode was present.
This supports update-folder or restart-time installation as the safer default; it does not show how a
real Minecraft server opens a JAR. The log-corpus suite ran 6 tests with `OK`. The Web and Java size
subsets, the full `node tools/build/verify-all.cjs`, `spotlessCheck`, commitlint, and `git diff --check`
all passed locally on 2026-11-23. No real server, supervisor, Folia, browser, E2E, in-game command, or
Monaco/CodeMirror benchmark was run, and no support tier was earned.

## PART 41 quality reporting (issue #119)

Issue #119 adds a deterministic quality report at
[`tools/quality/check.cjs`](../../tools/quality/check.cjs), with rules in
[`docs/development/quality.md`](quality.md). The report reads only existing Web gzip and plugin JAR
artifacts. It never builds, tests, calls the network, or reads CI results. All twelve PART 41 areas
are listed; unmeasured areas are not silently treated as passing. On the local artifacts,
`node tools/quality/check.cjs` exited 0 with Web main JS gzip 50632 bytes within the 60000-byte
budget and the plugin JAR 4721584 bytes within the 5500000-byte budget. The other 11 areas printed
`NOT MEASURED`. `node --test tools/quality/test/report.test.cjs` reported 5 tests, 5 passed, and 0
failed. The full `node tools/build/verify-all.cjs`, `spotlessCheck`, commitlint, and
`git diff --check` passed locally. No coverage, E2E, static-analysis baseline, startup, idle, API,
docs link/key, i18n, or flakiness gate was implemented, and no CI regression gate or required check
was added.

## Earlier pull-request evidence

All 16 currently required pull-request checks passed before PR #139 was merged; the first attempt
failed only `Commit messages` because one body line exceeded 120 characters. The message was amended,
the branch was force-pushed with lease, and the rerun passed every required check. Post-merge `main`
workflows for the loader stage all passed: CI
[44481755600](https://github.com/woxlo1/DeployMC/actions/runs/44481755600), CodeQL
[44481755589](https://github.com/woxlo1/DeployMC/actions/runs/44481755589), and Scorecard
[44481755610](https://github.com/woxlo1/DeployMC/actions/runs/44481755610).

All required pull-request checks passed before PR #141 was merged, including both Java jobs, CodeQL,
i18n, Spec, commit messages, and dependency review. Post-merge `main` CI
[44485350410](https://github.com/woxlo1/DeployMC/actions/runs/44485350410) and Scorecard
[44485350476](https://github.com/woxlo1/DeployMC/actions/runs/44485350476) passed. The first post-merge
CodeQL attempt failed only because Gradle autobuild could not resolve plugin dependencies from
`plugins.gradle.org`; a rerun of
[44485350346](https://github.com/woxlo1/DeployMC/actions/runs/44485350346) passed all three language
analyses, and the pull-request CodeQL analysis had already passed for the same commit.

All required checks passed before evidence PR #142 was merged. Post-merge `main` CI
[44487041759](https://github.com/woxlo1/DeployMC/actions/runs/44487041759), CodeQL
[44487041901](https://github.com/woxlo1/DeployMC/actions/runs/44487041901), and Scorecard
[44487042080](https://github.com/woxlo1/DeployMC/actions/runs/44487042080) all passed, and issue #45
was closed with a comment recording that evidence.

All required checks passed before PR #144 was merged. The Java CodeQL autobuild first failed because
Gradle could not resolve `org.codehaus.plexus:plexus-xml:4.0.4` from `plugins.gradle.org`; a rerun of
[44490102786](https://github.com/woxlo1/DeployMC/actions/runs/44490102786) passed all three language
analyses. The Java, Web, CLI, Python, Spec, i18n, commit-message, dependency-review, and title checks
passed. Post-merge `main` CI
[44490811820](https://github.com/woxlo1/DeployMC/actions/runs/44490811820), CodeQL
[44490811804](https://github.com/woxlo1/DeployMC/actions/runs/44490811804), and Scorecard
[44490811934](https://github.com/woxlo1/DeployMC/actions/runs/44490811934) passed.

All required checks passed before evidence PR #145 was merged. Post-merge `main` CI
[44492254923](https://github.com/woxlo1/DeployMC/actions/runs/44492254923), CodeQL
[44492254967](https://github.com/woxlo1/DeployMC/actions/runs/44492254967), and Scorecard
[44492254918](https://github.com/woxlo1/DeployMC/actions/runs/44492254918) all passed, and issue #46
was closed with a comment recording that evidence. Earlier passing runs for WP-1.5, WP-1.4, WP-1.3,
and their documentation PRs are recorded in the repository history.

## WP-1.4 verification

These commands were run on 2026-11-18 before opening the pull request:

```text
pnpm lint                         # pass
pnpm format:check                 # pass
pnpm test                         # 14 passed, 0 failed
pnpm build                        # pass; 2 gzip and 2 Brotli assets generated
gradlew build verifyJava8         # pass; JUnit XML 93 tests, 0 failures, 0 errors
node tools/build/verify-all.cjs   # PASS web, java, cli, python, spec, i18n
jar tf plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar
  -> deploymc-web/index.html, hashed JS/CSS, source map, and .gz/.br variants
```

The Java build now requires `web/dist`; CI and `verify-all.cjs` build Web first. The same Web-first
order passed on both CI operating systems after merge. Browser rendering, real-server load, and
product routes remain unverified.

## WP-1.5 loader-stage verification

These commands were run on 2026-11-18 on `feature/wp-1.5-config-system` before the first PR was
prepared:

```text
gradlew spotlessApply :core:test --console=plain   # pass; 53 core tests, 0 failures
gradlew build verifyJava8 --console=plain          # pass; 121 Java tests, 0 failures, 0 errors
                                                   # Java 8 bytecode check passed
```

The deterministic property test generated 250 invalid mutations of the default configuration and
verified that every mutation failed validation and never became active. JAR inspection reported 254
relocated and 0 unrelocated SnakeYAML classes, one packaged schema, and one default template. The
configuration design and library evidence are in [configuration](../configuration.md) and
[SnakeYAML selection research](../research/config-yaml-library.md). PR #139 passed all required
checks and merged at `5fc04a1`; its post-merge workflows are listed above. No command execution or
real-server load exists for that stage.

## WP-1.5 command-stage verification

These commands were run on 2026-11-19 on `feature/wp-1.5-commands` before opening the second PR:

```text
gradlew spotlessApply :platform:bukkit:test --console=plain
  # pass; 42 Bukkit tests, 0 failures
gradlew spotlessApply build verifyJava8 --console=plain
  # pass; 133 Java tests, 0 failures, 0 errors; Java 8 bytecode check passed
node tools/i18n/check                 # 0 errors, 0 warnings
```

JAR inspection confirmed the generated `commands` and `permissions` blocks with five operator-only
nodes. The command tests are server-free and cover permission checks, tab completion, status output,
safe reload, limited doctor coverage, and console-only token behavior. No plugin startup, in-game
command execution, browser rendering, or conflicting-library classloader check was performed. PR #141
passed all required checks and merged at `f853136`; its post-merge workflow results are recorded above.

## WP-1.6 verification

These commands were run on 2026-11-19 through the ASCII junction before PR #144 was opened:

```text
.\gradlew.bat spotlessApply :platform:bukkit:test build verifyJava8 --console=plain
  BUILD SUCCESSFUL; 50 Bukkit tests passed; Java 8 bytecode check passed
JUnit XML aggregate: 143 tests, 0 failures, 0 errors
node tools/i18n/check
  i18n check passed: 0 error(s), 0 warning(s)
git diff --check
  pass
```

No real Minecraft server was loaded. `players.locale` remains `UNKNOWN` until verified on a real
server; no support tier is claimed.

## WP-1.7 verification

These commands were run on 2026-11-19 through the ASCII junction before the WP-1.7 pull request was
prepared:

```text
.\gradlew.bat spotlessApply build verifyJava8 --console=plain
  BUILD SUCCESSFUL; 143 Java tests, 0 failures, 0 errors; Java 8 bytecode check passed
  Plugin JAR verification passed: DeployMC-0.1.0-SNAPSHOT.jar, 4268456 bytes,
    2493 classes (0 versioned), max common bytecode 52
.\gradlew.bat :plugin:shadowJar --rerun-tasks --console=plain
  BUILD SUCCESSFUL; forced rerun after changing Shadow exclusions
.\gradlew.bat :plugin:reportPluginJarSize --console=plain
  Plugin JAR size: 4268456 bytes (4.07 MiB): DeployMC-0.1.0-SNAPSHOT.jar
git diff --check
  pass
node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n
```

Twelve fixture JARs were generated with `.\gradlew.bat :plugin:generatePluginJarFixtures --console=plain`
and checked with
`.\gradlew.bat --project-prop=deploymc.verifyJarFile=build/fixtures/<name>.jar :plugin:verifyPluginJarFixture --console=plain`.
`good.jar`, `valid-mr.jar`, and `good-service.jar` passed. `outside.jar`, `new-bytecode.jar`,
`malformed-mr.jar`, `old-mr.jar`, `mr-without-manifest.jar`, `missing-base.jar`, `duplicate.jar`,
`bad-service.jar`, and `bad-service-provider.jar` each failed with the intended diagnostic.

The produced JAR has 2,681 entries and 2,493 classes, including 230 relocated SnakeYAML classes and
0 unrelocated `org/yaml/**` or `io/netty/**` classes, 0 multi-release entries, 0 `module-info.class`
entries, 0 service files, and 0 duplicate names. PR #147 merged the work at `db3e33a` and issue #47
closed automatically; the GitHub state and post-merge workflow results are recorded above. No real
server, conflicting-library classloader, browser, or text-component check was performed; no support
tier is claimed.

## WP-1.9 verification

These commands were run on 2026-11-19 through the ASCII junction on
`feat/wp-1.9-token-authentication`. All passed:

```text
.\gradlew.bat :platform:bukkit:test --console=plain
  BUILD SUCCESSFUL; 51 Bukkit tests, 0 failures, 0 errors
.\gradlew.bat spotlessApply --console=plain
  BUILD SUCCESSFUL
.\gradlew.bat build verifyJava8 --console=plain
  BUILD SUCCESSFUL; Java 8 bytecode check passed
  JUnit XML aggregate: 159 tests, 0 failures, 0 errors
  Plugin JAR verification passed: DeployMC-0.1.0-SNAPSHOT.jar, 4297968 bytes,
    2510 classes (0 versioned), max common bytecode 52
npm test --prefix tools/spec                       # 14 tests, 14 passed, 0 failed
npm run lint --prefix tools/spec                   # openapi, asyncapi, config, state-machine pass
node tools/i18n/check                              # 0 error(s), 0 warning(s)
node --test tools/i18n/test/check.test.cjs         # 7 tests, 7 passed, 0 failed
node tools/i18n/check --write-status               # 0 error(s), 0 warning(s)
node tools/build/verify-all.cjs                    # PASS web, java, cli, python, spec, i18n
git diff --check                                   # pass
```

The route-enumeration test reads the committed OpenAPI document, asserts 401 for every non-health
route, and separately checks the AsyncAPI bearer declaration for `/api/v1/ws`. Module test counts
were core 64, transport 32, api 8, Bukkit 51, and standalone 4. PR #149 merged at `3244680` and issue
#49 closed automatically; the GitHub state, passing checks, and post-merge workflow runs are recorded
above. No real Minecraft server load, in-game command execution, browser rendering,
conflicting-library classloader check, or text-component compatibility check was performed.

## WP-1.8 verification

The work was organized into eight logical commits on `feat/wp-1.8-compatibility-harness` before the
squash merge: transport catalog fix, Bukkit transport wiring, harness and fixture, verifier step,
CI job, OpenAPI status, compatibility documentation, and status pages. A ninth commit fixed the
Windows runner Java path before the passing rerun. These commands were run on 2026-11-20 on the
ASCII junction; all passed:

```text
python -m unittest discover -s tests/compat-matrix -p 'test_*.py'
  Ran 14 tests ... OK
node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n, compat
.\gradlew.bat spotlessApply --console=plain
  BUILD SUCCESSFUL
git diff --check
  no output
python tests/compat-matrix/harness.py run --entry paper-26.3 \
  --plugin-jar plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar \
  --conflict-plugin-jar tests/fixtures/conflicting-plugin/build/libs/deploymc-test-conflicting-libs-1.0.0.jar \
  --result tests/compat-matrix/results/compat-v1-local.json \
  --java 'C:\Users\satos\AppData\Local\Temp\opencode\jdk25\extracted\jdk-25.0.5+8\bin\java.exe'
  compat entry paper-26.3: pass
```

The local result recorded Paper 26.3 build 256 on Java 25.0.5, API and Minecraft ports 50989 and
50990, 14 capabilities, and no `DeployMC-netty-*` thread after explicit disable. The first PR run
[44703288127](https://github.com/woxlo1/DeployMC/actions/runs/44703288127) failed only
`Compatibility (windows-latest)`: Git Bash did not resolve the Windows-style `PATH` entry and started
Paper with Java 21. Commit `9dd87ed` passes the native Java 25 path with `--java`; the rerun
[44704128125](https://github.com/woxlo1/DeployMC/actions/runs/44704128125) passed all required
checks. Post-merge runs passed: CI
[44704690836](https://github.com/woxlo1/DeployMC/actions/runs/44704690836), CodeQL
[44704690767](https://github.com/woxlo1/DeployMC/actions/runs/44704690767), and Scorecard
[44704690925](https://github.com/woxlo1/DeployMC/actions/runs/44704690925).

The CI artifacts `compat-v1-ubuntu-latest` and `compat-v1-windows-latest` each contain a passing
result at `839b789`. Both report MC 26.3 build 256, Java 25.0.5, 2988 unrelocated Netty classes in
the fixture, 2164 relocated Netty classes in DeployMC, four `DeployMC-netty-*` threads before
disable and none after, and every required harness check true. They were rendered into the
[support matrix](../compatibility/support-matrix.md). This is smoke evidence only: the Tier 1/2/3
matrix remains empty and `softwareName` is still `Unknown`.

## Known limitations

- DeployMC is pre-alpha. A real Paper smoke run observes plugin enable, transport startup,
  authenticated `/api/v1/server`, and clean shutdown, but the full feature set has not been tested
  on a server.
- The WP-1.5 command surface and WP-1.6 per-sender message path still have server-free tests only;
  the smoke run does not execute `/deploymc` in-game.
- `auth.mode: token`, `local-onetime`, and `cloudflare` are implemented. Cloudflare mode is
  fixture-verified only, and real Cloudflare compatibility remains unclaimed until D-002 is resolved.
- The RBAC engine and sandbox-resolved path scopes exist, and no token is implicitly
  admin-equivalent. Cloudflare JWT identities remain non-admin-equivalent, so the REST doctor route
  stays host-only.
- WP-3.1 through WP-3.5 have server-free, embedded-socket, generated-descriptor, and handler-level
  evidence only; no running server, Bukkit mock, browser, E2E run, full integration suite, or in-game
  command exercised those paths. The audit REST routes are not consumed by a running server, Web UI,
  browser, or in-game command, and the audit log has no off-host anchor.
- Per-sender locale detection is feature-detected at runtime; `players.locale` stays `UNKNOWN` until
  real-server verification. See [plugin messages](../i18n/plugin-messages.md).
- The support-tier matrix is empty; the v1 smoke harness records real Paper evidence but earns no
  tier. See [compat status](compat-status.md).
- Final-JAR verification is local and build-time only. A real-server classloader smoke check now
  exists, but no numeric artifact size budget is enforced.
- Research is desk research with source links; no hands-on competitor test, benchmark, or legal
  review was performed. See [research](../research/README.md).
- Japanese Web and plugin message strings are machine-translated drafts without native review. See
  [i18n status](i18n-status.md).
- The WP-5.1 `core.jar` validator and hostile-fixture tests are server-free only. No deployment
  engine, REST route, Web UI, running server, or command consumes its report. Full configuration
  bounds are accepted through immutable host context, but not all are wired into `ConfigManager`;
  hash-policy file parsing and verifier budget remain absent. The validator does not detect malware.
- The WP-5.2 `core.deploy` model and persistence boundary is server-free only. It does not stage
  files, replace targets, restart the server, verify plugins, execute rollback, or expose REST/Web
  routes, and no platform host or in-game command consumes it. Canonical records and idempotency
  are implemented, but a complete deployment engine and recovery execution remain absent.
- Many security-critical components are designed or only partially implemented. The WP-2.3 store,
  restore primitives, retention, verify/repair, GC, and the WP-2.6 snapshot REST routes now exist,
  but no running server, UI, or command consumes them. See
  [implementation status](implementation-status.md) and [risks](risks.md).

## Open architectural and owner questions

Unresolved owner decisions are listed in [decisions pending](decisions-pending.md): D-001 hosting
setup, D-002 Cloudflare plan/domain, D-003 distribution accounts, D-005 additional languages,
D-006 community channel, and D-007 weekly time budget. None blocks Phase 0 documentation.

## Next tasks

Owner-directed order: #2, #7, #10, #41-#52 (all done) -> category 2 (#53-#114) -> category 3
(#115-#120) -> category 4 (#121-#123) -> category 5 (#124-#130). Issues #115 through #123 are complete,
and their final consolidated evidence is recorded. WP-3.1 (issue #56) is complete; PR #222 merged its
implementation at `41b6fee` and `1ba834b`, and its final evidence PR closed the issue. WP-3.2 (issue
#57) is complete; PR #224 merged its core verifier at `d4a1576` and PR #226 merged its wiring at
`d075646`. WP-3.3 (issue #58) is complete; PR #228 merged the contract at `72bddd2`, PR #229 merged
the core lifecycle at `8056492`, PR #230 merged the host and console wiring at `49c544e`, and PR #231
closed the issue. WP-3.4 (issue #59) is complete; PR #232 merged the contract at `4bd654b` and PR #233
merged the implementation at `ca1d070`. WP-3.5 (issue #60) is complete;
PR #235 merged the contract at `f4f89a8`, PR #236 the core at `d6fd2b8`, PR #237 the transport at
`e6538f7`, PR #238 the SecureRandom fix at `f085782`, and PR #239 the host wiring at `f500486`.
WP-3.6 (issue #61) is complete; PR #241 merged the contract at `1cffb46` and PR #242 rebase-merged
the enforcement at `d36db83`. WP-3.7 (issue #62), Security documentation and guides, is complete;
PR #244 rebase-merged the documentation at `0c6d70b` with five Conventional Commits. The threat model
is finalized for v1, and the Cloudflare Tunnel guide records official sources with an access date,
but every deployment-specific check is `NOT RUN`. WP-4.1 (issue #63), Web UI shell, is complete;
PR #246 rebase-merged the shell at `1b16590` with three Conventional Commits. WP-4.2 (issue #64),
API client and state, is complete; PR #248 rebase-merged the client at `eda9ceb` with six
Conventional Commits, and its final evidence PR closed the issue. WP-4.3 (issue #65), File explorer,
is complete; PR #250 rebase-merged the explorer at `8b99a23` with five Conventional Commits, and its
final evidence PR closed the issue. WP-4.4 (issue #66), Editor, is complete; PR #252 rebase-merged the
editor at `8b8117b` with eight Conventional Commits, and its final evidence PR closed the issue.
WP-4.5 (issue #67), History and diff UI, is complete; PR #254 rebase-merged the UI at `08284b5` with
three Conventional Commits, and its final evidence PR closed the issue. WP-4.6 (issue #68), Localization
of the UI, is complete; PR #256 rebase-merged localization at `8325797` with four Conventional Commits.
WP-4.7 (issue #69), Accessibility and quality, is complete; PR #258 rebase-merged the work at
`272989e` with eight Conventional Commits, and manual screen-reader rows remain `NOT RUN`. WP-4.8
(issue #70), Embedding and size budget, is complete; PR #260 rebase-merged the work at `aa906a2` with
seven Conventional Commits, and budgets are regression thresholds only. WP-4.9 (issue #71), real
Paper Web E2E and documentation assets, is complete; PR #264 rebase-merged eleven Conventional
Commits at `9e1e8e9`, CI ran 10 passing Playwright tests with 4 explicit skips, and the inspected
assets are linked from both READMEs. WP-5.1 (issue #72), JAR inspection and validation, is complete;
PR #266 merged the contract at `a5472ef` and PR #267 rebase-merged seven Conventional Commits at
`1f8a564`, with no deployment, REST, Web, or running-server consumer. WP-5.2 (issue #73), deployment
model and persistence, is complete with this final evidence PR; PR #269 merged the contract at
`dda88f2` and PR #270 rebase-merged five Conventional Commits at `63b9301`. The model is verified
only by server-free tests and has no execution engine or product consumer.
No support tier or release is claimed. Owner decision D-002 remains open, so no real Cloudflare
Access verification or plan-specific guide claim is made until the owner decides.
Work on later items may be
prepared in parallel but must not be merged ahead of an earlier open issue unless the owner
explicitly approves.

## Release checklist

The normative checklist is Part 29 of the master specification. Before any release, copy these
thirteen gates into the release PR and attach evidence to every item:

1. Milestone issues closed or moved with explanations.
2. CI green on `main`, including Windows jobs and compatibility results for declared tiers.
3. `CHANGELOG.md` generated from Conventional Commits and curated.
4. Version consistent across plugin, API, SDKs, CLI, and spec; migrations tested.
5. Support matrix regenerated; README claims verified.
6. Documentation site version tagged; screenshots and translation status updated.
7. Dependency audit, CodeQL, secret scan, SBOM, signed artifacts, provenance, checksums.
8. Artifacts built reproducibly on CI; JAR verification passes.
9. Manual smoke test on a real server per Tier 1 platform.
10. Release notes in English and Japanese, with breaking changes first.
11. Tag and GitHub Release created by the release workflow; assets verified.
12. External publication only with the owner's credentials and explicit approval.
13. Post-release: reopen the next milestone, update project status and HANDOFF, monitor closely.

No release has been prepared. Policy, automation, and signing are tracked in #127, #128, and #129;
the v1 evidence bundle is #130. This page records the gates, not their completion. The master
specification names `v0.4.0` as the WP-3.7 release target, but `git tag --list` and
`gh release list --limit 10` returned no output on 2026-11-28: no tag or GitHub Release exists, and
the open release gates prevent a truthful `v0.4.0` release claim.

## Mandatory milestone consistency audit (PART 39.3)

This audit is required at every milestone, including release candidates and `1.0.0`. A milestone is
not complete until its result is recorded here. Run all eight checks and record each outcome with
the exact command and result, a generated report, or an issue link for an open gap. A check that was
not run is `NOT RUN`; a requirement with no implementation is `NOT IMPLEMENTED` and must have an
issue. No specification requirement may be silently ignored or marked complete by assumption. If a
requirement is believed wrong, open a `spec/` branch PR under the
[errata process](spec-errata.md) instead of dropping the check.

1. Every `MUST`/`MUST NOT` in the master specification is implemented and tested, or listed as an
   open gap with an issue.
2. Every endpoint in code appears in `openapi.yaml` and vice versa (automated).
3. Every config key in code appears in `config.schema.json` and the docs (automated).
4. Every permission and error code used in code appears in the catalogs (automated).
5. README claims map to rows in the implementation-status table.
6. Support-matrix claims map to the latest CI results.
7. Translation catalogs structurally match English.
8. ADR statuses match reality.

Append a `### Audit result: <date> (<milestone>)` subsection with the eight-row table used below.
Do not replace earlier results. A failed check must be linked to an issue in the same row; a missing
automation must be run manually and identified as such.

### Audit result: 2026-11-18 (Phase 0)

| Invariant | Result |
|---|---|
| Specification requirements | Phase 0 items delivered; later requirements are open gaps tracked in #41-#130. |
| Endpoints vs OpenAPI | Phase 0 result: no server implementation. WP-1.3 added transport machinery but no registered endpoints; re-audit when routes are added at WP-2.6. |
| Config keys vs schema | Not applicable: no config loader exists. Re-audit at WP-1.5. |
| Permissions and error codes vs catalogs | Not applicable: no authorization code exists. Re-audit at WP-3.x. |
| README vs implementation status | Aligned: both describe buildable skeletons, the source-complete Bukkit adapter, and the embedded transport; neither claims product features. |
| Support matrix vs CI | Aligned: matrix empty, no harness or support claim. |
| Translation catalogs | `node tools/i18n/check` reported 0 errors and 0 warnings. |
| ADR statuses | 14 ADRs reviewed: ADR-0003 is now Accepted for Netty 4.1.141.Final; the editor part of ADR-0011 remains Proposed. No contradiction with verified state found. |

The Phase 0 row records the state at that audit. WP-1.3 updated ADR-0003 after the measured spike;
the editor choice in ADR-0011 remains Proposed.

The 2026-11-19 WP-1.5 command implementation re-audits two rows: the configuration loader now exists
and is schema-driven, so the earlier "no config loader" note is obsolete; the five Bukkit command
permission nodes are declared in the generated descriptor and checked by tests, but no authorization
code or endpoints exist yet. `node tools/i18n/check` still reports 0 errors and 0 warnings, and the
Japanese Bukkit command catalog is a machine-translated draft.

Re-run the local toolchain checks with `node tools/build/verify-all.cjs`; CI remains the merge
authority. See [CI documentation](ci.md).

## Issue #120 local verification (pre-merge)

These commands were run from the `docs/120-spec-errata` worktree on 2026-11-23 after rebasing onto
`origin/main` at `e0f6ddbdb81f68d64fe5b8fa6ea7a66a9cef1154` and before the pull request was opened.
This is local evidence only; CI was not run locally and remains the merge authority.

```text
git fetch origin main
  exit 0; origin/main at e0f6ddbdb81f68d64fe5b8fa6ea7a66a9cef1154

npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD
  no output; exit 0

node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n, compat

.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache
  BUILD SUCCESSFUL; 75 actionable tasks: 75 up-to-date

git diff --check
  no output; exit 0
```

The change is documentation-only: no product code, CI, build configuration, or user-facing strings
changed. No running server, browser, E2E run, full integration suite, or in-game command was used.
No milestone audit result is asserted here; the Phase 0 audit above remains the recorded result.

## Issue #123 local verification (pre-merge)

These commands were run from the `docs/123-dependency-policy` worktree on 2026-11-23 after rebasing
onto `origin/main` at `d0689901fdde1b7045dceba8348683398c5ece30` and before the pull request was
opened. This is local evidence only; CI was not run locally and remains the merge authority.

```text
git fetch origin main
  exit 0; origin/main at d0689901fdde1b7045dceba8348683398c5ece30

npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD
  no output; exit 0

node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n, compat

.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache
  BUILD SUCCESSFUL; 75 actionable tasks: 75 up-to-date

git diff --check
  no output; exit 0
```

This is a documentation-only change: no product code, CI workflow, branch protection, required check,
user-facing string, Dependabot pull request, advisory, or repository setting changed. The policy
records existing gaps instead of asserting unimplemented supply-chain controls. No running server,
full integration suite, browser, or in-game command exercised the policy.

## Issue #121 local verification (pre-merge)

These commands were run on 2026-11-24 from the `docs/121-dependabot-triage` worktree, which uses an
ASCII path, after `git fetch origin main` showed `origin/main` at
`671a702e5cb8ee3c965f59461df1a43dcabfe53e`. This is local evidence only; CI was not run locally and
remains the merge authority.

```text
git fetch origin main
  exit 0; origin/main at 671a702e5cb8ee3c965f59461df1a43dcabfe53e

npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD
  first run failed body-max-line-length; the commit body was shortened and the final run exited 0

node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n, compat

.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache
  BUILD SUCCESSFUL; 75 actionable tasks: 75 up-to-date

git diff --check
  no output; exit 0
```

The triage record classifies 3 pull requests as `SAFE_TO_MERGE`, 2 as `BREAKING_CHANGE_REVIEW`, and
12 as `KEEP_OPEN_FAILING`. No pull request was merged, closed, rebased, approved, or had auto-merge
changed; no required check, gate, manifest, or lockfile was changed. #27 and #35 are close candidates
awaiting the owner decision recorded as D-009 in [decisions-pending.md](decisions-pending.md#open).
No running server, browser, E2E run, full integration suite, or in-game command consumed the triage.

WP-5.4 merged PR #283 at  d626a1, rebase-merged PR #284 at 0c1875, and closes issue #75 with this final evidence PR. core.bundle server-free Java 8 BundleDeployer + BundleResult implement deploymc-bundle.json, all-or-nothing, snapshot-linked, reverse-order verified rollback, RESTART_PENDING, NOT_RUN health checks, SAFE_STATE; health-checks/
est-route/cli/github-action remain NOT_IMPLEMENTED. Local 4 checks + lint:bundle + check-bundle + erify-all 8/8 PASS; PR #284 all checks pass; post-merge CI 46873714921, CodeQL 46873714859, Scorecard 46873714856 success. No health-check execution, restart orchestration, REST/CLI/Action, server/E2E/in-game evidence; D-001/D-002 unchanged.

## WP-5.5 Restart orchestration (issue #76)

WP-5.5 contract PR #286 `d57f3420c4b0542425ae09b44da7abde772193a9`; implementation PR #287 `da12f0f68dd3d00737391ed7d734961d44cc0c3d` rebase-merged; final evidence closes #76. Java 8 core restart orchestration + Bukkit save-all/notification + Web `/readyz` reconnect; no restart command/REST/in-game/real supervisor/real Spigot/real Paper/WebSocket/WP-5.6/WP-5.7/release claim. Local 8/8 + Spotless + commitlint + diff + spec + 15 core tests + 196 Web; PR checks; PR #287 post-merge CI 47079538469 CodeQL 47079538501 Scorecard 47079538548; Japanese comments. D-001/D-002 unchanged.

## WP-5.6 Verification and health checks (issue #77)

WP-5.6 contract PR #289 `acaf86188cd9329beae908a8d0ce60cdbea93eef`; implementation PR #290 `05648d232233fe88c2b6a154f87ee774aa0cc253` rebase-merged; final evidence closes #77. Java 8 `core.verification` `VerificationEngine`/`VerificationService`, seven closed checks, six closed statuses, only all-`PASSED` success, bounded probes, known complete logs, no `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED` success, `VERIFYING -> SUCCEEDED checks-passed`, `VERIFYING -> FAILED check-failed`, persisted `messageKey`/`code`, `CONSOLE_COMMAND`, `COMMAND_OUTPUT`, `CommandProbe`, `CommandOutput`, `LOCAL_HTTP_PROBE`, `HttpProbe`, `LocalHttpProbe`, loopback-only no-proxy no-redirect no-credential HTTP, `core.console`, EN/JA, WP-5.4 unchanged, no WP-5.7. `CapabilityCatalog`/Bukkit fail closed. Local commitlint + `node tools/build/verify-all.cjs` 8/8 + Spotless + diff + core test PASS; PR checks; PR #290 post-merge CI `47292574149`, CodeQL `47292573949`, Scorecard `47292574020`; PR #289 post-merge `47284057250`, `47284057350`, `47284057465`; Japanese comments. Server-free; no platform wiring/running server/full integration/browser/WebSocket/in-game/real evidence; `listfiles.txt` untouched; D-001/D-002 unchanged.

## WP-5.7 Automatic rollback, boot-loop protection, and safe state (issue #78)

WP-5.7 contract PR #292 `17492ed`; implementation PR #293 `592ff9c`; this final evidence PR closes #78. Java 8 `core.rollback`; `AutomaticRollback`, exact restoration + verification `RollbackService`, `RollbackPolicy`, `RollbackPlan`, `RollbackOperation`, `RollbackProgress`, `RollbackRestart`, `RollbackResult`, `RollbackStatus`, persisted `BootLoopGuard`, `SAFE_STATE`, authorized human `SafeStateService.acknowledge`, `SafeStateAcknowledgment`; EN/JA; manual offline recovery. `ROLLBACK_FAILED`, `SAFE_STATE`, `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED`, `RESTARTING`, `RESTART_PENDING`, `RESTORED`, `VERIFYING` no success; no automatic restart/retry/resume/clear/ack; `SAFE_STATE` no target writes; no WP-5.4/WP-5.6 change; no platform wiring/running server/full integration/real restart/supervisor/real snapshot/release claim. Post-merge `47454903731`, `47454903778`, `47454903769`. D-001/D-002 unchanged; `listfiles.txt` untouched.

## WP-7.4 TypeScript SDK

PR #341 merged at `e1ea725`. TypeScript SDK implementation and bounded local evidence are complete; npm publication and live runtime validation remain unclaimed pending D-003.
