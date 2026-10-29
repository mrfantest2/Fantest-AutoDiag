package com.fr3ts0n.ecu.gui.androbd;
import android.os.*;import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;
import com.hoho.android.usbserial.driver.UsbSerialPort;import java.lang.reflect.*;import java.net.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.*;import org.junit.*;import org.junit.runner.RunWith;import static org.junit.Assert.*;

/** Actual Android service boundaries, with no USB hardware and loopback-only networking. */
@RunWith(AndroidJUnit4.class)
public class TransportBoundaryDeviceTest {
 @Test public void usbRawByteBoundaryRequiresIdentityAndRejectsControls()throws Exception{
  List<String> sent=new ArrayList<>();
  UsbSerialPort fake=(UsbSerialPort)java.lang.reflect.Proxy.newProxyInstance(UsbSerialPort.class.getClassLoader(),new Class[]{UsbSerialPort.class},(proxy,method,args)->{
   if(method.getName().equals("write")){sent.add(new String((byte[])args[0],StandardCharsets.US_ASCII));return null;}
   if(method.getReturnType()==boolean.class)return false;if(method.getReturnType()==int.class)return 0;return null;
  });
  Field port=UsbCommService.class.getDeclaredField("sPort");port.setAccessible(true);Object old=port.get(null);
  UsbCommService service=new UsbCommService(InstrumentationRegistry.getInstrumentation().getTargetContext(),new Handler(Looper.getMainLooper()));
  try{
   port.set(null,fake);service.write("0100\r".getBytes(StandardCharsets.US_ASCII));assertTrue(sent.isEmpty());
   service.write("ATI\r".getBytes(StandardCharsets.US_ASCII));assertEquals(Collections.singletonList("ATI\r"),sent);
   Field field=UsbCommService.class.getDeclaredField("identityGate");field.setAccessible(true);BluetoothIdentityGate gate=(BluetoothIdentityGate)field.get(service);assertEquals(BluetoothIdentityGate.Result.VERIFIED,gate.onResponse("ELM327 v1.5"));
   service.write("04\r".getBytes(StandardCharsets.US_ASCII));service.write("1003\r".getBytes(StandardCharsets.US_ASCII));service.write("3E00\r".getBytes(StandardCharsets.US_ASCII));service.write("0100\r04\r".getBytes(StandardCharsets.US_ASCII));
   assertEquals(1,sent.size());service.write("0100\r".getBytes(StandardCharsets.US_ASCII));service.write("22F190\r".getBytes(StandardCharsets.US_ASCII));assertEquals(Arrays.asList("ATI\r","0100\r","22F190\r"),sent);
   assertEquals(0,service.writeTelegram("2EF19001".toCharArray()));assertEquals(3,sent.size());
  }finally{try{service.stop();}finally{port.set(null,old);}}
 }
 @Test public void wifiUsesIdentityGateAndReadOnlyFilterOnRealLoopbackSocket()throws Exception{
  List<String> sent=new CopyOnWriteArrayList<>();ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));server.setSoTimeout(5000);
  final Socket[] peer={null};
  Thread mock=new Thread(()->{try{peer[0]=server.accept();BufferedReader reader=new BufferedReader(new InputStreamReader(peer[0].getInputStream(),StandardCharsets.US_ASCII));OutputStream out=peer[0].getOutputStream();String line;while((line=reader.readLine())!=null){line=line.trim();if(line.isEmpty())continue;sent.add(line);String response=line.equals("ATI")||line.equals("ATZ")?"ELM327 v1.5\r>":line.startsWith("AT")?"OK\r>":"NO DATA\r>";out.write(response.getBytes(StandardCharsets.US_ASCII));out.flush();}}catch(IOException ignored){}},"LoopbackFakeElm");
  mock.start();NetworkCommService service=new NetworkCommService(InstrumentationRegistry.getInstrumentation().getTargetContext(),new Handler(Looper.getMainLooper()));
  try{
   service.connect("127.0.0.1",server.getLocalPort());long until=SystemClock.uptimeMillis()+5000;while(service.getState()!=CommService.STATE.CONNECTED&&SystemClock.uptimeMillis()<until)SystemClock.sleep(20);assertEquals(CommService.STATE.CONNECTED,service.getState());
   service.write("0100".getBytes(StandardCharsets.US_ASCII));SystemClock.sleep(100);assertTrue(sent.isEmpty());service.write("ATI".getBytes(StandardCharsets.US_ASCII));
   Field field=NetworkCommService.class.getDeclaredField("identityGate");field.setAccessible(true);BluetoothIdentityGate gate=(BluetoothIdentityGate)field.get(service);
   until=SystemClock.uptimeMillis()+5000;while(gate.identity()==null&&SystemClock.uptimeMillis()<until)SystemClock.sleep(20);assertNotNull("Loopback adapter identity must be received through real StreamHandler",gate.identity());
   service.write("04".getBytes(StandardCharsets.US_ASCII));service.write("1003".getBytes(StandardCharsets.US_ASCII));service.write("3E00".getBytes(StandardCharsets.US_ASCII));service.write("22F190".getBytes(StandardCharsets.US_ASCII));
   until=SystemClock.uptimeMillis()+3000;while(!sent.contains("22F190")&&SystemClock.uptimeMillis()<until)SystemClock.sleep(20);assertTrue(sent.contains("22F190"));assertFalse(sent.contains("04"));assertFalse(sent.contains("1003"));assertFalse(sent.contains("3E00"));
  }finally{service.stop();server.close();if(peer[0]!=null)peer[0].close();mock.join(1000);}
 }
}
