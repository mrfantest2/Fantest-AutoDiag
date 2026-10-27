# BlissOS Steam Deck Bluetooth recovery

Device-specific root maintenance script, separate from the AutoDiag APK. It preserves Bluetooth application data and pairings. Do not install on unrelated hardware.

Existing boot hook: /system/etc/init.sh invokes /data/adb/modules/sda_bt_recovery/service.sh after boot completion. The updated script retains that bounded recovery flow and its existing three-attempt limit; no resident polling daemon is added.

## Observed recurrence, 2026-10-28
Android Bluetooth repeatedly crashed at startup with the internal controller exposed as hci1. The previous bounded recovery restored hci0 and Android ON. The USB device at 3-5, VID 13d3/PID 3553, was using auto with runtime status suspended.

The old recovery wrote power/control=on before USB driver reattachment. After reattachment, the policy was observed back at auto. The updated pin_bt_power function verifies that internal controller's VID/PID and sets power/control=on on every recovery pass, including the already-ON fast path, and again after driver reattachment.

This addresses the observed power-policy reset and restores the known working controller state. It does not establish the ultimate cause of every suspend/resume or controller-renumbering failure.

## Applied and tested
- Original script backed up on device under /data/local/tmp/sda-startup-backup/20261028/service.sh.before.
- Updated script passed Android sh -n and replaced the existing module script with mode 755.
- Bluetooth OFF/ON cycle: Android ON, hci0 retained, policy on.
- Controlled btusb reattachment reproduced policy auto; updated recovery restored Android ON, hci0, policy on, runtime active.
- Subsequent status check remained ON. Updated full reboot, overnight stability and physical sleep/resume acceptance are pending.
- Pairing data was never cleared or rewritten by these maintenance commands.
- Power policy keeps this USB controller awake; idle-power impact has not been measured.

Pre-app repair script SHA-256 (historical):
3f0843c8b7ac8be213010edf431e72ff715e24d4c5dfc63d7e960b1721721b8d

The boot hook predates this update and passed two historical reboot tests. This update did not reboot the Deck or alter ADB/Tailscale configuration. An OS update may replace the system init hook.

Rollback: restore the backed-up script to its existing module path. Preserve any later concurrent maintenance changes before restoring.

The repair app follow-up adds manual/auto modes and respects deliberate OFF at boot. The currently deployed script supersedes the historical hash above; see bluetoothrepair/README.md and docs/CP019_BLUETOOTH_REPAIR_APP.md.