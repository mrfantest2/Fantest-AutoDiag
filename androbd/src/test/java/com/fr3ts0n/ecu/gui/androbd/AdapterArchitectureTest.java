package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
public class AdapterArchitectureTest {
 @Test public void topdonDoesNotClaimCapabilities(){
  AdapterArchitecture.TopdonUnknownDriver d=new AdapterArchitecture.TopdonUnknownDriver();
  assertEquals(AdapterArchitecture.State.UNSUPPORTED_PROTOCOL,d.state());
  assertFalse(d.capabilities().rawCan);
  assertFalse(d.capabilities().obdTelemetry);
  assertFalse(d.isAvailable());
  assertTrue(d.drain().isEmpty());
  assertTrue(d.latestVerifiedPids().isEmpty());
 }
 @Test public void boundedRecordingAndExport(){
  CanRecordingStore s=new CanRecordingStore(2);
  s.accept(CanSignalDecoder.parse(1,"123","01 02",false));
  s.accept(CanSignalDecoder.parse(2,"456","AA",false));
  s.accept(CanSignalDecoder.parse(3,"123","FF",false));
  assertEquals(2,s.size());
  assertEquals(1,s.filter("FF").size());
  assertTrue(s.csv().contains("123,STANDARD,1,FF"));
  assertTrue(s.json().contains("\"payload_hex\":\"FF\""));
  s.clear();assertEquals(0,s.size());
 }
}
