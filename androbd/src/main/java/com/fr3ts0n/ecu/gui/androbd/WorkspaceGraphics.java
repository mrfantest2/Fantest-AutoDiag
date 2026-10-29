package com.fr3ts0n.ecu.gui.androbd;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Resolution independent artwork. Demo chart is static, never vehicle telemetry. */
final class WorkspaceGraphics {
    private WorkspaceGraphics() {}
    static final class Icon extends Drawable {
        private final String kind;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Icon(String kind, int color) { this.kind=kind; p.setColor(color); }
        private void line(Canvas c,float... points) {
            Path path=new Path(); path.moveTo(points[0],points[1]);
            for(int i=2;i<points.length;i+=2) path.lineTo(points[i],points[i+1]);
            c.drawPath(path,p);
        }
        @Override public void draw(Canvas target) {
            Canvas c=target; int save=c.save(); Rect b=getBounds();
            c.translate(b.left,b.top); c.scale(b.width()/24f,b.height()/24f);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            switch(kind) {
                case "Garage": line(c,3,11,12,3,21,11,21,21,15,21,15,14,9,14,9,21,3,21,3,11);break;
                case "Scan": c.drawCircle(10,10,6,p);line(c,14.5f,14.5f,21,21);break;
                case "Live data": line(c,2,13,6,13,9,4,13,21,16,10,19,13,22,13);break;
                case "Reports": line(c,6,2,15,2,20,7,20,22,6,22,6,2);line(c,15,2,15,7,20,7);line(c,9,11,16,11);line(c,9,15,16,15);line(c,9,18,14,18);break;
                case "Connection": line(c,7,8,4,8,4,16,7,16);line(c,17,8,20,8,20,16,17,16);line(c,9,5,15,5,15,19,9,19,9,5);line(c,11,2,11,5);line(c,13,19,13,22);break;
                case "Fault codes": line(c,12,3,22,21,2,21,12,3);line(c,12,9,12,14);c.drawCircle(12,18,.6f,p);break;
                case "Settings": c.drawCircle(12,12,4,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,12+8*(float)Math.cos(a),12+8*(float)Math.sin(a),12+10*(float)Math.cos(a),12+10*(float)Math.sin(a));}c.drawCircle(12,12,8,p);break;
                case "Engine": line(c,5,7,9,7,11,5,16,5,18,9,21,9,21,17,18,17,16,20,6,20,6,17,3,17,3,10,5,10,5,7);line(c,9,2,15,2);line(c,12,2,12,5);line(c,1,9,1,18);break;
                case "Coolant": line(c,11,4,11,15);c.drawCircle(11,17,3,p);line(c,11,4,14,4);line(c,11,8,14,8);line(c,11,11,14,11);line(c,2,22,5,20,8,22,12,21,16,22,20,20,23,22);break;
                case "Voltage": line(c,3,7,21,7,21,21,3,21,3,7);line(c,7,4,7,7);line(c,17,4,17,7);line(c,6,12,10,12);line(c,8,10,8,14);line(c,15,12,19,12);break;
                case "Speed": c.drawArc(3,3,21,21,145,250,false,p);line(c,12,12,17,7);line(c,5,12,7,12);line(c,12,5,12,7);c.drawCircle(12,12,1.2f,p);break;
                case "Lock": c.drawRoundRect(5,10,19,22,2,2,p);c.drawArc(8,2,16,17,180,180,false,p);line(c,12,15,12,18);break;
                case "Info": c.drawCircle(12,12,9,p);line(c,12,11,12,17);c.drawCircle(12,7,.6f,p);break;
                case "Record": c.drawCircle(12,12,9,p);p.setStyle(Paint.Style.FILL);c.drawCircle(12,12,5,p);break;
                case "Back": line(c,15,4,7,12,15,20);line(c,7,12,22,12);break;
                case "Chevron": line(c,9,5,16,12,9,19);break;
                case "Radio": c.drawArc(2,3,22,23,220,100,false,p);c.drawArc(6,8,18,22,220,100,false,p);c.drawCircle(12,19,1,p);break;
                default: c.drawCircle(12,12,8,p);line(c,12,8,12,13);c.drawCircle(12,17,.6f,p);
            }
            c.restoreToCount(save);
        }
        @Override public void setAlpha(int alpha){p.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    /** Stylized generic sedan, intentionally not a photo of a selected vehicle. */
    static final class Car extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Car(Context context){super(context);setContentDescription("Generic vehicle illustration");}
        @Override protected void onDraw(Canvas c){
            float scale=Math.min(getWidth()/260f,getHeight()/130f);
            c.save();c.translate((getWidth()-260*scale)/2,(getHeight()-130*scale)/2);c.scale(scale,scale);
            p.setColor(0x55000000);p.setStyle(Paint.Style.FILL);c.drawOval(17,100,248,120,p);
            Path car=new Path();car.moveTo(14,83);car.lineTo(33,67);car.lineTo(73,57);car.lineTo(105,29);
            car.cubicTo(136,20,176,25,190,36);car.lineTo(218,61);car.lineTo(246,72);car.lineTo(251,97);
            car.lineTo(224,106);car.lineTo(38,106);car.lineTo(13,97);car.close();
            p.setShader(new LinearGradient(0,28,0,110,new int[]{0xffb4c4d4,0xff60788c,0xff23384b},null,Shader.TileMode.CLAMP));c.drawPath(car,p);p.setShader(null);
            p.setColor(0xff668296);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawPath(car,p);p.setStyle(Paint.Style.FILL);
            Path glass=new Path();glass.moveTo(84,58);glass.lineTo(112,33);glass.lineTo(145,31);glass.lineTo(143,57);glass.close();
            p.setColor(0xff0b2332);c.drawPath(glass,p);
            glass.reset();glass.moveTo(151,32);glass.lineTo(177,35);glass.lineTo(202,58);glass.lineTo(151,57);glass.close();c.drawPath(glass,p);
            p.setColor(0xffdafaff);c.drawRoundRect(19,77,53,82,2,2,p);
            p.setColor(0xffef6979);c.drawRoundRect(231,74,245,79,2,2,p);
            p.setColor(0xff06131d);c.drawRoundRect(18,86,53,93,3,3,p);
            for(int x:new int[]{65,206}){p.setColor(0xff07111a);c.drawCircle(x,100,19,p);p.setColor(0xff869aaa);c.drawCircle(x,100,13,p);p.setColor(0xff283c4d);c.drawCircle(x,100,9,p);p.setColor(0xffb7c8d6);c.drawCircle(x,100,4,p);}
            c.restore();
        }
    }

    static final class Chart extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean demo;
        private final String metric;
        private final float density;
        private static final float[] WAVE={.18f,.19f,.18f,.22f,.21f,.27f,.24f,.25f,.23f,.28f,.43f,.65f,.72f,.68f,.53f,.47f,.49f,.41f,.38f,.25f,.29f,.43f,.37f,.31f,.4f,.55f,.67f,.6f,.49f,.44f,.35f,.38f,.47f,.46f,.32f,.27f,.36f,.41f};
        Chart(Context c,boolean demo,String metric){super(c);this.demo=demo;this.metric=metric;density=getResources().getDisplayMetrics().density;setContentDescription(demo?"Static demonstration "+metric+" chart. Not vehicle data.":"No vehicle samples. Chart empty.");}
        @Override protected void onDraw(Canvas c){
            float left=42*density,top=12*density,right=getWidth()-10*density,bottom=getHeight()-32*density;
            if(right<=left||bottom<=top)return;
            p.setShader(null);p.setStrokeWidth(density);p.setTextSize(10*density);p.setTypeface(Typeface.DEFAULT);
            for(int i=0;i<=4;i++){float y=top+(bottom-top)*i/4;
                p.setColor(Appearance.color(getContext(),0xff263849));c.drawLine(left,y,right,y,p);
                p.setColor(Appearance.color(getContext(),0xff8fa4b7));String value=metric.equals("RPM")?String.valueOf(4000-i*1000):metric.equals("Speed")?String.valueOf(120-i*30):String.valueOf(120-i*30);
                c.drawText(value,2*density,y+4*density,p);
            }
            for(int i=0;i<=6;i++){float x=left+(right-left)*i/6;p.setColor(Appearance.color(getContext(),0xff213243));c.drawLine(x,top,x,bottom,p);p.setColor(Appearance.color(getContext(),0xff8fa4b7));c.drawText(String.valueOf(60-i*10),x-5*density,bottom+19*density,p);}
            if(demo){
                Path line=new Path();for(int i=0;i<WAVE.length;i++){float x=left+(right-left)*i/(WAVE.length-1);float y=bottom-(bottom-top)*(metric.equals("RPM")?WAVE[i]:metric.equals("Speed")?.42f+WAVE[i]*.25f:.72f+WAVE[i]*.04f);if(i==0)line.moveTo(x,y);else line.lineTo(x,y);}
                Path area=new Path(line);area.lineTo(right,bottom);area.lineTo(left,bottom);area.close();
                p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,top,0,bottom,0x5520d4f0,0x0020d4f0,Shader.TileMode.CLAMP));c.drawPath(area,p);p.setShader(null);
                p.setColor(Appearance.color(getContext(),0xff20d4f0));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*density);c.drawPath(line,p);p.setStyle(Paint.Style.FILL);
            }else{
                p.setColor(Appearance.color(getContext(),0xffa5b6c6));p.setTextSize(13*density);String t="No vehicle samples";c.drawText(t,left+(right-left-p.measureText(t))/2,top+(bottom-top)/2,p);
            }
        }
    }
}
