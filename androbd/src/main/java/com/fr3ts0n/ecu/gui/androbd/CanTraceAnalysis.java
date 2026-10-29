package com.fr3ts0n.ecu.gui.androbd;
import java.util.*;
/** Statistics from imported timestamps only; no acquisition or inferred vehicle signals. */
public final class CanTraceAnalysis {
 private CanTraceAnalysis() {}
 public static final class Group {
  public long id,firstMs,lastMs,minIntervalMs,maxIntervalMs;
  public boolean extended;
  public int count,duplicateTimestamps,outOfOrder;
  public double frequencyHz=Double.NaN;
 }
 public static List<Group> groups(List<CanSignalDecoder.Frame> frames) {
  Map<String,List<CanSignalDecoder.Frame>> byId=new TreeMap<>();
  for(CanSignalDecoder.Frame f:frames)byId.computeIfAbsent(String.format(Locale.ROOT,"%08X-%s",f.arbitrationId,f.extended),k->new ArrayList<>()).add(f);
  List<Group> result=new ArrayList<>();
  for(List<CanSignalDecoder.Frame> entries:byId.values()){
   Group g=new Group();g.id=entries.get(0).arbitrationId;g.extended=entries.get(0).extended;g.count=entries.size();
   long previous=entries.get(0).timestampMs;
   List<Long> times=new ArrayList<>();
   for(CanSignalDecoder.Frame f:entries){if(f.timestampMs<previous)g.outOfOrder++;previous=f.timestampMs;times.add(f.timestampMs);}
   Collections.sort(times);g.firstMs=times.get(0);g.lastMs=times.get(times.size()-1);
   g.minIntervalMs=Long.MAX_VALUE;
   for(int i=1;i<times.size();i++){long delta=times.get(i)-times.get(i-1);if(delta==0)g.duplicateTimestamps++;else{g.minIntervalMs=Math.min(g.minIntervalMs,delta);g.maxIntervalMs=Math.max(g.maxIntervalMs,delta);}}
   if(g.minIntervalMs==Long.MAX_VALUE)g.minIntervalMs=0;
   long span=g.lastMs-g.firstMs;
   if(g.count>1&&span>0)g.frequencyHz=(g.count-1)*1000.0/span;
   result.add(g);
  }
  return result;
 }
}
