package win.fantest.topdonbridge;
import java.util.Locale;
public final class Policy {
 public static boolean target(int v,int p){return v==0x1a86&&p==0x55d3;}
 public static boolean allowed(String s){
  if(s==null||s.length()>64||!s.matches("[A-Za-z0-9 ]+"))return false;
  String x=s.replace(" ","").toUpperCase(Locale.ROOT);
  return x.matches("AT(I|@1|@2|RV|DP|DPN|E[01]|L[01]|S[01]|H[01]|SP[0-9A-C]|TP[0-9A-C]|ST[0-9A-F]{2}|AT[012]|CAF[01]|CFC[01])")
   ||x.matches("01[0-9A-F]{2}([0-9A-F]{2})?")
   ||x.matches("09[0-9A-F]{2}")
   ||x.matches("(03|07|0A)");
 }
 public static boolean elm(String s){return s!=null&&s.toUpperCase(Locale.ROOT).matches("(?s).*\\b(ELM327|STN[0-9]{3,}|OBDLINK)\\b.*");}
}