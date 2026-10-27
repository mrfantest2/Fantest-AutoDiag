#!/system/bin/sh
LOG=/data/local/tmp/sda-bt-recovery.log
LOCK=/data/local/tmp/sda-bt-recovery-$(cat /proc/sys/kernel/random/boot_id).lock
mkdir "$LOCK" 2>/dev/null || exit 0
trap 'rmdir "$LOCK"' EXIT
exec >> "$LOG" 2>&1
echo "BEGIN $(date) boot=$(cat /proc/sys/kernel/random/boot_id)"
# Keep the verified internal Bluetooth USB controller awake after driver rebind.
pin_bt_power() {
  P=/sys/bus/usb/devices/3-5
  if [ "$(cat "$P/idVendor" 2>/dev/null)" = "13d3" ] &&
     [ "$(cat "$P/idProduct" 2>/dev/null)" = "3553" ]; then
    echo on > "$P/power/control"
  fi
}
sleep 15
for attempt in 1 2 3; do
  pin_bt_power
  if dumpsys -t 3 bluetooth_manager | grep -q 'state: ON'; then
    echo "PASS Bluetooth ON attempt=$attempt $(date)"
    exit 0
  fi
  echo "RECOVERY attempt=$attempt hci=$(ls /sys/class/bluetooth)"
  cmd bluetooth_manager disable
  sleep 2
  if [ ! -e /sys/class/bluetooth/hci0 ] && [ -e /sys/bus/usb/devices/3-5:1.0 ]; then
    echo on > /sys/bus/usb/devices/3-5/power/control
    echo 3-5:1.0 > /sys/bus/usb/drivers/btusb/unbind
    sleep 2
    echo 3-5:1.0 > /sys/bus/usb/drivers/btusb/bind
    sleep 3
    pin_bt_power
  fi
  pm enable --user 0 com.android.bluetooth
  cmd bluetooth_manager enable
  sleep 8
done
dumpsys -t 3 bluetooth_manager | head -7
echo "END bounded recovery $(date)"
