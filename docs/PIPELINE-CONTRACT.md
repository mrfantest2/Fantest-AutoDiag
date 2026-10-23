# Live pipeline inspection contract

This is the requested acceptance contract, not proof that the scheduler or gates are configured or passing.

- MASTER-PC: 30-minute cycle; strict overlap prevention; maximum cycle runtime 20 minutes.
- Before new AI work: require the configured 90% Codex quota gate to pass. Record quota window, remaining/used semantics, measured value, timestamp and decision. Do not infer a pass from missing output.
- GitHub is the source of truth. Validate exact private-repository branch and commit, fetch remote refs, reject modified/staged/untracked source and mismatching remote HEAD. Check recursive submodule revisions and cleanliness. Keep generated logs/artifacts outside the source checkout.
- Codex workload profile: Sol/Medium. Capture actual resolved model and reasoning setting, initialization result and exit status.
- Handoff: record payload path, hash, source SHA, test-runner acceptance, result and failure reason.
- Targets: Steam Deck first; S25 on hard execution/connectivity failure; emulation if hardware initialization fails. Record exact device identity, OS, transport and fallback reason. OP7 is not a selected target unless explicitly requested.
- UI: inventory every button/menu/navigation path, interactions, expected/actual outcomes, back navigation, responsiveness, clipping, bounding boxes, wrapping, spacing and system/keyboard insets. Untested paths remain unverified.
- Performance: use frame-time distributions, dropped frames and video timestamps; report median/p95/p99 and long frames where available. Screenshots alone cannot verify smoothness.
- Runtime: record cycle start, elapsed time and remaining budget. Warn before the hard limit; preserve evidence on timeout/failure and release the lock in cleanup.
- For each supplied log/media item, report quota/lock, Codex/handoff, target, UI/performance, runtime and immediate corrective action as verified, failed or unverified. Do not mark pass without evidence.

## Repository bootstrap checkpoint

The validated scanner code checkpoint is `1cfd509655216ad539b4b5cfb02ddb72e7396569`. It passed 121 JVM tests and Steam Deck installation/navigation checks. It has no verified live-vehicle reads/writes or universal manufacturer coverage. See RELEASE-VERIFICATION.md and RESOURCE-REVIEW.md.

GitHub Actions are disabled at repository creation. The inherited upstream workflows require review before activation. Repository creation does not validate or start the MASTER-PC scheduled cycle, quota gate, lock, Codex workload or hardware fallback.
