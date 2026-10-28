package com.fr3ts0n.ecu.gui.androbd;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import static org.junit.Assert.*;

public class TopdonSessionLifecycleTest {
 private static final TopdonAdapterDriver.Protocol IDENTITY = new TopdonAdapterDriver.Protocol() {
  public boolean documented(){return true;}
  public byte[] frameReadOnly(byte[] r){return r;}
  public byte[] parseResponse(byte[] r){return r;}
 };
 private static final class Link implements TopdonAdapterDriver.Transport {
  int connects, exchanges, closes;
  boolean failConnect, failExchange;
  byte[] response=new byte[]{1};
  final AtomicBoolean connected=new AtomicBoolean(false);
  public void connect() throws IOException {
   connects++;
   if(failConnect)throw new IOException("fixture connect");
   connected.set(true);
  }
  public byte[] exchange(byte[] r,long timeout) throws IOException {
   exchanges++;
   if(failExchange)throw new IOException("fixture disconnect");
   return response;
  }
  public void disconnect(){closes++;connected.set(false);}
  public boolean isConnected(){return connected.get();}
 }

 @Test public void pairedOnlyIsDistinctFromTransportConnected() {
  TopdonAdapterDriver d=new TopdonAdapterDriver();
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_UNKNOWN,d.capability());
  d.paired();
  assertEquals(TopdonAdapterDriver.Capability.PAIRED,d.capability());
  assertEquals(TopdonAdapterDriver.Failure.PAIRED_ONLY,d.failure());
  d.transportConnected();
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_UNKNOWN,d.capability());
  assertEquals(TopdonAdapterDriver.Failure.PROTOCOL_UNAVAILABLE,d.failure());
 }

 @Test public void protocolStagesAreDistinct() {
  TopdonAdapterDriver d=new TopdonAdapterDriver();
  d.transportConnected();
  d.registerDocumentedProtocol(IDENTITY);
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_SUPPORTED,d.capability());
  d.markNegotiated();
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_NEGOTIATED,d.capability());
  d.markAuthorized();
  assertEquals(TopdonAdapterDriver.Capability.AUTHORIZED_AUTHENTICATION,d.capability());
  d.markEcuResponding();
  assertEquals(TopdonAdapterDriver.Capability.ECU_RESPONDING,d.capability());
  assertTrue(d.ecuResponding());
 }

 @Test public void transportDisconnectClearsState() {
  TopdonAdapterDriver d=new TopdonAdapterDriver();
  d.transportConnected();
  d.registerDocumentedProtocol(IDENTITY);
  d.markNegotiated();
  d.transportDisconnected();
  assertFalse(d.isConnected());
  assertEquals(TopdonAdapterDriver.Capability.PROTOCOL_UNKNOWN,d.capability());
  assertEquals(TopdonAdapterDriver.Failure.TRANSPORT_DISCONNECTED,d.failure());
 }

 @Test public void cancelMarksState() {
  TopdonAdapterDriver d=new TopdonAdapterDriver();
  d.cancel();
  assertTrue(d.isCancelled());
  assertEquals(TopdonAdapterDriver.Failure.CANCELLED,d.failure());
 }

 @Test public void failedConnectReleasesPartialTransport() throws Exception {
  Link link=new Link();link.failConnect=true;
  TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);
  try{s.open();fail("Expected connect failure");}catch(IOException expected){}
  assertEquals(1,link.closes);
  link.failConnect=false;s.open();s.close();assertEquals(2,link.closes);
 }

 @Test public void emptyRequestNeverReachesTransport() throws Exception {
  Link link=new Link();TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);s.open();
  try{s.readOnly(new byte[0],100);fail("Expected invalid request");}catch(IllegalArgumentException expected){}
  assertEquals(0,link.exchanges);s.close();
 }

 @Test public void exchangeFailureClosesSession() throws Exception {
  Link link=new Link();link.failExchange=true;
  TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);s.open();
  try{s.readOnly(new byte[]{1},100);fail("Expected disconnect");}catch(IOException expected){}
  assertEquals(1,link.closes);
  try{s.readOnly(new byte[]{1},100);fail("Expected closed session");}catch(IllegalStateException expected){}
  assertEquals(1,link.exchanges);s.close();assertEquals(1,link.closes);
 }

 @Test public void emptyResponseCannotBeAccepted() throws Exception {
  Link link=new Link();link.response=new byte[0];
  TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);s.open();
  try{s.readOnly(new byte[]{1},100);fail("Expected no response");}catch(IllegalStateException expected){}
  assertEquals(1,link.closes);
 }

 @Test public void invalidTimeoutDoesNotSendOrCloseHealthySession() throws Exception {
  Link link=new Link();TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);s.open();
  for(long timeout:new long[]{0,-1,30001}){
   try{s.readOnly(new byte[]{1},timeout);fail("Expected invalid timeout");}catch(IllegalArgumentException expected){}
  }
  assertEquals(0,link.exchanges);assertEquals(0,link.closes);
  assertArrayEquals(new byte[]{1},s.readOnly(new byte[]{1},100));s.close();s.close();assertEquals(1,link.closes);
 }

 @Test public void cancelledSessionRejected() throws Exception {
  Link link=new Link();TopdonAdapterDriver.Session s=new TopdonAdapterDriver.Session(IDENTITY,link);s.open();
  s.cancel();
  try{s.readOnly(new byte[]{1},100);fail("Expected cancelled");}catch(IllegalStateException expected){}
  s.close();
 }
}
