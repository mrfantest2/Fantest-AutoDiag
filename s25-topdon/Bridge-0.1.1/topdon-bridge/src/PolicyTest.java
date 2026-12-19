import win.fantest.obdbridge.Policy;
public class PolicyTest {
 public static void main(String[] args) {
 String[] yes={"ATI","AT@1","ATRV","ATE0","ATL0","ATS0","ATH1","ATSP0","ATAT1","ATST64","0100","010C","0902","03","07","0A"};
 String[] no={"04","0400","0800","2E1234FF","1003","2701","ATSH7E0","ATZ","ATWS","ATPPFFON","ATSP0\r04","","0100\n04","01","090","010000000000","ATCAF1"};
 for(String s:yes)if(!Policy.allowed(s))throw new AssertionError("Expected allow: "+s);
 for(String s:no)if(Policy.allowed(s))throw new AssertionError("Unsafe allowed: "+s);
 System.out.println("PASS: command allowlist, diagnostic-clear denial, raw CAN/header denial, injection and malformed input");
 }
}

