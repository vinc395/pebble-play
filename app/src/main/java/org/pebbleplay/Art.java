package org.pebbleplay;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** Shared, allocation-free drawing primitives. Used on the main thread only. */
final class Art {
    static final int INK=0xff243653, WHITE=0xffffffff, RED=0xffff626a, ORANGE=0xffff9947,
            YELLOW=0xffffcf4c, GREEN=0xff59c58d, BLUE=0xff4d9ff8, PURPLE=0xff9970ed,
            PINK=0xffff7fae, CREAM=0xfffff9ee, TEAL=0xff236d70;
    private static final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    static {
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeJoin(Paint.Join.ROUND);
        brush.setTypeface(Typeface.create("sans-serif-rounded",Typeface.BOLD));
        brush.setTextAlign(Paint.Align.CENTER);
    }

    static int alpha(int color,int a) { return (color & 0xffffff) | (a<<24); }
    static float clamp(float v,float min,float max) { return Math.max(min,Math.min(v,max)); }

    private static Paint fill(int color) {
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(color);
        return brush;
    }

    static void circle(Canvas c,float x,float y,float r,int color) {
        c.drawCircle(x,y,r,fill(color));
    }
    static void oval(Canvas c,float l,float top,float r,float b,int color) {
        c.drawOval(l,top,r,b,fill(color));
    }
    static void box(Canvas c,float l,float top,float r,float b,float radius,int color) {
        c.drawRoundRect(l,top,r,b,radius,radius,fill(color));
    }
    static void line(Canvas c,float x,float y,float x2,float y2,float width,int color) {
        fill(color).setStrokeWidth(width);
        c.drawLine(x,y,x2,y2,brush);
    }
    static void poly(Canvas c,int color,float... points) {
        path.rewind();
        path.moveTo(points[0],points[1]);
        for (int i=2;i<points.length;i+=2) path.lineTo(points[i],points[i+1]);
        path.close();
        c.drawPath(path,fill(color));
    }
    static void text(Canvas c,String s,float x,float y,float size,int color) {
        fill(color).setTextSize(size);
        c.drawText(s,x,y-(brush.ascent()+brush.descent())*.5f,brush);
    }
    static void smile(Canvas c,float x,float y,float u) {
        for(int d=-1;d<=1;d+=2) {
            float a=x+u*.71f*d;
            oval(c,a-.14f*u,y-.25f*u,a+.14f*u,y+.12f*u,INK);
            circle(c,a-.038f*u,y-.145f*u,.045f*u,WHITE);
            oval(c,x+u*d-.21f*u,y+.14f*u,x+u*d+.21f*u,y+.36f*u,0x90ff837d);
        }
        fill(INK).setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(u*.13f);
        c.drawArc(x-u*.34f,y-.19f*u,x+u*.34f,y+.44f*u,25,130,false,brush);
    }

    private Art() {}
}
