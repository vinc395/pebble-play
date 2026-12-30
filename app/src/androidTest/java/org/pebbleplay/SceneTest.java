package org.pebbleplay;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.test.InstrumentationTestCase;
import android.view.MotionEvent;

import static android.view.MotionEvent.ACTION_CANCEL;
import static android.view.MotionEvent.ACTION_DOWN;
import static android.view.MotionEvent.ACTION_MOVE;
import static android.view.MotionEvent.ACTION_UP;

/**
 * Interaction tests for the outdoor, matching and vehicle scenes. Use the real
 * Android rasterizer and the same scene coordinates as the game. Only the
 * bitmap is reduced, keeping software-emulated devices inexpensive to run.
 */
@SuppressWarnings("deprecation")
public final class SceneTest extends InstrumentationTestCase {
    private interface Play { void run(Board board); }

    private static final class Board implements Scene.Host {
        final boolean tall;
        final int w, h;
        final Bitmap image;
        final Canvas canvas;
        final Scene scene;
        int pops, notes, words, color, note = -1;
        float burstX, burstY;
        String word;

        Board(int id, boolean tall) {
            this.tall = tall;
            w = tall ? 360 : 640;
            h = tall ? 640 : 360;
            image = Bitmap.createBitmap(w / 4, h / 4, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(image);
            canvas.scale(.25f, .25f);
            switch (id) {
                case 0: case 3: case 7: case 9: case 10:
                    scene = new Pond(this, id);
                    break;
                case 2: case 5: case 6: case 11:
                    scene = new Garage(this, id);
                    break;
                case 1: case 4: case 13: case 14: case 15:
                    scene = new Orchard(this, id);
                    break;
                default: throw new AssertionError("Unknown scene " + id);
            }
            scene.w = w;
            scene.h = h;
            scene.resize();
        }

        @Override public void pop(float x, float y, int tint) {
            pops++;
            burstX = x;
            burstY = y;
            color = tint;
        }

        @Override public void note(int key) {
            assertTrue("Note outside the playable range", key >= 0 && key <= 7);
            note = key;
            notes++;
        }

        @Override public void say(String key) {
            word = key;
            words++;
        }

        void frames(int count) {
            int before = canvas.getSaveCount();
            for (int i = 0; i < count; i++) {
                scene.t += .04f;
                scene.draw(canvas, .04f);
                assertEquals("Unbalanced canvas transform", before, canvas.getSaveCount());
            }
        }

        void touch(int action, float x, float y) {
            scene.touch(action, x, y, 1f, MotionEvent.TOOL_TYPE_FINGER);
        }

        void tap(float x, float y) {
            touch(ACTION_DOWN, x, y);
            touch(ACTION_UP, x, y);
        }

        void drag(float x, float y, float toX, float toY) {
            touch(ACTION_DOWN, x, y);
            touch(ACTION_MOVE, toX, toY);
            touch(ACTION_UP, toX, toY);
        }
    }

    private void play(int id, Play test) throws Throwable {
        for (boolean tall : new boolean[] {true, false}) {
            runTestOnUiThread(() -> {
                Board b = new Board(id, tall);
                try {
                    b.frames(1);
                    assertTrue("Empty play surface", (b.image.getPixel(b.w / 8, b.h / 8) >>> 24) != 0);
                    test.run(b);
                    b.frames(1);
                } finally {
                    b.image.recycle();
                }
            });
        }
    }

    public void testBalloonSaysItsColourOnce() throws Throwable {
        play(0, b -> {
            b.tap(62, 75);
            b.tap(62, 75);
            assertEquals("red", b.word);
            assertEquals(1, b.words);
            assertEquals(1, b.pops);
            assertEquals(Art.RED, b.color);
        });
    }

    private void match(int id, int tint) throws Throwable {
        play(id, b -> {
            // In round one the middle loose item belongs to the first target.
            float x = b.tall ? 270 : 320, y = b.tall ? 320 : 270;
            float goalX = b.tall ? 93 : 117, goalY = b.tall ? 117 : 95;
            b.drag(x, y, b.tall ? goalX : 320, b.tall ? 320 : goalY);
            assertEquals("Wrong match was accepted", 0, b.pops);
            b.touch(ACTION_DOWN, x, y);
            b.touch(ACTION_MOVE, goalX, goalY);
            b.touch(ACTION_CANCEL, goalX, goalY);
            assertEquals("Cancelled placement was accepted", 0, b.pops);

            b.drag(x, y, goalX, goalY);
            b.drag(x, y, goalX, goalY);
            assertEquals("Each item can be placed only once", 1, b.pops);
            assertEquals(tint, b.color);
            assertEquals(2, b.note);
            assertEquals(goalX, b.burstX, 2f);
            assertEquals(goalY, b.burstY, 2f);
            if (id == 13) assertEquals("yellow", b.word);
        });
    }

    public void testFeedAnimal() throws Throwable { match(1, Art.ORANGE); }
    public void testFruitBasket() throws Throwable { match(4, Art.RED); }
    public void testShapeMatching() throws Throwable { match(13, Art.YELLOW); }

    public void testCarSteeringAndPaint() throws Throwable {
        play(2, b -> {
            // The origin of a rounded path varies by Android version. Find the
            // car's red paint on the road, excluding the windmill at the centre.
            int width = b.image.getWidth(), height = b.image.getHeight();
            int[] pixels = new int[width * height];
            b.image.getPixels(pixels, 0, width, 0, 0, width, height);
            int hit = -1;
            for (int i = 0; i < pixels.length; i++) {
                int x = i % width, y = i / width;
                if (x > 25 && y > 25 && x < width - 25 && y < height - 25) continue;
                if (pixels[i] == Art.RED) { hit = i; break; }
            }
            assertTrue("Red car missing from road", hit >= 0);
            b.tap((hit % width) * 4 + 2, (hit / width) * 4 + 2);
            assertEquals("blue", b.word);
            assertEquals(Art.BLUE, b.color);

            float startX = b.burstX, startY = b.burstY;
            b.drag(startX, startY, b.w - startX, b.h - startY);
            b.frames(4);
            b.tap(startX, startY);
            assertEquals("Car stayed at its starting position", 1, b.pops);
        });
    }

    public void testDuckFollowsAndReleases() throws Throwable {
        play(3, b -> {
            float x = b.tall ? 115 : 102, y = b.tall ? 80 : 60;
            b.drag(x, y, 180, 180);
            assertEquals(1, b.pops);
            assertEquals(3, b.note);
            b.tap(180, 180);
            assertEquals(2, b.pops);
            assertEquals(180f, b.burstX, .1f);
            assertEquals(180f, b.burstY, .1f);
        });
    }

    public void testBlockLandsOnNeighbour() throws Throwable {
        play(5, b -> {
            float x = b.w / 2f, y = b.h * .89f - 33;
            b.drag(x, y, x + 66, y);
            assertEquals(0, b.pops);
            b.frames(1);
            assertEquals(1, b.pops);
            assertEquals(x + 66, b.burstX, 2f);
            assertTrue("Cube should land above the bottom row", b.burstY < y - 50);
            assertTrue("Bottom row cannot be the landing row", b.note > 0);
        });
    }

    public void testExcavatorLoadsAndTruckTips() throws Throwable {
        play(6, b -> {
            float x = b.w / 2f, y = b.h * .76f;
            b.drag(x, y - 25, x + 100, y - 105);
            assertEquals(2, b.note);
            b.frames(12);
            assertEquals(Art.YELLOW, b.color);
            assertEquals(4, b.note);
            b.tap(x + 106, y - 54);
            assertEquals("Loaded truck should tip", 1, b.note);
        });
    }

    public void testCaterpillarReachesBerry() throws Throwable {
        play(7, b -> {
            float x = .54f * b.w + 39, y = .31f * b.h;
            b.tap(x, y);
            assertEquals(0, b.pops);
            b.frames(4);
            assertEquals(1, b.pops);
            assertEquals(Art.RED, b.color);
            assertEquals(x, b.burstX, .1f);
            assertEquals(y, b.burstY, .1f);
        });
    }

    public void testWaterMakesAndPopsBubbles() throws Throwable {
        play(9, b -> {
            b.tap(.09f * b.w, .15f * b.h);
            assertEquals(1, b.pops);
            assertEquals(0, b.note);
            float x = b.w / 2f, y = .95f * b.h;
            b.drag(.9f * b.w, y, x, y);
            b.frames(1);
            b.tap(x, y);
            assertEquals("The swipe should leave a new bubble", 2, b.pops);
            assertEquals(x, b.burstX, 9f);
            assertEquals(y, b.burstY, 9f);
        });
    }

    public void testEggHatchesAndResets() throws Throwable {
        play(10, b -> {
            float x = b.tall ? 230 : 320, y = b.tall ? 323 : 158;
            for (int key : new int[] {3, 4, 5, 2}) {
                b.tap(x, y);
                assertEquals(key, b.note);
                assertEquals("Colour burst only when the dinosaur emerges",
                        key == 5, b.color != Art.WHITE);
                b.frames(1);
            }
        });
    }

    public void testFireEngineExtinguishesFire() throws Throwable {
        play(11, b -> {
            b.tap(b.tall ? 180 : 115, b.tall ? 515 : 245);
            b.frames(7);
            assertEquals(1, b.pops);
            assertEquals(Art.BLUE, b.color);
            assertEquals("Truck should aim at the first fire", 2, b.note);
        });
    }

    public void testFourPiecePuzzleTapShortcut() throws Throwable {
        play(14, b -> {
            int centerX = b.tall ? 180 : 158, centerY = b.tall ? 158 : 180;
            for (int i = 0; i < 4; i++) {
                int x = centerX + (i % 2 == 0 ? -69 : 69);
                int y = centerY + (i < 2 ? -69 : 69);
                b.tap(x, y);
                assertEquals("First tap should select", i, b.pops);
                b.tap(x, y);
                assertEquals(i + 1, b.pops);
                assertEquals(2 + i, b.note);
            }
        });
    }

    public void testCountTenAndReplay() throws Throwable {
        play(15, b -> {
            int columns = b.tall ? 2 : 5;
            for (int i = 0; i < 10; i++) {
                int x = b.tall ? 95 + 169 * (i % columns) : 79 + 120 * (i % columns);
                int y = b.tall ? 179 + 99 * (i / columns) : 167 + 122 * (i / columns);
                b.tap(x, y);
                assertEquals(Integer.toString(i + 1), b.word);
                if (i == 4) {
                    b.tap(b.w / 2f, b.tall ? 72 : 54);
                    assertEquals("5", b.word);
                    assertEquals(5, b.pops);
                }
            }
            assertEquals(10, b.pops);
            assertEquals(11, b.words);
            assertEquals(10, b.notes);
        });
    }
}
