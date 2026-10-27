package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
public class PhotoSamplingTest {
 @Test public void largePhotosAreBoundedBeforeAllocation() {
  int sample=PhotoSampling.sampleSize(12000,9000,640);
  assertTrue((12000L+sample-1)/sample<=640);
  assertTrue((9000L+sample-1)/sample<=640);
  assertTrue(sample>1);
 }
 @Test public void smallPhotosAreNotUpscaled() {
  assertEquals(1,PhotoSampling.sampleSize(320,180,640));
 }
 @Test public void tallPhotosAreAlsoBounded() {
  int sample=PhotoSampling.sampleSize(20,16000,640);
  assertTrue((16000L+sample-1)/sample<=640);
 }
 @Test public void dimensionsNearIntegerLimitDoNotOverflow() {
  int sample=PhotoSampling.sampleSize(Integer.MAX_VALUE,Integer.MAX_VALUE,640);
  assertTrue(sample>0);
  assertTrue((Integer.MAX_VALUE+(long)sample-1)/sample<=640);
 }
 @Test(expected=IllegalArgumentException.class) public void unknownBoundsAreRejected() {
  PhotoSampling.sampleSize(-1,10,640);
 }
 @Test(expected=IllegalArgumentException.class) public void zeroHeightIsRejected() {
  PhotoSampling.sampleSize(10,0,640);
 }
 @Test(expected=IllegalArgumentException.class) public void invalidLimitIsRejected() {
  PhotoSampling.sampleSize(10,10,0);
 }
}
