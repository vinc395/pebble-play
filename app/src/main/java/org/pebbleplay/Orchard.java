package org.pebbleplay;

import android.graphics.Canvas;
import android.view.MotionEvent;
import static org.pebbleplay.Art.*;

/** Three matching games, a four-piece picture puzzle, and a counting garden. */
final class Orchard extends Scene {
    private static final int FEED = 1, FRUIT = 4, SHAPES = 13, PUZZLE = 14, COUNT = 15;
    private static final int LEAF = 0xff278c6e, STEM = 0xff437765, HONEY = 0xffe78d47;
    private static final int BROWN = 0xff955538, BUTTER = 0xffffe3a1, CLOUD = 0xfff8fffb;
    private static final int[] COLORS = {YELLOW, RED, BLUE, GREEN, PURPLE, ORANGE};
    private static final String[] NAMES = {"yellow", "red", "blue", "green", "purple", "orange"};
    private static final int[] FRUITS = {RED, GREEN, PURPLE};
    private static final int[] FOODS = {ORANGE, YELLOW, BLUE};
    private static final int[] PIECES = {RED, BLUE, GREEN, PURPLE};
    private final float[] sourceX = new float[10], sourceY = new float[10];
    private final float[] goalX = new float[4], goalY = new float[4];
    private final float[] fromX = new float[4], fromY = new float[4];
    private final float[] placed = new float[10];
    private final int[] digits = new int[10];
    private int round, finished, spoken, held = -1, selected = -1, pressed = -1;
    private float size, boardX, boardY, downX, downY, dragX, dragY, last, completed;
    private boolean moved, repeat;
    private final int total;

    Orchard(Host host, int id) {
        super(host, id);
        total = id == PUZZLE ? 4 : (id == COUNT ? 10 : 3);
        reset();
    }

    private void reset() {
        finished = spoken = 0;
        pressed = held = selected = -1;
        for (int i = 0; i < total; i++) {
            placed[i] = -1;
            digits[i] = 0;
        }
        last = t;
    }

    @Override void resize() {
        if (w <= 0 || h <= 0) return;
        held = pressed = -1;
        boolean tall = h > w;
        float length = Math.min(680, Math.max(w,h));
        float shortSide = Math.min(w,h);
        if (id == COUNT) {
            // Reserve space for the counting cloud along the short edge.
            boolean staggered = h > .75f*w && h < 1.56f*w;
            int cols = staggered ? 4 : tall ? 2 : 5;
            int rows = staggered ? 3 : 10 / cols;
            float aw = tall ? w : length, ah = tall ? length : h;
            float cellX = aw * .94f / cols;
            float cellY = ah * (tall ? .77f : .68f) / rows;
            size = Math.min(cellX, cellY) * .96f;
            for (int i = 0; i < 10; i++) {
                int row = staggered ? (i<3 ? 0 : i<7 ? 1 : 2) : i/cols;
                float col = staggered ? (i<3 ? i-1 : i<7 ? i-4.5f : i-8)
                        : (i % cols) - (cols-1)*.5f;
                sourceX[i] = w/2 + col*cellX;
                sourceY[i] = h/2 + ah * (tall ? .087f : .135f)
                        + (row - (rows-1)*.5f) * cellY;
            }
            boardX = w/2;
            boardY = h/2 - ah * (tall ? .387f : .35f);
            return;
        }
        if (id == PUZZLE) {
            size = Math.min(shortSide * .404f, length * .215f);
            boardX = w/2 - (tall ? 0 : length*.247f);
            boardY = h/2 - (tall ? length*.247f : 0);
            for (int i = 0; i < 4; i++) {
                goalX[i] = boardX + (i%2 - .5f)*size;
                goalY[i] = boardY + (i/2 - .5f)*size;
                int j = (i + 1 + round%3)%4;
                sourceX[i] = w - boardX + (j%2 - .5f)*size*1.1f;
                sourceY[i] = h - boardY + (j/2 - .5f)*size*1.1f;
            }
        } else {
            size = Math.min(shortSide*.416f, length*.301f);
            for (int i = 0; i < 3; i++) {
                int j = (i + 1 + round%2)%3;
                goalX[i] = tall ? .258f*w : w/2 + (i-1)*length*.317f;
                goalY[i] = tall ? h/2 + (i-1)*length*.317f : .265f*h;
                sourceX[i] = tall ? .751f*w : w/2 + (j-1)*length*.317f;
                sourceY[i] = tall ? h/2 + (j-1)*length*.317f : .752f*h;
            }
        }
        // Preserve the solution across rotation without flying from old coordinates.
        for (int i = 0; i < total; i++) {
            fromX[i] = goalX[i];
            fromY[i] = goalY[i];
        }
    }

    private int kind(int i) {
        return (i + round * (id == SHAPES ? 3 : 1)) % (id == SHAPES ? 6 : 3);
    }

    private int tint(int i) {
        if (id == PUZZLE) return PIECES[i];
        if (id == SHAPES) return COLORS[kind(i)];
        return (id == FEED ? FOODS : FRUITS)[kind(i)];
    }

    private static float wave(float angle) { return (float)Math.sin(angle); }

    private static void local(Canvas c, float x, float y, float scale) {
        c.save();
        c.translate(x,y);
        c.scale(scale,scale);
    }

    @Override void draw(Canvas c, float dt) {
        if (finished == total && id != COUNT && t-completed > 2) {
            round++;
            reset();
            resize();
        }
        scenery(c);
        if (id == COUNT) {
            garden(c);
            return;
        }
        if (id == PUZZLE) {
            float d = size*1.065f;
            box(c,boardX-d,boardY-d+6,boardX+d,boardY+d+6,d*.112f,0xff9ac9c1);
            box(c,boardX-d,boardY-d,boardX+d,boardY+d,d*.112f,CLOUD);
            local(c,boardX,boardY,size/100);
            picture(c,round);
            box(c,-100,-100,100,100,8,0xbfffffff);
            line(c,-100,0,100,0,3,WHITE);
            line(c,0,-100,0,100,3,WHITE);
            c.restore();
        }
        for (int i = 0; i < total; i++) {
            float age = placed[i] < 0 ? -1 : t-placed[i];
            boolean done = age >= .26f;
            float hop = done ? Math.max(0,1-(age-.26f)*1.7f) : 0;
            float bounce = wave(hop*3.142f);
            float x = goalX[i], y = goalY[i] - (id == PUZZLE ? 0 : size*.08f*bounce);
            local(c,x,y,size/100);
            if (selected == i) {
                float pulse = 50 + wave(t*6)*1.6f;
                if (id == PUZZLE) {
                    box(c,-49,-49,49,49,8,alpha(tint(i),100));
                } else {
                    circle(c,0,0,pulse+3,alpha(WHITE,220));
                    circle(c,0,0,pulse,alpha(tint(i),97));
                }
            }
            int k = kind(i);
            if (id == FEED) {
                oval(c,-42,32,42,46,0x2450846e);
                c.translate(0,1.6f*wave(t*2+i));
                animal(c,k,done,selected==i && held>=0);
                if (!done) {
                    local(c,30,-29,.43f);
                    circle(c,0,4,48,0x20603636);
                    circle(c,0,0,48,WHITE);
                    food(c,k);
                    c.restore();
                }
            } else if (id == FRUIT) {
                oval(c,-44,31,44,46,0x26593023);
                basket(c,k,done);
            } else if (id == SHAPES) {
                if (done) c.scale(1+bounce*.09f,1+bounce*.09f);
                shape(c,k,done);
            } else if (done) {
                tile(c,round,i,true);
            } else {
                pin(c,tint(i));
            }
            if (done && bounce > 0 && id != PUZZLE) {
                local(c,27,-31-(1-hop)*19,bounce*.28f);
                silhouette(c,1,PINK);
                c.restore();
            }
            c.restore();
        }
        int hint = selected;
        if (hint < 0 && t-last > 2.8f && (t-last)%5 < 2.2f) {
            for (int i=0; i<total; i++) if (placed[i] < 0) { hint=i; break; }
        }
        if (hint >= 0) {
            float x = held == hint ? dragX : sourceX[hint];
            float y = held == hint ? dragY : sourceY[hint];
            for (int j=0; j<8; j++) {
                float p = ((t*1.1f+j*.125f)%1);
                if (p < .15f || p > .84f) continue;
                float xx = x + p*(goalX[hint]-x), yy = y + p*(goalY[hint]-y);
                circle(c,xx,yy,size*.037f,WHITE);
                circle(c,xx,yy,size*.024f,tint(hint));
            }
        }
        for (int i=0; i<total; i++) {
            if (held==i || placed[i]>=0) continue;
            float bob = wave(t*2+i*2)*size*.015f;
            loose(c,i,sourceX[i],sourceY[i]+bob,selected==i ? 1.07f : 1);
        }
        for (int i=0; i<total; i++) {
            if (placed[i]<0 || t-placed[i]>=.26f) continue;
            float p = (t-placed[i])/.26f;
            float lift = wave(p*3.142f);
            loose(c,i,fromX[i]+p*(goalX[i]-fromX[i]),
                    fromY[i]+p*(goalY[i]-fromY[i])-size*.15f*lift,
                    id==PUZZLE ? 1 : (1+lift*.12f-p*.34f));
        }
        if (held>=0) loose(c,held,dragX,dragY,1.09f);
    }

    private void loose(Canvas c, int i, float x, float y, float scale) {
        local(c,x,y,size*scale/100);
        if (id == PUZZLE) {
            tile(c,round,i,false);
        } else {
            oval(c,-35,32,35,45,0x2555353b);
            if (id != SHAPES) {
                circle(c,0,2,43,0xffebd4ac);
                circle(c,0,-1,43,WHITE);
                circle(c,0,-1,37,0xfffff5e2);
                c.scale(.83f,.83f);
            }
            if (id == FEED) food(c,kind(i));
            else if (id == FRUIT) fruit(c,kind(i));
            else shape(c,kind(i),true);
        }
        c.restore();
    }

    private int hit(float x, float y, boolean goal) {
        float best = id==PUZZLE ? size*.57f : size*.56f;
        int pick = -1;
        for (int i=0; i<total; i++) {
            if (placed[i]>=0) continue;
            float dx = x-(goal ? goalX : sourceX)[i];
            float dy = y-(goal ? goalY : sourceY)[i];
            float d = Math.max(Math.abs(dx),Math.abs(dy));
            if (d<best) { pick=i; best=d; }
        }
        return pick;
    }

    private void place(int i, float x, float y) {
        fromX[i]=x;
        fromY[i]=y;
        placed[i]=t;
        selected=-1;
        host.pop(goalX[i],goalY[i],tint(i));
        host.note(2+finished);
        if (id==SHAPES) host.say(NAMES[kind(i)]);
        if (++finished==total) completed=t;
    }

    @Override void touch(int action, float x, float y, float pressure, int tool) {
        if (id == COUNT) {
            countTouch(action,x,y);
            return;
        }
        if (action==MotionEvent.ACTION_CANCEL) {
            held=pressed=selected=-1;
            return;
        }
        if (action==MotionEvent.ACTION_DOWN) {
            downX=x;
            downY=y;
            moved=false;
            last=t;
            held=hit(x,y,false);
            pressed=held>=0 ? held : hit(x,y,true);
            repeat=pressed>=0 && pressed==selected;
            selected=pressed;
            if (held>=0) {
                dragX=sourceX[held];
                dragY=sourceY[held];
            }
            return;
        }
        if (pressed<0) return;
        if (Math.abs(x-downX)+Math.abs(y-downY)>size*.16f) moved=true;
        if (held>=0 && moved) {
            dragX=clamp(x,size*.32f,w-size*.32f);
            dragY=clamp(y-size*.12f,size*.32f,h-size*.32f);
        }
        if (action==MotionEvent.ACTION_UP) {
            int i=pressed;
            boolean drop=held>=0 && (hit(x,y,true)==i || hit(dragX,dragY,true)==i);
            if (drop || (repeat && !moved)) {
                place(i,drop ? dragX : sourceX[i],drop ? dragY : sourceY[i]);
            } else if (moved && held<0 && hit(x,y,false)==i) {
                place(i,sourceX[i],sourceY[i]);
            }
            held=pressed=-1;
            last=t;
        }
    }

    private static void cloud(Canvas c, float x, float y, float scale) {
        local(c,x,y,scale);
        circle(c,-23,2,17,CLOUD);
        circle(c,0,-7,23,CLOUD);
        circle(c,23,0,19,CLOUD);
        box(c,-40,2,42,19,9,CLOUD);
        c.restore();
    }

    private void scenery(Canvas c) {
        int sky = id==PUZZLE ? 0xffdee0ff : (id==SHAPES ? 0xffffe3d8 : 0xffb7ebfa);
        int far = id==SHAPES || id==PUZZLE ? 0xfff7d7be : 0xffb5e6bf;
        int near = id==SHAPES || id==PUZZLE ? 0xffffefd6 : 0xffddf5c5;
        c.drawColor(sky);
        float drift=wave(.23f*t)*20;
        cloud(c,w*.08f+drift,h*.15f,.81f);
        cloud(c,w*.84f-drift,h*.11f,.67f);
        cloud(c,w*.48f-drift,h*.28f,.45f);
        oval(c,-w*.4f,h*.27f,w*.78f,h*1.24f,far);
        oval(c,w*.4f,h*.33f,w*1.48f,h*1.31f,far);
        oval(c,-w*.42f,h*.49f,w*1.12f,h*1.6f,near);
        oval(c,-w*.21f,h*.44f,w*1.77f,h*1.52f,near);
        // Tiny wildflowers and grass tufts at the edge leave the central area clear.
        for (int i=0; i<15; i++) {
            float x=w*((i*47%100)/100f), y=h*(.51f+(i*19%48)/100f);
            if (i%3==0) {
                circle(c,x-3,y,3,WHITE);
                circle(c,x+3,y,3,WHITE);
                circle(c,x,y-3,3,WHITE);
                circle(c,x,y+3,3,WHITE);
                circle(c,x,y,2,YELLOW);
            } else {
                line(c,x,y,x-3,y-4,2.7f,alpha(STEM,48));
                line(c,x+1,y,x+3,y-5,2.7f,alpha(STEM,48));
            }
        }
    }

    private static void animal(Canvas c, int k, boolean happy, boolean hungry) {
        // Rabbit, monkey, ginger cat. Eyes follow a shared expression vocabulary.
        int fur = k==0 ? WHITE : (k==1 ? 0xffab623c : 0xffffa455);
        int shade = k==0 ? 0xffd8e8ef : (k==1 ? 0xff874933 : 0xffed8046);
        int muzzle = k==1 ? 0xffffd6a1 : 0xfffff5de;
        for (int side=-1; side<=1; side+=2) {
            c.save();
            c.scale(side,1);
            if (k==0) {
                line(c,12,-2,19,-34,23,shade);
                line(c,12,-3,18,-36,21,fur);
                line(c,13,-6,18,-34,10,0xffffa8c5);
            } else if (k==1) {
                circle(c,33,5,16,fur);
                circle(c,34,5,10,0xffffab87);
            } else {
                poly(c,shade,9,-13,31,-34,38,1);
                line(c,28,-28,31,-29,9,shade);
                poly(c,0xffffafa1,16,-10,30,-27,34,-3);
            }
            c.restore();
        }
        oval(c,-38,-17,38,41,shade);
        oval(c,-38,-20,38,38,fur);
        if (k==1) {
            circle(c,-12,-17,9,fur);
            circle(c,0,-19,10,fur);
            oval(c,-30,-11,3,24,muzzle);
            oval(c,-3,-11,30,24,muzzle);
            oval(c,-29,2,29,36,muzzle);
        } else if (k==2) {
            for (int i=-1; i<=1; i++) line(c,9*i,-15,8*i,-9-i*i*3,5,0xffcc603a);
            oval(c,-20,11,20,35,muzzle);
        }
        for (int side=-1; side<=1; side+=2) {
            int x=side*14;
            oval(c,x*1.63f-5,12,x*1.63f+5,18,0xffff9c9d);
            if (happy) {
                line(c,x-4,8,x,5,3.4f,INK);
                line(c,x,5,x+4,8,3.4f,INK);
            } else {
                oval(c,x-4,2,x+4,12,INK);
                circle(c,x-1,5,1.6f,WHITE);
            }
            if (k==2) {
                line(c,23*side,20,41*side,17,1.7f,BROWN);
                line(c,24*side,23,40*side,25,1.7f,BROWN);
            }
        }
        if (k!=1) {
            oval(c,-4,10,4,15,k==0 ? 0xffe57382 : BROWN);
            circle(c,0,14,2,k==0 ? 0xffe57382 : BROWN);
        }
        if (happy || hungry) {
            oval(c,-8,17,8,30,INK);
            oval(c,-5,23,5,29,RED);
        } else {
            line(c,-5,19,0,22,2.7f,INK);
            line(c,0,22,5,19,2.7f,INK);
        }
        for (int s=-1; s<=1; s+=2) {
            circle(c,23*s,35,9,shade);
            circle(c,23*s,33,8,k==1 ? muzzle : fur);
        }
    }

    private static void food(Canvas c, int k) {
        if (k==0) {
            // Carrot
            c.save();
            c.rotate(32);
            line(c,-1,-14,-13,-34,9,LEAF);
            line(c,1,-14,14,-34,9,LEAF);
            line(c,0,-15,0,-44,11,GREEN);
            poly(c,HONEY,-20,-5,20,-5,4,37,-3,37);
            circle(c,0,36,4,HONEY);
            poly(c,ORANGE,-20,-6,17,-9,0,37,-3,36);
            oval(c,-20,-23,20,7,ORANGE);
            line(c,-15,6,-2,6,4,0xffe47530);
            line(c,9,16,3,16,4,0xffe47530);
            line(c,-10,-12,-5,-15,5,BUTTER);
            c.restore();
        } else if (k==1) {
            // Banana
            line(c,23,-19,26,-35,11,0xffae8128);
            line(c,22,-18,25,-32,8,0xffb0ce57);
            poly(c,HONEY,-40,12,-21,15,-4,12,8,3,17,-19,31,-21,
                    34,-8,32,7,24,22,11,31,-7,34,-23,29,-36,20);
            poly(c,YELLOW,-40,12,-20,10,-5,6,6,-2,16,-20,30,-22,
                    31,-9,26,8,14,21,-3,27,-22,25,-36,18);
            line(c,-38,12,-36,16,6,BROWN);
            line(c,19,-9,14,1,5,0xfffff195);
            line(c,14,1,5,9,5,0xfffff195);
        } else {
            // Fish
            poly(c,0xff3c84cc,-7,-11,-10,-29,15,-15);
            poly(c,0xff3c84cc,-13,1,-39,-19,-36,1,-39,21);
            oval(c,-27,-21,39,22,BLUE);
            oval(c,-19,4,32,20,0xff86dfff);
            oval(c,-16,-5,3,7,0xff347dcc);
            circle(c,20,-4,8,WHITE);
            circle(c,22,-4,4,INK);
            line(c,2,-12,8,-13,4,0xffa0e4ff);
            circle(c,39,-25,5,0xff7cdbfd);
        }
    }

    private static void leaf(Canvas c, float x, float y, int color) {
        local(c,x,y,1);
        c.rotate(-30);
        oval(c,-12,-6,12,6,color);
        c.restore();
    }

    private static void fruit(Canvas c, int k) {
        line(c,0,-12,3,-36,6,BROWN);
        leaf(c,11,-33,LEAF);
        if (k==0) {
            oval(c,-34,-24,9,34,0xffde4359);
            oval(c,-9,-24,34,34,0xffde4359);
            oval(c,-34,-24,7,29,RED);
            oval(c,-10,-24,33,29,RED);
            line(c,-23,-6,-18,-13,6,0xffffc1ae);
        } else if (k==1) {
            oval(c,-17,-27,17,18,GREEN);
            oval(c,-29,-7,29,39,LEAF);
            oval(c,-29,-10,29,34,GREEN);
            line(c,-17,10,-14,4,5,0xffc1f9bc);
        } else {
            for (int i=0; i<3; i++) {
                for (int j=0; j<=i; j++) {
                    float x=(j-i*.5f)*22, y=26-i*20;
                    circle(c,x,y,14,0xff7147bd);
                    circle(c,x,y-2,12.5f,PURPLE);
                    circle(c,x-4,y-6,3.2f,0xffd4beff);
                }
            }
            leaf(c,-10,-30,GREEN);
        }
    }

    private static void basket(Canvas c, int k, boolean full) {
        int col=FRUITS[k];
        // Nested ovals form a wicker handle with the contents layered in front.
        oval(c,-34,-39,34,24,0xffbf743e);
        oval(c,-28,-33,28,19,0xffffe7b9);
        oval(c,-42,-11,42,10,BROWN);
        if (full) {
            local(c,0,-20,.74f);
            fruit(c,k);
            c.restore();
        }
        box(c,-38,-1,38,38,12,0xffb66535);
        box(c,-38,-4,38,33,12,0xffe99b4d);
        for (int i=-2; i<=2; i++) line(c,i*13,3,i*12,29,6,0xffffc775);
        line(c,-35,13,35,13,4,0xffdb8748);
        line(c,-33,24,33,24,4,0xffdb8748);
        box(c,-44,-7,44,6,6,col);
        line(c,-36,-3,-23,-3,2.8f,alpha(WHITE,165));
        circle(c,0,14,22,col);
        circle(c,0,14,18,WHITE);
        local(c,0,14,.38f);
        fruit(c,k);
        c.restore();
    }

    private static void silhouette(Canvas c, int k, int color) {
        switch (k) {
            case 0:
                circle(c,0,0,38,color);
                break;
            case 1:
                circle(c,-17,-11,23,color);
                circle(c,17,-11,23,color);
                poly(c,color,-36,2,0,-12,36,2,4,36,-4,36);
                circle(c,0,34,5,color);
                break;
            case 2:
                box(c,-35,-35,35,35,10,color);
                break;
            case 3:
                poly(c,color,-6,-35,6,-35,41,24,35,34,-35,34,-41,24);
                line(c,-34,27,0,-31,14,color);
                line(c,34,27,0,-31,14,color);
                break;
            case 4:
                poly(c,color,-3,-40,3,-40,14,-16,40,-12,42,-7,23,10,
                        27,34,22,38,0,26,-22,38,-27,34,-23,10,-42,-7,-40,-12,-14,-16);
                break;
            default:
                poly(c,color,-37,-19,0,-41,37,-19,37,19,0,41,-37,19);
        }
    }

    // Use opaque blends so overlapping pieces of a silhouette stay one shade.
    private static int mix(int a, int b, int percent) {
        int color=0xff000000;
        for (int shift=0; shift<=16; shift+=8) {
            int x=(a>>shift)&255, y=(b>>shift)&255;
            color |= ((x*(100-percent)+y*percent)/100)<<shift;
        }
        return color;
    }

    private static void shape(Canvas c, int k, boolean solid) {
        int col=COLORS[k];
        if (!solid) {
            local(c,0,0,1.12f);
            silhouette(c,k,WHITE);
            c.restore();
            silhouette(c,k,col);
            local(c,0,0,.84f);
            silhouette(c,k,mix(WHITE,col,31));
            c.restore();
        } else {
            local(c,0,4,1);
            silhouette(c,k,mix(col,INK,22));
            c.restore();
            silhouette(c,k,col);
            float offset = k==3 ? 10 : 0;
            smile(c,0,offset,k==4 || k==3 ? 15 : 20);
            float x=k==3 || k==4 ? -3 : -20;
            line(c,x,-18,x+6,-22,5,alpha(WHITE,163));
        }
    }

    private static void pin(Canvas c, int col) {
        circle(c,-37,-37,9,WHITE);
        circle(c,-37,-37,6,col);
    }

    private static void tile(Canvas c, int n, int i, boolean fixed) {
        if (!fixed) {
            box(c,-50,-47,50,53,8,0x36684761);
            box(c,-50,-50,50,50,8,WHITE);
            c.scale(.916f,.916f);
        }
        c.save();
        c.clipRect(-50,-50,50,50);
        c.translate(50-i%2*100,50-i/2*100);
        picture(c,n);
        c.restore();
        if (!fixed) pin(c,PIECES[i]);
    }

    /** One 200-unit postcard for both the guide and its four clipped pieces. */
    private static void picture(Canvas c, int n) {
        if (n%3==0) {
            // A young fox between flowers.
            box(c,-100,-100,100,100,9,0xff99e3c7);
            circle(c,65,-68,19,0xffffd978);
            cloud(c,-52,-71,.55f);
            oval(c,-99,27,99,99,0xff5eba95);
            oval(c,-62,9,62,99,0xffde7c44);
            oval(c,-40,43,40,99,0xffffecc1);
            poly(c,0xffcd612e,-68,-1,-70,-77,-19,-43);
            poly(c,0xffcd612e,68,-1,70,-77,19,-43);
            poly(c,0xffffc595,-62,-9,-63,-61,-29,-38);
            poly(c,0xffffc595,62,-9,63,-61,29,-38);
            oval(c,-75,-56,75,61,ORANGE);
            poly(c,ORANGE,-68,-14,-91,16,-59,40,59,40,91,16,68,-14);
            oval(c,-72,6,72,62,0xfffff3d6);
            poly(c,ORANGE,-65,-6,65,-6,0,27);
            for (int s=-1; s<=1; s+=2) {
                circle(c,33*s,-2,8,INK);
                circle(c,33*s-2,-4,3,WHITE);
                circle(c,46*s,13,7,0xffffa88b);
                line(c,0,33,8*s,39,4,BROWN);
                line(c,8*s,39,15*s,35,4,BROWN);
            }
            oval(c,-11,18,11,31,INK);
            circle(c,0,27,6,INK);
            local(c,-69,65,.62f);
            flower(c,YELLOW);
            c.restore();
            local(c,66,73,.58f);
            flower(c,PINK);
            c.restore();
        } else {
            // Two different days on the water.
            box(c,-100,-100,100,100,9,n%3==1 ? 0xff9bdffc : 0xffffd69f);
            circle(c,-66,-63,23,n%3==1 ? YELLOW : 0xffff9e60);
            cloud(c,55,-69,.7f);
            box(c,-100,21,100,100,8,0xff3b9fdc);
            if (n%3==1) {
                line(c,0,-80,0,29,6,BROWN);
                poly(c,RED,0,-82,32,-73,0,-61);
                poly(c,WHITE,-8,-67,-8,8,-71,8);
                poly(c,YELLOW,7,-49,7,8,64,8);
                poly(c,RED,-82,15,82,15,56,63,-56,63);
                line(c,-79,17,79,17,8,0xffaf4743);
                for (int i=-1; i<=1; i++) {
                    circle(c,i*35,36,10,WHITE);
                    circle(c,i*35,36,7,INK);
                }
            } else {
                line(c,12,-25,1,-62,7,0xff79c6f1);
                line(c,11,-23,26,-58,7,0xff79c6f1);
                circle(c,0,-64,8,0xff79c6f1);
                circle(c,28,-60,8,0xff79c6f1);
                circle(c,48,-46,6,0xff79c6f1);
                poly(c,0xff6073ce,-22,62,-75,40,-74,3,-21,25);
                oval(c,-94,-21,-65,16,0xff6073ce);
                oval(c,-73,-21,-44,16,0xff6073ce);
                oval(c,-45,-36,85,69,0xff6073ce);
                oval(c,-28,31,77,72,0xffe0f8ff);
                oval(c,-44,15,0,44,0xff5360aa);
                circle(c,48,7,8,INK);
                circle(c,46,5,3,WHITE);
                oval(c,26,17,46,27,PINK);
                line(c,60,23,66,27,4,INK);
                line(c,66,27,75,22,4,INK);
            }
            for(int j=0; j<4; j++) {
                float x=-75+50*j;
                oval(c,x-25,52+7*(j%2),x+25,95,0xff7fdbf6);
            }
            box(c,-100,73,100,100,8,0xff7fdbf6);
            line(c,-76,78,-54,78,5,WHITE);
            line(c,39,84,64,84,5,WHITE);
        }
    }

    private static void flower(Canvas c, int color) {
        c.save();
        for (int i=0; i<8; i++) {
            circle(c,0,-27,14,color);
            oval(c,-4,-38,4,-34,alpha(WHITE,119));
            c.rotate(45);
        }
        c.restore();
        circle(c,0,1,23,alpha(BROWN,80));
        circle(c,0,0,22,0xffffdf70);
        smile(c,0,0,15);
    }

    private void garden(Canvas c) {
        float cloudSize=Math.min(1.65f, h/309f);
        local(c,boardX,boardY,cloudSize);
        circle(c,-29,-17,18,YELLOW);
        circle(c,-33,-24,5,0xffffea94);
        cloud(c,0,5,1.26f);
        if (finished==0) smile(c,0,2,23);
        else text(c,Integer.toString(spoken),0,3,44,INK);
        c.restore();
        for (int i=0; i<10; i++) {
            int color=COLORS[(i+round)%6];
            local(c,sourceX[i],sourceY[i],size/100);
            oval(c,-37,33,37,46,0x2756865e);
            circle(c,0,-2,43,alpha(WHITE,130));
            line(c,0,6,0,37,7,LEAF);
            leaf(c,11,30,LEAF);
            c.save();
            c.scale(-1,1);
            leaf(c,10,34,GREEN);
            c.restore();
            c.translate(0,-6);
            c.rotate(4*wave(i*2+t*1.7f));
            if (placed[i]>=0) {
                float scale=.91f+.13f*wave(clamp((t-placed[i])*8,0,3.142f));
                c.scale(scale,scale);
                flower(c,color);
            } else {
                float pulse = 1+Math.max(0,wave(t*2-i*.67f))*.065f;
                c.scale(pulse,pulse);
                oval(c,-23,-21,23,25,color);
                circle(c,-14,-13,12,color);
                circle(c,14,-13,12,color);
                circle(c,0,-20,12,color);
                line(c,-16,-16,-13,-19,4,alpha(WHITE,145));
                smile(c,0,1,16);
                leaf(c,10,24,GREEN);
                c.save();
                c.scale(-1,1);
                leaf(c,10,24,LEAF);
                c.restore();
            }
            c.restore();
        }
    }

    private void countTouch(int action, float x, float y) {
        boolean start=action==MotionEvent.ACTION_DOWN;
        if (!start && action!=MotionEvent.ACTION_MOVE) return;
        if (finished==10 && (!start || t-completed<.65f)) return;
        if (start && Math.abs(x-boardX)<86 && Math.abs(y-boardY)<size*.5f) {
            if (finished==10) {
                round++;
                reset();
            } else if (finished>0) host.say(Integer.toString(spoken));
            return;
        }
        int i=-1;
        float nearest=size*.62f;
        for (int j=0; j<10; j++) {
            float dx=x-sourceX[j], dy=y-sourceY[j];
            float d=(float)Math.sqrt(dx*dx+dy*dy);
            if (d<nearest) { nearest=d; i=j; }
        }
        if (i<0) return;
        if (finished==10) {
            round++;
            reset();
        }
        if (digits[i]>0 && !start) return;
        if (digits[i]==0) {
            digits[i]=++finished;
            if (finished==10) completed=t;
        }
        placed[i]=t;
        host.pop(sourceX[i],sourceY[i],COLORS[(i+round)%6]);
        spoken=digits[i];
        host.note((spoken-1)%8);
        host.say(Integer.toString(spoken));
    }

    static void icon(Canvas c, int id) {
        if (id==FEED) {
            local(c,-7,-2,.95f);
            animal(c,0,false,true);
            c.restore();
            local(c,25,18,.68f);
            c.rotate(-17);
            food(c,0);
            c.restore();
        } else if (id==FRUIT) {
            local(c,0,2,1);
            local(c,21,-14,.55f);
            fruit(c,2);
            c.restore();
            local(c,-22,-15,.62f);
            fruit(c,1);
            c.restore();
            basket(c,0,true);
            c.restore();
        } else if (id==SHAPES) {
            local(c,-23,-17,.61f);
            c.rotate(-12);
            shape(c,2,true);
            c.restore();
            local(c,22,-13,.6f);
            c.rotate(10);
            shape(c,1,true);
            c.restore();
            local(c,-1,18,.69f);
            shape(c,4,true);
            c.restore();
        } else if (id==PUZZLE) {
            for (int i=0; i<4; i++) {
                local(c,(i%2-.5f)*43,(i/2-.5f)*43,.42f);
                if (i==1) {
                    c.translate(7,-7);
                    c.rotate(10);
                }
                box(c,-53,-48,53,56,9,0x365d4778);
                box(c,-52,-52,52,52,9,WHITE);
                c.scale(.95f,.95f);
                tile(c,0,i,true);
                c.restore();
            }
        } else if (id==COUNT) {
            local(c,-11,-4,.93f);
            flower(c,RED);
            c.restore();
            circle(c,23,21,26,WHITE);
            circle(c,23,21,22,BLUE);
            text(c,"3",23,21,31,WHITE);
        }
    }
}
