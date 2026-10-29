package com.fr3ts0n.ecu.gui.androbd;
import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import java.io.IOException;
import java.io.InputStream;

/** Stream-based, bounded photo decoding supported on Android 8+; call off the UI thread. */
final class VehiclePhotoLoader {
 static Bitmap decode(ContentResolver resolver,Uri uri) throws IOException {
  BitmapFactory.Options options=new BitmapFactory.Options();
  options.inJustDecodeBounds=true;
  try(InputStream in=resolver.openInputStream(uri)) {
   if(in==null)throw new IOException("Photo provider returned no stream");
   BitmapFactory.decodeStream(in,null,options);
  }
  if(options.outWidth<=0||options.outHeight<=0)throw new IOException("Unsupported or damaged photo");
  options.inSampleSize=PhotoSampling.sampleSize(options.outWidth,options.outHeight,640);
  options.inJustDecodeBounds=false;
  options.inPreferredConfig=Bitmap.Config.ARGB_8888;
  int orientation=ExifInterface.ORIENTATION_NORMAL;
  try(InputStream in=resolver.openInputStream(uri)) {
   if(in!=null)orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);
  }catch(IOException ignored){/* Images without EXIF retain their encoded orientation. */}
  if(Thread.currentThread().isInterrupted())throw new IOException("Photo load cancelled");
  Bitmap decoded;
  try(InputStream in=resolver.openInputStream(uri)) {
   if(in==null)throw new IOException("Photo provider returned no stream");
   decoded=BitmapFactory.decodeStream(in,null,options);
  }
  if(decoded==null)throw new IOException("Photo could not be decoded");
  Matrix transform=new Matrix();
  switch(orientation) {
   case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: transform.setScale(-1,1);break;
   case ExifInterface.ORIENTATION_ROTATE_180: transform.setRotate(180);break;
   case ExifInterface.ORIENTATION_FLIP_VERTICAL: transform.setScale(1,-1);break;
   case ExifInterface.ORIENTATION_TRANSPOSE: transform.setRotate(90);transform.postScale(-1,1);break;
   case ExifInterface.ORIENTATION_ROTATE_90: transform.setRotate(90);break;
   case ExifInterface.ORIENTATION_TRANSVERSE: transform.setRotate(-90);transform.postScale(-1,1);break;
   case ExifInterface.ORIENTATION_ROTATE_270: transform.setRotate(270);break;
   default: break;
  }
  Bitmap oriented=Bitmap.createBitmap(decoded,0,0,decoded.getWidth(),decoded.getHeight(),transform,true);
  if(oriented!=decoded)decoded.recycle();
  double ratio=Math.min(1d,Math.min(640d/oriented.getWidth(),360d/oriented.getHeight()));
  Bitmap result=Bitmap.createScaledBitmap(oriented,Math.max(1,(int)(oriented.getWidth()*ratio)),Math.max(1,(int)(oriented.getHeight()*ratio)),true);
  if(result!=oriented)oriented.recycle();
  return result;
 }
}
