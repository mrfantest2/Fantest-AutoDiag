package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
public class ScannerPresentationTest {
 @Test public void simulationNeverClaimsActualData(){
  assertEquals("SIMULATED DATA",ScannerPresentation.source("DEMO","BLUETOOTH",true));
  assertEquals("SIMULATED DATA",ScannerPresentation.source("ONLINE","DEMO",true));
 }
 @Test public void fileAndOfflineRemainDistinct(){
  assertEquals("SAVED FILE",ScannerPresentation.source("FILE","USB",true));
  assertEquals("OFFLINE / CACHED",ScannerPresentation.source("OFFLINE","BLE",false));
 }
 @Test public void transportAloneIsNotVerifiedVehicleData(){
  assertEquals("ADAPTER SESSION",ScannerPresentation.source("ONLINE","BLE",true));
  assertEquals("CONNECTING / NO VEHICLE DATA",ScannerPresentation.source("ONLINE","BLE",false));
 }
 @Test public void demoCannotReplaceAConnection(){
  assertTrue(ScannerPresentation.canStartDemo("OFFLINE",false,false));
  assertFalse(ScannerPresentation.canStartDemo("ONLINE",true,false));
  assertFalse(ScannerPresentation.canStartDemo("OFFLINE",false,true));
  assertFalse(ScannerPresentation.canStartDemo("FILE",false,false));
 }
 @Test public void historyRejectsInvalidValuesAndOldSamples(){
  double[][] p=ScannerPresentation.window(new double[]{0,50000,60000,60001},new double[]{1,Double.NaN,3,4});
  assertEquals(2,p[0].length);assertEquals(60000,p[0][0],0);assertEquals(4,p[1][1],0);
 }
 @Test public void historyIsBounded(){
  double[] x=new double[1000],y=new double[1000];for(int i=0;i<x.length;i++){x[i]=i;y[i]=i;}
  assertEquals(240,ScannerPresentation.window(x,y)[0].length);
 }
 @Test public void emptyAndMismatchedHistoryAreSafe(){
  assertEquals(0,ScannerPresentation.window(null,null)[0].length);
  assertEquals(0,ScannerPresentation.window(new double[]{1},new double[0])[0].length);
 }
 @Test public void simulationAndCachedDataCannotBeSavedAsVehicleEvidence(){
  assertFalse(ScannerPresentation.canSave("DEMO","BLUETOOTH",true));
  assertFalse(ScannerPresentation.canSave("ONLINE","DEMO",true));
  assertFalse(ScannerPresentation.canSave("OFFLINE","BLE",false));
  assertFalse(ScannerPresentation.canSave("ONLINE","BLE",false));
  assertTrue(ScannerPresentation.canSave("ONLINE","BLE",true));
 }
 @Test public void historyIncludesExactSixtySecondBoundary(){
  assertEquals(2,ScannerPresentation.window(new double[]{1,60001},new double[]{2,3})[0].length);
 }
 @Test public void vehicleEvidenceRequiresProtocolAndEcuResponse(){
  assertFalse(ScannerPresentation.canSave("ONLINE","BLUETOOTH",true,false,false));
  assertFalse(ScannerPresentation.canSave("ONLINE","BLUETOOTH",true,true,false));
  assertFalse(ScannerPresentation.canSave("ONLINE","BLUETOOTH",true,false,true));
  assertTrue(ScannerPresentation.canSave("ONLINE","BLUETOOTH",true,true,true));
  assertFalse(ScannerPresentation.canSave("DEMO","DEMO",true,true,true));
  assertFalse(ScannerPresentation.canSave("OFFLINE","BLUETOOTH",false,true,true));
 }
}
