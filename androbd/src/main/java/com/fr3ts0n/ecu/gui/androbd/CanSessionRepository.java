package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Private, append-only imported recordings. Labels never establish source authenticity. */
public final class CanSessionRepository {
 public static final String SOURCE="EXTERNAL_CSV_UNVERIFIED";
 private final File root;
 private int unreadable;
 public static final class Session {
  public final String id,name,source,role,signal,condition;
  public final long created;
  public final int frames;
  Session(String id,Properties p)throws IOException{
   this.id=id;name=p.getProperty("name","Imported recording");source=p.getProperty("source",SOURCE);
   role=p.getProperty("role","UNLABELED");signal=p.getProperty("signal","");condition=p.getProperty("condition","");
   try{created=Long.parseLong(p.getProperty("created"));frames=Integer.parseInt(p.getProperty("frames"));}catch(Exception e){throw new IOException("Invalid recording metadata",e);}
  }
 }
 public CanSessionRepository(File root)throws IOException{this.root=root;if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Cannot create recording directory");}
 private File folder(String id)throws IOException{
  if(id==null||!id.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}"))throw new IOException("Invalid recording ID");
  return new File(root,id);
 }
 private Properties metadata(File folder)throws IOException{
  Properties p=new Properties();try(Reader r=new InputStreamReader(new FileInputStream(new File(folder,"metadata.properties")),StandardCharsets.UTF_8)){p.load(r);}return p;
 }
 private void metadata(File folder,Properties p)throws IOException{
  File next=new File(folder,"metadata-"+UUID.randomUUID()+".tmp"),target=new File(folder,"metadata.properties");
  try{try(Writer w=new OutputStreamWriter(new FileOutputStream(next),StandardCharsets.UTF_8)){p.store(w,"AutoDiag imported trace metadata");}
   try{Files.move(next.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(next.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING);}
  }finally{if(next.exists())next.delete();}
 }
 public synchronized Session save(String name,List<CanSignalDecoder.Frame> frames)throws IOException{
  if(frames==null||frames.isEmpty()||frames.size()>20000)throw new IOException("Recording must contain 1..20000 frames");
  if(list().size()>=128)throw new IOException("Recording library limit reached (128). Existing files are preserved.");
  CanRecordingStore store=new CanRecordingStore(20000);
  for(CanSignalDecoder.Frame f:frames)store.accept(f);
  String id=UUID.randomUUID().toString();File stage=new File(root,".import-"+id),target=folder(id);
  if(!stage.mkdir())throw new IOException("Cannot stage recording");
  try{
   try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(stage,"trace.csv")),StandardCharsets.UTF_8)){w.write(store.csv());}
   Properties p=new Properties();p.setProperty("name",name==null||name.trim().isEmpty()?"Imported recording":name.trim().substring(0,Math.min(100,name.trim().length())));
   p.setProperty("source",SOURCE);p.setProperty("created",Long.toString(System.currentTimeMillis()));p.setProperty("frames",Integer.toString(frames.size()));p.setProperty("role","UNLABELED");
   metadata(stage,p);
   try{Files.move(stage.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(stage.toPath(),target.toPath());}
   return new Session(id,p);
  }finally{File[] files=stage.listFiles();if(files!=null){for(File f:files)f.delete();stage.delete();}}
 }
 public synchronized List<Session> list()throws IOException{
  File[] dirs=root.listFiles();if(dirs==null)throw new IOException("Cannot read recording library");
  unreadable=0;List<Session> result=new ArrayList<>();
  for(File dir:dirs)if(dir.isDirectory()&&!dir.getName().startsWith(".")){try{folder(dir.getName());result.add(new Session(dir.getName(),metadata(dir)));}catch(IOException e){unreadable++;}}
  result.sort((a,b)->{int c=Long.compare(b.created,a.created);return c!=0?c:a.id.compareTo(b.id);});return result;
 }
 public synchronized int unreadableCount(){return unreadable;}
 public static final class ObservationLabels {
  public final String signal,baselineCondition,labeledCondition;
  ObservationLabels(Session a,Session b){signal=!b.signal.isEmpty()?b.signal:!a.signal.isEmpty()?a.signal:"Unspecified";baselineCondition=a.condition.isEmpty()?"Baseline stationary observation":a.condition;labeledCondition=b.condition.isEmpty()?"Labeled stationary observation":b.condition;}
 }
 public synchronized ObservationLabels labels(String baseline,String labeled)throws IOException{return new ObservationLabels(get(baseline),get(labeled));}
 public synchronized Session get(String id)throws IOException{return new Session(id,metadata(folder(id)));}
 public synchronized List<CanSignalDecoder.Frame> read(String id)throws IOException{
  try(Reader r=new InputStreamReader(new FileInputStream(new File(folder(id),"trace.csv")),StandardCharsets.UTF_8)){return CanTraceImporter.csv(r);}
 }
 public synchronized void label(String id,String role,String signal,String condition)throws IOException{
  if(!Arrays.asList("UNLABELED","BASELINE","LABELED").contains(role))throw new IOException("Invalid observation role");
  File folder=folder(id);Properties p=metadata(folder);p.setProperty("role",role);p.setProperty("signal",shortText(signal));p.setProperty("condition",shortText(condition));metadata(folder,p);
 }
 private String shortText(String value){return value==null?"":value.substring(0,Math.min(160,value.length()));}
}
