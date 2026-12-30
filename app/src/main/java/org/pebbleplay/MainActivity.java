package org.pebbleplay;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.Random;

public final class MainActivity extends Activity {
    private static final int[] LIMITS = {0, 5, 10, 15, 20, 30};
    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable alarm = this::checkTime;
    private SharedPreferences prefs;
    private long end;
    int language;
    Sounds sounds;
    Playground playground;
    AlertDialog dialog;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("play", MODE_PRIVATE);
        language=prefs.getInt("language",0);
        sounds = new Sounds(this,prefs.getBoolean("sound",true),language);
        end=prefs.getLong("end",0);
        playground=new Playground(this);
        FrameLayout frame = new FrameLayout(this);
        if (Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v,wi)->{
                android.graphics.Insets in=wi.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(in.left,in.top,in.right,in.bottom);
                return wi;
            });
        }
        frame.setBackgroundColor(Art.INK);
        frame.addView(playground);
        setContentView(frame);
        if (Build.VERSION.SDK_INT>=33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::goBack);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        checkTime();
        playground.running(true);
    }
    @Override protected void onPause() {
        clock.removeCallbacks(alarm);
        playground.running(false);
        sounds.quiet();
        if(dialog!=null) dialog.dismiss();
        super.onPause();
    }
    @Override protected void onDestroy() {
        sounds.close();
        super.onDestroy();
    }
    @Override public void onBackPressed() { goBack(); }
    private void goBack() {
        if (playground.scene!=null && !playground.resting) playground.open(-1);
        else finish();
    }

    void checkTime() {
        clock.removeCallbacks(alarm);
        long now=System.currentTimeMillis();
        playground.resting=PlayTime.expired(end,now);
        if (playground.resting) {
            sounds.quiet();
            playground.open(-1);
        } else if(end>0) {
            clock.postDelayed(alarm,Math.min(1000,PlayTime.remaining(end,now)));
        }
        playground.invalidate();
    }

    private int dp(float n) { return Math.round(n*getResources().getDisplayMetrics().density); }

    void gate() {
        if(dialog!=null && dialog.isShowing()) return;
        Random rng=new Random();
        int a=13+rng.nextInt(37), b=12+rng.nextInt(25);
        EditText answer = new EditText(this);
        answer.setInputType(InputType.TYPE_CLASS_NUMBER);
        answer.setHint(a+" + "+b+" = ?");
        answer.setGravity(Gravity.CENTER);
        answer.setTextSize(24);
        answer.setImeOptions(EditorInfo.IME_ACTION_DONE);
        if (Build.VERSION.SDK_INT >= 26) answer.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        FrameLayout area=new FrameLayout(this);
        area.setPadding(dp(26),0,dp(26),0);
        area.addView(answer);
        dialog=new AlertDialog.Builder(this).setTitle("Grown-ups only").setView(area)
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Continue",(d,which)->{
                    if(Integer.toString(a+b).contentEquals(answer.getText())) settings();
                    else Toast.makeText(this,"Please try again",Toast.LENGTH_SHORT).show();
                }).show();
        answer.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_DONE) return false;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
    }

    private TextView label(LinearLayout pane,String text,int sp) {
        TextView field = new TextView(this);
        field.setText(text);
        field.setTextSize(sp);
        field.setTextColor(Art.INK);
        field.setPadding(0,dp(8),0,dp(6));
        pane.addView(field);
        return field;
    }
    private Spinner choices(LinearLayout pane, String[] labels,int selection) {
        Spinner options=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        options.setAdapter(adapter);
        options.setSelection(selection);
        pane.addView(options,-1,dp(50));
        return options;
    }
    private void settings() {
        ScrollView scroll=new ScrollView(this);
        LinearLayout pane=new LinearLayout(this);
        pane.setOrientation(LinearLayout.VERTICAL);
        pane.setPadding(dp(22),dp(6),dp(22),dp(12));
        scroll.addView(pane);
        Switch sound=new Switch(this);
        sound.setText(R.string.sound_toggle);
        sound.setTextSize(17);
        sound.setTextColor(Art.INK);
        sound.setChecked(sounds.enabled);
        pane.addView(sound,-1,dp(50));
        label(pane,"Spoken language",16);
        Spinner voice=choices(pane,new String[]{"English","Mandarin  ·  普通話","Cantonese  ·  廣東話"},language);
        label(pane,"Colours and numbers use synthetic voices included in the app. No downloads or internet needed.",14);
        label(pane,"Session length",16);
        int selected=prefs.getInt("limit",0);
        Spinner limit=choices(pane,new String[]{"No limit","5 minutes","10 minutes","15 minutes","20 minutes","30 minutes"},selected);
        label(pane,"The session starts when you press Start play. Time continues while the app is closed. A grown-up can start a new session here.",14);
        label(pane,"Drawing stays in memory until you close the app. No account, ads or tracking.",14);
        dialog=new AlertDialog.Builder(this).setTitle("Grown-ups").setView(scroll)
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Start play",(d,which)->{
                    sounds.quiet();
                    sounds.enabled=sound.isChecked();
                    language=voice.getSelectedItemPosition();
                    int option=limit.getSelectedItemPosition();
                    end=PlayTime.deadline(System.currentTimeMillis(),LIMITS[option]);
                    prefs.edit().putInt("language",language).putInt("limit",option)
                            .putBoolean("sound",sounds.enabled).putLong("end",end).apply();
                    checkTime();
                    playground.open(-1);
                    sounds.word(language,"1");
                }).show();
    }
}
