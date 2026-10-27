# Deck Bluetooth Repair

A separate Android utility for the rooted BlissOS Steam Deck. Package: win.fantest.bluetoothrepair. It does not replace AutoDiag or clear Bluetooth pairings.

Open the app and tap **Repair now**. The app reports the actual radio state, controller and USB power policy. Automatic repair is ON by default; use the app's toggle to disable it. Bluetooth settings are available from the same screen.

## Local operation
This Deck has root ADB but no app-accessible su executable. A dedicated init service runs a local root helper from this installed APK. The helper exposes only STATUS, REPAIR, AUTO_ON and AUTO_OFF on an abstract Unix socket. It verifies the caller's kernel-reported UID against the installed utility's UID (root is allowed for device QA). The app verifies that the helper peer is root. There is no TCP listener, INTERNET permission, arbitrary command argument or exported command receiver.

Automatic checks run once per minute, without a wake lock. Repair requires two consecutive observations of framework OFF while global bluetooth_on still requests ON. Deliberate OFF, transitions and unknown states do not trigger it. The policy limits automatic attempts to three per rolling hour, with at least five minutes between attempts. Manual repair remains available.

Repair is delegated to the existing root-owned bounded recovery script. Automatic mode rechecks user OFF intent; explicit manual mode can turn Bluetooth back on. The script targets only the verified internal USB controller when reattaching its driver. No pairing database is deleted. The app cannot guarantee recovery from every hardware/firmware fault and reports failure if the radio remains OFF.

The helper is independent of the Android UI process, so closing the app does not disable enabled protection. The automatic preference persists in root-owned /data/local/fantest-bluetooth/automatic-disabled. Turning the toggle OFF disables runtime monitoring repairs; the existing boot script also respects deliberately disabled Bluetooth.

## Build
```
gradlew.bat :bluetoothrepair:testDebugUnitTest :bluetoothrepair:assembleDebug --offline --no-daemon
```
Five deterministic policy tests cover repeated faults, deliberate OFF, disabled protection, unknown/transitional states, cooldown and hourly limits. Physical tests are recorded in docs/CP019_BLUETOOTH_REPAIR_APP.md.

## Deployment
This is device maintenance for this specific Deck, not a general-purpose APK-only installer.
1. Install the debug APK with adb install -r, preserving any existing app data.
2. Keep /data/adb/modules/sda_bt_recovery/service.sh synchronized with tools/steamdeck-bluetooth/service.sh.
3. Install deployment/start-helper.sh at /data/local/fantest-bluetooth/start-helper.sh, root-owned mode 700; its parent directory is mode 700.
4. Install deployment/fantest-bluetooth-repair.rc at /vendor/etc/init/fantest-bluetooth-repair.rc, root-owned mode 644, using authorized root maintenance.
5. Reboot once so init loads the service definition. It resolves the installed APK path and UID at startup; no embedded keys or account credentials are needed.
The current device is SELinux permissive; this work does not change that setting. An OS image update may remove the custom init file and existing boot hook.

Rollback: turn automatic repair OFF, stop the fantest-bt-repair init service as root, remove its custom init file and launcher, and restore the backed-up recovery script if desired. Preserve later maintenance changes before restoring. Uninstalling the utility APK alone is not a complete root-helper uninstall.

This utility repairs Bluetooth availability. Native TOPDON diagnostic access still requires a supported, authorized adapter protocol.
