package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;
public class RecordedParamsTest {
 private static String comments(String recordingId){
  return "# Source: TopScan database recording, offline conversion\n# Format: TOPSCAN_SORT_JSON_LIST_V1\n# Source-App: com.topdon.diag.topscan\n"
   +(recordingId==null?"":"# Recording-ID: "+recordingId+"\n")
   +"# Values preserved; units UNVERIFIED; event order only; time unknown\n";
 }
 private static String provenanceHeader(String recordingId){return comments(recordingId)+"ecu,measurement,value,unit\n";}
 private static String fixture(){
  return "\uFEFF"+provenanceHeader("1793127825812")
   +"$7E0,Engine speed,1200,UNVERIFIED source unit: rpm\n"
   +"$7E0,Engine speed,1212,UNVERIFIED source unit: rpm\n"
   +"$7E8,Coolant,92.0,UNVERIFIED source unit: deg.C\n"
   +"$7E8,Coolant,91.1,UNVERIFIED source unit: deg.C\n";
 }
 @Test public void preservesRecordedDisplayStringsAndProvenance()throws Exception{
  RecordedParams.Document document=RecordedParams.parse(new StringReader(fixture()));
  assertEquals(4,document.samples.size());
  RecordedParams.Sample first=document.samples.get(0);
  assertEquals("$7E0",first.ecu);assertEquals("Engine speed",first.measurement);
  assertEquals("1200",first.value);assertEquals("UNVERIFIED source unit: rpm",first.unit);
  assertEquals("com.topdon.diag.topscan",document.provenance.sourceApp);
  assertEquals("1793127825812",document.provenance.recordingId);
  assertEquals(RecordedParams.FORMAT,document.provenance.format);
  assertTrue(document.provenance.warnings.isEmpty());
  Double speed=RecordedParams.numeric(first.value);assertNotNull(speed);assertEquals(1200.0,speed,0.0);
  assertTrue(document.provenance.warnings.isEmpty());
 }
 @Test public void mixedTemperatureStringsStayUnconverted()throws Exception{
  RecordedParams.Document document=RecordedParams.parse(new StringReader(comments("1793127825812")
   +"ecu,measurement,value,unit\n$7E8,Coolant,195.8,UNVERIFIED source unit: deg.C\n$7E8,Coolant,91,UNVERIFIED source unit: deg.C\n"));
  assertEquals("195.8",document.samples.get(0).value);assertEquals("91",document.samples.get(1).value);
  assertEquals(91,RecordedParams.numeric(document.samples.get(1).value),0.0);
  assertFalse(document.provenance.warnings.contains("Parameter unit label differs between samples"));
  assertTrue(document.provenance.warnings.isEmpty());
 }
 @Test public void legacyExportWithoutProvenanceCommentsImportsWithWarnings()throws Exception{
  RecordedParams.Document document=RecordedParams.parse(new StringReader("ecu,measurement,value,unit\n$7E8,Coolant,92,UNVERIFIED source unit: deg.C\n"));
  assertEquals(1,document.samples.size());assertEquals("",document.provenance.sourceApp);assertEquals("",document.provenance.recordingId);
  assertTrue(document.provenance.warnings.contains("Original recording ID not present in export"));
 }
 @Test public void rejectsUnknownStatedFormat(){
  try{RecordedParams.parse(new StringReader("# Format: TOPSCAN_SORT_JSON_LIST_V2\necu,measurement,value,unit\n$7E8,Coolant,1,UNVERIFIED source unit: deg.C\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("Unsupported export format"));}
 }
 @Test public void rejectsNonFourColumnRows(){
  try{RecordedParams.parse(new StringReader(provenanceHeader(null)+"$7E8,Coolant,92,UNVERIFIED source unit: deg.C,extra\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("4 columns"));}
  try{RecordedParams.parse(new StringReader(provenanceHeader(null)+"$7E8,Coolant,92\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("4 columns"));}
 }
 @Test public void rejectsMissingHeaderImposterors(){
  try{RecordedParams.parse(new StringReader(comments(null)+"uu;uu\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("canonical header"));}
  try{RecordedParams.parse(new StringReader(comments(null)+"ecu,measurement,value,unit\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("No recorded parameter events"));}
  try{RecordedParams.parse(new StringReader(""));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("No recorded parameter events"));}
 }
 @Test public void rejectsInvalidIdentityFields(){
  try{RecordedParams.parse(new StringReader(provenanceHeader(null)+"ZZZZZ,Coolant,92,UNVERIFIED source unit: deg.C\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("ECU"));}
  try{RecordedParams.parse(new StringReader(provenanceHeader(null)+"$7E8,Coolant,,UNVERIFIED source unit: deg.C\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("invalid field"));}
  try{RecordedParams.parse(new StringReader(provenanceHeader(null)+"$7E8,Coolant,92,UNVERIFIED-but-not-source-unit-marker\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("UNVERIFIED source unit"));}
 }
 @Test public void enforcesEventLimitAndOversizeFields(){
  StringBuilder big=new StringBuilder(provenanceHeader(null));
  StringBuilder field=new StringBuilder("X");int pre=field.length();while(field.length()<200)field.append('x');
  big.append("$7E8,Coolant,").append(field).append(",UNVERIFIED source unit: deg.C\n");
  try{RecordedParams.parse(new StringReader(big.toString()));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("invalid field"));}
  StringBuilder manyEvents=new StringBuilder(provenanceHeader(null));
  for(int i=0;i<RecordedParams.MAX_EVENTS+1;i++)manyEvents.append("$7E8,Coolant,").append(i).append(",UNVERIFIED source unit: deg.C\n");
  try{RecordedParams.parse(new StringReader(manyEvents.toString()));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("event limit"));}
 }
 @Test public void numericHelperRejectsNonFiniteAndLabels(){
  assertNull(RecordedParams.numeric("N/A"));assertNull(RecordedParams.numeric(""));assertNull(RecordedParams.numeric("NaN"));
  assertNull(RecordedParams.numeric("Infinity"));assertNull(RecordedParams.numeric("1,000"));
  assertEquals(-3.5,RecordedParams.numeric("-3.5"),0.0);assertEquals(9.98,RecordedParams.numeric("9.98"),0.001);
  assertEquals(1000,RecordedParams.numeric("1e3"),0.0);
 }
 @Test public void canonicalCsvRoundTripsSamplesAndProvenance(){
  try{RecordedParams.Document document=RecordedParams.parse(new StringReader(fixture()));
   String canonical=RecordedParams.csv(new RecordedParams.Provenance("",document.provenance.sourceApp,document.provenance.recordingId,"",document.provenance.warnings),document.samples);
   RecordedParams.Document again=RecordedParams.parse(new StringReader(canonical));
   assertEquals(4,again.samples.size());
   for(int i=0;i<4;i++)assertTrue(document.samples.get(i).equalsIdentity(again.samples.get(i)));
   assertEquals("1793127825812",again.provenance.recordingId);
  }catch(IOException failed){fail();}
  try{RecordedParams.csv(new RecordedParams.Provenance("","","","",Collections.emptyList()),Collections.singletonList(new RecordedParams.Sample("$7E0","bad,name","1","UNVERIFIED source unit: rpm")));fail();}
  catch(IllegalArgumentException expected){}
 }
 @Test public void reportsParameterUnitLabelInconsistencyAsWarning()throws Exception{
  RecordedParams.Document document=RecordedParams.parse(new StringReader(provenanceHeader(null)+"$7E8,Coolant,92,UNVERIFIED source unit: deg.C\n$7E8,Coolant,91,UNVERIFIED source unit: rpm\n"));
  assertTrue(document.provenance.warnings.contains("Parameter unit label differs between samples"));
 }
 @Test public void duplicateProvenanceCommentsAreRejected(){
  try{RecordedParams.parse(new StringReader("# Source: a\n# Source: b\n"+provenanceHeader(null)+"$7E8,Coolant,92,UNVERIFIED source unit: deg.C\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("duplicate Source"));}
 }
 @Test public void oversizeProvenanceIsRejected(){
  StringBuilder longId=new StringBuilder();while(longId.length()<70)longId.append('x');
  try{RecordedParams.parse(new StringReader("# Recording-ID: "+longId+"\n"+provenanceHeader(null)+"$7E8,Coolant,92,UNVERIFIED source unit: deg.C\n"));fail();}
  catch(IOException expected){assertTrue(expected.getMessage().contains("oversize Recording-ID"));}
 }
}
