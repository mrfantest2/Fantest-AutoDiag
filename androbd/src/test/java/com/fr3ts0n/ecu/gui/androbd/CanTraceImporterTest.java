package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;
public class CanTraceImporterTest {
 @Test public void importsValidTrace()throws Exception {
  String csv="timestamp_ms,can_id,format,dlc,payload_hex\n100,123,STANDARD,2,ABCD\n101,18DAF110,EXTENDED,1,FF\n";
  List<CanSignalDecoder.Frame> frames=CanTraceImporter.csv(new StringReader(csv));
  assertEquals(2,frames.size());assertEquals("ABCD",frames.get(0).hex());assertTrue(frames.get(1).extended);
 }
 @Test public void rejectsDlcMismatch()throws Exception {
  try{CanTraceImporter.csv(new StringReader("100,123,STANDARD,8,FF\n"));fail("expected error");}catch(IOException expected){assertTrue(expected.getMessage().contains("DLC"));}
 }
 @Test public void storeRoundTrip()throws Exception {
  CanRecordingStore s=new CanRecordingStore(10);
  s.accept(CanSignalDecoder.parse(100,"123","AABB",false));
  assertEquals(1,CanTraceImporter.csv(new StringReader(s.csv())).size());
 }
 @Test public void acceptsBomAndCommentsBeforeCanonicalHeader()throws Exception{
  assertEquals(1,CanTraceImporter.csv(new java.io.StringReader("\uFEFF# external recording\n timestamp_ms,can_id,format,dlc,payload_hex\n1,123,STANDARD,1,0A\n")).size());
 }
 @Test public void exportedCsvRoundtripsWithoutLosingFormatOrPayload()throws Exception{
  CanRecordingStore store=new CanRecordingStore(10);store.accept(CanSignalDecoder.parse(7,"123","00FF",false));store.accept(CanSignalDecoder.parse(9,"1ABCDE","",true));
  java.util.List<CanSignalDecoder.Frame> frames=CanTraceImporter.csv(new java.io.StringReader(store.csv()));assertEquals(2,frames.size());assertTrue(frames.get(1).extended);assertEquals(0x1ABCDE,frames.get(1).arbitrationId);assertEquals("00FF",frames.get(0).hex());assertEquals(9,frames.get(1).timestampMs);
 }
}
