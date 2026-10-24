package com.fr3ts0n.ecu.gui.androbd;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class CanCandidateFinderTest {
 @Test public void ranksChangedBytesAsCandidatesOnly() {
  List<CanSignalDecoder.Frame> a=Arrays.asList(
   CanSignalDecoder.parse(1,"123","10 40",false),CanSignalDecoder.parse(2,"123","10 40",false));
  List<CanSignalDecoder.Frame> b=Arrays.asList(
   CanSignalDecoder.parse(3,"123","90 40",false),CanSignalDecoder.parse(4,"123","90 40",false));
  List<CanCandidateFinder.Candidate> c=CanCandidateFinder.rank(a,b);
  assertEquals(1,c.size());assertEquals(0,c.get(0).byteIndex);
  assertEquals(128.0,c.get(0).change,0.01);assertTrue(c.get(0).score<1);
 }
 @Test public void ignoresUnchangedAndInsufficientEvidence() {
  List<CanSignalDecoder.Frame> a=Arrays.asList(CanSignalDecoder.parse(1,"123","00",false));
  List<CanSignalDecoder.Frame> b=Arrays.asList(CanSignalDecoder.parse(2,"123","FF",false));
  assertTrue(CanCandidateFinder.rank(a,b).isEmpty());
 }
 @Test public void standardAndExtendedIdentifiersNeverMix(){
  List<CanSignalDecoder.Frame> a=Arrays.asList(CanSignalDecoder.parse(1,"123","00",false),CanSignalDecoder.parse(2,"123","00",false));
  List<CanSignalDecoder.Frame> b=Arrays.asList(CanSignalDecoder.parse(3,"123","FF",true),CanSignalDecoder.parse(4,"123","FF",true));
  assertTrue(CanCandidateFinder.rank(a,b).isEmpty());
 }
}
