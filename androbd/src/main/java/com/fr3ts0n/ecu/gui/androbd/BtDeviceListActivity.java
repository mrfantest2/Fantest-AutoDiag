/*
 * (C) Copyright 2015 by fr3ts0n <erwin.scheuch-heilig@gmx.at>
 * GPL-2.0-or-later
 */
package com.fr3ts0n.ecu.gui.androbd;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.ParcelUuid;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Classic discovery and pairing selection. Android's system pairing UI owns credentials/PIN entry. */
public class BtDeviceListActivity extends Activity {
 private String appearanceSignature;

    public static final String EXTRA_DEVICE_ADDRESS = "device_address";
    protected BluetoothAdapter mBtAdapter;
    protected ArrayAdapter<BluetoothDevice> mBtDevices;
    protected final List<BluetoothDevice> devices = new ArrayList<>();
    protected TextView status;
    private boolean receiverRegistered;
    private boolean discoveryTimedOut;
    private boolean started;
    private final Handler discoveryHandler = new Handler(Looper.getMainLooper());
    private final Runnable discoveryDeadline = () -> {
        if (!started) return;
        discoveryTimedOut = true;
        if (mBtAdapter != null && hasBluetoothPermissions()) {
            try { if (mBtAdapter.isDiscovering()) mBtAdapter.cancelDiscovery(); }
            catch (SecurityException ignored) { }
        }
        setStatus("Discovery timed out · " + devices.size() + " device(s) found. Try Scan again or Android settings.");
    };
    private boolean permissionRequested;
    private String pendingBondAddress;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            BluetoothDevice device = getDeviceExtra(intent);
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                if (device != null) addDevice(device);
                int rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, (short) 0);
                setStatus("Searching nearby Classic devices…  " + devices.size() + " found");
            } else if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                setStatus("Searching for Classic adapters…");
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                discoveryHandler.removeCallbacks(discoveryDeadline);
                if (pendingBondAddress == null) {
                    String state = discoveryTimedOut ? "Discovery timed out · " : "Discovery complete · ";
                    setStatus(state + devices.size() + " device(s) found. Try Scan again or Android settings.");
                }
            } else if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action) && device != null
                    && pendingBondAddress != null && pendingBondAddress.equals(device.getAddress())) {
                int state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR);
                if (state == BluetoothDevice.BOND_BONDED) {
                    selectDevice(device);
                } else if (state == BluetoothDevice.BOND_NONE) {
                    pendingBondAddress = null;
                    setStatus("Pairing cancelled or failed. Select the device to try again.");
                } else {
                    setStatus("Complete pairing in Android's system dialog…");
                }
            }
        }
    };

    @Override protected void onCreate(Bundle saved) {
        appearanceSignature=Appearance.apply(this,false);
        super.onCreate(saved);
        setResult(RESULT_CANCELED);
        mBtAdapter = BluetoothAdapter.getDefaultAdapter();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(10));
        setContentView(root);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(dp(20)+bars.left,dp(14)+bars.top,dp(20)+bars.right,dp(10)+bars.bottom);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText(pickerTitle());
        title.setTextSize(24);
        title.setPadding(0, 0, 0, dp(6));
        root.addView(title);

        TextView help = new TextView(this);
        help.setText(pickerHelpText());
        help.setTextSize(15);
        help.setPadding(0, 0, 0, dp(8));
        root.addView(help);

        status = new TextView(this);
        status.setText("Checking Bluetooth…");
        status.setTextSize(14);
        status.setPadding(0, dp(4), 0, dp(8));
        root.addView(status);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button rescan = new Button(this);
        rescan.setText("Scan again");
        rescan.setMinHeight(dp(48));
        rescan.setOnClickListener(v -> startDeviceScan());
        actions.addView(rescan, new LinearLayout.LayoutParams(0, -2, 1));
        Button settings = new Button(this);
        settings.setText("Bluetooth settings");
        settings.setMinHeight(dp(48));
        settings.setOnClickListener(v -> openBluetoothSettings());
        actions.addView(settings, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(actions);

        mBtDevices = new ArrayAdapter<BluetoothDevice>(this, android.R.layout.simple_list_item_1, devices) {
            @Override public View getView(int position, View convert, ViewGroup parent) {
                TextView row = convert instanceof TextView ? (TextView) convert
                        : (TextView) getLayoutInflater().inflate(android.R.layout.simple_list_item_1, parent, false);
                BluetoothDevice device = getItem(position);
                String name = safeName(device);
                String bond = selectionLabel(device);
                String hint = BluetoothAdapterPolicy.candidateLabel(name);
                row.setText(deviceDetails(device, name, bond, hint));
                row.setTextSize(14);
                row.setMinHeight(dp(76));
                row.setPadding(dp(12), dp(8), dp(12), dp(8));
                return row;
            }
        };
        TextView emptyView = new TextView(this);
        emptyView.setText(emptyListText());
        emptyView.setTextSize(16);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(24), dp(16), dp(24), dp(16));
        root.addView(emptyView, new LinearLayout.LayoutParams(-1, 0, 1));

        ListView list = new ListView(this);
        list.setAdapter(mBtDevices);
        list.setEmptyView(emptyView);
        list.setOnItemClickListener((parent, view, position, id) -> choose(mBtDevices.getItem(position)));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    protected void choose(BluetoothDevice device) {
        if (device == null || !hasBluetoothPermissions()) {
            setStatus("Bluetooth permission is required. Grant access and reopen this picker.");
            return;
        }
        if (!BluetoothProtocolPolicy.mayIdentify(safeName(device), safeAddress(device))) {
            showMetadata(device);
            return;
        }
        try {
            if (device.getBondState() == BluetoothDevice.BOND_BONDED) {
                selectDevice(device);
                return;
            }
        } catch (SecurityException e) { setStatus("Bluetooth permission changed. Grant Nearby devices access."); return; }
        pendingBondAddress = device.getAddress();
        cancelDiscovery();
        setStatus("Pairing requested. Confirm in Android's system dialog; the scanner will connect only after pairing completes.");
        try {
            boolean requested = device.createBond();
            if (!requested) {
                pendingBondAddress = null;
                setStatus("Android could not start pairing. Open Bluetooth settings to pair this adapter.");
            }
        } catch (SecurityException e) {
            pendingBondAddress = null;
            setStatus("Bluetooth permission changed. Grant Nearby devices access and retry.");
        }
    }

    protected void selectDevice(BluetoothDevice device) {
        if (device == null) return;
        if (!BluetoothProtocolPolicy.mayIdentify(safeName(device), safeAddress(device))) { showMetadata(device); return; }
        pendingBondAddress = null;
        Intent result = new Intent().putExtra(EXTRA_DEVICE_ADDRESS, device.getAddress());
        setResult(RESULT_OK, result);
        finish();
    }

    protected void addDevice(BluetoothDevice device) {
        if (device == null) return;
        for (BluetoothDevice current : devices) {
            if (safeAddress(current).equals(safeAddress(device))) return;
        }
        devices.add(device);
        mBtDevices.notifyDataSetChanged();
    }

    private void showMetadata(BluetoothDevice device) {
        cancelDiscovery();
        StringBuilder details = new StringBuilder(safeName(device)).append("\n").append(safeAddress(device));
        try {
            details.append("\n").append(device.getBondState() == BluetoothDevice.BOND_BONDED ? "Paired" : "Not paired");
            details.append("\nProtocol unknown / unsupported\nDiagnostics unavailable\nLive telemetry unavailable\nRaw CAN capture unavailable\n\nCached services (metadata only):");
            ParcelUuid[] uuids = device.getUuids();
            if (uuids == null || uuids.length == 0) details.append("\nNo cached service UUIDs");
            else for (ParcelUuid uuid : uuids) details.append("\n").append(uuid);
        } catch (SecurityException e) { details.append("\nBluetooth permission required"); }
        details.append("\n\nNo connection, pairing change, SDP request or diagnostic commands initiated.\nUse the official TopScan app for TopScan diagnostics.");
        setStatus("Protocol unknown / unsupported. Metadata inspection only.");
        new AlertDialog.Builder(this).setTitle("Bluetooth metadata").setMessage(details.toString())
                .setPositiveButton("Close", null).show();
    }

    protected String pickerTitle() { return "Bluetooth Classic adapters"; }

    protected String pickerHelpText() {
        return "ELM327/STN candidates can be identified. Unknown devices expose cached metadata only. TOPDON diagnostics require the official TopScan app.";
    }

    protected String selectionLabel(BluetoothDevice device) {
        try {
        return !BluetoothProtocolPolicy.mayIdentify(safeName(device), safeAddress(device))
                ? "Protocol unknown · tap for metadata"
                : device.getBondState() == BluetoothDevice.BOND_BONDED ? "Paired · tap to identify" : "Tap to pair";
        } catch (SecurityException e) { return "Bluetooth permission required"; }
    }

    protected String emptyListText() { return "No Bluetooth devices found yet. Pair an adapter in Android settings or scan again."; }

    protected String transportLabel(BluetoothDevice device) { return "Classic SPP"; }

    protected String deviceDetails(BluetoothDevice device, String name, String bond, String hint) {
        return name + "\n" + safeAddress(device) + "\n" + transportLabel(device) + " · " + bond + " · " + hint;
    }

    protected void refreshDeviceRows() { if (mBtDevices != null) mBtDevices.notifyDataSetChanged(); }

    protected void setStatus(String message) {
        if (status != null) status.setText(message);
    }

    protected boolean hasBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        if (!hasBluetoothPermissions()) {
            if (!permissionRequested) {
                permissionRequested = true;
                requestPermissions(Build.VERSION.SDK_INT >= 31
                        ? new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}
                        : new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            } else {
                setStatus("Bluetooth permission required. Grant Nearby devices in app settings, then reopen.");
            }
            return;
        }
        registerBluetoothReceiver();
        startDeviceScan();
    }

    private void registerBluetoothReceiver() {
        if (receiverRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }
        receiverRegistered = true;
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code == 1) {
            if (started && hasBluetoothPermissions()) {
                registerBluetoothReceiver();
                startDeviceScan();
            } else {
                setStatus("Bluetooth access denied. Grant access in app settings to discover adapters.");
            }
        }
    }

    protected boolean radioReady() {
        if (!hasBluetoothPermissions()) {
            setStatus("Bluetooth permission required. Grant Nearby devices access and reopen.");
            return false;
        }
        if (mBtAdapter == null) {
            setStatus("This device has no Bluetooth adapter.");
            return false;
        }
        try {
            if (mBtAdapter.isEnabled()) return true;
        } catch (SecurityException ignored) { }
        setStatus("Bluetooth is off or unavailable. Turn it on in Android settings.");
        return false;
    }

    protected void startDeviceScan() {
        if (!started || !hasBluetoothPermissions()) return;
        if (mBtAdapter == null) {
            setStatus("This device has no Bluetooth adapter.");
            return;
        }
        try {
            if (!mBtAdapter.isEnabled()) {
                setStatus("Bluetooth is off. Turn it on in Android settings.");
                return;
            }
            discoveryHandler.removeCallbacks(discoveryDeadline);
            discoveryTimedOut = false;
            cancelDiscovery();
            devices.clear();
            for (BluetoothDevice paired : mBtAdapter.getBondedDevices()) addDevice(paired);
            boolean startedDiscovery = mBtAdapter.startDiscovery();
            if (startedDiscovery) {
                setStatus("Searching for Classic adapters… " + devices.size() + " paired device(s) listed");
                discoveryHandler.postDelayed(discoveryDeadline, 15_000L);
            } else {
                setStatus("Classic discovery unavailable. Paired devices remain selectable; try Scan again or Android settings.");
            }
        } catch (SecurityException e) {
            setStatus("Bluetooth permission changed. Grant access and reopen this picker.");
        }
    }

    protected void stopDeviceScan() { cancelDiscovery(); }

    private void cancelDiscovery() {
        if (mBtAdapter != null && hasBluetoothPermissions()) {
            try { if (mBtAdapter.isDiscovering()) mBtAdapter.cancelDiscovery(); }
            catch (SecurityException ignored) { }
        }
    }

    @Override protected void onStop() {
        started = false;
        discoveryHandler.removeCallbacks(discoveryDeadline);
        stopDeviceScan();
        if (receiverRegistered) {
            try { unregisterReceiver(receiver); } catch (IllegalArgumentException ignored) { }
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void openBluetoothSettings() {
        cancelDiscovery();
        try { startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        catch (RuntimeException e) { Toast.makeText(this, "Bluetooth settings are unavailable", Toast.LENGTH_LONG).show(); }
    }

    private String safeName(BluetoothDevice device) {
        try {
            String value = device.getName();
            return value == null || value.trim().isEmpty() ? "Unknown Bluetooth device" : value;
        } catch (SecurityException e) { return "Bluetooth device"; }
    }

    private String safeAddress(BluetoothDevice device) {
        try { return device.getAddress(); } catch (SecurityException e) { return "Address hidden by Android"; }
    }

    @SuppressWarnings("deprecation")
    private BluetoothDevice getDeviceExtra(Intent intent) {
        try {
            if (Build.VERSION.SDK_INT >= 33) return intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
            return intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
        } catch (SecurityException e) { return null; }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
@Override protected void onResume(){super.onResume();Appearance.bars(this); if(!Appearance.signature(this).equals(appearanceSignature)){appearanceSignature=Appearance.signature(this);recreate();return;}}
}
