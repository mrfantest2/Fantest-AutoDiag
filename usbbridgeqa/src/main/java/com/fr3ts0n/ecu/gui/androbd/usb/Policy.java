package com.fr3ts0n.ecu.gui.androbd.usb;
import java.util.Locale;
public final class Policy {
 public static boolean elm(String s) {
  if(s==null || s.length()>8192) return false;
  for(String line:s.replace('\r','\n').split("\n"))
   if(line.trim().matches("(?i)ELM327[ \t]+v[0-9]+(?:\\.[0-9]+)?[a-z]?")) return true;
  return false;
 }
 public static boolean allowed(String raw) {
  if(raw==null || !raw.matches("[A-Za-z0-9@ ]{1,16}")) return false;
  String s=raw.replace(" ","").toUpperCase(Locale.ROOT);
  return s.matches("ATI|AT@1|ATRV|ATE[01]|ATL[01]|ATS[01]|ATH[01]|ATSP[0-9A-C]|ATAT[0-2]|ATST[0-9A-F]{2}|01[0-9A-F]{2}([1-9A-F])?|09[0-9A-F]{2}|03|07|0A");
 }
}

