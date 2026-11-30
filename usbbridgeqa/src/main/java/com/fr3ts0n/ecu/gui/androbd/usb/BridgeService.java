package com.fr3ts0n.ecu.gui.androbd.usb;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.usb.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class BridgeService extends Service {
 static final java.util.concurrent.atomic.AtomicBoolean USB_SESSION=new java.util.concurrent.atomic.AtomicBoolean();
 volatile boolean running; Thread worker; volatile ServerSocket server; volatile Socket client;
 volatile int latestStartId; long expires; File targetSysfs;
 UsbDeviceConnection conn; UsbInterface control,data; UsbEndpoint epIn,epOut;
 boolean claimControl,claimData; byte[] originalLine; boolean changedLine; boolean restoreDriver; boolean sysfsMapped;
 public IBinder onBind(Intent i){return null;}
 synchronized void log(String s){String text=new java.text.SimpleDateFormat("HH:mm:ss",Locale.ROOT).format(new Date())+" "+s+"\n";android.util.Log.i("FantestOBDBridge",s);try(FileOutputStream out=new FileOutputStream(new File(getFilesDir(),"bridge.log"),true)){out.write(text.getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}}
 public int onStartCommand(Intent intent,int flags,int id){
 latestStartId=id;
 if(intent!=null&&"stop".equals(intent.getStringExtra("action"))){
  log("Stop requested; waiting for USB restoration");requestStop();
  if(worker==null||!worker.isAlive())stopSelfResult(id);
  return START_NOT_STICKY;
 }
 if(worker!=null && worker.isAlive()){log("BUSY: stop current session before another test.");return START_NOT_STICKY;}
 NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("usb","OBD bridge status",NotificationManager.IMPORTANCE_LOW));
 PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,BridgeService.class).putExtra("action","stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);

 startForeground(1,new Notification.Builder(this,"usb").setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("Fantest OBD Bridge").setContentText("USB session active; Stop restores kernel driver").addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build());
 running=true;
 worker=new Thread(()->{
 boolean owned=USB_SESSION.compareAndSet(false,true);
 try{
  if(!owned){log("BUSY: a previous USB session is still restoring");return;}
  claimControl=false;claimData=false;changedLine=false;originalLine=null;targetSysfs=null;sysfsMapped=false;restoreDriver=false;
  expires=SystemClock.elapsedRealtime()+300000;
  log("SESSION BEGIN "+intent.getStringExtra("action"));
  runJob(intent);
 }catch(Exception e){log("ERROR "+e);}
 finally{
  if(owned){cleanup();USB_SESSION.set(false);}
  running=false;stopForeground(true);stopSelfResult(latestStartId);
 }
 },"obd-usb");worker.start();
 return START_NOT_STICKY;}
 boolean driverWasBound(UsbDevice device)throws Exception{
 File[] dirs=new File("/sys/bus/usb/devices").listFiles();if(dirs==null){log("SYSFS unavailable; allowing non-forced claims only");return false;}
 for(File d:dirs){try{String v=read(new File(d,"idVendor"));String p=read(new File(d,"idProduct"));String bus=read(new File(d,"busnum"));String num=read(new File(d,"devnum"));
 String path=String.format(Locale.ROOT,"/dev/bus/usb/%03d/%03d",Integer.parseInt(bus),Integer.parseInt(num));
 if(v.equals("1a86")&&p.equals("55d3")&&path.equals(device.getDeviceName())){
 targetSysfs=d;sysfsMapped=true;File driver=new File(d.getPath()+":1.0/driver");boolean bound=driver.exists();log("Original control driver="+(bound?driver.getCanonicalPath():"unbound"));return bound;
 }}catch(NumberFormatException|IOException ignored){}}
 log("SYSFS target not visible; allowing non-forced claims only");return false;}
 String read(File f)throws IOException{try(BufferedReader r=new BufferedReader(new FileReader(f))){return r.readLine().trim();}}
 void runJob(Intent intent)throws Exception{
 if(intent==null)return;String action=intent.getStringExtra("action");int baud=intent.getIntExtra("baud",115200);
 UsbManager um=(UsbManager)getSystemService(USB_SERVICE);UsbDevice d=um.getDeviceList().get(intent.getStringExtra("device"));
 if(d==null||d.getVendorId()!=0x1a86||d.getProductId()!=0x55d3||!um.hasPermission(d))throw new IOException("Target missing or permission absent");
 if(d.getInterfaceCount()!=2)throw new IOException("Unexpected descriptor layout");
 control=d.getInterface(0);data=d.getInterface(1);
 if(control.getInterfaceClass()!=2||data.getInterfaceClass()!=10)throw new IOException("Not expected CDC ACM");
 for(int n=0;n<data.getEndpointCount();n++){UsbEndpoint ep=data.getEndpoint(n);if(ep.getType()==2){if(ep.getDirection()==128)epIn=ep;else epOut=ep;}}
 if(epIn==null||epOut==null)throw new IOException("Missing bulk endpoints");
 try{if(Native.connect(-1,0)!=-9)throw new IOException("Restoration helper sanity check failed");}catch(UnsatisfiedLinkError e){throw new IOException("Driver restoration helper unavailable; refusing USB claim",e);}
 restoreDriver=driverWasBound(d);conn=um.openDevice(d);if(conn==null)throw new IOException("openDevice returned null");
 log("OPEN "+d.getDeviceName()+" permission=true");
 claimControl=conn.claimInterface(control,false);log("Control non-forced claim="+claimControl);
 if(!claimControl&&sysfsMapped){claimControl=conn.claimInterface(control,true);log("Control forced claim="+claimControl);}
 if(!claimControl)throw new IOException("Control claim failed without forced detach; kernel driver preserved");
 claimData=conn.claimInterface(data,false);if(!claimData&&sysfsMapped)claimData=conn.claimInterface(data,true);log("Data claim="+claimData);
 if(!claimData)throw new IOException("Data claim failed");
 if("claim".equals(action)){log("PASS: both interfaces claimed; zero control/bulk payload sent");return;}
 if("passive".equals(action)){
  long until=SystemClock.elapsedRealtime()+5000;int count=0;byte[] rx=new byte[512];
  while(running&&SystemClock.elapsedRealtime()<until){int n=conn.bulkTransfer(epIn,rx,rx.length,250);if(n>0){count+=n;log("PASSIVE RX "+n+" bytes "+hex(Arrays.copyOf(rx,n)));}}
  log("Passive capture ended: bytes="+count+"; no commands or line changes sent");return;
 }
 originalLine=new byte[7];int got=conn.controlTransfer(0xA1,0x21,0,control.getId(),originalLine,7,1000);
 if(got!=7)throw new IOException("GET_LINE_CODING failed; refusing to change unknown configuration");
 log("Original line coding="+hex(originalLine));
 int[] rates="auto".equals(action)?new int[]{9600,38400,57600,115200}:new int[]{baud};
 boolean elm=false;int verifiedBaud=0;
 for(int rate:rates){
  if(!running)break;
  byte[] line={(byte)rate,(byte)(rate>>8),(byte)(rate>>16),(byte)(rate>>24),0,0,8};
  changedLine=true;
  if(conn.controlTransfer(0x21,0x20,0,control.getId(),line,7,1000)!=7)throw new IOException("SET_LINE_CODING failed");
  log("IDENTIFY baud="+rate+"; only ATI, no vehicle request; DTR/RTS unchanged");
  String reply=exchange("ATI");log("ATI response="+printable(reply));
  elm=running&&Policy.elm(reply);
  if(elm){verifiedBaud=rate;break;}
 }
 getSharedPreferences("state",0).edit().putBoolean("elm",elm).apply();
 if(!running){log("CANCELLED: restoring USB before exit");return;}
 if(!elm){log("PROTOCOL UNVERIFIED: no ELM identity; TCP CLOSED; vehicle and third-party compatibility UNVERIFIED");return;}
 getSharedPreferences("state",0).edit().putInt("baud",verifiedBaud).apply();
 log("ELM identity detected at "+verifiedBaud+" (identity only; ECU and scanner compatibility UNVERIFIED)");
 if(!"bridge".equals(action))return;
 server=new ServerSocket();server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),35000),1);server.setSoTimeout(1000);log("LISTEN 127.0.0.1:35000; one client; read-only allowlist; clear/write/header commands blocked");
 while(running&&SystemClock.elapsedRealtime()<expires){try{client=server.accept();client.setSoTimeout(1000);log("CLIENT connected");serve(client);}catch(SocketTimeoutException ignored){}finally{if(client!=null){try{client.close();}catch(IOException ignored){}client=null;}}}
 }
 void serve(Socket s)throws Exception{
 InputStream in=s.getInputStream();OutputStream out=s.getOutputStream();StringBuilder command=new StringBuilder();
 while(running&&SystemClock.elapsedRealtime()<expires){int b;try{b=in.read();}catch(SocketTimeoutException e){continue;}if(b<0)return;
 if(b==13){String raw=command.toString();command.setLength(0);if(!Policy.allowed(raw)){log("BLOCKED command");out.write("?\r>".getBytes(StandardCharsets.US_ASCII));}
 else{String normalized=raw.replace(" ","").toUpperCase(Locale.ROOT);out.write(exchange(normalized).getBytes(StandardCharsets.US_ASCII));}out.flush();}
 else if(b==10){if(command.length()>0)throw new IOException("Embedded LF rejected");}
 else if(b<32||b>126||command.length()>=16)throw new IOException("Malformed or oversized command");else command.append((char)b);
 }}
 String exchange(String command)throws Exception{
 byte[] tx=(command+"\r").getBytes(StandardCharsets.US_ASCII);int sent=conn.bulkTransfer(epOut,tx,tx.length,1000);log("USB TX "+command+" bytes="+sent+"/"+tx.length);if(sent!=tx.length)throw new IOException("Short USB write "+sent);
 ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] rx=new byte[512];long until=SystemClock.elapsedRealtime()+3000;
 while(running&&SystemClock.elapsedRealtime()<until&&out.size()<8192){int n=conn.bulkTransfer(epIn,rx,rx.length,250);if(n>0){out.write(rx,0,n);for(int j=0;j<n;j++)if(rx[j]=='>')return out.toString("US-ASCII");}}
 return out.toString("US-ASCII");
 }
 String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02X ",v));return s.toString();}
 String printable(String s){return s.replace("\r","<CR>").replace("\n","<LF>").replaceAll("[^\\x20-\\x7E]","?");}
 void closeSockets(){
  Socket c=client;ServerSocket s=server;
  try{if(c!=null)c.close();}catch(IOException ignored){}
  try{if(s!=null)s.close();}catch(IOException ignored){}
  client=null;server=null;
 }
 void requestStop(){running=false;closeSockets();}
 void cleanup(){
  closeSockets();
  if(conn==null)return;
  // Each restoration step runs even if a previous one failed.
  if(changedLine&&originalLine!=null)try{
   log("Restore line coding result="+conn.controlTransfer(0x21,0x20,0,control.getId(),originalLine,7,1000));
   byte[] check=new byte[7];int n=conn.controlTransfer(0xA1,0x21,0,control.getId(),check,7,1000);
   log("Line coding readback restored="+(n==7&&Arrays.equals(check,originalLine))+" "+hex(check));
  }catch(Throwable e){log("LINE RESTORE ERROR "+e);}
  try{if(claimData)log("Release data="+conn.releaseInterface(data));}catch(Throwable e){log("DATA RELEASE ERROR "+e);}
  try{if(claimControl)log("Release control="+conn.releaseInterface(control));}catch(Throwable e){log("CONTROL RELEASE ERROR "+e);}
  try{
   File driver=targetSysfs==null?null:new File(targetSysfs.getPath()+":1.0/driver");
   if(restoreDriver&&driver!=null){
    if(!driver.exists())log("Reattach original cdc_acm ioctl="+Native.connect(conn.getFileDescriptor(),control.getId()));
    log("Driver restore verified="+driver.exists());
    File dataDriver=new File(targetSysfs.getPath()+":1.1/driver");log("Data driver bound="+dataDriver.exists());
   }
  }catch(Throwable e){log("DRIVER RESTORE ERROR "+e);}
  finally{conn.close();conn=null;}
  log("SESSION CLOSED; no background USB ownership");
 }
 public void onDestroy(){requestStop();super.onDestroy();}
}
