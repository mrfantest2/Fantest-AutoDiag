package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;import java.io.*;import java.util.*;import static org.junit.Assert.*;
public class TopdonPlaybackCsvTest {
 @Test public void importsValues()throws Exception{
  List<TopdonPlaybackCsv.Sample> s=TopdonPlaybackCsv.parse(new StringReader("ecu,measurement,value,unit\n$7E8,Coolant,195.8,F\n$7E9,DTC count,0,count\n"));
  assertEquals(2,s.size());assertEquals("$7E8",s.get(0).ecu);assertEquals("195.8",s.get(0).value);
 }
 @Test public void rejectsBadColumns()throws Exception{
  try{TopdonPlaybackCsv.parse(new StringReader("7E8,temp\n"));fail();}catch(IOException expected){assertTrue(expected.getMessage().contains("4 columns"));}
 }
 @Test public void rejectsEmpty()throws Exception{
  try{TopdonPlaybackCsv.parse(new StringReader("ecu,measurement,value,unit\n"));fail();}catch(IOException expected){assertTrue(expected.getMessage().contains("No playback"));}
 }
 @Test public void readsPlaybackTime()throws Exception{List<TopdonPlaybackCsv.Sample> samples=TopdonPlaybackCsv.parse(new StringReader("ecu,measurement,value,unit,playback_ms\n$7E8,Coolant,195.8,F,1200\n"));assertEquals(1200L,samples.get(0).playbackMs);}
 @Test public void rejectsNegativePlaybackTime()throws Exception{try{TopdonPlaybackCsv.parse(new StringReader("$7E8,Coolant,195.8,F,-1\n"));fail();}catch(IOException expected){assertTrue(expected.getMessage().contains("playback_ms"));}}
}