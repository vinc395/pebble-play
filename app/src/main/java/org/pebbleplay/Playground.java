package org.pebbleplay;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import static org.pebbleplay.Art.*;

final class Playground extends View implements Scene.Host {
    static final String[] TITLES={"Balloons","Feed me","Little cars","Duck pond",
            "Fruit baskets","Stack up","Digger","Caterpillars","Music","Splash",
            "Dino eggs","Fire engine","Draw","Shapes","Puzzles","Count to 10"};
    private static final int[] ORDER={0,1,2,3,12,8,10,11,4,5,6,7,9,13,14,15};
    private static final int[] SKY={0xffcfeaff,0xffffdfbc,0xffd5f2db,0xffbdecea,
            0xfffbdccb,0xffd5eff9,0xffffe2b8,0xffd8f3d1,0xffe6ddff,0xffc4eaff,
            0xffdff0c9,0xffffd8d0,0xffffeab7,0xfff9d8e6,0xffd5efeb,0xffeadfff};
    private static final int GATE=20, PAGE=21, HOME=22, AGAIN=23, TOY=24, NONE=-1;
    private final MainActivity owner;
    private final Sketch sketch=new Sketch(this);
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF[] slots=new RectF[8];
    private final float[] life=new float[60],px=new float[60],py=new float[60],
            vx=new float[60],vy=new float[60];
    private final int[] hue=new int[60];
    private int particle, page, pressed=NONE, activeId=-1;
    private float density,unit,width,height,top,bottom,scale,downX,downY;
    private long frame;
    private boolean running;
    boolean resting;
    Scene scene;

    public Playground(android.content.Context context) {
        super(context);
        owner=(MainActivity)context;
        density=getResources().getDisplayMetrics().density;
        setFocusable(true);
        setClickable(true);
        setSoundEffectsEnabled(false);
        setContentDescription("Pebble Play");
        for(int i=0;i<slots.length;i++) slots[i]=new RectF();
    }
    void running(boolean value) {
        running=value;
        frame=0;
        if(!value) cancelGesture();
        invalidate();
    }
    void open(int id) {
        cancelGesture();
        java.util.Arrays.fill(life,0);
        if(id<0) scene=null;
        else if(id==8) scene=new Studio(this);
        else if(id==12) scene=sketch;
        else if(id==2 || id==5 || id==6 || id==11) scene=new Garage(this,id);
        else if(id==1 || id==4 || id>=13) scene=new Orchard(this,id);
        else scene=new Pond(this,id);
        setContentDescription(resting?"Play break. Grown-ups only":scene==null?"Pebble Play":TITLES[id]);
        frame=0;
        layoutBoard();
        invalidate();
    }
    private void layoutBoard() {
        if(width<=0 || height<=0) return;
        if(scene!=null) {
            top=Math.min(65,Math.max(52,height*.11f));
            scale=Math.min(width,height-top)/360f;
            if(scale<=0) scale=1;
            scene.w=width/scale;
            scene.h=Math.max(1,(height-top)/scale);
            scene.resize();
            return;
        }
        boolean wide=width>=height;
        int cols=wide?4:2, rows=8/cols;
        top=clamp(height*.113f,56,88);
        bottom=clamp(height*.104f,54,80);
        float gap=clamp(Math.min(width,height)*.035f,8,18);
        float bh=(height-top-bottom-gap*(rows-1))/rows;
        float bw=Math.min((width-(cols+1)*gap)/cols,Math.max(125,bh*1.76f));
        float margin=(width-bw*cols-gap*(cols-1))*.5f;
        for(int i=0;i<8;i++) {
            float x=margin+(i%cols)*(bw+gap), y=top+(i/cols)*(bh+gap);
            slots[i].set(x,y,x+bw,y+bh);
        }
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh) {
        cancelGesture();
        unit=Math.min(Math.min(w,h)/310f,Math.max(density,Math.min(w,h)/530f));
        if(unit<=0) unit=1;
        width=w/unit; height=h/unit;
        layoutBoard();
    }
    private static void icon(Canvas c,int id) {
        if(id==8) Studio.icon(c);
        else if(id==12) Sketch.icon(c);
        else if(id==2 || id==5 || id==6 || id==11) Garage.icon(c,id);
        else if(id==1 || id==4 || id>=13) Orchard.icon(c,id);
        else Pond.icon(c,id);
    }
    private void badge(Canvas c,float cx,float cy,float factor,boolean sleepy) {
        c.save();
        c.translate(cx,cy);
        c.scale(factor,factor);
        oval(c,-23,11,23,21,0x18243653);
        box(c,-21,-13,21,17,15,YELLOW);
        circle(c,2,-5,16,YELLOW);
        if(sleepy) {
            for(int i=-1;i<=1;i+=2) line(c,i*8-3,-2,i*8+3,-2,2,INK);
            circle(c,0,4,2.6f,INK);
            circle(c,-4,-12,5,alpha(WHITE,100));
        } else smile(c,0,0,11);
        c.restore();
    }
    private void lock(Canvas c,float x,float y) {
        box(c,x-8,y-13,x+8,y+4,8,TEAL);
        box(c,x-5,y-10,x+5,y+6,6,WHITE);
        box(c,x-11,y-3,x+11,y+12,5,TEAL);
        circle(c,x,y+4,2.5f,WHITE);
        line(c,x,y+4,x,y+7,2.5f,WHITE);
    }
    private void home(Canvas c) {
        c.drawColor(CREAM);
        oval(c,-width*.6f,height-bottom*1.3f,width*.9f,height+bottom*2,0xffdaf1e3);
        oval(c,width*.32f,height-bottom*1.1f,width*1.6f,height+bottom*2,0xffbee8da);
        float left=slots[0].left, right=width-left, cy=top*.5f;
        badge(c,left+22,cy,.96f,false);
        text(c,"Pebble Play",left+119,cy,26,INK);
        circle(c,right-22,cy,22,pressed==GATE?0xffcfeadf:WHITE);
        lock(c,right-22,cy);

        for(int i=0;i<8;i++) {
            RectF r=slots[i];
            int id=ORDER[i+page*8];
            float x=r.centerX(),size=clamp(r.height()*.135f,13,19);
            float art=Math.min(r.width()*.75f,r.height()-size-12);
            float y=r.top+(r.height()-size-6)*.5f;
            float radius=Math.min(28,r.height()*.21f);
            c.save();
            if(pressed==id) c.scale(.94f,.94f,x,r.centerY());
            box(c,r.left,r.top+4,r.right,r.bottom+4,radius,0x1e243653);
            box(c,r.left,r.top,r.right,r.bottom,radius,SKY[id]);
            circle(c,r.left+r.width()*.15f,r.top+r.height()*.23f,3,alpha(WHITE,180));
            circle(c,r.right-r.width()*.14f,r.top+r.height()*.35f,5,alpha(WHITE,130));
            oval(c,x-art*.36f,y+art*.31f,x+art*.36f,y+art*.44f,0x13243653);
            c.save();
            c.translate(x,y);
            c.scale(art/100f,art/100f);
            icon(c,id);
            c.restore();
            text(c,TITLES[id],x,r.bottom-size*.94f-2,size,INK);
            c.restore();
        }
        float mid=width/2, bar=height-bottom*.47f;
        box(c,mid-95,bar-21,mid+95,bar+21,22,pressed==PAGE?INK:TEAL);
        for(int sign=-1;sign<=1;sign+=2) {
            float x=mid+sign*70;
            line(c,x-sign*4,bar-6,x+sign*2,bar,3.4f,WHITE);
            line(c,x-sign*4,bar+6,x+sign*2,bar,3.4f,WHITE);
        }
        text(c,page==0?"More toys":"First toys",mid,bar,17,WHITE);
    }
    private void rest(Canvas c) {
        c.drawColor(0xffd9e8f9);
        oval(c,-width*.6f,height*.7f,width*1.1f,height*1.5f,0xffbfdeee);
        oval(c,width*.25f,height*.75f,width*1.7f,height*1.5f,0xffb0d6e4);
        badge(c,width/2,height*.33f,Math.min(3.5f,height/140),true);
        text(c,"Time for a break",width/2,height*.59f,26,INK);
        float y=height*.79f;
        box(c,width/2-96,y-27,width/2+96,y+27,27,WHITE);
        lock(c,width/2-65,y);
        text(c,"Grown-ups",width/2+14,y,19,TEAL);
    }
    private void controls(Canvas c) {
        float y=top/2;
        box(c,0,0,width,top,0,CREAM);
        circle(c,34,y,22,pressed==HOME?INK:TEAL);
        box(c,25,y-3,43,y+10,3,WHITE);
        poly(c,WHITE,21,y-1,34,y-13,47,y-1);
        box(c,31,y+2,37,y+11,2,TEAL);
        text(c,TITLES[scene.id],width/2,y,21,INK);
        float x=width-34;
        circle(c,x,y,22,pressed==AGAIN?INK:TEAL);
        pen.setStrokeWidth(3.5f);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setColor(WHITE);
        c.drawArc(x-10,y-9,x+10,y+11,scene==sketch?-100:-140,scene==sketch?156:280,false,pen);
        poly(c,WHITE,x-13,y-8,x-3,y-15,x-3,y-2);
        if(scene==sketch) line(c,x-6,y-8,x,y-8,3.5f,WHITE);
    }
    @Override protected void onDraw(Canvas c) {
        long now=SystemClock.uptimeMillis();
        float dt=frame==0?0:Math.min(.04f,(now-frame)*.001f);
        frame=now;
        c.save();
        c.scale(unit,unit);
        if(resting) rest(c);
        else if(scene==null) home(c);
        else {
            controls(c);
            c.translate(0,top);
            c.scale(scale,scale);
            c.clipRect(0,0,scene.w,scene.h);
            if(running) scene.t+=dt;
            scene.draw(c,running?dt:0f);
            boolean animating=false;
            for(int i=0;i<life.length;i++) if(life[i]>0) {
                animating=true;
                life[i]=Math.max(0,life[i]-dt*1.65f);
                px[i]+=vx[i]*dt; py[i]+=vy[i]*dt; vy[i]+=310*dt;
                circle(c,px[i],py[i],life[i]*5,alpha(hue[i],(int)(220*life[i])));
            }
            if(running && (scene!=sketch || animating)) postInvalidateOnAnimation();
        }
        c.restore();
    }
    @Override public void pop(float x,float y,int color) {
        for(int i=0;i<10;i++) {
            int p=particle++%life.length;
            px[p]=x; py[p]=y; life[p]=1;
            vx[p]=(float)Math.cos(i*.628)*110; vy[p]=(float)Math.sin(i*.628)*110-68;
            hue[p]=i%3==0?WHITE:color;
        }
    }
    @Override public void note(int key) { owner.sounds.play(scene instanceof Studio?((Studio)scene).bank:0,key); }
    @Override public void say(String key) { owner.sounds.word(owner.language,key); }

    private int hit(float x,float y) {
        if(resting) return Math.abs(x-width/2)<104 && Math.abs(y-height*.79f)<34?GATE:NONE;
        if(scene!=null) {
            if(y>=top) return TOY;
            return x<72?HOME:x>width-72?AGAIN:NONE;
        }
        if(y<top && x>width-slots[0].left-56) return GATE;
        if(y>=height-bottom && Math.abs(x-width/2)<126) return PAGE;
        for(int i=0;i<8;i++) if(slots[i].contains(x,y)) return ORDER[page*8+i];
        return NONE;
    }
    private void cancelGesture() {
        if(pressed==TOY && scene!=null) scene.touch(MotionEvent.ACTION_CANCEL,0,0,0,0);
        pressed=NONE;
        activeId=-1;
    }
    private void activate(int target) {
        if(target==GATE) owner.gate();
        else if(target==HOME) open(-1);
        else if(target==PAGE) page=1-page;
        else if(target==AGAIN && scene==sketch) sketch.undo();
        else if(target==AGAIN && scene!=null) open(scene.id);
        else if(target>=0 && target<16) open(target);
    }
    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        int action=event.getActionMasked(), index=event.getActionIndex();
        if(action==MotionEvent.ACTION_CANCEL) { cancelGesture(); invalidate(); return true; }
        int tool=event.getToolType(index);
        if(action==MotionEvent.ACTION_POINTER_DOWN) {
            if(tool!=MotionEvent.TOOL_TYPE_STYLUS && tool!=MotionEvent.TOOL_TYPE_ERASER) return true;
            cancelGesture();
            action=MotionEvent.ACTION_DOWN;
        } else if(action==MotionEvent.ACTION_POINTER_UP) {
            if(event.getPointerId(index)!=activeId) return true;
            action=MotionEvent.ACTION_UP;
        } else if(action!=MotionEvent.ACTION_DOWN) {
            index=event.findPointerIndex(activeId);
            if(index<0) return true;
            tool=event.getToolType(index);
        }
        float x=event.getX(index)/unit,y=event.getY(index)/unit;
        if(action==MotionEvent.ACTION_DOWN) {
            downX=x; downY=y;
            activeId=event.getPointerId(index);
            pressed=hit(x,y);
        }
        if(pressed==TOY && scene!=null) {
            if(action==MotionEvent.ACTION_MOVE && scene==sketch) {
                for(int i=0;i<event.getHistorySize();i++)
                    scene.touch(action,event.getHistoricalX(index,i)/unit/scale,
                        (event.getHistoricalY(index,i)/unit-top)/scale,event.getHistoricalPressure(index,i),tool);
            }
            scene.touch(action,x/scale,(y-top)/scale,event.getPressure(index),tool);
        } else if(action==MotionEvent.ACTION_UP) {
            if(!resting && scene==null && Math.abs(x-downX)>width*.24f && Math.abs(y-downY)<width*.26f)
                activate(PAGE);
            else if(pressed==hit(x,y)) activate(pressed);
        }
        if(action==MotionEvent.ACTION_UP) {
            activeId=-1;
            pressed=NONE;
            performClick();
        }
        invalidate();
        return true;
    }
}
