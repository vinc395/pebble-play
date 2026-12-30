package org.pebbleplay;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.MotionEvent;

import static org.pebbleplay.Art.*;

/** Small outdoor toys. All coordinates are in the play area below the controls. */
final class Pond extends Scene {
    private static final int[] HUES = {RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE, PINK};
    private static final String[] NAMES = {"red", "orange", "yellow", "green", "blue", "purple", "pink"};
    private static final int[] DINO = {0xff51cd9d, 0xff9482ef, 0xfff78d69};
    private static final int[] FILM = {0xffc8fffd, 0xffffd9f1, 0xfff9ffbf, 0xffd9dbff};
    private static final int WAVE = 65, SEGMENTS = 8;
    private final Paint sky = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint water = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[] level = new float[WAVE], velocity = new float[WAVE];
    private final float[] x = new float[32], y = new float[32], vx = new float[32],
            vy = new float[32], size = new float[32], age = new float[32];
    private final int[] state = new int[32];
    private float scale, targetX, targetY, lastX, lastY, ripple = 3, rippleX, rippleY;
    private int count, grabbed = -1, next;
    private boolean feeding, tracking;
    private float lastBite;
    private int lanes;

    Pond(Host host, int id) {
        super(host, id);
    }

    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    private static float dist(float dx, float dy) { return (float) Math.sqrt(dx * dx + dy * dy); }

    private static void at(Canvas c, float x, float y, float s) {
        c.save();
        c.translate(x, y);
        c.scale(s, s);
    }

    @Override void resize() {
        if (w <= 0 || h <= 0) return;
        grabbed = -1;
        feeding = tracking = false;
        ripple = 3;
        scale = Math.min(w, h) / 360;
        int top = 0xffa7e4ff, bottom = 0xfffff8d6;
        if (id == 3) { top = 0xffa6eeda; bottom = 0xff60cae3; }
        if (id == 7) { top = 0xffd7f5aa; bottom = 0xff98e2a4; }
        if (id == 10) { top = 0xffffd9b4; bottom = 0xfffff5c9; }
        sky.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        water.setShader(new LinearGradient(0, h * .19f, 0, h, 0xff61e2ed, 0xff4289d7, Shader.TileMode.CLAMP));
        if (id == 0) {
            int cols = Math.min(5, Math.max(3, Math.round(w / (138 * scale))));
            int rows = Math.min(5, Math.max(2, Math.round(h / (166 * scale))));
            count = cols * rows;
            scale = Math.min(w / cols / 114, h / rows / 147);
            for (int i = 0; i < count; i++) {
                x[i] = (i % cols + .5f) * w / cols;
                y[i] = (i / cols + .44f + .065f * (i % 2)) * h / rows;
                state[i] = (i * 3) % HUES.length;
                age[i] = 1;
            }
        } else if (id == 3) {
            int rows = Math.min(5, Math.max(3, Math.round(h / (150 * scale))));
            lanes = w > 500 * scale ? 2 : 1;
            count = rows * lanes;
            scale = Math.min(1.45f * scale, h / rows / 112);
            for (int i = 0; i < count; i++) {
                float lane = w / lanes;
                x[i] = (i % lanes + (i / lanes % 2 == 0 ? .32f : .68f)) * lane;
                y[i] = vy[i] = (i / lanes + .5f) * h / rows;
                vx[i] = (i / lanes % 2 == 0 ? 1 : -1) * (24 + 4 * i) * scale;
                age[i] = 2;
            }
        } else if (id == 7) {
            for (int i = 0; i < 2 * SEGMENTS; i++) {
                boolean left = i < SEGMENTS;
                x[i] = w * (left ? .54f : .46f) + (left ? -1 : 1) * (i % SEGMENTS) * 20 * scale;
                y[i] = h * (left ? .31f : .69f) + 12 * scale * sin(i);
            }
        } else if (id == 9) {
            count = 32;
            next = 10;
            for (int i = 0; i < count; i++) {
                size[i] = 0;
                if (i < next) bubbleAt(i, (.09f + .82f * ((i * 7) % 10) / 9) * w,
                        (.15f + .74f * i / 10) * h, 0);
            }
        } else if (id == 10) {
            count = 3;
            boolean wide = w >= h;
            scale = Math.min(Math.max(w, h) / 355, Math.min(w, h) / 182);
            for (int i = 0; i < count; i++) {
                x[i] = wide ? w * (i + .5f) / count : w * (i == 1 ? .64f : .36f);
                y[i] = wide ? h * (i == 1 ? .44f : .59f) : h * (i + .52f) / count;
                age[i] = 2;
            }
        }
    }

    @Override void draw(Canvas c, float dt) {
        c.drawRect(0, 0, w, h, sky);
        switch (id) {
            case 0: balloons(c, dt); break;
            case 3: ducks(c, dt); break;
            case 7: garden(c, dt); break;
            case 9: ocean(c, dt); break;
            case 10: hatchery(c, dt); break;
        }
    }

    static void icon(Canvas c, int id) {
        switch (id) {
            case 0:
                at(c, -23, -7, .59f); c.rotate(-23); balloon(c, BLUE); c.restore();
                at(c, 23, -6, .59f); c.rotate(23); balloon(c, YELLOW); c.restore();
                at(c, 0, -19, .74f); balloon(c, RED); c.restore();
                break;
            case 3:
                oval(c, -45, 20, 45, 39, 0xff74dfee);
                duck(c, YELLOW, 0);
                break;
            case 7:
                for (int i = 4; i >= 0; i--) {
                    at(c, 22 - i * 15, i == 0 ? -8 : 11 + 5 * sin(i * 2), .94f - i * .06f);
                    segment(c, i, false);
                    c.restore();
                }
                break;
            case 9:
                at(c, -10, 6, .92f); bubble(c, 0, true); c.restore();
                at(c, 24, -26, .53f); bubble(c, 1, false); c.restore();
                at(c, 32, 15, .36f); bubble(c, 2, false); c.restore();
                break;
            case 10:
                at(c, 0, 8, .89f); hatch(c, DINO[0], 3, 1); c.restore();
                break;
        }
    }

    private void clouds(Canvas c) {
        for (int i = 0; i < 5; i++) {
            at(c, w * ((i * .39f + t * .011f) % 1.4f - .2f), h * (.1f + (i * 3 % 5) * .15f), i % 2 == 0 ? 1.2f : .8f);
            box(c, -49, -4, 49, 16, 10, WHITE);
            circle(c, -22, -3, 16, WHITE);
            circle(c, 2, -9, 24, WHITE);
            circle(c, 27, -2, 13, WHITE);
            c.restore();
        }
    }

    private static void balloon(Canvas c, int hue) {
        line(c, 0, 37, -3, 53, 2, 0xff6384a5);
        line(c, -3, 53, 2, 65, 2, 0xff6384a5);
        line(c, 2, 65, 0, 74, 2, 0xff6384a5);
        poly(c, hue, 0, 31, 7, 45, -7, 45);
        oval(c, -34, -40, 34, 38, hue);
        oval(c, -32, -40, 32, 31, 0x22ffffff);
        line(c, -21, -16, -16, -23, 6, 0xcaffffff);
        circle(c, -9, -27, 2.5f, WHITE);
        smile(c, 0, 5, 19);
    }

    private float bx(int i) { return x[i] + 10 * scale * sin(t * 1.27f + i * 2); }
    private float by(int i) { return y[i] + 12 * scale * cos(t * 1.49f + i * 3); }

    private void balloons(Canvas c, float dt) {
        clouds(c);
        oval(c, -w * .34f, h * .88f, w * .8f, h * 1.34f, 0xff94e6bb);
        oval(c, w * .24f, h * .92f, w * 1.4f, h * 1.3f, 0xff78cfac);
        for (int i = 0; i < count; i++) {
            age[i] += dt;
            if (age[i] <= 0) continue;
            float f = clamp(age[i] * 2, 0, 1);
            at(c, bx(i), by(i), scale * (f + .24f * sin(f * 3.14159f)));
            c.rotate(7 * sin(t * 1.43f + i));
            balloon(c, HUES[state[i]]);
            c.restore();
        }
    }

    private static void duck(Canvas c, int hue, float wing) {
        poly(c, hue, -40, -6, -33, 17, -13, 4);
        circle(c, -36, -3, 4, hue);
        oval(c, -36, -9, 33, 30, hue);
        line(c, 11, -28, 4, -36, 6, hue);
        line(c, 11, -28, 13, -39, 5, hue);
        circle(c, 11, -13, 22, hue);
        oval(c, 23, -12, 43, -1, 0xffff8349);
        oval(c, 23, -13, 43, -6, ORANGE);
        circle(c, 17, -17, 4, INK);
        circle(c, 18, -18, 1.4f, WHITE);
        oval(c, 0, -11, 11, -4, 0xffff9380);
        c.save();
        c.rotate(wing, 0, 10);
        oval(c, -29, 2, 4, 20, 0x27ae5412);
        oval(c, -29, 0, 4, 17, 0x84ffffff);
        c.restore();
    }

    private void ring(Canvas c, float px, float py, float radius, int color) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(3);
        pen.setColor(color);
        c.drawOval(px - radius, py - radius * .3f, px + radius, py + radius * .3f, pen);
    }

    private void ducks(Canvas c, float dt) {
        for (int i = 0; i < 18; i++) {
            float px = (i * 137) % w + 10 * sin(t + i);
            float py = (i * 67) % h;
            line(c, px, py, px + 31, py, 4, 0x66ffffff);
        }
        for (int i = 0; i < 4; i++) {
            at(c, i % 2 == 0 ? 8 : w - 8, h * (.09f + i * .26f), 1);
            oval(c, -36, -14, 36, 14, 0xff51bc96);
            flower(c, 0, -9, PINK);
            c.restore();
        }
        ripple += dt;
        if (ripple < 1) ring(c, rippleX, rippleY, 10 + 69 * ripple, alpha(WHITE, (int) (210 * (1 - ripple))));
        for (int i = 0; i < count; i++) {
            age[i] += dt;
            if (grabbed != i) {
                // Wide ponds have two ducks per row. Let children carry one
                // anywhere, then gently steer it back to its own lane.
                float left = w * (i % lanes) / lanes + 49 * scale;
                float right = w * (1 + i % lanes) / lanes - 49 * scale;
                x[i] += vx[i] * dt;
                if (x[i] <= left) vx[i] = Math.abs(vx[i]);
                if (x[i] >= right) vx[i] = -Math.abs(vx[i]);
                x[i] += (clamp(x[i], left, right) - x[i]) * dt * 3;
                y[i] += (vy[i] - y[i]) * dt * 2;
            }
        }
        for (int i = 0; i < count; i++) if (i != grabbed) swimmer(c, i);
        if (grabbed >= 0) swimmer(c, grabbed);
    }

    private void swimmer(Canvas c, int i) {
        float hop = grabbed == i ? 1 : sin(clamp(age[i] * 1.9f, 0, 1) * 3.14159f);
        at(c, x[i], y[i], scale);
        oval(c, -42, 19, 42, 34, 0x20207aa1);
        ring(c, 0, 26, 50 + 3 * sin(t * 4 + i), 0xabffffff);
        c.translate(0, 3 * sin(t * 3 + i) - 22 * hop);
        c.scale(vx[i] > 0 ? 1 : -1, 1);
        c.rotate(3 * sin(t * 4 + i) + 8 * hop);
        duck(c, i % 3 == 1 ? 0xfffff9e4 : YELLOW, 7 * sin(t * 5 + i) + hop * 34);
        c.restore();
    }

    private static void flower(Canvas c, float px, float py, int hue) {
        for (int k = 0; k < 5; k++)
            circle(c, px + 8 * sin(k * 1.257f), py - 8 * cos(k * 1.257f), 6, hue);
        circle(c, px, py, 6, YELLOW);
    }

    private static void segment(Canvas c, int i, boolean purple) {
        int hue = purple ? 0xffa786f8 : 0xff53c58b;
        if (i == 0) {
            for (int d = -1; d <= 1; d += 2) {
                line(c, d * 9, -15, d * 15, -32, 3, INK);
                circle(c, d * 15, -32, 5, purple ? PINK : ORANGE);
            }
            circle(c, 0, 0, 25, hue);
            circle(c, 0, -3, 23, 0x3affffff);
            smile(c, 0, 2, 17);
        } else {
            circle(c, -3, 13, 5, 0xff514c63);
            circle(c, 4, 13, 5, 0xff514c63);
            circle(c, 0, 0, 17, i % 2 == 0 ? hue : (purple ? 0xffdf99da : 0xffa3dc51));
            circle(c, -5, -7, 5, 0x7fffffff);
        }
    }

    private static void berry(Canvas c) {
        circle(c, 0, 4, 17, 0xffde4156);
        circle(c, 0, 1, 17, RED);
        line(c, 0, -11, 11, -20, 7, 0xff25976c);
        line(c, 0, -11, -12, -17, 7, 0xff319463);
        circle(c, -7, -5, 4, 0x9affffff);
        circle(c, -5, 8, 2, 0xffffce96);
        circle(c, 3, 4, 2, 0xffffce96);
        circle(c, 9, -2, 2, 0xffffce96);
    }

    private void garden(Canvas c, float dt) {
        for (int i = 0; i < 35; i++) {
            float px = w * ((i * .754878f + .08f) % 1);
            float py = h * ((i * .569840f + .13f) % 1);
            if (i % 4 == 0) flower(c, px, py, i % 8 == 0 ? 0xc2ffffff : 0xb6ffafb3);
            else {
                line(c, px, py, px + 4, py + 6, 3, 0x503ca87d);
                line(c, px + 4, py + 6, px + 9, py - 3, 3, 0x503ca87d);
            }
        }
        if (feeding) {
            at(c, targetX, targetY, scale * (1 + .1f * sin(6 * t)));
            berry(c);
            c.restore();
        }
        for (int k = 0; k < 2; k++) {
            int head = k * SEGMENTS;
            boolean following = feeding || tracking;
            float goalX = following ? targetX : w * (.5f + .31f * cos(t * .61f + k * 3.14f));
            float goalY = following ? targetY : h * (.34f + k * .32f + .19f * sin(t * .86f + k));
            if (tracking && !feeding) {
                goalX = clamp(targetX, 50 * scale, w - 50 * scale) + (k == 0 ? -26 : 26) * scale;
            }
            float dx = goalX - x[head], dy = goalY - y[head];
            float length = dist(dx, dy);
            if (feeding && length < 22 * scale) {
                feeding = false;
                lastBite = t;
                host.pop(targetX, targetY, RED);
                host.note(5 + k);
            }
            float step = Math.min(1, dt * scale * (following ? 298 : 77) / Math.max(1, length));
            x[head] += dx * step;
            y[head] += dy * step;

            // Each body bead trails its neighbour at a fixed distance. Keep a
            // tiny gap from the edge so that turning never loses the entire tail.
            for (int j = 1; j < SEGMENTS; j++) {
                int i = head + j;
                dx = x[i] - x[i - 1];
                dy = y[i] - y[i - 1];
                float span = dist(dx, dy);
                if (span < .01f) { dx = 1; span = 1; }
                float ratio = (22 - .6f * j) * scale / span;
                x[i] = clamp(x[i - 1] + dx * ratio, 12 * scale, w - 12 * scale);
                y[i] = clamp(y[i - 1] + dy * ratio, 12 * scale, h - 12 * scale);
            }
            for (int j = SEGMENTS - 1; j >= 0; j--) {
                int i = head + j;
                float s = scale * (1 - .041f * j), py = y[i] + s * 3 * sin(6 * t - j);
                at(c, x[i], py, s);
                oval(c, -17, 9, 17, 24, 0x20419059);
                c.rotate(5 * sin(t * 5 - j));
                segment(c, j, k == 1);
                c.restore();
            }
        }
    }

    // A bounded pool gives a swipe immediate feedback without allocating
    // particles or starting another timer for each finger sample.
    private void bubbleAt(int i, float px, float py, float impulse) {
        x[i] = px;
        y[i] = py;
        size[i] = (19 + (i * 11) % 17) * scale;
        vx[i] = impulse + 26 * cos(i * 17);
        vy[i] = -34 - (i * 7) % 43;
        age[i] = 0;
    }

    private static void bubble(Canvas c, int tint, boolean face) {
        int hue = FILM[tint % FILM.length];
        circle(c, 0, 0, 36, 0x2f1c65c8);
        circle(c, 0, -1, 35, alpha(hue, 199));
        circle(c, 0, -2, 32, 0x9e4db7f8);
        circle(c, 0, -5, 29, 0x76afedff);
        oval(c, -23, -30, 21, -8, 0x62ffffff);
        line(c, -20, -16, -14, -22, 6, WHITE);
        circle(c, -5, -26, 2.5f, WHITE);
        circle(c, 20, 14, 4, hue);
        if (face) smile(c, 0, 4, 16);
    }

    private float surface(int i) {
        return .25f * h + level[i] + 4 * sin(.24f * i + 2 * t);
    }

    private void disturb(float px, float strength) {
        int center = Math.round((WAVE - 1) * px / w);
        for (int i = Math.max(0, center - 4); i <= Math.min(WAVE - 1, center + 4); i++) {
            velocity[i] = clamp(velocity[i] + (1 - Math.abs(i - center) * .2f) * strength, -520, 520);
        }
    }

    private void waves(Canvas c, float dt) {
        // Adjacent springs transmit a splash to both sides. Integrate in
        // short steps even on frames delayed by another app.
        int steps = Math.max(1, (int) Math.ceil(dt / .012f));
        float step = dt / steps;
        for (int k = 0; k < steps; k++) {
            for (int i = 0; i < WAVE; i++) {
                float laplace = level[Math.max(i - 1, 0)] + level[Math.min(i + 1, WAVE - 1)] - 2 * level[i];
                velocity[i] += step * (350 * laplace - 28 * level[i] - 4 * velocity[i]);
            }
            for (int i = 0; i < WAVE; i++) level[i] = clamp(level[i] + step * velocity[i], -48, 48);
        }
        path.rewind();
        path.moveTo(0, h);
        for (int i = 0; i < WAVE; i++) path.lineTo(i * w / (WAVE - 1), surface(i));
        path.lineTo(w, h);
        path.close();
        c.save();
        c.translate(0, -6);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(0xbaffffff);
        c.drawPath(path, pen);
        c.restore();
        c.drawPath(path, water);
    }

    private void separateBubbles(float dt) {
        // A soft contact force pushes neighbouring bubbles apart and lets a
        // faster one roll around its neighbour instead of passing through.
        for (int i = 0; i < count; i++) {
            if (size[i] == 0) continue;
            for (int j = i + 1; j < count; j++) {
                if (size[j] == 0) continue;
                float dx = x[i] - x[j], dy = y[i] - y[j];
                float distance = dist(dx, dy);
                float overlap = size[i] + size[j] - distance;
                if (overlap <= 0) continue;
                if (distance < 1) { dx = distance = 1; dy = 0; }
                float impulse = overlap * dt * 28 / distance;
                vx[i] += dx * impulse;
                vy[i] += dy * impulse;
                vx[j] -= dx * impulse;
                vy[j] -= dy * impulse;
            }
        }
    }

    private void ocean(Canvas c, float dt) {
        clouds(c);
        waves(c, dt);
        for (int i = 0; i < 5; i++) {
            float px = i * w / 4;
            for (int j = -1; j <= 1; j++) {
                float height = 39 + 19 * cos(i * 45 + j);
                line(c, px, h, px + j * 17 + 5 * sin(3 * t + i), h - height, 10,
                        j == 0 ? 0xff46c6b0 : 0xff61d6ba);
            }
        }
        for (int i = 0; i < 3; i++) {
            float px = (t * 33 + i * w * .46f) % (w + 100) - 50;
            at(c, i == 1 ? w - px : px, (.46f + i * .19f) * h + 14 * sin(t + i), scale * .85f);
            if (i == 1) c.scale(-1, 1);
            int hue = i == 1 ? 0xffffb867 : 0xffffa199;
            float tail = -38 + 4 * sin(t * 6);
            poly(c, hue, tail, -15, -13, 0, tail, 15);
            oval(c, -23, -15, 23, 15, hue);
            line(c, -9, -10, -9, 10, 6, 0xaaffffff);
            circle(c, 12, -3, 3, INK);
            c.restore();
        }
        oval(c, -w * .3f, h - 34, w * .74f, h + 75, 0xffffdea2);
        oval(c, w * .28f, h - 29, w * 1.4f, h + 68, 0xffffeeba);
        separateBubbles(dt);
        for (int i = 0; i < count; i++) {
            if (size[i] == 0) continue;
            age[i] += dt;
            int column = Math.round(clamp(x[i] * (WAVE - 1) / w, 0, WAVE - 1));
            float buoyancy = y[i] > surface(column) ? -64 : -23;
            vy[i] += (buoyancy - vy[i]) * dt * 2;
            vx[i] += (20 * sin(t * 2 + i) - vx[i]) * dt * 2;
            float radius = size[i];
            x[i] = clamp(x[i] + vx[i] * dt, radius, w - radius);
            float before = y[i];
            y[i] += vy[i] * dt;
            if (before > surface(column) && y[i] <= surface(column)) disturb(x[i], -115);
            if (y[i] < -radius) {
                if (i < 10) bubbleAt(i, x[i], h + radius, 0);
                else size[i] = 0;
                continue;
            }
            at(c, x[i], y[i], radius / 36);
            float wobble = 1 + .05f * cos(5 * t + i);
            c.scale(wobble, 1 / wobble);
            bubble(c, i, i % 3 == 0);
            c.restore();
        }
    }

    private static void hatch(Canvas c, int hue, int cracks, float reveal) {
        int ivory = 0xfffffff1;
        if (cracks < 3) {
            oval(c, -36, -45, 36, 37, 0xffdfbc98);
            oval(c, -36, -46, 36, 32, ivory);
            oval(c, -31, -23, -16, -5, hue);
            oval(c, 13, -14, 32, 9, hue);
            circle(c, 8, -33, 6, hue);
            circle(c, -5, 15, 9, hue);
            circle(c, 15, 21, 4, hue);
            if (cracks >= 1) {
                line(c, -5, -44, -11, -30, 4, INK);
                line(c, -11, -30, 2, -24, 4, INK);
                line(c, 2, -24, -5, -14, 4, INK);
            }
            if (cracks == 2) {
                line(c, -5, -14, 5, -4, 4, INK);
                line(c, 5, -4, 17, -10, 4, INK);
                line(c, 17, -10, 26, -1, 4, INK);
                line(c, 26, -1, 35, -4, 4, INK);
                line(c, -5, -14, -21, -4, 4, INK);
                line(c, -21, -4, -33, -10, 4, INK);
            }
            return;
        }
        oval(c, -36, -4, 36, 35, 0xffddc39d);
        at(c, 0, 7 - 24 * reveal, .36f + .64f * reveal);
        circle(c, -20, -20, 8, YELLOW);
        circle(c, -7, -29, 9, ORANGE);
        circle(c, 7, -29, 8, YELLOW);
        oval(c, -23, 4, 22, 46, hue);
        oval(c, -13, 15, 13, 41, 0xffffecbb);
        box(c, -30, -26, 30, 16, 19, hue);
        circle(c, -12, -10, 4, INK);
        circle(c, 12, -10, 4, INK);
        circle(c, -11, -11, 1.4f, WHITE);
        circle(c, 13, -11, 1.4f, WHITE);
        oval(c, -23, -5, -15, 0, 0xffff9996);
        oval(c, 15, -5, 23, 0, 0xffff9996);
        oval(c, -20, -5, 20, 17, 0x62ffffff);
        circle(c, -6, 0, 1.7f, INK);
        circle(c, 6, 0, 1.7f, INK);
        line(c, -5, 7, 0, 9, 2.5f, INK);
        line(c, 0, 9, 5, 7, 2.5f, INK);
        line(c, -16, 22, -33, 13, 10, hue);
        line(c, 16, 22, 33, 13, 10, hue);
        c.restore();
        oval(c, -36, 3, 36, 37, ivory);
        poly(c, ivory, -36, 19, -36, -3, -23, 7, -13, 0, -4, 11, 9, -1, 22, 7, 36, -3, 36, 19);
        circle(c, -14, 18, 6, hue);
        circle(c, 4, 26, 5, hue);
        circle(c, 19, 16, 4, hue);
    }

    private void hatchery(Canvas c, float dt) {
        clouds(c);
        float edge = h * (w > h ? .45f : .12f);
        oval(c, -w * 1.5f, edge, w * 2.5f, h * 2.5f, 0xffb7df9d);
        for (int i = 0; i < 12; i++) {
            float px = w * ((i * .754878f + .04f) % 1);
            float py = edge + (h - edge) * (.12f + .86f * ((i * .569840f) % 1));
            at(c, px, py, .79f);
            flower(c, 0, 0, i % 2 == 0 ? 0xb0ffffff : 0xb0ffac83);
            c.restore();
        }
        for (int i = 0; i < count; i++) {
            age[i] += dt;
            float f = clamp(age[i] * 2.4f, 0, 1);
            float jump = sin(f * 3.14159f);
            at(c, x[i], y[i], scale);
            oval(c, -51, 24, 51, 48, 0x213a622c);
            oval(c, -49, 9, 49, 43, 0xffcb8549);
            oval(c, -49, 8, 49, 35, 0xff945d44);
            for (int j = -1; j <= 1; j += 2) {
                line(c, 21 * j, 26, 48 * j, 6, 7, 0xffefad56);
                line(c, 25 * j, 30, 47 * j, 20, 6, 0xffffcd76);
            }
            c.save();
            c.translate(0, -11 * jump);
            c.rotate(11 * jump * sin(34 * age[i]) + 4 * sin(3 * t + i * 2));
            hatch(c, DINO[i], state[i], f + .29f * jump);
            c.restore();
            line(c, -37, 31, -4, 40, 9, 0xffebaa55);
            line(c, 9, 39, 37, 31, 8, 0xffffc86e);
            c.restore();
        }
    }

    private void splash(float px, float py) {
        rippleX = px;
        rippleY = py;
        ripple = 0;
    }

    private int nearest(float px, float py, float radius) {
        int found = -1;
        for (int i = 0; i < count; i++) {
            if (id == 0 && age[i] < .1f) continue;
            float dx = px - (id == 0 ? bx(i) : x[i]);
            float dy = py - (id == 0 ? by(i) : y[i]);
            float distance = dist(dx, dy);
            if (distance < radius) {
                found = i;
                radius = distance;
            }
        }
        return found;
    }

    @Override void touch(int action, float px, float py, float pressure, int tool) {
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
            if (grabbed >= 0) {
                age[grabbed] = 0;
                splash(x[grabbed], y[grabbed] + 22 * scale);
                grabbed = -1;
            }
            tracking = false;
            if (action == MotionEvent.ACTION_CANCEL) feeding = false;
            return;
        }
        boolean down = action == MotionEvent.ACTION_DOWN;
        if (!down && action != MotionEvent.ACTION_MOVE) return;
        if (down) { lastX = px; lastY = py; }
        float travel = dist(px - lastX, py - lastY);
        if (id == 0) {
            int i = nearest(px, py, 50 * scale);
            if (i >= 0) {
                host.say(NAMES[state[i]]);
                host.pop(bx(i), by(i), HUES[state[i]]);
                age[i] = -.34f;
                state[i] = (state[i] + 1) % HUES.length;
            }
        } else if (id == 3) {
            if (grabbed < 0) {
                grabbed = nearest(px, py, 56 * scale);
                if (grabbed >= 0) {
                    host.pop(x[grabbed], y[grabbed], WHITE);
                    host.note(3 + grabbed % 5);
                }
            }
            if (grabbed >= 0) {
                if (!down && travel >= 2) {
                    x[grabbed] = clamp(px, 43 * scale, w - 43 * scale);
                    y[grabbed] = clamp(py, 54 * scale, h - 37 * scale);
                }
            } else if (down || travel >= 52) {
                splash(px, py);
                lastX = px;
                lastY = py;
            }
        } else if (id == 7) {
            targetX = clamp(px, 24 * scale, w - 24 * scale);
            targetY = clamp(py, 32 * scale, h - 24 * scale);
            tracking = true;
            if (down || t - lastBite > .6f) feeding = true;
        } else if (id == 9 && (down || travel >= 30 * scale)) {
            disturb(px, down ? 410 : clamp((py - lastY) * 6 - 100, -360, 360));
            int found = -1;
            for (int i = count - 1; i >= 0; i--) {
                if (size[i] > 0 && (down || age[i] > .34f) &&
                        dist(x[i] - px, y[i] - py) < size[i] + 9 * scale) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                host.pop(x[found], y[found], FILM[found % FILM.length]);
                host.note(found % 8);
                if (found < 10) bubbleAt(found, w * (.12f + .76f * (found % 5) / 4), h - 12, 0);
                else size[found] = 0;
            } else {
                bubbleAt(next, px, py, clamp((px - lastX) * 2, -140, 140));
                if (++next >= count) next = 10;
            }
            lastX = px;
            lastY = py;
        } else if (id == 10 && down) {
            int i = nearest(px, py, 60 * scale);
            if (i >= 0) {
                state[i] = (state[i] + 1) % 4;
                age[i] = 0;
                host.note(i + state[i] + 1);
                host.pop(x[i], y[i] - 23 * scale, state[i] == 3 ? DINO[i] : WHITE);
            }
        }
    }
}
