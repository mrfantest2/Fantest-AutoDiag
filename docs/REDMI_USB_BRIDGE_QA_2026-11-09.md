# Redmi standalone USB Bridge QA — 2026-11-09

## Source and identity
- Base: `fix/redmi-usb-nonforced` at `91889504`.
- Original S25/Redmi standalone app: `win.fantest.obdbridge`, versionName `0.2.0`, versionCode `3`, original source/signing certificate not recovered. It was NOT replaced.
- New independent test module: `usbbridgeqa`, package `win.fantest.obdbridge.qa`, version `0.3.0-redmi-qa`, versionCode `1`.
- The test module reuses the repository's `BridgeService`, `Native`, `Policy`, and native restore helper. It exposes only permission, non-transmitting interface-claim, passive receive, and stop actions. No protocol identification or ECU commands are available in the QA UI.
- Debug signing SHA-256: `a3c5765d65e8a763a0c165c78e7a9bfad17f389275680fab086b02d3999434ca`. This is NOT the original standalone Bridge signing identity.
- Debug APK SHA-256: `EB1F514BF90C1BC325785988A53B98DCEE215973A8A6A8E4CC015E0B53439E55`.

## Build and tests
`./gradlew :usbbridgeqa:clean :usbbridgeqa:assembleDebug :androbd:testDebugUnitTest --offline --no-daemon` -> BUILD SUCCESSFUL, 110 AutoDiag unit tests passing from previous validated test reports. This module has no dedicated automated UI tests yet.
Gradle dependency resolution succeeded in offline mode. APK package identity and debug signing certificate verified.

## Physical Redmi evidence
- Device `25040RP0AG` (Redmi), ADB serial `192.168.0.102:46275` at test time, Android 16.
- TOPDON-like USB CDC serial device `/dev/bus/usb/001/033`, VID:PID `1a86:55d3`, two interfaces (CDC communication class 2; CDC data class 10), USB permission granted by Android.
- New test APK installed successfully, main activity launched, USB device detected with `permission=true`.
- Claim-only session log:
  ```
  SESSION BEGIN claim
  SYSFS unavailable; allowing non-forced claims only
  OPEN /dev/bus/usb/001/033 permission=true
  Control non-forced claim=false
  ERROR java.io.IOException: Control claim failed without forced detach; kernel driver preserved
  SESSION CLOSED; no background USB ownership
  ```
- Passive receive session reproduced the same claim failure and exited cleanly.
- No vehicle attached/verified. No USB control/bulk payloads transmitted by either QA session; no ECU operations.
- No QA-app fatal exception/ANR observed in inspected logcat excerpt.
- Hardware constraint: sysfs driver binding state inaccessible to Android app; existing kernel CDC driver refuses non-forced claim. Safe force-detach/restore cannot be proven. Physical USB interface claim and passive capture remain BLOCKED, not PASS.
- Disconnect/reconnect cycle was not performed; physical unplug/replug requires authorized physical access. Existing app data and S25 installation preserved.

## Next gate
Evaluate an explicitly supported kernel-driver release/restoration mechanism or a documented non-detaching CDC serial transport. Do not force-detach the kernel driver when original binding state is unknown. Do not claim actual OBD support or vehicle communication.

