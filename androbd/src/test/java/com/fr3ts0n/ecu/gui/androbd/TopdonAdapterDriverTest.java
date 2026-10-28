package com.fr3ts0n.ecu.gui.androbd;

import org.junit.Test;
import static org.junit.Assert.*;

public class TopdonAdapterDriverTest {
 @Test public void pairingDoesNotEnableDiagnostics(){
  TopdonAdapterDriver driver=new TopdonAdapterDriver();
  driver.transportConnected();
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_UNKNOWN,driver.capability());
  assertEquals(TopdonAdapterDriver.Failure.PROTOCOL_UNAVAILABLE,driver.failure());
  assertFalse(driver.diagnosticReady());assertFalse(driver.rawCanReady());
  driver.transportDisconnected();assertFalse(driver.diagnosticReady());
 }
 @Test(expected=IllegalArgumentException.class)
 public void rejectsUndocumentedProtocol(){
  new TopdonAdapterDriver.Session(new TopdonAdapterDriver.Protocol(){
   public boolean documented(){return false;}
   public byte[] frameReadOnly(byte[] r){return r;}
   public byte[] parseResponse(byte[] r){return r;}
  },new FakeTransport());
 }
 @Test public void deterministicDocumentedFixture() throws Exception {
  TopdonAdapterDriver.Protocol protocol=new TopdonAdapterDriver.Protocol(){
   public boolean documented(){return true;}
   public byte[] frameReadOnly(byte[] r){return new byte[]{42,r[0]};}
   public byte[] parseResponse(byte[] r){if(r.length!=2||r[0]!=43)return null;return new byte[]{r[1]};}
  };
  FakeTransport transport=new FakeTransport();
  TopdonAdapterDriver.Session session=new TopdonAdapterDriver.Session(protocol,transport);
  session.open();
  assertArrayEquals(new byte[]{7},session.readOnly(new byte[]{7},1000));
  assertEquals(1,transport.exchanges);
  session.close();assertTrue(transport.closed);
 }
 @Test(expected=IllegalStateException.class)
 public void noSessionBeforeOpen() throws Exception{
  new TopdonAdapterDriver.Session(new TopdonAdapterDriver.Protocol(){
   public boolean documented(){return true;}
   public byte[] frameReadOnly(byte[] r){return r;}
   public byte[] parseResponse(byte[] r){return r;}
  },new FakeTransport()).readOnly(new byte[]{1},100);
 }
 private static final class FakeTransport implements TopdonAdapterDriver.Transport{
  int exchanges;boolean closed;boolean connected;
  public void connect(){connected=true;}
  public byte[] exchange(byte[] request,long timeoutMs){
   exchanges++;assertEquals(42,request[0]);return new byte[]{43,request[1]};
  }
  public void disconnect(){closed=true;connected=false;}
  public boolean isConnected(){return connected;}
 }
}
