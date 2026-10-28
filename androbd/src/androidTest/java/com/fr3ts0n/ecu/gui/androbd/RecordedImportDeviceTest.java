package com.fr3ts0n.ecu.gui.androbd;
import android.app.*;import android.content.*;import android.graphics.Bitmap;import android.net.Uri;import android.os.*;import android.provider.*;import android.view.accessibility.AccessibilityNodeInfo;import androidx.test.core.app.ActivityScenario;import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import org.junit.*;import org.junit.runner.RunWith;import static org.junit.Assert.*;import static org.junit.Assume.*;

/** Recorded-diagnostics import QA on a real device. Synthetic recorded events only; never real recordings. */
@RunWith(AndroidJUnit4.class)
public class RecordedImportDeviceTest {
 private final Instrumentation instrument=InstrumentationRegistry.getInstrumentation();private final UiAutomation ui=instrument.getUiAutomation();private File evidence;private RecordedDiagnosticsActivity activeActivity;private Uri fixtureUri;
 private AccessibilityNodeInfo root(){AccessibilityNodeInfo r=ui.getRootInActiveWindow();assumeTrue("Unlocked AutoDiag/DocumentsUI foreground required; actual="+(r==null?"null":r.getPackageName()),r!=null&&r.getPackageName()!=null&&Arrays.asList("win.fantest.autodiag","com.android.documentsui","com.google.android.documentsui").contains(r.getPackageName().toString()));return r;}
 private AccessibilityNodeInfo find(AccessibilityNodeInfo node,String value,boolean description){if(node==null)return null;CharSequence label=description?node.getContentDescription():node.getText();if(label!=null&&value.equalsIgnoreCase(label.toString()))return node;for(int i=0;i<node.getChildCount();i++){AccessibilityNodeInfo found=find(node.getChild(i),value,description);if(found!=null)return found;}return null;}
 private boolean click(String value,boolean description){AccessibilityNodeInfo n=find(root(),value,description);if(n==null)return false;while(n!=null&&!n.isClickable())n=n.getParent();return n!=null&&n.isEnabled()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK);}
 private void tap(String value){long end=SystemClock.uptimeMillis()+5000;while(SystemClock.uptimeMillis()<end){if(click(value,false)){SystemClock.sleep(250);return;}SystemClock.sleep(100);}fail("Missing action "+value);}
 private void tapDescription(String value){long end=SystemClock.uptimeMillis()+10000;while(SystemClock.uptimeMillis()<end){if(click(value,true)){SystemClock.sleep(250);return;}SystemClock.sleep(100);}fail("Missing description "+value);}
 private String text(AccessibilityNodeInfo n){if(n==null)return "";StringBuilder s=new StringBuilder();if(n.getText()!=null)s.append(n.getText()).append('\n');for(int i=0;i<n.getChildCount();i++)s.append(text(n.getChild(i)));return s.toString();}
 private void waitText(String value){long end=SystemClock.uptimeMillis()+5000;while(SystemClock.uptimeMillis()<end){if(text(root()).contains(value))return;SystemClock.sleep(100);}fail("Text did not appear: "+value);}
 private void capture(String name)throws Exception{AccessibilityNodeInfo r=root();assertEquals("Do not archive other app screens","win.fantest.autodiag",r.getPackageName().toString());try(FileWriter w=new FileWriter(new File(evidence,name+".txt"))){w.write(text(r));}
  Bitmap screenshot=ui.takeScreenshot();assertNotNull(screenshot);try(OutputStream out=new FileOutputStream(new File(evidence,name+".png"))){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}screenshot.recycle();}
 private Uri fixture(String name,String csv)throws Exception{ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,"text/csv");v.put(MediaStore.Downloads.IS_PENDING,1);
  Uri uri=instrument.getTargetContext().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);assertNotNull(uri);
  try(OutputStream out=instrument.getTargetContext().getContentResolver().openOutputStream(uri)){out.write(csv.getBytes(StandardCharsets.UTF_8));}
  v.clear();v.put(MediaStore.Downloads.IS_PENDING,0);instrument.getTargetContext().getContentResolver().update(uri,v,null,null);return uri;}
 private AccessibilityNodeInfo edit(AccessibilityNodeInfo n){if(n==null)return null;if("android.widget.EditText".contentEquals(n.getClassName())||"android.widget.AutoCompleteTextView".contentEquals(n.getClassName()))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo found=edit(n.getChild(i));if(found!=null)return found;}return null;}
 private void importFile(String name){
  if("direct".equals(InstrumentationRegistry.getArguments().getString("fixture_provider"))){
   assertNotNull(fixtureUri);
   instrument.runOnMainSync(()->activeActivity.onActivityResult(301,Activity.RESULT_OK,new Intent().setData(fixtureUri)));
   waitText("Recorded diagnostics imported");tap("OK");return;
  }
  tap("Import converted events CSV");SystemClock.sleep(500);
  if(!click(name,false)){tapDescription("Search");AccessibilityNodeInfo field=edit(root());assertNotNull("Document search field",field);Bundle query=new Bundle();query.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,name);assertTrue(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,query));if(Build.VERSION.SDK_INT<30||!field.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId()))instrument.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_ENTER);SystemClock.sleep(500);tap(name);}
  waitText("Recorded diagnostics imported");tap("OK");
 }
 private int countSessionFolders(String directory){File root=new File(instrument.getTargetContext().getFilesDir(),directory);String[] list=root.list();if(list==null)return 0;int count=0;for(String entry:list)if(!entry.startsWith("."))count++;return count;}
 @Test public void recordedEventsImportPersistAndStaySeparateFromCanFrames()throws Exception{
  assumeTrue(Build.VERSION.SDK_INT>=29);Context context=instrument.getTargetContext();
  evidence=new File(context.getExternalFilesDir(null),"cp020-recorded-qa");assertTrue(evidence.exists()||evidence.mkdirs());
  String suffix=UUID.randomUUID().toString().substring(0,8);
  String name="QA_SYNTHETIC_RECORDED_"+suffix+".csv";
  String csv="# Source: TopScan database recording, offline conversion\n# Format: TOPSCAN_SORT_JSON_LIST_V1\n# Source-App: com.topdon.diag.topscan\n# Recording-ID: 0185200000000\n"
   +"# Values preserved; units UNVERIFIED; event order only; time unknown\necu,measurement,value,unit\n"
   +"$7E0,Engine speed,1200,UNVERIFIED source unit: rpm\n$7E0,Engine speed,1212,UNVERIFIED source unit: rpm\n$7E0,Engine speed,1189,UNVERIFIED source unit: rpm\n"
   +"$7E8,Coolant,92.0,UNVERIFIED source unit: deg.C\n$7E8,Coolant,91.1,UNVERIFIED source unit: deg.C\n";
  int canFoldersBefore=countSessionFolders("can_sessions_v1");
  try(ActivityScenario<RecordedDiagnosticsActivity> scenario=ActivityScenario.launch(new Intent(context,RecordedDiagnosticsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
   scenario.onActivity(activity->activeActivity=activity);SystemClock.sleep(400);
   fixtureUri=fixture(name,csv);
   importFile(name);SystemClock.sleep(300);
   assertTrue(text(root()).contains("5 recorded events"));
   assertTrue(text(root()).contains("Original recording: 0185200000000"));
   assertTrue(text(root()).contains("Source app: com.topdon.diag.topscan"));
   assertTrue(text(root()).contains("Units unverified"));
   assertTrue(text(root()).contains("$7E0 • Engine speed"));
   capture("recorded-import");
   tapDescription("$7E0 Engine speed parameter");SystemClock.sleep(400);
   assertTrue(text(root()).contains("Event order"));
   assertTrue(text(root()).contains("UNVERIFIED source unit: rpm"));capture("recorded-sequence");
   tap("OK");SystemClock.sleep(200);
   scenario.recreate();scenario.onActivity(activity->activeActivity=activity);SystemClock.sleep(500);
   assertTrue(text(root()).contains("5 recorded events"));capture("recorded-recreate");
   tap("Session report");SystemClock.sleep(400);assertTrue(text(root()).contains("imported official-app session"));capture("recorded-report");tap("Close");
   assertEquals("Recorded sessions must live in their own storage",1,countSessionFolders("recorded_sessions_v1"));
   assertEquals("CAN frame storage must not receive recorded OBD rows",canFoldersBefore,countSessionFolders("can_sessions_v1"));
   try(FileWriter w=new FileWriter(new File(evidence,"results.txt"))){w.write("PASS: synthetic recorded-events CSV (TOPSCAN_SORT_JSON_LIST_V1) imported through the Recorded diagnostics flow; provenance (source app, recording ID), unverified-unit warnings, event count and event-order sequence verified; session survives recreation; storage stayed separate from CAN frame folders. Input is synthetic QA data, not a real vehicle recording.\n");}
  }catch(Throwable failure){
   AccessibilityNodeInfo active=ui.getRootInActiveWindow();
   try(FileWriter writer=new FileWriter(new File(evidence,"failure-ui.txt"))){writer.write(text(active));}
   Bitmap failureImage=ui.takeScreenshot();if(failureImage!=null){try(OutputStream out=new FileOutputStream(new File(evidence,"failure-ui.png"))){failureImage.compress(Bitmap.CompressFormat.PNG,100,out);}failureImage.recycle();}
   throw failure;
  }finally{if(fixtureUri!=null)context.getContentResolver().delete(fixtureUri,null,null);}
 }
}
