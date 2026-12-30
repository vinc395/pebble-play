package org.pebbleplay;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.SparseBooleanArray;

/** Short, local PCM samples. There is no TTS service or remote fallback. */
final class Sounds {
    static final String[] WORDS={"red","orange","yellow","green","blue","purple","pink",
            "1","2","3","4","5","6","7","8","9","10"};
    static final int[][] VOICES={
        {R.raw.say_en_0, R.raw.say_en_1, R.raw.say_en_2, R.raw.say_en_3,
         R.raw.say_en_4, R.raw.say_en_5, R.raw.say_en_6, R.raw.say_en_7,
         R.raw.say_en_8, R.raw.say_en_9, R.raw.say_en_10, R.raw.say_en_11,
         R.raw.say_en_12, R.raw.say_en_13, R.raw.say_en_14, R.raw.say_en_15,
         R.raw.say_en_16},
        {R.raw.say_cmn_0, R.raw.say_cmn_1, R.raw.say_cmn_2, R.raw.say_cmn_3,
         R.raw.say_cmn_4, R.raw.say_cmn_5, R.raw.say_cmn_6, R.raw.say_cmn_7,
         R.raw.say_cmn_8, R.raw.say_cmn_9, R.raw.say_cmn_10, R.raw.say_cmn_11,
         R.raw.say_cmn_12, R.raw.say_cmn_13, R.raw.say_cmn_14, R.raw.say_cmn_15,
         R.raw.say_cmn_16},
        {R.raw.say_yue_0, R.raw.say_yue_1, R.raw.say_yue_2, R.raw.say_yue_3,
         R.raw.say_yue_4, R.raw.say_yue_5, R.raw.say_yue_6, R.raw.say_yue_7,
         R.raw.say_yue_8, R.raw.say_yue_9, R.raw.say_yue_10, R.raw.say_yue_11,
         R.raw.say_yue_12, R.raw.say_yue_13, R.raw.say_yue_14, R.raw.say_yue_15,
         R.raw.say_yue_16}
    };
    static final int[][] KEYS={
        {R.raw.key_0_0, R.raw.key_0_1, R.raw.key_0_2, R.raw.key_0_3,
         R.raw.key_0_4, R.raw.key_0_5, R.raw.key_0_6, R.raw.key_0_7},
        {R.raw.key_1_0, R.raw.key_1_1, R.raw.key_1_2, R.raw.key_1_3,
         R.raw.key_1_4, R.raw.key_1_5, R.raw.key_1_6, R.raw.key_1_7}
    };
    private final SoundPool pool = new SoundPool.Builder().setMaxStreams(6)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
    private final SparseBooleanArray ready = new SparseBooleanArray();
    private final int[][] voice = new int[3][WORDS.length], tone = new int[2][8];
    private int spoken, waiting;
    boolean enabled;

    Sounds(Context context, boolean enabled, int firstLanguage) {
        this.enabled=enabled;
        pool.setOnLoadCompleteListener((p, sample, status) -> {
            if (status==0) {
                ready.put(sample,true);
                if (waiting==sample) speak(sample);
            }
        });
        for(int n=0;n<3;n++) {
            int l=(firstLanguage+n)%3;
            for(int i=0;i<WORDS.length;i++) voice[l][i]=pool.load(context,VOICES[l][i],1);
        }
        for(int bank=0;bank<2;bank++) for(int i=0;i<8;i++) tone[bank][i]=pool.load(context,KEYS[bank][i],1);
    }
    void play(int bank,int key) {
        if (enabled) pool.play(tone[bank][Math.max(0,Math.min(7,key))],.4f,.4f,1,0,1);
    }
    void word(int language,String key) {
        for(int i=0;i<WORDS.length;i++) if(WORDS[i].equals(key)) {
            speak(voice[language][i]);
            return;
        }
    }
    private void speak(int sample) {
        if (!enabled) return;
        if (!ready.get(sample)) { waiting=sample; return; }
        waiting=0;
        if (spoken!=0) pool.stop(spoken);
        spoken=pool.play(sample,.92f,.92f,2,0,1);
    }
    void quiet() {
        waiting=0;
        pool.autoPause();
    }
    void close() {
        pool.setOnLoadCompleteListener(null);
        pool.release();
    }
}
