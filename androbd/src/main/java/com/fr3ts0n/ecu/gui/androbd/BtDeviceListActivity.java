/*
 * (C) Copyright 2015 by fr3ts0n <erwin.scheuch-heilig@gmx.at>
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston,
 * MA 02111-1307 USA
 */

package com.fr3ts0n.ecu.gui.androbd;
import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.logging.Logger;

/** Paired Classic picker, shared permission and lifecycle handling for BLE. */
public class BtDeviceListActivity extends Activity {
 protected static final Logger log=Logger.getLogger(BtDeviceListActivity.class.getSimpleName());
 public static final String EXTRA_DEVICE_ADDRESS="device_address";
 protected BluetoothAdapter mBtAdapter;
 protected ArrayAdapter<BluetoothDevice> mBtDevices;
 private TextView empty;
 private boolean started,requested;
 @Override protected void onCreate(Bundle saved) {
  setTheme(MainActivity.nightMode?R.style.AppTheme_Dark:R.style.AppTheme);super.onCreate(saved);
  setResult(RESULT_CANCELED);mBtAdapter=BluetoothAdapter.getDefaultAdapter();
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);setContentView(root);
  TextView help=new TextView(this);help.setText(this instanceof BleDeviceListActivity?"Select a compatible BLE serial adapter. Back cancels without connecting.":"Select a paired ELM327 Classic adapter. Pair new adapters in Android Bluetooth settings. Back cancels without connecting.");help.setPadding(16,16,16,16);root.addView(help);
  ListView list=new ListView(this);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  empty=new TextView(this);empty.setPadding(16,16,16,16);empty.setText("No paired adapters. Pair an OBD adapter in Android Bluetooth settings.");root.addView(empty);list.setEmptyView(empty);
  mBtDevices=new ArrayAdapter<BluetoothDevice>(this,R.layout.device_name){
   @Override public View getView(int position,View convert,ViewGroup parent){
    TextView view=convert instanceof TextView?(TextView)convert:(TextView)getLayoutInflater().inflate(R.layout.device_name,parent,false);
    BluetoothDevice dev=getItem(position);String name="Bluetooth device";
    try{if(hasBluetoothPermissions()&&dev.getName()!=null)name=dev.getName();}catch(SecurityException ignored){}
    view.setText(name+"\n"+dev.getAddress());view.setMinHeight((int)(64*getResources().getDisplayMetrics().density));return view;
   }
  };
  list.setAdapter(mBtDevices);
  list.setOnItemClickListener((parent,view,position,id)->{
   if(!hasBluetoothPermissions()){showStatus("Bluetooth access required. Reopen after granting permission.");return;}
   BluetoothDevice device=mBtDevices.getItem(position);
   setResult(RESULT_OK,new Intent().putExtra(EXTRA_DEVICE_ADDRESS,device.getAddress()));finish();
  });
 }
 protected boolean hasBluetoothPermissions(){
  if(Build.VERSION.SDK_INT>=31)return checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;
  return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
 }
 @Override protected void onStart(){super.onStart();started=true;
  if(hasBluetoothPermissions())startDeviceScan();
  else if(!requested){requested=true;requestPermissions(Build.VERSION.SDK_INT>=31?new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT}:new String[]{Manifest.permission.ACCESS_FINE_LOCATION},1);}
 }
 @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){super.onRequestPermissionsResult(code,names,results);if(code==1){if(started&&hasBluetoothPermissions())startDeviceScan();else showStatus("Bluetooth access denied. Grant permission in app settings, then reopen.");}}
 @Override protected void onStop(){started=false;stopDeviceScan();super.onStop();}
 protected void showStatus(String text){empty.setText(text);}
 protected boolean radioReady(){
  if(!hasBluetoothPermissions()){showStatus("Bluetooth access required.");return false;}
  try{if(mBtAdapter!=null&&mBtAdapter.isEnabled())return true;}catch(SecurityException ignored){}
  showStatus("Bluetooth unavailable or off. Turn it on in Android settings.");return false;
 }
 protected void addDevice(BluetoothDevice device){if(started&&mBtDevices.getPosition(device)<0)mBtDevices.add(device);}
 protected void startDeviceScan(){
  if(!radioReady())return;
  try{for(BluetoothDevice d:mBtAdapter.getBondedDevices())addDevice(d);}catch(SecurityException e){showStatus("Bluetooth permission changed. Reopen after granting access.");}
 }
 protected void stopDeviceScan(){
  if(mBtAdapter!=null&&hasBluetoothPermissions())try{mBtAdapter.cancelDiscovery();}catch(SecurityException ignored){}
 }
}
