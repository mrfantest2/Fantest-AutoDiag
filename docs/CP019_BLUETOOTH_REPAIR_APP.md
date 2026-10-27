# CP019 Deck Bluetooth Repair app

Date: 2026-10-28 Asia/Dubai.
Starting baseline: 8d051c333c18a31cf94ae7e2fc7de54be21e1d96.
Implementation commit: 4c183f30f9f47bc8dee7be8390d2838e184a6c8c.
Separate Android package win.fantest.bluetoothrepair, version 1.0/code 1. AutoDiag package/data remain unchanged.

## Delivered behavior
The Deck launcher has Deck Bluetooth Repair with a blue Bluetooth icon. Repair now invokes the bounded device-specific recovery; automatic protection is ON by default and remains available with the UI closed. Status reports real Android radio/controller/power state. The user can toggle automatic repair, refresh status or open Bluetooth settings.

This Deck has root ADB but no su binary accessible to apps. A dedicated init service runs a root local-socket helper from the installed utility APK. Kernel peer UID validation permits only this app UID and root QA; the app verifies the helper's root UID. Only four fixed operations exist, with bounded command input and no arbitrary shell arguments or TCP listener. The APK requests no INTERNET permission.

The helper checks once a minute without a wake lock. Two consecutive OFF observations with desired-ON are required; deliberate OFF, unknown and transitional states do not trigger repair. Five-minute cooldown and three attempts per rolling hour are enforced within a helper session. Restarting the helper resets the in-memory attempt history.
The existing startup recovery script now distinguishes explicit manual repair from automatic/boot recovery. Automatic operation rechecks deliberate OFF intent; manual repair can turn the radio on. It preserves pairings and applies power policy only to the verified internal controller.

## Build and automated tests
Command: gradlew.bat :bluetoothrepair:testDebugUnitTest :bluetoothrepair:assembleDebug :androbd:testDebugUnitTest --offline --no-daemon.
Build PASS. Five new deterministic policy tests PASS, zero failures/errors. The initial stub produced two expected failures while three negative guards already passed.
AutoDiag's unchanged 100-test regression task was UP-TO-DATE in the final build; no new AutoDiag source behavior was introduced.
Existing Gradle deprecation warnings remain.
Final APK SHA-256: F9F24FFA972F8F8EA5F8E69FC2AD18B8EEF5BFB5E2A332EA06220EFC8F0CBD67.
Installed package version/code read back; adb install -r returned Success.

## Physical validation on Steam Deck
- App displayed ON, controller hci0, USB power on and local helper running.
- Manual repair: deliberately disabled Bluetooth, pressed Repair now, observed Repairing then ON/completed. Repeated after reboot using the final manual-mode script; completion recorded at 03:15:21.
- Reboot: boot ID changed from 9aa0c412-b64b-4441-ad8e-8ff0863d627f to a4847439-47d0-4c3f-bb7b-6dd097aa73ef. init.svc.fantest-bt-repair=running; Bluetooth came ON. Remote connectivity returned after a delay; stale ADB transport was reconnected. No PC launch of the helper was needed after reboot.
- Deliberate OFF: app force-stopped, desired setting 0 and framework OFF retained from 03:08:34 through 03:10:53, with no new repair event.
- Automatic fault recovery: at 03:11:09 changed only desired setting to 1 while radio remained OFF and UI remained force-stopped. Helper began auto repair at 03:12:46 and completed ON at 03:13:12. Root status returned completed, busy=false and controller hci0.
- Automatic preference OFF persisted across explicit init-service restart; it was re-enabled through the app, leaving automatic=true.
- Local socket isolation: native status client as UID 0 and utility UID 10305 received JSON status; the same client as other app UID 10296 received no status response. Unsupported operation returned a rejection JSON.
- Final landscape screenshot visually reviewed: ON, power on, automatic ON and repair completed. UI hierarchy saved. No pairing database was cleared.
- Shell syntax checks passed for launcher and recovery script. Root helper is independent of the UI process. Overnight/extended sleep-resume testing and idle-power measurement are not claimed.

Evidence directory on MASTER-PC: C:\Projects\CP019-deliverables\evidence.
Device init file: /vendor/etc/init/fantest-bluetooth-repair.rc.
Root launcher: /data/local/fantest-bluetooth/start-helper.sh (directory/launcher mode 700).
Recovery script SHA-256: 0e8fa18fad837c593ff5a24f75b9ea28a0d715bb61a24b995cf1f81eb7079b9a.
Backup before app-mode update: /data/local/tmp/sda-startup-backup/20261028/service.sh.before-app.
The standard mount utility stalled while enumerating this system's large mount table; a fixed-target native remount helper completed the maintenance remount. Source is in deployment/remount-root.c. The device was subsequently rebooted. No SELinux-mode change was made.
Java shell probes attempted before restoring root ADB were killed; final UID-isolation evidence comes from the native read-only socket client, not those inconclusive probes.

## Return to native AutoDiag OBD work
Reviewed TOPDON's public TOPDONOBD reference at 6ea94bc36cd1dfb35dc71d875b3c83318df813de.
README describes ELM327 iOS use. Source HBLEDataManage.m sends textual service/PID plus carriage return over BLE characteristic FFF2 and parses a prompt; HMBLECenterHandle.m uses FFF1 notifications. These do not document the observed TopScan07DS Classic SPP/vendor service or its authorization/init protocol.
Reference: https://github.com/TopdonTechnology/TOPDONOBD .
No code was copied, proprietary commands tried, ATZ repeated, licensing bypassed or ECU writes performed.
Bluetooth availability is now repaired and self-service. Native TopScan identity/OBD/raw CAN remain unverified; the manufacturer-supported model-specific host interface is still required. Offline recordings are not counted as native diagnostics.
