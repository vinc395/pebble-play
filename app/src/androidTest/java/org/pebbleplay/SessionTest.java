package org.pebbleplay;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

@SuppressWarnings("deprecation")
public final class SessionTest extends ActivityInstrumentationTestCase2<MainActivity> {
    public SessionTest() { super(MainActivity.class); }

    private static EditText findEntry(View v) {
        if(v instanceof EditText) return (EditText)v;
        if(v instanceof ViewGroup) {
            ViewGroup parent=(ViewGroup)v;
            for(int i=0;i<parent.getChildCount();i++) {
                EditText field=findEntry(parent.getChildAt(i));
                if(field!=null) return field;
            }
        }
        return null;
    }

    public void testExpiredRelaunchAndParentGate() throws Throwable {
        Context context=getInstrumentation().getTargetContext();
        SharedPreferences prefs=context.getSharedPreferences("play",Context.MODE_PRIVATE);
        long previous=prefs.getLong("end",0);
        boolean hadEnd=prefs.contains("end");
        try {
            assertTrue(prefs.edit().putLong("end",System.currentTimeMillis()-1000).commit());
            MainActivity app=getActivity();
            runTestOnUiThread(()->{
                assertTrue(app.playground.resting);
                assertNull(app.playground.scene);
                app.gate();
                AlertDialog dialog=app.dialog;
                EditText entry=findEntry(dialog.getWindow().getDecorView());
                assertNotNull(entry);
                entry.setText("0");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            getInstrumentation().waitForIdleSync();
            runTestOnUiThread(()->{
                assertTrue(app.playground.resting);
                assertFalse(app.dialog.isShowing());
                app.gate();
                AlertDialog dialog=app.dialog;
                EditText entry=findEntry(dialog.getWindow().getDecorView());
                String[] numbers=entry.getHint().toString().split(" ");
                entry.setText(Integer.toString(Integer.parseInt(numbers[0])+Integer.parseInt(numbers[2])));
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            getInstrumentation().waitForIdleSync();
            runTestOnUiThread(()->{
                AlertDialog settings=app.dialog;
                assertTrue(settings.isShowing());
                assertEquals("Start play",settings.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
                settings.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            getInstrumentation().waitForIdleSync();
            runTestOnUiThread(()->assertFalse(app.playground.resting));
        } finally {
            SharedPreferences.Editor e=prefs.edit();
            if(hadEnd) e.putLong("end",previous); else e.remove("end");
            assertTrue(e.commit());
        }
    }
}
