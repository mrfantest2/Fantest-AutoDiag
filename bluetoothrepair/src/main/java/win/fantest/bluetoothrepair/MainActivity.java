package win.fantest.bluetoothrepair;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.widget.*;
import android.view.Gravity;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private TextView status,details,result;
    private Button repair,automatic,refresh;
    private boolean requestRunning,autoOn;
    private final Runnable poll=new Runnable(){public void run(){request("STATUS");handler.postDelayed(this,5000);}};
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(32,24,32,24);root.setBackgroundColor(Color.rgb(244,247,250));
        scroll.addView(root);setContentView(scroll);
        TextView title=text("Deck Bluetooth Repair",28,true);root.addView(title);
        root.addView(text("Repair Bluetooth and keep your saved pairings.",16,false));
        status=text("Checking Bluetooth…",26,true);root.addView(status);
        details=text("",16,false);root.addView(details);
        repair=button("Repair now",()->request("REPAIR"));root.addView(repair);
        automatic=button("Automatic repair: checking…",()->request(autoOn?"AUTO_OFF":"AUTO_ON"));root.addView(automatic);
        refresh=button("Refresh status",()->request("STATUS"));root.addView(refresh);
        root.addView(button("Bluetooth settings",()->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))));
        result=text("",16,false);root.addView(result);
        root.addView(text("Automatic checks run once a minute. Two consecutive failed checks are required. Deliberately switching Bluetooth off is respected. Repairs preserve pairings and never reboot the Deck.",14,false));
        root.addView(text("For this rooted BlissOS Steam Deck. This app repairs the Bluetooth radio; it does not unlock TOPDON diagnostic protocols.",14,false));
    }
    private TextView text(String s,int size,boolean bold) {
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(24,42,60));t.setPadding(0,8,0,12);
        if(bold)t.setTypeface(null,1);return t;
    }
    private Button button(String label,Runnable action) {
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(17);b.setMinHeight(64);b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,6,0,6);b.setLayoutParams(lp);return b;
    }
    @Override protected void onResume(){super.onResume();handler.post(poll);}
    @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);worker.shutdownNow();super.onDestroy();}
    private void request(String command) {
        if(requestRunning||isFinishing()||isDestroyed())return;
        requestRunning=true;repair.setEnabled(false);automatic.setEnabled(false);refresh.setEnabled(false);
        worker.execute(()->{
            JSONObject value=null;String error=null;
            try(LocalSocket socket=new LocalSocket()) {
                socket.connect(new LocalSocketAddress(RootBridge.SOCKET));socket.setSoTimeout(15000);
                if(socket.getPeerCredentials().getUid()!=0)throw new SecurityException("Helper is not root");
                socket.getOutputStream().write((command+"\n").getBytes(StandardCharsets.UTF_8));
                StringBuilder s=new StringBuilder();
                for(int i=0;i<8192;i++){int c=socket.getInputStream().read();if(c<0||c=='\n')break;s.append((char)c);}
                value=new JSONObject(s.toString());
            }catch(Exception e){error="Bluetooth helper unavailable. The local startup helper needs attention. "+e.getClass().getSimpleName();}
            JSONObject answer=value;String failure=error;
            handler.post(()->{
                if(isDestroyed())return;requestRunning=false;refresh.setEnabled(true);
                if(answer==null){status.setText("Helper unavailable");details.setText(failure);result.setText("No repair was attempted.");return;}
                if(answer.has("error")){status.setText("Request rejected");details.setText(answer.optString("error"));return;}
                boolean busy=answer.optBoolean("busy");autoOn=answer.optBoolean("automatic");
                String state=answer.optString("state","UNKNOWN");status.setText(busy?"Repairing Bluetooth…":"Bluetooth: "+state);
                details.setText("Controller: "+answer.optString("controller")+"   •   USB power: "+answer.optString("power")+"\nLocal helper: running   •   Automatic checks: "+(autoOn?"enabled":"disabled"));
                automatic.setText("Automatic repair: "+(autoOn?"ON":"OFF"));automatic.setEnabled(true);repair.setEnabled(!busy);
                result.setText(answer.optString("result"));
            });
        });
    }
}
