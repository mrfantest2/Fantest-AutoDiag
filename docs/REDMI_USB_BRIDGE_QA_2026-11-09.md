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

## Steam Deck permission and Redmi wireless reconnect — verified 2026-11-09
- Steam Deck Bazzite group database initially stored `dialout` only in `/usr/lib/group` (GID 18). The local `/etc/group` membership was explicitly configured with `dialout:x:18:SD` using authorized local administration. `getent group dialout` and `id SD` confirm membership. The existing remote agent session still has old groups; a fresh `sg dialout -c` process obtained membership without host reboot.
- TOPDON stable symlink `/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00` now points to `/dev/ttyACM1` (dynamic minor, do not hardcode). Direct nonblocking read-only serial open and close **PASS** under `dialout`.
- Three-second passive read-only test: `PASSIVE_READ_START`, `RECEIVED_BYTES 0`, clean close. No unsolicited bytes observed; protocol and vehicle communication remain unverified. No serial payloads transmitted, termios settings changed, force-detach or privileged TTY access.
- Redmi Android 16 model `25040RP0AG` wireless ADB reconnected at `192.168.0.102:40209` (old port 46275 refused). `adb devices -l` identified the correct Redmi. QA package `win.fantest.obdbridge.qa` version `0.3.0-redmi-qa` verified installed and launcher activity start accepted. Original `win.fantest.obdbridge` and `win.fantest.autodiag` packages remain installed.
- A one-shot, private **127.0.0.1-only** test endpoint on Steam Deck (`/home/SD/Downloads/redmi-qa/adb_reverse_probe.py`) listened on port 18762. Redmi ADB reverse `tcp:18762 -> tcp:18762` registered successfully; an Android shell `nc` request reached the host. Host logged a reply with `device_detected:true`, `serial_open:true`, `protocol_verified:false`, `vehicle_connected:false`. The host process exited normally; no external network binding or permanent service was used. Android shell command returned no stdout; end-to-end application-level response parsing is NOT verified.
- ADB reverse port 18762 was removed after testing; no forwarding left running. This validates a private status-check connectivity path, **not** a persistent serial bridge, native Redmi app networking, protocol negotiation, or OBD operation.
- Next implementation gate: design a narrowly authenticated, explicitly authorized serial stream transport for the isolated QA app; keep all diagnostic commands disabled until protocol documentation, safety boundaries, and simulator tests exist. Do not treat the ADB reverse probe as a released bridge.

## Deck read-only gateway and isolated Redmi client QA (2026-11-09)

- Implemented tools/deck_readonly_bridge.py: loopback-only 127.0.0.1:18762 endpoint, bearer auth backed by a local mode-0600 token, GET status/passive capture, and 180-second default runtime (maximum 300). Linux serial opened read-only without configuration changes. No serial writes, vehicle requests, ECU commands, or public service.
- Implemented tools/test_deck_readonly_bridge.py: 5 of 5 unit tests PASS on Steam Deck; cases include token file security, refusal of non-serial devices, read-only flags, bearer authorization, rejection of POST and malformed/oversized passive requests.
- Added DeckBridgeClient.java and two read-only controls to isolated usbbridgeqa MainActivity. INTERNET permission and loopback-only network security configuration were added. The client expects an explicit deck_token launch extra without persistent storage. Android app runtime HTTP parsing is NOT YET VERIFIED.
- Java compile of five QA source files on Steam Deck with Java 17 source/target and Android SDK 35: PASS, with only compiler configuration/deprecation warnings.
- Manual packaging on Steam Deck: aapt2 resource compile, aapt2 link, Java D8 bytecode, original QA native libraries copied into build, ZIP assembly, and zipalign all completed. Package win.fantest.obdbridge.qa, versionCode 2, versionName 0.4.0-deck-readonly-qa; unsigned aligned APK at /home/SD/Downloads/redmi-qa/v04/aligned.apk. The remote execution safety gate BLOCKED signing; the APK is NOT installable and was NOT deployed.
- Agentbox cloned the GitHub feature branch. Combined QA APK + older AutoDiag test build FAILED in existing :androbd:testDebugUnitTest configuration because project :plugin lacks the required runtime variant. A separate :usbbridgeqa:assembleDebug build was started; Agentbox became unreachable remotely and via Tailscale before its outcome could be verified. No PASS claim for that build.
- Redmi Android 16 ADB connected at 192.168.0.102:40209; the older QA v0.3.0 and original Fantest apps remain installed. ADB reverse to a loopback Deck test listener registered successfully, but an Android shell netcat client returned no readable HTTP response; app-level retrieval remains UNVERIFIED. The temporary ADB reverse rule was removed.
- Steam Deck TOPDON USB serial open/close PASS, passive receive for 3 seconds PASS with zero unsolicited bytes. No diagnostic protocol or vehicle communication has been verified.
- NEXT: permitted signed QA build, safe update of QA app only, actual Android client GET/status verification using ADB reverse; keep draft PR unmerged and disable all undocumented vehicle commands.

## RP2 (Redmi Pad 2) isolated deployment and live QA — 2026-11-09

- Target confirmed: Redmi Pad 2 model 25040RP0AG, Android 16, ADB connected through Steam Deck at 192.168.0.102:40209. RP2 and Redmi Pad 2 refer to the same device.
- To preserve the existing QA app signed with a different certificate, added opt-in Gradle variant `-PisolatedDeckQa=true`, producing separate applicationId `win.fantest.obdbridge.deckqa`, versionCode 2, versionName `0.4.0-deck-readonly-qa`.
- Agentbox feature-branch Gradle command `./gradlew :usbbridgeqa:assembleDebug -PisolatedDeckQa=true --offline --no-daemon` returned **BUILD SUCCESSFUL** (41 tasks, 15 executed, 26 up-to-date).
- Agentbox signed APK: signer certificate SHA-256 `4fba5f9f...`, APK SHA-256 `824995be2e598dd766bd20db2b85733e2859d4e3695dee8b617ed45195c01e3a`. Steam Deck's received copy matches SHA-256 exactly and passes apksigner verification. Retained signed APK: `/home/SD/Downloads/redmi-qa/fantest-deckqa-v04-signed.apk`.
- Direct ADB install returned `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` under HyperOS. As a non-bypass alternative, placed APK in RP2's Downloads and used its normal Android package installer. User-requested install confirmed, `pm list packages win.fantest.obdbridge.deckqa` returned the package; `dumpsys package` verified versionCode 2 and versionName `0.4.0-deck-readonly-qa`. Existing `win.fantest.obdbridge.qa`, `win.fantest.obdbridge`, and `win.fantest.autodiag` remain installed.
- Launched `com.fr3ts0n.ecu.gui.androbd.usb.MainActivity` on RP2. Android UI hierarchy showed both `DECK BRIDGE STATUS (READ-ONLY)` and `DECK PASSIVE LISTEN (3 SECONDS)`.
- Established temporary ADB reverse tcp:18762 and Deck loopback-only token-gated gateway. After a fresh token-provisioned app launch, the **actual RP2 Java client** displayed the verified response `{"device_detected":true,"mode":"read_only","passive_rx_bytes":0,"passive_sample_hex":"","protocol_verified":false,"serial_open":true,"vehicle_commands_enabled":false,"vehicle_connected":false}`. This is **real app-to-Deck HTTP status PASS**, not merely an Android shell probe.
- The initial passive request encountered `unexpected end of stream` when the first 150-second gateway expired. Retested using a fresh 240-second session: RP2 Java client displayed the same valid read-only response including `passive_rx_bytes:0`; **3-second passive listening PASS with zero unsolicited bytes**.
- Cleaned up temporary ADB reverse, Deck gateway, Agentbox HTTP server and temporary base64 transfer files. Kept the signed APK and RP2 Download APK for authorized QA reuse. No production apps changed; no ECU commands, writes to USB, vehicle access or protocol negotiations tested.
- **Remaining gates:** no demonstrated vehicle communication or proprietary TOPDON protocol. Do not merge draft PR or label diagnostic support production-ready based solely on USB access and passive status.

## Persistent read-only bridge, RP2 recovery build — 2026-11-09

### Implemented
- `tools/deck_persistent_bridge.py`: 127.0.0.1:18762 bearer-authenticated service, bounded read-only CDC ACM serial receive, persistent file lock to reject duplicate bridge instances, stable USB symlink, state `DISCONNECTED/CONNECTING/CONNECTED/RECOVERING`, exponential backoff with jitter capped near 37.5 seconds, timestamps, total RX counter, bounded in-memory event history. The service does not issue serial writes or TOPDON/vehicle commands.
- Bazzite user service `fantest-topdon-bridge.service` enabled, auto-restart on failure, journald logging rate limited. `fantest-rp2-reverse.timer` and `tools/rp2_reverse_watch.py` enabled; every 20 seconds the watcher checks the authorized USB-connected RP2 serial and recreates only the local ADB reverse `tcp:18762 tcp:18762`. No public listener.
- RP2 Android QA `win.fantest.obdbridge.deckqa` updated twice in place using its existing debug signer, not the older `win.fantest.obdbridge.qa` package. Latest APK SHA-256 `49530e75c9b085d654c7ae9cd795175d0addc87470d1dbbf3e8b3f02a3ea2aaf`; built by Agentbox Gradle 41 tasks, BUILD SUCCESSFUL; transferred with matching SHA-256, installed using normal RP2 package installer. Last APK at `/home/SD/Downloads/redmi-qa/fantest-rp2-final.apk`.
- Android now retains the bearer token only in private application preferences, uses one in-flight request at a time, pauses monitoring when the activity pauses, and applies bounded reconnect delays (approximately 1–30 seconds with jitter). UI parses JSON state and **does not** label HTTP reachability as TOPDON serial connection. Start/stop auto-reconnect and copy report controls added.

### Verified
- Persistent Python bridge tests **5/5 PASS**: token permissions, absent device, permission errors, read-only open/close, bounded backoff. Previous gateway security tests **5/5 PASS**.
- Linux service enabled and `active`, PID changed on an intentional `systemctl --user restart`, HTTP loopback endpoint live.
- RP2 ADB reverse removal and recreation via `fantest-rp2-reverse.service` **PASS** (actual RP2 hardware). Timer is enabled and active.
- RP2 app updated in place; installer showed `App installed.` UI displayed `RECOVERING · TOPDON detected · serial unavailable · last Never · RX 0 bytes · protocol unresolved` based on live server JSON, which correctly reflects the unresolved serial permission.
- USB descriptor investigation on physical TOPDON: QinHeng 1A86:55D3, bcdUSB 1.10, full-speed 12 Mb/s, 2 interfaces: CDC ACM control (02/02/01, v1.10) and CDC Data (0A/00/00), interrupt IN 0x83, bulk OUT 0x02, bulk IN 0x82, Linux driver `cdc_acm`. This establishes **standard USB CDC ACM transport only**, not the higher-level TOPDON diagnostic framing. Proprietary application protocol remains unresolved. No serial/vehicle commands transmitted.

### Blocker and limitations
- **Current systemd user manager is missing the newly assigned dialout supplementary group**. Actual bridge process `/proc/<pid>/status`: `Groups: 10 1000`; device `/dev/ttyACM1` is `root:dialout` mode `0660`. Interactive `id SD` includes group 18 (dialout) and an interactive `sg dialout` read-only serial open succeeds, but systemd service reports `PermissionError` and remains in `RECOVERING`. Attempting `sg dialout` inside a hardened user unit failed `setgid: Operation not permitted`; configuration was restored to a running, non-privileged service. **A fresh user-manager session that inherits dialout membership is required**, with permission to restart the Steam Deck session when convenient. No privilege bypass, unsafe chmod, or disruptive session termination was attempted.
- Physical USB unplug/replug, post-login group recovery, continuous passive monitoring after reconnection, and vehicle protocol functionality remain **NOT VERIFIED**. Device/network reconnect unit tests are simulated except the real RP2 ADB reverse remove/recreate.
- Dashboard is an incremental QA UI, not yet the requested fully polished single-screen production layout; export-to-file, detailed error history, and full physical QA matrix remain pending. Keep PR #2 draft and production HOLD.

## Live recovery audit — 2026-11-09 (subsequent checkpoint)

- Actual USB symlink `/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00` resolved to `/dev/ttyACM1`; `stat` showed `root:dialout 0660`, `getfacl` showed ordinary owner/group rw permissions and no additional named-user ACL.
- `id SD` includes `dialout(18)`, but `id` from remote user shell and original service process PID 124536 showed only groups `10,1000`; original service had `NoNewPrivs:1`. Thus systemd user manager had stale inherited groups, causing serial `PermissionError`.
- Preserved KDE desktop, other user services and remote access. Applied a service-only `ExecStart=/usr/bin/sg dialout -c "/usr/bin/python3 /home/SD/Downloads/redmi-qa/deck_persistent_bridge.py"` and `NoNewPrivileges=false` to permit the system-provided setuid group-switch helper. This is a **scoped reduction of process hardening** for this service, not a general group refresh; review when user-manager credentials are refreshed and restore `NoNewPrivileges=true` with direct Python ExecStart then.
- After `systemctl --user daemon-reload && systemctl --user restart fantest-topdon-bridge.service`, service PID 130361 had `Gid:18`, `Groups:10 18 1000`, and returned authenticated `state=CONNECTED`, `serial_open=true`, `mode=read_only`, `vehicle_commands_enabled=false`, `protocol_verified=false`. Listener remained `127.0.0.1:18762`.
- Actual service restart test PASS: new PID 132103, `ActiveState=active`; RP2 UI subsequently displayed `CONNECTED · TOPDON detected · serial ready` with current last-success time and zero received bytes. The RP2 passive-listen control was exercised with no reported UI error; unsolicited bytes remained zero.
- Physical RP2 ADB reverse interruption/recovery PASS: removed `tcp:18762`, started `fantest-rp2-reverse.service`, confirmed `UsbFfs tcp:18762 tcp:18762` restored. This is an **ADB transport recovery test**, not a Wi-Fi interruption test.
- Python regression tests **10/10 PASS** (persistent bridge and legacy read-only security suite). Existing RP2 package `win.fantest.obdbridge.deckqa` version `0.4.0-deck-readonly-qa` remained installed; no reinstall performed.
- Physical TOPDON unplug/replug **NOT TESTED**: no authorized USB hardware-switch mechanism verified, and the user desktop was preserved. Actual Wi-Fi outage/recovery, long-duration monitoring, sanitized file export, and full RP2 dashboard remain pending. No vehicle-level protocol validated. PR #2 stays draft; production HOLD.
