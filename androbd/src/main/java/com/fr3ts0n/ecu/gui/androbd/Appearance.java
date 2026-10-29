package com.fr3ts0n.ecu.gui.androbd;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.preference.PreferenceManager;
import androidx.core.view.WindowInsetsControllerCompat;
/** Saved appearance only. Does not open transports or change diagnostic state. */
public final class Appearance {
 public static final String KEY="app_appearance";
 private Appearance(){}
 private static final java.util.Map<Context,Boolean> applied=new java.util.WeakHashMap<>();
 public static String mode(Context c){return PreferenceManager.getDefaultSharedPreferences(c).getString(KEY,"dark");}
 private static boolean requestedDark(Context c){return ThemePalette.isDark(mode(c),(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
 public static boolean dark(Context c){Boolean current=applied.get(c);return current!=null?current:requestedDark(c);}
 public static int color(Context c,int original){return ThemePalette.color(dark(c),original);}
 public static String signature(Context c){return mode(c)+":"+requestedDark(c);}
 public static String apply(Activity a,boolean actionBar){
  applied.put(a,requestedDark(a));
  a.setTheme(dark(a)?(actionBar?R.style.ScannerTheme:R.style.ScannerTheme_NoActionBar):(actionBar?R.style.ScannerTheme_Light:R.style.ScannerTheme_Light_NoActionBar));
  bars(a);
  return signature(a);
 }
 public static void bars(Activity a){
  WindowInsetsControllerCompat controller=new WindowInsetsControllerCompat(a.getWindow(),a.getWindow().getDecorView());
  controller.setAppearanceLightStatusBars(!dark(a));controller.setAppearanceLightNavigationBars(!dark(a));
 }
 public static int dialogTheme(Context c){return dark(c)?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;}
 public static boolean deferForSession(Activity a){
  if(a instanceof MainActivity && ((MainActivity)a).appearanceSessionActive()){
   android.widget.Toast.makeText(a,"Appearance saved. End the current session and reopen Scanner to apply it.",android.widget.Toast.LENGTH_LONG).show();return true;
  }return false;
 }
 public static void showChooser(Activity a){
  String[] values={"dark","light","system"};
  int selected=java.util.Arrays.asList(values).indexOf(mode(a));
  new AlertDialog.Builder(a,dialogTheme(a)).setTitle(R.string.appearance_title)
   .setSingleChoiceItems(R.array.appearance_labels,Math.max(0,selected),(dialog,which)->{
    PreferenceManager.getDefaultSharedPreferences(a).edit().putString(KEY,values[which]).apply();
    dialog.dismiss();if(!deferForSession(a))a.recreate();
   }).setNegativeButton(android.R.string.cancel,null).show();
 }
}
