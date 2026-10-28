package com.fr3ts0n.ecu.gui.androbd;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Fail-closed TOPDON capability model. No proprietary commands or implicit ELM fallback. */
public final class TopdonAdapterDriver {
 public enum Capability { PAIRED, TRANSPORT_CONNECTED, PROTOCOL_UNKNOWN, PROTOCOL_DOCUMENTED,
  PROTOCOL_SUPPORTED, PROTOCOL_NEGOTIATED, AUTHORIZED_AUTHENTICATION, ECU_COMMUNICATION, ECU_RESPONDING, RAW_CAN, UNSUPPORTED_PROTOCOL }
 public enum Failure { NONE, PAIRED_ONLY, TRANSPORT_DISCONNECTED, TRANSPORT_TIMEOUT, TRANSPORT_CLOSED, PROTOCOL_UNAVAILABLE, PROTOCOL_UNSUPPORTED, TIMEOUT,
  MALFORMED_RESPONSE, AUTHORIZATION_REQUIRED, UNSUPPORTED, SESSION_CLOSED, CANCELLED }
 public static final UUID SERIAL_PORT=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
 public static final UUID VENDOR_SERVICE=UUID.fromString("00000000-deca-fade-deca-deafdecacaff");
 public static final long DEFAULT_TIMEOUT_MS = 5000L;
 public static final long MIN_TIMEOUT_MS = 1L;
 public static final long MAX_TIMEOUT_MS = 30000L;
 private boolean paired;
 private boolean connected;
 private boolean documented;
 private boolean supported;
 private boolean negotiated;
 private boolean authorized;
 private boolean ecu;
 private boolean ecuResponding;
 private boolean rawCan;
 private boolean cancelled;
 private Failure failure=Failure.NONE;
 public void paired(){paired=true;if(failure==Failure.NONE)failure=Failure.PAIRED_ONLY;}
 public void transportConnected(){paired=true;connected=true;failure=Failure.PROTOCOL_UNAVAILABLE;}
 public void transportDisconnected(){paired=false;connected=false;documented=false;supported=false;negotiated=false;authorized=false;ecu=false;ecuResponding=false;rawCan=false;cancelled=false;failure=Failure.TRANSPORT_DISCONNECTED;}
 public void transportTimedOut(){failure=Failure.TRANSPORT_TIMEOUT;}
 public void transportClosed(){connected=false;failure=Failure.TRANSPORT_CLOSED;}
 public void cancel(){cancelled=true;failure=Failure.CANCELLED;}
 public Capability capability(){
  if(!paired && !connected)return Capability.PROTOCOL_UNKNOWN;
  if(!connected && paired)return Capability.PAIRED;
  if(!connected)return Capability.PROTOCOL_UNKNOWN;
  if(rawCan)return Capability.RAW_CAN;
  if(ecuResponding)return Capability.ECU_RESPONDING;
  if(ecu)return Capability.ECU_COMMUNICATION;
  if(authorized)return Capability.AUTHORIZED_AUTHENTICATION;
  if(negotiated)return Capability.PROTOCOL_NEGOTIATED;
  if(supported)return Capability.PROTOCOL_SUPPORTED;
  if(documented)return Capability.PROTOCOL_DOCUMENTED;
  return Capability.PROTOCOL_UNKNOWN;
 }
 public Failure failure(){return failure;}
 public boolean isPaired(){return paired;}
 public boolean isConnected(){return connected;}
 public boolean isCancelled(){return cancelled;}
 public boolean diagnosticReady(){return connected&&documented&&supported&&negotiated&&authorized&&ecu;}
 public boolean rawCanReady(){return diagnosticReady()&&rawCan;}
 public boolean ecuResponding(){return ecuResponding;}
 public void registerDocumentedProtocol(Protocol protocol){
  if(protocol==null||!protocol.documented())throw new IllegalArgumentException("Verified protocol required");
  documented=true;supported=true;failure=Failure.NONE;
 }
 public void markProtocolSupported(){if(documented){supported=true;failure=Failure.NONE;}}
 public void markNegotiated(){if(supported){negotiated=true;failure=Failure.NONE;}}
 public void markAuthorized(){if(negotiated){authorized=true;failure=Failure.NONE;}}
 public void markEcuResponding(){if(authorized){ecu=true;ecuResponding=true;failure=Failure.NONE;}}
 public void markUnsupported(){supported=false;negotiated=false;authorized=false;ecu=false;ecuResponding=false;failure=Failure.PROTOCOL_UNSUPPORTED;}
 public interface Protocol {
  boolean documented();
  byte[] frameReadOnly(byte[] request);
  byte[] parseResponse(byte[] response);
 }
 public interface Transport {
  void connect() throws Exception;
  byte[] exchange(byte[] framedRequest,long timeoutMs) throws Exception;
  void disconnect();
  boolean isConnected();
 }
 public static final class Session {
  private final Protocol protocol;
  private final Transport transport;
  private boolean open;
  private final AtomicBoolean cancelled=new AtomicBoolean(false);
  public Session(Protocol protocol,Transport transport){
   if(protocol==null||!protocol.documented()||transport==null)throw new IllegalArgumentException("Documented protocol and transport required");
   this.protocol=protocol;this.transport=transport;
  }
  public void open() throws Exception {if(open)throw new IllegalStateException("Already open");try{transport.connect();open=true;}catch(Exception error){safeDisconnect();throw error;}}
  public byte[] readOnly(byte[] request,long timeoutMs) throws Exception {
   if(!open)throw new IllegalStateException("Session closed");
   if(request==null)throw new IllegalArgumentException("Invalid request");
   if(timeoutMs<MIN_TIMEOUT_MS||timeoutMs>MAX_TIMEOUT_MS)throw new IllegalArgumentException("Invalid timeout");
   if(cancelled.get())throw new IllegalStateException("Session cancelled");
   byte[] framed=protocol.frameReadOnly(request.clone());
   if(framed==null||framed.length==0)throw new IllegalArgumentException("Empty frame");
   try{
   byte[] response=transport.exchange(framed.clone(),timeoutMs);
   if(cancelled.get())throw new IllegalStateException("Session cancelled");
   if(response==null||response.length==0)throw new IllegalStateException("No response");
   byte[] parsed=protocol.parseResponse(response.clone());
   if(parsed==null||parsed.length==0)throw new IllegalStateException("Invalid response");
   return parsed.clone();
   }catch(Exception error){close();throw error;}
  }
  public void cancel(){cancelled.set(true);}
  public boolean isOpen(){return open;}
  public void close(){if(open){open=false;safeDisconnect();}}
  private void safeDisconnect(){try{if(transport!=null)transport.disconnect();}catch(Exception ignored){}}
 }
}
