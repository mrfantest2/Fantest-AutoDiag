package com.fr3ts0n.ecu.gui.androbd;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.ExifInterface;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import static org.junit.Assert.*;
public class VehiclePhotoLoaderDeviceTest {
 private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
 private File photo(int width,int height) throws IOException {
  File f=File.createTempFile("photo-qa-",".jpg",context.getCacheDir());
  Bitmap source=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  source.eraseColor(0xff336699);
  try(FileOutputStream out=new FileOutputStream(f)){assertTrue(source.compress(Bitmap.CompressFormat.JPEG,95,out));}
  finally{source.recycle();}
  return f;
 }
 @Test public void sampledPhotoFitsCardOnLegacyAndModernAndroid() throws Exception {
  File f=photo(2048,1024);
  try {
   Bitmap result=VehiclePhotoLoader.decode(context.getContentResolver(),Uri.fromFile(f));
   try{assertTrue(result.getWidth()<=640);assertTrue(result.getHeight()<=360);assertTrue(result.getWidth()>0);}
   finally{result.recycle();}
  }finally{f.delete();}
 }
 @Test public void exifPortraitOrientationIsApplied() throws Exception {
  File f=photo(80,40);
  try {
   ExifInterface exif=new ExifInterface(f.getAbsolutePath());
   exif.setAttribute(ExifInterface.TAG_ORIENTATION,"6");exif.saveAttributes();
   Bitmap result=VehiclePhotoLoader.decode(context.getContentResolver(),Uri.fromFile(f));
   try{assertEquals(40,result.getWidth());assertEquals(80,result.getHeight());}
   finally{result.recycle();}
  }finally{f.delete();}
 }
 @Test public void damagedImageFailsWithoutReturningPlaceholderPixels() throws Exception {
  File f=File.createTempFile("photo-qa-invalid-",".jpg",context.getCacheDir());
  try {
   try{VehiclePhotoLoader.decode(context.getContentResolver(),Uri.fromFile(f));fail("Damaged image accepted");}
   catch(IOException expected){assertNotNull(expected.getMessage());}
  }finally{f.delete();}
 }
}
