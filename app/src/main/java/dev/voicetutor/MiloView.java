package dev.voicetutor;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Milo is drawn at the device's resolution. Only visible characters request frames. */
final class MiloView extends View {
    enum Mood {
        IDLE,
        WAVE,
        LISTEN,
        THINK,
        TALK,
        CHEER,
        HINT
    }

    private static final int FOREST = 0xff12493e,
            GREEN = 0xff216758,
            CREAM = 0xfffff7e4,
            ORANGE = 0xffed663e,
            GOLD = 0xffffb647,
            INK = 0xff142a28;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private final boolean landscape;
    private final boolean dark;
    private Mood mood;
    private long start;
    private float audio = -1;

    public MiloView(Context context) {
        this(context, Mood.IDLE, false, false);
    }

    MiloView(Context context, Mood mood, boolean landscape, boolean dark) {
        super(context);
        this.landscape = landscape;
        this.dark = dark;
        pose(mood);
        setOnClickListener(
                v -> {
                    if (this.mood == Mood.IDLE || this.mood == Mood.WAVE) pose(Mood.WAVE);
                });
        setContentDescription("Milo, tu búho tutor");
    }

    void pose(Mood next) {
        mood = next;
        audio = -1;
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    void meter(int value) {
        audio = Math.max(0f, Math.min(1f, value / 24f));
        invalidate();
    }

    private void oval(Canvas c, int color, float x, float y, float w, float h) {
        p.setColor(color);
        c.drawOval(x - w, y - h, x + w, y + h, p);
    }

    private void rect(Canvas c, int color, float x, float y, float w, float h, float r) {
        p.setColor(color);
        c.drawRoundRect(x, y, x + w, y + h, r, r, p);
    }

    private void line(Canvas c, int color, float x, float y, float xx, float yy, float size) {
        p.setStrokeWidth(size);
        p.setColor(color);
        c.drawLine(x, y, xx, yy, p);
    }

    private void triangle(
            Canvas c, int color, float x, float y, float a, float b, float m, float n) {
        path.rewind();
        path.moveTo(x, y);
        path.lineTo(a, b);
        path.lineTo(m, n);
        path.close();
        p.setColor(color);
        c.drawPath(path, p);
    }

    private void arc(
            Canvas c,
            int color,
            float x,
            float y,
            float w,
            float h,
            float from,
            float sweep,
            float thickness) {
        box.set(x - w, y - h, x + w, y + h);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(thickness);
        c.drawArc(box, from, sweep, false, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void valley(Canvas c, float t) {
        c.save();
        float w = getWidth(), h = getHeight();
        c.scale(w / 320, h / 142);
        c.drawColor(dark ? 0xff0e2929 : 0xffffcc82);
        oval(c, dark ? 0xffffdfa2 : 0xfffff2bc, 235, 42, 26, 26);
        if (dark) oval(c, 0xff0e2929, 245, 33, 25, 25);
        for (int i = 0; i < 3; i++) {
            float x = 64 + 14 * i + sin(t) * 3, y = 20 + (i % 2) * 9;
            arc(c, FOREST, x, y, 4, 4, 275, 75, 1.4f);
            arc(c, FOREST, x + 8, y, 4, 4, 190, 75, 1.4f);
        }
        triangle(c, dark ? 0xff214143 : 0xffdf9655, -20, 122, 217, 34, 396, 122);
        triangle(c, dark ? 0xff275243 : 0xff78a27c, 5, 120, 307, 38, 412, 120);
        oval(c, dark ? 0xff2c6559 : 0xffaecd92, 172, 148, 240, 60);
        oval(c, GREEN, 0, 128, 144, 76);
        oval(c, FOREST, 317, 152, 118, 77);
        triangle(c, 0xffffedb9, 112, 145, 176, 96, 223, 145);
        rect(c, GOLD, 226, 87, 22, 14, 0);
        triangle(c, 0xffb94c2d, 222, 88, 237, 77, 253, 88);
        rect(c, FOREST, 230, 93, 5, 8, 0);
        rect(c, FOREST, 239, 92, 6, 5, 0);
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.translate(160 + side * 125, 0);
            c.rotate(side * 7 + sin(t * 1.2f), 0, 118);
            line(c, INK, 0, 120, 0, 44, 4);
            for (int i = -2; i <= 2; i++) {
                c.save();
                c.rotate(i * 45, 0, 44);
                oval(c, INK, 0, 34, 3, 15);
                c.restore();
            }
            c.restore();
        }
        oval(c, INK, -20, 155, 125, 58);
        oval(c, INK, 340, 150, 93, 49);
        c.restore();
    }

    private static float sin(float t) {
        return (float) Math.sin(t);
    }

    @Override
    protected void onDraw(Canvas c) {
        boolean move = ValueAnimator.areAnimatorsEnabled();
        float t = move ? (SystemClock.uptimeMillis() - start) / 1000f : 0;
        p.setStrokeCap(Paint.Cap.ROUND);
        if (landscape) valley(c, t);
        float scale = Math.min(getWidth(), getHeight()) / (landscape ? 136f : 120f);
        c.translate(getWidth() / 2f, getHeight() / 2f);
        c.scale(scale, scale);
        c.translate(-60, -60);
        boolean cheer = mood == Mood.CHEER,
                listening = mood == Mood.LISTEN,
                talking = mood == Mood.TALK;
        boolean thinking = mood == Mood.THINK, hint = mood == Mood.HINT;
        float wave = mood == Mood.WAVE && t < 2f ? sin(t * 1.57f) : 0;
        if (!landscape && (mood == Mood.WAVE || listening || talking)) {
            oval(c, dark ? 0xff245647 : 0xffffdc98, 60, 61, 48, 48);
            arc(c, GOLD, 60, 61, 51, 51, t * 46, 55, 1.8f);
            arc(c, GOLD, 60, 61, 51, 51, t * 46 + 180, 55, 1.8f);
        }
        float jump = cheer ? 9 * Math.abs(sin(t * 5)) : 0;
        float volume = audio < 0 ? .5f + .48f * sin(t * 17) : audio;
        oval(c, 0x30152b26, 60, 109, 26 - jump / 2, 4);
        c.translate(0, sin(t * 2.3f) * 2 - jump);
        c.rotate(hint ? -9 : listening ? 6 + sin(t * 5) * 3 : wave * 6 + sin(t * 2) * 1.8f, 60, 66);
        if (talking || listening) {
            for (int i = 0; i < 9; i++) {
                float h = 1.5f + volume * (3 + 2 * sin(i * 2 + t * 14));
                line(c, ORANGE, 40 + 5 * i, 114 - h, 40 + 5 * i, 114 + h, 2.6f);
            }
            for (int i = 0; i < 2; i++) {
                float width = 46 + i * 6 + volume * 4;
                arc(c, ORANGE, 60, 58, width, width * .6f, -25, 50, 2.4f);
                arc(c, ORANGE, 60, 58, width, width * .6f, 155, 50, 2.4f);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            float x = 60 + side * 29;
            c.save();
            c.rotate(
                    -side
                            * (22
                                    + sin(t * 3) * 6
                                    + (cheer
                                            ? 96 + sin(t * 10) * 24
                                            : side == 1 ? wave * (108 + sin(t * 16) * 22) : 0)),
                    x,
                    71);
            oval(c, 0xff0a382f, x, 82, 8, 17);
            c.restore();
            rect(c, GOLD, 60 + side * 13 - 5, 96, 11, 8, 4);
        }
        arc(c, INK, 60, 56, 36, 37, 175, 190, 5);
        triangle(c, FOREST, 32, 38, 28, 18, 53, 31);
        triangle(c, FOREST, 88, 38, 92, 18, 67, 31);
        rect(c, FOREST, 27, 25, 66, 75, 31);
        rect(c, CREAM, 39, 55, 42, 42, 17);
        for (int i = -1; i <= 1; i++)
            arc(c, 0xffcebda4, 60 + i * 10, 80 - Math.abs(i) * 5, 4, 4, 40, 100, 1.7f);
        float blink = Math.min(1f, Math.abs((t + 1.25f) % 3.7f - 1.85f) * 10);
        for (int side = -1; side <= 1; side += 2) {
            float x = 60 + side * 15;
            rect(c, ORANGE, 54 + side * 36, 46, 12, 24, 6);
            rect(c, 0xffff9260, 57 + side * 36, 49, 3, 11, 1.5f);
            oval(c, GOLD, x, 49, 17, 17);
            oval(c, CREAM, x, 49, 15, 15);
            if (cheer || blink < .2f) arc(c, INK, x, 51, 6, 5, 200, 140, 3);
            else {
                float gaze = x + (thinking ? 3 : sin(t * 1.5f) * 1.4f);
                oval(c, INK, gaze, 48, 7, 7.4f * blink);
                oval(c, Color.WHITE, gaze + 2, 46, 2, 2 * blink);
            }
            oval(c, 0xffffc599, x, 60, 4, 1.7f);
        }
        triangle(c, GOLD, 54, 59, 66, 59, 60, 68);
        if (talking || listening) oval(c, 0xff923717, 60, 65, 4, 1 + 5 * volume);
        if (thinking)
            for (int i = 0; i < 3; i++) oval(c, GOLD, 86 + i * 10, 15, 3, 3 + sin(t * 6 - i));
        if (cheer || hint)
            for (int i = 0; i < 5; i++) {
                float x = i % 2 == 0 ? 11 + i * 2 : 109 - i,
                        y = 18 + i * 14 + sin(t * 5 + i) * 4,
                        r = 3 + sin(t * 4 + i);
                line(c, GOLD, x - r, y, x + r, y, 2);
                line(c, GOLD, x, y - r, x, y + r, 2);
            }
        if (move && isShown())
            postInvalidateDelayed(talking || listening || cheer || wave > 0 ? 33 : 55);
    }
}
