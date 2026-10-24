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
    private static final int BG=0xff0b1420, PANEL=0xff152335, EDGE=0xff2a4055;
    private static final int INK=0xfff3f7fc, MUTED=0xff9fb0c4, CYAN=0xff20d4f0;
    private static final String[] TABS={"Garage","Scan","Live data","Fault codes","Reports","Connection","Resources","About"};
    private android.content.SharedPreferences prefs;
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
        super.onCreate(state);
        prefs=getSharedPreferences("fantest_vehicle",0);
        selected=state==null?0:state.getInt("selected",0);
        if(selected<0||selected>=TABS.length) selected=0;
        if(Build.VERSION.SDK_INT<35) {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(BG);
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
        if(Build.VERSION.SDK_INT>=33) tabBackCallback=()->{selected=0;render();};
        render();
    }
    @Override protected void onResume() {
        super.onResume();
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
        if(railStatus!=null) railStatus.setText("ADAPTER\n"+status);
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
        super.onSaveInstanceState(state);
    }
    @Override public void onBackPressed() {
        if(selected!=0){selected=0;render();} else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if(Build.VERSION.SDK_INT>=33 && backRegistered)
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(tabBackCallback);
        super.onDestroy();
    }
    private void render() {
        if(Build.VERSION.SDK_INT>=33) {
            if(backRegistered) getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(tabBackCallback);
            backRegistered=selected!=0;
            if(backRegistered) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,tabBackCallback);
        }
        profile=null;adapterStatus=null;railStatus=null;
        wide=getResources().getConfiguration().screenWidthDp>=840
            && getResources().getConfiguration().fontScale<=1.3f;
        LinearLayout root=column();
        root.setBackgroundColor(BG);
        setContentView(root);
        if(Build.VERSION.SDK_INT>=35) {
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
                androidx.core.graphics.Insets bars=insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
                return insets;
            });
            root.post(()->androidx.core.view.ViewCompat.requestApplyInsets(root));
        }
        LinearLayout body=row();
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(wide) {
            ScrollView railScroll=new ScrollView(this);railScroll.setFillViewport(true);
            LinearLayout rail=column();
            rail.setPadding(dp(12),dp(24),dp(12),dp(16));
            rail.setBackgroundColor(0xff101d2b);
            rail.addView(label("FANTEST",23,INK,true));
            rail.addView(label("AUTODIAG",13,CYAN,true));
            spacer(rail,24);
            for(int i=0;i<TABS.length;i++) addNavigation(rail,i,false);
            spacer(rail,24);
            railStatus=label("ADAPTER\n"+adapterSummary(),13,MUTED,false);
            rail.addView(railStatus);
            railScroll.addView(rail);
            body.addView(railScroll,new LinearLayout.LayoutParams(dp(184),-1));
        }
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page=column();
        int gutter=dp(wide?24:16);
        page.setPadding(gutter,dp(20),gutter,dp(24));
        scroll.addView(page);
        body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
        page.addView(label("FANTEST / AUTODIAG",12,CYAN,true));
        page.addView(label(TABS[selected].equals("Garage")?"Your garage":TABS[selected],28,INK,true));
        page.addView(label("Vehicle diagnostics · "+getString(R.string.app_version),13,MUTED,false));
        spacer(page,16);
        if(selected==0) garage(page);
        else if(selected==1) scanPage(page);
        else if(selected==2) liveDataPage(page);
        else if(selected==3) faultCodesPage(page);
        else if(selected==4) reportsPage(page);
        else if(selected==5) connection(page);
        else if(selected==6) references(page);
        else about(page);
        if(!wide) {
            LinearLayout bottom=row();
            bottom.setPadding(dp(4),dp(4),dp(4),dp(4));
            bottom.setBackgroundColor(0xff101d2b);
            for(int i:new int[]{0,1,4}) addNavigation(bottom,i,true);
            Button more=action("More",this::showMore,selected==2||selected==3||selected>=5);
            more.setContentDescription("More destinations");
            more.setTextSize(12);more.setPadding(dp(3),dp(10),dp(3),dp(10));
            bottom.addView(more,new LinearLayout.LayoutParams(0,-2,1));
            root.addView(bottom,new LinearLayout.LayoutParams(-1,-2));
        }
    }
    private void addNavigation(LinearLayout parent,int index,boolean compact) {
        Button b=action(TABS[index],()->{selected=index;render();},selected==index);
        b.setContentDescription(TABS[index]);
        b.setSelected(selected==index);
        if(compact) {
            b.setTextSize(12);
            b.setPadding(dp(3),dp(10),dp(3),dp(10));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMargins(dp(2),0,dp(2),0);
            parent.addView(b,lp);
        } else parent.addView(b,spaced());
    }
    private void garage(LinearLayout page) {
        LinearLayout content=wide?row():column();
        page.addView(content,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout primary=column(), details=column();
        if(wide) {
            content.addView(primary,new LinearLayout.LayoutParams(0,-2,3));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,2);
            lp.setMargins(dp(20),0,0,0);
            content.addView(details,lp);
        } else {
            content.addView(primary,new LinearLayout.LayoutParams(-1,-2));
            content.addView(details,new LinearLayout.LayoutParams(-1,-2));
        }
        LinearLayout car=card(primary,"YOUR VEHICLE");
        LinearLayout hero=row();
        ImageView carIcon=new ImageView(this);carIcon.setImageResource(R.drawable.ic_workspace_car);carIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.addView(carIcon,new LinearLayout.LayoutParams(dp(96),dp(64)));
        profile=label("",21,INK,true);LinearLayout.LayoutParams heroText=new LinearLayout.LayoutParams(0,-2,1);heroText.setMargins(dp(12),0,0,0);hero.addView(profile,heroText);car.addView(hero);refresh();
        car.addView(label("Saved on this device · compatibility checked separately",14,MUTED,false));
        addAction(car,"Choose vehicle profile",this::vehicle,false,"choose_vehicle");
        LinearLayout adapter=card(primary,"ADAPTER");
        adapterStatus=label(adapterSummary(),18,INK,true);adapter.addView(adapterStatus);
        adapter.addView(label("USB and Bluetooth radio state are shown separately. Radio or device discovery does not mean an adapter or vehicle is connected.",15,MUTED,false));
        addAction(adapter,"Connection tools",()->{selected=1;render();},true,"open_connection");
        LinearLayout scan=card(primary,"DIAGNOSTICS");
        scan.addView(label("Read, graph and diagnose",22,INK,true));
        scan.addView(label("Live data, fault codes, readiness and recordings. Available functions depend on the vehicle and adapter.",15,MUTED,false));
        addAction(scan,"Open diagnostic scanner",this::scanner,true,"open_scanner");
        LinearLayout support=card(details,"VEHICLE SUPPORT");
        support.addView(label("Standard OBD-II",21,INK,true));
        support.addView(label("Compatibility not yet validated\n\nABS / SRS · Not validated\nBody / EV · Not validated\nManufacturer service functions · Unavailable",15,MUTED,false));
        LinearLayout write=card(details,"WRITE & SERVICE");
        write.addView(label("Validated support required",20,INK,true));
        write.addView(label("This project build is read-only. DTC clearing, actuator tests, coding and firmware writing are disabled. Manufacturer service support is not verified.",15,MUTED,false));
        LinearLayout data=card(details,"SESSION DATA");
        data.addView(label("No live session verified",20,INK,true));
        data.addView(label("No sample readings are presented as live vehicle data. Recording and saved-file replay are available inside the scanner.",15,MUTED,false));
    }
    private void scanPage(LinearLayout page) {
        LinearLayout c=card(page,"SCAN WORKSPACE");
        c.addView(label("Start with a verified adapter",22,INK,true));
        c.addView(label("No vehicle session is active. Connect an adapter to open the scanner. Vehicle data appears only when the adapter and vehicle return it.",16,MUTED,false));
        addAction(c,"Connect adapter",()->scanner("SCAN"),true,"scan_connect");
        LinearLayout shortcuts=card(page,"READ ONLY SHORTCUTS");
        shortcuts.addView(label("Open a specific scanner view after connection",18,INK,true));
        addAction(shortcuts,"Live data",()->scanner("LIVE"),false,"scan_live");
        addAction(shortcuts,"Read fault codes",()->scanner("FAULT_CODES"),false,"scan_faults");
    }
    private void liveDataPage(LinearLayout page) {
        LinearLayout c=card(page,"LIVE OBD DATA");
        c.addView(label("Waiting for a vehicle session",22,INK,true));
        c.addView(label("Live readings are not available until a supported adapter connects to a vehicle. Demo mode, when selected in the scanner, is simulated and is not vehicle telemetry.",16,MUTED,false));
        addAction(c,"Connect and open live data",()->scanner("LIVE"),true,"live_connect");
        addAction(c,"Choose adapter type",()->{selected=5;render();},false,"live_connection");
        LinearLayout note=card(page,"SUPPORTED VIEW");
        note.addView(label("The scanner uses standard OBD-II service data and supports list, graph and dashboard views. Availability depends on the ECU and adapter.",16,MUTED,false));
    }
    private void faultCodesPage(LinearLayout page) {
        LinearLayout c=card(page,"READ FAULT CODES");
        c.addView(label("Read current OBD-II codes",22,INK,true));
        c.addView(label("This shortcut requests standard emissions-related codes. It does not clear codes or run manufacturer service routines.",16,MUTED,false));
        addAction(c,"Connect and read codes",()->scanner("FAULT_CODES"),true,"faults_read");
        LinearLayout note=card(page,"VEHICLE SUPPORT");
        note.addView(label("ABS, airbag, body and enhanced manufacturer code coverage has not been validated for this project.",16,MUTED,false));
    }
    private void reportsPage(LinearLayout page) {
        LinearLayout c=card(page,"SAVED SCANNER SESSIONS");
        c.addView(label("Review a recorded session",22,INK,true));
        c.addView(label("Saved files can be opened in the original scanner. No vehicle data is stored in this workspace until you save a recording.",16,MUTED,false));
        addAction(c,"Open a saved session",()->scanner("REPORTS"),true,"reports_open");
        addAction(c,"Open scanner to record data",()->scanner("SCAN"),false,"reports_record");
        LinearLayout note=card(page,"REPORT CONTENT");
        note.addView(label("Reports reflect the data recorded by the adapter and vehicle. No sample vehicle readings are generated here.",16,MUTED,false));
    }
    private void showMore() {
        String[] labels={TABS[2],TABS[3],TABS[5],TABS[6],TABS[7]};
        int[] pages={2,3,5,6,7};
        new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("More destinations")
            .setItems(labels,(dialog,which)->{selected=pages[which];render();})
            .show();
    }
    private void connection(LinearLayout page) {
        LinearLayout c=card(page,"START A CONNECTION");
        c.addView(label("Identify the adapter first",22,INK,true));
        c.addView(label("Select a supported connection in the scanner. A saved profile or an open app does not establish a diagnostic connection.",16,MUTED,false));
        addAction(c,"Open diagnostic scanner",this::scanner,true,"connection_scanner");
        c.addView(label(adapterSummary(),15,MUTED,false));
        addAction(c,"Bluetooth OBD adapters",()->startActivity(new Intent(this,BluetoothConnectionActivity.class)),true,"open_bluetooth");
        addAction(c,"Built-in USB diagnostics",this::bridge,false,"open_usb_bridge");
        LinearLayout evidence=card(page,"TOPDON CHECKPOINT · STEAM DECK");
        evidence.addView(label("USB interface claim and restoration passed in earlier diagnostics. The adapter returned no ELM identity at four baud rates. USB enumeration alone does not establish diagnostic compatibility.",16,MUTED,false));
        evidence.addView(label("Live vehicle reads / writes: not verified",16,0xffffc857,true));
        LinearLayout next=card(page,"NEXT CONNECTION CHECK");
        next.addView(label("Confirm the exact TOPDON product, vehicle model/year/engine and powered vehicle connection. Keep diagnostics read-only until the transport and vehicle identity are verified.",16,MUTED,false));
    }
    private void references(LinearLayout page) {
        LinearLayout c=card(page,"PRIMARY RESOURCES");
        c.addView(label("Research, not installed coverage",22,INK,true));
        c.addView(label("BYD, Haval, MG and Geely model references are included alongside UDS/ODX research. Brand selection does not activate manufacturer support.",16,MUTED,false));
        addAction(c,"Browse research resources",this::resources,true,"browse_resources");
        addAction(c,"TOPDON official coverage",()->open("https://www.topdon.com/pages/vehicle-coverage"),false,"official_coverage");
        addAction(c,"Project source & documentation",()->open("https://github.com/mrfantest2/Fantest-AutoDiag"),false,"project_source");
    }
    private void about(LinearLayout page) {
        LinearLayout c=card(page,"OPEN SOURCE");
        c.addView(label("Fantest AutoDiag",24,INK,true));
        c.addView(label("Derived from AndrOBD V2.7.10 by fr3ts0n and contributors, GPL-3.0. Original engine, copyright and licence are retained. Complete corresponding source is available in the project repository.",16,MUTED,false));
        addAction(c,"Source & GPL licence",()->open("https://github.com/mrfantest2/Fantest-AutoDiag"),true,"about_source");
        addAction(c,"AndrOBD upstream",()->open("https://github.com/fr3ts0n/AndrOBD"),false,"about_upstream");
        LinearLayout status=card(page,"ENGINEERING CHECKPOINT");
        status.addView(label("Responsive workspace preview. Live vehicle compatibility, enhanced coding, flashing and frame-time performance are not verified.",16,MUTED,false));
    }
    private void scanner(){scanner("SCAN");}
    private void scanner(String page){
        Intent intent=new Intent(this,MainActivity.class);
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
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));d.setStroke(dp(1),EDGE);return d;
    }
    private TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(4),0,dp(8));
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private LinearLayout.LayoutParams spaced(){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));return p;
    }
    private LinearLayout card(LinearLayout parent,String title){
        LinearLayout c=column();c.setPadding(dp(18),dp(16),dp(18),dp(16));c.setBackground(panel(PANEL));
        parent.addView(c,spaced());c.addView(label(title,12,CYAN,true));return c;
    }
    private Button action(String text,Runnable callback,boolean primary){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(15);
        b.setTextColor(primary?BG:INK);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x4420d4f0),panel(primary?CYAN:0xff203347),null));
        b.setOnFocusChangeListener((v,focused)->v.setAlpha(focused?.75f:1f));
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(12),dp(12),dp(12),dp(12));
        b.setOnClickListener(v->callback.run());return b;
    }
    private void addAction(LinearLayout c,String text,Runnable callback,boolean primary,String id){
        Button b=action(text,callback,primary);b.setContentDescription(text);c.addView(b,spaced());
    }
    private void spacer(LinearLayout c,int height){View v=new View(this);c.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
    private void refresh(){
        if(profile!=null){
            String make=prefs.getString("make","Generic OBD-II"),model=prefs.getString("model","");
            profile.setText((make.trim().isEmpty()?"Generic OBD-II":make)+"\n"
                +(model.trim().isEmpty()?"Choose model / engine":model)+" "+prefs.getString("year",""));
        }
    }
     void vehicle(){LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(20),0,dp(20),0);
  AutoCompleteTextView make=new AutoCompleteTextView(this);make.setHint("Brand");make.setText(prefs.getString("make","Generic OBD-II"));make.setThreshold(0);make.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_dropdown_item_1line,brands));make.setOnClickListener(v->make.showDropDown());make.setTextColor(INK);make.setHintTextColor(MUTED);f.addView(make);
  EditText model=new EditText(this);model.setHint("Model / engine / variant");model.setText(prefs.getString("model",""));model.setTextColor(INK);model.setHintTextColor(MUTED);f.addView(model);
  EditText year=new EditText(this);year.setHint("Model year");year.setInputType(2);year.setText(prefs.getString("year",""));year.setTextColor(INK);year.setHintTextColor(MUTED);f.addView(year);
  new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("Vehicle profile").setView(f).setPositiveButton("Save",(d,w)->{prefs.edit().putString("make",make.getText().toString().trim()).putString("model",model.getText().toString().trim()).putString("year",year.getText().toString().trim()).apply();refresh();}).setNegativeButton("Cancel",null).show();}
 void resources(){String[] labels={"AndrOBD · integrated standard OBD engine","BYD Atto 3 · OBDb model resource","BYD Dolphin Mini · OBDb model resource","Haval H6 HEV · OBDb model resource","MG EV · OVMS reference","Geely EX5 · read-only UDS research","UDS / KWP · integration candidate","ODX definitions · integration candidate","TOPDON official vehicle/function coverage"};
  String[] urls={"https://github.com/fr3ts0n/AndrOBD","https://github.com/OBDb/BYD-Atto-3","https://github.com/OBDb/BYD-Dolphin-Mini","https://github.com/OBDb/Haval-H6-HEV","https://docs.openvehicles.com/en/latest/components/vehicle_mgev/docs/index.html","https://github.com/aciseau/geely-ex5-obd-mqtt-gateway","https://github.com/rnd-ash/ecu_diagnostics","https://github.com/mercedes-benz/odxtools","https://www.topdon.com/pages/vehicle-coverage"};
  new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("References · not tested coverage").setItems(labels,(d,w)->open(urls[w])).setNegativeButton("Close",null).show();}
 void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,url,Toast.LENGTH_LONG).show();}}

}
