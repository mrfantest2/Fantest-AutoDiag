# CP013 0.9.1 — native CAN import/export acceptance
Date: 2026-10-25 (Asia/Dubai).

## Current result
Steam Deck software acceptance for the tested offline CAN workflow: PASS.
Overall project acceptance: PARTIAL — S25 installation/visual acceptance and real adapter/vehicle compatibility remain open.

Main application remains `win.fantest.autodiag`.
Version `0.9.1-cp013-csv-picker`, versionCode 14.
Application build commit: `1752a3c`.
Android instrumentation including JSON acceptance: `4d8e5d3`.
Pinned plugin: `3bbf743c0e55fa7ebd84097f889a49d0a1619797`.

## New finding and correction
The previous native picker test contained two automation assumptions: the search widget is an AutoCompleteTextView, and its text can match the requested filename before the actual file result. Both are corrected.

After correcting the selector, the file result was visibly disabled. Runtime evidence established the platform CSV MIME mapping as `text/comma-separated-values`, absent from the previous import intent filter. The application now accepts that alias and `application/vnd.ms-excel`, alongside its existing CSV/plain/octet-stream MIME types. Strict UTF-8 decoding, CAN syntax/ID/DLC validation and bounded input remain unchanged.

The earlier foreground interruption was real but was not the complete explanation for native import failure. Its skipped result and subsequent failure logs are retained rather than counted as passes.

## Verified results

| Check | Result |
|---|---|
| Exact GitHub application source, clean worktree | PASS |
| Complete JVM suite | 188 tests; zero failures/errors |
| Debug, release, instrumentation builds | PASS |
| 64-bit ELF alignment and APK 16 KB zip alignment | PASS; zero ELF failures; zipalign exit 0 |
| Signing identity retained | PASS; a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca |
| Steam Deck in-place install | PASS; code 14 |
| USB final write boundary | PASS, fake UsbSerialPort sink; not physical adapter validation |
| Wi-Fi identity/filter boundary | PASS, actual local loopback socket; not physical adapter validation |
| Scanner navigation / repeated RPM samples / simulation save guard and cleanup | PASS |
| Native ACTION_OPEN_DOCUMENT CSV import | PASS, two synthetic recordings |
| Private recordings after Activity recreation | PASS |
| Saved observation label after recreation | PASS |
| Baseline/labeled candidate comparison | PASS; one STD 0x123 byte-0 hypothesis |
| Native CSV ACTION_CREATE_DOCUMENT export | PASS; parsed read-back checks frame count, payload and ID |
| Native JSON analysis export | PASS; parsed read-back checks provenance, label, names, conditions and candidate |
| Android acceptance count on 0.9.1 | Four tests PASS (three regression tests plus one full CAN workflow); no skips in these final runs |
| S25 | 0.9.1 APK in Download; exact SHA-256 verified; installation not performed/verified, authorized ADB unavailable |
| Physical ELM/STN or TOPDON vehicle communication | NOT VERIFIED |
| Full S25 visuals, resizing and frame-time performance | NOT VERIFIED |

## Actual visual evidence
Fresh Steam Deck 1280x800 screenshots show CAN Listener controls, synthetic imported frames, restored recording labels, Signal Finder comparison and unverified hypothesis cards. No overlap or text collision was observed in those sampled views. Signal Finder is scrollable; these screenshots do not prove every window size or phone layout.

Captured scanner screens show received/simulated provenance and read-only protection. This remains a native dark/cyan implementation, not a claim of pixel-identical concept artwork.

## Safety
No physical adapter or vehicle diagnostic commands were transmitted in this resumed checkpoint. Inputs are explicitly named QA_SYNTHETIC files, not vehicle observations. USB and Wi-Fi tests use controlled fake/loopback endpoints. CAN capture remains unavailable for unverified TOPDON raw-CAN capability. Enhanced writes, clearing, controls, programming, security access and strict-profile 10/3E remain blocked.

## Artifacts and recovery
APK SHA-256:
`9e19162de4a6ebb7a8b8ec3af2881cde7acfb3c3404906573ab766412169c631`

Final Android-test APK SHA-256:
`89016883239c96a24a5538627b4fc9d48064ba8be7e58f70ad4615a2f24a7875`

Evidence ZIP SHA-256:
`cbb2b723cfd60fdac1146e932032117bb10ab1541294fb91ad3ae872a4a0c216`

MASTER output: C:\Projects\FantestAutoDiag-Artifacts\CP013-0.9.1.
S25 staged APK: /sdcard/Download/Fantest-AutoDiag-0.9.1-CP013.apk.
Steam Deck installed from: ~/autodiag-cp013/Fantest-AutoDiag-0.9.1-CP013.apk.

The complete source archive includes the pinned plugin source. Earlier APKs, original review patch, acceptance failures and rollback artifacts remain preserved. Do not uninstall or clear app data to bypass upgrade or signing checks. Android downgrade execution is not claimed.

## Remaining acceptance / genuine blockers
1. S25 needs an authorized install connection or normal Android installer confirmation, then installed-version and visual checks.
2. Actual compatible adapter and explicit vehicle read action are required for real diagnostic acceptance.
3. TOPDON protocol/raw CAN support remains separate and unverified; Bluetooth pairing is not diagnostic compatibility.
4. Complete portrait/freeform/accessibility and measured performance acceptance.
5. PR #1 stays draft. No scheduler quota/overlap/Sol-Medium pipeline acceptance is inferred from these application tests.
