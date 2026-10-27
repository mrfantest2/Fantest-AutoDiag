package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;import java.util.*;
/** Offline transcription only. Does not decode TOPDON proprietary recordings. */
public final class TopdonPlaybackCsv {
 private TopdonPlaybackCsv(){}
 public static final class Sample {
  public final String ecu,measurement,value,unit;
  Sample(String e,String m,String v,String u){ecu=e;measurement=m;value=v;unit=u;}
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
   if(f.length!=4)throw new IOException("Row "+row+": expected 4 columns");
   if(out.isEmpty()&&f[0].trim().equalsIgnoreCase("ecu")&&f[1].trim().equalsIgnoreCase("measurement")&&f[2].trim().equalsIgnoreCase("value")&&f[3].trim().equalsIgnoreCase("unit"))continue;
   for(String v:f)if(v.trim().isEmpty()||v.length()>160)throw new IOException("Row "+row+": invalid field");
   String ecu=f[0].trim().toUpperCase(Locale.ROOT);
   if(!ecu.matches("(\\$)?[0-9A-F]{3,8}"))throw new IOException("Row "+row+": invalid ECU");
   out.add(new Sample(ecu,f[1].trim(),f[2].trim(),f[3].trim()));
   if(out.size()>5000)throw new IOException("Too many samples");
  }
  if(out.isEmpty())throw new IOException("No playback measurements");
  return Collections.unmodifiableList(out);
 }
}