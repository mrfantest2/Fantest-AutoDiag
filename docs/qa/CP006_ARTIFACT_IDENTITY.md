# CP006 artifact identity and final handoff

24 October 2026. Steam Deck / BlissOS Android 13 only.

## Source and build gate

- Repository: https://github.com/mrfantest2/Fantest-AutoDiag
- Branch: feature/adaptive-workspace; PR #1 remains draft; main unchanged.
- Compiled/published implementation: `4001226b6b7bde45b452c4c5b51ebec3644944b0`.
- Pinned plugin: `3bbf743c0e55fa7ebd84097f889a49d0a1619797`.
- Isolated build checkout: `C:\Projects\FantestAutoDiag-CP006-4001226`.
- Clean source gate passed before and after build, including untracked-file check.
- All 71 Gradle tasks executed from the new checkout. Build succeeded in 22 seconds.
- Complete JVM suites: **153 passed, 0 failures/errors, 0 skipped**.
- Java 21; Android SDK 36; NDK 27.2.12479018.
- Build: `gradlew.bat :library:test :androbd:testDebugUnitTest :androbd:assembleDebug`.

## Artifact identity

| File | Identity |
| --- | --- |
| Fantest-AutoDiag-0.6.0-cp006-bluetooth.apk | 2,850,045 bytes; SHA-256 `eadec01085c3cdec204ac37a8ba116e8b5e9d64d39099f7dd0f84672c157e251` |
| Fantest-AutoDiag-0.6.0-cp006-source.zip | 62,177,440 bytes; SHA-256 `2d59020f79bcc759a430181367de508c9826f6fdb3160937ee6a3885dec8a506` |
| Application | `win.fantest.autodiag`, versionName `0.6.0-cp006-bluetooth`, versionCode 7, minSdk 26, targetSdk 36 |

The source ZIP contains 552 members, including plugin source and source identity metadata. No .keystore, .jks, local.properties or .env entries were found. Credentials, build caches and local SDK configuration are not packaged.

The APK is an engineering/debug build. APK Signature Scheme v2 verification passed. Signer certificate SHA-256:
`a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca`.

The preserved 0.5.1 APK has the same signer certificate. It was not installed/downgraded. Existing Deck archive `/sdcard/Download/Fantest-AutoDiag-0.5.1-scanner-safety` was listed and retained.

## Final device validation of the published source

- Exact clean-build APK installed using `adb install -r`: Success.
- Package version confirmed: 7 / 0.6.0-cp006-bluetooth.
- Device-reported firstInstallTime remains `2026-10-23 16:33:31`; lastUpdateTime `2026-10-24 07:43:11` (raw Android timestamps).
- ADB returned shell uid 2000; no ADB root used in CP006.
- Direct scanner Activity launch remains offline and shows no simulated readings or ECU-selection dialog.
- Connection tools button opens the private Bluetooth screen through the app UI.
- Classic route opens and discovery completes: **7 nearby devices**.
- Return to Connection tools works; BLE route opens and discovery completes: **9 nearby peripherals**, **0 visible known serial profiles**.
- No discovered device selected, no pairing attempted, no adapter identity/vehicle commands sent during physical QA.
- Screenshot-verified final wide Garage and scanner empty state; prior CP006 eight-route portrait and four-route landscape sweep retained.
- Rotation restored to original `free`; Garage left foreground.
- No FATAL EXCEPTION or app ANR found in captured final app logcat.

## Performance disposition

Final short connection/discovery sample: **327 frames, 38 janky (11.62%), p50 5 ms, p95 38 ms, p99 101 ms**.
RSSI row refresh is bounded to two per second, but these small transition-heavy samples do **not** demonstrate a measured smoothness improvement. Sustained diagnostic graph performance and remaining startup/navigation outliers stay open. Do not report the app as stutter-free.

## Handoff locations

MASTER-PC: `C:\Projects\FantestAutoDiag-Artifacts\CP006-20261024-transport-guard`.

Steam Deck Downloads: `/sdcard/Download/Fantest-AutoDiag-0.6.0-cp006-bluetooth/`.

Packet: `Fantest-AutoDiag-CP006-4001226-handoff.zip`. It contains the APK, complete corresponding source ZIP, preserved rollback APK, signing records, clean build log, test summary, QA reports and device evidence. Discovered-peripheral screenshots are kept inside the local/device packet; they are not added to GitHub. Packet hashes are in `HANDOFF-SHA256.txt` beside it.

Use the new APK as an update. Do not uninstall or clear data. Downgrade testing is not automatic and was not performed.

## Remaining external acceptance

A powered, authorized ELM327/STN-style OBD adapter and vehicle are required to verify actual pairing, RFCOMM/GATT communication, disconnect/reconnect, VIN/DTC/PID reads and recordings. TOPDON/third-party scanner interoperability and enhanced Chinese/global manufacturer coverage are **unverified**. No all-brand compatibility is claimed. Vehicle writes, DTC clearing, actuator actions, coding and flashing remain disabled.

No scheduled AI cycle was launched: quota, overlap-lock, external Sol/Medium initialization and runner handoff are unverified.

## Final installed-app screenshots

![Final Steam Deck Garage](images/cp006-garage-wide.png)

![Final offline scanner](images/cp006-scanner-wide.png)
