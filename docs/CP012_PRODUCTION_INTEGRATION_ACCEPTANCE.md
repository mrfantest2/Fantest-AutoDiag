# CP012 — Production Integration Acceptance (interim)

Date: 2026-10-24 Steam Deck device time. Source: isolated detached HEAD 3e175e720c465f60a32e1a849542759a2d28f395, preserving existing uncommitted source. No production package, signing key or Google Play change.

## Implemented
Added CanTraceImporter strict CSV parser (timestamp_ms,can_id,format,dlc,payload_hex) with classical CAN DLC/ID validation and 20,000-frame cap. Added Android document picker for CSV import, offline frame display, and Scanner navigation button in isolated diagnostic package win.fantest.autodiag.sdpdiag. Start capture now refuses to start when TOPDON raw CAN protocol is unsupported, rather than creating a false recording session. Existing bounded CanRecordingStore and decoder/candidate ranking remain present; candidate ranking is not yet wired into the UI.

## Tests and build
13 targeted JVM tests PASS, 0 failures (AdapterArchitecture 2, CanCandidateFinder 2, CanSignalDecoder 6, CanTraceImporter 3). Gradle assembleDebug SUCCESSFUL in 6s. APK SHA256 AAD5E63039E59B9147AE2BACF942582BA35E14720CB024EEC1172FD125D04E54.

## Physical Steam Deck
APK downloaded with matching SHA, adb install -r Success, CanWorkspaceActivity launched. uiautomator verified Scanner, CAN Listener, Signal Finder, Import CSV, and raw CAN unavailable warning. Screenshot ~/autodiag-sdp-evidence/cp012-listener.png on Steam Deck. Real file-picker import and roundtrip on physical Android not yet tested; JVM parser tests passed. Original app win.fantest.autodiag unchanged.

## Hardware
TOPDON TopScan07DS SPP RFCOMM PASS, ATZ reply 0 bytes, ELM327 compatibility NOT VERIFIED, OBD NOT VERIFIED, raw CAN NOT VERIFIED. No ECU commands sent in CP012.

## Remaining
Three-tab production integration is not complete (Scanner opens existing MainActivity separately), offline import persistence not implemented, recording selection and real Signal Finder analysis UI incomplete, full regression suite not run. Evidence is partial; do not claim complete CP012 acceptance.
