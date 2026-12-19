package win.fantest.topdonbridge;
import android.app.*; import android.os.*; import android.content.*; import android.hardware.usb.*; import android.widget.*;
import java.nio.file.*; import java.util.*;
public class MainActivity extends Activity {
 TextView status; Spinner baud; Handler ui=new Handler(); String mode="passive"; UsbDevice selected;
 BroadcastReceiver permission=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  if(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)) launch();
  else status.setText("USB permission denied. No interfaces claimed.");
 }};
 Runnable refresh=new Runnable(){public void run(){try{status.setText(new String(Files.readAllBytes(new java.io.File(getFilesDir(),"session.log").toPath())));}catch(Exception ignored){}ui.postDelayed(this,1000);}};
 public void onCreate(Bundle b){super.onCreate(b);
  registerReceiver(permission,new IntentFilter(getPackageName()+".USB"));
  LinearLayout layout=new LinearLayout(this); layout.setOrientation(1);layout.setPadding(24,24,24,16);
  TextView title=new TextView(this);title.setText("Fantest TOPDON USB Bridge 0.1");title.setTextSize(24);layout.addView(title);
  TextView help=new TextView(this);help.setText("Only 1A86:55D3. Local TCP 127.0.0.1:35000. One client. 5-minute limit.\nPassive test sends no commands. Identification sends ATI only; bridge starts only after an ELM signature. Vehicle-changing commands are blocked.\nStop releases USB and attempts to restore cdc_acm. No boot changes.");layout.addView(help);
  baud=new Spinner(this);baud.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"38400","115200","9600","57600"}));layout.addView(baud);
  button(layout,"Claim + passive test (5 seconds)","passive");
  button(layout,"Identify adapter + start safe bridge","bridge");
  Button stop=new Button(this);stop.setText("STOP / RELEASE USB");stop.setOnClickListener(v->stopService(new Intent(this,BridgeService.class)));layout.addView(stop);
  ScrollView scroll=new ScrollView(this);status=new TextView(this);status.setTextSize(14);status.setTextIsSelectable(true);scroll.addView(status);layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
 }
 void button(LinearLayout l,String text,String m){Button b=new Button(this);b.setText(text);b.setOnClickListener(v->{mode=m;request();});l.addView(b);}
 void request(){if(BridgeService.active){status.setText("Session active. Stop first.");return;}
  UsbManager manager=(UsbManager)getSystemService(USB_SERVICE);ArrayList<UsbDevice> matches=new ArrayList<>();
  for(UsbDevice d:manager.getDeviceList().values())if(Policy.target(d.getVendorId(),d.getProductId()))matches.add(d);
  if(matches.size()!=1){status.setText("Expected exactly one TOPDON 1A86:55D3; found "+matches.size()+". No changes made.");return;}
  selected=matches.get(0);
  if(manager.hasPermission(selected))launch();
  else manager.requestPermission(selected,PendingIntent.getBroadcast(this,1,new Intent(getPackageName()+".USB").setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
 }
 void launch(){Intent i=new Intent(this,BridgeService.class).putExtra("device",selected).putExtra("mode",mode).putExtra("baud",Integer.parseInt(baud.getSelectedItem().toString()));startForegroundService(i);}
 protected void onResume(){super.onResume();ui.post(refresh);}
 protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
 protected void onDestroy(){unregisterReceiver(permission);super.onDestroy();}
}