package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class CanTraceAnalysisTest {
 private CanSignalDecoder.Frame f(long t,long id,boolean ext){return new CanSignalDecoder.Frame(t,id,ext,new byte[]{1});}
 @Test public void emptyTraceHasNoInventedGroups(){assertTrue(CanTraceAnalysis.groups(List.of()).isEmpty());}
 @Test public void frequencyUsesElapsedTimestampSpan(){CanTraceAnalysis.Group g=CanTraceAnalysis.groups(List.of(f(100,256,false),f(200,256,false),f(300,256,false))).get(0);assertEquals(3,g.count);assertEquals(10,g.frequencyHz,.0001);assertEquals(100,g.minIntervalMs);assertEquals(100,g.maxIntervalMs);}
 @Test public void standardAndExtendedIdsRemainSeparate(){List<CanTraceAnalysis.Group> g=CanTraceAnalysis.groups(List.of(f(0,1,false),f(1,1,true)));assertEquals(2,g.size());assertFalse(g.get(0).extended);assertTrue(g.get(1).extended);}
 @Test public void duplicateTimesAreReportedWithoutInventedFrequency(){CanTraceAnalysis.Group g=CanTraceAnalysis.groups(List.of(f(0,1,false),f(0,1,false))).get(0);assertEquals(1,g.duplicateTimestamps);assertTrue(Double.isNaN(g.frequencyHz));}
 @Test public void reorderedInputIsCountedAndIntervalsAreSorted(){CanTraceAnalysis.Group g=CanTraceAnalysis.groups(List.of(f(300,1,false),f(100,1,false),f(200,1,false))).get(0);assertEquals(1,g.outOfOrder);assertEquals(100,g.firstMs);assertEquals(300,g.lastMs);assertEquals(10,g.frequencyHz,.0001);}
 @Test public void singleFrameFrequencyIsUnknown(){assertTrue(Double.isNaN(CanTraceAnalysis.groups(List.of(f(400,1,false))).get(0).frequencyHz));}
 @Test public void largeTimestampsKeepCorrectIntervals(){CanTraceAnalysis.Group g=CanTraceAnalysis.groups(List.of(f(Long.MAX_VALUE-200,1,false),f(Long.MAX_VALUE-100,1,false))).get(0);assertEquals(10,g.frequencyHz,.0001);}
}
