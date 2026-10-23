package com.fr3ts0n.ecu.gui.androbd.usb;
import org.junit.Test;
import static org.junit.Assert.*;
public class PolicyTest {
 @Test public void blocksWritesHeadersAndInjection(){
  for(String value:new String[]{"04","0400","0800","2E1234FF","1003","2701","ATSH7E0","ATZ","ATWS","ATPPFFON","ATSP0\r04","","0100\n04","01","090","010000000000","ATCAF1"})
   assertFalse(value,Policy.allowed(value));
 }
 @Test public void allowsStandardDiagnosticReads(){
  for(String value:new String[]{"ATI","AT@1","ATRV","ATE0","ATL0","ATS0","ATH1","ATSP0","ATAT1","ATST64","0100","010C","0902","03","07","0A"})
   assertTrue(value,Policy.allowed(value));
 }
 @Test public void identityRequiresAnActualVersionLine(){
  for(String value:new String[]{"ELM327 v1.5\r>","ATI\rELM327 v2.3\r>"})assertTrue(value,Policy.elm(value));
  for(String value:new String[]{"NOTELM327","ELM327","USB Single Serial","ATI\r?>","Not an ELM327 v1.5","ELM327 v1.5 firmware required"})assertFalse(value,Policy.elm(value));
 }
}
