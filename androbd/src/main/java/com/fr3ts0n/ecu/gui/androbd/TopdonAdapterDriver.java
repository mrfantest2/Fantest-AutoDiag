package com.fr3ts0n.ecu.gui.androbd;

import java.util.UUID;

/** Fail-closed TOPDON capability model. No proprietary commands or implicit ELM fallback. */
public final class TopdonAdapterDriver {
 public enum Capability { BLUETOOTH_CONNECTED, PROTOCOL_UNKNOWN, PROTOCOL_DOCUMENTED,
  PROTOCOL_NEGOTIATED, AUTHORIZED_AUTHENTICATION, ECU_COMMUNICATION, RAW_CAN, UNSUPPORTED_PROTOCOL }
 public enum Failure { NONE, TRANSPORT_DISCONNECTED, PROTOCOL_UNAVAILABLE, TIMEOUT,
  MALFORMED_RESPONSE, AUTHORIZATION_REQUIRED, UNSUPPORTED }
 public static final UUID SERIAL_PORT=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
 public static final UUID VENDOR_SERVICE=UUID.fromString("00000000-deca-fade-deca-deafdecacaff");
 private boolean connected;
 private boolean documented;
 private boolean negotiated;
 private boolean authorized;
 private boolean ecu;
 private boolean rawCan;
 private Failure failure=Failure.NONE;
 public void transportConnected(){connected=true;failure=Failure.PROTOCOL_UNAVAILABLE;}
 public void transportDisconnected(){connected=false;documented=false;negotiated=false;authorized=false;ecu=false;rawCan=false;failure=Failure.TRANSPORT_DISCONNECTED;}
 public Capability capability(){
  if(!connected)return Capability.PROTOCOL_UNKNOWN;
  if(rawCan)return Capability.RAW_CAN;
  if(ecu)return Capability.ECU_COMMUNICATION;
  if(authorized)return Capability.AUTHORIZED_AUTHENTICATION;
  if(negotiated)return Capability.PROTOCOL_NEGOTIATED;
  if(documented)return Capability.PROTOCOL_DOCUMENTED;
  return Capability.PROTOCOL_UNKNOWN;
 }
 public Failure failure(){return failure;}
 public boolean diagnosticReady(){return connected&&documented&&negotiated&&authorized&&ecu;}
 public boolean rawCanReady(){return diagnosticReady()&&rawCan;}
 /** An integration must explicitly supply a documented implementation. */
 public void registerDocumentedProtocol(Protocol protocol){
  if(protocol==null||!protocol.documented())throw new IllegalArgumentException("Verified protocol required");
  documented=true;failure=Failure.NONE;
 }
 public interface Protocol {
  boolean documented();
  byte[] frameReadOnly(byte[] request);
  byte[] parseResponse(byte[] response);
 }
 public interface Transport {
  void connect() throws Exception;
  byte[] exchange(byte[] framedRequest,long timeoutMs) throws Exception;
  void disconnect();
 }
 public static final class Session {
  private final Protocol protocol;
  private final Transport transport;
  private boolean open;
  public Session(Protocol protocol,Transport transport){
   if(protocol==null||!protocol.documented()||transport==null)throw new IllegalArgumentException("Documented protocol and transport required");
   this.protocol=protocol;this.transport=transport;
  }
  public void open() throws Exception {if(open)throw new IllegalStateException("Already open");try{transport.connect();open=true;}catch(Exception error){transport.disconnect();throw error;}}
  public byte[] readOnly(byte[] request,long timeoutMs) throws Exception {
   if(!open)throw new IllegalStateException("Session closed");
   if(request==null||timeoutMs<1||timeoutMs>30000)throw new IllegalArgumentException("Invalid request or timeout");
   byte[] framed=protocol.frameReadOnly(request.clone());
   if(framed==null||framed.length==0)throw new IllegalArgumentException("Empty frame");
   try{
   byte[] response=transport.exchange(framed.clone(),timeoutMs);
   if(response==null||response.length==0)throw new IllegalStateException("No response");
   byte[] parsed=protocol.parseResponse(response.clone());
   if(parsed==null||parsed.length==0)throw new IllegalStateException("Invalid response");
   return parsed.clone();
   }catch(Exception error){close();throw error;}
  }
  public void close(){if(open){open=false;transport.disconnect();}}
 }
}
