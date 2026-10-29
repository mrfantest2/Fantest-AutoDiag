package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;import java.nio.file.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;
public class CanSessionRepositoryTest {
 private File root;private CanSessionRepository repo;
 @Before public void setup()throws Exception{root=Files.createTempDirectory("autodiag-can").toFile();repo=new CanSessionRepository(root);}
 private List<CanSignalDecoder.Frame> frames(){return Arrays.asList(CanSignalDecoder.parse(1,"123","1122",false),CanSignalDecoder.parse(2,"123","3344",false));}
 @Test public void recordingsSurviveReopenWithOriginalFrames()throws Exception{
  CanSessionRepository.Session s=repo.save("test.csv",frames());repo=new CanSessionRepository(root);assertEquals(1,repo.list().size());assertEquals(2,repo.read(s.id).size());assertEquals("3344",repo.read(s.id).get(1).hex());assertEquals(CanSessionRepository.SOURCE,repo.get(s.id).source);
 }
 @Test public void labelsPersistWithoutChangingFrames()throws Exception{
  CanSessionRepository.Session s=repo.save("test.csv",frames());repo.label(s.id,"BASELINE","Engine RPM","Stationary idle");repo=new CanSessionRepository(root);assertEquals("BASELINE",repo.get(s.id).role);assertEquals("Engine RPM",repo.get(s.id).signal);assertEquals("3344",repo.read(s.id).get(1).hex());
 }
 @Test public void failedAndEmptyImportsDoNotEraseExistingRecordings()throws Exception{
  repo.save("good.csv",frames());try{repo.save("empty",Collections.emptyList());fail();}catch(IOException expected){}assertEquals(1,repo.list().size());assertEquals(2,repo.read(repo.list().get(0).id).size());
 }
 @Test public void callerNamesCannotControlStoragePaths()throws Exception{
  repo.save("../../outside",frames());assertEquals(1,repo.list().size());try{repo.read("../outside");fail();}catch(IOException expected){}
 }
 @Test public void separateImportsHaveSeparateIdentities()throws Exception{
  String a=repo.save("same.csv",frames()).id,b=repo.save("same.csv",frames()).id;assertNotEquals(a,b);assertEquals(2,repo.list().size());
 }
 @Test public void corruptMetadataIsReportedAndHealthySessionsRemain()throws Exception{
  repo.save("good",frames());File bad=new File(root,UUID.randomUUID().toString());assertTrue(bad.mkdir());assertEquals(1,repo.list().size());assertEquals(1,repo.unreadableCount());
 }
 @Test public void observationLabelsRestorePerRecordingRatherThanGlobalDefaults()throws Exception{
  String a=repo.save("baseline",frames()).id,b=repo.save("labeled",frames()).id,c=repo.save("another",frames()).id;repo.label(a,"BASELINE","Engine RPM","Stationary idle");repo.label(b,"LABELED","Engine RPM","Passive observation");repo.label(c,"LABELED","Voltage","Ignition off");repo=new CanSessionRepository(root);CanSessionRepository.ObservationLabels pair=repo.labels(a,b);assertEquals("Engine RPM",pair.signal);assertEquals("Stationary idle",pair.baselineCondition);assertEquals("Passive observation",pair.labeledCondition);CanSessionRepository.ObservationLabels other=repo.labels(a,c);assertEquals("Voltage",other.signal);assertEquals("Ignition off",other.labeledCondition);
 }
 @After public void cleanup()throws Exception{try(java.util.stream.Stream<Path> paths=Files.walk(root.toPath())){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException ignored){}});}}
}
