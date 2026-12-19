package win.fantest.topdonbridge;
import android.app.*;import android.content.*;import android.os.*;import android.hardware.usb.*;
import java.io.*;import java.net.*;import java.nio.file.*;import java.util.*;
public class BridgeService extends Service {
 static volatile boolean active=false; volatile boolean running; volatile ServerSocket server;volatile Socket client; Thread worker;
 UsbDeviceConnection connection; UsbInterface control,data;UsbEndpoint in,out;String sysPath;
 boolean claimedControl,claimedData;byte[] oldLine;boolean changedLine;
 final ArrayList<Integer> restore=new ArrayList<>();
 synchronized void log(String text){android.util.Log.i("FantestOBD",text);try(FileOutputStream f=new FileOutputStream(new File(getFilesDir(),"session.log"),true)){f.write((new Date()+" "+text+"\n").getBytes("UTF-8"));}catch(Exception ignored){}}
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent intent,int flags,int id){
  if(active||intent==null)return START_NOT_STICKY;active=true;running=true;
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  nm.createNotificationChannel(new NotificationChannel("bridge","USB bridge session",NotificationManager.IMPORTANCE_LOW));
  startForeground(1,new Notification.Builder(this,"bridge").setContentTitle("TOPDON USB session active").setContentText("Local-only diagnostic bridge; open app to stop.").setSmallIcon(android.R.drawable.stat_notify_sync).setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build());
  worker=new Thread(()->session(intent),"TOPDON-session");worker.start();return START_NOT_STICKY;
 }
 void session(Intent intent){
  try {
   new FileOutputStream(new File(getFilesDir(),"session.log")).close();
   UsbDevice d=intent.getParcelableExtra("device");String mode=intent.getStringExtra("mode");
   if(d==null||!Policy.target(d.getVendorId(),d.getProductId()))throw new IOException("Target mismatch");
   log("TARGET "+d.getDeviceName()+" 1A86:55D3; mode="+mode);
   identifySysPath(d);
   UsbManager manager=(UsbManager)getSystemService(USB_SERVICE);
   if(!manager.hasPermission(d))throw new IOException("USB permission missing");
   for(int j=0;j<d.getInterfaceCount();j++){
    UsbInterface f=d.getInterface(j);
    if(f.getInterfaceClass()==2&&f.getInterfaceSubclass()==2)control=f;
    if(f.getInterfaceClass()==10){data=f;for(int k=0;k<f.getEndpointCount();k++){
     UsbEndpoint e=f.getEndpoint(k);if(e.getType()==2){if(e.getDirection()==128)in=e;else out=e;}
    }}
   }
   if(control==null||data==null||in==null||out==null||control.getId()!=0||data.getId()!=1)throw new IOException("Unexpected CDC topology");
   Native.ensure();
   connection=manager.openDevice(d);if(connection==null)throw new IOException("openDevice failed");
   claimedControl=connection.claimInterface(control,false);log("Non-forced control claim="+claimedControl);
   if(!claimedControl){claimedControl=connection.claimInterface(control,true);log("Session-only forced control claim="+claimedControl);}
   if(!claimedControl)throw new IOException("Control claim failed");
   claimedData=connection.claimInterface(data,true);log("Data claim="+claimedData);
   if(!claimedData)throw new IOException("Data claim failed");
   if("passive".equals(mode)){
    long end=System.currentTimeMillis()+5000;int count=0;byte[] b=new byte[512];
    while(running&&System.currentTimeMillis()<end){int n=connection.bulkTransfer(in,b,b.length,250);if(n>0){count+=n;log("PASSIVE RX "+n+" bytes HEX="+hex(b,n));}}
    log("PASSIVE COMPLETE bytes="+count+"; no line coding or payload transmitted");
   }else{
    int rate=intent.getIntExtra("baud",38400);if(rate!=9600&&rate!=38400&&rate!=57600&&rate!=115200)throw new IOException("Invalid baud");
    byte[] saved=new byte[7];int got=connection.controlTransfer(0xA1,0x21,0,control.getId(),saved,7,1000);
    log("GET_LINE_CODING result="+got);
    if(got!=7)throw new IOException("Cannot snapshot line coding; refusing configuration change");
    oldLine=saved;byte[] line={(byte)rate,(byte)(rate>>8),(byte)(rate>>16),(byte)(rate>>24),0,0,8};
    changedLine=true;int set=connection.controlTransfer(0x21,0x20,0,control.getId(),line,7,1000);
    log("SET_LINE_CODING "+rate+" 8N1 result="+set+"; DTR/RTS unchanged");
    if(set!=7)throw new IOException("Line coding rejected");
    byte[] b=new byte[512];for(int k=0;k<4;k++)if(connection.bulkTransfer(in,b,b.length,100)<0)break;
    String response=exchange("ATI");log("IDENTIFICATION RX="+response.replace("\r","\\r").replace("\n","\\n"));
    if(!Policy.elm(response))throw new IOException("No ELM identity verified; TCP bridge NOT opened");
    log("ELM IDENTITY VERIFIED. Only allowlisted read queries forwarded. Not a vehicle connection proof.");
    server=new ServerSocket();server.bind(new InetSocketAddress("127.0.0.1",35000),1);server.setSoTimeout(1000);
    log("LISTENING 127.0.0.1:35000; single client; expires in 5 minutes");
    long deadline=System.currentTimeMillis()+300000;
    while(running&&System.currentTimeMillis()<deadline){
     try{client=server.accept();client.setSoTimeout(1000);log("CLIENT connected");serve(client,deadline);}
     catch(SocketTimeoutException e){}finally{if(client!=null){try{client.close();}catch(Exception ignored){}client=null;}}
    }
   }
  }catch(Exception e){log("STOPPED: "+e.toString());}
  finally{running=false;cleanup();active=false;stopForeground(true);stopSelf();}
 }
 void identifySysPath(UsbDevice d)throws Exception{
  String[] parts=d.getDeviceName().split("/");int bus=Integer.parseInt(parts[parts.length-2]);int dev=Integer.parseInt(parts[parts.length-1]);
  File[] entries=new File("/sys/bus/usb/devices").listFiles();if(entries==null)throw new IOException("Cannot inspect driver bindings");
  for(File f:entries){try{
   if(Integer.parseInt(read(new File(f,"busnum")))==bus&&Integer.parseInt(read(new File(f,"devnum")))==dev&&read(new File(f,"idVendor")).equals("1a86")&&read(new File(f,"idProduct")).equals("55d3")){
    sysPath=f.getAbsolutePath();break;
   }
  }catch(Exception ignored){}}
  if(sysPath==null)throw new IOException("Cannot verify USB sysfs identity; refusing detach");
  for(int j=0;j<2;j++){
   Path p=Paths.get(sysPath+":1."+j,"driver");
   if(Files.isSymbolicLink(p)){String driver=Files.readSymbolicLink(p).getFileName().toString();log("BASELINE interface "+j+" driver="+driver);if(!driver.equals("cdc_acm"))throw new IOException("Unexpected driver "+driver);restore.add(j);}
   else log("BASELINE interface "+j+" no kernel driver");
  }
 }
 static String read(File f)throws Exception{return new String(Files.readAllBytes(f.toPath())).trim();}
 String exchange(String command)throws Exception{
  byte[] tx=(command+"\r").getBytes("US-ASCII");int n=connection.bulkTransfer(out,tx,tx.length,1000);
  log("TX adapter command="+command+" bytes="+n);if(n!=tx.length)throw new IOException("USB write incomplete");
  ByteArrayOutputStream rx=new ByteArrayOutputStream();byte[] b=new byte[512];long end=System.currentTimeMillis()+2500;
  while(running&&System.currentTimeMillis()<end&&rx.size()<8192){
   n=connection.bulkTransfer(in,b,b.length,250);if(n>0){rx.write(b,0,n);if(new String(b,0,n,"US-ASCII").contains(">"))break;}
  }
  return rx.toString("US-ASCII");
 }
 void serve(Socket s,long deadline)throws Exception{
  InputStream input=s.getInputStream();OutputStream output=s.getOutputStream();StringBuilder cmd=new StringBuilder();
  boolean overflow=false;
  while(running&&System.currentTimeMillis()<deadline){
   int b;try{b=input.read();}catch(SocketTimeoutException e){continue;}if(b<0)break;
   if(b=='\r'||b=='\n'){
    if(cmd.length()==0&&!overflow)continue;
    String x=cmd.toString();cmd.setLength(0);
    if(overflow||!Policy.allowed(x)){overflow=false;log("CLIENT COMMAND BLOCKED");output.write("?\r>".getBytes("US-ASCII"));output.flush();continue;}
    String response=exchange(x);if(response.isEmpty())throw new IOException("Adapter response timeout; client closed");
    output.write(response.getBytes("US-ASCII"));output.flush();
   }else if(b<32||b>126||cmd.length()>=64)overflow=true;
   else cmd.append((char)b);
  }
 }
 void cleanup(){
  try{if(client!=null)client.close();}catch(Exception ignored){}
  try{if(server!=null)server.close();}catch(Exception ignored){}
  if(connection!=null){
   if(changedLine&&oldLine!=null)log("RESTORE line coding result="+connection.controlTransfer(0x21,0x20,0,0,oldLine,7,1000));
   if(claimedData)log("RELEASE data="+connection.releaseInterface(data));
   if(claimedControl)log("RELEASE control="+connection.releaseInterface(control));
   for(int j:restore){try{
    Path p=Paths.get(sysPath+":1."+j,"driver");
    if(!Files.isSymbolicLink(p))log("RECONNECT kernel interface "+j+" result="+Native.reconnect(connection.getFileDescriptor(),j));
   }catch(Throwable e){log("RESTORE ERROR "+e);}}
   connection.close();
  }
  for(int j:restore){Path p=Paths.get(sysPath+":1."+j,"driver");log("RESTORE VERIFY interface "+j+" bound="+Files.isSymbolicLink(p));}
  log("SESSION CLOSED. If cdc_acm restore failed, reconnect only the TOPDON USB cable.");
 }
 static String hex(byte[] bytes,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(String.format("%02X ",bytes[i]));return b.toString();}
 public void onDestroy(){running=false;try{if(server!=null)server.close();if(client!=null)client.close();}catch(Exception ignored){}super.onDestroy();}
}
