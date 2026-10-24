package com.fr3ts0n.ecu.gui.androbd;
import java.util.*;

/** Offline-only ranking of raw-CAN changes. Results are hypotheses, never verified vehicle signals. */
public final class CanCandidateFinder {
 private CanCandidateFinder(){}
 public static final class Candidate {
  public final long arbitrationId;
  public final int byteIndex;
  public final boolean extended;
  public final int baselineSamples,labeledSamples;
  public final double baselineMean,labeledMean,change,score;
  Candidate(long id,boolean extended,int idx,int a,int b,double am,double bm,double score){
   this.extended=extended;
   this.arbitrationId=id;this.byteIndex=idx;this.baselineSamples=a;this.labeledSamples=b;
   this.baselineMean=am;this.labeledMean=bm;this.change=bm-am;this.score=score;
  }
 }
 public static List<Candidate> rank(List<CanSignalDecoder.Frame> baseline,List<CanSignalDecoder.Frame> labeled) {
  if(baseline==null||labeled==null)throw new IllegalArgumentException("Missing observations");
  Map<String,long[]> left=aggregate(baseline),right=aggregate(labeled);
  ArrayList<Candidate> result=new ArrayList<>();
  for(Map.Entry<String,long[]> entry:left.entrySet()){
   long[] a=entry.getValue(),b=right.get(entry.getKey());
   if(b==null||a[1]<2||b[1]<2)continue;
   double am=(double)a[0]/a[1],bm=(double)b[0]/b[1];
   double delta=Math.abs(bm-am);
   if(delta<1)continue;
   String[] key=entry.getKey().split(":");
   double consistency=Math.min(a[1],b[1])/(double)Math.max(a[1],b[1]);
   double score=Math.min(0.75,(delta/255.0)*0.6+consistency*0.15);
   result.add(new Candidate(Long.parseLong(key[1]),key[0].equals("E"),Integer.parseInt(key[2]),(int)a[1],(int)b[1],am,bm,score));
  }
  result.sort((a,b)->{int c=Double.compare(b.score,a.score);if(c!=0)return c;c=Long.compare(a.arbitrationId,b.arbitrationId);if(c!=0)return c;c=Boolean.compare(a.extended,b.extended);return c!=0?c:Integer.compare(a.byteIndex,b.byteIndex);});
  return result;
 }
 private static Map<String,long[]> aggregate(List<CanSignalDecoder.Frame> frames) {
  Map<String,long[]> result=new HashMap<>();
  for(CanSignalDecoder.Frame f:frames)for(int i=0;i<f.payload.length;i++){
   String key=(f.extended?"E:":"S:")+f.arbitrationId+":"+i;
   if(!result.containsKey(key)&&result.size()>=32768)throw new IllegalArgumentException("Trace exceeds analysis complexity limit (32768 byte channels). Split recordings before comparison.");
   long[] stats=result.computeIfAbsent(key,k->new long[2]);
   stats[0]+=f.payload[i]&255;stats[1]++;
  }
  return result;
 }
}
