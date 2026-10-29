package com.fr3ts0n.ecu.gui.androbd;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.*;
import static org.junit.Assert.*;
public class AppearanceDeviceTest {
 private final Instrumentation ins=InstrumentationRegistry.getInstrumentation();
 private AccessibilityNodeInfo find(AccessibilityNodeInfo n,String text){if(n==null)return null;if(text.equalsIgnoreCase(n.getText()==null?"":n.getText().toString()))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo f=find(n.getChild(i),text);if(f!=null)return f;}return null;}
 private void choose(String text){long end=SystemClock.uptimeMillis()+5000;while(SystemClock.uptimeMillis()<end){AccessibilityNodeInfo n=find(ins.getUiAutomation().getRootInActiveWindow(),text);if(n!=null){while(n!=null&&!n.isClickable())n=n.getParent();if(n!=null&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK))return;}SystemClock.sleep(100);}fail("Missing choice "+text);}
 private void capture(String name)throws Exception{File dir=new File(ins.getTargetContext().getExternalFilesDir(null),"cp022-appearance");assertTrue(dir.exists()||dir.mkdirs());Bitmap b=ins.getUiAutomation().takeScreenshot();assertNotNull(b);try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}b.recycle();}
 private void background(Activity a,int expected){ViewGroup content=a.findViewById(android.R.id.content);assertNotNull(content);View root=content.getChildAt(0);assertTrue(root.getBackground() instanceof ColorDrawable);assertEquals(expected,((ColorDrawable)root.getBackground()).getColor());}
 @Test public void chooserSwitchesBothThemesAndPersistsAcrossRecreation()throws Exception{
  Context c=ins.getTargetContext();android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(c);boolean existed=prefs.contains(Appearance.KEY);String previous=prefs.getString(Appearance.KEY,"dark");
  try{
   prefs.edit().putString(Appearance.KEY,"dark").commit();
   try(ActivityScenario<GarageActivity> scenario=ActivityScenario.launch(GarageActivity.class)){
    scenario.onActivity(a->{background(a,0xff09131d);Appearance.showChooser(a);});
    choose("Light");SystemClock.sleep(900);assertEquals("light",prefs.getString(Appearance.KEY,""));
    scenario.onActivity(a->background(a,0xfffafcfe));capture("garage-light");
    scenario.recreate();SystemClock.sleep(400);scenario.onActivity(a->{background(a,0xfffafcfe);Appearance.showChooser(a);});
    choose("Dark");SystemClock.sleep(900);assertEquals("dark",prefs.getString(Appearance.KEY,""));
    scenario.onActivity(a->background(a,0xff09131d));capture("garage-dark");
   }
  }finally{if(existed)prefs.edit().putString(Appearance.KEY,previous).commit();else prefs.edit().remove(Appearance.KEY).commit();}
 }
 @Test public void offlineAndBluetoothScreensUseSavedLightPalette()throws Exception{
  Context c=ins.getTargetContext();android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(c);boolean existed=prefs.contains(Appearance.KEY);String previous=prefs.getString(Appearance.KEY,"dark");
  try{
   prefs.edit().putString(Appearance.KEY,"light").commit();
   try(ActivityScenario<CanWorkspaceActivity> s=ActivityScenario.launch(CanWorkspaceActivity.class)){s.onActivity(a->background(a,0xfffafcfe));capture("can-light");}
   try(ActivityScenario<RecordedDiagnosticsActivity> s=ActivityScenario.launch(RecordedDiagnosticsActivity.class)){s.onActivity(a->background(a,0xfffafcfe));capture("recorded-light");}
   try(ActivityScenario<BluetoothConnectionActivity> s=ActivityScenario.launch(BluetoothConnectionActivity.class)){s.onActivity(a->background(a,0xfffafcfe));capture("bluetooth-light");}
   try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){s.onActivity(a->assertFalse(Appearance.dark(a)));capture("scanner-light");}
  }finally{if(existed)prefs.edit().putString(Appearance.KEY,previous).commit();else prefs.edit().remove(Appearance.KEY).commit();}
 }

 @Test public void changingAppearanceDoesNotStopSimulation()throws Exception{
  Context c=ins.getTargetContext();android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(c);boolean existed=prefs.contains(Appearance.KEY);String previous=prefs.getString(Appearance.KEY,"dark");
  try{
   prefs.edit().putString(Appearance.KEY,"dark").commit();
   try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
    scenario.onActivity(a->a.scannerAction("demo"));choose("Start simulation");SystemClock.sleep(500);
    final MainActivity[] original=new MainActivity[1];
    scenario.onActivity(a->{original[0]=a;assertTrue(a.appearanceSessionActive());Appearance.showChooser(a);});
    choose("Light");SystemClock.sleep(500);
    scenario.onActivity(a->{assertSame("Appearance must not destroy the session",original[0],a);assertTrue(a.appearanceSessionActive());assertTrue("Scanner keeps its applied dark palette",Appearance.dark(a));assertEquals("light",prefs.getString(Appearance.KEY,""));a.scannerAction("stop");});
   }
  }finally{if(existed)prefs.edit().putString(Appearance.KEY,previous).commit();else prefs.edit().remove(Appearance.KEY).commit();}
 }
}
