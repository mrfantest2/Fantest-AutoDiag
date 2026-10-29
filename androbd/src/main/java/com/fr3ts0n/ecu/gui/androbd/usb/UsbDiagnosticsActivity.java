package com.fr3ts0n.ecu.gui.androbd.usb;

import android.app.*;
import com.fr3ts0n.ecu.gui.androbd.Appearance;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.hardware.usb.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Built-in, manually started USB diagnostics. Enumeration never claims an interface. */
public final class UsbDiagnosticsActivity extends Activity {
 private String appearanceSignature;

    private static final int BG=0xff0b1420,PANEL=0xff152335,INK=0xfff3f7fc,MUTED=0xff9fb0c4,CYAN=0xff20d4f0;
    private UsbManager manager;
    private TextView status,details,sessionLog;
    private Button permission,claim,passive,identify,bridge,stop,export;
    private BroadcastReceiver receiver;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean resumed;
    private String lastLog="";
    private final Runnable poll=new Runnable(){public void run(){if(resumed){refresh();handler.postDelayed(this,1000);}}};

    @Override public void onCreate(Bundle state){
        appearanceSignature=Appearance.apply(this,false);
        super.onCreate(state);
        manager=(UsbManager)getSystemService(USB_SERVICE);
        LinearLayout root=column();root.setBackgroundColor(Appearance.color(UsbDiagnosticsActivity.this,BG));setContentView(root);
        if(Build.VERSION.SDK_INT>=35){
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
                androidx.core.graphics.Insets b=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
                v.setPadding(b.left,b.top,b.right,b.bottom);return insets;
            });
            root.post(()->androidx.core.view.ViewCompat.requestApplyInsets(root));
        } else {
            getWindow().setStatusBarColor(Appearance.color(UsbDiagnosticsActivity.this,BG));getWindow().setNavigationBarColor(Appearance.color(UsbDiagnosticsActivity.this,BG));
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
        ScrollView scroll=new ScrollView(this);
        LinearLayout page=column();page.setPadding(dp(20),dp(16),dp(20),dp(24));scroll.addView(page);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
        Button back=button("Back to workspace",this::exit,false);page.addView(back,spaced());
        page.addView(text("USB diagnostics",28,Appearance.color(UsbDiagnosticsActivity.this,INK),true));
        page.addView(text("Built into Fantest AutoDiag",14,Appearance.color(UsbDiagnosticsActivity.this,CYAN),false));
        LinearLayout device=card(page,"ADAPTER");
        status=text("",21,Appearance.color(UsbDiagnosticsActivity.this,INK),true);device.addView(status);
        details=text("",14,Appearance.color(UsbDiagnosticsActivity.this,MUTED),false);device.addView(details);
        permission=button("Grant USB access",this::requestPermission,true);device.addView(permission,spaced());
        LinearLayout tests=card(page,"READ-ONLY CONNECTION TOOLS");
        tests.addView(text("Close other scanners before testing. These checks do not send vehicle requests.",15,Appearance.color(UsbDiagnosticsActivity.this,MUTED),false));
        LinearLayout row1=row();tests.addView(row1,spaced());
        claim=button("Check access",()->start("claim"),false);passive=button("Listen only",()->start("passive"),false);
        pair(row1,claim,passive);
        LinearLayout row2=row();tests.addView(row2,spaced());
        identify=button("Identify adapter",()->start("auto"),true);bridge=button("Start scanner link",()->start("bridge"),false);
        pair(row2,identify,bridge);
        tests.addView(text("Identify sends ATI only. The local scanner link opens only after a verified ELM identity and blocks clearing and write commands.",14,Appearance.color(UsbDiagnosticsActivity.this,MUTED),false));
        stop=button("Stop & restore USB",this::requestStop,false);tests.addView(stop,spaced());
        LinearLayout link=card(page,"SCANNER LINK");
        link.addView(text("127.0.0.1:35000",20,Appearance.color(UsbDiagnosticsActivity.this,INK),true));
        link.addView(text("Loopback only · one client · five-minute session limit. Use TCP in the scanner only after the session log confirms LISTEN. USB detection alone is not a connection.",14,Appearance.color(UsbDiagnosticsActivity.this,MUTED),false));
        link.addView(button("Open diagnostic scanner",()->startActivity(new Intent(this,com.fr3ts0n.ecu.gui.androbd.MainActivity.class)),false),spaced());
        LinearLayout logCard=card(page,"SESSION EVIDENCE");
        Button toggle=button("Show session log",()->{
            boolean show=sessionLog.getVisibility()!=View.VISIBLE;
            sessionLog.setVisibility(show?View.VISIBLE:View.GONE);
        },false);logCard.addView(toggle,spaced());
        sessionLog=text("No session has run in this app.",13,Appearance.color(UsbDiagnosticsActivity.this,MUTED),false);
        sessionLog.setTypeface(Typeface.MONOSPACE);sessionLog.setTextIsSelectable(true);
        sessionLog.setVisibility(View.GONE);logCard.addView(sessionLog);
        export=button("Export report to Downloads",this::exportReport,false);logCard.addView(export,spaced());
        receiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){refresh();}};
        IntentFilter filter=new IntentFilter(permissionAction());
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver,filter);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::exit);
        refresh();
    }
    public static String summary(Context context){
        UsbManager usb=(UsbManager)context.getSystemService(USB_SERVICE);
        int count=0;
        if(usb!=null)for(UsbDevice d:usb.getDeviceList().values())if(matches(d))count++;
        return count==0?"No TOPDON USB detected":count==1?"TOPDON USB detected":"Multiple TOPDON adapters";
    }
    private static boolean matches(UsbDevice d){return d.getVendorId()==0x1a86&&d.getProductId()==0x55d3;}
    private UsbDevice target(){
        UsbDevice target=null;
        if(manager!=null)for(UsbDevice d:manager.getDeviceList().values())if(matches(d)){
            if(target!=null)return null;target=d;
        }
        return target;
    }
    private void refresh(){
        UsbDevice d=target();boolean active=BridgeService.USB_SESSION.get();
        String title=summary(this);if(active)title+=" · session active";
        status.setText(title);
        boolean granted=d!=null&&manager.hasPermission(d);
        details.setText(d==null?"Connect one compatible adapter. The exact TOPDON product and vehicle support remain unverified."
            :String.format(Locale.ROOT,"USB 1A86:55D3 · %d interfaces\nPermission: %s\nProtocol: not established by USB detection",d.getInterfaceCount(),granted?"granted":"required"));
        permission.setVisibility(d!=null&&!granted?View.VISIBLE:View.GONE);
        for(Button b:new Button[]{claim,passive,identify,bridge}){b.setEnabled(granted&&!active);b.setAlpha(granted&&!active?1f:.45f);}
        stop.setEnabled(active);stop.setAlpha(active?1f:.45f);
        File file=new File(getFilesDir(),"bridge.log");export.setEnabled(file.exists());export.setAlpha(file.exists()?1f:.45f);
        if(file.exists())try(RandomAccessFile in=new RandomAccessFile(file,"r")){
            int size=(int)Math.min(in.length(),24000);byte[] bytes=new byte[size];in.seek(in.length()-size);in.readFully(bytes);
            String value=new String(bytes,StandardCharsets.UTF_8);
            if(!value.equals(lastLog)){lastLog=value;sessionLog.setText(value);}
        }catch(IOException e){sessionLog.setText("Cannot read session log: "+e.getMessage());}
    }
    private String permissionAction(){return getPackageName()+".USB_BRIDGE_PERMISSION";}
    private void requestPermission(){
        UsbDevice d=target();if(d==null){refresh();return;}
        if(!manager.hasPermission(d))manager.requestPermission(d,PendingIntent.getBroadcast(this,0,
            new Intent(permissionAction()).setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        else refresh();
    }
    private void start(String action){
        UsbDevice d=target();if(d==null||!manager.hasPermission(d)){requestPermission();return;}
        Intent i=new Intent(this,BridgeService.class).putExtra("action",action)
            .putExtra("device",d.getDeviceName()).putExtra("baud",getSharedPreferences("state",0).getInt("baud",9600));
        startForegroundService(i);
    }
    private void requestStop(){startService(new Intent(this,BridgeService.class).putExtra("action","stop"));}
    private void exit(){requestStop();finish();}
    private android.window.OnBackInvokedCallback backCallback;
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){exit();}

    @Override protected void onResume(){super.onResume(); Appearance.bars(this); if(!Appearance.signature(this).equals(appearanceSignature)){appearanceSignature=Appearance.signature(this);recreate();return;}resumed=true;handler.post(poll);if(Build.VERSION.SDK_INT>=33){backCallback=this::exit;getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backCallback);}}
    @Override protected void onPause(){resumed=false;handler.removeCallbacks(poll);if(Build.VERSION.SDK_INT>=33&&backCallback!=null){getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);backCallback=null;}super.onPause();}
    @Override protected void onDestroy(){if(receiver!=null)unregisterReceiver(receiver);super.onDestroy();}
    private void exportReport(){
        if(Build.VERSION.SDK_INT<29){Toast.makeText(this,"Export requires Android 10 or newer",Toast.LENGTH_LONG).show();return;}
        android.net.Uri uri=null;
        try{
            ContentValues v=new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME,"Fantest-USB-"+System.currentTimeMillis()+".txt");
            v.put(MediaStore.MediaColumns.MIME_TYPE,"text/plain");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS);
            v.put(MediaStore.MediaColumns.IS_PENDING,1);
            uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
            if(uri==null)throw new IOException("Cannot create report");
            try(OutputStream out=getContentResolver().openOutputStream(uri);InputStream in=new FileInputStream(new File(getFilesDir(),"bridge.log"))){
                if(out==null)throw new IOException("Cannot open report");
                out.write("Fantest AutoDiag USB evidence\nAdapter identity is not proof of vehicle compatibility.\n\n".getBytes(StandardCharsets.UTF_8));
                byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))>0)out.write(buffer,0,n);
            }
            v.clear();v.put(MediaStore.MediaColumns.IS_PENDING,0);getContentResolver().update(uri,v,null,null);
            Toast.makeText(this,"Report saved in Downloads",Toast.LENGTH_LONG).show();
        }catch(Exception e){
            if(uri!=null)getContentResolver().delete(uri,null,null);
            Toast.makeText(this,"Export failed: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }
    private int dp(int value){return(int)(value*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(android.widget.LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(android.widget.LinearLayout.HORIZONTAL);return l;}
    private LinearLayout.LayoutParams spaced(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));return p;}
    private void pair(LinearLayout row,Button a,Button b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(6),0);row.addView(a,p);
        LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);q.setMargins(dp(6),0,0,0);row.addView(b,q);
    }
    private GradientDrawable background(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));d.setStroke(dp(1),Appearance.color(UsbDiagnosticsActivity.this,0xff2a4055));return d;}
    private LinearLayout card(LinearLayout page,String title){LinearLayout c=column();c.setPadding(dp(16),dp(14),dp(16),dp(14));c.setBackground(background(Appearance.color(UsbDiagnosticsActivity.this,PANEL)));page.addView(c,spaced());c.addView(text(title,12,Appearance.color(UsbDiagnosticsActivity.this,CYAN),true));return c;}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(8));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String title,Runnable action,boolean primary){
        Button b=new Button(this);b.setText(title);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(primary?Appearance.color(UsbDiagnosticsActivity.this,BG):Appearance.color(UsbDiagnosticsActivity.this,INK));b.setMinHeight(dp(48));b.setPadding(dp(10),dp(12),dp(10),dp(12));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4420d4f0),background(primary?Appearance.color(UsbDiagnosticsActivity.this,CYAN):Appearance.color(UsbDiagnosticsActivity.this,0xff203347)),null));
        b.setOnClickListener(v->action.run());return b;
    }
}
