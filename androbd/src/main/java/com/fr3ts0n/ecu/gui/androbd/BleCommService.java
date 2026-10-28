package com.fr3ts0n.ecu.gui.androbd;

import static java.util.logging.Level.SEVERE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.RequiresApi;
import androidx.annotation.RequiresPermission;

import com.fr3ts0n.prot.ProtUtils;
import com.fr3ts0n.prot.TelegramListener;
import com.fr3ts0n.prot.TelegramWriter;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

@RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN_MR2)
public class BleCommService extends CommService implements TelegramWriter, TelegramListener {
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final UUID FFE0 = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb");
    private static final UUID FFE1 = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");
    private static final UUID VLINK = UUID.fromString("000018f0-0000-1000-8000-00805f9b34fb");
    private static final UUID VLINK_RX = UUID.fromString("00002af0-0000-1000-8000-00805f9b34fb");
    private static final UUID VLINK_TX = UUID.fromString("00002af1-0000-1000-8000-00805f9b34fb");
    private static final UUID NEXAS = UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb");
    private static final UUID NEXAS_RX = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb");
    private static final UUID NEXAS_TX = UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb");
    private static final UUID NUS = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID NUS_TX = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID NUS_RX = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e");
    private static final UUID MICROCHIP = UUID.fromString("49535343-fe7d-4ae5-8fa9-9fafd205e455");
    private static final UUID MICROCHIP_RW = UUID.fromString("49535343-1e4d-4bd9-ba61-23c647249616");
    private static final UUID MICROCHIP_W = UUID.fromString("49535343-8841-43f4-a8d4-ecbe34729bb3");
    private static final UUID TIO = UUID.fromString("0000fefb-0000-1000-8000-00805f9b34fb");
    private static final UUID TIO_TX = UUID.fromString("00000001-0000-1000-8000-008025000000");
    private static final UUID TIO_RX = UUID.fromString("00000002-0000-1000-8000-008025000000");

    /** RX notification characteristic first, TX write characteristic second. */
    private static final Map<UUID, UUID[]> SERIAL_PROFILES = Map.of(
            NUS, new UUID[]{NUS_RX, NUS_TX},
            NEXAS, new UUID[]{NEXAS_RX, NEXAS_TX},
            VLINK, new UUID[]{VLINK_RX, VLINK_TX},
            MICROCHIP, new UUID[]{MICROCHIP_RW, MICROCHIP_W},
            FFE0, new UUID[]{FFE1, FFE1},
            TIO, new UUID[]{TIO_RX, TIO_TX}
    );

    private final Handler main = new Handler(Looper.getMainLooper());
    private final StringBuilder message = new StringBuilder();
    private BluetoothDevice device;
    private volatile BluetoothGatt gatt;
    private BluetoothGattCharacteristic rxCharacteristic;
    private BluetoothGattCharacteristic txCharacteristic;
    private BluetoothGattDescriptor pendingDescriptor;
    private Runnable timeout;
    private volatile boolean terminal;
    private final BluetoothIdentityGate identityGate = new BluetoothIdentityGate();

    BleCommService(Context context, Handler handler) {
        super(context, handler);
        identityGate.resetForBluetoothTarget(null, null);
        elm.addTelegramWriter(this);
    }

    @Override protected void start() { }

    @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public synchronized void stop() {
        terminal = true;
        elm.removeTelegramWriter(this);
        if (timeout != null) main.removeCallbacks(timeout);
        timeout = null;
        BluetoothGatt old = gatt;
        gatt = null;
        rxCharacteristic = txCharacteristic = null;
        pendingDescriptor = null;
        if (old != null) {
            try { old.disconnect(); } catch (SecurityException ignored) { }
            try { old.close(); } catch (SecurityException ignored) { } catch (RuntimeException ignored) { }
        }
        setState(STATE.OFFLINE);
    }

    @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public void write(byte[] out) {
        BluetoothGatt current = gatt;
        BluetoothGattCharacteristic characteristic = txCharacteristic;
        if (current == null || characteristic == null || terminal || out == null) return;
        if (!identityGate.allowsCommand(new String(out, java.nio.charset.StandardCharsets.US_ASCII).trim())) return;
        try {
            int writeType = BluetoothAdapterPolicy.gattWriteType(characteristic.getProperties());
            if (writeType < 0) { fail("BLE characteristic does not support writing"); return; }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                int result = current.writeCharacteristic(characteristic, out, writeType);
                if (result != BluetoothGatt.GATT_SUCCESS) fail("BLE write could not start (" + result + ")");
            } else {
                characteristic.setValue(out);
                characteristic.setWriteType(writeType);
                if (!current.writeCharacteristic(characteristic)) fail("BLE write could not start");
            }
        } catch (SecurityException | IllegalStateException e) {
            log.log(SEVERE, "BLE write failed", e);
            fail("BLE permission or write error");
        }
    }

    @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public int writeTelegram(char[] buffer) {
        if (buffer == null || !identityGate.allowsCommand(new String(buffer))) return 0;
        log.finer("TX: " + ProtUtils.hexDumpBuffer(buffer));
        write((String.valueOf(buffer) + "\r").getBytes());
        return buffer.length;
    }

    @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public int writeTelegram(char[] buffer, int type, Object id) { return writeTelegram(buffer); }

    @Override public int handleTelegram(char[] data) {
        int result = 0;
        for (char ch : data) {
            switch (ch) {
                case 32: break;
                case '>': message.append(ch);
                case 10:
                case 13:
                    try {
                        if (message.length() > 0) {
                            char[] line = message.toString().toCharArray();
                            BluetoothIdentityGate.Result gate = identityGate.onResponse(new String(line));
                            if (gate == BluetoothIdentityGate.Result.WAIT) {
                                // Hold adapter-identification replies until the ELM/STN model is verified.
                            } else if (gate == BluetoothIdentityGate.Result.REJECTED) {
                                connectionRejected("Bluetooth device did not report a supported ELM327/STN adapter identity. No vehicle requests were sent.");
                            } else {
                                if (gate == BluetoothIdentityGate.Result.VERIFIED) adapterIdentityVerified(identityGate.identity());
                                result = elm.handleTelegram(line);
                            }
                        }
                    } catch (Exception ex) {
                        log.log(SEVERE, "handleTelegram", ex);
                    }
                    message.setLength(0);
                    break;
                default: message.append(ch);
            }
        }
        return result;
    }

    @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public void connect(Object target, boolean secure) {
        stop();
        terminal = false;
        if (!(target instanceof BluetoothDevice)) {
            connectionRejected("No Bluetooth device selected.");
            return;
        }
        BluetoothDevice selected = (BluetoothDevice) target;
        try {
            identityGate.resetForBluetoothTarget(selected.getName(), selected.getAddress());
            if (!BluetoothProtocolPolicy.mayIdentify(selected.getName(), selected.getAddress())) {
                log.info("CP020 blocked unsupported BLE selection before GATT connection");
                connectionRejected(BluetoothProtocolPolicy.UNAVAILABLE);
                return;
            }
        } catch (SecurityException e) {
            connectionRejected("Bluetooth permission required. Grant Nearby devices access.");
            return;
        }
        message.setLength(0);
        elm.addTelegramWriter(this);
        device = (BluetoothDevice) target;
        try {
            log.info("BLE connect request: " + device.getAddress());
            setState(STATE.CONNECTING);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                gatt = device.connectGatt(mContext, false, callback, BluetoothDevice.TRANSPORT_LE);
            } else {
                gatt = device.connectGatt(mContext, false, callback);
            }
            if (gatt == null) {
                fail("Android could not create the BLE link");
                return;
            }
            timeout = () -> {
                if (!terminal && getState() == STATE.CONNECTING) {
                    fail("BLE connection timed out after " + BluetoothAdapterPolicy.CONNECT_TIMEOUT_MS + " ms");
                }
            };
            main.postDelayed(timeout, BluetoothAdapterPolicy.CONNECT_TIMEOUT_MS);
        } catch (SecurityException | IllegalStateException e) {
            log.log(SEVERE, "BLE connect request failed", e);
            fail("BLE permission or system connection error");
        }
    }

    private void fail(String reason) {
        if (terminal) return;
        terminal = true;
        if (timeout != null) main.removeCallbacks(timeout);
        timeout = null;
        log.warning(reason);
        BluetoothGatt old = gatt;
        gatt = null;
        if (old != null) {
            try { old.disconnect(); } catch (SecurityException ignored) { }
            try { old.close(); } catch (SecurityException ignored) { } catch (RuntimeException ignored) { }
        }
        connectionRejected(reason);
    }

    private void lost(BluetoothGatt callbackGatt, String reason) {
        if (terminal) return;
        terminal = true;
        if (timeout != null) main.removeCallbacks(timeout);
        timeout = null;
        log.warning(reason);
        try { callbackGatt.close(); } catch (SecurityException ignored) { }
        gatt = null;
        connectionRejected(reason);
    }

    private void finishConnection() {
        if (terminal || rxCharacteristic == null || txCharacteristic == null) return;
        if (timeout != null) main.removeCallbacks(timeout);
        timeout = null;
        String name = "BLE adapter";
        try { if (device != null && device.getName() != null) name = device.getName(); }
        catch (SecurityException ignored) { }
        connectionEstablished(name);
    }

    private final BluetoothGattCallback callback = new BluetoothGattCallback() {
        @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onConnectionStateChange(BluetoothGatt callbackGatt, int status, int newState) {
            if (callbackGatt != gatt || terminal) return;
            log.info("BLE state: " + BluetoothAdapterPolicy.gattStateLabel(newState) + ", status=" + status);
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    lost(callbackGatt, "BLE connection failed (status " + status + ")");
                    return;
                }
                setState(STATE.CONNECTING);
                try {
                    if (!callbackGatt.discoverServices()) lost(callbackGatt, "BLE service discovery did not start");
                } catch (SecurityException e) {
                    lost(callbackGatt, "BLE permission changed during service discovery");
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                lost(callbackGatt, "BLE disconnected (status " + status + ")");
            }
        }

        @Override @SuppressLint("DefaultLocale") @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onServicesDiscovered(BluetoothGatt callbackGatt, int status) {
            if (callbackGatt != gatt || terminal) return;
            if (status != BluetoothGatt.GATT_SUCCESS) {
                lost(callbackGatt, "BLE service discovery failed (status " + status + ")");
                return;
            }
            rxCharacteristic = txCharacteristic = null;
            for (BluetoothGattService service : callbackGatt.getServices()) {
                UUID[] serial = SERIAL_PROFILES.get(service.getUuid());
                if (serial == null) continue;
                rxCharacteristic = txCharacteristic = null;
                List<BluetoothGattCharacteristic> chars = service.getCharacteristics();
                for (BluetoothGattCharacteristic characteristic : chars) {
                    if (characteristic.getUuid().equals(serial[0])) rxCharacteristic = characteristic;
                    if (characteristic.getUuid().equals(serial[1])) txCharacteristic = characteristic;
                }
                if (rxCharacteristic != null && txCharacteristic != null) break;
            }
            if (rxCharacteristic == null || txCharacteristic == null) {
                lost(callbackGatt, "No supported BLE serial OBD profile was found");
                return;
            }
            if (BluetoothAdapterPolicy.gattWriteType(txCharacteristic.getProperties()) < 0) {
                lost(callbackGatt, "BLE serial profile has no writable characteristic"); return;
            }
            int rxProperties = rxCharacteristic.getProperties();
            byte[] subscription;
            if ((rxProperties & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) subscription = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE;
            else if ((rxProperties & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) subscription = BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
            else { lost(callbackGatt, "BLE serial profile has no notification or indication support"); return; }
            BluetoothGattDescriptor descriptor = rxCharacteristic.getDescriptor(CCCD);
            if (descriptor == null) {
                lost(callbackGatt, "BLE serial profile is missing its notification descriptor");
                return;
            }
            try {
                if (!callbackGatt.setCharacteristicNotification(rxCharacteristic, true)) {
                    lost(callbackGatt, "BLE notifications could not be enabled");
                    return;
                }
                pendingDescriptor = descriptor;
                boolean started;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    started = callbackGatt.writeDescriptor(descriptor, subscription)
                            == android.bluetooth.BluetoothStatusCodes.SUCCESS;
                } else {
                    descriptor.setValue(subscription);
                    started = callbackGatt.writeDescriptor(descriptor);
                }
                if (!started) lost(callbackGatt, "BLE notification setup failed to start");
            } catch (SecurityException | IllegalStateException e) {
                lost(callbackGatt, "BLE notification permission or setup error");
            }
        }

        @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onDescriptorWrite(BluetoothGatt callbackGatt, BluetoothGattDescriptor descriptor, int status) {
            if (callbackGatt != gatt || terminal || descriptor != pendingDescriptor) return;
            if (status == BluetoothGatt.GATT_SUCCESS) finishConnection();
            else lost(callbackGatt, "BLE notification setup failed (status " + status + ")");
        }

        @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onCharacteristicChanged(BluetoothGatt callbackGatt, BluetoothGattCharacteristic characteristic) {
            if (callbackGatt != gatt || terminal || characteristic != rxCharacteristic) return;
            byte[] data = characteristic.getValue();
            if (data != null) handleTelegram(new String(data).toCharArray());
        }

        @Override @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        public void onCharacteristicWrite(BluetoothGatt callbackGatt, BluetoothGattCharacteristic characteristic, int status) {
            if (callbackGatt == gatt && !terminal && status != BluetoothGatt.GATT_SUCCESS) {
                lost(callbackGatt, "BLE write failed (status " + status + ")");
            }
        }
    };
}
