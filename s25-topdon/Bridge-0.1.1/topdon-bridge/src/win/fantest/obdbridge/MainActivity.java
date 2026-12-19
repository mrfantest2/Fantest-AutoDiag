package win.fantest.obdbridge;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.usb.*;
import android.widget.*;
import java.io.*;
public class MainActivity extends Activity {
 TextView log; UsbManager usb; BroadcastReceiver receiver;
 Handler handler=new Handler(); boolean active;
 final Runnable refresh=new Runnable(){ public void run(){ if(!active)return; try{ File f=new File(getFilesDir(),"bridge.log"); if(f.exists()){byte[] b=new byte[(int)Math.min(f.length(),24000)]; try(FileInputStream in=new FileInputStream(f)){in.skip(Math.max(0,f.length()-b.length)); int n=in.read(b);log.setText(new String(b,0,Math.max(0,n),"UTF-8"));}} }catch(Exception e){log.setText(e.toString());} handler.postDelayed(this,1000);}};
 public void onCreate(Bundle b){super.onCreate(b);usb=(UsbManager)getSystemService(USB_SERVICE);
 LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setPadding(24,16,24,16);
 TextView title=new TextView(this);title.setText("Fantest OBD Bridge • 0.1.1\nTOPDON 1A86:55D3 only\nLocal diagnostic build; manual start. Stop restores driver.\nNo boot changes, no root, no firmware writes.");title.setTextSize(18);col.addView(title);
 add(col,"1 · Claim test (no USB payload)",()->start("claim",115200));
 add(col,"2 · Identify ATI at 115200",()->start("identify",115200));
 add(col,"3 · Identify ATI at 38400",()->start("identify",38400));
 add(col,"4 · Identify ATI at original 9600",()->start("identify",9600));
 add(col,"5 · Start guarded read-only TCP bridge",()->start("bridge",getSharedPreferences("state",0).getInt("baud",115200)));
 add(col,"STOP / restore USB driver",()->stopService(new Intent(this,BridgeService.class)));
 ScrollView scroll=new ScrollView(this);log=new TextView(this);log.setTextSize(13);log.setText("Ready. USB permission required. TCP endpoint, when verified: 127.0.0.1:35000.");scroll.addView(log);col.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(col);
 receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(getPackageName().concat(".USB").equals(i.getAction())){ if(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false))log.setText("USB permission granted. Press the desired test again.");else log.setText("USB permission denied.");}}};
 registerReceiver(receiver,new IntentFilter(getPackageName()+".USB"));
 }
 void add(LinearLayout l,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());l.addView(b);}
 void start(String action,int baud){UsbDevice match=null;for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==0x1a86&&d.getProductId()==0x55d3){if(match!=null){log.setText("Multiple matching adapters; refusing ambiguous target.");return;}match=d;}
 if(match==null){log.setText("TOPDON not detected.");return;}
 if(!usb.hasPermission(match)){usb.requestPermission(match,PendingIntent.getBroadcast(this,0,new Intent(getPackageName()+".USB").setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));return;}
 Intent i=new Intent(this,BridgeService.class);i.putExtra("action",action);i.putExtra("baud",baud);i.putExtra("device",match.getDeviceName());startForegroundService(i);}
 protected void onResume(){super.onResume();active=true;handler.post(refresh);}
 protected void onPause(){active=false;handler.removeCallbacks(refresh);super.onPause();}
 protected void onDestroy(){unregisterReceiver(receiver);super.onDestroy();}
}
