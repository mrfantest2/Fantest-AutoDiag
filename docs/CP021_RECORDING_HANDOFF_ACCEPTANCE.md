# CP021 Recorded-diagnostics handoff and importer acceptance

Date: 2026-10-28, Asia/Dubai. Production HOLD. PR #1 remains draft.
Predecessor checkpoint: `CP020_SAFE_DIAGNOSTICS_ACCEPTANCE.md` (same branch). CP020 guards are unchanged and remain in force.
Source head: `80e8573a66a8e19f2f390e78189c007c1f83d6c4`(importer commit `30fea2e05aba05e264c51496c1caf559180d5bf6` and one refinement in the same window); branch `feature/cp020-safe-diagnostics`, pushed to `feature/adaptive-workspace` in PR #1.

## Checkpoint objective

Implement the supported handoff of genuine vehicle recordings from the official TopScan application into Fantest AutoDiag:
official TopScan app reads the vehicle → recording is saved → offline engineering conversion of that one selected recording → AutoDiag "Recorded diagnostics" import → charts, comparison and reports bounded by the recorded evidence.

The official app remains the vehicle-evidence acquisition path. Nothing in this checkpoint is independent AutoDiag communication with TOPDON.

## Verified recording format (engineering-only, verified in CP018)

The only recording format verified obtainable so far is the offline conversion of **one selected** official TopScan recording, established during CP018 on the cp016 branch and ported here:

- Official app package: `com.topdon.diag.topscan`; selected recording ID `1793127825812` ("AutoDiag_OBD_20261027.live"); 562 rows = initial 49-parameter snapshot + 561 single-parameter deltas; 610 reconstructed parameter events; only indices 0..10 received later deltas; RPM `859/860` appeared only in the initial snapshot; temperature metadata inconsistent (195.8 labeled deg.C followed by 91); no verified event timestamps.
- The database path itself is under the official app's private files. Extraction was performed once by authorized read-only queries on the Deck and remains a **manual engineering step, not a consumer export**.
- Conversion output format: `TOPSCAN_SORT_JSON_LIST_V1` text CSV, 4 columns `ecu,measurement,value,unit`, every unit labeled `UNVERIFIED source unit: …`, display strings preserved verbatim, no timestamps emitted, event order only.
- **Consumer-export availability from the ordinary TopScan app UI is still NOT verified.** Deck inspection of the official app's ordinary recording/export options is pending (the Deck was unreachable for this checkpoint's device window; see acceptance states below).

## What was ported and what was excluded

Ported from the cp016 branch (commit `2f1bbd7`, unchanged through `8f2534f`), with in-place upgrades:

- `tools/topscan_playback/topscan_recording_csv.py` — the verified bounded converter. Added optional `--recording-id` provenance stamping; output always names the offline source, `TOPSCAN_SORT_JSON_LIST_V1` and the official app package; the identifier is stamped only when supplied and is never invented; CLI refuses to overwrite an existing output.
- `tools/topscan_playback/test_topscan_recording_csv.py` — the six historical converter tests plus four new provenance tests: **10 tests, all pass** (Python 3.12, Windows).
- `tools/topscan_playback/README.md` — engineering-path limits and boundaries, updated for the CP021 app flow.

Not part of this port: the cp016 branch's Bluetooth Repair utility and its unverified TOPDON protocol scaffold (`TopdonAdapterDriver` remains CP020's fail-closed `TopdonUnknownDriver`; no TOPDON framing, command, authentication or session work was introduced).

## New distinct in-app flow (Recorded diagnostics)

Files added on this branch:

- `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/RecordedParams.java` — strict parser for the `TOPSCAN_SORT_JSON_LIST_V1` CSV: UTF-8 reader feeding a 4 MiB bounded stream; BOM tolerance; comment-keyed provenance (`Source`, `Format`, `Source-App`, `Recording-ID`); unknown stated `Format` rejected; canonical header required; exactly 4 columns; bounded non-empty fields (≤160 chars, ECU hex identity ≤8 digits with optional `$`); mandatory `UNVERIFIED source unit:` marker; 1..5000 events; per-parameter unit-label inconsistency warning; recording-ID/source warnings when absent. `numeric()` is a display-string convenience only; values are never reinterpreted, converted or extrapolated, and no timestamps exist to interpolate.
- `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/RecordedSessionRepository.java` — private session library `recorded_sessions_v1`, fully separate from CAN frame storage (`can_sessions_v1`): UUID-validated folders, staged atomic writes, metadata (source app, recording ID, import time, events count, canonical warnings), 128-session library cap, unreadable-folder reporting.
- `androbd/src/main/java/com/fr3ts0n/ecu/gui/androbd/RecordedDiagnosticsActivity.java` — dedicated activity (registered in the manifest, launched from the Scanner workspace and the Session menu). It opens no transport and sends no commands: provenance explanation (official-app acquisition, engineering conversion), document-picker import with malformed-input rejection, saved-import history, per-parameter summaries (event count, first/last recorded strings, UNVERIFIED unit), event-order sequence view with a numeric value-span chart whose X axis is the **event ordinal — never a time axis**, no rates or trends computed, session report and JSON/CSV export with explicit provenance and warnings.
- `androbd/src/androidTest/java/com/fr3ts0n/ecu/gui/androbd/RecordedImportDeviceTest.java` — device acceptance test (synthetic recorded events; asserts provenance display, event-order sequence, persistence across recreation, and that `recorded_sessions_v1` gains the session while `can_sessions_v1` gains nothing).
- Tests: `androbd/src/test/java/com/fr3ts0n/ecu/gui/androbd/RecordedParamsTest.java` (12 deterministic parser/provenance/rejection tests), `RecordedSessionRepositoryTest.java` (5 storage tests).

Wiring changes: manifest registration; `MainActivity.scannerAction("recorded")`; `ScannerSurface` workspace button "Recorded" and Session-menu entry "Recorded TopScan diagnostics"; CAN workspace card cross-references the separate page. `androbd/build.gradle` version bumped.

## Evidence boundaries kept explicit

- Imported data is never represented as live AutoDiag vehicle data, as raw CAN, or as acquired from TopScan07DS. All header and summary provenance stays visible in-app and in exports.
- Recorded numerical comparisons are only taken inside one parameter where values parse numerically; that span is a display-string range, not a rate, trend or verified diagnostic value. Units are never reconciled (the known real recording's mixed temperature metadata forbids it).
- Real user recordings and their identifiers stay private device evidence; GitHub uses synthetic fixtures only. No account, license, activation or credential data was touched; no write access to the official app was exercised in this checkpoint.

## Automated verification (fresh run, no cached tasks)

`gradlew.bat testDebugUnitTest :library:test --rerun-tasks --offline --no-daemon` — **47 tasks executed, BUILD SUCCESSFUL**
- Android module: **117 tests in 20 suites, 0 failures, 0 errors, 0 skips**
- Java OBD library: **113 tests in 13 suites, 0 failures, 0 errors, 0 skips**
- Total: **230 tests, 0 failures, 0 errors, 0 skips** (CP020 baseline was 213; +17 new recorded-diagnostics tests).

Converter: `python -m unittest discover -s tools/topscan_playback` — **10 tests pass**.

`gradlew.bat :androbd:assembleDebug :androbd:assembleDebugAndroidTest :androbd:lintDebug --offline --no-daemon` — PASS. Lint is unchanged from the CP020 release-validation debt: **169 errors (all MissingTranslation), 140 warnings**; nothing new was added and no lint suppression or fabricated translation was introduced.

## QA APK identity (code 21)

- Application ID: `win.fantest.autodiag`
- Version: `0.9.8-cp021-recording-handoff`, code `21`, minSdk 26, target/compile SDK 36
- QA debug signing, v2 verification PASS; signing certificate SHA-256 unchanged:
  `a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca` (compatible in-place update from code 20)
- APK SHA-256: `EA0177299F62574760CEE1E40A9A4DE3248E4E32A92BC8328FFFC34606E33045`
- Instrumentation APK SHA-256: `12FC8C1DA28EACE9D47AA19D39E56D1E845C05391D156C0BD301F240EF678798`
- Staged: `C:\Projects\CP020-deliverables\Fantest-AutoDiag-0.9.8-cp021-qa.apk` (+ `-androidTest`)

## Device acceptance status

- **Steam Deck: NOT TOUCHED in this window. BLOCKED on hardware availability.** MASTER-PC Tailscale reports the Deck (`sda`, 100.118.209.82, Jupiter) offline; a targeted reconnect of the verified 100.118.209.82:5555 endpoint timed out (ADB 10060) and `tailscale ping` received no reply repeatedly across the session. Only the Deck's own transport was disconnected and retried; no global ADB reset, no other device was touched. The code-21 update, its `RecordedImportDeviceTest` (default picker variant) and the official-app ordinary export inspection are prepared but NOT executed on the Deck.
- **S25: updated in place to code21.** Sequence and evidence:
  1. Model re-verified SM-S938B through ADB at `100.99.16.99:5555`.
  2. Pre-update: installed package `win.fantest.autodiag` read back as code20/`0.9.7-cp020-safe-diagnostics`, firstInst-time `2026-10-23 20:47:32`; the pulled installed base.apk SHA-256 matched the CP020 QA artifact exactly (`A451D336……55D2`) and its signing certificate matched the new APK (`a3c5765d…434ca`).
  3. New APK verified before install: SHA-256 `EA0177299F62574760CEE1E40A9A4DE3248E4E32A92BC8328FFFC34606E33045` (see APK identity section), `install -r` returned **Success**.
  4. Post-update readback: versionCode **21**, versionName **0.9.8-cp021-recording-handoff**, lastUpdateTime `2026-10-28 14:11:48`, firstInstallTime **preserved** (`2026-10-23 20:47:32`) — no uninstall, no data clearing.
  5. The transport then dropped (consistent with the underlay behavior recorded for these devices). The installed base.apk pull for byte-level hash comparison truncated; reconnects of that endpoint timed out, both devices asleep/unreachable at the Tailscale layer. **Signature compatibility is nonetheless established by the successful update itself** (Android rejects same-signature-violating updates); the byte-level check of installed code21 bytes remains open.
  6. No S25 instrumented/UI testing was performed, per instructions.
- S25 remains installed on code21 with app data, recordings, profiles and pairings preserved.
- **Official TopScan ordinary export options on Deck: NOT INSPECTED in this window** (Deck unreachable). This is the remaining consumer-path question from the investigation order; it requires the actual device.

## Remaining evidence needed

1. Deck power-on with network: run `RecordedImportDeviceTest` (default native picker variant) on code 21, deploy in place with install -r preserving data, verify package/versions/signature/checksum, landscape + portrait screenshots.
2. On the Deck, inspect the official TopScan app's ordinary saved-recording/export/share UI (read-only, selected recording only) to determine whether a consumer export exists; if one exists, verify its schema instead of the engineering DB conversion before widening any claim.
3. S25: complete the byte-level comparison of the installed code21 base.apk against `EA017729…6E33045` once the device reconnects (the update itself was installed and verified by package readback; the pull truncated when the transport dropped).
4. Release debt (existing, carried): 169 MissingTranslation lint errors, 140 warnings, portrait/tablet full-screen coverage, extended lifecycle/soak, physical ELM/STN vehicle acceptance.
