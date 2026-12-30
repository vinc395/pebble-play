package org.pebbleplay;

/** A session has a fixed end time. Closing the app never grants another session. */
final class PlayTime {
    static long deadline(long now, int minutes) {
        return minutes==0 ? 0 : now + minutes*60_000L;
    }
    static boolean expired(long end, long now) {
        return end>0 && now>=end;
    }
    static long remaining(long end, long now) {
        return end==0 ? Long.MAX_VALUE : Math.max(0,end-now);
    }
    static float stroke(float pressure,boolean pen) {
        if (!pen) return 10f;
        return 2.8f+15f*Math.max(0,Math.min(pressure,1));
    }
    private PlayTime() {}
}
