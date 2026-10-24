package com.fr3ts0n.ecu.gui.androbd;

import java.util.Arrays;
import java.util.Locale;

/**
 * Pure read-only CAN frame decoding. Input is trusted only after a verified raw-CAN transport.
 *
 * Modified 2026-10-25 by CaracalTech Motors (caracaltechmotors.com): bigEndian() now uses real DBC
 * Motorola start-bit numbering. It previously walked a sequential MSB0 index, so DBC start bits
 * decoded wrong (e.g. "7|16@0+" on 12 34 returned 0x1A2B instead of 0x1234).
 */
public final class CanSignalDecoder {
 private CanSignalDecoder() {}
 public static final class Frame {
  public final long timestampMs;
  public final long arbitrationId;
  public final boolean extended;
  public final byte[] payload;
  public Frame(long timestampMs,long arbitrationId,boolean extended,byte[] payload) {
   if(timestampMs<0)throw new IllegalArgumentException("negative timestamp");
   if(arbitrationId<0 || arbitrationId>(extended?0x1FFFFFFFL:0x7FFL))throw new IllegalArgumentException("CAN ID out of range");
   if(payload==null || payload.length>8)throw new IllegalArgumentException("Classical CAN DLC must be 0..8");
   this.timestampMs=timestampMs;this.arbitrationId=arbitrationId;this.extended=extended;
   this.payload=Arrays.copyOf(payload,payload.length);
  }
  public String hex(){StringBuilder b=new StringBuilder();for(byte x:payload)b.append(String.format(Locale.ROOT,"%02X",x&255));return b.toString();}
 }
 public static Frame parse(long timestampMs,String id,String payload,boolean extended) {
  if(id==null || !id.matches("[0-9a-fA-F]{1,8}"))throw new IllegalArgumentException("Invalid CAN ID");
  if(payload==null)throw new IllegalArgumentException("Missing payload");
  String clean=payload.replaceAll("\\s+","");
  if(!clean.matches("[0-9a-fA-F]*") || clean.length()%2!=0 || clean.length()>16)throw new IllegalArgumentException("Invalid classical CAN hex payload");
  byte[] bytes=new byte[clean.length()/2];
  for(int i=0;i<bytes.length;i++)bytes[i]=(byte)Integer.parseInt(clean.substring(2*i,2*i+2),16);
  return new Frame(timestampMs,Long.parseLong(id,16),extended,bytes);
 }
 /** Intel little-endian signal: startBit=LSB0 physical bit index. */
 public static long littleEndian(Frame frame,int startBit,int bitLength,boolean signed) {
  check(frame,startBit,bitLength);
  long value=0;
  for(int i=0;i<bitLength;i++){int bit=startBit+i;value|=((long)((frame.payload[bit/8]>>(bit%8))&1))<<i;}
  return signed?signExtend(value,bitLength):value;
 }
 /**
  * Motorola (big-endian) signal in DBC numbering ("@0"): startBit is the position of the signal's MSB in
  * LSB0 numbering (byte*8 + bit, bit 7 = MSB of the byte), exactly as written in a DBC file. Example:
  * "SG_ X : 7|16@0+" = byte 0 (high) + byte 1 (low). The signal then runs MSB to LSB across bytes.
  */
 public static long bigEndian(Frame frame,int startBit,int bitLength,boolean signed) {
  if(frame==null||startBit<0||startBit>=frame.payload.length*8)throw new IllegalArgumentException("Signal outside payload");
  int msb0=8*(startBit/8)+7-(startBit%8);           // DBC start bit -> sequential MSB0 index
  check(frame,msb0,bitLength);
  long value=0;
  for(int i=0;i<bitLength;i++){int bit=msb0+i;value=(value<<1)|((frame.payload[bit/8]>>(7-(bit%8)))&1);}
  return signed?signExtend(value,bitLength):value;
 }
 private static void check(Frame frame,int startBit,int bitLength) {
  if(frame==null||startBit<0||bitLength<1||bitLength>63||startBit+bitLength>frame.payload.length*8)throw new IllegalArgumentException("Signal outside payload");
 }
 private static long signExtend(long value,int bits){long sign=1L<<(bits-1);return (value^sign)-sign;}
 public static double physical(long raw,double scale,double offset) {
  if(!Double.isFinite(scale)||!Double.isFinite(offset))throw new IllegalArgumentException("Invalid scaling");
  return raw*scale+offset;
 }
}
