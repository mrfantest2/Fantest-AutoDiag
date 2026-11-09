package com.fr3ts0n.ecu.gui.androbd.usb;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.usb.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
public final class MainActivity extends Activity {
 UsbManager usb; TextView status,log,deckStatus; String deckToken; Handler handler=new Handler(Looper.getMainLooper());
 final Runnable poll=new Runnable(){public void run(){refresh();handler.postDelayed(this,1200);}};
 UsbDevice target(){UsbDevice result=null;for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==0x1a86&&d.getProductId()==0x55d3){if(result!=null)return null;result=d;}return result;}
 public void onCreate(Bundle b){super.onCreate(b);usb=(UsbManager)getSystemService(USB_SERVICE);deckToken=getIntent()==null?null:getIntent().getStringExtra("deck_token");
 LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(22,28,22,20);page.setBackgroundColor(0xff0b1420);
 ScrollView sc=new ScrollView(this);sc.addView(page);setContentView(sc);
 TextView title=new TextView(this);title.setText("Fantest USB Bridge · Redmi QA");title.setTextSize(22);title.setTextColor(-1);page.addView(title);
 status=new TextView(this);status.setTextColor(0xff20d4f0);status.setTextSize(16);page.addView(status);
 add(page,"Request USB permission",()->permission());
 add(page,"Check access (no payload)",()->start("claim"));
 add(page,"Listen only (5 seconds)",()->start("passive"));
 add(page,"Stop & restore",()->start("stop"));
 add(page,"Deck bridge status (read-only)",()->checkDeck(false));
 add(page,"Deck passive listen (3 seconds)",()->checkDeck(true));
 deckStatus=new TextView(this);deckStatus.setTextColor(0xff20d4f0);deckStatus.setTextSize(14);deckStatus.setText("Deck bridge: ADB reverse + temporary token required");page.addView(deckStatus);
 log=new TextView(this);log.setTextColor(-1);log.setTextSize(12);log.setTextIsSelectable(true);page.addView(log);
 }
 void add(LinearLayout p,String text,Runnable action){Button b=new Button(this);b.setText(text);p.addView(b);b.setOnClickListener(v->action.run());}
 void permission(){UsbDevice d=target();if(d==null)return;if(!usb.hasPermission(d)){PendingIntent pi=PendingIntent.getBroadcast(this,0,new Intent(getPackageName()+".USB_PERMISSION").setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);usb.requestPermission(d,pi);}refresh();}
 void start(String action){if(action.equals("stop")){startService(new Intent(this,BridgeService.class).putExtra("action","stop"));return;}UsbDevice d=target();if(d==null||!usb.hasPermission(d)){permission();return;}startForegroundService(new Intent(this,BridgeService.class).putExtra("action",action).putExtra("device",d.getDeviceName()));}
 void refresh(){UsbDevice d=target();status.setText(d==null?"No single TOPDON 1A86:55D3 detected":d.getDeviceName()+" · interfaces="+d.getInterfaceCount()+" · permission="+usb.hasPermission(d)+" · active="+BridgeService.USB_SESSION.get());
 File f=new File(getFilesDir(),"bridge.log");if(f.exists())try(RandomAccessFile r=new RandomAccessFile(f,"r")){int n=(int)Math.min(r.length(),10000);byte[] b=new byte[n];r.seek(r.length()-n);r.readFully(b);log.setText(new String(b,StandardCharsets.UTF_8));}catch(Exception e){log.setText(e.toString());}}
 void checkDeck(boolean passive){
   String token=deckToken;
   deckStatus.setText("Checking private Steam Deck gateway...");
   new Thread(()->{
     String outcome;
     try{outcome=DeckBridgeClient.read(token,passive);}
     catch(IOException e){outcome="Bridge unavailable: "+e.getMessage();}
     final String text=outcome;
     runOnUiThread(()->deckStatus.setText(text));
   },"deck-readonly-qa").start();
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);deckToken=intent.getStringExtra("deck_token");}
 @Override protected void onResume(){super.onResume();handler.post(poll);}
 @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
}
