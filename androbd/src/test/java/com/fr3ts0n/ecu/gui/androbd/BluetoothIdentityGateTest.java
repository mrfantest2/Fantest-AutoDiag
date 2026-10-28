package com.fr3ts0n.ecu.gui.androbd;

import org.junit.Test;

import static org.junit.Assert.*;

public class BluetoothIdentityGateTest {
    @Test public void waitsForAndRecognizesElmIdentity() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATZ");
        assertEquals(BluetoothIdentityGate.Result.WAIT, gate.onResponse("ATZ"));
        assertEquals(BluetoothIdentityGate.Result.VERIFIED, gate.onResponse("ELM327 v1.5"));
        assertEquals("ELM327 v1.5", gate.identity());
        assertEquals(BluetoothIdentityGate.Result.PASS_THROUGH, gate.onResponse("4100BE3FA813"));
    }

    @Test public void recognizesStnIdentity() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATI");
        assertEquals(BluetoothIdentityGate.Result.VERIFIED, gate.onResponse("STN1110 v5.6"));
        assertEquals("STN1110 v5.6", gate.identity());
    }

    @Test public void rejectsUnknownAdapterBeforeProtocolTrafficContinues() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATZ");
        assertEquals(BluetoothIdentityGate.Result.WAIT, gate.onResponse("Generic Bluetooth UART"));
        assertEquals(BluetoothIdentityGate.Result.REJECTED, gate.onResponse(">"));
        assertNull(gate.identity());
        assertFalse(gate.isPending());
    }

    @Test public void newIdentifyCommandResetsPreviousResult() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATZ");
        gate.onResponse("ELM327 v2.1");
        gate.onCommand("ATI");
        assertNull(gate.identity());
        assertEquals(BluetoothIdentityGate.Result.VERIFIED, gate.onResponse("STN2120 v4.2"));
    }

    @Test public void doesNotMatchGenericElmPrefixOrNameOnly() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATI");
        assertEquals(BluetoothIdentityGate.Result.WAIT, gate.onResponse("ELM327-compatible device"));
        assertEquals(BluetoothIdentityGate.Result.WAIT, gate.onResponse("OBD2"));
    }
    @Test public void recognizesCompactStreamHandlerIdentity() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATZ");
        assertEquals(BluetoothIdentityGate.Result.VERIFIED, gate.onResponse("ELM327v1.5"));
    }

    @Test public void newSessionNeverForwardsUnsolicitedData() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        assertEquals(BluetoothIdentityGate.Result.WAIT, gate.onResponse("4100BE3FA813"));
    }

    @Test public void rejectedSessionNeverBecomesPassThrough() {
        BluetoothIdentityGate gate = new BluetoothIdentityGate();
        gate.onCommand("ATZ");
        gate.onResponse(">");
        assertEquals(BluetoothIdentityGate.Result.REJECTED, gate.onResponse("4100BE3FA813"));
    }
 @Test public void unsupportedPromptCompletesWithRejection(){
  BluetoothIdentityGate gate=new BluetoothIdentityGate();
  assertEquals(BluetoothIdentityGate.Result.REJECTED,gate.onResponse("Generic UART>"));
  assertFalse(gate.allowsCommand("0100"));
 }
}
