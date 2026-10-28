package com.fr3ts0n.ecu.gui.androbd;
import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.lang.reflect.Field;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class SafeBluetoothDeviceTest {
 private final android.app.Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 private final Context context=inst.getTargetContext();
 private BluetoothDevice target(){
  assertTrue("Nearby device permission must be granted",Build.VERSION.SDK_INT<31||context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED);
  BluetoothAdapter adapter=((BluetoothManager)context.getSystemService(Context.BLUETOOTH_SERVICE)).getAdapter();
  assertNotNull(adapter);
  return adapter.getRemoteDevice("38:D6:E0:05:F9:D4");
 }
 private Object field(Object object,String name)throws Exception{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
 @Test public void classicSelectionIsRejectedBeforeSocketAndCommands()throws Exception {
  BluetoothDevice device=target();
  BtCommService service=new BtCommService(context,new Handler(Looper.getMainLooper()));
  try{
   service.connect(device,true);
   assertEquals(CommService.STATE.OFFLINE,service.getState());
   assertNull(field(service,"mBtConnectThread"));assertNull(field(service,"mBtWorkerThread"));
   BluetoothIdentityGate gate=(BluetoothIdentityGate)field(service,"identityGate");
   assertFalse(gate.allowsCommand("ATZ"));assertFalse(gate.allowsCommand("ATI"));assertFalse(gate.allowsCommand("0100"));
  }finally{service.stop();}
 }
 @Test public void bleSelectionIsRejectedBeforeGattAndCommands()throws Exception {
  BleCommService service=new BleCommService(context,new Handler(Looper.getMainLooper()));
  try{
   service.connect(target(),true);assertEquals(CommService.STATE.OFFLINE,service.getState());
   assertNull(field(service,"gatt"));
   assertEquals(0,service.writeTelegram("ATZ".toCharArray()));
   assertEquals(0,service.writeTelegram("010C".toCharArray()));
  }finally{service.stop();}
 }
 @Test public void metadataDialogReportsUnknownWithoutPairingChange()throws Exception {
  BluetoothDevice device=target();int before=device.getBondState();android.os.ParcelUuid[] uuids=device.getUuids();
  File evidence=new File(context.getExternalFilesDir(null),"cp020-qa");assertTrue(evidence.exists()||evidence.mkdirs());
  String report="model="+Build.MODEL+"\napi="+Build.VERSION.SDK_INT+"\nname="+device.getName()+"\naddress="+device.getAddress()+"\nbond="+before+"\ncached_uuids="+java.util.Arrays.toString(uuids)+"\ntransport_probe=NOT_RUN\nprotocol=UNKNOWN\ntelemetry=UNAVAILABLE\nraw_can=UNAVAILABLE\n";
  try(FileWriter out=new FileWriter(new File(evidence,"bluetooth-metadata.txt"))){out.write(report);}
  try(ActivityScenario<BtDeviceListActivity> scenario=ActivityScenario.launch(new Intent(context,BtDeviceListActivity.class))){
   scenario.onActivity(activity->activity.choose(device));
   inst.waitForIdleSync();SystemClock.sleep(350);
   android.view.accessibility.AccessibilityNodeInfo root=inst.getUiAutomation().getRootInActiveWindow();assertNotNull(root);
   assertFalse(root.findAccessibilityNodeInfosByText("Protocol unknown / unsupported").isEmpty());
   assertFalse(root.findAccessibilityNodeInfosByText("Live telemetry unavailable").isEmpty());
   assertEquals(before,device.getBondState());assertArrayEquals(uuids,device.getUuids());
   Bitmap image=inst.getUiAutomation().takeScreenshot();assertNotNull(image);
   try(FileOutputStream out=new FileOutputStream(new File(evidence,"bluetooth-metadata.png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}image.recycle();
   scenario.recreate();inst.waitForIdleSync();
  }
 }
 @Test public void topdonDriverHasNoTelemetryOrCanAfterLifecycle(){
  AdapterArchitecture.TopdonUnknownDriver driver=new AdapterArchitecture.TopdonUnknownDriver();
  assertEquals(AdapterArchitecture.State.UNSUPPORTED_PROTOCOL,driver.state());assertFalse(driver.capabilities().obdTelemetry);
  assertFalse(driver.capabilities().rawCan);assertFalse(driver.isAvailable());assertTrue(driver.drain().isEmpty());assertTrue(driver.latestVerifiedPids().isEmpty());
 }
 @Test public void identityTimeoutClosesTransportWithoutEcuClaim()throws Exception {
  NetworkCommService service=new NetworkCommService(context,new Handler(Looper.getMainLooper()));
  service.connectionEstablished("TEST FIXTURE, NO SOCKET");
  assertFalse(service.hasVerifiedAdapter());
  ((Runnable)fieldFromBase(service,"identityDeadline")).run();
  assertEquals(CommService.STATE.OFFLINE,service.getState());
  assertFalse(service.hasVerifiedAdapter());
 }
 @Test public void identityAndDisconnectCancelTheDeadline()throws Exception {
  NetworkCommService service=new NetworkCommService(context,new Handler(Looper.getMainLooper()));
  try{
   service.connectionEstablished("TEST FIXTURE, NO SOCKET");service.adapterIdentityVerified("ELM327 v1.5");
   assertTrue(service.hasVerifiedAdapter());assertNull(fieldFromBase(service,"identityDeadline"));
  }finally{service.stop();}
  assertFalse(service.hasVerifiedAdapter());assertNull(fieldFromBase(service,"identityDeadline"));
 }
 private Object fieldFromBase(Object object,String name)throws Exception{Field f=CommService.class.getDeclaredField(name);f.setAccessible(true);return f.get(object);}
}
