package com.fr3ts0n.ecu.gui.androbd;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Distinct "Recorded diagnostics" flow for recorded OBD parameter events
 * produced by the offline engineering conversion of one selected official
 * TopScan app recording. Official-app acquisition; offline imported-session
 * analysis only. This activity opens no transport, sends no adapter or vehicle
 * commands and never feeds the raw CAN importer. Values are recorded display
 * strings: units are unverified, the format has no timestamps, so event order —
 * never a time axis — is the only sequence shown and no rates or trends are
 * computed.
 */
public final class RecordedDiagnosticsActivity extends Activity {
 private String appearanceSignature;

 private static final int BG=0xff09131d,PANEL=0xff152633,INK=0xfff0f5fa,MUTED=0xffa2b4c5,CYAN=0xff20d4f0;
 private static final int REQUEST_IMPORT=301,REQUEST_EXPORT=302;
 private RecordedSessionRepository repo;
 private RecordedSessionRepository.Session session;
 private List<RecordedParams.Sample> samples=Collections.emptyList();
 private List<Parameter> parameters=Collections.emptyList();
 private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 private SharedPreferences prefs;
 private LinearLayout root;private TextView summary;private ListView parameterList;
 private List<RecordedSessionRepository.Session> sessions=new ArrayList<>();
 private File pendingExportFile;private boolean busy;

 @Override public void onCreate(Bundle state){
  appearanceSignature=Appearance.apply(this,false);
        super.onCreate(state);prefs=getSharedPreferences("recorded_workspace",0);
  if(state!=null&&state.getString("pendingExport","").matches("recorded-export-[a-f0-9-]+\\.tmp")){File f=new File(getCacheDir(),state.getString("pendingExport"));if(f.isFile())pendingExportFile=f;}
  try{
   repo=new RecordedSessionRepository(new File(getFilesDir(),"recorded_sessions_v1"));
   String id=prefs.getString("current","");
   if(!id.isEmpty()){session=repo.get(id);samples=repo.read(id);buildParameters();}
  }catch(Exception e){repo=null;Toast.makeText(this,"Recorded diagnostics storage: "+e.getMessage(),Toast.LENGTH_LONG).show();}
  render();
 }
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);render();}
 @Override protected void onSaveInstanceState(Bundle state){if(pendingExportFile!=null)state.putString("pendingExport",pendingExportFile.getName());super.onSaveInstanceState(state);}
 @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}

 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(5),0,dp(7));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private GradientDrawable panel(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));d.setStroke(dp(1),Appearance.color(RecordedDiagnosticsActivity.this,0xff2b4051));return d;}
 private Button button(String s,Runnable run,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(12);b.setTextColor(primary?Appearance.color(RecordedDiagnosticsActivity.this,BG):Appearance.color(RecordedDiagnosticsActivity.this,INK));b.setMinHeight(dp(48));b.setPadding(dp(8),dp(9),dp(8),dp(9));b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x4420d4f0),panel(primary?Appearance.color(RecordedDiagnosticsActivity.this,CYAN):Appearance.color(RecordedDiagnosticsActivity.this,0xff203646)),null));b.setOnClickListener(v->run.run());return b;}
 private void action(LinearLayout rowParent,String name,Runnable run,boolean primary){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(5),dp(3),dp(5));rowParent.addView(button(name,run,primary),lp);}
 private LinearLayout card(LinearLayout parent){LinearLayout c=col();c.setPadding(dp(14),dp(10),dp(14),dp(10));c.setBackground(panel(Appearance.color(RecordedDiagnosticsActivity.this,PANEL)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));parent.addView(c,p);return c;}
 private void note(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();}
 private void fail(Exception e){note("Recorded diagnostics",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
 private void async(Runnable task){if(busy){note("Please wait","A recorded-diagnostics operation is still running.");return;}busy=true;worker.execute(()->{try{task.run();}finally{runOnUiThread(()->busy=false);}});}
 private void display(Runnable task){runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())task.run();});}

 /** Group recorded samples by parameter identity, preserving event order; never reordering. */
 private void buildParameters(){
  Map<String,Integer> indexes=new LinkedHashMap<>();
  for(int i=0;i<samples.size();i++){
   RecordedParams.Sample s=samples.get(i);String identity=s.ecu+"\u0000"+s.measurement;
   Integer at=indexes.get(identity);
   if(at==null){Parameter parameter=new Parameter();parameter.ecu=s.ecu;parameter.measurement=s.measurement;parameter.unit=s.unit;indexes.put(identity,parameters.size());parameters.add(parameter);at=parameters.size()-1;}
   Parameter parameter=parameters.get(at);
   Double value=RecordedParams.numeric(s.value);
   if(value==null)parameter.valuesAreMixedStrings=true;
   else{parameter.lowN=Math.min(parameter.lowN,value);parameter.highN=Math.max(parameter.highN,value);}
   parameter.events.add(i);
   parameter.numericAll=!parameter.valuesAreMixedStrings&&parameter.events.size()>1;
   if(parameter.numericAll)parameter.range=parameter.lowN<parameter.highN?"recorded values span "+parameter.lowN+" .. "+parameter.highN+" numerically (not a rate or trend; units unverified)":"recorded value "+parameter.lowN+" (repeats; units unverified)";
   else{parameter.lowN=0;parameter.highN=0;parameter.range="not compared: mixed, missing or single displayed value";}
  }
 }
 private static final class Parameter{
  String ecu,measurement,unit;
  final List<Integer> events=new ArrayList<>();
  boolean valuesAreMixedStrings,numericAll;double lowN=Double.POSITIVE_INFINITY,highN=Double.NEGATIVE_INFINITY;String range="";
 }

 private void render(){
  root=col();root.setBackgroundColor(Appearance.color(RecordedDiagnosticsActivity.this,BG));root.setPadding(dp(8),dp(6),dp(8),dp(6));setContentView(root);
  androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{androidx.core.graphics.Insets b=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());v.setPadding(dp(16)+b.left,dp(12)+b.top,dp(16)+b.right,dp(10)+b.bottom);return insets;});
  root.addView(text("FANTEST / AUTODIAG",12,Appearance.color(RecordedDiagnosticsActivity.this,CYAN),true));LinearLayout nav=row();
  action(nav,"Scanner",()->startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)),false);
  action(nav,"Recorded",()->{},true);
  action(nav,"CAN Listener",()->startActivity(new Intent(this,CanWorkspaceActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)),false);
  root.addView(nav);
  root.addView(text("IMPORTED OFFICIAL-APP RECORDINGS • NOT LIVE DATA, NOT RAW CAN",11,Appearance.color(RecordedDiagnosticsActivity.this,CYAN),true));
  root.addView(text("Recorded diagnostics",25,Appearance.color(RecordedDiagnosticsActivity.this,INK),true));
  LinearLayout about=card(root);
  about.addView(text("The official TopScan app remains the vehicle acquisition path.",16,Appearance.color(RecordedDiagnosticsActivity.this,INK),true));
  about.addView(text("A recording saved by the official TopScan application is converted offline with tools/topscan_playback (TOPSCAN_SORT_JSON_LIST_V1) and imported here. That conversion path is engineering-only: it requires an authorized read-only extraction of the selected recording and is not a verified consumer export of that app. This page opens no adapter or vehicle connection.",12,Appearance.color(RecordedDiagnosticsActivity.this,MUTED),false));
  about.addView(text("The format has no timestamps: displays show event order only, never a time axis, and no rates or trends are computed. Values are recorded display strings; units are marked UNVERIFIED and are never converted.",12,Appearance.color(RecordedDiagnosticsActivity.this,MUTED),false));
  LinearLayout tools=row();action(tools,"Import converted events CSV",this::openImport,true);action(tools,"Saved imports",this::history,false);root.addView(tools);
  LinearLayout extra=row();action(extra,"Session report",this::report,false);action(extra,"Export",this::exportMenu,false);root.addView(extra);
  summary=text("",12,Appearance.color(RecordedDiagnosticsActivity.this,MUTED),false);root.addView(summary);
  parameterList=new ListView(this);parameterList.setDividerHeight(dp(6));parameterList.setDivider(new ColorDrawable(Appearance.color(RecordedDiagnosticsActivity.this,BG)));root.addView(parameterList,new LinearLayout.LayoutParams(-1,0,1));
  updateList();
 }
 private void updateList(){
  StringBuilder text=new StringBuilder();
  if(repo==null)text.append("Recorded-diagnostics storage is unavailable; existing data has not been changed.");
  else if(session==null)text.append("No imported recorded session. Create a converted CSV with tools/topscan_playback, then import it here.");
  else{
   text.append(session.name).append(" • ").append(samples.size()).append(" recorded events • ").append(parameters.size()).append(" parameters\n");
   text.append("Source app: ").append(session.sourceApp.isEmpty()?"(not stated in original export)":session.sourceApp).append('\n');
   text.append("Original recording: ").append(session.recordingId.isEmpty()?"(not stated in original export)":session.recordingId).append('\n');
   text.append("Imported: ").append(java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(session.created))).append('\n');
   text.append("Warnings: ").append(session.warnings.isEmpty()?"none":session.warnings);
  }
  summary.setText(text.toString());
  parameterList.setAdapter(new BaseAdapter(){
   public int getCount(){return parameters.size();}
   public Object getItem(int i){return parameters.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View recycled,ViewGroup parent){
    TextView t=recycled instanceof TextView?(TextView)recycled:text("",12,Appearance.color(RecordedDiagnosticsActivity.this,INK),false);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(panel(Appearance.color(RecordedDiagnosticsActivity.this,PANEL)));Parameter p=parameters.get(i);
    t.setText(String.format(Locale.ROOT,"%s • %s\n%d recorded samples • first \"%s\" • last \"%s\"\n%s",p.ecu,p.measurement,p.events.size(),samples.get(p.events.get(0)).value,samples.get(p.events.get(p.events.size()-1)).value,p.unit));
    t.setContentDescription(p.ecu+" "+p.measurement+" parameter");return t;}
  });
  parameterList.setOnItemClickListener((p,v,i,id)->describe(parameters.get(i)));
 }
 private void describe(Parameter parameter){
  StringBuilder message=new StringBuilder("Event order (recorded display strings; "+parameter.unit+"; no timestamps)\n");
  int shown=Math.min(24,parameter.events.size());
  for(int k=0;k<shown;k++)message.append(parameter.events.get(k)).append(": ").append(samples.get(parameter.events.get(k)).value).append('\n');
  if(parameter.events.size()>shown)message.append("… ").append(parameter.events.size()-shown).append(" more events in recorded order\n");
  if(parameter.numericAll)message.append("Displayed values parsed numerically span ").append(parameter.lowN<parameter.highN?parameter.lowN+" .. "+parameter.highN:String.valueOf(parameter.lowN)).append(" — a value span, not a rate or trend; units unverified\n");
  LinearLayout holder=col();
  holder.addView(text(message.toString(),12,Appearance.color(RecordedDiagnosticsActivity.this,MUTED),false));
  if(parameter.numericAll&&parameter.events.size()>1){
   LinearLayout chartHolder=new LinearLayout(this);chartHolder.setOrientation(LinearLayout.VERTICAL);chartHolder.setPadding(dp(10),dp(6),dp(10),0);chartHolder.setBackground(panel(Appearance.color(RecordedDiagnosticsActivity.this,0xff0f1c28)));
   chartHolder.addView(new SequenceChart(parameter),new LinearLayout.LayoutParams(-1,dp(170)));
   holder.addView(chartHolder);
  }
  ScrollView scroll=new ScrollView(this);scroll.setMinimumHeight(dp(260));scroll.addView(holder);
  new AlertDialog.Builder(this).setTitle(parameter.ecu+" "+parameter.measurement).setView(scroll).setPositiveButton("OK",null).show();
 }
 private void report(){
  if(session==null){note("Session report","Import a converted events CSV first.");return;}
  StringBuilder text=new StringBuilder("Recorded diagnostics report — imported official-app session; offline analysis only\n\n");
  text.append(session.name).append("\nSource app: ").append(session.sourceApp.isEmpty()?"(not stated in original export)":session.sourceApp);
  text.append("\nOriginal recording: ").append(session.recordingId.isEmpty()?"(not stated in original export)":session.recordingId);
  text.append("\nImported: ").append(java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(session.created)));
  text.append("\nRecorded events: ").append(samples.size()).append(" (no timestamps; event order only; units unverified)");
  text.append("\nWarnings: ").append(session.warnings.isEmpty()?"none":session.warnings).append('\n');
  for(Parameter parameter:parameters){
   text.append('\n').append(parameter.ecu).append(" ").append(parameter.measurement).append("\n  ").append(parameter.events.size()).append(" recorded samples • first \"").append(samples.get(parameter.events.get(0)).value).append("\" • last \"").append(samples.get(parameter.events.get(parameter.events.size()-1)).value).append("\"\n  ").append(parameter.unit).append("\n  ").append(parameter.range);
  }
  LinearLayout holder=col();ScrollView scroll=new ScrollView(this);scroll.setMinimumHeight(dp(300));scroll.addView(holder);
  holder.addView(text(text.toString(),12,Appearance.color(RecordedDiagnosticsActivity.this,MUTED),false));
  new AlertDialog.Builder(this).setTitle("Session report").setView(scroll).setPositiveButton("Export JSON",(d,w)->exportJson(session)).setNegativeButton("Close",null).show();
 }
 private void exportJson(RecordedSessionRepository.Session target){
  try{
   JSONArray array=new JSONArray();
   for(Parameter parameter:parameters){
    JSONObject item=new JSONObject();item.put("ecu",parameter.ecu);item.put("measurement",parameter.measurement);
    item.put("events",parameter.events.size());item.put("first_value",samples.get(parameter.events.get(0)).value);item.put("last_value",samples.get(parameter.events.get(parameter.events.size()-1)).value);
    item.put("unit",parameter.unit);
    item.put("numeric_comparison",parameter.numericAll?"DISPLAY_STRING_PARSE_UNVERIFIED_UNITS":"INCOMPATIBLE");
    if(parameter.numericAll&&parameter.events.size()>1){item.put("numeric_min",parameter.lowN);item.put("numeric_max",parameter.highN);}
    array.put(item);
   }
   JSONObject o=new JSONObject();
   o.put("source",RecordedSessionRepository.SOURCE);o.put("interpretation","IMPORTED_RECORDED_OBD_EVENTS_NOT_LIVE_NOT_RAW_CAN");
   o.put("format","TOPSCAN_SORT_JSON_LIST_V1");o.put("name",target.name);
   if(!target.recordingId.isEmpty())o.put("recording_id",target.recordingId);
   if(!target.sourceApp.isEmpty())o.put("source_app",target.sourceApp);
   o.put("imported_at_ms",target.created);o.put("events",samples.size());
   JSONArray warnings=new JSONArray();for(String warning:target.warnings.split("\\s*\\|\\s*"))if(!warning.isEmpty())warnings.put(warning);
   o.put("warnings",warnings);o.put("parameters",array);
   startExport(o.toString(2),"application/json","recorded-"+(target.recordingId.isEmpty()?"session":target.recordingId)+".json");
  }catch(Exception e){fail(e);}
 }
 private void exportMenu(){
  if(session==null){note("Export","Import a converted events CSV first.");return;}
  new AlertDialog.Builder(this).setTitle("Export recorded diagnostics").setItems(new String[]{"CSV (canonical format)","JSON report"},(d,i)->{
   try{
    if(i==0)startExport(RecordedParams.csv(new RecordedParams.Provenance("",session.sourceApp,session.recordingId,"",Collections.emptyList()),samples),"text/csv","recorded-"+(session.recordingId.isEmpty()?"session":session.recordingId)+".csv");
    else exportJson(session);
   }catch(Exception e){fail(e);}
  }).show();
 }
 private void startExport(String value,String mime,String name){
  try{
   pendingExportFile=new File(getCacheDir(),"recorded-export-"+UUID.randomUUID()+".tmp");
   try(OutputStream out=new FileOutputStream(pendingExportFile)){
    out.write(("# Imported-By: win.fantest.autodiag Recorded diagnostics\n# Imported-At: "+System.currentTimeMillis()+" (import wall time only; no sample timestamps exist)\n").getBytes(StandardCharsets.UTF_8));
    out.write(value.getBytes(StandardCharsets.UTF_8));
   }
  }catch(Exception e){fail(e);return;}
  startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name).putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Download")),REQUEST_EXPORT);
 }
 private String filename(Uri uri){try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "Imported recorded events.csv";}
 private void openImport(){
  if(repo==null){note("Storage unavailable","Recorded-diagnostics storage is unavailable; existing data has not been changed.");return;}
  if(busy)return;
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
  intent.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Download"));
  intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/csv","text/comma-separated-values","text/plain","application/csv","application/vnd.ms-excel","application/octet-stream"});
  startActivityForResult(intent,REQUEST_IMPORT);
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null){if(request==REQUEST_EXPORT&&pendingExportFile!=null){pendingExportFile.delete();pendingExportFile=null;}return;}
  Uri uri=data.getData();
  if(request==REQUEST_IMPORT){
   String name=filename(uri);
   async(()->{try(Reader reader=new InputStreamReader(getContentResolver().openInputStream(uri),StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT))){
    RecordedParams.Document document=RecordedParams.parse(reader);
    RecordedSessionRepository.Session saved=repo.save(name,document);
    display(()->{session=saved;samples=document.samples;buildParameters();prefs.edit().putString("current",saved.id).apply();render();note("Recorded diagnostics imported",saved.name+" • "+document.samples.size()+" recorded events\nOfficial-app acquisition; offline conversion; units unverified; event order only.");});
   }catch(Exception e){display(()->fail(e));}});
  }
  if(request==REQUEST_EXPORT&&pendingExportFile!=null){
   File payload=pendingExportFile;pendingExportFile=null;
   async(()->{try(InputStream in=new FileInputStream(payload);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException("Cannot open export destination");byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);display(()->note("Export complete","Recorded diagnostics written to the selected document."));}catch(Exception e){display(()->fail(e));}finally{payload.delete();}});
  }
 }
 private void history(){
  try{
   sessions=repo.list();
   if(sessions.isEmpty()){note("Saved imports","No imported recorded sessions saved.");return;}
   String[] names=new String[sessions.size()];
   for(int i=0;i<sessions.size();i++){RecordedSessionRepository.Session s=sessions.get(i);names[i]=s.name+" • "+s.events+" events"+(s.recordingId.isEmpty()?"":" • ID "+s.recordingId);}
   new AlertDialog.Builder(this).setTitle("Saved recorded-diagnostics sessions").setItems(names,(d,i)->async(()->{try{
    RecordedSessionRepository.Session selected=repo.get(sessions.get(i).id);List<RecordedParams.Sample> loaded=repo.read(selected.id);
    display(()->{session=selected;samples=loaded;buildParameters();prefs.edit().putString("current",selected.id).apply();render();});
   }catch(Exception e){display(()->fail(e));}})).setNegativeButton("Cancel",null).show();
  }catch(Exception e){fail(e);}
 }

 /** Event-order value chart. X axis is the recorded event ordinal; never a time axis, no rates. */
 private final class SequenceChart extends View{
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Parameter parameter;private final double[] values;
  private final Path path=new Path();
  SequenceChart(Parameter parameter){super(RecordedDiagnosticsActivity.this);this.parameter=parameter;values=new double[parameter.events.size()];for(int i=0;i<values.length;i++)values[i]=RecordedParams.numeric(samples.get(parameter.events.get(i)).value);
   setContentDescription("Chart of recorded display values in event order; the recording format has no timestamps");}
  @Override protected void onDraw(Canvas canvas){
   float left=dp(36),right=getWidth()-dp(8),top=dp(12),bottom=getHeight()-dp(18);if(right<=left||bottom<=top)return;
   int count=values.length;double low=parameter.lowN,high=parameter.highN;
   if(!(high>low)){low-=1;high+=1;}double pad=(high-low)*.1;low-=pad;high+=pad;
   paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setTextSize(dp(9));paint.setStrokeWidth(dp(1));
   for(int i=0;i<=4;i++){float y=top+(bottom-top)*i/4;paint.setColor(Appearance.color(RecordedDiagnosticsActivity.this,0xff29404f));canvas.drawLine(left,y,right,y,paint);paint.setColor(Appearance.color(RecordedDiagnosticsActivity.this,MUTED));canvas.drawText(String.format(Locale.US,"%.1f",high-(high-low)*i/4),dp(2),y+dp(3),paint);}
   paint.setColor(Appearance.color(RecordedDiagnosticsActivity.this,MUTED));String axis="Event order 0.."+(count-1)+" (recording format has no timestamps)";
   canvas.drawText(axis,left+(right-left-paint.measureText(axis))/2,bottom+dp(13),paint);
   if(count>=2){
    path.reset();
    for(int i=0;i<count;i++){float x=left+(right-left)*i/(count-1);float y=bottom-(float)((values[i]-low)/(high-low))*(bottom-top);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
    paint.setColor(Appearance.color(RecordedDiagnosticsActivity.this,CYAN));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));canvas.drawPath(path,paint);
   }else{
    paint.setColor(Appearance.color(RecordedDiagnosticsActivity.this,CYAN));canvas.drawCircle(left,bottom-(float)((values[0]-low)/(high-low))*(bottom-top),dp(3),paint);
   }
  }
 }
 @Override public boolean onKeyDown(int key,KeyEvent event){
  boolean pad=(event.getSource()&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD;
  if(!pad)return super.onKeyDown(key,event);
  boolean swap=getSharedPreferences("autodiag_controller",0).getBoolean("swap_ab",false);
  int confirm=swap?KeyEvent.KEYCODE_BUTTON_B:KeyEvent.KEYCODE_BUTTON_A;
  int back=swap?KeyEvent.KEYCODE_BUTTON_A:KeyEvent.KEYCODE_BUTTON_B;
  if(key==confirm){if(event.getRepeatCount()==0){View focused=getCurrentFocus();if(focused!=null)focused.performClick();}return true;}
  if(key==back){if(event.getRepeatCount()==0)onBackPressed();return true;}
  return super.onKeyDown(key,event);
 }
@Override protected void onResume(){super.onResume();Appearance.bars(this); if(!Appearance.signature(this).equals(appearanceSignature)){appearanceSignature=Appearance.signature(this);recreate();return;}}
}
