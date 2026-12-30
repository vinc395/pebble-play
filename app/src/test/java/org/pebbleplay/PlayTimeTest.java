package org.pebbleplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class PlayTimeTest {
    @Test public void unlimitedNeverExpires() {
        long end=PlayTime.deadline(10000,0);
        assertEquals(0,end);
        assertEquals(Long.MAX_VALUE,PlayTime.remaining(end,20000));
        assertFalse(PlayTime.expired(end,Long.MAX_VALUE));
    }
    @Test public void timeExpiresAtBoundaryAndStaysExpired() {
        long end=PlayTime.deadline(30000,5);
        assertEquals(330000,end);
        assertFalse(PlayTime.expired(end,end-1));
        assertTrue(PlayTime.expired(end,end));
        assertTrue(PlayTime.expired(end,end+80000));
        assertEquals(1,PlayTime.remaining(end,end-1));
        assertEquals(0,PlayTime.remaining(end,end+80000));
    }
    @Test public void fingerDoesNotDependOnPressure() {
        assertEquals(PlayTime.stroke(0,false),PlayTime.stroke(1.3f,false),0f);
    }
    @Test public void stylusPressureClampsToUsableRange() {
        assertTrue(PlayTime.stroke(0,true)>0);
        assertTrue(PlayTime.stroke(.2f,true)<PlayTime.stroke(.8f,true));
        assertEquals(PlayTime.stroke(0,true),PlayTime.stroke(-1,true),0);
        assertEquals(PlayTime.stroke(1,true),PlayTime.stroke(1.8f,true),0);
    }
}
