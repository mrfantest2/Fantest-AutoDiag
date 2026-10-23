package com.fr3ts0n.ecu.gui.androbd;
import android.bluetooth.le.*;
import java.util.List;
/** BLE scan starts only after explicit scanner selection and permission. */
public class BleDeviceListActivity extends BtDeviceListActivity {
 private BluetoothLeScanner leScanner;
 private boolean scanning;
 @Override protected void startDeviceScan(){
  if(scanning||!radioReady())return;
  try{
   leScanner=mBtAdapter.getBluetoothLeScanner();
   if(leScanner==null){showStatus("Bluetooth LE scanner unavailable. Check Android settings.");return;}
   showStatus("Looking for compatible BLE adapters… Back stops scanning.");
   scanning=true;leScanner.startScan(scanCallback);
  }catch(SecurityException|IllegalStateException e){scanning=false;showStatus("BLE scan unavailable. Check Bluetooth permission and radio state.");}
 }
 @Override protected void stopDeviceScan(){
  scanning=false;
  if(leScanner!=null&&hasBluetoothPermissions())try{leScanner.stopScan(scanCallback);}catch(SecurityException|IllegalStateException ignored){}
  leScanner=null;
 }
 private final ScanCallback scanCallback=new ScanCallback(){
  @Override public void onScanResult(int type,ScanResult result){if(scanning)addDevice(result.getDevice());}
  @Override public void onBatchScanResults(List<ScanResult> results){if(scanning)for(ScanResult result:results)addDevice(result.getDevice());}
  @Override public void onScanFailed(int error){scanning=false;showStatus("BLE scan failed ("+error+"). Reopen to retry.");}
 };
}
