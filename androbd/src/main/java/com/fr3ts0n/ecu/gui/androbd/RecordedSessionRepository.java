package com.fr3ts0n.ecu.gui.androbd;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Private, append-only recorded-diagnostics sessions imported from the offline
 * engineering conversion of a selected official TopScan recording. Kept fully
 * separate from CAN frame storage: decoded OBD rows must never enter the raw
 * CAN importer. Stored values stay display strings; units unverified; event
 * order only. Provenance metadata never establishes source authenticity.
 */
public final class RecordedSessionRepository {
 public static final String SOURCE="TOPSCAN_RECORDED_EVENTS_UNVERIFIED";
 private final File root;
 private int unreadable;
 public static final class Session {
  public final String id,name,sourceApp,recordingId,source,warnings;
  public final long created;
  public final int events;
  Session(String id,Properties p)throws IOException{
   this.id=id;name=p.getProperty("name","Imported recorded session");
   source=p.getProperty("source",SOURCE);sourceApp=p.getProperty("source_app","");
   recordingId=p.getProperty("recording_id","");warnings=p.getProperty("warnings","");
   try{created=Long.parseLong(p.getProperty("created"));events=Integer.parseInt(p.getProperty("events"));}catch(Exception e){throw new IOException("Invalid recorded session metadata",e);}
  }
 }
 public RecordedSessionRepository(File root)throws IOException{this.root=root;if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Cannot create recorded session directory");}
 private File folder(String id)throws IOException{
  if(id==null||!id.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}"))throw new IOException("Invalid recorded session ID");
  return new File(root,id);
 }
 private Properties metadata(File folder)throws IOException{
  Properties p=new Properties();try(Reader r=new InputStreamReader(new FileInputStream(new File(folder,"metadata.properties")),StandardCharsets.UTF_8)){p.load(r);}return p;
 }
 private void metadata(File folder,Properties p)throws IOException{
  File next=new File(folder,"metadata-"+UUID.randomUUID()+".tmp"),target=new File(folder,"metadata.properties");
  try{try(Writer w=new OutputStreamWriter(new FileOutputStream(next),StandardCharsets.UTF_8)){p.store(w,"AutoDiag recorded diagnostics metadata");}
   try{Files.move(next.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(next.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING);}
  }finally{if(next.exists())next.delete();}
 }
 public synchronized Session save(String name,RecordedParams.Document document)throws IOException{
  if(document==null||document.samples==null||document.samples.isEmpty()||document.samples.size()>RecordedParams.MAX_EVENTS)throw new IOException("Recorded session must contain 1.."+RecordedParams.MAX_EVENTS+" events");
  if(list().size()>=128)throw new IOException("Recorded session library limit reached (128). Existing files are preserved.");
  String id=UUID.randomUUID().toString();File stage=new File(root,".import-"+id),target=folder(id);
  if(!stage.mkdir())throw new IOException("Cannot stage recorded session");
  try{
   try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(stage,"events.csv")),StandardCharsets.UTF_8)){w.write(RecordedParams.csv(document.provenance,document.samples));}
   Properties p=new Properties();
   String trimmed=name==null||name.trim().isEmpty()?"Imported recorded session":name.trim().substring(0,Math.min(100,name.trim().length()));
   p.setProperty("name",trimmed);
   p.setProperty("source",SOURCE);
   p.setProperty("source_app",document.provenance.sourceApp.substring(0,Math.min(160,document.provenance.sourceApp.length())));
   String recording=document.provenance.recordingId;
   if(!recording.isEmpty()&&!recording.matches("[A-Za-z0-9._:\\-]{1,64}"))throw new IOException("Invalid export recording identifier");
   p.setProperty("recording_id",recording);
   p.setProperty("created",Long.toString(System.currentTimeMillis()));
   p.setProperty("events",Integer.toString(document.samples.size()));
   StringBuilder warnings=new StringBuilder();
   for(String warning:document.provenance.warnings){
    if(warnings.length()>0)warnings.append(" | ");
    warnings.append(warning.replace('\n',' ').replace('\r',' ').substring(0,Math.min(160,warning.length())));
   }
   warnings.append(warnings.length()>0?" | ":"").append("Units unverified").append(" | ").append("Event order only; no timestamps");
   p.setProperty("warnings",warnings.substring(0,Math.min(1000,warnings.length())));
   metadata(stage,p);
   try{Files.move(stage.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(stage.toPath(),target.toPath());}
   return new Session(id,p);
  }finally{File[] files=stage.listFiles();if(files!=null){for(File f:files)f.delete();stage.delete();}}
 }
 public synchronized List<Session> list()throws IOException{
  File[] dirs=root.listFiles();if(dirs==null)throw new IOException("Cannot read recorded session library");
  unreadable=0;List<Session> result=new ArrayList<>();
  for(File dir:dirs)if(dir.isDirectory()&&!dir.getName().startsWith(".")){try{folder(dir.getName());result.add(new Session(dir.getName(),metadata(dir)));}catch(IOException e){unreadable++;}}
  result.sort((a,b)->{int c=Long.compare(b.created,a.created);return c!=0?c:a.id.compareTo(b.id);});return result;
 }
 public synchronized int unreadableCount(){return unreadable;}
 public synchronized Session get(String id)throws IOException{return new Session(id,metadata(folder(id)));}
 public synchronized List<RecordedParams.Sample> read(String id)throws IOException{
  try(Reader r=new InputStreamReader(new FileInputStream(new File(folder(id),"events.csv")),StandardCharsets.UTF_8)){return RecordedParams.parse(r).samples;}
 }
}
