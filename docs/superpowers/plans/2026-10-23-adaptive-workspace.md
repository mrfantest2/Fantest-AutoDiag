# Adaptive diagnostic workspace implementation plan
> Use superpowers:executing-plans for inline implementation.
Goal: implement the first responsive native shell from the approved visual direction.
Spec: docs/design/APP-VISUAL-DIRECTION.md
Base: GitHub main 0ac5188eca4df7d42f794c6fc2b71f3ed3a3b46e.
Constraints: same package and saved profile keys; no engine or USB changes, no new dependencies or vehicle commands; minimum 48dp controls; no fabricated telemetry; no AI scheduler changes.
1. [x] Commit visual spec and native adaptive Garage implementation on feature/adaptive-workspace.
2. [x] Transfer committed Git objects to isolated MASTER-PC worktree. Verify clean source, remote branch SHA and pinned plugin.
3. [x] Run existing JVM suites and assemble debug APK. Inspect package/signature.
4. [x] Deploy Deck; inspect compact/wide layouts, all new tabs/actions, profile cancellation and large text. Record evidence and limitations.
5. [x] Independent whole-branch review; fix material issues, commit verified checkpoint and publish feature branch.
Review focus: system bars, large fonts/short height, navigation/back/focus, profile migration, false adapter/coverage claims.
Ruling: use device-level interaction/bounds verification for this reversible visual change; no implementation-mirroring JVM tests.

Execution ledger, 24 October: implementation99eb27d; modern Back fix5bc49e1; concepts2e467ee; final full build121/121 tests; UI13/13 each on Deck/S25; large-font reflow passed/restored. Ruling carried: device-level interaction/bounds checks for reversible visual change; cost is limited automated UI regression coverage. Review found one P2 modern-Back issue, reproduced before fix and passed after fix. No unresolved material code-review finding. Performance outliers and other open checks are recorded in the QA checkpoint. Main branch retained; draft PR prepared for review.
