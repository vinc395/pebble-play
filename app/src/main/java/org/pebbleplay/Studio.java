package org.pebbleplay;

import android.graphics.Canvas;
import android.view.MotionEvent;
import static org.pebbleplay.Art.*;

/** Two instruments. Every note is initiated by a touch or a slide across a key. */
final class Studio extends Scene {
    private static final int[] COLORS = {RED,ORANGE,YELLOW,0xff99d359,GREEN,BLUE,PURPLE,PINK};
    private final float[] lit=new float[8];
    private int last=-1;
    int bank;
    private int columns;
    private float cellW,cellH;

    Studio(Host host) { super(host,8); }
    @Override void resize() {
        columns=w>h*1.2f?8:4;
        cellW=(w-24)/columns;
        cellH=(h-110)/(8/columns);
        last=-1;
    }
    static void icon(Canvas c) {
        c.save();
        c.rotate(-12);
        box(c,-38,-18,38,20,6,0xff985441);
        for(int i=0;i<5;i++) {
            float x=(i-2)*17, height=36-i*4;
            box(c,x-7,4-height,x+7,height+4,6,0x30000000);
            box(c,x-7,-height,x+7,height,6,COLORS[i==4?6:i]);
            circle(c,x,-height+7,2.5f,WHITE);
            circle(c,x,height-7,2.5f,WHITE);
        }
        c.restore();
        line(c,36,37,0,8,6,INK);
        circle(c,0,8,10,INK);
        circle(c,-2,6,7,WHITE);
    }
    @Override void draw(Canvas c,float dt) {
        c.drawColor(0xffd8f0ec);
        circle(c,0,h,130,0xffbce6dc);
        circle(c,w,0,130,0xffc3e8ea);
        box(c,w/2-113,13,w/2+113,74,30,WHITE);
        for(int i=0;i<2;i++) {
            float pos=w/2+(i==0?-54:54);
            if(i==bank) box(c,pos-54,18,pos+54,69,25,TEAL);
            text(c,i==0?"Bells":"Piano",pos,43,19,i==bank?WHITE:TEAL);
        }
        for(int i=0;i<8;i++) {
            float x=12+(i%columns+.5f)*cellW;
            float y=91+(i/columns+.5f)*cellH;
            float u=cellW*.45f;
            float v=Math.min(cellH*.44f,206)*(bank==1?1:1-.036f*i);
            int color=COLORS[i];
            float press=lit[i]*lit[i];
            lit[i]=Math.max(0,lit[i]-dt*3.5f);
            box(c,x-u,y-v,x+u,y+v+7,16,0x33243653);
            y+=press*7;
            box(c,x-u,y-v,x+u,y+v,15,bank==0?color:WHITE);
            if(bank==0) {
                circle(c,x,y-v+u*.46f,5,0x60ffffff);
                circle(c,x,y+v-u*.46f,5,0x60ffffff);
            } else {
                box(c,x-u+5,y+v-33,x+u-5,y+v-5,11,color);
                if(i!=2 && i!=6 && i!=7) box(c,x+u*.69f,y-v,x+u*1.08f,y-v*.05f,7,INK);
            }
            smile(c,x,y+v*.11f,Math.min(17,u*.58f));
            if(press>0) box(c,x-u,y-v,x+u,y+v,15,alpha(color,(int)(press*130)));
        }
    }
    @Override void touch(int action,float x,float y,float pressure,int tool) {
        if (action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) { last=-1; return; }
        if(y<85) {
            if (action==MotionEvent.ACTION_DOWN && Math.abs(x-w/2)<125) {
                bank=x<w/2?0:1;
                host.note(bank==0?3:5);
            }
            last=-1;
            return;
        }
        int key=(int)clamp((y-91)/cellH,0,8/columns-1)*columns+
                (int)clamp((x-12)/cellW,0,columns-1);
        if(key!=last) {
            last=key;
            lit[key]=1;
            host.note(key);
            host.pop(12+(key%columns+.5f)*cellW,y,COLORS[key]);
        }
    }
}
