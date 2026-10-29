# CP008 — S25 native 16 KB alignment correction
Date: 2026-10-24 (Asia/Dubai)

## Defect and cause
User screenshot on S25 showed Android App Compatibility: arm64-v8a/librestore.so LOAD segment not aligned.
NDK 27.2 ndk-build configuration omitted 16 KB linker flags.
Baseline ELF LOAD alignment was 0x1000 and GNU_RELRO ended at a 4 KB boundary.
Native restore.c only wraps USBDEVFS_CONNECT ioctl; no mmap or fixed page-size assumptions.

## Change
Implementation commit: 87421913ecf2ed1fb349b0166d42c108d7003ba7.
Add max-page-size=16384 and common-page-size=16384 linker flags.
App version 0.6.1-cp008-16kb, versionCode 8.
Add scripts/qa/verify_16kb_apk.py and invoke it in CI/beta workflows.
Check every packaged arm64-v8a/x86_64 ELF LOAD, RELRO end and uncompressed ZIP entry alignment.
Reference: https://developer.android.com/guide/practices/page-sizes

## Verified evidence
- Baseline CP006 APK: regression check failed with six alignment failures across two libraries.
- Corrected APK: two libraries checked, zero alignment failures.
- Official SDK zipalign -c -P 16 4: exit 0.
- Gradle library:test, androbd:testDebugUnitTest, androbd:assembleDebug: successful.
- Test results: 153 tests, zero failures/errors (unchanged tests reused where Gradle deemed up to date).
- Source staging file git blobs matched Linux authoritative checkout.
- Changes committed/pushed, then MASTER fetched commit 8742191 and verified clean checkout.
- Repeat Gradle validation from clean committed checkout: successful (3 seconds).
- apksigner verification passed; certificate unchanged:
  a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca.
- APK SHA256: 654886d1c48d4a3b95bdccd2b7641d7878af85969f9a062e38b83ab67a9b4b79.
- S25 SM-S938B: install -r successful, version 8 confirmed, firstInstallTime retained.
- S25 Download APK checksum matched. Package reports pageSizeCompat=0.
- Garage Activity start returned status ok; process running; captured app log had no matching FATAL/ANR/alignment lines.

## Limits
S25 getconf PAGE_SIZE returns 4096. Native 16 KB runtime operation is not tested.
Phone is pattern locked. UI dump shows Draw unlock pattern, so final visible warning absence and screen layout are NOT verified. Black screenshots are lock-screen capture restrictions and not proof of app rendering failure.
User must unlock and reopen app for visual acceptance. No authentication bypass attempted.
No adapter selected, no pairing, no vehicle commands. Physical adapter compatibility unchanged and unverified.
Scheduled quota/overlap/Sol-Medium runner gates were not exercised.
CI workflow step is committed but hosted GitHub Actions execution has not been verified.
PR #1 remains draft; main untouched. Existing CP006/0.5.1 archives retained.

## Artifacts
MASTER: C:\Projects\FantestAutoDiag-Artifacts\CP008-16kb-S25
Build logs: C:\Projects\FantestAutoDiag-Artifacts\CP008-build.log and CP008-clean-source-build.log.
S25: /sdcard/Download/Fantest-AutoDiag-0.6.1/Fantest-AutoDiag-0.6.1-cp008-16kb.apk.

## Pre-car checkpoint (2026-10-24)
First vehicle identified from user-supplied registration: Mitsubishi Attrage, model year 2021, Thailand origin. Registration identifiers intentionally excluded.
Steam Deck rediscovered through LAN ADB at 192.168.1.238:5555; former Tailscale endpoint timed out and RDC agent was offline.
Verified Valve/Jupiter identity before install. Updated version 7 to version 8 with install -r successfully. Garage cold launch 528 ms. Bluetooth Scan and Connect permissions granted on both S25 and Deck.
Deck APK Downloads checksum matches the CP008 SHA above. Deck Garage screenshot inspected: aligned landscape cards/navigation and readable text; Android desktop dock overlays lower content. No FATAL/ANR match in captured Deck process log. Battery 15 percent at capture.
S25 current foreground was ChatGPT; no claim of fresh full AutoDiag UI validation on S25. User profile text was observed in earlier dump; no form changed by automation.
No physical adapter or vehicle communication performed. VIN/DTC/PID correctness and real reconnect behavior remain pending real-car acceptance. No all-functions or stutter-free claim.

### Bluetooth readiness blocker
Deck Android Bluetooth service reports OFF, a boot-time CRASH, mEnable=true, and RemoteException while dumping Bluetooth Service. Airplane mode is 0. One normal disable/enable cycle did not recover the radio. No Bluetooth data or pairings cleared; no reboot performed during user preparation. This is a system-service blocker for Deck Bluetooth testing, not evidence of an AutoDiag transport failure. S25 Bluetooth service verified ON. Recommend S25 for first vehicle test; Deck needs system Bluetooth recovery and battery charging before Bluetooth acceptance.
