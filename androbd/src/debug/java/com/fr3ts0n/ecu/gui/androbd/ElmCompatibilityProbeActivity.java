package com.fr3ts0n.ecu.gui.androbd;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.Manifest;
import android.os.*;
import android.util.Log;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public final class ElmCompatibilityProbeActivity extends Activity {
 static final String TAG="ElmCompatibility",MAC="38:D6:E0:05:F9:D4";
 static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
 final Handler ui=new Handler(Looper.getMainLooper());
 volatile BluetoothSocket socket;
 TextView view;
 void log(String s){Log.i(TAG,s);ui.post(()->view.append(s+"\n"));}
 static String hex(byte[] b){StringBuilder x=new StringBuilder();for(byte v:b)x.append(String.format(Locale.ROOT,"%02X ",v&255));return x.toString().trim();}
 static boolean compatible(String s){String u=s.toUpperCase(Locale.ROOT);return u.contains("ELM327")||u.contains("OBDLINK")||u.contains("STN");}
 byte[] exchange(String cmd,InputStream in,OutputStream out) throws Exception {
  byte[] sent=(cmd+"\r").getBytes(StandardCharsets.US_ASCII);
  log("TX_ASCII "+cmd+" HEX "+hex(sent));
  out.write(sent);out.flush();
  ByteArrayOutputStream response=new ByteArrayOutputStream();
  long end=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(cmd.equals("ATZ")?2200:2000);
  while(System.nanoTime()<end&&response.size()<2048){
   if(in.available()>0){
    int v=in.read();if(v<0)break;response.write(v);
    if(v=='>')break;
   }else Thread.sleep(12);
  }
  byte[] raw=response.toByteArray();
  log("RX "+cmd+" bytes="+raw.length+" HEX "+hex(raw));
  if(raw.length==0||raw[raw.length-1]!='>')throw new IOException("NO_PROMPT; stop");
  return raw;
 }
 static String cleaned(byte[] raw,String cmd){
  String s=new String(raw,StandardCharsets.ISO_8859_1).replace("\r","").replace("\0","").replace(">","");
  return s.replace(cmd,"").trim();
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);view=new TextView(this);view.setTextSize(14);view.setPadding(18,18,18,18);
  ScrollView scroll=new ScrollView(this);scroll.addView(view);setContentView(scroll);
  if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){log("BLOCKED permission");return;}
  new Thread(this::probe,"elm-compatibility-probe").start();
 }
 void probe(){
  try{
   BluetoothManager manager=(BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
   BluetoothAdapter adapter=manager.getAdapter();
   if(adapter==null||!adapter.isEnabled()){log("BLOCKED Bluetooth disabled");return;}
   BluetoothDevice device=adapter.getRemoteDevice(MAC);
   if(device.getBondState()!=BluetoothDevice.BOND_BONDED){log("BLOCKED not bonded");return;}
   log("Read-only adapter compatibility gate. No vehicle PID requests.");
   socket=device.createRfcommSocketToServiceRecord(SPP);
   socket.connect();log("RFCOMM CONNECTED");
   InputStream in=socket.getInputStream();OutputStream out=socket.getOutputStream();
   byte[] reset=exchange("ATZ",in,out);
   String banner=cleaned(reset,"ATZ");
   log("BANNER "+banner);
   if(!compatible(banner)){log("NOT_CONFIRMED_ELM: stop; no further commands");return;}
   String version=cleaned(exchange("ATI",in,out),"ATI");
   log("VERSION "+version);
   for(String command:new String[]{"ATE0","ATL0","ATS0","ATH0"}){
    String reply=cleaned(exchange(command,in,out),command).toUpperCase(Locale.ROOT);
    if(!reply.contains("OK")){log("NOT_CONFIRMED_ELM missing OK for "+command+"; stop");return;}
   }
   log("ELM_COMPATIBLE_IDENTIFIED; vehicle requests disabled in this probe");
  }catch(Exception e){log("STOP "+e.getClass().getSimpleName()+" "+e.getMessage());}
  finally{BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(Exception ignored){}log("CLOSED");}
 }
 @Override protected void onDestroy(){BluetoothSocket s=socket;if(s!=null)try{s.close();}catch(Exception ignored){}super.onDestroy();}
}
