package com.fr3ts0n.ecu.gui.androbd;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

/** Explicit entry to the existing Classic SPP / supported BLE serial transports. */
public final class BluetoothConnectionActivity extends Activity {
 private String appearanceSignature;

    private static final int BG=0xff0b1420,PANEL=0xff152335,INK=0xfff3f7fc,MUTED=0xff9fb0c4,CYAN=0xff20d4f0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView state;
    private Button classic,ble,permission;
    private final Runnable refresh=new Runnable(){public void run(){update();handler.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle saved){
        appearanceSignature=Appearance.apply(this,false);
        super.onCreate(saved);
        LinearLayout root=new LinearLayout(this);root.setOrientation(android.widget.LinearLayout.VERTICAL);root.setBackgroundColor(Appearance.color(BluetoothConnectionActivity.this,BG));setContentView(root);
        if(Build.VERSION.SDK_INT>=35) androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            androidx.core.graphics.Insets b=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(b.left,b.top,b.right,b.bottom);return insets;
        });
        else {getWindow().setStatusBarColor(Appearance.color(BluetoothConnectionActivity.this,BG));getWindow().setNavigationBarColor(Appearance.color(BluetoothConnectionActivity.this,BG));}
        ScrollView scroll=new ScrollView(this);root.addView(scroll);LinearLayout page=new LinearLayout(this);page.setOrientation(android.widget.LinearLayout.VERTICAL);page.setPadding(dp(20),dp(16),dp(20),dp(24));scroll.addView(page);
        action(page,"Back to workspace",this::finish,false);
        text(page,"Bluetooth OBD",28,Appearance.color(BluetoothConnectionActivity.this,INK));
        text(page,"Select an ELM327 / STN-style adapter",16,Appearance.color(BluetoothConnectionActivity.this,MUTED));
        LinearLayout radio=card(page);text(radio,"BLUETOOTH STATUS",13,Appearance.color(BluetoothConnectionActivity.this,CYAN));state=text(radio,"Checking Bluetooth…",18,Appearance.color(BluetoothConnectionActivity.this,INK));
        permission=action(radio,"Grant Bluetooth access",this::requestAccess,true);
        action(radio,"Bluetooth settings / pair adapter",()->{try{startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"Bluetooth settings unavailable",Toast.LENGTH_LONG).show();}},false);
        LinearLayout choice=card(page);text(choice,"CHOOSE YOUR ADAPTER TYPE",13,Appearance.color(BluetoothConnectionActivity.this,CYAN));
        text(choice,"Classic lists paired adapters and nearby devices, with Android pairing when needed. BLE connects through supported GATT serial profiles. A product name alone does not establish compatibility.",16,Appearance.color(BluetoothConnectionActivity.this,MUTED));
        classic=action(choice,"Choose Bluetooth Classic adapter",()->scanner("BLUETOOTH"),true);
        ble=action(choice,"Find Bluetooth LE adapter",()->scanner("BLE"),false);
        LinearLayout evidence=card(page);text(evidence,"CONNECTION EVIDENCE",13,Appearance.color(BluetoothConnectionActivity.this,CYAN));
        text(evidence,"Opening this page does not scan or connect. Selecting a supported candidate starts ELM/STN identity verification before read-only OBD requests. Unknown devices expose cached metadata only. Live readings require a powered adapter and compatible vehicle. AutoDiag vehicle compatibility requires separate verification; TOPDON diagnostics use the official TopScan app.",16,Appearance.color(BluetoothConnectionActivity.this,MUTED));
        text(evidence,"USB diagnostics remain available in Connection. Manufacturer coding and flashing are not implemented.",16,Appearance.color(BluetoothConnectionActivity.this,MUTED));
    }
    private boolean granted(){
        if(Build.VERSION.SDK_INT>=31)return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED;
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    private void requestAccess(){
        if(granted()){update();return;}
        requestPermissions(Build.VERSION.SDK_INT>=31?new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN}:new String[]{Manifest.permission.ACCESS_FINE_LOCATION},41);
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){super.onRequestPermissionsResult(code,names,results);update();if(code==41&&!granted())Toast.makeText(this,"Bluetooth access is required. You can grant it in app settings.",Toast.LENGTH_LONG).show();}
    @Override protected void onResume(){super.onResume(); Appearance.bars(this); if(!Appearance.signature(this).equals(appearanceSignature)){appearanceSignature=Appearance.signature(this);recreate();return;}handler.post(refresh);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @SuppressWarnings("deprecation")
    private void update(){
        boolean allowed=granted(),ready=false;BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
        String message="Bluetooth hardware or system service unavailable. Check Android Bluetooth settings.";
        try{
            if(adapter!=null){
                if(!allowed)message="Bluetooth access required. Grant Nearby devices permission to continue.";
                else if(!adapter.isEnabled())message="Bluetooth is off or the system service is unavailable. Turn it on in Android settings.";
                else {ready=true;message="Bluetooth on · "+adapter.getBondedDevices().size()+" paired devices\nVehicle connection: not established";}
            }
        }catch(SecurityException e){message="Bluetooth permission changed. Grant access to continue.";}
        if(!state.getText().toString().equals(message))state.setText(message);
        permission.setEnabled(!allowed);permission.setText(allowed?"Bluetooth access granted":"Grant Bluetooth access");
        classic.setEnabled(ready);ble.setEnabled(ready&&getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE));
        classic.setAlpha(classic.isEnabled()?1f:.45f);ble.setAlpha(ble.isEnabled()?1f:.45f);
        permission.setAlpha(permission.isEnabled()?1f:.65f);
    }
    private void scanner(String medium){
        update();if(!("BLE".equals(medium)?ble:classic).isEnabled())return;
        startActivity(new Intent(this,MainActivity.class).putExtra(BluetoothLaunch.EXTRA_MEDIUM,medium));
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout card(LinearLayout parent){LinearLayout c=new LinearLayout(this);c.setOrientation(android.widget.LinearLayout.VERTICAL);c.setPadding(dp(16),dp(14),dp(16),dp(14));GradientDrawable b=new GradientDrawable();b.setColor(Appearance.color(BluetoothConnectionActivity.this,PANEL));b.setCornerRadius(dp(14));b.setStroke(dp(1),Appearance.color(BluetoothConnectionActivity.this,0xff2a4055));c.setBackground(b);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(12),0,0);parent.addView(c,p);return c;}
    private TextView text(LinearLayout parent,String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(10));if(color==Appearance.color(BluetoothConnectionActivity.this,CYAN))t.setTypeface(null,Typeface.BOLD);parent.addView(t);return t;}
    private Button action(LinearLayout parent,String title,Runnable run,boolean primary){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(primary?Appearance.color(BluetoothConnectionActivity.this,BG):Appearance.color(BluetoothConnectionActivity.this,INK));b.setMinHeight(dp(48));b.setPadding(dp(12),dp(8),dp(12),dp(8));GradientDrawable bg=new GradientDrawable();bg.setColor(primary?Appearance.color(BluetoothConnectionActivity.this,CYAN):Appearance.color(BluetoothConnectionActivity.this,0xff203448));bg.setCornerRadius(dp(14));b.setBackground(bg);b.setOnClickListener(v->run.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));parent.addView(b,p);return b;}
}
