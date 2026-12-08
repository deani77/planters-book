# Open PR overlap review — 9 December 2026

Reviewed all 18 open PRs against main ce93a045c726da687ce93e77b79d717ef450409a.

## Combined merge candidate (#26)

| PR | Scope | Overlap handling |
| --- | --- | --- |
| #17 | Remove redundant records link | Preserve through MainActivity changes in #31/#32/#25 |
| #20 | Field production report | Retain report and history changes alongside #24/#25 |
| #22 | Estate field registry | Base of #23–#26; no migration |
| #23 | Operational domain models | Preserve missing/zero semantics; distinct from #37 persistence schema |
| #24 | Named crop metrics | Resolve imports after #31 move; retain #20 compatibility adapter |
| #25 | Shared repository state | Reconcile against main #35, retain read API; preserve compact layout |
| #26 | iOS parity | Apply upkeep changes in split upkeep file, avoiding duplicate view types |
| #30 | Developer documentation | Base for #31; preserve architecture links |
| #31 | Feature folders | Canonical folder move; #28 overlaps this work |
| #32 | Compact phone dashboard | Follow renamed files; preserve #25 error message |
| #38 | Vulnerability workflow | Retain scanner alongside #39 configuration |
| #39 | Dependabot schedule | Canonical Malaysia schedule and update groups |

Original heads all passed Android unit/lint and iOS CI. Combined head requires fresh checks before merge. Five Python packager tests pass. Manual APK jobs remain skipped; device UI acceptance is not established by these checks.

## Held PRs

| PR | Why held | Relationship / required next step |
| --- | --- | --- |
| #21 | Input sheets explicitly reject populated records; mapping, validation and persistence incomplete | Coordinate with #22/#23 domain models and #37 proposed persistence; do not advertise usable new import sheets |
| #27 | Full backup envelope only; capture, reviewed restore, cross-store rollback and acceptance tests incomplete | Based on #26; finish full-backup contract before merge |
| #28 | Duplicates feature moves in #31 and inherits incomplete #27 | Do not merge duplicate moves; reconcile only unique documentation after #27 is ready |
| #29 | Inherits #27/#28; report projection overlaps #20/#24 and production views | Rebase projection/tests onto merged feature layout without importing incomplete backup; then validate visible metrics |
| #36 | Competes with #25 repository; missing Room transaction verification and UI integration gate | Preserve shared state/read API; move tested import transaction behind repository without replacing established restore path |
| #37 | Immediate schema v3 upgrade lacks populated-v2 instrumented migration evidence and exported v3 schema | Verify preservation of both snapshots and constraints before merge; coordinate domain records with #23 |

No existing local working changes or private estate records were modified. No APK or connected instrumentation was requested or run. Held PRs are not considered resolved or ready merely because their original unit checks passed.
