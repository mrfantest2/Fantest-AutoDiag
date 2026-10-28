# CP019 TOPDON lifecycle hardening

Date: 2026-10-28. Protocol-independent hardening; no undocumented TOPDON commands sent.

## Changes
- TopdonAdapterDriver: expanded capability/failure model to distinguish paired vs transport-connected vs protocol stages (documented/supported/negotiated/authorized) and ECU responding; added cancel/timeout/closed states, enforced timeouts (1-30000ms), transport isConnected(), session cancel and safe disconnect on errors.
- TopdonSessionLifecycleTest: new protocol-independent tests for lifecycle, distinct states, cancel/reconnect cleanup, invalid timeouts, cancelled session rejection.
- Updated existing Topdon tests to match new transport interface.

## Tests
- :androbd:testDebugUnitTest SUCCESS.
- Topdon tests: TopdonAdapterDriverTest(4), TopdonPlaybackCsvTest(5), TopdonSessionLifecycleTest(10), TopdonSessionSafetyTest(6). Total +10 new lifecycle tests.

## Build
- :androbd:assembleDebug SUCCESS.
- APK: androbd/build/outputs/apk/debug/androbd-debug.apk
- SHA-256: 6A72AED403C244EDD02462556DA98A08051EE4DF86021047D1913DA0BD1F23A7

## Device state (observed)
- Connected ADB devices include SM-S938B (100.99.16.99) with win.fantest.autodiag installed as 0.9.1-cp013-csv-picker (versionCode 14). Different from repo versionName 0.9.6-photo-compat/versionCode 19. No deployment performed to preserve installed data.
- TopScan07DS remains paired historically; no connection attempted. Bluetooth Repair app present separately (not modified).

## Limits
- No authorized TopScan07DS protocol/SDK obtained yet. No native OBD reads, no raw CAN capture verified.
- UI label/state separation added at model level; full UI wiring to show paired/connected/protocol supported/ECU responding distinctly remains follow-up.
- No guessed payloads sent.
