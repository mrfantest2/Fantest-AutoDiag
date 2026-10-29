package com.fr3ts0n.ecu.gui.androbd;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;
import com.fr3ts0n.ecu.Conversion;
import com.fr3ts0n.ecu.EcuDataItem;
import com.fr3ts0n.ecu.EcuDataPv;
import com.fr3ts0n.ecu.prot.obd.ObdProt;
import org.achartengine.model.XYSeries;

/** Actual scanner presentation. This class never creates or sends diagnostic requests. */
final class ScannerSurface extends LinearLayout {
 private static final int BG=0xff09131d,PANEL=0xff152633,EDGE=0xff2b4051,INK=0xfff0f5fa,MUTED=0xffa2b4c5,CYAN=0xff20d4f0,YELLOW=0xffffd34d;
 private final MainActivity owner;
 private final View original;
 private final TextView source,detail,chartLabel,overview;
 private final TextView[] values=new TextView[4],units=new TextView[4];
 private final int[] pids={0x0d,0x0c,0x05,0x42};
 private final String[] names={"Vehicle speed","Engine speed","Coolant","System voltage"};
 private final ScrollView dashboard;
 private final HistoryChart chart;
 private int metric=0x0c;
 private boolean listMode;
 private String monitoredPids="";
 private Button dashboardButton,listButton,saveButton;
 private final Button[] metricButtons=new Button[4];
 private final Runnable tick=new Runnable(){public void run(){if(owner.hasWindowFocus())refresh();postDelayed(this,500);}};

 ScannerSurface(MainActivity owner,View original){
  super(owner);this.owner=owner;this.original=original;setOrientation(VERTICAL);setBackgroundColor(Appearance.color(getContext(),BG));
  setPadding(dp(12),dp(6),dp(12),dp(8));
  androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this,(v,insets)->{androidx.core.graphics.Insets bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());v.setPadding(dp(12)+bars.left,dp(6)+bars.top,dp(12)+bars.right,dp(8)+bars.bottom);return insets;});
  LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);
  source=text("OFFLINE / CACHED",11,Appearance.color(getContext(),CYAN),true);source.setPadding(dp(10),dp(7),dp(10),dp(7));source.setBackground(panel(Appearance.color(getContext(),0xff123246)));top.addView(source,new LayoutParams(0,-2,1));
  Button session=button("Session",this::session,false);LayoutParams sp=new LayoutParams(dp(96),dp(44));sp.setMargins(dp(8),0,0,0);top.addView(session,sp);addView(top);
  detail=text("Connect deliberately to read vehicle data.",11,Appearance.color(getContext(),MUTED),false);addView(detail);
  LinearLayout workspace=row();for(String name:new String[]{"Scanner","CAN Listener","Signal Finder","Recorded"}){Button b=button(name,()->{if(name.equals("Scanner"))return;owner.scannerAction(name.equals("CAN Listener")?"can":name.equals("Signal Finder")?"finder":"recorded");},name.equals("Scanner"));LayoutParams p=new LayoutParams(0,dp(44),1);p.setMargins(dp(2),dp(4),dp(2),dp(6));workspace.addView(b,p);}addView(workspace);
  HorizontalScrollView navScroll=new HorizontalScrollView(owner);navScroll.setHorizontalScrollBarEnabled(false);
  LinearLayout nav=row();String[] labels={"Live data","Vehicle info","Fault codes","Freeze frame"};int[] services={1,9,3,2};
  for(int i=0;i<labels.length;i++){final int svc=services[i];Button b=button(labels[i],()->owner.scannerSelectService(svc),owner.scannerService()==svc);b.setTextSize(12);LayoutParams bp=new LayoutParams(-2,dp(46));bp.setMargins(0,dp(4),dp(6),dp(8));nav.addView(b,bp);}
  navScroll.addView(nav);addView(navScroll,new LayoutParams(-1,-2));
  boolean data=owner.scannerService()==ObdProt.OBD_SVC_DATA||owner.scannerService()==ObdProt.OBD_SVC_NONE;
  if(data){
   LinearLayout modes=row();Button dash=button("Dashboard",()->showList(false),true),list=button("All readings",()->showList(true),false);
   dashboardButton=dash;listButton=list;
   modes.addView(dash,new LayoutParams(0,dp(44),1));LayoutParams lp=new LayoutParams(0,dp(44),1);lp.setMargins(dp(6),0,0,0);modes.addView(list,lp);addView(modes);gap(this,8);
  }
  FrameLayout body=new FrameLayout(owner);addView(body,new LayoutParams(-1,0,1));
  if(original.getParent() instanceof ViewGroup)((ViewGroup)original.getParent()).removeView(original);
  body.addView(original,new FrameLayout.LayoutParams(-1,-1));
  dashboard=new ScrollView(owner);dashboard.setFillViewport(true);LinearLayout page=col();page.setPadding(0,dp(4),0,dp(12));dashboard.addView(page);body.addView(dashboard,new FrameLayout.LayoutParams(-1,-1));
  boolean wide=getResources().getConfiguration().screenWidthDp>=840&&getResources().getConfiguration().fontScale<=1.3f;
  LinearLayout content=wide?row():col();page.addView(content);
  LinearLayout main=col(),side=col();content.addView(main,wide?new LayoutParams(0,-2,7):new LayoutParams(-1,-2));
  if(wide){LayoutParams sideLp=new LayoutParams(0,-2,3);sideLp.setMargins(dp(14),0,0,0);content.addView(side,sideLp);}
  String[] kinds={"Speed","Engine","Coolant","Voltage"};
  for(int r=0;r<(wide?1:2);r++){
   LinearLayout tiles=row();main.addView(tiles);
   int start=wide?0:r*2,end=wide?4:start+2;
   for(int i=start;i<end;i++){
    LinearLayout tile=card();LinearLayout title=row();title.setGravity(Gravity.CENTER_VERTICAL);title.addView(icon(kinds[i],Appearance.color(getContext(),CYAN)),new LayoutParams(dp(27),dp(27)));TextView label=text(names[i],11,Appearance.color(getContext(),INK),false);label.setPadding(dp(8),0,0,0);title.addView(label,new LayoutParams(0,-2,1));tile.addView(title);
    LinearLayout num=row();num.setGravity(Gravity.BOTTOM);values[i]=text("—",wide?27:30,Appearance.color(getContext(),INK),true);units[i]=text("",11,Appearance.color(getContext(),MUTED),false);units[i].setPadding(dp(5),0,0,dp(9));num.addView(values[i]);num.addView(units[i]);tile.addView(num);
    final int pid=pids[i];tile.setContentDescription(names[i]);tile.setFocusable(true);tile.setOnClickListener(v->{metric=pid;refresh();});
    LayoutParams tlp=new LayoutParams(0,-2,1);tlp.setMargins(i==start?0:dp(8),0,0,dp(10));tiles.addView(tile,tlp);
   }
  }
  LinearLayout plot=card();chartLabel=text("Engine speed",18,Appearance.color(getContext(),INK),true);plot.addView(chartLabel);
  LinearLayout metrics=row();String[] ml={"RPM","Speed","Coolant","Voltage"};for(int i=0;i<ml.length;i++){
   final int pid=new int[]{0x0c,0x0d,0x05,0x42}[i];Button b=button(ml[i],()->{metric=pid;refresh();},i==0);metricButtons[i]=b;b.setTextSize(10);b.setPadding(dp(4),dp(5),dp(4),dp(5));LayoutParams bp=new LayoutParams(0,dp(40),1);bp.setMargins(dp(2),dp(6),dp(2),dp(6));metrics.addView(b,bp);
  }plot.addView(metrics);
  chart=new HistoryChart();plot.addView(chart,new LayoutParams(-1,dp(wide?190:180)));
  plot.addView(text("Recorded samples · last 60 seconds · stored sensor units",10,Appearance.color(getContext(),MUTED),false));main.addView(plot,new LayoutParams(-1,-2));gap(main,10);
  LinearLayout actions=row();Button save=button("Save session",()->owner.scannerAction("save"),true);saveButton=save;actions.addView(save,new LayoutParams(0,dp(48),1));Button connect=button("Connection tools",()->owner.scannerAction("connect"),false);LayoutParams ap=new LayoutParams(0,dp(48),1);ap.setMargins(dp(8),0,0,0);actions.addView(connect,ap);main.addView(actions);
  if(!wide){gap(main,12);side=main;}
  LinearLayout info=card();info.addView(text("VEHICLE / SESSION",11,Appearance.color(getContext(),CYAN),true));info.addView(new WorkspaceGraphics.Car(owner),new LayoutParams(-1,dp(100)));
  overview=text("",13,Appearance.color(getContext(),MUTED),false);info.addView(overview);side.addView(info,new LayoutParams(-1,-2));gap(side,10);
  LinearLayout safety=card();LinearLayout lock=row();lock.setGravity(Gravity.CENTER_VERTICAL);lock.addView(icon("Lock",Appearance.color(getContext(),MUTED)),new LayoutParams(dp(25),dp(25)));TextView title=text("Read-only protection",16,Appearance.color(getContext(),INK),true);title.setPadding(dp(10),0,0,0);lock.addView(title);safety.addView(lock);safety.addView(text("DTC clearing, actuator commands, coding and firmware writes are disabled.",12,Appearance.color(getContext(),MUTED),false));side.addView(safety);
  showList(!data);refresh();
 }
 private void showList(boolean list){listMode=list;original.setVisibility(list?VISIBLE:GONE);dashboard.setVisibility(list?GONE:VISIBLE);if(dashboardButton!=null){style(dashboardButton,!list);style(listButton,list);}}
 View originalContent(){return original;}
 void restorePresentation(ScannerSurface prior){metric=prior.metric;showList(prior.listMode);refresh();}
 private void style(Button button,boolean selected){button.setSelected(selected);button.setTextColor(selected?Appearance.color(getContext(),BG):Appearance.color(getContext(),INK));button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4420d4f0),panel(selected?Appearance.color(getContext(),CYAN):Appearance.color(getContext(),0xff203646)),null));}
 private void session(){
  String[] actions={"Connection tools","Save session","Open saved session","Start simulated session","Recorded TopScan diagnostics","Disconnect / end simulation","Back to Garage"};
  new AlertDialog.Builder(owner).setTitle("Scanner session").setItems(actions,(d,i)->owner.scannerAction(new String[]{"connect","save","load","demo","recorded","stop","garage"}[i])).setNegativeButton("Cancel",null).show();
 }
 void refresh(){
  String s=owner.scannerSource();set(source,s);
  if(isAttachedToWindow()&&owner.hasWindowFocus()){
   java.util.Set<Integer> visible=new java.util.TreeSet<>();
   if(!listMode&&owner.scannerService()==1&&(s.equals("SIMULATED DATA")||s.equals("ADAPTER SESSION")))for(int pid:pids)if(find(owner.scannerPidAdapter(),pid)!=null)visible.add(pid);
   String signature=visible.toString();if(!signature.equals(monitoredPids)){ObdProt.resetFixedPid();if(!visible.isEmpty())MainActivity.setFixedPids(visible);monitoredPids=signature;}
  }
  if(saveButton!=null){boolean allowed=owner.scannerCanSave();saveButton.setEnabled(allowed);saveButton.setAlpha(allowed?1f:.45f);}
  int[] mp={0x0c,0x0d,0x05,0x42};for(int i=0;i<4;i++)if(metricButtons[i]!=null&&metricButtons[i].isSelected()!=(metric==mp[i]))style(metricButtons[i],metric==mp[i]);source.setTextColor(s.contains("SIMULATED")||s.contains("SAVED")?Appearance.color(getContext(),YELLOW):Appearance.color(getContext(),CYAN));
  set(detail,owner.scannerStatus());
  EcuDataPv selected=null;ObdItemAdapter adapter=owner.scannerPidAdapter();
  for(int i=0;i<pids.length;i++){
   EcuDataPv pv=find(adapter,pids[i]);Object value=pv==null?null:pv.get(EcuDataPv.FID_VALUE);
   set(values[i],value==null?"—":format(pv));set(units[i],pv==null?"":pv.getUnits());
   if(pids[i]==metric)selected=pv;
  }
  if(selected==null)selected=find(adapter,metric);
  set(chartLabel,selected==null?(metric==0x0c?"Engine speed":metric==0x0d?"Vehicle speed":metric==5?"Coolant":"Voltage"):String.valueOf(selected.get(EcuDataPv.FID_DESCRIPT)));
  chart.update(selected);
  android.content.SharedPreferences prefs=owner.getSharedPreferences("fantest_vehicle",0);
  String vehicle=(prefs.getString("make","Generic OBD-II")+" "+prefs.getString("model","")+" "+prefs.getString("year","")).trim();
  int received=0;for(int i=0;i<adapter.getCount();i++){Object o=adapter.getItem(i);if(o instanceof EcuDataPv&&((EcuDataPv)o).get(EcuDataPv.FID_VALUE)!=null)received++;}
  set(overview,vehicle+"\n\n"+s+"\n"+received+" received data items\n\nAdapter identity and vehicle support are separate checks. Graphs only use samples received or loaded by the scanner.");
 }
 static EcuDataPv find(ObdItemAdapter adapter,int pid){for(int i=0;i<adapter.getCount();i++){Object item=adapter.getItem(i);if(item instanceof EcuDataPv){EcuDataPv pv=(EcuDataPv)item;Object id=pv.get(EcuDataPv.FID_PID);if(id instanceof Number&&((Number)id).intValue()==pid)return pv;}}return null;}
 private String format(EcuDataPv pv){
  Object value=pv.get(EcuDataPv.FID_VALUE),conversion=pv.get(EcuDataPv.FID_CNVID);
  try{if(value instanceof Number&&conversion instanceof Conversion[]){Conversion c=((Conversion[])conversion)[EcuDataItem.cnvSystem];if(c!=null)return c.physToPhysFmtString((Number)value,(String)pv.get(EcuDataPv.FID_FORMAT));}}catch(Exception ignored){}
  return String.valueOf(value);
 }
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(tick);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)monitoredPids="";}
 @Override protected void onDetachedFromWindow(){removeCallbacks(tick);ObdProt.resetFixedPid();super.onDetachedFromWindow();}
 private void set(TextView view,String value){if(value==null)value="";if(!value.contentEquals(view.getText()))view.setText(value);}
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout row(){LinearLayout l=new LinearLayout(owner);l.setOrientation(HORIZONTAL);return l;}
 private LinearLayout col(){LinearLayout l=new LinearLayout(owner);l.setOrientation(VERTICAL);return l;}
 private void gap(LinearLayout parent,int n){parent.addView(new View(owner),new LayoutParams(1,dp(n)));}
 private GradientDrawable panel(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(13));d.setStroke(dp(1),Appearance.color(getContext(),EDGE));return d;}
 private LinearLayout card(){LinearLayout c=col();c.setPadding(dp(12),dp(12),dp(12),dp(10));c.setBackground(panel(Appearance.color(getContext(),PANEL)));return c;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(owner);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(3),0,dp(6));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private Button button(String s,Runnable action,boolean primary){Button b=new Button(owner);b.setAllCaps(false);b.setText(s);b.setTextSize(13);b.setTextColor(primary?Appearance.color(getContext(),BG):Appearance.color(getContext(),INK));b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(10),dp(7),dp(10),dp(7));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4420d4f0),panel(primary?Appearance.color(getContext(),CYAN):Appearance.color(getContext(),0xff203646)),null));b.setOnClickListener(v->action.run());return b;}
 private ImageView icon(String kind,int color){ImageView i=new ImageView(owner);i.setImageDrawable(new WorkspaceGraphics.Icon(kind,color));i.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);return i;}

 private final class HistoryChart extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private double[][] samples={new double[0],new double[0]};
  private String unit="";
  HistoryChart(){super(owner);setContentDescription("Chart of recorded scanner samples");}
  void update(EcuDataPv pv){
   double[][] previous=samples;String previousUnit=unit;
   samples=new double[][]{new double[0],new double[0]};unit="";
   if(pv!=null){unit=String.valueOf(pv.get(EcuDataPv.FID_UNITS));Object data=pv.get(ObdItemAdapter.FID_DATA_SERIES);
    if(data instanceof XYSeries){XYSeries series=(XYSeries)data;synchronized(series){int n=series.getItemCount(),start=Math.max(0,n-240);double[] x=new double[n-start],y=new double[n-start];for(int i=start;i<n;i++){x[i-start]=series.getX(i);y[i-start]=series.getY(i);}samples=ScannerPresentation.window(x,y);}}
   }if(!java.util.Arrays.equals(previous[0],samples[0])||!java.util.Arrays.equals(previous[1],samples[1])||!previousUnit.equals(unit))invalidate();
  }
  @Override protected void onDraw(Canvas c){
   float left=dp(42),right=getWidth()-dp(10),top=dp(15),bottom=getHeight()-dp(25);if(right<=left||bottom<=top)return;
   paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setTextSize(dp(10));paint.setStrokeWidth(dp(1));
   int count=samples[0].length;double low=0,high=metric==0x0c?4000:metric==0x42?16:120;if(count>0){low=Double.POSITIVE_INFINITY;high=Double.NEGATIVE_INFINITY;for(double value:samples[1]){low=Math.min(low,value);high=Math.max(high,value);}if(low==high){low-=1;high+=1;}double pad=(high-low)*.1;low-=pad;high+=pad;}
   for(int i=0;i<=4;i++){float y=top+(bottom-top)*i/4;paint.setColor(Appearance.color(getContext(),0xff29404f));c.drawLine(left,y,right,y,paint);paint.setColor(Appearance.color(getContext(),MUTED));c.drawText(String.format(java.util.Locale.US,"%.0f",high-(high-low)*i/4),0,y+dp(3),paint);}
   for(int i=0;i<=4;i++){float x=left+(right-left)*i/4;paint.setColor(Appearance.color(getContext(),0xff243846));c.drawLine(x,top,x,bottom,paint);paint.setColor(Appearance.color(getContext(),MUTED));c.drawText(String.valueOf(60-i*15),x-dp(4),bottom+dp(16),paint);}
   if(count<2){paint.setColor(Appearance.color(getContext(),MUTED));paint.setTextSize(dp(12));String message=count==0?"No recorded samples":"Waiting for more samples";c.drawText(message,left+(right-left-paint.measureText(message))/2,top+(bottom-top)/2,paint);return;}
   double latest=samples[0][count-1];Path path=new Path();for(int i=0;i<count;i++){float x=left+(float)((samples[0][i]-(latest-60000))/60000)*(right-left);float y=bottom-(float)((samples[1][i]-low)/(high-low))*(bottom-top);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
   Path fill=new Path(path);fill.lineTo(right,bottom);float first=left+(float)((samples[0][0]-(latest-60000))/60000)*(right-left);fill.lineTo(first,bottom);fill.close();paint.setShader(new LinearGradient(0,top,0,bottom,0x5520d4f0,0x0020d4f0,Shader.TileMode.CLAMP));c.drawPath(fill,paint);paint.setShader(null);paint.setColor(Appearance.color(getContext(),CYAN));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);paint.setColor(Appearance.color(getContext(),MUTED));c.drawText(unit.equals("null")?"":unit,left,dp(10),paint);
  }
 }
}
