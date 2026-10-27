package win.fantest.bluetoothrepair;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecoveryPolicyTest {
    @Test public void repairsOnlyAfterTwoConsecutiveFaultObservations() {
        RecoveryPolicy p=new RecoveryPolicy();
        assertFalse(p.shouldRepair(true,true,"OFF",0));
        assertTrue(p.shouldRepair(true,true,"OFF",60000));
    }
    @Test public void deliberateOffDoesNotRepair() {
        RecoveryPolicy p=new RecoveryPolicy();
        for(int i=0;i<10;i++)assertFalse(p.shouldRepair(true,false,"OFF",i*60000));
    }
    @Test public void disabledAutomaticModeDoesNotRepair() {
        RecoveryPolicy p=new RecoveryPolicy();
        for(int i=0;i<10;i++)assertFalse(p.shouldRepair(false,true,"OFF",i*60000));
    }
    @Test public void unknownOrTransitioningStateBreaksFaultSequence() {
        RecoveryPolicy p=new RecoveryPolicy();
        assertFalse(p.shouldRepair(true,true,"OFF",0));
        assertFalse(p.shouldRepair(true,true,"UNKNOWN",60000));
        assertFalse(p.shouldRepair(true,true,"OFF",120000));
        assertFalse(p.shouldRepair(true,true,"TURNING_ON",180000));
        assertFalse(p.shouldRepair(true,true,"OFF",240000));
    }
    @Test public void repeatedFailuresHaveFiveMinuteCooldownAndHourlyLimit() {
        RecoveryPolicy p=new RecoveryPolicy();
        assertFalse(p.shouldRepair(true,true,"OFF",0));
        assertTrue(p.shouldRepair(true,true,"OFF",60000));
        assertFalse(p.shouldRepair(true,true,"OFF",120000));
        assertTrue(p.shouldRepair(true,true,"OFF",360000));
        assertTrue(p.shouldRepair(true,true,"OFF",660000));
        assertFalse(p.shouldRepair(true,true,"OFF",960000));
        assertTrue(p.shouldRepair(true,true,"OFF",3660000));
    }
}
