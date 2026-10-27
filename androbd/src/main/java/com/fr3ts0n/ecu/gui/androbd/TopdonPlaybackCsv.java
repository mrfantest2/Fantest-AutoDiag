package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;import java.util.*;
/** Offline transcription only. Does not decode TOPDON proprietary recordings. */
public final class TopdonPlaybackCsv {
 private TopdonPlaybackCsv(){}
 public static final class Sample {
  public final String ecu,measurement,value,unit; public final long playbackMs;
  Sample(String e,String m,String v,String u){this(e,m,v,u,-1);} Sample(String e,String m,String v,String u,long t){ecu=e;measurement=m;value=v;unit=u;playbackMs=t;}
 }
 public static List<Sample> parse(Reader input)throws IOException{
  if(input==null)throw new IOException("Missing input");
  BufferedReader r=new BufferedReader(input);List<Sample> out=new ArrayList<>();
  String line;int row=0;long size=0;
  while((line=r.readLine())!=null){
   row++;size+=line.length()+1;if(size>1048576)throw new IOException("Playback CSV exceeds 1 MiB");
   if(row==1&&line.startsWith("\uFEFF"))line=line.substring(1);
   if(line.trim().isEmpty()||line.trim().startsWith("#"))continue;
   String[] f=line.split(",",-1);
   if(f.length!=4&&f.length!=5)throw new IOException("Row "+row+": expected 4 columns or 5 with playback_ms");
   if(out.isEmpty()&&f[0].trim().equalsIgnoreCase("ecu")&&f[1].trim().equalsIgnoreCase("measurement")&&f[2].trim().equalsIgnoreCase("value")&&f[3].trim().equalsIgnoreCase("unit")&&(f.length==4||f[4].trim().equalsIgnoreCase("playback_ms")))continue;
   for(String v:f)if(v.trim().isEmpty()||v.length()>160)throw new IOException("Row "+row+": invalid field");
   String ecu=f[0].trim().toUpperCase(Locale.ROOT);
   if(!ecu.matches("(\\$)?[0-9A-F]{3,8}"))throw new IOException("Row "+row+": invalid ECU");
   long ms=-1;if(f.length==5){try{ms=Long.parseLong(f[4].trim());if(ms<0)throw new NumberFormatException();}catch(NumberFormatException ex){throw new IOException("Row "+row+": invalid playback_ms",ex);}}out.add(new Sample(ecu,f[1].trim(),f[2].trim(),f[3].trim(),ms));
   if(out.size()>5000)throw new IOException("Too many samples");
  }
  if(out.isEmpty())throw new IOException("No playback measurements");
  return Collections.unmodifiableList(out);
 }
}