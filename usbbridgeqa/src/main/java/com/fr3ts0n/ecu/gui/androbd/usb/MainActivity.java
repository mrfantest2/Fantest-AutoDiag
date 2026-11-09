package com.fr3ts0n.ecu.gui.androbd.usb;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.usb.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
public final class MainActivity extends Activity {
 UsbManager usb; TextView status,log,deckStatus; String deckToken; boolean deckMonitoring=true; int retryCount=0; long lastConnected=0; final AtomicBoolean inFlight=new AtomicBoolean(false); Handler handler=new Handler(Looper.getMainLooper());
 final Runnable poll=new Runnable(){public void run(){refresh();handler.postDelayed(this,2500);}};
 final Runnable bridgePoll=new Runnable(){public void run(){if(deckMonitoring)checkDeck(false);}};
 UsbDevice target(){UsbDevice result=null;for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==0x1a86&&d.getProductId()==0x55d3){if(result!=null)return null;result=d;}return result;}
 public void onCreate(Bundle b){super.onCreate(b);usb=(UsbManager)getSystemService(USB_SERVICE);deckToken=getIntent()==null?null:getIntent().getStringExtra("deck_token");
 if(deckToken!=null && deckToken.matches("[0-9a-f]{64}"))getPreferences(MODE_PRIVATE).edit().putString("deck_token",deckToken).apply();
 else deckToken=getPreferences(MODE_PRIVATE).getString("deck_token",null);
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
 add(page,"Start / Stop auto-reconnect",()->{deckMonitoring=!deckMonitoring;handler.removeCallbacks(bridgePoll);deckStatus.setText(deckMonitoring?"CONNECTING · monitoring resumed":"DISCONNECTED · monitoring paused");if(deckMonitoring)handler.post(bridgePoll);});
 add(page,"Copy diagnostic report",()->{android.content.ClipboardManager cb=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cb.setPrimaryClip(ClipData.newPlainText("Fantest QA report",deckStatus.getText().toString()));});

 deckStatus=new TextView(this);deckStatus.setTextColor(0xff20d4f0);deckStatus.setTextSize(14);deckStatus.setText("Deck bridge: ADB reverse + temporary token required");page.addView(deckStatus);
 log=new TextView(this);log.setTextColor(-1);log.setTextSize(12);log.setTextIsSelectable(true);page.addView(log);
 }
 void add(LinearLayout p,String text,Runnable action){Button b=new Button(this);b.setText(text);p.addView(b);b.setOnClickListener(v->action.run());}
 void permission(){UsbDevice d=target();if(d==null)return;if(!usb.hasPermission(d)){PendingIntent pi=PendingIntent.getBroadcast(this,0,new Intent(getPackageName()+".USB_PERMISSION").setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);usb.requestPermission(d,pi);}refresh();}
 void start(String action){if(action.equals("stop")){startService(new Intent(this,BridgeService.class).putExtra("action","stop"));return;}UsbDevice d=target();if(d==null||!usb.hasPermission(d)){permission();return;}startForegroundService(new Intent(this,BridgeService.class).putExtra("action",action).putExtra("device",d.getDeviceName()));}
 void refresh(){UsbDevice d=target();status.setText(d==null?"No single TOPDON 1A86:55D3 detected":d.getDeviceName()+" · interfaces="+d.getInterfaceCount()+" · permission="+usb.hasPermission(d)+" · active="+BridgeService.USB_SESSION.get());
 File f=new File(getFilesDir(),"bridge.log");if(f.exists())try(RandomAccessFile r=new RandomAccessFile(f,"r")){int n=(int)Math.min(r.length(),10000);byte[] b=new byte[n];r.seek(r.length()-n);r.readFully(b);log.setText(new String(b,StandardCharsets.UTF_8));}catch(Exception e){log.setText(e.toString());}}
 void checkDeck(boolean passive){
   if(!inFlight.compareAndSet(false,true))return;
   String token=deckToken;
   if(!passive)deckStatus.setText("CONNECTING · Steam Deck / TOPDON");
   new Thread(()->{
     String outcome;
     boolean success=false;
     try{outcome=DeckBridgeClient.read(token,passive);success=true;}
     catch(IOException e){outcome="RECOVERING · "+e.getMessage();}
     final String text=outcome;final boolean ok=success;
     runOnUiThread(()->{
       inFlight.set(false);
       boolean serialReady=false;
       if(ok){
         try{
           org.json.JSONObject data=new org.json.JSONObject(text);
           serialReady="CONNECTED".equals(data.optString("state")) && data.optBoolean("serial_open");
           String state=data.optString("state","UNKNOWN");
           String last=data.isNull("last_success")?"Never":new java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.US).format(new java.util.Date(data.optLong("last_success")*1000));
           deckStatus.setText(state+" · TOPDON "+(data.optBoolean("device_detected")?"detected":"absent")+" · serial "+(serialReady?"ready":"unavailable")+" · last "+last+" · RX "+data.optLong("total_rx_bytes")+" bytes · protocol unresolved");
         }catch(org.json.JSONException e){deckStatus.setText("ERROR · invalid bridge response");}
       }else{deckStatus.setText(text);}
       if(serialReady){retryCount=0;lastConnected=System.currentTimeMillis();}else{retryCount=Math.min(retryCount+1,6);}
       if(deckMonitoring){long base=serialReady?10000L:Math.min(30000L,1000L*(1L<<Math.min(retryCount,5)));long jitter=(long)(Math.random()*500L);handler.removeCallbacks(bridgePoll);handler.postDelayed(bridgePoll,base+jitter);}
     });
   },"deck-readonly-qa").start();
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);String token=intent.getStringExtra("deck_token");if(token!=null&&token.matches("[0-9a-f]{64}")){deckToken=token;getPreferences(MODE_PRIVATE).edit().putString("deck_token",token).apply();retryCount=0;handler.removeCallbacks(bridgePoll);handler.post(bridgePoll);}}
 @Override protected void onResume(){super.onResume();handler.post(poll);handler.post(bridgePoll);}
 @Override protected void onPause(){handler.removeCallbacks(poll);handler.removeCallbacks(bridgePoll);super.onPause();}
}
