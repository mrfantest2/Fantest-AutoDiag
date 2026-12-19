package win.fantest.topdonbridge;
public class PolicyTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[]args) {
  check(Policy.target(0x1a86,0x55d3),"target rejected");
  check(!Policy.target(0x28de,0x1205),"Steam controller must be excluded");
  for(String s:new String[]{"ATI","ATE0","ATL0","ATS0","ATH0","ATSP0","ATDP","ATRV","0100","01 0C","03","07","0902","0A"})
   check(Policy.allowed(s),"read command rejected: "+s);
  for(String s:new String[]{"04","08","2E1234","ATPP00SV01","ATSH7E0","ATZ;04","ATI\n04","","0100\0","0100\r04"})
   check(!Policy.allowed(s),"unsafe command accepted: "+s);
  check(!Policy.elm("USB Single Serial"),"USB string is not ELM identification");
  check(!Policy.elm("ATI\r?>"),"error is not ELM");
  check(Policy.elm("ELM327 v1.5\r>"),"ELM signature rejected");
  System.out.println("PASS target isolation, read allowlist, write rejection, framing, ELM gate");
 }
}
