package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;

public class CanSignalDecoderTest {
 @Test public void parsesClassicalCan() {
  CanSignalDecoder.Frame f=CanSignalDecoder.parse(100,"7DF","01 0C 00 00",false);
  assertEquals(0x7DF,f.arbitrationId);
  assertEquals("010C0000",f.hex());
  assertEquals(4,f.payload.length);
 }
 @Test public void extractsLittleEndianAndScales() {
  CanSignalDecoder.Frame f=CanSignalDecoder.parse(2,"123","34 12",false);
  assertEquals(0x1234,CanSignalDecoder.littleEndian(f,0,16,false));
  assertEquals(116.5,CanSignalDecoder.physical(4660,0.025,0),0.00001);
 }
 @Test public void extractsBigEndian() {
  CanSignalDecoder.Frame f=CanSignalDecoder.parse(3,"123","12 34",false);
  assertEquals(0x1234,CanSignalDecoder.bigEndian(f,7,16,false));   // DBC "7|16@0+"
 }
 // CaracalTech Motors (caracaltechmotors.com) 2026-10-25: DBC Motorola start bits, checked against the DBC sawtooth rule.
 @Test public void bigEndianUsesDbcStartBits() {
  CanSignalDecoder.Frame f=CanSignalDecoder.parse(5,"1C4","12 34 56 78 90 AB CD EF",false);
  assertEquals(0x1234,CanSignalDecoder.bigEndian(f,7,16,false));    // "7|16@0+"  bytes 0-1
  assertEquals(0x567,CanSignalDecoder.bigEndian(f,23,12,false));    // "23|12@0+" byte 2 + top nibble of byte 3
  assertEquals(0x78,CanSignalDecoder.bigEndian(f,31,8,false));      // "31|8@0+"  byte 3
  assertEquals(0x7,CanSignalDecoder.bigEndian(f,30,3,false));       // "30|3@0+"  bits 6..4 of byte 3 (0x78)
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.bigEndian(f,63,16,false)); // runs past byte 7
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.bigEndian(f,64,1,false));
 }
 @Test public void handlesSignedFields() {
  CanSignalDecoder.Frame f=CanSignalDecoder.parse(4,"123","FF",false);
  assertEquals(-1,CanSignalDecoder.littleEndian(f,0,8,true));
  assertEquals(-1,CanSignalDecoder.bigEndian(f,7,8,true));
 }
 @Test public void validatesPayloadAndIdentifiers() {
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.parse(1,"800","00",false));
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.parse(1,"123","001",false));
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.parse(1,"123","001122334455667788",false));
  assertThrows(IllegalArgumentException.class,()->CanSignalDecoder.littleEndian(CanSignalDecoder.parse(1,"123","00",false),1,8,false));
 }
 @Test public void supportsExtendedIds() {
  assertEquals(0x18DAF110L,CanSignalDecoder.parse(1,"18DAF110","AABB",true).arbitrationId);
 }
}
