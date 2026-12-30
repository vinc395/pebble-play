package org.pebbleplay;

import android.graphics.Canvas;

/** All scenes render in their own frame, with 360 units on the shorter axis. */
abstract class Scene {
    interface Host {
        void pop(float x, float y, int color);
        void note(int key);
        void say(String key);
    }

    final Host host;
    final int id;
    float w, h, t;

    Scene(Host host, int id) { this.host = host; this.id = id; }

    void resize() {}
    abstract void draw(Canvas c, float dt);
    abstract void touch(int action, float x, float y, float pressure, int tool);
}
