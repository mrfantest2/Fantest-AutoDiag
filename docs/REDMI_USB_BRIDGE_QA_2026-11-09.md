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


## Kernel ownership investigation — follow-up (2026-11-09)
- Android kernel `6.12.30-android16-5-g6e872b4863d6-ab13847919-4k`; SELinux `Enforcing`.
- Read-only ADB inspection of `/sys/bus/usb/drivers/cdc_acm` lists **both** `1-1.2:1.0` and `1-1.2:1.1`, associated with the kernel CDC ACM driver. This is positive evidence that the kernel has bound both interfaces; direct symlink target `driver` reads remain denied.
- Kernel-created character device `/dev/ttyACM0` has permissions `crw-rw---- radio radio`, major 166 minor 0. Android shell identity `uid=2000(shell)` does not have radio-group access; ordinary QA app also cannot open this TTY without privileged authorization.
- Redmi USB device node `/dev/bus/usb/001/033` remains owned by `root:usb`. Android USB permission is granted, but both USB interfaces are already claimed by the CDC ACM kernel driver. The observed `claimInterface(control,false)=false` is consistent with that binding.
- Steam Deck `lsusb -d 1a86:55d3` returned no device; adapter remains physically attached to Redmi, so Deck-host fallback cannot be physically validated without moving the USB connection.
- **Decision:** no forced-detach, driver unbind, root/SELinux change, or privileged TTY access. An Android USB serial library cannot bypass an interface held by a kernel driver; matching VID/PID alone is insufficient. Safest practical alternative is to connect the adapter physically to Steam Deck and use its existing `cdc_acm` TTY with an authorized loopback/private-network forwarding component. This remains unimplemented/unverified until the USB host topology changes.
- Existing isolated QA APK remains installed, original packages preserved. Physical transport **BLOCKED**; no vehicle communication claimed. Manual unplug/replug cycle not performed.

## Steam Deck direct-host validation (2026-11-09)
- Adapter physically moved to Steam Deck and enumerated: `Bus 001 Device 090: ID 1a86:55d3 QinHeng Electronics USB Single Serial`; serial `5A4C032262`.
- Stable symlink `/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00 -> ../../ttyACM2`.
- CDC control interface 0, subclass 2, interrupt endpoint 0x83; CDC data interface 1, bulk OUT 0x02 (32 bytes), bulk IN 0x82 (64 bytes).
- Linux serial node `/dev/ttyACM2` permissions `crw-rw---- root:dialout`; unprivileged user `SD` is not a member of `dialout`; udev tags show only `systemd`.
- A passive read-only, nonblocking `open()` returned `PermissionError(13, Permission denied)`. No bytes were transmitted and no serial parameters changed.
- Added `tools/deck_usb_passive_probe.py` as a strictly passive read-only probe that identifies the character device, opens with `O_RDONLY|O_NONBLOCK|O_NOCTTY`, counts received bytes, and closes the file descriptor. It is not a bidirectional transport implementation.
- **Access gate:** a separate authorized OS permission change (e.g., device-specific udev rule or dialout group membership) is required before hardware communication can be tested. Do not use root to open the serial port, change SELinux, unbind drivers, or expose a network service as a workaround.
- **Transport status:** USB enumeration PASS, serial device open BLOCKED, passive receive NOT TESTED, external network bridge NOT IMPLEMENTED. No vehicle communication claimed.
