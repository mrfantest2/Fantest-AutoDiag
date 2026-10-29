package com.fr3ts0n.ecu.gui.androbd;
/** Power-of-two decode budget, independent of Android for boundary tests. */
final class PhotoSampling {
 static int sampleSize(int width,int height,int maxEdge) {
  if(width<=0||height<=0||maxEdge<=0) throw new IllegalArgumentException("Invalid photo dimensions");
  int sample=1;
  while(((long)width+sample-1)/sample>maxEdge||((long)height+sample-1)/sample>maxEdge) {
   if(sample>Integer.MAX_VALUE/2) throw new IllegalArgumentException("Photo dimensions exceed decode budget");
   sample*=2;
  }
  return sample;
 }
}
