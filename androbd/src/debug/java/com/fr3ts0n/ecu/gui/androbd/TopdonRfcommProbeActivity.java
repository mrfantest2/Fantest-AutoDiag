package com.fr3ts0n.ecu.gui.androbd;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.Manifest;
import android.os.*;
import android.util.Log;
import android.widget.TextView;
import java.io.IOException;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TopdonRfcommProbeActivity extends Activity {
 static final String TAG="TopdonRfcommProbe", MAC="38:D6:E0:05:F9:D4";
 static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
 final Handler handler=new Handler(Looper.getMainLooper());
 final AtomicBoolean finished=new AtomicBoolean();
 volatile BluetoothSocket socket;
 TextView text;
 long start;
 void log(String msg) {
   String line=new Date()+" "+msg;
   Log.i(TAG,line);
   handler.post(()->{if(text!=null)text.append(line+"\n");});
 }
 void close() {
   BluetoothSocket s=socket;
   if(s!=null)try{s.close();}catch(IOException e){log("CLOSE_EXCEPTION "+e.getMessage());}
 }
 @Override public void onCreate(Bundle state) {
   super.onCreate(state);
   text=new TextView(this);text.setTextSize(16);text.setPadding(24,24,24,24);setContentView(text);
   if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){log("BLOCKED BLUETOOTH_CONNECT");return;}
   BluetoothManager mgr=(BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
   BluetoothAdapter adapter=mgr==null?null:mgr.getAdapter();
   if(adapter==null||!adapter.isEnabled()){log("BLOCKED adapter OFF");return;}
   BluetoothDevice device=adapter.getRemoteDevice(MAC);
   if(device.getBondState()!=BluetoothDevice.BOND_BONDED){log("BLOCKED not bonded");return;}
   log("ONE ATTEMPT RFCOMM secure SPP="+SPP+"; no application bytes sent");
   start=System.currentTimeMillis();
   handler.postDelayed(()->{if(finished.compareAndSet(false,true)){log("TIMEOUT elapsedMs="+(System.currentTimeMillis()-start));close();}},12000);
   new Thread(()->{
     String stage="create";
     try{
       socket=device.createRfcommSocketToServiceRecord(SPP);
       log("SOCKET_CREATED");
       if(finished.get())return;
       stage="connect";log("CONNECT_BEGIN");
       socket.connect();
       if(finished.compareAndSet(false,true))log("CONNECTED elapsedMs="+(System.currentTimeMillis()-start)+" no bytes exchanged");
     }catch(Exception e){
       if(finished.compareAndSet(false,true))log("FAILED stage="+stage+" elapsedMs="+(System.currentTimeMillis()-start)+" exception="+e.getClass().getName()+" message="+e.getMessage());
     }finally{close();log("SOCKET_CLOSED");}
   },"topdon-rfcomm-probe").start();
 }
 @Override protected void onDestroy(){close();super.onDestroy();}
}
