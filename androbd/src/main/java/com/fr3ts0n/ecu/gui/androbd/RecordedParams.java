package com.fr3ts0n.ecu.gui.androbd;

import java.io.BufferedReader;
import java.io.FilterReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parser for the offline engineering conversion of a selected official TopScan
 * recording (format TOPSCAN_SORT_JSON_LIST_V1, produced only by
 * tools/topscan_playback/topscan_recording_csv.py).
 *
 * Values are preserved exactly as recorded display strings; numeric parsing is
 * a convenience for display ranges, never a unit conversion. The format carries
 * no timestamps, so only event order exists. This parser never establishes
 * source authenticity: converted events are official-app acquisitions, not
 * independent AutoDiag vehicle communication, and not raw CAN frames.
 */
public final class RecordedParams {
 private RecordedParams(){}

 /** Canonical comment-keyed format name; files with a different stated format are rejected. */
 public static final String FORMAT="TOPSCAN_SORT_JSON_LIST_V1";
 public static final String SOURCE_APP="com.topdon.diag.topscan";
 public static final int MAX_EVENTS=5000;
 private static final long MAX_CHARS=4L*1024*1024;
 private static final int MAX_FIELD=160,MAX_ID=64;

 public static final class Sample{
  public final String ecu,measurement,value,unit;
  Sample(String ecu,String measurement,String value,String unit){this.ecu=ecu;this.measurement=measurement;this.value=value;this.unit=unit;}
  public boolean equalsIdentity(Sample other){return other!=null&&ecu.equals(other.ecu)&&measurement.equals(other.measurement)&&unit.equals(other.unit);}
 }

 /** Exporter metadata; absent keys stay empty strings and must not be invented. */
 public static final class Provenance{
  public final String source,sourceApp,recordingId,format;
  public final List<String> warnings;
  Provenance(String source,String sourceApp,String recordingId,String format,List<String> warnings){this.source=source;this.sourceApp=sourceApp;this.recordingId=recordingId;this.format=format;this.warnings=warnings;}
 }

 public static final class Document{
  public final Provenance provenance;
  public final List<Sample> samples;
  Document(Provenance provenance,List<Sample> samples){this.provenance=provenance;this.samples=samples;}
 }

 /** Parseable display value or null; strings like "195.8" and "91" both parse, "N/A" does not. */
 public static Double numeric(String value){
  if(value==null)return null;
  try{double parsed=Double.parseDouble(value.trim());return Double.isFinite(parsed)?parsed:null;}
  catch(NumberFormatException rejected){return null;}
 }

 public static Document parse(Reader input)throws IOException{
  if(input==null)throw new IOException("Missing recorded-events input");
  Reader bounded=new FilterReader(input){
   long used;
   private void count(int n)throws IOException{if(n>0&&(used+=n)>MAX_CHARS)throw new IOException("Recorded events exceed 4 MiB input limit");}
   @Override public int read(char[] b,int offset,int length)throws IOException{int n=super.read(b,offset,(int)Math.min(length,Math.max(1,MAX_CHARS-used+1)));count(n);return n;}
   @Override public int read()throws IOException{int value=super.read();if(value>=0)count(1);return value;}
  };
  BufferedReader reader=new BufferedReader(bounded);
  String source=null,sourceApp="",recordingId="",format="";
  List<Sample> samples=new ArrayList<>();
  Map<String,String> identityUnit=new LinkedHashMap<>();
  boolean headerSeen=false,warnUnits=false;
  String line;int row=0;
  while((line=reader.readLine())!=null){
   row++;if(row==1&&line.startsWith("\uFEFF"))line=line.substring(1);
   String trimmed=line.trim();
   if(trimmed.isEmpty())continue;
   if(trimmed.startsWith("#")){
    int split=trimmed.indexOf(":");
    if(split>1){
     String key=trimmed.substring(1,split).trim(),value=trimmed.substring(split+1).trim();
     if(key.equals("Source")){if(source!=null)throw new IOException("Row "+row+": duplicate Source comment");source=value.length()>MAX_FIELD?invalid(row,"oversize Source"):value;}
     else if(key.equals("Format")){if(!format.isEmpty())throw new IOException("Row "+row+": duplicate Format comment");format=value.length()>MAX_ID?invalid(row,"oversize Format"):value;}
     else if(key.equals("Source-App")){if(!sourceApp.isEmpty())throw new IOException("Row "+row+": duplicate Source-App comment");sourceApp=value.length()>MAX_FIELD?invalid(row,"oversize Source-App"):value;}
     else if(key.equals("Recording-ID")){if(!recordingId.isEmpty())throw new IOException("Row "+row+": duplicate Recording-ID comment");recordingId=value.length()>MAX_ID?invalid(row,"oversize Recording-ID"):value;}
    }
    continue;
   }
   if(!headerSeen){
    if(!trimmed.equalsIgnoreCase("ecu,measurement,value,unit"))throw new IOException("Row "+row+": expected canonical header ecu,measurement,value,unit");
    headerSeen=true;continue;
   }
   String[] fields=line.split(",",-1);
   if(fields.length!=4)throw new IOException("Row "+row+": expected 4 columns");
   String ecu=fields[0].trim(),measurement=fields[1].trim(),value=fields[2].trim(),unit=fields[3].trim();
   for(String field:new String[]{ecu,measurement,value,unit})if(field.isEmpty()||field.length()>MAX_FIELD)throw new IOException("Row "+row+": invalid field");
   if(!ecu.matches("(\\$)?[0-9A-Fa-f]{3,8}"))throw new IOException("Row "+row+": invalid ECU identity");
   ecu=ecu.toUpperCase(Locale.ROOT);
   if(samples.size()>=MAX_EVENTS)throw new IOException("Recorded events exceed "+MAX_EVENTS+"-event limit");
   if(!(unit.startsWith("UNVERIFIED source unit: ")))throw new IOException("Row "+row+": missing UNVERIFIED source unit marker");
   String identity=ecu+"\u0000"+measurement;
   String prior=identityUnit.get(identity);
   if(prior!=null&&!prior.equals(unit))warnUnits=true;
   identityUnit.put(identity,unit);
   samples.add(new Sample(ecu,measurement,value,unit));
  }
  List<String> warnings=new ArrayList<>();
  if(source==null||source.isEmpty())warnings.add("Exporter description not stated in file");
  if(recordingId.isEmpty())warnings.add("Original recording ID not present in export");
  if(warnUnits)warnings.add("Parameter unit label differs between samples");
  if(!headerSeen||samples.isEmpty())throw new IOException("No recorded parameter events");
  if(!format.isEmpty()&&!format.equals(FORMAT))throw new IOException("Unsupported export format "+format+" (expected "+FORMAT+" or no Format comment)");
  return new Document(new Provenance(source==null?"":source,sourceApp,recordingId,format,Collections.unmodifiableList(warnings)),samples);
 }

 private static String invalid(int row,String reason)throws IOException{throw new IOException("Row "+row+": "+reason);}

 /** Deterministic canonical serialization for private storage and provenance-explicit export. */
 public static String csv(Provenance provenance,List<Sample> samples){
  StringBuilder out=new StringBuilder("# Source: TopScan database recording, offline conversion\n");
  out.append("# Format: ").append(FORMAT).append('\n');
  out.append("# Source-App: ").append(!provenance.sourceApp.isEmpty()?provenance.sourceApp:"(not stated in original export)").append('\n');
  if(!provenance.recordingId.isEmpty())out.append("# Recording-ID: ").append(provenance.recordingId).append('\n');
  out.append("# Values preserved; units UNVERIFIED; event order only; time unknown\n");
  out.append("ecu,measurement,value,unit\n");
  for(Sample sample:samples){
   for(String field:new String[]{sample.ecu,sample.measurement,sample.value,sample.unit})
    if(field.isEmpty()||field.length()>MAX_FIELD||field.indexOf(',')>=0||field.indexOf('\n')>=0||field.indexOf('\r')>=0)
     throw new IllegalArgumentException("Sample field incompatible with canonical CSV");
   out.append(sample.ecu).append(',').append(sample.measurement).append(',').append(sample.value).append(',').append(sample.unit).append('\n');
  }
  return out.toString();
 }
}
