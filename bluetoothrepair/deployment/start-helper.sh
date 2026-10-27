#!/system/bin/sh
# Root-owned launcher. Resolve the installed app after package updates.
umask 077
PKG=win.fantest.bluetoothrepair
APK=$(pm path "$PKG" | sed -n 's/^package://p' | head -1)
APP_UID=$(cmd package list packages -U "$PKG" | sed -n 's/.*uid:\([0-9]*\).*/\1/p' | head -1)
[ -f "$APK" ] || exit 1
case "$APP_UID" in ''|*[!0-9]*) exit 1;; esac
export CLASSPATH="$APK"
exec /system/bin/app_process /system/bin win.fantest.bluetoothrepair.RootBridge "$APP_UID"
