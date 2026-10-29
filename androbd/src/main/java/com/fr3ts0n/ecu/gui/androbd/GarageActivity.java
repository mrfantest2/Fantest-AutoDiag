package com.fr3ts0n.ecu.gui.androbd;

import android.app.*;
import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.content.pm.PackageManager;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.widget.*;

/** Native adaptive shell; all vehicle communication remains in the original scanner. */
public final class GarageActivity extends Activity {
 private String appearanceSignature;

    private static final int BG=0xff09131d, PANEL=0xff142331, EDGE=0xff2b4051;
    private static final int INK=0xfff3f7fc, MUTED=0xff9fb0c4, CYAN=0xff20d4f0;
    private static final String[] TABS={"Garage","Scan","Live data","Fault codes","Reports","Connection","Resources","About"};
    private android.content.SharedPreferences prefs;
    private final java.util.concurrent.ExecutorService photoWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.List<java.util.concurrent.Future<?>> photoLoads=new java.util.ArrayList<>();
    private int photoGeneration;
    private TextView profile;
    private TextView adapterStatus, railStatus;
    private final BroadcastReceiver usbPresence = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refreshUsbPresence(); }
    };
    private int selected;
    private boolean wide;
    private android.window.OnBackInvokedCallback tabBackCallback;
    private boolean backRegistered;
    String[] brands={"Generic OBD-II","Audi","BAIC","BMW","BYD","Changan","Chery","Chevrolet","Denza","Dongfeng","Exeed","FAW","Ford","Foton","GAC","Geely","GWM","Haval","Honda","Hongqi","Hyundai","Isuzu","JAC","Jaecoo","Jaguar","Jeep","Jetour","JMC","Kia","Land Rover","Leapmotor","Lexus","Li Auto","Lynk & Co","Maxus","Mazda","Mercedes-Benz","MG","MINI","Mitsubishi","Neta","NIO","Nissan","Omoda","Opel","Peugeot","Polestar","Porsche","Proton","Renault","Roewe","SEAT","Seres","Skoda","Smart","Subaru","Suzuki","Tank","Tata","Tesla","Toyota","Volkswagen","Volvo","Voyah","Wey","Wuling","XPeng","Zeekr"};

    @Override public void onCreate(Bundle state) {
        appearanceSignature=Appearance.apply(this,false);
        super.onCreate(state);
        prefs=getSharedPreferences("fantest_vehicle",0);
        selected=state==null?0:state.getInt("selected",0);
        demo=state!=null && state.getBoolean("demo",false);
        chartMetric=state==null?"RPM":state.getString("chartMetric","RPM");
        if(selected<0||selected>=TABS.length) selected=0;
        if(Build.VERSION.SDK_INT<35) {
            getWindow().setStatusBarColor(Appearance.color(GarageActivity.this,BG));
            getWindow().setNavigationBarColor(Appearance.color(GarageActivity.this,BG));
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
        if(Build.VERSION.SDK_INT>=33) tabBackCallback=()->{selected=0;render();};
        render();
    }
    @Override protected void onResume() {
        super.onResume(); Appearance.bars(this); if(!Appearance.signature(this).equals(appearanceSignature)){appearanceSignature=Appearance.signature(this);recreate();return;}
        IntentFilter filter=new IntentFilter(android.hardware.usb.UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(android.hardware.usb.UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33) registerReceiver(usbPresence,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(usbPresence,filter);
        refreshUsbPresence();
    }
    @Override protected void onPause() {
        unregisterReceiver(usbPresence);
        super.onPause();
    }
    private void refreshUsbPresence() {
        String status=adapterSummary();
        if(adapterStatus!=null) adapterStatus.setText(status);
        if(railStatus!=null) railStatus.setText(demo?"DEMO PREVIEW":"NO LIVE SESSION");
    }
    private String adapterSummary() {
        String usb=com.fr3ts0n.ecu.gui.androbd.usb.UsbDiagnosticsActivity.summary(this);
        BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
        String bt="unavailable";
        if(adapter!=null) {
            if(Build.VERSION.SDK_INT>=31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED) {
                bt="permission required";
            } else {
                try { bt=adapter.isEnabled()?"radio on · not connected":"radio off"; }
                catch(SecurityException e) { bt="permission required"; }
            }
        }
        return "USB · " + usb + "\nBluetooth · " + bt;
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("selected",selected);
        state.putBoolean("demo",demo);
        state.putString("chartMetric",chartMetric);
        super.onSaveInstanceState(state);
    }
    // API 33+ uses tabBackCallback; retain the legacy entry for Android 8..12.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() {
        if(selected!=0){selected=0;render();} else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        cancelPhotoLoads();
        photoWorker.shutdownNow();
        if(Build.VERSION.SDK_INT>=33 && backRegistered)
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(tabBackCallback);
        super.onDestroy();
    }
    private boolean demo;
    private String chartMetric="RPM";
    private static final int YELLOW=0xffffd34d;
    private void render() {
        cancelPhotoLoads();
        if(Build.VERSION.SDK_INT>=33) {
            if(backRegistered) getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(tabBackCallback);
            backRegistered=selected!=0;
            if(backRegistered) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,tabBackCallback);
        }
        profile=null;adapterStatus=null;railStatus=null;
        wide=getResources().getConfiguration().screenWidthDp>=840
            && getResources().getConfiguration().fontScale<=1.3f;
        LinearLayout root=column();root.setBackgroundColor(Appearance.color(GarageActivity.this,BG));setContentView(root);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars()|androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            return insets;
        });
        root.post(()->androidx.core.view.ViewCompat.requestApplyInsets(root));
        LinearLayout body=row();root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(wide) {
            LinearLayout rail=column();rail.setPadding(dp(16),dp(26),dp(12),dp(16));rail.setBackgroundColor(Appearance.color(GarageActivity.this,0xff0e1b27));
            TextView brand=label("FANTEST",22,Appearance.color(GarageActivity.this,INK),true);brand.setLetterSpacing(.03f);rail.addView(brand);
            TextView name=label("A U T O D I A G",10,Appearance.color(GarageActivity.this,CYAN),true);rail.addView(name);
            spacer(rail,28);
            ScrollView railScroll=new ScrollView(this);LinearLayout links=column();
            for(int i:new int[]{0,1,2,3,4,5})addNavigation(links,i,false);
            addIconNavigation(links,"Settings","Settings",this::showMore,false);
            railScroll.addView(links);rail.addView(railScroll,new LinearLayout.LayoutParams(-1,0,1));
            LinearLayout status=column();status.setPadding(dp(10),dp(10),dp(10),dp(10));status.setBackground(panel(Appearance.color(GarageActivity.this,0xff122331)));
            railStatus=label(demo?"DEMO PREVIEW":"NO LIVE SESSION",10,demo?Appearance.color(GarageActivity.this,YELLOW):Appearance.color(GarageActivity.this,MUTED),true);status.addView(railStatus);
            status.addView(label(demo?"Simulated · static samples":"Connect an OBD adapter",10,Appearance.color(GarageActivity.this,MUTED),false));rail.addView(status);
            body.addView(rail,new LinearLayout.LayoutParams(dp(176),-1));
        }
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        LinearLayout page=column();int gutter=dp(getResources().getConfiguration().screenHeightDp<480?8:wide?22:16);page.setPadding(gutter,dp(wide?24:12),gutter,dp(24));scroll.addView(page);
        body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
        header(page);
        if(selected==0)garage(page);else if(selected==1)scanPage(page);else if(selected==2)liveDataPage(page);
        else if(selected==3)faultCodesPage(page);else if(selected==4)reportsPage(page);else if(selected==5)connection(page);else if(selected==6)references(page);else about(page);
        if(!wide){
            LinearLayout bottom=row();bottom.setBackgroundColor(Appearance.color(GarageActivity.this,0xff0b1722));bottom.setPadding(dp(4),dp(4),dp(4),dp(3));
            for(int i:new int[]{0,1,2,4})addNavigation(bottom,i,true);
            root.addView(bottom,new LinearLayout.LayoutParams(-1,-2));
        }
    }
    private boolean compactScreen(){return getResources().getConfiguration().screenHeightDp<480;}
    private void header(LinearLayout page){
        if(compactScreen()){LinearLayout bar=row();bar.setGravity(Gravity.CENTER_VERTICAL);bar.addView(label("FANTEST / AUTODIAG · "+TABS[selected],17,Appearance.color(GarageActivity.this,INK),true),new LinearLayout.LayoutParams(0,-2,1));bar.addView(iconButton("Settings","Settings",this::showMore),new LinearLayout.LayoutParams(dp(48),dp(48)));page.addView(bar);return;}
        LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout title=column();
        if(selected==0){
            TextView brand=label("FANTEST",wide?26:24,Appearance.color(GarageActivity.this,INK),true);brand.setLetterSpacing(.02f);title.addView(brand);
            TextView sub=label("A U T O D I A G",11,Appearance.color(GarageActivity.this,CYAN),true);title.addView(sub);
        }else{
            title.addView(label(selected==1?"Vehicle scan":selected==2?"Live diagnostics":TABS[selected],wide?28:23,Appearance.color(GarageActivity.this,INK),true));
            title.addView(label(demo?"Demonstration · not vehicle data":"Standard OBD-II · no live session",12,Appearance.color(GarageActivity.this,MUTED),false));
        }
        top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        if(demo){TextView badge=pill("DEMO",Appearance.color(GarageActivity.this,YELLOW));top.addView(badge);spaceHorizontal(top,8);}
        Button settings=iconButton(selected==0?"Settings":demo?"End demo":"Settings",selected==0?"Settings":demo?"Back":"Settings",()->{if(demo&&selected!=0){demo=false;render();}else showMore();});
        top.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(48)));page.addView(top);spacer(page,getResources().getConfiguration().screenHeightDp<480?6:selected==0?12:16);
        if(selected==0){
            LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(label("Your garage",20,Appearance.color(GarageActivity.this,INK),true),new LinearLayout.LayoutParams(0,-2,1));
            row.addView(label(prefs.getString("model","").trim().isEmpty()?"Vehicle profile":"1 saved profile",12,Appearance.color(GarageActivity.this,MUTED),false));page.addView(row);
        }
    }
    private void addNavigation(LinearLayout parent,int index,boolean compact){
        if(compact){
            LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setPadding(dp(2),dp(7),dp(2),dp(4));item.setMinimumHeight(dp(58));
            ImageView icon=icon(TABS[index],selected==index?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,MUTED));item.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
            TextView text=label(index==2?"Live":TABS[index],11,selected==index?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,MUTED),selected==index);text.setGravity(Gravity.CENTER);text.setPadding(0,dp(4),0,0);item.addView(text);
            clickable(item,TABS[index],()->navigate(index));item.setSelected(index==selected);
            parent.addView(item,new LinearLayout.LayoutParams(0,-2,1));
        }else addIconNavigation(parent,TABS[index],TABS[index],()->navigate(index),index==selected);
    }
    private void navigate(int index){if(index==2){startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));return;}selected=index;render();}
    private void addIconNavigation(LinearLayout parent,String title,String kind,Runnable run,boolean active){
        LinearLayout item=row();item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(12),dp(14),dp(8),dp(14));item.setMinimumHeight(dp(54));
        item.setBackground(active?new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3320d4f0),panel(Appearance.color(GarageActivity.this,0xff12384b)),null):null);
        item.addView(icon(kind,active?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,MUTED)),new LinearLayout.LayoutParams(dp(23),dp(23)));
        TextView t=label(title,14,active?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,INK),active);t.setPadding(dp(14),0,0,0);item.addView(t);
        clickable(item,title,run);item.setSelected(active);parent.addView(item,spaced());
    }
    private void garage(LinearLayout page){
        if(compactScreen()){compactGarage(page);return;}
        LinearLayout content=wide?row():column();page.addView(content,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout primary=column(),details=column();
        content.addView(primary,wide?new LinearLayout.LayoutParams(0,-2,3):new LinearLayout.LayoutParams(-1,-2));
        if(wide){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,2);lp.setMargins(dp(18),0,0,0);content.addView(details,lp);}
        LinearLayout vehicle=card(primary,"");
        LinearLayout hero=row();hero.setGravity(Gravity.CENTER_VERTICAL);
        View art=vehiclePhoto();hero.addView(art,new LinearLayout.LayoutParams(dp(wide?180:125),dp(wide?100:88)));
        LinearLayout info=column();profile=label("",18,Appearance.color(GarageActivity.this,INK),true);info.addView(profile);refresh();
        info.addView(label(prefs.getString("year","").isEmpty()?"Standard OBD-II profile":prefs.getString("year","")+" · Saved profile",12,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(info,"Change vehicle",this::vehicle,false,"choose_vehicle");
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);ip.setMargins(dp(10),0,0,0);hero.addView(info,ip);vehicle.addView(hero);
        vehicle.addView(label(prefs.contains("photo_uri")?"Your vehicle photo · diagnostic support unverified":"No vehicle photo selected · diagnostic support unverified",10,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(vehicle,"Choose vehicle photo",this::chooseVehiclePhoto,false,"choose_vehicle_photo");
        LinearLayout adapter=card(primary,"");
        iconTitle(adapter,"Connection","Adapter not connected","Connect a compatible adapter to begin.",Appearance.color(GarageActivity.this,INK));
        adapterStatus=label(adapterSummary(),11,Appearance.color(GarageActivity.this,MUTED),false);adapter.addView(adapterStatus);
        addAction(adapter,"Connect adapter",()->navigate(5),true,"open_connection");
        featureRow(primary,"Vehicle scan","Discover supported OBD-II functions","Scan",()->navigate(1),true);
        featureRow(primary,"Reports","Saved scans and recordings","Reports",()->navigate(4),false);
        if(!wide)notice(primary,"Enhanced functions: not validated");
        else{
            LinearLayout overview=card(details,"VEHICLE OVERVIEW");
            overview.addView(vehiclePhoto(),new LinearLayout.LayoutParams(-1,dp(124)));
            overview.addView(label("Standard OBD-II",19,Appearance.color(GarageActivity.this,INK),true));overview.addView(label("Profile selection does not enable manufacturer coverage.",13,Appearance.color(GarageActivity.this,MUTED),false));
            moduleRow(overview,"Engine","Powertrain","Engine / emissions","Not verified",false,null);
            moduleRow(overview,"Fault codes","ABS / SRS","Enhanced modules","Not validated",false,null);
            LinearLayout locked=card(details,"");iconTitle(locked,"Lock","Write & service functions","Disabled in this read-only build.",Appearance.color(GarageActivity.this,MUTED));
            LinearLayout status=card(details,"SESSION DATA");status.addView(label("No live session verified",18,Appearance.color(GarageActivity.this,INK),true));status.addView(label("Connect explicitly to read actual vehicle data. Saved files and demo samples are identified separately.",13,Appearance.color(GarageActivity.this,MUTED),false));
        }
    }
    private void scanPage(LinearLayout page){
        LinearLayout content=wide?row():column();page.addView(content,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout main=column(),side=column();content.addView(main,wide?new LinearLayout.LayoutParams(0,-2,3):new LinearLayout.LayoutParams(-1,-2));
        featureRow(main,"Generic OBD-II","Standard diagnostics profile","Connection",()->navigate(5),false);
        LinearLayout progress=card(main,"");LinearLayout progressRow=row();progressRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView ring=label(demo?"68%":"—",27,demo?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,MUTED),true);ring.setGravity(Gravity.CENTER);GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);circle.setColor(Appearance.color(GarageActivity.this,0xff102634));circle.setStroke(dp(6),demo?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,EDGE));ring.setBackground(circle);ring.setPadding(0,0,0,0);
        progressRow.addView(ring,new LinearLayout.LayoutParams(dp(82),dp(82)));
        LinearLayout text=column();text.addView(label(demo?"Checking supported modules":"Ready for a vehicle scan",18,Appearance.color(GarageActivity.this,INK),true));text.addView(label(demo?"Static demo workflow · no commands sent":"Connect an adapter to begin.",12,Appearance.color(GarageActivity.this,MUTED),false));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(16),0,0,0);progressRow.addView(text,p);progress.addView(progressRow);
        LinearLayout modules=card(main,"MODULE SUPPORT");
        moduleRow(modules,"Engine","Powertrain","Engine, emissions",demo?"Demo only":"Not verified",demo,()->scanner("SCAN"));
        moduleRow(modules,"Fault codes","ABS / Brakes","ABS, ESP, traction control","Not validated",false,()->unsupported("ABS / Brakes"));
        moduleRow(modules,"Info","Airbag / SRS","Airbag, restraints, crash sensors","Not validated",false,()->unsupported("Airbag / SRS"));
        moduleRow(modules,"Garage","Body systems","BCM, lighting, HVAC, comfort","Not validated",false,()->unsupported("Body systems"));
        moduleRow(modules,"Voltage","EV battery","Battery management system","Not validated",false,()->unsupported("EV battery"));
        notice(main,"Availability depends on vehicle, ECU and adapter.");
        addAction(main,"Connect and scan vehicle",()->scanner("SCAN"),true,"scan_connect");
        if(wide){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,2);lp.setMargins(dp(18),0,0,0);content.addView(side,lp);}
        else side=main;
        LinearLayout help=card(side,"READ-ONLY DIAGNOSTICS");
        help.addView(label("Start with the adapter",19,Appearance.color(GarageActivity.this,INK),true));help.addView(label("Only actual vehicle replies can establish supported functions. Enhanced modules are not claimed.",14,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(help,"Read fault codes",()->scanner("FAULT_CODES"),false,"scan_faults");
        addAction(help,demo?"End demo preview":"Preview demo layout",()->{demo=!demo;render();},false,"scan_demo");
    }
    private void liveDataPage(LinearLayout page){
        LinearLayout content=wide?row():column();page.addView(content,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout main=column(),side=column();content.addView(main,wide?new LinearLayout.LayoutParams(0,-2,7):new LinearLayout.LayoutParams(-1,-2));
        String[] names={"Vehicle speed","Engine speed","Coolant","System voltage"};
        String[] icons={"Speed","Engine","Coolant","Voltage"},values={"62","1,840","89","13.8"},units={"km/h","rpm","°C","V"};
        if(wide){LinearLayout metrics=row();main.addView(metrics);for(int i=0;i<4;i++)sensor(metrics,names[i],icons[i],demo?values[i]:"—",units[i],i>0);}
        else for(int r=0;r<2;r++){LinearLayout metrics=row();main.addView(metrics);for(int i=r*2;i<r*2+2;i++)sensor(metrics,names[i],icons[i],demo?values[i]:"—",units[i],i%2==1);}
        LinearLayout chart=card(main,"");LinearLayout chartHeader=row();chartHeader.setGravity(Gravity.CENTER_VERTICAL);
        chartHeader.addView(icon("Engine",Appearance.color(GarageActivity.this,CYAN)),new LinearLayout.LayoutParams(dp(27),dp(27)));spaceHorizontal(chartHeader,10);
        chartHeader.addView(label(chartMetric.equals("RPM")?"Engine speed":chartMetric.equals("Speed")?"Vehicle speed":"Coolant temperature",19,Appearance.color(GarageActivity.this,INK),true),new LinearLayout.LayoutParams(0,-2,1));chart.addView(chartHeader);
        LinearLayout toggle=row();for(String metric:new String[]{"RPM","Speed","Coolant"}){
            Button button=action(metric,()->{chartMetric=metric;render();},chartMetric.equals(metric));button.setTextSize(12);button.setPadding(dp(6),dp(8),dp(6),dp(8));
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(44),1);tp.setMargins(dp(2),dp(6),dp(2),dp(8));toggle.addView(button,tp);
        }chart.addView(toggle);
        chart.addView(label(demo?"DEMO DATA · static illustration":"OFFLINE · no vehicle samples",11,demo?Appearance.color(GarageActivity.this,YELLOW):Appearance.color(GarageActivity.this,MUTED),true));
        chart.addView(new WorkspaceGraphics.Chart(this,demo,chartMetric),new LinearLayout.LayoutParams(-1,dp(wide?224:180)));
        chart.addView(label("Time (seconds ago) · "+(chartMetric.equals("RPM")?"rpm":chartMetric.equals("Speed")?"km/h":"°C"),11,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(main,"Connect to read live data",()->scanner("LIVE"),true,"live_connect");
        featureRow(main,"Record session","Open scanner recording controls","Record",()->scanner("LIVE"),false);
        if(wide){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,3);lp.setMargins(dp(16),0,0,0);content.addView(side,lp);}else side=main;
        LinearLayout overview=card(side,"VEHICLE OVERVIEW");overview.addView(new WorkspaceGraphics.Car(this),new LinearLayout.LayoutParams(-1,dp(wide?112:100)));
        overview.addView(label(demo?"Generic OBD-II · demo":"Generic OBD-II",18,Appearance.color(GarageActivity.this,INK),true));overview.addView(label(demo?"Simulated layout · not this vehicle":"No active vehicle session",12,demo?Appearance.color(GarageActivity.this,YELLOW):Appearance.color(GarageActivity.this,MUTED),false));
        if(!demo)overview.addView(label("Open the scanner dashboard for actual readings and recorded graphs.",13,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(overview,demo?"End demo":"Preview demo layout",()->{demo=!demo;render();},false,"live_demo");
        LinearLayout support=card(side,"MODULE SUPPORT");moduleRow(support,"Engine","Powertrain","Engine / emissions",demo?"Demo":"Not verified",demo,null);
        moduleRow(support,"Fault codes","ABS / SRS","Enhanced coverage","Not validated",false,null);
        LinearLayout lock=card(side,"");iconTitle(lock,"Lock","Write & service functions","Disabled · validated support required",Appearance.color(GarageActivity.this,MUTED));
    }
    private void sensor(LinearLayout row,String name,String kind,String value,String unit,boolean gap){
        LinearLayout tile=column();tile.setBackground(panel(Appearance.color(GarageActivity.this,PANEL)));tile.setPadding(dp(13),dp(13),dp(10),dp(10));tile.setMinimumHeight(dp(112));
        LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);top.addView(icon(kind,Appearance.color(GarageActivity.this,CYAN)),new LinearLayout.LayoutParams(dp(30),dp(30)));spaceHorizontal(top,8);top.addView(label(name,12,Appearance.color(GarageActivity.this,INK),false),new LinearLayout.LayoutParams(0,-2,1));tile.addView(top);
        LinearLayout number=row();number.setGravity(Gravity.BOTTOM);TextView val=label(value,wide?29:30,Appearance.color(GarageActivity.this,INK),true);number.addView(val);TextView u=label(unit,12,Appearance.color(GarageActivity.this,MUTED),false);u.setPadding(dp(5),0,0,dp(11));number.addView(u);tile.addView(number);
        if(demo)tile.addView(label("DEMO",9,Appearance.color(GarageActivity.this,YELLOW),true));
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.setMargins(gap?dp(10):0,0,0,dp(10));row.addView(tile,tp);
        clickable(tile,name+(demo?", demo value "+value+" "+unit:", no vehicle data"),()->{if(demo){chartMetric=kind.equals("Speed")?"Speed":kind.equals("Coolant")?"Coolant":"RPM";render();}else scanner("LIVE");});
    }
    private void faultCodesPage(LinearLayout page){
        LinearLayout c=card(page,"");iconTitle(c,"Fault codes","Fault-code reader","No vehicle codes have been read.",Appearance.color(GarageActivity.this,INK));
        c.addView(label("Read standard emissions-related codes after connecting. An empty offline screen does not mean the vehicle has no faults.",14,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(c,"Connect and read codes",()->scanner("FAULT_CODES"),true,"faults_read");notice(page,"DTC clearing and manufacturer service routines are disabled.");
    }
    private void reportsPage(LinearLayout page){
        LinearLayout card=card(page,"");ImageView report=icon("Reports",Appearance.color(GarageActivity.this,CYAN));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(dp(56),dp(56));rp.gravity=Gravity.CENTER_HORIZONTAL;rp.setMargins(0,dp(14),0,dp(14));card.addView(report,rp);
        TextView title=label("Your diagnostic history",23,Appearance.color(GarageActivity.this,INK),true);title.setGravity(Gravity.CENTER);card.addView(title);
        TextView empty=label("Open a saved scanner session to review recorded readings and fault codes.",14,Appearance.color(GarageActivity.this,MUTED),false);empty.setGravity(Gravity.CENTER);card.addView(empty);
        addAction(card,"Open saved session",()->scanner("REPORTS"),true,"reports_open");
        featureRow(page,"Record a session","Connect and open scanner recording controls","Record",()->scanner("SCAN"),false);
        notice(page,"Saved files are recorded data. Demo samples are never saved as actual vehicle evidence.");
    }
    private void iconTitle(LinearLayout parent,String kind,String title,String subtitle,int color){
        LinearLayout r=row();r.setGravity(Gravity.CENTER_VERTICAL);r.addView(icon(kind,color==Appearance.color(GarageActivity.this,MUTED)?Appearance.color(GarageActivity.this,MUTED):Appearance.color(GarageActivity.this,CYAN)),new LinearLayout.LayoutParams(dp(32),dp(32)));
        LinearLayout text=column();text.addView(label(title,17,color,true));text.addView(label(subtitle,12,Appearance.color(GarageActivity.this,MUTED),false));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(12),0,0,0);r.addView(text,p);parent.addView(r);
    }
    private void featureRow(LinearLayout parent,String title,String subtitle,String kind,Runnable callback,boolean highlight){
        LinearLayout c=card(parent,"");if(highlight){GradientDrawable d=panel(Appearance.color(GarageActivity.this,0xff103043));d.setStroke(dp(1),Appearance.color(GarageActivity.this,0xff279bb5));c.setBackground(d);}
        LinearLayout r=row();r.setGravity(Gravity.CENTER_VERTICAL);r.addView(icon(kind,highlight?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,0xff8ec9e7)),new LinearLayout.LayoutParams(dp(37),dp(37)));
        LinearLayout text=column();text.addView(label(title,19,Appearance.color(GarageActivity.this,INK),true));text.addView(label(subtitle,12,Appearance.color(GarageActivity.this,MUTED),false));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(15),0,dp(7),0);r.addView(text,p);
        r.addView(icon("Chevron",highlight?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,MUTED)),new LinearLayout.LayoutParams(dp(18),dp(18)));c.addView(r);c.setMinimumHeight(dp(80));clickable(c,title,callback);
    }
    private void moduleRow(LinearLayout parent,String kind,String title,String subtitle,String status,boolean verified,Runnable callback){
        LinearLayout row=row();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(10),0,dp(10));row.setMinimumHeight(dp(58));
        row.addView(icon(kind,verified?Appearance.color(GarageActivity.this,0xff9de448):Appearance.color(GarageActivity.this,INK)),new LinearLayout.LayoutParams(dp(26),dp(26)));
        LinearLayout text=column();text.addView(label(title,14,Appearance.color(GarageActivity.this,INK),true));text.addView(label(subtitle,10,Appearance.color(GarageActivity.this,MUTED),false));LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.setMargins(dp(12),0,dp(8),0);row.addView(text,tp);
        TextView badge=pill(status,verified?Appearance.color(GarageActivity.this,0xff9de448):Appearance.color(GarageActivity.this,0xff334654));badge.setTextSize(9);row.addView(badge);
        if(callback!=null){spaceHorizontal(row,8);row.addView(icon("Chevron",Appearance.color(GarageActivity.this,MUTED)),new LinearLayout.LayoutParams(dp(12),dp(12)));clickable(row,title,callback);}
        parent.addView(row);View line=new View(this);line.setBackgroundColor(Appearance.color(GarageActivity.this,0xff253747));parent.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    private void unsupported(String title){new AlertDialog.Builder(this,Appearance.dialogTheme(this)).setTitle(title).setMessage("Enhanced manufacturer support has not been validated. No diagnostic command was sent. Standard OBD-II engine and emissions reads are available through the connected scanner where supported.").setPositiveButton("OK",null).show();}
    private void notice(LinearLayout parent,String text){LinearLayout note=card(parent,"");note.setPadding(dp(12),dp(8),dp(12),dp(8));LinearLayout r=row();r.setGravity(Gravity.CENTER_VERTICAL);r.addView(icon("Info",Appearance.color(GarageActivity.this,CYAN)),new LinearLayout.LayoutParams(dp(19),dp(19)));TextView t=label(text,12,Appearance.color(GarageActivity.this,MUTED),false);t.setPadding(dp(10),dp(3),0,dp(3));r.addView(t,new LinearLayout.LayoutParams(0,-2,1));note.addView(r);}
    private TextView pill(String text,int color){TextView t=label(text,10,color==Appearance.color(GarageActivity.this,YELLOW)||color==Appearance.color(GarageActivity.this,0xff9de448)?Appearance.color(GarageActivity.this,BG):Appearance.color(GarageActivity.this,INK),true);t.setPadding(dp(9),dp(6),dp(9),dp(6));t.setGravity(Gravity.CENTER);GradientDrawable d=panel(color);d.setCornerRadius(dp(9));t.setBackground(d);return t;}
    private ImageView icon(String kind,int color){ImageView v=new ImageView(this);v.setImageDrawable(new WorkspaceGraphics.Icon(kind,color));v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;}
    private Button iconButton(String title,String kind,Runnable callback){Button b=action("",callback,false);b.setContentDescription(title);b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3320d4f0),null,null));WorkspaceGraphics.Icon i=new WorkspaceGraphics.Icon(kind,Appearance.color(GarageActivity.this,MUTED));i.setBounds(0,0,dp(24),dp(24));b.setCompoundDrawables(i,null,null,null);return b;}
    private void clickable(View view,String description,Runnable callback){view.setContentDescription(description);view.setFocusable(true);view.setClickable(true);view.setOnClickListener(v->callback.run());view.setOnFocusChangeListener((v,focus)->{v.setAlpha(1f);v.setBackground(focus?panel(Appearance.color(GarageActivity.this,0xff24566b)):null);});}
    private void spaceHorizontal(LinearLayout row,int width){View v=new View(this);row.addView(v,new LinearLayout.LayoutParams(dp(width),1));}
    private void showMore() {
        String[] labels={TABS[5],TABS[3],TABS[6],TABS[7],"CAN Listener","Signal Finder","Controller mapping",getString(R.string.appearance_title)};
        int[] pages={5,3,6,7};
        new AlertDialog.Builder(this,Appearance.dialogTheme(this))
            .setTitle("Settings & tools")
            .setItems(labels,(dialog,which)->{if(which==7){Appearance.showChooser(this);return;}if(which==6){controllerMapping();return;}if(which>=4){startActivity(new Intent(this,CanWorkspaceActivity.class).putExtra("tab",which-4));return;}selected=pages[which];render();})
            .show();
    }
    private void connection(LinearLayout page) {
        LinearLayout adapter=card(page,"ADAPTER STATUS");
        iconTitle(adapter,"Connection","Choose your adapter","Select one transport to start a session.",Appearance.color(GarageActivity.this,INK));
        adapterStatus=label(adapterSummary(),14,Appearance.color(GarageActivity.this,MUTED),false);adapter.addView(adapterStatus);
        featureRow(page,"Bluetooth OBD adapters","Paired adapters · Classic discovery · BLE","Radio",()->startActivity(new Intent(this,BluetoothConnectionActivity.class)),true);
        featureRow(page,"USB adapter","Inspect USB interface and permission","Connection",this::bridge,false);
        featureRow(page,"Open diagnostic scanner","Select transport and read vehicle replies","Scan",this::scanner,false);
        notice(page,"Discovery is not a connection. No commands are sent from this workspace.");
        LinearLayout info=card(page,"COMPATIBILITY");
        info.addView(label("ELM327 / STN-style adapters",18,Appearance.color(GarageActivity.this,INK),true));
        info.addView(label("Adapter identity and vehicle replies must be verified before compatibility can be claimed. TOPDON USB compatibility is still unverified.",14,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(info,"Connection details",()->new AlertDialog.Builder(this,Appearance.dialogTheme(this))
            .setTitle("Connection details")
            .setMessage("USB enumeration and Bluetooth radio status are independent of a diagnostic session. The scanner checks the adapter identity before permitted read-only requests. DTC clearing, coding and actuator commands are blocked. Earlier TOPDON testing did not return an ELM identity.")
            .setPositiveButton("OK",null).show(),false,"connection_details");
    }
    private void references(LinearLayout page) {
        LinearLayout c=card(page,"PRIMARY RESOURCES");
        c.addView(label("Research, not installed coverage",22,Appearance.color(GarageActivity.this,INK),true));
        c.addView(label("BYD, Haval, MG and Geely model references are included alongside UDS/ODX research. Brand selection does not activate manufacturer support.",16,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(c,"Browse research resources",this::resources,true,"browse_resources");
        addAction(c,"TOPDON official coverage",()->open("https://www.topdon.com/pages/vehicle-coverage"),false,"official_coverage");
        addAction(c,"Project source & documentation",()->open("https://github.com/mrfantest2/Fantest-AutoDiag"),false,"project_source");
    }
    private void about(LinearLayout page) {
        LinearLayout c=card(page,"OPEN SOURCE");
        c.addView(label("Fantest AutoDiag",24,Appearance.color(GarageActivity.this,INK),true));
        c.addView(label(getString(R.string.app_version),13,Appearance.color(GarageActivity.this,CYAN),true));
        c.addView(label("Derived from AndrOBD V2.7.10 by fr3ts0n and contributors, GPL-3.0. Original engine, copyright and licence are retained. Complete corresponding source is available in the project repository.",16,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(c,"Source & GPL licence",()->open("https://github.com/mrfantest2/Fantest-AutoDiag"),true,"about_source");
        addAction(c,"AndrOBD upstream",()->open("https://github.com/fr3ts0n/AndrOBD"),false,"about_upstream");
        // CaracalTech Motors (caracaltechmotors.com) 2026-10-25: modification notice (GPL-3.0 section 5a)
        c.addView(label("Read-only safety guard on all adapter transports and DBC signal decoder revised by CaracalTech Motors, 25 Oct 2026.",16,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(c,"CaracalTech Motors",()->open("https://caracaltechmotors.com"),false,"about_caracaltech");
        LinearLayout status=card(page,"ENGINEERING CHECKPOINT");
        status.addView(label("Responsive workspace preview. Live vehicle compatibility, enhanced coding, flashing and frame-time performance are not verified.",16,Appearance.color(GarageActivity.this,MUTED),false));
    }
    private void scanner(){scanner("SCAN");}
    private void scanner(String page){
        Intent intent=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        intent.putExtra(ScannerLaunch.EXTRA_PAGE,page);
        startActivity(intent);
    }
    private void bridge(){
        startActivity(new Intent(this,com.fr3ts0n.ecu.gui.androbd.usb.UsbDiagnosticsActivity.class));
    }
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private GradientDrawable panel(int color) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);if(color==Appearance.color(GarageActivity.this,PANEL)){d.setColors(new int[]{Appearance.color(GarageActivity.this,0xff192a39),Appearance.color(GarageActivity.this,0xff111f2c)});d.setOrientation(GradientDrawable.Orientation.TL_BR);}d.setCornerRadius(dp(14));d.setStroke(dp(1),Appearance.color(GarageActivity.this,EDGE));return d;
    }
    private TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(2),0,dp(5));
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private LinearLayout.LayoutParams spaced(){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(compactScreen()?2:6),0,dp(compactScreen()?2:6));return p;
    }
    private LinearLayout card(LinearLayout parent,String title){
        LinearLayout c=column();c.setPadding(dp(compactScreen()?8:14),dp(compactScreen()?4:12),dp(compactScreen()?8:14),dp(compactScreen()?4:12));c.setBackground(panel(Appearance.color(GarageActivity.this,PANEL)));
        parent.addView(c,spaced());if(!title.isEmpty())c.addView(label(title,11,Appearance.color(GarageActivity.this,CYAN),true));return c;
    }
    private Button action(String text,Runnable callback,boolean primary){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(14);
        b.setTextColor(primary?Appearance.color(GarageActivity.this,BG):Appearance.color(GarageActivity.this,INK));
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x4420d4f0),panel(primary?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,0xff203347)),null));
        b.setOnFocusChangeListener((v,focused)->{v.setAlpha(1f);v.setElevation(dp(focused?8:0));v.setScaleX(focused?.97f:1f);b.setTextColor(focused?Appearance.color(GarageActivity.this,INK):primary?Appearance.color(GarageActivity.this,BG):Appearance.color(GarageActivity.this,INK));b.setBackground(panel(focused?Appearance.color(GarageActivity.this,0xff24566b):primary?Appearance.color(GarageActivity.this,CYAN):Appearance.color(GarageActivity.this,0xff203347)));});
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(12),dp(10),dp(12),dp(10));
        b.setOnClickListener(v->callback.run());return b;
    }
    private void addAction(LinearLayout c,String text,Runnable callback,boolean primary,String id){
        Button b=action(text,callback,primary);b.setContentDescription(text);c.addView(b,spaced());
    }
    private void spacer(LinearLayout c,int height){View v=new View(this);c.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
    private void chooseVehiclePhoto(){
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{startActivityForResult(pick,1401);}catch(ActivityNotFoundException e){Toast.makeText(this,"No image picker available",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=1401||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            String previous=prefs.getString("photo_uri","");
            prefs.edit().putString("photo_uri",uri.toString()).apply();
            if(!previous.isEmpty()&&!previous.equals(uri.toString()))try{getContentResolver().releasePersistableUriPermission(Uri.parse(previous),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            render();
        }catch(SecurityException e){Toast.makeText(this,"Photo access could not be retained; choose another image",Toast.LENGTH_LONG).show();}
    }
    private void cancelPhotoLoads(){
        photoGeneration++;
        for(java.util.concurrent.Future<?> task:photoLoads)task.cancel(true);
        photoLoads.clear();
    }
    private View vehiclePhoto(){
        String saved=prefs.getString("photo_uri","");
        TextView empty=label(saved.isEmpty()?"Vehicle photo\nnot selected":"Loading vehicle photo",13,Appearance.color(GarageActivity.this,MUTED),false);
        empty.setGravity(Gravity.CENTER);empty.setBackground(panel(Appearance.color(GarageActivity.this,PANEL)));
        if(saved.isEmpty())return empty;
        FrameLayout holder=new FrameLayout(this);
        holder.addView(empty,new FrameLayout.LayoutParams(-1,-1));
        final int generation=photoGeneration;
        final android.content.ContentResolver resolver=getContentResolver();
        photoLoads.add(photoWorker.submit(()->{
            android.graphics.Bitmap bitmap;
            try{bitmap=VehiclePhotoLoader.decode(resolver,Uri.parse(saved));}
            catch(java.io.IOException|RuntimeException e){bitmap=null;}
            final android.graphics.Bitmap loaded=bitmap;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||generation!=photoGeneration){
                    if(loaded!=null)loaded.recycle();
                    return;
                }
                if(loaded==null){empty.setText("Photo unavailable\nChoose another image");return;}
                ImageView photo=new ImageView(this);photo.setImageBitmap(loaded);
                photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
                photo.setContentDescription("Selected vehicle photograph");
                holder.removeAllViews();holder.addView(photo,new FrameLayout.LayoutParams(-1,-1));
            });
        }));
        return holder;
    }
    private void refresh(){
        if(profile!=null){
            String make=prefs.getString("make","Generic OBD-II"),model=prefs.getString("model","");
            profile.setText((make.trim().isEmpty()?"Generic OBD-II":make)
                +(model.trim().isEmpty()?"":" "+model));
        }
    }
     void vehicle(){LinearLayout f=new LinearLayout(this);f.setOrientation(android.widget.LinearLayout.VERTICAL);f.setPadding(dp(20),0,dp(20),0);
  AutoCompleteTextView make=new AutoCompleteTextView(this);make.setHint("Brand");make.setText(prefs.getString("make","Generic OBD-II"));make.setThreshold(0);make.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_dropdown_item_1line,brands));make.setOnClickListener(v->make.showDropDown());make.setTextColor(Appearance.color(GarageActivity.this,INK));make.setHintTextColor(Appearance.color(GarageActivity.this,MUTED));f.addView(make);
  AutoCompleteTextView model=new AutoCompleteTextView(this);model.setHint("Model / engine / variant");model.setText(prefs.getString("model",""));model.setTextColor(Appearance.color(GarageActivity.this,INK));model.setHintTextColor(Appearance.color(GarageActivity.this,MUTED));f.addView(model);
      model.setThreshold(0);
    final VehicleCatalogue catalogue;
    try(java.io.Reader input=new java.io.InputStreamReader(getAssets().open("vehicle_catalogue.tsv"),java.nio.charset.StandardCharsets.UTF_8)){catalogue=new VehicleCatalogue(input);}
    catch(java.io.IOException e){Toast.makeText(this,"Catalogue unavailable; manual profile still available",Toast.LENGTH_LONG).show();return;}
    Runnable updateModels=()->model.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_dropdown_item_1line,catalogue.models(make.getText().toString().trim())));
    updateModels.run();
    make.setOnItemClickListener((parent,view,position,id)->{model.setText("");updateModels.run();});
    model.setOnClickListener(v->{updateModels.run();model.showDropDown();});
    f.addView(label(catalogue.size()+" offline model names · US-market vPIC index. Global coverage is partial; manual entries welcome. Year and diagnostic support are not inferred.",12,Appearance.color(GarageActivity.this,MUTED),false));
    EditText year=new EditText(this);year.setHint("Model year");year.setInputType(2);year.setText(prefs.getString("year",""));year.setTextColor(Appearance.color(GarageActivity.this,INK));year.setHintTextColor(Appearance.color(GarageActivity.this,MUTED));f.addView(year);
  new AlertDialog.Builder(this,Appearance.dialogTheme(this)).setTitle("Vehicle profile").setView(f).setPositiveButton("Save",(d,w)->{prefs.edit().putString("make",make.getText().toString().trim()).putString("model",model.getText().toString().trim()).putString("year",year.getText().toString().trim()).apply();render();}).setNegativeButton("Cancel",null).show();}
 void resources(){String[] labels={"AndrOBD · integrated standard OBD engine","BYD Atto 3 · OBDb model resource","BYD Dolphin Mini · OBDb model resource","Haval H6 HEV · OBDb model resource","MG EV · OVMS reference","Geely EX5 · read-only UDS research","UDS / KWP · integration candidate","ODX definitions · integration candidate","TOPDON official vehicle/function coverage"};
  String[] urls={"https://github.com/fr3ts0n/AndrOBD","https://github.com/OBDb/BYD-Atto-3","https://github.com/OBDb/BYD-Dolphin-Mini","https://github.com/OBDb/Haval-H6-HEV","https://docs.openvehicles.com/en/latest/components/vehicle_mgev/docs/index.html","https://github.com/aciseau/geely-ex5-obd-mqtt-gateway","https://github.com/rnd-ash/ecu_diagnostics","https://github.com/mercedes-benz/odxtools","https://www.topdon.com/pages/vehicle-coverage"};
  new AlertDialog.Builder(this,Appearance.dialogTheme(this)).setTitle("References · not tested coverage").setItems(labels,(d,w)->open(urls[w])).setNegativeButton("Close",null).show();}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,url,Toast.LENGTH_LONG).show();}}

 @Override public boolean onKeyDown(int key,KeyEvent event){
  boolean pad=(event.getSource()&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD;
  if(!pad)return super.onKeyDown(key,event);
  boolean swap=getSharedPreferences("autodiag_controller",0).getBoolean("swap_ab",false);
  int confirm=swap?KeyEvent.KEYCODE_BUTTON_B:KeyEvent.KEYCODE_BUTTON_A;
  int back=swap?KeyEvent.KEYCODE_BUTTON_A:KeyEvent.KEYCODE_BUTTON_B;
  if(key==confirm){if(event.getRepeatCount()==0){View focused=getCurrentFocus();if(focused!=null)focused.performClick();}return true;}
  if(key==back){if(event.getRepeatCount()==0)onBackPressed();return true;}
  if(key==KeyEvent.KEYCODE_BUTTON_L1||key==KeyEvent.KEYCODE_BUTTON_R1){if(event.getRepeatCount()==0){navigate((selected+(key==KeyEvent.KEYCODE_BUTTON_R1?1:TABS.length-1))%TABS.length);}return true;}
  return super.onKeyDown(key,event);
 }

    private void controllerMapping(){
        boolean swap=getSharedPreferences("autodiag_controller",0).getBoolean("swap_ab",false);
        new AlertDialog.Builder(this).setTitle("Controller · D-pad focus / L1-R1 pages")
            .setSingleChoiceItems(new String[]{"A confirm / B back","B confirm / A back"},swap?1:0,(dialog,which)->{
                getSharedPreferences("autodiag_controller",0).edit().putBoolean("swap_ab",which==1).apply();dialog.dismiss();
            }).setNegativeButton("Close",null).show();
    }
    private void compactGarage(LinearLayout page){
        LinearLayout grid=row();grid.setGravity(Gravity.TOP);page.addView(grid);
        LinearLayout left=column(),right=column();
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(0,0,dp(8),0);grid.addView(left,lp);
        grid.addView(right,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout vehicle=card(left,"VEHICLE");
        profile=label("",16,Appearance.color(GarageActivity.this,INK),true);vehicle.addView(profile);refresh();
        vehicle.addView(label(prefs.getString("year","")+" · support unverified",11,Appearance.color(GarageActivity.this,MUTED),false));
        addAction(vehicle,"Choose vehicle",this::vehicle,false,"choose_vehicle");
        addAction(vehicle,"Vehicle scan",()->navigate(1),true,"open_scan");
        LinearLayout connection=card(right,"CONNECTION");
        adapterStatus=label(adapterSummary(),11,Appearance.color(GarageActivity.this,MUTED),false);connection.addView(adapterStatus);
        addAction(connection,"Connect adapter",()->navigate(5),true,"open_connection");
        addAction(right,"Vehicle photo",this::chooseVehiclePhoto,false,"choose_photo");
        LinearLayout tools=row();actionPair(tools,"CAN Listener",0);actionPair(tools,"Signal Finder",1);page.addView(tools);
        page.addView(label("D-pad navigate · A/B select/back · L/R pages · read-only",10,Appearance.color(GarageActivity.this,MUTED),false));
    }
    private void actionPair(LinearLayout row,String title,int tab){
        Button b=action(title,()->startActivity(new Intent(this,CanWorkspaceActivity.class).putExtra("tab",tab)),false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(3),dp(4),dp(3),dp(4));row.addView(b,lp);
    }

}
