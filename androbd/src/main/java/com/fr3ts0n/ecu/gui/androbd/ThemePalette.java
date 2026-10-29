package com.fr3ts0n.ecu.gui.androbd;
/** Shared semantic mapping for the existing custom-rendered dark UI. No artwork inversion. */
public final class ThemePalette {
 private ThemePalette(){}
 public static boolean isDark(String mode,boolean systemDark){
  if("light".equals(mode))return false;
  if("system".equals(mode))return systemDark;
  return true;
 }
 public static int color(boolean dark,int original){
  if(dark)return original;
  switch(original){
   case 0xff09131d: case 0xff0b1420:return 0xfffafcfe;
   case 0xff152633: case 0xff152335: case 0xff142331:return 0xffffffff;
   case 0xff0e1b27: case 0xff0e1d29: case 0xff0b1722: case 0xff122331: case 0xff0f1c28:return 0xffedf3f7;
   case 0xff192a39:return 0xffffffff;
   case 0xff111f2c:return 0xfff0f5f9;
   case 0xfff0f5fa: case 0xfff3f7fc: case 0xffc4d4e2:return 0xff172b3a;
   case 0xffa2b4c5: case 0xff9fb0c4: case 0xff9fb4c6: case 0xff8fa4b7: case 0xffa5b6c6:return 0xff4d6475;
   case 0xff20d4f0: case 0xff8ec9e7: case 0xff279bb5:return 0xff00758a;
   case 0xff2b4051: case 0xff2a4055: case 0xff253747: case 0xff29404f: case 0xff263849: case 0xff213243: case 0xff243846:return 0xffcbd8e2;
   case 0xff203347: case 0xff203646: case 0xff203448: case 0xff334654:return 0xffe3edf3;
   case 0xff12384b: case 0xff123246: case 0xff103043: case 0xff102634:return 0xffd9eff4;
   case 0xff24566b:return 0xffc6e4ed;
   case 0xffffd34d:return 0xff855900;
   case 0xff9de448:return 0xff386900;
   default:return original;
  }
 }
}
