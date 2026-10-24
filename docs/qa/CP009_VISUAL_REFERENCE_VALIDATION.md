# CP009 — visual reference implementation
Date: 2026-10-24 (Asia/Dubai)

## Reference and delivered change
User supplied phone and tablet mockups (808974.png / 808973.png).
Implementation commit: 8e214766be6ccb9768384af3d1903d412dfa886b.
Version: 0.7.0-cp009-workspace, versionCode 9.

The prior workspace did not match the supplied visual direction. This checkpoint changes the native workspace:
- Four icon phone tabs (Garage, Scan, Live, Reports), settings menu and icon landscape rail.
- Compact Garage vehicle / adapter / scan / report cards, cyan emphasis, generic sedan artwork.
- Scan module rows, status chips, offline progress state and explicit static demo workflow.
- Live sensor tiles, chart selector, static demo chart and landscape overview/support column.
- Offline sensor values stay blank. All demonstration tiles/graphs are marked DEMO.
- Ending demo restores blank readings and offline provenance.
- Reports empty state and routes to existing saved sessions / recorder.
- Connection tools now open Connection instead of the Scan page.
- Existing preferences, package, signer, read-only protections and transport code retained.

## Actual screenshots
These are device captures, not generated mockups.

### S25 Garage
![S25 Garage](images/cp009-s25-garage.png)

### Steam Deck demo dashboard
**The values shown below are explicit static demonstration values, not vehicle readings.**
![Steam Deck demo](images/cp009-deck-live-demo.png)

## Verification
- Library/app tests: 153 total, zero failures/errors.
- Native APK checker: two 64-bit libraries, zero alignment failures.
- SDK zipalign -c -P 16 4: exit 0.
- APK signature verifies; existing certificate SHA256:
  a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca.
- Linux authoritative source and MASTER staging file git blobs matched.
- Implementation pushed, then MASTER fetched and built clean committed GitHub source.
- Clean-source repeat build successful; source tree clean afterward.
- APK SHA256: e8ecfb106d9cce09e493740bc6c9ec4557894cfdf5426a98d30e1a5c2ab79e7c.
- Both devices installed with install -r successfully and report versionCode 9.
- Cold Garage launch: Deck 632 ms, S25 484 ms. These are individual launch samples, not sustained performance benchmarks.
- S25 Garage screenshot inspected: no compatibility warning visible; cards/tabs readable.
- Deck wide Garage / Scan / Live / Reports / Settings / Connection captured.
- Deck route checks passed, explicit demo opened, labels visible, End demo restored offline dashes.
- Deck compact landscape route checks also passed; initially limited scrolling prevented finding the demo button, so the QA helper now supports repeated scrolling.
- Additional Deck display-profile run passed demo entry/exit. BlissOS retained landscape orientation even under the attempted portrait profile: this is NOT a completed portrait-device QA pass.
- All temporary Deck size/density/rotation overrides restored to physical size 800x1280, density 160, rotation free.
- No FATAL EXCEPTION or ANR match in captured Deck app log.
- Mixed wide UI workload gfxinfo: 378 frames, 20 janky (5.29%), CPU p50 5 ms / p95 42 ms / p99 117 ms. This includes launches/dialog/navigation and does not establish stutter-free performance.

## Remaining acceptance / differences from concepts
- The deeper connected diagnostic scanner still uses the existing scanner interface. The polished workspace is not subscribed to its live telemetry; real reads, recording and saved-file opening route to that scanner explicitly.
- Car artwork is a generic native illustration, not a photo or identification of the selected car.
- Module coverage is not inferred from icons, profile choice or demo chips.
- S25 full screen-by-screen QA paused when the user switched to another app. The automation was stopped; non-AutoDiag captures excluded from evidence. QA helper now checks foreground ownership and rejects failed/stale UI dumps before tapping.
- No physical adapter selected, paired or connected during this visual checkpoint. No vehicle commands sent.
- Steam Deck Bluetooth system-service failure recorded in CP008 remains unresolved. App visual update does not fix that Android service.
- Long-model/font-scale exhaustive cases and sustained real-data chart performance remain unverified.
- PR #1 remains draft by project policy; no merge or main write performed. Hosted CI outcome not verified.
- Scheduled quota / overlap / AI-worker handoff gates were not exercised in this interactive visual work.

## Artifacts and rollback
MASTER: C:\Projects\FantestAutoDiag-Artifacts\CP009-workspace
Both devices: /sdcard/Download/Fantest-AutoDiag-0.7.0/
Previous CP008/CP006 archives retained. Signing identity unchanged; no uninstall, data clear or pairing reset.
Source archive includes committed application source and pinned plugin source, without local signing keys/configuration.
Source ZIP: 62,452,970 bytes; SHA256 7d117633fa040d9499e85648440286a30fe16a873f511a1f91091283e1d1efb8.
