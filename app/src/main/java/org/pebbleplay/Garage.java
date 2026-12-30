package org.pebbleplay;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.view.MotionEvent;

import static org.pebbleplay.Art.*;

/** Four hands-on toys. All motion is integrated in the scene's own coordinates. */
final class Garage extends Scene {
    private static final int TYRE = 0xff354567, GLASS = 0xff85dcf5, STEEL = 0xff637394;
    private static final int CREAM = 0xfffff6da, WOOD = 0xffa76944, LEAF = 0xff51b585;
    private static final int[] COLORS = { RED, BLUE, YELLOW, GREEN, PURPLE, ORANGE, PINK };
    private static final String[] NAMES = { "red", "blue", "yellow", "green", "purple", "orange", "pink" };

    Garage(Host host, int id) {
        super(host, id);
    }

    @Override void resize() {
        held = false;
        if (id == 2) buildRoad();
        if (id == 5) buildStacks();
        if (id == 6) {
            scale = Math.min(w / 320, h / 205);
            ground = h * .76f;
            digging = dumping = -1;
        }
        if (id == 11) setCamp();
    }

    @Override void draw(Canvas c, float dt) {
        switch (id) {
            case 2: drive(c, dt); break;
            case 5: blocks(c, dt); break;
            case 6: site(c, dt); break;
            case 11: camp(c, dt); break;
        }
    }

    private boolean held, dragging;
    private float startX, startY, scale, ground;
    @Override void touch(int action, float x, float y, float pressure, int tool) {
        if (action == MotionEvent.ACTION_DOWN) {
            held = true;
            dragging = false;
            startX = x;
            startY = y;
        }
        if (!held) return;
        if (dist(x - startX, y - startY) > 8) dragging = true;
        if (action == MotionEvent.ACTION_CANCEL) {
            held = false;
            if (id == 5 && picked != null) drop(picked.column);
            if (id == 11) spray = 0;
            return;
        }
        switch (id) {
            case 2: steer(action, x, y); break;
            case 5: moveBlock(action, x, y); break;
            case 6: operate(action, x, y); break;
            case 11:
                aimX = x;
                aimY = y;
                if (action == MotionEvent.ACTION_UP && !dragging &&
                        Math.abs(x-truckX) < 69*scale && Math.abs(y-ground+36*scale) < 52*scale) {
                    // A tap on the truck aims for the next flame by itself.
                    for (int i=0; i<3; i++) {
                        if (heat[i]>0) {
                            aimX = fireX[i];
                            aimY = fireY[i]-35*fireSize;
                            break;
                        }
                    }
                }
                spray = action == MotionEvent.ACTION_UP && dragging ? .32f : .85f;
                break;
        }
        if (action == MotionEvent.ACTION_UP) held = false;
    }

    static void icon(Canvas c, int id) {
        c.save();
        if (id == 2) {
            c.rotate(-22);
            c.scale(1.12f, 1.12f);
            car(c, RED);
        } else if (id == 5) {
            cube(c, -21, 19, 40, 1);
            cube(c, 21, 19, 40, 2);
            cube(c, 0, -21, 40, 0);
        } else if (id == 6) {
            c.scale(.7f, .7f);
            c.translate(-25, 44);
            excavator(c, 30, -102, 84, -35, true, 0);
        } else if (id == 11) {
            c.scale(.75f, .75f);
            c.translate(0, 37);
            engine(c, true);
            nozzle(c, -45);
            for (int i = 0; i < 3; i++)
                circle(c, 23 + i * 13, -94 + i * i * 3, 4, BLUE);
        }
        c.restore();
    }

    private static float sin(float a) { return (float)Math.sin(a); }
    private static float cos(float a) { return (float)Math.cos(a); }
    private static float dist(float x, float y) { return (float)Math.hypot(x, y); }
    private static float mix(float a, float b, float f) { return a + (b - a) * f; }
    private static float ease(float x) {
        x = clamp(x, 0, 1);
        return x*x*(3-2*x);
    }

    private static void cloud(Canvas c, float x, float y, float s) {
        box(c, x - 43*s, y - 10*s, x + 43*s, y + 11*s, 11*s, WHITE);
        circle(c, x - 16*s, y - 10*s, 17*s, WHITE);
        circle(c, x + 10*s, y - 15*s, 22*s, WHITE);
    }

    private static void tree(Canvas c, float x, float y, float s) {
        c.save();
        c.translate(x,y);
        c.scale(s,s);
        oval(c,-19,-4,19,4,0x20642c3b);
        line(c,0,-29,0,-4,8,WOOD);
        circle(c,0,-35,22,0xff39a678);
        circle(c,-2,-41,20,GREEN);
        circle(c,-7,-49,8,0xff8ae697);
        circle(c,7,-41,4,RED);
        circle(c,-8,-29,4,ORANGE);
        c.restore();
    }

    private void sky(Canvas c, int color) {
        c.drawColor(color);
        float s = Math.min(w / 360, 1.4f);
        circle(c, w*.82f, h*.16f, 38*s, 0x50fffefa);
        circle(c, w*.82f, h*.16f, 30*s, YELLOW);
        smile(c, w*.82f, h*.16f, 12*s);
        cloud(c, w*.16f + 13*sin(t*.24f), h*.18f, s);
        cloud(c, w*.59f + 18*cos(t*.17f), Math.max(h*.1f,29*s), .67f*s);
    }

    // Rounded road with a continuous distance coordinate, including at the seam.
    private final Path road = new Path();
    private final Paint asphalt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PathMeasure route = new PathMeasure();
    private final float[] point = new float[2], tangent = new float[2];
    private float[] samples;
    private DashPathEffect dashes;
    private float lap, position, destination, horn;
    private int paintJob;
    private boolean grabbedCar, reverse;

    private void buildRoad() {
        road.reset();
        road.addRoundRect(new RectF(60,60,w-60,h-60), 95,95, Path.Direction.CW);
        route.setPath(road,true);
        lap = route.getLength();
        int count = Math.round(lap / 4);
        samples = new float[count*2];
        for (int i = 0; i < count; i++) {
            route.getPosTan(i * lap / count,point,null);
            samples[i*2] = point[0];
            samples[i*2+1] = point[1];
        }
        float dash = lap / Math.round(lap / 40);
        dashes = new DashPathEffect(new float[]{dash*.44f, dash*.56f},0);
        asphalt.setStyle(Paint.Style.STROKE);
        position = destination = 0;
    }

    private void steer(int action, float x, float y) {
        if (samples == null) return;
        if (action == MotionEvent.ACTION_DOWN) {
            route.getPosTan(position,point,null);
            grabbedCar = dist(point[0]-x, point[1]-y) < 51;
            if (grabbedCar) {
                destination = position;
                return;
            }
        } else if (!dragging) {
            if (action == MotionEvent.ACTION_UP && grabbedCar) {
                paintJob = (paintJob+1) % COLORS.length;
                host.pop(point[0],point[1],COLORS[paintJob]);
                host.say(NAMES[paintJob]);
                horn = .35f;
                destination = (position + (reverse ? .78f : .22f)*lap) % lap;
            }
            return;
        }
        float best = Float.MAX_VALUE;
        for (int i = 0; i < samples.length; i+=2) {
            float dx = samples[i]-x, dy = samples[i+1]-y;
            float d = dx*dx+dy*dy;
            if (d < best) {
                best = d;
                destination = i*lap/samples.length;
            }
        }
    }

    private void roadLayer(Canvas c, float width, int color) {
        asphalt.setStrokeWidth(width);
        asphalt.setColor(color);
        c.drawPath(road,asphalt);
    }

    private void drive(Canvas c, float dt) {
        c.drawColor(0xffb5e595);
        float delta = (destination-position+lap*1.5f)%lap - lap*.5f;
        if (Math.abs(delta)>8) reverse = delta<0;
        float step = Math.min(1,dt*14) * delta;
        step = clamp(step,-540*dt,540*dt);
        position = (position + step + lap)%lap;
        horn = Math.max(0,horn-dt);
        c.save();
        c.translate(0,6);
        roadLayer(c,107,0xff92d184);
        c.restore();
        roadLayer(c,106,CREAM);
        roadLayer(c,94,0xff657895);
        roadLayer(c,83,0xff7286a4);
        asphalt.setPathEffect(dashes);
        asphalt.setStrokeCap(Paint.Cap.ROUND);
        roadLayer(c,5,0xffe7f2f5);
        asphalt.setPathEffect(null);

        // A tiny windmill island in the center of the track.
        float cx = w/2, cy = h/2;
        oval(c,cx-63,cy+26,cx+62,cy+53,0x18307954);
        tree(c,cx-47,cy+27,.86f);
        tree(c,cx+49,cy+36,.69f);
        for (int j=1; j<=2; j++) {
            if (w > 480) tree(c, cx+(j==1?-1:1)*(w*.5f-145), cy+18, 1.14f);
            if (h > 480) tree(c, cx+(j==1?26:-26), j==1?186:h-139, 1.03f);
        }
        for (int i=0; i<12; i++) {
            float x = 125+(w-250)*(i+.5f)/12;
            float y = i%2==0 ? 128+4*sin(i*7) : h-127+3*cos(i*4);
            circle(c,x,y,4,i%3==0?WHITE:YELLOW);
        }
        c.save();
        c.translate(cx,cy);
        poly(c,CREAM,-16,-22,16,-22,26,39,-26,39);
        box(c,-8,13,8,39,8,WOOD);
        circle(c,4,26,2,YELLOW);
        poly(c,RED,-27,-16,0,-40,27,-16);
        c.translate(0,-18);
        c.rotate(24 + t*35);
        for (int i=0; i<4; i++) {
            line(c,0,0,0,-34,4,WOOD);
            box(c,-5,-37,5,-12,4,WHITE);
            c.rotate(90);
        }
        circle(c,0,0,7,ORANGE);
        c.restore();

        route.getPosTan(position,point,tangent);
        c.save();
        c.translate(point[0],point[1]);
        c.rotate((float)Math.toDegrees(Math.atan2(tangent[1],tangent[0])));
        if (reverse) c.rotate(180);
        if (Math.abs(delta)>12) {
            for (int i=0; i<3; i++)
                circle(c,-45-i*10, sin(t*10+i*5)*11, 6-i, 0x99ffffff);
        }
        float k = 1.11f+.08f*sin(horn*18);
        c.scale(k,k);
        car(c,COLORS[paintJob]);
        c.restore();
    }

    private static void car(Canvas c,int paint) {
        box(c,-38,-19,39,26,16,0x40233143);
        for (int i=-1; i<=1; i+=2) {
            box(c,-30,i*21-5,-12,i*21+5,5,TYRE);
            box(c,13,i*21-5,31,i*21+5,5,TYRE);
        }
        box(c,-37,-22,38,22,15,paint);
        box(c,-36,-19,34,-14,3,0x44ffffff);
        box(c,-24,-18,14,18,11,TYRE);
        box(c,-22,-16,12,16,9,GLASS);
        box(c,-15,-18,0,18,7,paint);
        line(c,-10,-13,-6,-13,3,0x88ffffff);
        if (paint == YELLOW || paint == ORANGE) {
            // Checkerboard taxi roof.
            for (int i=0; i<6; i++)
                box(c,-13+i%2*5,-12+i*4,-8+i%2*5,-8+i*4,1,TYRE);
        } else if (paint == BLUE || paint == PURPLE) {
            line(c,-12,-3,-3,-3,3,WHITE);
            line(c,-12,3,-3,3,3,WHITE);
        }
        for (int i=-1; i<=1; i+=2) {
            circle(c,31,i*13,5,YELLOW);
            circle(c,32,i*13,3,WHITE);
            box(c,-38,i*12-4,-34,i*12+4,2,0xffffe2ba);
            line(c,0,i*22,2,i*25,5,paint);
        }
        c.save();
        c.translate(24,0);
        c.rotate(90);
        smile(c,0,0,6);
        c.restore();
    }

    // Towers use a loose horizontal snap. Each cube still falls and bounces
    // against the moving cube beneath it when a lower piece is taken away.
    private static final class Block {
        int column, row, face;
        float y, speed, squash;
        boolean landed;
    }

    private Block[] toys;
    private Block picked;
    private int columns, rows;
    private float side, grabX, grabY;

    private float center(int col) {
        return w*.5f + (col-columns/2)*side;
    }

    private int stackSize(int col) {
        int count = 0;
        for (Block b: toys)
            if (b != null && b != picked && b.column == col) count++;
        return count;
    }

    private void buildStacks() {
        ground = .89f*h;
        columns = w/h > 1.75f ? 9 : w/h > 1.15f ? 7 : 5;
        side = Math.min(.192f*h, .92f*w/columns);
        // Spread the pieces to fill a wide play area.
        if (columns == 9) side = Math.min(.247f*h, .91f*w/columns);
        rows = (int)((ground-15)/side);
        picked = null;
        toys = new Block[Math.max(columns+2, Math.min(12, rows+1))];
        for (int i=0; i<toys.length; i++) {
            Block b = new Block();
            b.column = i < columns ? i :
                    (i-columns)%2 == 0 ? (i-columns)/2 : columns-1-(i-columns)/2;
            b.row = stackSize(b.column);
            b.face = i;
            b.y = ground - (b.row+.5f)*side;
            b.landed = true;
            toys[i] = b;
        }
    }

    private void pick(Block chosen) {
        picked = chosen;
        for (Block b: toys) {
            if (b.column == picked.column && b.row > picked.row) {
                b.row--;
                b.landed = false;
            }
        }
        grabX = center(chosen.column);
        grabY = chosen.y;
    }

    private int spaceNear(int target) {
        for (int d=0; d<columns; d++) {
            if (target+d < columns && stackSize(target+d)<rows) return target+d;
            if (target-d >= 0 && stackSize(target-d)<rows) return target-d;
        }
        return target;
    }

    private void drop(int col) {
        col = spaceNear(col);
        picked.column = col;
        picked.row = stackSize(col);
        picked.y = Math.min(grabY,ground-(picked.row+.5f)*side);
        picked.speed = 22;
        picked.squash = 0;
        picked.landed = false;
        picked = null;
    }

    private void moveBlock(int action,float x,float y) {
        if (toys == null) return;
        int target = Math.round(clamp((x-w*.5f)/side+columns/2,0,columns-1));
        if (action == MotionEvent.ACTION_DOWN) {
            Block nearest = null;
            float best = side * .8f;
            for (Block b: toys) {
                float d = dist(center(b.column)-x,b.y-y);
                if (d < best) {
                    best = d;
                    nearest = b;
                }
            }
            if (nearest != null) pick(nearest);
        }
        if (picked != null && dragging) {
            grabX = clamp(x,side*.5f,w-side*.5f);
            grabY = clamp(y,side*.5f,ground-side*.5f);
        }
        if (action != MotionEvent.ACTION_UP) return;
        if (!dragging && picked != null) {
            target = picked.column == columns/2 ? columns/2+1 : columns/2;
        }
        if (picked == null) {
            // A tap on empty air summons the top piece of a nearby tower.
            Block next = null;
            for (Block b: toys) {
                if (b.column == target) continue;
                if (next == null || b.row>next.row) next = b;
            }
            if (next == null) return;
            pick(next);
        }
        if (!dragging) grabY = Math.max(side*.5f,ground-(stackSize(target)+2.6f)*side);
        drop(target);
    }

    private void blocks(Canvas c,float dt) {
        c.drawColor(0xfffff0d5);
        float swag = Math.min(46,h*.1f);
        for (int i=0; i<11; i++) {
            float x = w*i/11;
            float x2 = w*(i+1)/11;
            float y = -9+swag*sin(i*.2856f);
            float y2 = -9+swag*sin((i+1)*.2856f);
            line(c,x,y,x2,y2,3,0xffcc9b77);
            poly(c,alpha(COLORS[i%7],160),x+3,y+2,x2-3,y2+2,
                    (x+x2)*.5f,(y+y2)*.5f+Math.min(32,w/16));
        }
        for (int i=0; i<30; i++)
            circle(c, (i*79+20)%w, .2f*h+((i*137+i*i*7)%(.6f*h)), 5, 0x20cb8956);
        box(c,0,ground-side*.6f,w,h,0,0xfff8cea1);
        for (float x=0; x<w; x+=side)
            line(c,x,ground-side*.6f,x-side*.4f,h,2,0x34bc865e);
        oval(c,w*.03f,ground-side*.45f,w*.97f,ground+side*.45f,0xffc59474);
        oval(c,w*.03f,ground-side*.53f,w*.97f,ground+side*.37f,0xfffffbef);
        if (picked != null) {
            int col = spaceNear(Math.round(clamp((grabX-w*.5f)/side+columns/2,0,columns-1)));
            float x = center(col), y = ground-stackSize(col)*side;
            box(c,x-side*.47f,y-side*.96f,x+side*.47f,y-2,10,0x304d9ff8);
        }
        for (int col=0; col<columns; col++) {
            float floor = ground-side*.5f;
            for (int row=0; row<rows; row++) {
                Block b = null;
                for (Block candidate: toys) {
                    if (candidate != picked && candidate.column==col && candidate.row==row) {
                        b = candidate;
                        break;
                    }
                }
                if (b == null) break;
                b.speed += dt*1360;
                b.y += dt*b.speed;
                b.squash = Math.max(0, b.squash - dt*5);
                if (b.y >= floor) {
                    b.y = floor;
                    if (!b.landed) {
                        b.landed = true;
                        b.squash = 1;
                        host.pop(center(col),b.y-side*.4f,COLORS[b.face%7]);
                        host.note(row%8);
                    }
                    b.speed = b.speed>100 ? -b.speed*.28f : 0;
                }
                floor = b.y-side;
                c.save();
                c.translate(center(col),b.y+side*.5f);
                c.scale(1+.035f*b.squash,1-.09f*b.squash);
                cube(c,0,-side*.5f,side,b.face);
                c.restore();
            }
        }
        if (picked != null) {
            c.save();
            c.translate(grabX,grabY);
            c.rotate(5*sin(t*8));
            cube(c,0,0,side*1.05f,picked.face);
            c.restore();
        }
    }

    private static void cube(Canvas c, float x, float y, float side, int face) {
        int color = COLORS[face%7];
        c.save();
        c.translate(x,y);
        c.scale(side/60,side/60);
        box(c,-29,-29,29,30,10,color);
        box(c,-29,-23,29,30,10,0x3027394c);
        box(c,-29,-29,29,24,10,color);
        line(c,-19,-23,17,-23,4,0x66ffffff);
        line(c,-23,-17,-23,-12,4,0x4dffffff);
        switch (face%4) {
            case 0:
                smile(c,0,-1,14);
                break;
            case 1:
                circle(c,0,-2,16,CREAM);
                circle(c,0,-2,8,color);
                break;
            case 2:
                poly(c,CREAM,0,-20,5,-8,18,-7,8,2,11,15,0,8,-11,15,-8,2,-18,-7,-5,-8);
                break;
            case 3:
                circle(c,-7,-7,9,CREAM);
                circle(c,7,-7,9,CREAM);
                poly(c,CREAM,-15,-3,15,-3,0,14);
                break;
        }
        c.restore();
    }

    // A two-link arm follows a finger or runs a scoop-and-lift cycle on tap.
    // Construction coordinates are relative to the ground at screen center.
    private float digging = -1, dumping = -1, bucketX, bucketY;
    private boolean loaded, hauling;

    private void operate(int action,float x,float y) {
        float px = (x-w*.5f)/scale, py = (y-ground)/scale;
        if (action == MotionEvent.ACTION_DOWN) {
            if (px > 42 && loaded && dumping < 0) {
                dumping = 0;
                digging = -1;
                host.note(1);
            } else if (dumping < 0) {
                digging = 0;
                host.note(2);
            }
        }
        if (dragging && dumping < 0) {
            digging = -1;
            bucketX = clamp(px,-60,75);
            bucketY = clamp(py,-153,-18);
            if (bucketX > 17) bucketY = Math.min(bucketY,-18-61*ease((bucketX-17)/35));
            if (bucketX < 20 && bucketY > -58) hauling = true;
            if (action == MotionEvent.ACTION_UP) {
                if (bucketX > 40 || hauling) {
                    digging = .78f;
                    hauling = true;
                } else {
                    digging = 0;
                }
            }
        }
    }

    private void site(Canvas c,float dt) {
        sky(c,0xffbdedff);
        // Distant buildings behind a tower crane.
        float unit = 54*scale;
        for (int i=0; i*unit<w; i++) {
            float x = i*unit, y = ground-h*(.3f+.075f*sin(i*3+1));
            box(c,x,y,x+unit-4,ground,4,0xffa4d3e8);
            for (float yy = y+10; yy<ground; yy+=unit*.36f)
                for (int k=0; k<3; k++)
                    box(c,x+unit*(.09f+.28f*k),yy,x+unit*(.23f+.28f*k),yy+unit*.18f,2,0xffdcf7f2);
        }
        float towerX=w*.23f, top=h*.21f, reach=w*.72f;
        int metal=0xffe6af5c;
        line(c,towerX,ground,towerX,top,5,metal);
        line(c,towerX+18,ground,towerX+18,top,5,metal);
        for (float yy=top; yy+33<ground; yy+=34) {
            line(c,towerX,yy,towerX+18,yy+17,3,metal);
            line(c,towerX+18,yy+17,towerX,yy+34,3,metal);
        }
        line(c,towerX-46,top,towerX+9,top-42,3,metal);
        line(c,towerX+9,top-42,reach,top,3,metal);
        line(c,towerX-46,top,reach,top,9,0xfffbc16e);
        box(c,towerX+17,top-20,towerX+41,top+7,4,YELLOW);
        box(c,towerX+21,top-16,towerX+37,top-4,2,GLASS);
        float hook = reach-17 + 9*cos(t*.65f), hy=top+h*.1f+12*sin(t*.83f);
        line(c,reach-17,top,hook,hy,3,STEEL);
        box(c,hook-8,hy-5,hook+8,hy+6,3,ORANGE);
        line(c,hook,hy+6,hook,hy+14,4,STEEL);
        line(c,hook,hy+14,hook-6,hy+10,4,STEEL);
        box(c,0,ground-31*scale,w,h,0,0xffffe6ab);
        for (int i=0; i<24; i++) {
            float x = (19+i*97)%w, y = ground+(h-ground)*(.15f+(i*13)%19/25f);
            oval(c,x-6,y-3,x+6,y+3,0xfff7ca86);
        }

        c.save();
        c.translate(w*.5f,ground);
        c.scale(scale,scale);
        for (int i=0; i<3; i++) {
            float x = (i-1)*130+4;
            oval(c,x-17,29,x+16,35,0x1e482931);
            poly(c,ORANGE,x-11,30,x,3,x+11,30);
            line(c,x-5,20,x+5,20,5,CREAM);
            line(c,x-13,30,x+13,30,5,0xffdc7243);
        }
        oval(c,-151,-9,-36,9,0x285c412d);
        oval(c,41,-8,152,10,0x285c412d);
        oval(c,-52,-8,47,9,0x285c412d);
        poly(c,0xffcc8a54,-46,2,-18,-28,7,-23,39,2);
        for (int i=0; i<9; i++) {
            float x=-34+i*8;
            float y=-20+Math.abs(x+7)*.55f;
            rock(c,x,y,i);
        }

        if (!(held && dragging && dumping<0)) {
            bucketX = -24;
            bucketY = -38+4*sin(2*t);
            if (digging>=0) {
                float prev=digging;
                digging+=dt;
                float scoop=ease(digging/.42f);
                float lift=ease((digging-.42f)/.74f);
                float back=ease((digging-1.48f)/.6f);
                bucketX = mix(mix(-24,1,scoop),67,lift)-91*back;
                bucketY = -38+20*scoop-65*lift-48*sin(lift*3.14159f)
                        +45*back-24*sin(back*3.14159f);
                hauling=digging>.36f && digging<1.25f;
                if (prev<.36f && digging>=.36f) host.pop(w*.5f,ground-16*scale,ORANGE);
                if (prev<1.25f && digging>=1.25f) {
                    loaded=true;
                    host.note(4);
                    host.pop(w*.5f+68*scale,ground-65*scale,YELLOW);
                }
                if (digging>2.08f) digging=-1;
            } else hauling=false;
        }
        float tip=0;
        if (dumping>=0) {
            dumping+=dt;
            tip=ease(dumping/.7f)-ease((dumping-1.24f)/.6f);
            if (dumping>.62f) loaded=false;
            if (dumping>1.84f) dumping=-1;
        }
        c.save();
        c.translate(92,0);
        tipper(c,tip,loaded);
        c.restore();
        if (dumping>=.62f && dumping<1.39f) {
            for (int i=0;i<5;i++) {
                float f=clamp((dumping-.62f-i*.045f)/.59f,0,1);
                rock(c,50-(37+6*i)*f, -52-11*i+(45+10*i)*f*f,i);
            }
        }
        float vx=bucketX+94, vy=bucketY+43;
        float reachArm=dist(vx,vy);
        if (reachArm>178) {
            vx*=178/reachArm;
            vy*=178/reachArm;
            reachArm=178;
        }
        float angle=(float)Math.atan2(vy,vx)-(float)Math.acos(
                clamp((reachArm*reachArm+86*86-93*93)/(172*reachArm),-1,1));
        c.translate(-94,0);
        excavator(c,86*cos(angle),-43+86*sin(angle),vx,vy-43,hauling,t);
        c.restore();
    }

    private static void rock(Canvas c,float x,float y,int n) {
        int color=n%2==0 ? 0xffb2754f : 0xffdb9962;
        poly(c,color,x-9,y+4,x-8,y-4,x-2,y-9,x+6,y-6,x+10,y+4);
        line(c,x-5,y-3,x-2,y-6,3,0xfff6c383);
    }

    private static void excavator(Canvas c,float ex,float ey,float bx,float by,
                                  boolean full,float time) {
        // Articulated boom, dipper and pivot pins.
        line(c,0,-43,ex,ey,18,0xffd98936);
        line(c,0,-45,ex,ey,13,YELLOW);
        line(c,ex,ey,bx,by,14,ORANGE);
        line(c,ex,ey,bx,by,8,YELLOW);
        line(c,ex+5,ey+3,mix(ex,bx,.68f)+5,mix(ey,by,.68f)+3,4,STEEL);
        circle(c,ex,ey,10,ORANGE);
        circle(c,ex,ey,5,TYRE);
        if (full) {
            rock(c,bx-10,by,1);
            rock(c,bx-19,by+3,2);
        }
        poly(c,TYRE,bx-31,by+3,bx-9,by+3,bx-4,by-8,bx+6,by-6,
                bx+7,by+7,bx-1,by+15,bx-21,by+15);
        line(c,bx-18,by+10,bx-5,by+10,3,STEEL);
        circle(c,bx,by,4,YELLOW);
        box(c,-46,-23,45,1,12,TYRE);
        for (int i=-1; i<2; i++) {
            circle(c,24*i,-11,9,STEEL);
            circle(c,24*i,-11,4,CREAM);
        }
        for (int i=-3; i<=3; i++) line(c,i*10,-1,i*10+2,-4,2,STEEL);
        box(c,-42,-56,14,-23,8,YELLOW);
        box(c,-35,-82,-1,-38,8,ORANGE);
        box(c,-31,-76,-5,-49,6,GLASS);
        line(c,-28,-70,-22,-70,3,WHITE);
        smile(c,-17,-62,8);
        box(c,-39,-84,1,-77,4,YELLOW);
        circle(c,0,-43,10,0xffe59336);
        circle(c,0,-43,6,TYRE);
        for (int i=0; i<3; i++) line(c,-35+i*6,-39,-35+i*6,-32,3,WOOD);
        circle(c,-26,-87,4,sin(time*4)>0 ? ORANGE : YELLOW);
    }

    private static void wheel(Canvas c,float x,float y) {
        circle(c,x,y,13,TYRE);
        circle(c,x,y,8,STEEL);
        circle(c,x,y,5,WHITE);
        circle(c,x,y,2,TYRE);
    }

    private static void tipper(Canvas c,float tip,boolean full) {
        box(c,-48,-27,55,-11,5,STEEL);
        box(c,12,-62,47,-19,7,0xff19af94);
        box(c,16,-57,43,-35,6,GLASS);
        smile(c,29,-46,7);
        box(c,13,-34,54,-17,6,GREEN);
        circle(c,48,-27,4,CREAM);
        box(c,8,-66,47,-60,3,LEAF);
        c.save();
        c.rotate(-58*tip,-48,-29);
        if (full) {
            for (int i=0; i<5; i++)
                rock(c,-41+10*i,-51+(i%2)*3,i);
            rock(c,-17,-60,1);
        }
        poly(c,ORANGE,-55,-51,6,-51,6,-27,-45,-27);
        line(c,-54,-52,6,-52,6,YELLOW);
        for (int i=0; i<4; i++) line(c,-43+12*i,-45,-38+12*i,-33,5,YELLOW);
        c.restore();
        wheel(c,-31,-12);
        wheel(c,1,-12);
        wheel(c,35,-12);
    }

    // Water follows the last touch briefly after release so even a very
    // short tap can put out a whole campfire.
    private final float[] fireX = new float[3], fireY = new float[3], heat = new float[3];
    private float truckX, fireSize, aimX, aimY, spray, garden;

    private void setCamp() {
        boolean wide = w >= h*1.08f;
        scale = wide ? Math.min(w*.32f/130,h/176) : Math.min(w*.60f/130,h*.28f/100);
        fireSize = Math.min(1.52f,w*(wide?.19f:.25f)/90);
        ground = h*(wide?.84f:.90f);
        truckX = wide?w*.18f:w*.5f;
        for (int i=0; i<3; i++) {
            fireX[i] = w*(wide?.43f+.22f*i:.18f+.32f*i);
            fireY[i] = h*(wide?(i==1?.52f:.77f):(i==1?.4f:.56f));
            heat[i] = 1;
        }
        garden = spray = 0;
        aimX = fireX[1];
        aimY = fireY[1]-35*fireSize;
    }

    private void camp(Canvas c,float dt) {
        sky(c,0xffbdeeff);
        oval(c,-w*.6f,h*.27f,w*.77f,h*.9f,0xff89d3ab);
        oval(c,w*.2f,h*.3f,w*1.35f,h*.8f,0xff81cda7);
        box(c,0,h*.38f,w,h,0,0xffb6e69c);
        tree(c,w*.08f,h*.4f,1);
        tree(c,w*.92f,h*.43f,1.19f);
        for (int i=1; i<19; i++) {
            float x=(i*137)%w, y=h*.46f+(i*73)%(.52f*h);
            oval(c,x-6,y-3,x+6,y+3,0xff9ada8c);
            if (i%2==0) {
                circle(c,x-1,y-5,4,WHITE);
                circle(c,x+3,y-5,2,YELLOW);
            }
        }
        if (!held) spray = Math.max(0,spray-dt);
        float sx=truckX-19*scale, sy=ground-69*scale;
        float tx=aimX, ty=aimY;
        boolean done=true;
        if (garden > 0) {
            garden-=dt;
            if (garden<=0) {
                for (int i=0; i<3; i++) heat[i] = 1;
            }
        }
        for (int i=0; i<3; i++) {
            float fx=fireX[i], fy=fireY[i]-35*fireSize;
            float d=dist(fx-aimX,fy-aimY);
            if (spray>0 && d<Math.max(52,54*fireSize) && garden<=0) {
                if (heat[i]>0) {
                    tx=mix(tx,fx,.5f);
                    ty=mix(ty,fy,.5f);
                    heat[i]=Math.max(0,heat[i]-dt*4);
                    if (heat[i]==0) {
                        host.pop(fx,fy,BLUE);
                        host.note(2+i*2);
                    }
                }
            }
            if (heat[i]>0) done=false;
            c.save();
            c.translate(fireX[i],fireY[i]);
            c.scale(fireSize,fireSize);
            campfire(c,heat[i],t+i*2);
            c.restore();
        }
        if (done && garden<=0) garden=4;
        float arc=clamp(Math.min(dist(sx-tx,sy-ty)*.27f,Math.min(sy,ty)*.7f),0,86);
        float angle=(float)Math.toDegrees(Math.atan2(ty-sy-4*arc,tx-sx));
        c.save();
        c.translate(truckX,ground);
        c.scale(scale,scale);
        oval(c,-67,-8,67,7,0x273e5542);
        engine(c,sin(t*4)>0);
        nozzle(c,angle);
        c.restore();

        if (spray>0) {
            float radius = 5*scale * clamp(spray*7,.3f,1);
            float px=sx+19*scale*cos((float)Math.toRadians(angle));
            float py=sy+19*scale*sin((float)Math.toRadians(angle));
            float ox=px, oy=py;
            for (int layer=0; layer<2; layer++) {
                float thickness = layer==0? 2*radius : radius;
                int color = layer==0?0xff2a9ae9:0xffaff4ff;
                px=ox;
                py=oy-layer;
                for (int i=1; i<=32; i++) {
                    float f=i/32f;
                    float x=mix(ox,tx,f), y=mix(oy,ty,f)-4*arc*f*(1-f)-layer;
                    line(c,px,py,x,y,thickness,color);
                    px=x;
                    py=y;
                }
            }
            for (int i=0; i<8; i++) {
                float f = (i*.125f+t*1.7f)%1;
                circle(c,mix(ox,tx,f),mix(oy,ty,f)-4*arc*f*(1-f),radius*.65f,WHITE);
                float a = i*2.4f;
                circle(c,tx+cos(a)*f*29,ty+sin(a)*f*25+f*f*10,
                        (1-f)*6+1,i%2==0?BLUE:WHITE);
            }
        }
    }

    private static void campfire(Canvas c,float hot,float time) {
        oval(c,-43,-6,43,7,0x29634231);
        line(c,-27,-4,26,-11,13,WOOD);
        line(c,-27,-12,26,-4,13,0xff935e3e);
        circle(c,26,-4,5,0xfff5c56b);
        circle(c,-27,-12,5,0xfff5c56b);
        if (hot>0) {
            c.save();
            c.translate(0,-10);
            c.scale(.62f+.38f*hot,hot*(1+.06f*sin(time*6)));
            c.rotate(3*sin(time*4));
            poly(c,0xfffe7847,-28,-19,-28,-47,-15,-37,-5,-70,8,-58,17,-35,27,-44,28,-17);
            oval(c,-28,-41,28,0,0xfffe7847);
            poly(c,ORANGE,-23,-15,-18,-40,-10,-28,2,-55,12,-32,21,-37,21,-11);
            oval(c,-23,-32,21,-1,ORANGE);
            poly(c,YELLOW,-12,-10,1,-36,12,-10);
            oval(c,-12,-20,12,-1,YELLOW);
            circle(c,13+5*sin(time*3),-62+4*cos(time*6),4,YELLOW);
            c.restore();
        } else {
            float x=4*sin(time*3);
            line(c,0,-8,x,-48,7,LEAF);
            oval(c,-23,-32,0,-15,LEAF);
            oval(c,0,-29,23,-12,LEAF);
            for (int i=0; i<6; i++) {
                float a=i*1.0472f;
                circle(c,x+17*cos(a),-50+17*sin(a),11,CREAM);
            }
            circle(c,x,-50,15,YELLOW);
            smile(c,x,-50,7);
        }
    }

    private static void nozzle(Canvas c,float angle) {
        c.save();
        c.translate(-19,-69);
        c.rotate(angle);
        line(c,0,0,18,0,12,TYRE);
        box(c,13,-8,22,8,3,BLUE);
        circle(c,0,0,9,ORANGE);
        circle(c,0,0,4,CREAM);
        c.restore();
    }

    private static void engine(Canvas c,boolean lit) {
        box(c,-61,-49,59,-13,9,0xffd84049);
        box(c,-61,-55,11,-18,7,RED);
        box(c,9,-65,52,-18,8,RED);
        box(c,14,-60,47,-35,7,GLASS);
        line(c,19,-55,25,-55,3,WHITE);
        smile(c,32,-46,8);
        box(c,-60,-30,55,-23,2,CREAM);
        box(c,48,-39,60,-20,5,RED);
        circle(c,54,-32,4,YELLOW);
        box(c,-62,-19,63,-12,3,STEEL);
        box(c,-25,-71,-12,-55,4,STEEL);
        for (int i=0; i<6; i++)
            line(c,-51+10*i,-60,-51+10*i,-52,4,WHITE);
        line(c,-57,-60,5,-60,4,TYRE);
        line(c,-57,-52,5,-52,4,TYRE);
        box(c,25,-75,40,-65,5,lit?BLUE:GLASS);
        line(c,23,-65,42,-65,4,TYRE);
        box(c,-52,-46,-18,-24,4,CREAM);
        for (int i=0; i<3; i++) line(c,-47,-41+6*i,-23,-41+6*i,3,STEEL);
        circle(c,-1,-34,12,TYRE);
        circle(c,-1,-34,8,CREAM);
        circle(c,-1,-34,4,ORANGE);
        wheel(c,-39,-12);
        wheel(c,37,-12);
    }
}
