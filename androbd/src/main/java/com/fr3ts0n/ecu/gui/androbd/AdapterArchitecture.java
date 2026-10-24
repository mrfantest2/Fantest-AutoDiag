package com.fr3ts0n.ecu.gui.androbd;
import java.util.*;
/** Strictly separates transport connectivity from verified diagnostic capabilities. */
public final class AdapterArchitecture {
 private AdapterArchitecture(){}
 public enum State { DISCONNECTED, BLUETOOTH_PAIRED, TRANSPORT_CONNECTED, PROTOCOL_UNKNOWN, PROTOCOL_IDENTIFIED, ADAPTER_INITIALIZED, OBD_TELEMETRY_AVAILABLE, RAW_CAN_AVAILABLE, UNSUPPORTED_PROTOCOL, MANUFACTURER_ACTIVATION_REQUIRED }
 public interface BluetoothTransport {
  boolean isPaired();
  boolean isConnected();
  void disconnect();
 }
 public interface AdapterDriver {
  String name();
  AdapterCapabilities capabilities();
  State state();
 }
 public interface DiagnosticSession {
  boolean isReadOnly();
  State state();
 }
 public interface CanFrameSource {
  boolean isAvailable();
  List<CanSignalDecoder.Frame> drain();
 }
 public interface ObdTelemetrySource {
  boolean isAvailable();
  Map<Integer,Double> latestVerifiedPids();
 }
 public static final class AdapterCapabilities {
  public final boolean obdTelemetry,rawCan,hardwareTimestamps;
  public AdapterCapabilities(boolean obd,boolean raw,boolean timestamps){obdTelemetry=obd;rawCan=raw;hardwareTimestamps=timestamps;}
 }
 public static final class TopdonUnknownDriver implements AdapterDriver,CanFrameSource,ObdTelemetrySource {
  private final AdapterCapabilities capabilities=new AdapterCapabilities(false,false,false);
  @Override public String name(){return "TOPDON TopScan07DS";}
  @Override public AdapterCapabilities capabilities(){return capabilities;}
  @Override public State state(){return State.UNSUPPORTED_PROTOCOL;}
  @Override public boolean isAvailable(){return false;}
  @Override public List<CanSignalDecoder.Frame> drain(){return Collections.emptyList();}
  @Override public Map<Integer,Double> latestVerifiedPids(){return Collections.emptyMap();}
 }
}
