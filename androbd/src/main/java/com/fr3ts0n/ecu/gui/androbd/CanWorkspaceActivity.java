package com.fr3ts0n.ecu.gui.androbd;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.database.Cursor;import android.provider.OpenableColumns;import android.graphics.Typeface;import android.graphics.drawable.*;import android.content.res.ColorStateList;import android.view.*;import android.widget.*;import android.text.*;import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.charset.CodingErrorAction;import java.util.*;import java.util.concurrent.*;

/** Offline external-trace tools. No vehicle transport, transmitter or raw-CAN driver is opened. */
public final class CanWorkspaceActivity extends Activity {
 private static final int BG=0xff09131d,PANEL=0xff152633,INK=0xfff0f5fa,MUTED=0xffa2b4c5,CYAN=0xff20d4f0;
 private CanSessionRepository repo;private CanSessionRepository.Session current;private List<CanSignalDecoder.Frame> frames=Collections.emptyList();
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private SharedPreferences prefs;private LinearLayout root,body,results;private TextView summary;private ListView frameList;private EditText query,conditionA,conditionB;
 private ScrollView finderScroll;private Spinner baseline,labeled,target;private List<CanSessionRepository.Session> sessions=new ArrayList<>();
 private List<CanCandidateFinder.Candidate> candidates;private String analysisA,analysisB,analysisSignal,analysisConditionA,analysisConditionB,activeDraftKey;private File pendingExportFile;private int tab;private boolean busy;
 @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("can_offline_workspace",0);tab=state==null?getIntent().getIntExtra("tab",0):state.getInt("tab",0);if(state!=null){String pending=state.getString("pendingExport","");if(pending.matches("can-export-[a-f0-9-]+\\.tmp")){File f=new File(getCacheDir(),pending);if(f.isFile())pendingExportFile=f;}}try{repo=new CanSessionRepository(new File(getFilesDir(),"can_sessions_v1"));String id=prefs.getString("current","");if(!id.isEmpty()){current=repo.get(id);frames=repo.read(id);}}catch(Exception e){Toast.makeText(this,"Recording library: "+e.getMessage(),Toast.LENGTH_LONG).show();}show(tab);}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);show(intent.getIntExtra("tab",0));}
 @Override protected void onSaveInstanceState(Bundle state){if(tab==1&&baseline!=null)selection();state.putInt("tab",tab);if(pendingExportFile!=null)state.putString("pendingExport",pendingExportFile.getName());super.onSaveInstanceState(state);}
 @Override protected void onPause(){if(tab==1&&baseline!=null&&activeDraftKey!=null)selection();super.onPause();}
 @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(5),0,dp(7));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private GradientDrawable panel(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));d.setStroke(dp(1),0xff2b4051);return d;}
 private Button button(String s,Runnable run,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(12);b.setTextColor(primary?BG:INK);b.setMinHeight(dp(48));b.setPadding(dp(8),dp(9),dp(8),dp(9));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4420d4f0),panel(primary?CYAN:0xff203646),null));b.setOnClickListener(v->run.run());return b;}
 private void action(LinearLayout row,String name,Runnable run,boolean primary){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(5),dp(3),dp(5));row.addView(button(name,run,primary),lp);}
 private LinearLayout card(LinearLayout parent){LinearLayout c=col();c.setPadding(dp(14),dp(10),dp(14),dp(10));c.setBackground(panel(PANEL));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));parent.addView(c,p);return c;}
 private void note(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();}
 private void fail(Exception e){note("Offline operation failed",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
 private void async(Runnable task){if(busy){note("Please wait","An offline operation is still running.");return;}busy=true;worker.execute(()->{try{task.run();}finally{runOnUiThread(()->busy=false);}});}
 private void display(Runnable task){runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())task.run();});}
 private void show(int page){
  if(tab==1&&baseline!=null&&activeDraftKey!=null)selection();tab=page;candidates=null;root=col();root.setBackgroundColor(BG);root.setPadding(dp(8),dp(6),dp(8),dp(6));setContentView(root);
  androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{androidx.core.graphics.Insets b=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());v.setPadding(dp(16)+b.left,dp(12)+b.top,dp(16)+b.right,dp(10)+b.bottom);return insets;});
  root.addView(text("FANTEST / AUTODIAG",12,CYAN,true));LinearLayout nav=row();
  action(nav,"Scanner",()->startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)),false);action(nav,"CAN Listener",()->show(0),page==0);action(nav,"Signal Finder",()->show(1),page==1);root.addView(nav);
  root.addView(text("OFFLINE IMPORT • NOT LIVE CAN CAPTURE",11,CYAN,true));
  root.addView(text(page==0?"CAN Listener":"Signal Finder",25,INK,true));
  if(repo==null){root.addView(text("Recording storage unavailable. Existing data has not been changed.",16,MUTED,false));return;}
  if(page==0)listener();else finder();
 }
 private void listener(){
  LinearLayout info=card(root);info.addView(text("Live raw CAN unavailable — TOPDON protocol not verified.",17,INK,true));info.addView(text("Recorded probe: TopScan07DS accepted an SPP connection but returned no identity bytes. This is historical evidence, not a current live connection. Raw-CAN protocol remains unverified; external files can be analyzed offline.",12,MUTED,false));
  info.addView(button("TOPDON adapter status",this::showTopdonAdapterStatus,false));
  Button capture=button("Start capture — unavailable",()->{},false);capture.setEnabled(false);capture.setAlpha(.45f);info.addView(capture);
  LinearLayout tools=row();action(tools,"Import CSV",this::importCsv,true);action(tools,"Recordings",this::history,false);action(tools,"Export",this::exportMenu,false);root.addView(tools);
  LinearLayout extra=row();action(extra,"TOPDON Playback",this::importTopdonPlayback,false);action(extra,"Decode frame",this::decodeFrame,false);action(extra,"Clear display",()->new AlertDialog.Builder(this).setTitle("Clear displayed recording?").setMessage("Saved recordings remain in history.").setPositiveButton("Clear",(d,w)->{current=null;frames=Collections.emptyList();prefs.edit().remove("current").apply();updateFrames();}).setNegativeButton("Cancel",null).show(),false);root.addView(extra);
  summary=text("",12,MUTED,false);root.addView(summary);
  query=new EditText(this);query.setTextColor(INK);query.setHintTextColor(MUTED);query.setTextSize(14);query.setSingleLine();query.setHint("Search CAN ID or payload hex");root.addView(query);
  frameList=new ListView(this);frameList.setDividerHeight(dp(6));frameList.setDivider(new android.graphics.drawable.ColorDrawable(BG));root.addView(frameList,new LinearLayout.LayoutParams(-1,0,1));
  query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){updateFrames();}public void afterTextChanged(Editable e){}});
  updateFrames();
 }
 private void updateFrames(){
  String q=query.getText().toString().trim().toUpperCase(Locale.ROOT);ArrayList<CanSignalDecoder.Frame> found=new ArrayList<>();
  for(CanSignalDecoder.Frame f:frames)if(Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT).contains(q)||f.hex().contains(q))found.add(f);
  summary.setText(current==null?"No imported recording. Use Import CSV to begin.":current.name+" • "+frames.size()+" stored frames • "+found.size()+" match\nExternal source authenticity not verified.");
  frameList.setAdapter(new BaseAdapter(){public int getCount(){return found.size();}public Object getItem(int i){return found.get(i);}public long getItemId(int i){return i;}public View getView(int i,View recycled,ViewGroup parent){TextView t=recycled instanceof TextView?(TextView)recycled:text("",13,INK,false);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(panel(PANEL));CanSignalDecoder.Frame f=found.get(i);t.setText(String.format(Locale.ROOT,"%d ms   %s  %s  DLC %d\n%s",f.timestampMs,Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT),f.extended?"EXT":"STD",f.payload.length,f.hex()));return t;}});
  frameList.setOnItemClickListener((p,v,i,id)->{CanSignalDecoder.Frame f=found.get(i);note("Imported frame",f.timestampMs+" ms\nCAN ID "+Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT)+"\n"+(f.extended?"Extended":"Standard")+" frame\nPayload "+f.hex()+"\n\nOffline external recording, not verified live vehicle evidence.");});
 }
 private void showTopdonAdapterStatus(){
  String message;
  try{
   if(android.os.Build.VERSION.SDK_INT>=31&&checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
    message="Bluetooth connection permission is not granted. No scan or connection was attempted.";
   }else{
    android.bluetooth.BluetoothManager manager=(android.bluetooth.BluetoothManager)getSystemService(Context.BLUETOOTH_SERVICE);
    android.bluetooth.BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
    if(adapter==null)message="This device has no available Bluetooth adapter.";
    else if(!adapter.isEnabled())message="Bluetooth is disabled. No connection was attempted.";
    else{
     ArrayList<String> matches=new ArrayList<>();
     for(android.bluetooth.BluetoothDevice device:adapter.getBondedDevices()){
      String name=device.getName();
      if(name!=null&&name.toLowerCase(Locale.ROOT).contains("topscan")){
       StringBuilder entry=new StringBuilder(name+" (paired)");
       int type=device.getType();
       entry.append("\nTransport: ").append(type==android.bluetooth.BluetoothDevice.DEVICE_TYPE_CLASSIC?"Bluetooth Classic":type==android.bluetooth.BluetoothDevice.DEVICE_TYPE_LE?"Bluetooth LE":type==android.bluetooth.BluetoothDevice.DEVICE_TYPE_DUAL?"Dual-mode":"Unknown");
       android.os.ParcelUuid[] uuids=device.getUuids();
       if(uuids==null||uuids.length==0)entry.append("\nCached service UUIDs: unavailable");
       else{
        entry.append("\nCached service UUIDs:");
        for(int i=0;i<Math.min(uuids.length,12);i++)entry.append("\n").append(uuids[i].getUuid());
        if(uuids.length>12)entry.append("\n...more omitted");
       }
       matches.add(entry.toString());
      }
     }
     message=matches.isEmpty()?"No paired TOPDON TopScan adapter found.":android.text.TextUtils.join("\n",matches);
     message+="\n\nDiscovery only. Pairing does not confirm protocol support or a live diagnostic connection. No adapter commands were sent.";
    }
   }
  }catch(SecurityException e){message="Bluetooth permission denied. No connection was attempted.";}
  catch(Exception e){message="Unable to inspect paired Bluetooth devices: "+e.getClass().getSimpleName();}
  note("TOPDON adapter status",message);
 }
 private void importCsv(){if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Download"));i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/csv","text/comma-separated-values","text/plain","application/csv","application/vnd.ms-excel","application/octet-stream"});startActivityForResult(i,101);}
 private void importTopdonPlayback(){if(busy)return;new AlertDialog.Builder(this).setTitle("TOPDON playback (offline)").setMessage("Choose an offline CSV with ecu,measurement,value,unit and optional playback_ms. Converted recordings may contain unverified source units. Proprietary .live files are not supported. No vehicle connection is made.").setPositiveButton("Choose CSV",(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,301);}).setNegativeButton("Cancel",null).show();}
 private void showTopdonPlayback(Uri uri){async(()->{try(Reader r=new InputStreamReader(getContentResolver().openInputStream(uri),StandardCharsets.UTF_8)){List<TopdonPlaybackCsv.Sample> samples=TopdonPlaybackCsv.parse(r);StringBuilder b=new StringBuilder("Offline imported/transcribed data; source units and vehicle evidence not independently verified.\n\n");for(TopdonPlaybackCsv.Sample s:samples){if(b.length()>12000){b.append("\nPreview truncated.");break;}b.append(s.ecu).append(" : ").append(s.measurement).append(" = ").append(s.value).append(" ").append(s.unit).append(s.playbackMs>=0?" @ "+s.playbackMs+" ms":" (time unknown)").append("\n");}display(()->note("TOPDON playback: "+samples.size()+" measurements",b.toString()));}catch(Exception e){display(()->fail(e));}});}

 private String filename(Uri uri){try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "Imported CAN recording.csv";}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null){if(request==201&&pendingExportFile!=null){pendingExportFile.delete();pendingExportFile=null;}return;}Uri uri=data.getData();
  if(request==301){showTopdonPlayback(uri);return;}if(request==101){String name=filename(uri);async(()->{try(Reader reader=new InputStreamReader(getContentResolver().openInputStream(uri),StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT))){
   List<CanSignalDecoder.Frame> loaded=CanTraceImporter.csv(reader);CanSessionRepository.Session saved=repo.save(name,loaded);
   display(()->{current=saved;frames=loaded;prefs.edit().putString("current",saved.id).apply();show(0);note("Offline recording saved",saved.name+"\n"+loaded.size()+" frames persisted. Source authenticity is not verified.");});
  }catch(Exception e){display(()->fail(e));}});}
  if(request==201&&pendingExportFile!=null){File payload=pendingExportFile;pendingExportFile=null;async(()->{try(InputStream in=new FileInputStream(payload);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException("Cannot open export destination");byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);display(()->note("Export complete","Offline data written to the selected document."));}catch(Exception e){display(()->fail(e));}finally{payload.delete();}});}

 }
 private void history(){try{List<CanSessionRepository.Session> all=repo.list();if(all.isEmpty()){note("Recordings","No imported recordings saved.");return;}String[] names=new String[all.size()];for(int i=0;i<all.size();i++){CanSessionRepository.Session s=all.get(i);names[i]=s.name+" • "+s.frames+" frames • "+s.role;}
  new AlertDialog.Builder(this).setTitle("Saved external recordings").setItems(names,(d,i)->async(()->{try{CanSessionRepository.Session selected=repo.get(all.get(i).id);List<CanSignalDecoder.Frame> loaded=repo.read(selected.id);display(()->{current=selected;frames=loaded;prefs.edit().putString("current",selected.id).apply();show(0);});}catch(Exception e){display(()->fail(e));}})).setNegativeButton("Cancel",null).show();
 }catch(Exception e){fail(e);}}
 private void exportMenu(){if(current==null){note("Export","Import or open a recording first.");return;}new AlertDialog.Builder(this).setTitle("Export offline recording").setItems(new String[]{"CSV (roundtrip format)","JSON with provenance"},(d,i)->{try{CanRecordingStore store=new CanRecordingStore(20000);for(CanSignalDecoder.Frame f:frames)store.accept(f);String value="# AutoDiag offline export; external provenance unverified\n"+store.csv();if(i==1){JSONObject o=new JSONObject();o.put("source",CanSessionRepository.SOURCE);o.put("name",current.name);o.put("frames",new JSONArray(store.json()));value=o.toString(2);}export(value,i==0?"text/csv":"application/json","autodiag-offline-"+current.id.substring(0,8)+(i==0?".csv":".json"));}catch(Exception e){fail(e);}}).show();}
 private void export(String value,String mime,String name){try{pendingExportFile=new File(getCacheDir(),"can-export-"+UUID.randomUUID()+".tmp");try(OutputStream out=new FileOutputStream(pendingExportFile)){out.write(value.getBytes(StandardCharsets.UTF_8));}}catch(Exception e){fail(e);return;}startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name).putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Download")),201);}
 private Spinner choices(LinearLayout parent,String title,String[] names){parent.addView(text(title,12,MUTED,true));Spinner s=new Spinner(this);s.setContentDescription(title+" selection");ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);s.setAdapter(adapter);s.setMinimumHeight(dp(48));parent.addView(s,new LinearLayout.LayoutParams(-1,dp(52)));return s;}
 private void finder(){
  ScrollView scroll=new ScrollView(this);finderScroll=scroll;root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=col();scroll.addView(body);
  LinearLayout note=card(body);note.addView(text("Compare two imported recordings",18,INK,true));note.addView(text("Byte-change ranking produces hypotheses, not verified signal definitions. A target label does not decode RPM, speed or any manufacturer function.",13,MUTED,false));
  try{sessions=repo.list();}catch(Exception e){fail(e);sessions=Collections.emptyList();}
  if(sessions.size()<2){note.addView(text("Import at least two separate recordings to select a baseline and a labeled observation.",14,INK,true));note.addView(button("Import CSV",this::importCsv,true));return;}
  String[] names=new String[sessions.size()];for(int i=0;i<names.length;i++)names[i]=sessions.get(i).name+" • "+sessions.get(i).frames+" frames";
  LinearLayout selectors=card(body);baseline=choices(selectors,"Baseline recording",names);labeled=choices(selectors,"Labeled recording",names);
  baseline.setSelection(index(prefs.getString("baseline",""),0));labeled.setSelection(index(prefs.getString("labeled",""),1));
  target=choices(selectors,"Observation label",new String[]{"Unspecified","Engine RPM","Vehicle speed","Coolant temperature","Accelerator position","Battery voltage","Custom observation"});
  conditionA=new EditText(this);conditionA.setTextColor(INK);conditionA.setHintTextColor(MUTED);conditionA.setText("Baseline stationary observation");selectors.addView(conditionA);
  conditionB=new EditText(this);conditionB.setTextColor(INK);conditionB.setHintTextColor(MUTED);conditionB.setText("Labeled stationary observation");selectors.addView(conditionB);
  LinearLayout actions=row();action(actions,"Save labels",this::saveLabels,false);action(actions,"Compare",this::compare,true);action(actions,"Export analysis",this::exportAnalysis,false);body.addView(actions);
  results=col();body.addView(results);results.addView(text("Select two recordings, then Compare. Results remain unverified hypotheses.",13,MUTED,false));
  AdapterView.OnItemSelectedListener changed=new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int n,long id){saveDraft();restoreDraft();candidates=null;results.removeAllViews();results.addView(text("Selection changed. Compare the selected recordings.",13,MUTED,false));}};
  activeDraftKey=null;restoreDraft();baseline.setOnItemSelectedListener(changed);labeled.setOnItemSelectedListener(changed);
  if(repo.unreadableCount()>0)body.addView(text(repo.unreadableCount()+" unreadable recording folders preserved; healthy recordings remain available.",12,MUTED,false));
 }
 private int index(String id,int fallback){for(int i=0;i<sessions.size();i++)if(sessions.get(i).id.equals(id))return i;return Math.min(fallback,sessions.size()-1);}
 private CanSessionRepository.Session selected(Spinner s){return sessions.get(s.getSelectedItemPosition());}
 private boolean different(){if(!pairKey().equals(activeDraftKey)){saveDraft();restoreDraft();}if(selected(baseline).id.equals(selected(labeled).id)){note("Choose separate recordings","Baseline and labeled recording must be different.");return false;}return true;}
 private String pairKey(){return "pair."+selected(baseline).id+"."+selected(labeled).id+".";}
 private void saveDraft(){if(activeDraftKey==null||target==null||conditionA==null||conditionB==null)return;prefs.edit().putString(activeDraftKey+"signal",target.getSelectedItem().toString()).putString(activeDraftKey+"conditionA",conditionA.getText().toString()).putString(activeDraftKey+"conditionB",conditionB.getText().toString()).apply();}
 private void restoreDraft(){try{activeDraftKey=pairKey();CanSessionRepository.ObservationLabels labels=repo.labels(selected(baseline).id,selected(labeled).id);String signal=prefs.getString(activeDraftKey+"signal",labels.signal);for(int i=0;i<target.getCount();i++)if(signal.equals(target.getItemAtPosition(i).toString())){target.setSelection(i);break;}conditionA.setText(prefs.getString(activeDraftKey+"conditionA",labels.baselineCondition));conditionB.setText(prefs.getString(activeDraftKey+"conditionB",labels.labeledCondition));prefs.edit().putString("baseline",selected(baseline).id).putString("labeled",selected(labeled).id).apply();}catch(Exception e){activeDraftKey=null;fail(e);}}
 private void selection(){saveDraft();prefs.edit().putString("baseline",selected(baseline).id).putString("labeled",selected(labeled).id).apply();}

 private void saveLabels(){if(!different())return;try{selection();String signal=target.getSelectedItem().toString();repo.label(selected(baseline).id,"BASELINE",signal,conditionA.getText().toString());repo.label(selected(labeled).id,"LABELED",signal,conditionB.getText().toString());note("Labels saved","Observation metadata persisted. No signal identity has been verified.");}catch(Exception e){fail(e);}}
 private void compare(){if(!different())return;candidates=null;selection();String a=selected(baseline).id,b=selected(labeled).id,signal=target.getSelectedItem().toString(),ca=conditionA.getText().toString(),cb=conditionB.getText().toString();async(()->{try{List<CanCandidateFinder.Candidate> ranked=CanCandidateFinder.rank(repo.read(a),repo.read(b));display(()->{if(tab!=1||!selected(baseline).id.equals(a)||!selected(labeled).id.equals(b))return;candidates=ranked;analysisA=a;analysisB=b;analysisSignal=signal;analysisConditionA=ca;analysisConditionB=cb;renderResults();});}catch(Exception e){display(()->fail(e));}});}
 private void renderResults(){
  results.removeAllViews();results.addView(text(candidates.size()+" changed-byte hypotheses • not verified signals",17,INK,true));
  if(candidates.isEmpty())results.addView(text("No qualifying change: each matching ID, format and byte requires at least two samples in each recording.",13,MUTED,false));
  for(int i=0;i<Math.min(30,candidates.size());i++){CanCandidateFinder.Candidate c=candidates.get(i);LinearLayout card=card(results);card.addView(text(String.format(Locale.ROOT,"%s 0x%X • byte %d",c.extended?"EXT":"STD",c.arbitrationId,c.byteIndex),17,CYAN,true));card.addView(text(String.format(Locale.ROOT,"Baseline %.2f (%d samples) → labeled %.2f (%d samples)\nChange %+.2f • heuristic score %.3f\nNot an identification probability or decoded vehicle unit.",c.baselineMean,c.baselineSamples,c.labeledMean,c.labeledSamples,c.change,c.score),13,MUTED,false));}
  if(candidates.size()>30)results.addView(text("Showing top 30. JSON export includes all ranked hypotheses.",12,MUTED,false));
  finderScroll.post(()->finderScroll.smoothScrollTo(0,results.getTop()));
 }
 private void exportAnalysis(){if(candidates==null||!selected(baseline).id.equals(analysisA)||!selected(labeled).id.equals(analysisB)){note("Compare first","Run Compare for the current selections before exporting.");return;}try{JSONObject o=new JSONObject();o.put("source",CanSessionRepository.SOURCE);o.put("interpretation","BYTE_CHANGE_HYPOTHESES_NOT_VERIFIED_SIGNALS");o.put("baseline_id",analysisA);o.put("labeled_id",analysisB);o.put("observation_label",analysisSignal);o.put("baseline_name",repo.get(analysisA).name);o.put("labeled_name",repo.get(analysisB).name);o.put("baseline_condition",analysisConditionA);o.put("labeled_condition",analysisConditionB);JSONArray array=new JSONArray();for(CanCandidateFinder.Candidate c:candidates){JSONObject item=new JSONObject();item.put("can_id",Long.toHexString(c.arbitrationId).toUpperCase(Locale.ROOT));item.put("format",c.extended?"EXTENDED":"STANDARD");item.put("byte_index",c.byteIndex);item.put("baseline_samples",c.baselineSamples);item.put("labeled_samples",c.labeledSamples);item.put("baseline_mean",c.baselineMean);item.put("labeled_mean",c.labeledMean);item.put("change",c.change);item.put("heuristic_score",c.score);array.put(item);}o.put("candidates",array);export(o.toString(2),"application/json","autodiag-offline-analysis.json");}catch(Exception e){fail(e);}}
 private void decodeFrame(){
  if(frames.isEmpty()){note("No frames","Import or open an external recording first.");return;}
  LinearLayout form=col();form.setPadding(dp(16),dp(8),dp(16),dp(8));
  form.addView(text("Offline candidate definition — never a confirmed vehicle signal",13,MUTED,false));
  EditText id=new EditText(this);id.setHint("CAN ID hex");id.setText(Long.toHexString(frames.get(0).arbitrationId));form.addView(id);
  EditText start=new EditText(this);start.setHint("Start bit (DBC LSB0 numbering)");start.setText("0");form.addView(start);
  EditText length=new EditText(this);length.setHint("Bit length 1..63");length.setText("8");form.addView(length);
  Spinner endian=choices(form,"Endianness",new String[]{"Intel little endian","Motorola DBC big endian"});
  CheckBox signed=new CheckBox(this);signed.setText("Signed");signed.setTextColor(INK);form.addView(signed);
  EditText scale=new EditText(this);scale.setHint("Scale");scale.setText("1");form.addView(scale);
  EditText offset=new EditText(this);offset.setHint("Offset");offset.setText("0");form.addView(offset);
  ScrollView scroll=new ScrollView(this);scroll.addView(form);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Decode candidate").setView(scroll).setPositiveButton("Decode",null).setNegativeButton("Cancel",null).create();
  dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
   try{
    long canId=Long.parseLong(id.getText().toString().trim(),16);int bit=Integer.parseInt(start.getText().toString().trim()),bits=Integer.parseInt(length.getText().toString().trim());
    double factor=Double.parseDouble(scale.getText().toString()),bias=Double.parseDouble(offset.getText().toString());
    StringBuilder output=new StringBuilder("OFFLINE CANDIDATE · UNCONFIRMED\n");int count=0,invalid=0;long first=-1,last=-1;
    for(CanSignalDecoder.Frame f:frames)if(f.arbitrationId==canId){
     try{long raw=endian.getSelectedItemPosition()==0?CanSignalDecoder.littleEndian(f,bit,bits,signed.isChecked()):CanSignalDecoder.bigEndian(f,bit,bits,signed.isChecked());
      double physical=CanSignalDecoder.physical(raw,factor,bias);if(!Double.isFinite(physical))throw new IllegalArgumentException("Non-finite value");
      if(first<0)first=f.timestampMs;last=f.timestampMs;if(count++<20)output.append(f.timestampMs).append(" ms: ").append(physical).append("\n");
     }catch(IllegalArgumentException e){invalid++;}
    }
    if(count==0)throw new IllegalArgumentException("No matching decodable frames; check ID and bit range");
    output.append("Samples: ").append(count).append("; incompatible payloads: ").append(invalid);
    output.append("\nFrequency: ").append(last>first?String.format(Locale.ROOT,"%.2f Hz",(count-1)*1000.0/(last-first)):"insufficient time span");
    String definition=id.getText()+"|"+bit+"|"+bits+"|"+endian.getSelectedItemPosition()+"|"+signed.isChecked()+"|"+factor+"|"+bias;
    new AlertDialog.Builder(this).setTitle("Candidate results").setMessage(output.toString()).setPositiveButton("Save candidate",(d,w)->{prefs.edit().putString("candidate_definition",definition).apply();note("Candidate saved","Definition saved locally as UNCONFIRMED. Physical repeatability is not established.");}).setNeutralButton("Export JSON",(d,w)->{try{JSONObject o=new JSONObject();o.put("state","UNCONFIRMED_CANDIDATE");o.put("source",CanSessionRepository.SOURCE);o.put("definition",definition);o.put("samples",countFrames(canId));export(o.toString(2),"application/json","autodiag-candidate.json");}catch(Exception e){fail(e);}}).setNegativeButton("Close",null).show();
   }catch(Exception e){fail(e);}
  }));dialog.show();
 }
 private int countFrames(long id){int n=0;for(CanSignalDecoder.Frame f:frames)if(f.arbitrationId==id)n++;return n;}

 @Override public boolean onKeyDown(int key,KeyEvent event){
  boolean pad=(event.getSource()&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD;
  if(!pad)return super.onKeyDown(key,event);
  boolean swap=getSharedPreferences("autodiag_controller",0).getBoolean("swap_ab",false);
  int confirm=swap?KeyEvent.KEYCODE_BUTTON_B:KeyEvent.KEYCODE_BUTTON_A;
  int back=swap?KeyEvent.KEYCODE_BUTTON_A:KeyEvent.KEYCODE_BUTTON_B;
  if(key==confirm){if(event.getRepeatCount()==0){View focused=getCurrentFocus();if(focused!=null)focused.performClick();}return true;}
  if(key==back){if(event.getRepeatCount()==0)onBackPressed();return true;}
  if(key==KeyEvent.KEYCODE_BUTTON_L1||key==KeyEvent.KEYCODE_BUTTON_R1){if(event.getRepeatCount()==0){show(tab==0?1:0);}return true;}
  return super.onKeyDown(key,event);
 }

}
