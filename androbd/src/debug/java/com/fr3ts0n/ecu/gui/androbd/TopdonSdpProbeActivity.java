package com.fr3ts0n.ecu.gui.androbd;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.widget.TextView;
import java.util.Date;

public final class TopdonSdpProbeActivity extends Activity {
    private static final String TAG = "TopdonSdpProbe";
    private static final String ADDRESS = "38:D6:E0:05:F9:D4";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private boolean waiting;
    private long started;
    private BluetoothDevice target;
    private BroadcastReceiver receiver;
    private final Runnable timeout = () -> {
        if (waiting) { waiting = false; record("TIMEOUT: no matching ACTION_UUID after " + (System.currentTimeMillis()-started) + " ms"); cleanup(); }
    };
    private void record(String line) {
        String value = new Date() + " " + line;
        Log.i(TAG, value);
        if (status != null) status.append(value + "\n");
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(24,24,24,24);
        setContentView(status);
        record("SDP probe started for " + ADDRESS);
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            record("BLOCKED: BLUETOOTH_CONNECT permission not granted");
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 42);
            return;
        }
        probe();
    }
    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(code, perms, grants);
        if (code == 42 && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) probe();
        else record("BLOCKED: permission denied");
    }
    private void probe() {
        BluetoothManager manager = (BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) { record("BLOCKED: Bluetooth adapter missing or OFF"); return; }
        try {
            target = adapter.getRemoteDevice(ADDRESS);
            record("Bond state=" + target.getBondState() + " (12=BONDED), type=" + target.getType());
            if (target.getBondState() != BluetoothDevice.BOND_BONDED) { record("BLOCKED: target not bonded"); return; }
            ParcelUuid[] cached = target.getUuids();
            record("CACHED UUIDs=" + format(cached));
            receiver = new BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    if (!BluetoothDevice.ACTION_UUID.equals(intent.getAction())) return;
                    BluetoothDevice device = Build.VERSION.SDK_INT >= 33
                        ? intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class)
                        : intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device == null || !ADDRESS.equalsIgnoreCase(device.getAddress())) return;
                    if (!waiting) { record("Late ACTION_UUID ignored"); return; }
                    waiting = false;
                    ParcelUuid[] found = Build.VERSION.SDK_INT >= 33
                        ? intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID, ParcelUuid.class)
                        : (ParcelUuid[])intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID);
                    record("FRESH ACTION_UUID after " + (System.currentTimeMillis()-started) + " ms; UUIDs=" + format(found));
                    cleanup();
                }
            };
            IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_UUID);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            else registerReceiver(receiver, filter);
            started = System.currentTimeMillis();
            waiting = true;
            boolean initiated = target.fetchUuidsWithSdp();
            record("fetchUuidsWithSdp() initiated=" + initiated);
            if (!initiated) { waiting = false; record("FAILED: SDP request not started"); cleanup(); return; }
            handler.postDelayed(timeout, 18000);
        } catch (SecurityException e) {
            record("SECURITY: " + e.getClass().getSimpleName() + " " + e.getMessage());
            cleanup();
        } catch (RuntimeException e) {
            record("ERROR: " + e.getClass().getSimpleName() + " " + e.getMessage());
            cleanup();
        }
    }
    private static String format(ParcelUuid[] uuids) {
        if (uuids == null) return "NULL";
        if (uuids.length == 0) return "EMPTY";
        StringBuilder out = new StringBuilder();
        for (ParcelUuid uuid : uuids) out.append(uuid).append(" ");
        return out.toString();
    }
    private void cleanup() {
        handler.removeCallbacks(timeout);
        if (receiver != null) {
            try { unregisterReceiver(receiver); record("Receiver unregistered"); }
            catch (IllegalArgumentException e) { record("Receiver already unregistered"); }
            receiver = null;
        }
    }
    @Override protected void onDestroy() { waiting = false; cleanup(); super.onDestroy(); }
}
