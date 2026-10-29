package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;import java.util.*;
/** Bounded CSV importer. Valid frame syntax does not establish the recording's authenticity. */
public final class CanTraceImporter {
 private CanTraceImporter(){}
 private static final long MAX_CHARS=4L*1024*1024;
 public static List<CanSignalDecoder.Frame> csv(Reader input)throws IOException{
  if(input==null)throw new IOException("Missing trace input");
  Reader bounded=new FilterReader(input){
   long used;
   private void count(int n)throws IOException{if(n>0&&(used+=n)>MAX_CHARS)throw new IOException("Trace exceeds 4 MiB input limit");}
   @Override public int read(char[] b,int offset,int length)throws IOException{int n=super.read(b,offset,(int)Math.min(length,Math.max(1,MAX_CHARS-used+1)));count(n);return n;}
   @Override public int read()throws IOException{int value=super.read();if(value>=0)count(1);return value;}
  };
  BufferedReader reader=new BufferedReader(bounded);List<CanSignalDecoder.Frame> frames=new ArrayList<>();
  String line;int row=0;boolean first=true;
  while((line=reader.readLine())!=null){
   row++;if(row==1&&line.startsWith("\uFEFF"))line=line.substring(1);
   if(line.trim().isEmpty()||line.trim().startsWith("#"))continue;
   String[] fields=line.split(",",-1);
   if(first){first=false;if(line.trim().equalsIgnoreCase("timestamp_ms,can_id,format,dlc,payload_hex"))continue;}
   if(fields.length!=5)throw new IOException("Row "+row+": expected 5 columns");
   try{
    long timestamp=Long.parseLong(fields[0].trim());String format=fields[2].trim();
    if(!format.equalsIgnoreCase("STANDARD")&&!format.equalsIgnoreCase("EXTENDED"))throw new IllegalArgumentException("format");
    int dlc=Integer.parseInt(fields[3].trim());CanSignalDecoder.Frame frame=CanSignalDecoder.parse(timestamp,fields[1].trim(),fields[4].trim(),format.equalsIgnoreCase("EXTENDED"));
    if(frame.payload.length!=dlc)throw new IllegalArgumentException("DLC mismatch");
    frames.add(frame);if(frames.size()>20000)throw new IOException("Trace exceeds 20000-frame limit");
   }catch(IllegalArgumentException e){throw new IOException("Row "+row+": "+e.getMessage(),e);}
  }return frames;
 }
}
