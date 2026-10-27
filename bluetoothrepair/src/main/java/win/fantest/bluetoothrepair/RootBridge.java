package win.fantest.bluetoothrepair;

import android.net.LocalServerSocket;
import android.net.LocalSocket;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Root helper: local UID-authenticated socket, four fixed operations, no arbitrary commands. */
public final class RootBridge {
    static final String SOCKET="fantest.bluetoothrepair.v1";
    private static final File DIR=new File("/data/local/fantest-bluetooth");
    private final AtomicBoolean repairing=new AtomicBoolean();
    private final RecoveryPolicy policy=new RecoveryPolicy();
    private volatile boolean automatic;
    private volatile String result="No repair requested in this session";
    private volatile long lastRepair;
    private final int appUid;

    private RootBridge(int uid) throws IOException {
        appUid=uid;
        if(!DIR.isDirectory()&&!DIR.mkdirs())throw new IOException("Helper storage unavailable");
        automatic=!new File(DIR,"automatic-disabled").exists();
    }
    public static void main(String[] args) throws Exception {
        int uid=Integer.parseInt(args[0]);
        if(android.os.Process.myUid()!=0||uid<10000)throw new SecurityException("Root and installed app UID required");
        new RootBridge(uid).serve();
    }
    private void serve() throws Exception {
        ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
        timer.scheduleWithFixedDelay(()->{
            try {
                JSONObject status=status();
                if(!repairing.get()&&policy.shouldRepair(automatic,status.getBoolean("desiredOn"),status.getString("state"),android.os.SystemClock.elapsedRealtime()))repair(false);
            } catch(Exception e){result="Automatic status unavailable; no repair attempted";}
        },60,60,TimeUnit.SECONDS);
        try(LocalServerSocket server=new LocalServerSocket(SOCKET)) {
            while(true) {
                try(LocalSocket socket=server.accept()) {
                    socket.setSoTimeout(5000);
                    int peer=socket.getPeerCredentials().getUid();
                    if(peer!=appUid&&peer!=0)continue;
                    String command=readCommand(socket.getInputStream());
                    JSONObject answer;
                    switch(command) {
                        case "STATUS":answer=status();break;
                        case "REPAIR":
                            if(!repairing.get())new Thread(()->repair(true),"BluetoothRepair").start();
                            answer=status();break;
                        case "AUTO_ON":setAutomatic(true);answer=status();break;
                        case "AUTO_OFF":setAutomatic(false);answer=status();break;
                        default:answer=new JSONObject().put("error","Unsupported operation");
                    }
                    socket.getOutputStream().write((answer.toString()+"\n").getBytes(StandardCharsets.UTF_8));
                } catch(Exception e){android.util.Log.w("DeckBluetooth","Local request failed: "+e.getClass().getSimpleName());}
            }
        } finally {timer.shutdownNow();}
    }
    static String readCommand(InputStream input) throws IOException {
        StringBuilder s=new StringBuilder();
        for(int i=0;i<32;i++) {
            int b=input.read();
            if(b=='\n')return s.toString();
            if(b<0||b<32||b>126)throw new IOException("Invalid request");
            s.append((char)b);
        }
        throw new IOException("Request too long");
    }
    private void setAutomatic(boolean value) throws IOException {
        File disabled=new File(DIR,"automatic-disabled");
        if(value) {if(disabled.exists()&&!disabled.delete())throw new IOException("Setting could not be saved");}
        else if(!disabled.exists()&&!disabled.createNewFile())throw new IOException("Setting could not be saved");
        automatic=value;
    }
    private JSONObject status() throws Exception {
        String dump=run(6,"/system/bin/dumpsys","-t","3","bluetooth_manager");
        String state="UNKNOWN";
        for(String line:dump.split("\n"))if(line.trim().startsWith("state: ")){state=line.trim().substring(7).trim();break;}
        String desired=run(3,"/system/bin/settings","get","global","bluetooth_on").trim();
        String controller=new File("/sys/class/bluetooth/hci0").exists()?"hci0":new File("/sys/class/bluetooth/hci1").exists()?"hci1":"missing";
        return new JSONObject().put("state",state).put("desiredOn",desired.equals("1"))
            .put("controller",controller).put("power",readSmall("/sys/bus/usb/devices/3-5/power/control"))
            .put("automatic",automatic).put("busy",repairing.get()).put("result",result).put("lastRepair",lastRepair);
    }
    private void repair(boolean manual) {
        if(!repairing.compareAndSet(false,true))return;
        result="Repairing Bluetooth; pairings are preserved";
        try {
            // The root-owned recovery script is installed separately and accepts no app input.
            run(90,"/system/bin/sh","/data/adb/modules/sda_bt_recovery/service.sh",manual?"manual":"auto");
            JSONObject after=status();
            result=!manual&&!after.getBoolean("desiredOn")?"Bluetooth was switched off; automatic repair stopped.":after.getString("state").equals("ON")?"Bluetooth is ON. Repair completed.":"Repair finished but Bluetooth is not ON. Retry or check hardware.";
        }catch(Exception e){result="Repair failed: "+e.getClass().getSimpleName();}
        finally {lastRepair=System.currentTimeMillis();repairing.set(false);}
    }
    private static String readSmall(String path) {
        try(BufferedReader r=new BufferedReader(new FileReader(path))){String s=r.readLine();return s==null?"unknown":s.trim();}
        catch(IOException e){return "unavailable";}
    }
    private static String run(int seconds,String...command) throws Exception {
        File out=File.createTempFile("command-", ".out", DIR);
        Process p=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(out).start();
        try {
            if(!p.waitFor(seconds,TimeUnit.SECONDS)){p.destroyForcibly();throw new IOException("Command timeout");}
            if(p.exitValue()!=0)throw new IOException("Command failed");
            if(out.length()>1048576)throw new IOException("Output limit");
            return new String(Files.readAllBytes(out.toPath()),StandardCharsets.UTF_8);
        }finally{if(p.isAlive())p.destroyForcibly();out.delete();}
    }
}
