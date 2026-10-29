package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;import java.nio.file.*;import java.util.*;import org.junit.*;import static org.junit.Assert.*;
public class RecordedSessionRepositoryTest {
 private File root;private RecordedSessionRepository repo;
 @Before public void setup()throws Exception{root=Files.createTempDirectory("autodiag-recorded").toFile();repo=new RecordedSessionRepository(root);}
 private RecordedParams.Document syntheticDocument(){
  RecordedParams.Provenance provenance=new RecordedParams.Provenance("TopScan database recording, offline conversion","com.topdon.diag.topscan","1793127825812",RecordedParams.FORMAT,new ArrayList<>());
  List<RecordedParams.Sample> samples=Arrays.asList(
   new RecordedParams.Sample("$7E0","Engine speed","1200","UNVERIFIED source unit: rpm"),
   new RecordedParams.Sample("$7E0","Engine speed","1212","UNVERIFIED source unit: rpm"),
   new RecordedParams.Sample("$7E8","Coolant","92.0","UNVERIFIED source unit: deg.C"));
  return new RecordedParams.Document(provenance,samples);
 }
 @Test public void sessionsSurviveReopenWithOriginalRecordedStrings()throws Exception{
  RecordedSessionRepository.Session saved=repo.save("QA_synthetic_record.csv",syntheticDocument());
  repo=new RecordedSessionRepository(root);
  assertEquals(1,repo.list().size());
  RecordedSessionRepository.Session metadata=repo.get(saved.id);
  assertEquals("QA_synthetic_record.csv",metadata.name);
  assertEquals(RecordedSessionRepository.SOURCE,metadata.source);
  assertEquals("com.topdon.diag.topscan",metadata.sourceApp);
  assertEquals("1793127825812",metadata.recordingId);
  assertEquals(3,metadata.events);
  assertTrue(metadata.warnings.contains("Units unverified"));assertTrue(metadata.warnings.contains("Event order only; no timestamps"));
  List<RecordedParams.Sample> loaded=repo.read(saved.id);
  assertEquals(3,loaded.size());
  assertEquals("1212",loaded.get(1).value);assertEquals("$7E8",loaded.get(2).ecu);
  assertEquals("UNVERIFIED source unit: deg.C",loaded.get(2).unit);
 }
 @Test public void provenanceMetadataStaysOnlyWhenExportStatedIt()throws Exception{
  RecordedSessionRepository.Session named=repo.save("stated.csv",syntheticDocument());
  assertEquals("1793127825812",named.recordingId);
  RecordedParams.Document legacy=new RecordedParams.Document(new RecordedParams.Provenance("","","","",new ArrayList<>()),
   Collections.singletonList(new RecordedParams.Sample("$7E8","Coolant","92","UNVERIFIED source unit: deg.C")));
  RecordedSessionRepository.Session bare=repo.save("legacy.csv",legacy);
  assertEquals("",bare.recordingId);
  assertEquals("",bare.sourceApp);
 }
 @Test public void invalidSessionIdsAndCorruptMetadataAreHandledWithoutDataLoss()throws Exception{
  RecordedSessionRepository.Session good=repo.save("good.csv",syntheticDocument());
  try{repo.read("not-a-uuid");fail();}catch(IOException expected){}
  File bad=new File(root,UUID.randomUUID().toString());assertTrue(bad.mkdir());
  assertEquals(1,repo.list().size());assertEquals(1,repo.unreadableCount());
  assertEquals(3,repo.read(good.id).size());
 }
 @Test public void eventLimitsAndEmptyDocumentsAreRejectedWithoutErasingLibrary()throws Exception{
  RecordedSessionRepository.Session good=repo.save("good.csv",syntheticDocument());
  RecordedParams.Provenance provenance=new RecordedParams.Provenance("","","","",new ArrayList<>());
  try{repo.save("empty",new RecordedParams.Document(provenance,Collections.emptyList()));fail();}catch(IOException expected){}
  List<RecordedParams.Sample> tooMany=new ArrayList<>();
  for(int i=0;i<RecordedParams.MAX_EVENTS+1;i++)tooMany.add(new RecordedParams.Sample("$7E8","Coolant",Integer.toString(i),"UNVERIFIED source unit: deg.C"));
  try{repo.save("toomany",new RecordedParams.Document(provenance,tooMany));fail();}catch(IOException expected){}
  assertEquals(1,repo.list().size());assertEquals(3,repo.read(good.id).size());
 }
 @After public void cleanup()throws Exception{try(java.util.stream.Stream<Path> paths=Files.walk(root.toPath())){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException ignored){}});}}
}
