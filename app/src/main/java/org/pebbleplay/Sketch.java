package org.pebbleplay;

import android.graphics.*;
import android.view.MotionEvent;
import java.util.ArrayDeque;
import static org.pebbleplay.Art.*;

/** In-memory paint surface. Normalised paths retain edits through window changes. */
final class Sketch extends Scene {
    private static final int[] SWATCHES={RED,ORANGE,YELLOW,GREEN,BLUE,PURPLE};
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final PorterDuffXfermode CLEAR=new PorterDuffXfermode(PorterDuff.Mode.CLEAR);
    private final ArrayDeque<Stroke> history=new ArrayDeque<>();
    private Stroke active;
    private int color,points;
    private Bitmap paper,base;
    private Canvas ink;
    private final RectF area=new RectF();
    private float toolW,toolH;
    private int columns;
    boolean outline;

    static final class Stroke {
        final int color;
        float[] samples=new float[96];
        int count;
        Stroke(int color) { this.color=color; }
        void add(float x,float y,float width) {
            if (count+3>samples.length) samples=java.util.Arrays.copyOf(samples,samples.length*2);
            samples[count++]=x;
            samples[count++]=y;
            samples[count++]=width;
        }
    }

    Sketch(Host host) {
        super(host,12);
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setStrokeCap(Paint.Cap.ROUND);
    }

    static void icon(Canvas c) {
        c.save();
        c.rotate(-26);
        for(int i=0;i<3;i++) {
            float x=(i-1)*22, y=i==1?-17:-6;
            int hue=SWATCHES[i*2];
            box(c,x-10,y,x+10,y+45,4,hue);
            poly(c,0xffffdcaa,x-10,y+1,x,y-23,x+10,y+1);
            poly(c,hue,x-5,y-11,x,y-23,x+5,y-11);
            line(c,x-5,y+6,x-5,y+34,3,0x70ffffff);
            line(c,x-8,y+37,x+8,y+37,3,0x44ffffff);
        }
        c.restore();
    }
    @Override void resize() {
        active=null;
        columns=w>540?8:4;
        toolW=(w-16)/columns;
        toolH=columns==4?54:65;
        area.set(8,9,w-8,h-toolH*(8/columns)-16);
        float scale=Math.min(3.2f,1800f/Math.max(area.width(),area.height()));
        paper=Bitmap.createBitmap(Math.round(area.width()*scale),Math.round(area.height()*scale),Bitmap.Config.ARGB_8888);
        ink=new Canvas(paper);
        if(base!=null) base=Bitmap.createScaledBitmap(base,paper.getWidth(),paper.getHeight(),true);
        replay();
    }

    private void render(Canvas c,Stroke s,int index) {
        float[] p=s.samples;
        float dx=c.getWidth(),dy=c.getHeight();
        float weight=p[index+2]*Math.min(dx,dy);
        brush.setXfermode(s.color==0?CLEAR:null);
        brush.setColor(s.color==0?WHITE:s.color);
        brush.setStrokeWidth(weight);
        if(index==0) c.drawCircle(p[0]*dx,p[1]*dy,weight/2,brush);
        else c.drawLine(p[index-3]*dx,p[index-2]*dy,p[index]*dx,p[index+1]*dy,brush);
        brush.setXfermode(null);
    }
    private void replay() {
        paper.eraseColor(Color.TRANSPARENT);
        if(base!=null) ink.drawBitmap(base,0,0,null);
        for(Stroke s:history) for(int i=0;i<s.count;i+=3) render(ink,s,i);
    }
    void undo() {
        if (!history.isEmpty()) {
            active=null;
            points-=history.removeLast().count/3;
            replay();
        }
    }
    int strokeCount() { return history.size(); }
    private void trim() {
        // Flatten old strokes rather than growing memory across a long session.
        while(history.size()>80 || (points>20000 && history.size()>1)) {
            if(base==null) base=Bitmap.createBitmap(paper.getWidth(),paper.getHeight(),Bitmap.Config.ARGB_8888);
            Stroke old=history.removeFirst();
            Canvas layer=new Canvas(base);
            for(int i=0;i<old.count;i+=3) render(layer,old,i);
            points-=old.count/3;
        }
    }
    @Override void touch(int action,float x,float y,float pressure,int tool) {
        if (action==MotionEvent.ACTION_CANCEL || action==MotionEvent.ACTION_UP) { active=null; return; }
        if (action==MotionEvent.ACTION_DOWN) {
            if (y>=area.bottom) {
                int choice=(int)clamp((x-8)/toolW,0,columns-1)+
                        columns*(int)clamp((y-area.bottom-6)/toolH,0,8/columns-1);
                if(choice==7) outline=!outline;
                else {
                    color=choice;
                    if(color<6) host.say(Sounds.WORDS[color]);
                }
                active=null;
                return;
            }
            active=new Stroke(tool==MotionEvent.TOOL_TYPE_ERASER || color==6 ? 0:SWATCHES[color]);
            history.add(active);
        }
        if(active==null) return;
        float u=clamp((x-area.left)/area.width(),0,1);
        float v=clamp((y-area.top)/area.height(),0,1);
        if(active.count>=12000) {
            Stroke prev=active;
            active=new Stroke(prev.color);
            active.add(prev.samples[prev.count-3],prev.samples[prev.count-2],prev.samples[prev.count-1]);
            points++;
            history.add(active);
        }
        float width=active.color==0?32:PlayTime.stroke(pressure,tool==MotionEvent.TOOL_TYPE_STYLUS);
        active.add(u,v,width/Math.min(area.width(),area.height()));
        points++;
        render(ink,active,active.count-3);
        trim();
    }
    private void flower(Canvas c,float x,float y,float size,boolean mini) {
        Paint p=brush;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(size*.056f);
        p.setColor(INK);
        c.save();
        c.translate(x,y);
        if(!mini) {
            c.drawLine(0,0,0,size*1.39f,p);
            c.drawOval(-.56f*size,1.0f*size,0,1.28f*size,p);
            c.drawOval(0,.88f*size,.54f*size,1.13f*size,p);
        }
        for(int i=0;i<6;i++) {
            c.drawCircle(0,-size*.61f,size*.30f,p);
            c.rotate(60);
        }
        c.drawCircle(0,0,size*.31f,p);
        if(!mini) smile(c,0,0,size*.17f);
        c.restore();
        p.setStyle(Paint.Style.FILL);
    }
    @Override void draw(Canvas c,float dt) {
        c.drawColor(0xffffecd1);
        box(c,area.left,area.top,area.right,area.bottom,16,WHITE);
        c.drawBitmap(paper,null,area,brush);
        if(outline) flower(c,area.centerX(),area.centerY()-area.height()*.09f,
                Math.min(area.width()*.45f,area.height()*.38f),false);
        for(int i=0;i<8;i++) {
            float x=8+(i%columns+.5f)*toolW;
            float y=area.bottom+6+(i/columns+.5f)*toolH;
            float r=Math.min(23,toolW*.37f);
            boolean chosen=i==color || (i==7 && outline);
            circle(c,x,y,r+2,chosen?INK:WHITE);
            circle(c,x,y,r-1,WHITE);
            if(i<6) {
                circle(c,x,y,r-4,SWATCHES[i]);
                circle(c,x-r*.27f,y-r*.29f,r*.18f,0x70ffffff);
            } else if(i==6) {
                c.save();c.rotate(-35,x,y);
                box(c,x-14,y-9,x+14,y+9,5,INK);
                box(c,x-12,y-7,x+12,y+7,3,PINK);
                box(c,x+1,y-7,x+12,y+7,2,0xffbee6ff);
                c.restore();
            } else flower(c,x,y,18,true);
        }
    }
}
