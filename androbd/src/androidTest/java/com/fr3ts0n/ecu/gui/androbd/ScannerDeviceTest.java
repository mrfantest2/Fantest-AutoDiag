package com.fr3ts0n.ecu.gui.androbd;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static org.junit.Assume.*;
import java.io.*;
import java.util.*;

@RunWith(AndroidJUnit4.class)
public class ScannerDeviceTest {
 private final Instrumentation instrument=InstrumentationRegistry.getInstrumentation();
 private final UiAutomation ui=instrument.getUiAutomation();
 private final List<String> evidence=new ArrayList<>();
 private File out;
 private AccessibilityNodeInfo root(){
  AccessibilityNodeInfo r=ui.getRootInActiveWindow();
  assumeTrue("Device must be unlocked and AutoDiag must own the foreground",r!=null&&"win.fantest.autodiag".contentEquals(r.getPackageName()));
  return r;
 }
 private boolean click(String text){
  AccessibilityNodeInfo r=root();
  for(AccessibilityNodeInfo node:r.findAccessibilityNodeInfosByText(text)){
   if(node.getText()!=null&&text.equalsIgnoreCase(node.getText().toString())&&node.isEnabled()){
    AccessibilityNodeInfo target=node;
    while(target!=null&&!target.isClickable())target=target.getParent();
    if(target!=null&&target.performAction(AccessibilityNodeInfo.ACTION_CLICK)){SystemClock.sleep(250);return true;}
   }
  }
  return false;
 }
 private void tap(String text){assertTrue("Action not available: "+text,click(text));evidence.add("Tapped "+text);}
 private void collect(AccessibilityNodeInfo n,StringBuilder text){
  if(n==null)return;if(n.getText()!=null)text.append(n.getText()).append('\n');
  for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),text);
 }
 private String capture(String name)throws Exception{
  StringBuilder text=new StringBuilder();collect(root(),text);
  try(FileWriter writer=new FileWriter(new File(out,name+".txt"))){writer.write(text.toString());}
  Bitmap image=ui.takeScreenshot();assertNotNull(image);
  try(FileOutputStream stream=new FileOutputStream(new File(out,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,stream);}image.recycle();
  evidence.add("Captured "+name);return text.toString();
 }
 @Test public void scannerNavigationAndExplicitSimulation() throws Exception{
  out=new File(instrument.getTargetContext().getExternalFilesDir(null),"cp010-qa");assertTrue(out.exists()||out.mkdirs());
  Intent intent=new Intent(instrument.getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(intent)){
   final Map<String,Object> before=new HashMap<>();
   scenario.onActivity(a->{assumeTrue("Existing adapter session must be preserved",a.scannerSource().equals("OFFLINE / CACHED"));before.putAll(MainActivity.prefs.getAll());});
   try{
    SystemClock.sleep(500);
    assertTrue(capture("scanner-offline").contains("OFFLINE / CACHED"));
    for(String view:new String[]{"Live data","Vehicle info","Fault codes","Freeze frame","Live data"}){tap(view);assertFalse(capture(view.replace(' ','-').toLowerCase()).contains("\nnull\n"));}
    tap("All readings");capture("all-readings");tap("Dashboard");capture("dashboard");
    tap("Session");tap("Start simulated session");capture("simulation-confirmation");tap("Start simulation");
    long deadline=SystemClock.uptimeMillis()+10000;boolean numeric=false;
    while(SystemClock.uptimeMillis()<deadline){
     // Simulator can offer a synthetic ECU choice. Choosing it never reaches hardware.
     AccessibilityNodeInfo r=root();
     for(AccessibilityNodeInfo n:r.findAccessibilityNodeInfosByText("0x7E8"))if(n.getText()!=null&&n.getText().toString().startsWith("0x7E8")){AccessibilityNodeInfo t=n;while(t!=null&&!t.isClickable())t=t.getParent();if(t!=null)t.performAction(AccessibilityNodeInfo.ACTION_CLICK);}
     final boolean[] seen={false};scenario.onActivity(a->{for(int i=0;i<a.scannerPidAdapter().getCount();i++){Object o=a.scannerPidAdapter().getItem(i);if(o instanceof com.fr3ts0n.ecu.EcuDataPv){com.fr3ts0n.ecu.EcuDataPv pv=(com.fr3ts0n.ecu.EcuDataPv)o;Object id=pv.get(com.fr3ts0n.ecu.EcuDataPv.FID_PID);Object series=pv.get(ObdItemAdapter.FID_DATA_SERIES);if(id instanceof Number&&((Number)id).intValue()==0x0c&&pv.get(com.fr3ts0n.ecu.EcuDataPv.FID_VALUE) instanceof Number&&series instanceof org.achartengine.model.XYSeries&&((org.achartengine.model.XYSeries)series).getItemCount()>=2)seen[0]=true;}}});
     numeric=seen[0];if(numeric)break;SystemClock.sleep(200);
    }
    assertTrue("Simulator must supply repeated RPM samples through the real engine",numeric);SystemClock.sleep(1200);
    assertTrue(capture("simulated-dashboard").contains("SIMULATED DATA"));
    scenario.onActivity(a->assertFalse("Simulation must not enable vehicle evidence saving",a.scannerCanSave()));
    tap("All readings");capture("simulated-readings");tap("Dashboard");
    tap("Fault codes");SystemClock.sleep(1200);capture("simulated-fault-codes");tap("Live data");
    tap("Session");tap("Disconnect / end simulation");SystemClock.sleep(500);
    scenario.onActivity(a->assertEquals(0,a.scannerPidAdapter().getCount()));
    assertTrue(capture("simulation-ended").contains("SIMULATED / CACHED"));
    evidence.add("PASS: navigation, numeric engine data, simulation labels, save guard, simulation cleanup");
   }finally{
    scenario.onActivity(a->{if(a.scannerSource().contains("SIMULATED"))a.scannerAction("stop");android.content.SharedPreferences.Editor edit=MainActivity.prefs.edit();for(String key:new String[]{MainActivity.PRESELECT.LAST_SERVICE.toString(),MainActivity.PRESELECT.LAST_ECU_ADDRESS.toString()}){Object v=before.get(key);if(v instanceof Integer)edit.putInt(key,(Integer)v);else edit.remove(key);}edit.apply();});
    try(FileWriter writer=new FileWriter(new File(out,"results.txt"))){for(String line:evidence)writer.write(line+"\n");}
   }
  }
 }
}
