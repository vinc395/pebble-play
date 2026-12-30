package org.pebbleplay;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.test.ActivityInstrumentationTestCase2;
import android.view.InputDevice;
import android.view.MotionEvent;
import static android.view.MotionEvent.*;

@SuppressWarnings("deprecation")
public final class InputTest extends ActivityInstrumentationTestCase2<MainActivity> {
    public InputTest() { super(MainActivity.class); }

    private long start;
    private void send(Playground view, int action, int tool, float x, float y, float pressure) {
        PointerCoords pt=new PointerCoords();
        pt.x=view.getWidth()*x;
        pt.y=view.getHeight()*y;
        pt.pressure=pressure;
        PointerProperties prop=new PointerProperties();
        prop.id=0; prop.toolType=tool;
        long now=SystemClock.uptimeMillis();
        if(action==ACTION_DOWN) start=now;
        MotionEvent event=MotionEvent.obtain(start,now,action,1,new PointerProperties[]{prop},
                new PointerCoords[]{pt},0,0,1,1,0,0,
                tool==TOOL_TYPE_FINGER?InputDevice.SOURCE_TOUCHSCREEN:InputDevice.SOURCE_STYLUS,0);
        assertTrue(view.dispatchTouchEvent(event));
        event.recycle();
    }
    private void stroke(Playground view,int tool,float y,float pressure) {
        send(view,ACTION_DOWN,tool,.2f,y,pressure);
        send(view,ACTION_MOVE,tool,.8f,y,pressure);
        send(view,ACTION_UP,tool,.8f,y,0);
    }
    private int thickness(Playground view,float y) {
        Bitmap b=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(b));
        int n=0;
        for(int i=(int)((y-.055f)*b.getHeight());i<(y+.055f)*b.getHeight();i++)
            if(b.getPixel(b.getWidth()/2,i)==Art.RED) n++;
        b.recycle();
        return n;
    }

    public void testPenPressureEraserUndoAndFinger() throws Throwable {
        Playground view=getActivity().playground;
        runTestOnUiThread(()->{
            assertTrue(view.getWidth()>0);
            view.open(12);
            Sketch pad=(Sketch)view.scene;
            stroke(view,TOOL_TYPE_STYLUS,.26f,.1f);
            stroke(view,TOOL_TYPE_STYLUS,.4f,.95f);
            stroke(view,TOOL_TYPE_FINGER,.54f,0);
            int small=thickness(view,.26f),large=thickness(view,.4f);
            assertTrue("Pen left no mark",small>0);
            assertTrue("Pressure should change width",large>small);
            assertTrue("Finger should draw",thickness(view,.54f)>0);
            stroke(view,TOOL_TYPE_ERASER,.4f,1);
            assertEquals(0,thickness(view,.4f));
            pad.undo();
            assertEquals(large,thickness(view,.4f));
            view.open(-1);
            view.open(12);
            assertEquals(3,pad.strokeCount());
            assertEquals(large,thickness(view,.4f));
            view.open(-1);
        });
    }

    public void testMusicAndMute() throws Throwable {
        MainActivity owner=getActivity();
        runTestOnUiThread(()->{
            int[] hits={0,-1};
            Studio s=new Studio(new Scene.Host(){
                public void pop(float x,float y,int c) {}
                public void note(int key) { hits[0]++; hits[1]=key; }
                public void say(String word) { fail("No narration expected"); }
            });
            s.w=640; s.h=360; s.resize();
            s.touch(ACTION_DOWN,55,140,1,TOOL_TYPE_FINGER);
            s.touch(ACTION_MOVE,57,140,1,TOOL_TYPE_FINGER);
            assertEquals(1,hits[0]);
            s.touch(ACTION_MOVE,610,140,1,TOOL_TYPE_FINGER);
            assertEquals(7,hits[1]);
            s.touch(ACTION_UP,610,140,0,TOOL_TYPE_FINGER);
            s.touch(ACTION_DOWN,378,50,.5f,TOOL_TYPE_STYLUS);
            assertEquals(1,s.bank);
            boolean previous=owner.sounds.enabled;
            owner.sounds.enabled=false;
            owner.sounds.play(1,7);
            owner.sounds.word(2,"blue");
            owner.sounds.enabled=previous;
        });
    }

    public void testEveryBundledVoiceResource() {
        MainActivity app=getActivity();
        assertEquals(3,Sounds.VOICES.length);
        for (int[] language : Sounds.VOICES) {
            assertEquals(17,language.length);
            for (int clip : language) {
                try (android.content.res.AssetFileDescriptor descriptor=app.getResources().openRawResourceFd(clip)) {
                    assertTrue("Missing speech samples",descriptor.getLength()>4096);
                } catch (java.io.IOException e) { fail(e.toString()); }
            }
        }
    }
}
