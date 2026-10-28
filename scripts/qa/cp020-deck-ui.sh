#!/system/bin/sh
DIR=/data/local/tmp/fantest-cp020-acceptance
mkdir -p "$DIR"
if [ "$1" = worker ]; then
  am instrument -w -e class com.fr3ts0n.ecu.gui.androbd.CanOfflineDeviceTest,com.fr3ts0n.ecu.gui.androbd.ScannerDeviceTest,com.fr3ts0n.ecu.gui.androbd.VehiclePhotoLoaderDeviceTest win.fantest.autodiag.test/androidx.test.runner.AndroidJUnitRunner > "$DIR/ui-tests.txt" 2>&1
  echo "$?" > "$DIR/exit-code.txt"
  rm -f "$DIR/running.pid"
  exit 0
fi
if [ -f "$DIR/running.pid" ] && kill -0 "$(cat "$DIR/running.pid")" 2>/dev/null; then
  echo "Already running PID $(cat "$DIR/running.pid")"
  exit 0
fi
nohup sh "$0" worker > "$DIR/launcher.log" 2>&1 < /dev/null &
echo "$!" > "$DIR/running.pid"
echo "Device-local acceptance launched: $!"
