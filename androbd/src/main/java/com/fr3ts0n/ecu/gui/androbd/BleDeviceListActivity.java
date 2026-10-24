package com.fr3ts0n.ecu.gui.androbd;

import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** BLE scanner. Discovered service UUIDs are hints; a successful GATT serial profile is required. */
public class BleDeviceListActivity extends BtDeviceListActivity {
    private static final long SCAN_WINDOW_MS = 20_000L;
    private final Handler scanHandler = new Handler(Looper.getMainLooper());
    private final Map<String, Boolean> serialProfiles = new HashMap<>();
    private final Map<String, Integer> signalStrength = new HashMap<>();
    private BluetoothLeScanner leScanner;
    private boolean scanning;
    private long lastRowRefresh;

    private final Runnable scanDeadline = () -> {
        stopBleScan();
        setStatus("BLE scan complete · " + devices.size() + " device(s) found. Profile compatibility is unverified until connection.");
    };

    @Override protected void startDeviceScan() {
        if (scanning || !radioReady()) return;
        try {
            leScanner = mBtAdapter.getBluetoothLeScanner();
            if (leScanner == null) {
                setStatus("Bluetooth LE scanner unavailable. Check Android settings.");
                return;
            }
            devices.clear();
            serialProfiles.clear();
            signalStrength.clear();
            lastRowRefresh = 0L;
            refreshDeviceRows();
            setStatus("Scanning for BLE peripherals · checks known serial profiles…");
            scanning = true;
            leScanner.startScan(scanCallback);
            scanHandler.removeCallbacks(scanDeadline);
            scanHandler.postDelayed(scanDeadline, SCAN_WINDOW_MS);
        } catch (SecurityException | IllegalStateException e) {
            scanning = false;
            setStatus("BLE scan unavailable. Check Bluetooth permission and radio state.");
        }
    }

    @Override protected void stopDeviceScan() {
        stopBleScan();
    }

    private void stopBleScan() {
        scanning = false;
        scanHandler.removeCallbacks(scanDeadline);
        if (leScanner != null && hasBluetoothPermissions()) {
            try { leScanner.stopScan(scanCallback); }
            catch (SecurityException | IllegalStateException ignored) { }
        }
        leScanner = null;
        refreshDeviceRows();
    }

    @Override protected String pickerTitle() { return "Bluetooth LE adapters"; }

    @Override protected String pickerHelpText() {
        return "Select a BLE adapter to connect through a GATT serial profile. Advertised services and device names are only hints; the scanner verifies supported serial transport and ELM327/STN identity after connection.";
    }

    @Override protected String selectionLabel(BluetoothDevice device) {
        return device.getBondState() == BluetoothDevice.BOND_BONDED
                ? "Paired · tap to connect" : "Tap to connect · Android may request pairing if required";
    }

    @Override protected void choose(BluetoothDevice device) {
        if (device == null) {
            setStatus("Select a BLE peripheral to connect.");
            return;
        }
        selectDevice(device);
    }

    @Override protected String emptyListText() {
        return "No BLE peripherals found yet. Confirm the adapter is powered and advertising, then scan again.";
    }

    @Override protected String transportLabel(BluetoothDevice device) {
        String address;
        try { address = device.getAddress(); } catch (SecurityException e) { return "BLE · address hidden"; }
        Boolean recognized = serialProfiles.get(address);
        Integer rssi = signalStrength.get(address);
        String profile = Boolean.TRUE.equals(recognized)
                ? "known serial service advertised · still unverified"
                : "serial service not advertised · unknown";
        return "BLE · " + profile + (rssi == null ? "" : " · " + rssi + " dBm");
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override public void onScanResult(int callbackType, ScanResult result) {
            record(result);
        }
        @Override public void onBatchScanResults(java.util.List<ScanResult> results) {
            for (ScanResult result : results) record(result);
        }
        @Override public void onScanFailed(int errorCode) {
            stopBleScan();
            setStatus("BLE discovery failed (" + errorCode + "). Select Scan again to retry.");
        }
    };

    private void record(ScanResult result) {
        if (!scanning || result == null || result.getDevice() == null) return;
        BluetoothDevice device = result.getDevice();
        try {
            String address = device.getAddress();
            boolean serial = false;
            if (result.getScanRecord() != null && result.getScanRecord().getServiceUuids() != null) {
                for (android.os.ParcelUuid uuid : result.getScanRecord().getServiceUuids()) {
                    UUID value = uuid == null ? null : uuid.getUuid();
                    if (BluetoothAdapterPolicy.isKnownBleSerialService(value)) {
                        serial = true;
                        break;
                    }
                }
            }
            serialProfiles.put(address, serial);
            signalStrength.put(address, result.getRssi());
            addDevice(device);
            long now = SystemClock.elapsedRealtime();
            if (BluetoothAdapterPolicy.shouldRefreshScanRows(lastRowRefresh, now)) {
                refreshDeviceRows();
                lastRowRefresh = now;
            }
        } catch (SecurityException e) {
            setStatus("Bluetooth permission changed. Reopen and grant Nearby devices access.");
            stopBleScan();
        }
    }
}
