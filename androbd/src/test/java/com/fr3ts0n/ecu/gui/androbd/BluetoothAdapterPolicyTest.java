package com.fr3ts0n.ecu.gui.androbd;

import com.fr3ts0n.ecu.prot.obd.ObdProt;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.*;

public class BluetoothAdapterPolicyTest {
    @Test public void allowsOnlyReadOnlyScannerServices() {
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_DATA));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_FREEZEFRAME));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_READ_CODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_VEH_INFO));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_PENDINGCODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_PERMACODES));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_O2_RESULT));
        assertTrue(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_MON_RESULT));
        assertFalse(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_CLEAR_CODES));
        assertFalse(BluetoothAdapterPolicy.isSafeService(ObdProt.OBD_SVC_CTRL_MODE));
    }

    @Test public void retryIsBoundedAndBacksOff() {
        assertEquals(500L, BluetoothAdapterPolicy.retryDelayMs(0));
        assertEquals(1500L, BluetoothAdapterPolicy.retryDelayMs(1));
        assertEquals(-1L, BluetoothAdapterPolicy.retryDelayMs(2));
        assertFalse(BluetoothAdapterPolicy.shouldRetry(2));
        assertTrue(BluetoothAdapterPolicy.shouldRetry(0));
    }

    @Test public void candidateNameIsOnlyAUiHint() {
        assertTrue(BluetoothAdapterPolicy.looksLikeObdAdapter("OBDII"));
        assertTrue(BluetoothAdapterPolicy.looksLikeObdAdapter("Veepeak BLE"));
        assertFalse(BluetoothAdapterPolicy.looksLikeObdAdapter("OBD scanner"));
        assertFalse(BluetoothAdapterPolicy.looksLikeObdAdapter(null));
        assertEquals("OBD-like name · unverified", BluetoothAdapterPolicy.candidateLabel("ELM327 v2"));
    }

    @Test public void recognizesOnlySerialBleServiceHints() {
        assertTrue(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")));
        assertTrue(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")));
        assertFalse(BluetoothAdapterPolicy.isKnownBleSerialService(
                UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")));
        assertFalse(BluetoothAdapterPolicy.isKnownBleSerialService(null));
    }

    @Test public void gattStateIsNotVehicleState() {
        assertEquals("Bluetooth link connected · checking serial profile",
                BluetoothAdapterPolicy.gattStateLabel(android.bluetooth.BluetoothProfile.STATE_CONNECTED));
        assertEquals("Bluetooth disconnected",
                BluetoothAdapterPolicy.gattStateLabel(android.bluetooth.BluetoothProfile.STATE_DISCONNECTED));
    }
    @org.junit.Test public void choosesGattWriteModeFromActualCharacteristicProperties() {
        assertEquals(2, BluetoothAdapterPolicy.gattWriteType(8));
        assertEquals(1, BluetoothAdapterPolicy.gattWriteType(4));
        assertEquals(2, BluetoothAdapterPolicy.gattWriteType(12));
        assertEquals(-1, BluetoothAdapterPolicy.gattWriteType(16));
    }
    @org.junit.Test public void coalescesRepeatedBleSignalUpdates() {
        assertFalse(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1001));
        assertFalse(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1499));
        assertTrue(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 1500));
        assertTrue(BluetoothAdapterPolicy.shouldRefreshScanRows(1000, 2000));
    }
}
