package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
import com.fr3ts0n.pvs.*;
import com.fr3ts0n.ecu.EcuDataPv;
import java.util.*;
public class ObdItemSelectionTest {
 @Test public void defaultNumericKeysSurviveScannerReopen(){
  PvList pvs=new PvList();IndexedProcessVar value=new EcuDataPv();pvs.put(13,value);
  assertEquals(Collections.singleton(value),new HashSet<>(ObdItemAdapter.getMatchingItems(pvs,pvs.keySet())));
 }
 @Test public void savedStringSelectionStillFilters(){
  PvList pvs=new PvList();IndexedProcessVar a=new EcuDataPv(),b=new EcuDataPv();pvs.put("010C",a);pvs.put("010D",b);
  assertEquals(Collections.singleton(a),new HashSet<>(ObdItemAdapter.getMatchingItems(pvs,Collections.singleton("010C"))));
 }
 @Test public void emptyAndUnknownSelectionsRemainEmpty(){
  PvList pvs=new PvList();pvs.put(13,new EcuDataPv());
  assertTrue(ObdItemAdapter.getMatchingItems(pvs,Collections.emptySet()).isEmpty());
  assertTrue(ObdItemAdapter.getMatchingItems(pvs,Collections.singleton("unknown")).isEmpty());
 }
}
