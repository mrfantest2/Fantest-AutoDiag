package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import com.fr3ts0n.prot.TelegramWriter;
import java.util.*;
import static org.junit.Assert.*;
public class BluetoothProtocolSafetyTest {
    @Test public void topdonNameCannotBeOverriddenByElmHint() {
        assertFalse(BluetoothProtocolPolicy.mayIdentify("TOPDON ELM327", "00:11:22:33:44:55"));
        assertFalse(BluetoothProtocolPolicy.mayIdentify("TopScan07DS", null));
        assertFalse(BluetoothProtocolPolicy.mayIdentify("CarPal OBD2", null));
    }
    @Test public void knownTopscanAddressBlocksRenamedDevice() {
        assertFalse(BluetoothProtocolPolicy.mayIdentify("ELM327", "38:d6:e0:05:f9:d4"));
    }
    @Test public void unidentifiedDevicesRemainMetadataOnly() {
        for(String name:new String[]{null,"","Serial Adapter","Generic UART"})
            assertFalse(BluetoothProtocolPolicy.mayIdentify(name,null));
    }
    @Test public void compatibleCandidatesCanIdentifyButCannotReadBeforeIdentity() {
        for(String name:new String[]{"ELM327","STN1110","vLink","Veepeak OBDCheck"}) {
            assertTrue(name,BluetoothProtocolPolicy.mayIdentify(name,null));
            BluetoothIdentityGate gate=new BluetoothIdentityGate();
            gate.resetForBluetoothTarget(name,null);
            assertTrue(gate.allowsCommand("ATI"));
            assertFalse(gate.allowsCommand("010C"));
            assertEquals(BluetoothIdentityGate.Result.VERIFIED,gate.onResponse("ELM327 v1.5"));
            assertTrue(gate.allowsCommand("010C"));
            assertFalse(gate.allowsCommand("04"));
        }
    }
    @Test public void blockedTargetReceivesZeroBytesEvenAfterSpoofedResponseAndReset() {
        BluetoothIdentityGate gate=new BluetoothIdentityGate();
        gate.resetForBluetoothTarget("TopScan07DS","38:D6:E0:05:F9:D4");
        List<String> sent=new ArrayList<>();
        TelegramWriter sink=new TelegramWriter(){
            public int writeTelegram(char[] b){return writeTelegram(b,0,null);}
            public int writeTelegram(char[] b,int type,Object id){sent.add(new String(b));return b.length;}
        };
        BluetoothCommandWriter writer=new BluetoothCommandWriter(gate,sink);
        for(int pass=0;pass<2;pass++){
            for(String command:new String[]{"ATZ","ATI","ATE0","0100","010C","0902","03","ATMA"})
                assertEquals(command,0,writer.writeTelegram(command.toCharArray()));
            assertEquals(BluetoothIdentityGate.Result.REJECTED,gate.onResponse("ELM327 v2.1"));
            assertNull(gate.identity());
            gate.reset();
        }
        assertTrue(sent.isEmpty());
    }
    @Test public void changingTargetsRemovesPreviousVerifiedIdentity() {
        BluetoothIdentityGate gate=new BluetoothIdentityGate();
        gate.resetForBluetoothTarget("ELM327",null);gate.allowsCommand("ATI");gate.onResponse("ELM327 v1.5");
        gate.resetForBluetoothTarget("TopScan07DS",null);
        assertFalse(gate.allowsCommand("ATI"));assertFalse(gate.allowsCommand("0100"));assertNull(gate.identity());
        gate.resetForBluetoothTarget("STN1110",null);
        assertTrue(gate.allowsCommand("ATI"));assertFalse(gate.allowsCommand("0100"));
    }
}
