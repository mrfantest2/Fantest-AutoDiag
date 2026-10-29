package com.fr3ts0n.ecu.gui.androbd;
import java.util.*;
/** In-memory bounded capture for a verified frame source; never synthesizes vehicle data. */
public final class CanRecordingStore {
 private final int limit;
 private final ArrayDeque<CanSignalDecoder.Frame> frames=new ArrayDeque<>();
 public CanRecordingStore(int limit){if(limit<1)throw new IllegalArgumentException("limit");this.limit=limit;}
 public synchronized void accept(CanSignalDecoder.Frame frame){
  if(frame==null)throw new IllegalArgumentException("null frame");
  if(frames.size()==limit)frames.removeFirst();
  frames.addLast(frame);
 }
 public synchronized int size(){return frames.size();}
 public synchronized void clear(){frames.clear();}
 public synchronized List<CanSignalDecoder.Frame> snapshot(){return new ArrayList<>(frames);}
 public synchronized List<CanSignalDecoder.Frame> filter(String query){
  String q=query==null?"":query.trim().toUpperCase(Locale.ROOT);
  List<CanSignalDecoder.Frame> result=new ArrayList<>();
  for(CanSignalDecoder.Frame f:frames)if(Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT).contains(q)||f.hex().contains(q))result.add(f);
  return result;
 }
 public synchronized String csv(){
  StringBuilder b=new StringBuilder("timestamp_ms,can_id,format,dlc,payload_hex\n");
  for(CanSignalDecoder.Frame f:frames)b.append(f.timestampMs).append(',').append(Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT)).append(',').append(f.extended?"EXTENDED":"STANDARD").append(',').append(f.payload.length).append(',').append(f.hex()).append('\n');
  return b.toString();
 }
 public synchronized String json(){
  StringBuilder b=new StringBuilder("[");
  for(CanSignalDecoder.Frame f:frames){if(b.length()>1)b.append(',');
   b.append("{\"timestamp_ms\":").append(f.timestampMs).append(",\"can_id\":\"").append(Long.toHexString(f.arbitrationId).toUpperCase(Locale.ROOT)).append("\",\"extended\":").append(f.extended).append(",\"dlc\":").append(f.payload.length).append(",\"payload_hex\":\"").append(f.hex()).append("\"}");
  }
  return b.append(']').toString();
 }
}
