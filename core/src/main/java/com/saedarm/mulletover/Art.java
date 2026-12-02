package com.saedarm.mulletover;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Everything is drawn in code with ShapeRenderer in filled mode: flat colours with thick black outlines,
 * the early-2000s Flash cartoon look. Each shape is drawn twice, first black and a little bigger, then the fill.
 */
public class Art {
    public static final float O = 3f; // outline width
    public static final Color INK = hex("15161c");
    public static final Color WATER_TOP = hex("5da0ea"), WATER_BOT = hex("2b5cb5"), WATER_DEEP = hex("1d3f86");
    public static final Color SKY_TOP = hex("8fd0ff"), SKY_BOT = hex("e8f6ff");
    public static final Color SNOW = hex("f4fbff"), SNOW_SHADE = hex("cfe6f5"), ICE = hex("a9dcf2"), ICE_DARK = hex("6fb7dd");
    public static final Color BUTTER = hex("f7c51e"), BUTTER_DARK = hex("d99a0b"), GRAYF = hex("9ba7b4"), GRAY_DARK = hex("6c7887");
    public static final Color MULLET_C = hex("b8432c"), MULLET_DARK = hex("86281a"), GOLD = hex("ffd23f"), GOLD_DARK = hex("d39a00");
    public static final Color SHARK_C = hex("8796a6"), SHARK_DARK = hex("5e6c7c"), WHITE = hex("ffffff");
    public static final Color JELLY_C = hex("7a6cf0"), JELLY_STRIPE = hex("e85ad0"), JELLY_TENT = hex("27307a");
    public static final Color CRAB_C = hex("e0452c"), CRAB_DARK = hex("a32a17");
    public static final Color WOOD = hex("a8662f"), WOOD_DARK = hex("6f3e16"), BOOT_C = hex("7b4a26");
    public static final Color TIN = hex("c9d2da"), WORM = hex("ff8fb1"), ORANGE = hex("ff9a1f"), RED = hex("e8392f");
    public static final Color BUCKET = hex("d9b47a"), BUCKET_RIM = hex("57d0e8"), NAVY = hex("1d2e6b");
    public static final Color SEAL_C = hex("c8d3dc"), BANNER = hex("fff3c4"), ROCK = hex("3f8c8c"), ROCK_DARK = hex("2c6b6e");
    static final Color tmp = new Color();

    public static Color hex(String h) { return Color.valueOf(h); }

    public static Color alpha(Color c, float a) { return tmp.set(c.r, c.g, c.b, a); }

    // ---------- outlined primitives ----------
    public static void oval(ShapeRenderer sr, float cx, float cy, float w, float h, Color fill) {
        sr.setColor(INK); sr.ellipse(cx - w / 2 - O, cy - h / 2 - O, w + 2 * O, h + 2 * O);
        sr.setColor(fill); sr.ellipse(cx - w / 2, cy - h / 2, w, h);
    }

    public static void ovalRot(ShapeRenderer sr, float cx, float cy, float w, float h, float deg, Color fill) {
        sr.setColor(INK); sr.ellipse(cx - w / 2 - O, cy - h / 2 - O, w + 2 * O, h + 2 * O, deg);
        sr.setColor(fill); sr.ellipse(cx - w / 2, cy - h / 2, w, h, deg);
    }

    public static void flat(ShapeRenderer sr, float cx, float cy, float w, float h, Color fill) {
        sr.setColor(fill); sr.ellipse(cx - w / 2, cy - h / 2, w, h);
    }

    public static void circle(ShapeRenderer sr, float cx, float cy, float r, Color fill) {
        sr.setColor(INK); sr.circle(cx, cy, r + O, 24);
        sr.setColor(fill); sr.circle(cx, cy, r, 24);
    }

    public static void tri(ShapeRenderer sr, float x1, float y1, float x2, float y2, float x3, float y3, Color fill) {
        float cx = (x1 + x2 + x3) / 3, cy = (y1 + y2 + y3) / 3;
        float s = 1 + O * 2.2f / Math.max(12, Math.max(dist(x1, y1, cx, cy), Math.max(dist(x2, y2, cx, cy), dist(x3, y3, cx, cy))));
        sr.setColor(INK);
        sr.triangle(cx + (x1 - cx) * s, cy + (y1 - cy) * s, cx + (x2 - cx) * s, cy + (y2 - cy) * s, cx + (x3 - cx) * s, cy + (y3 - cy) * s);
        sr.setColor(fill); sr.triangle(x1, y1, x2, y2, x3, y3);
    }

    public static void rrect(ShapeRenderer sr, float x, float y, float w, float h, float r, Color fill) {
        rr(sr, x - O, y - O, w + 2 * O, h + 2 * O, r + O, INK);
        rr(sr, x, y, w, h, r, fill);
    }

    public static void rr(ShapeRenderer sr, float x, float y, float w, float h, float r, Color c) {
        r = Math.min(r, Math.min(w, h) / 2);
        sr.setColor(c);
        // non-overlapping pieces so translucent panels have no darker seams
        sr.rect(x + r, y, w - 2 * r, h);
        sr.rect(x, y + r, r, h - 2 * r);
        sr.rect(x + w - r, y + r, r, h - 2 * r);
        sr.arc(x + r, y + r, r, 180, 90, 10); sr.arc(x + w - r, y + r, r, 270, 90, 10);
        sr.arc(x + r, y + h - r, r, 90, 90, 10); sr.arc(x + w - r, y + h - r, r, 0, 90, 10);
    }

    public static void line(ShapeRenderer sr, float x1, float y1, float x2, float y2, float w, Color c) {
        sr.setColor(c); sr.rectLine(x1, y1, x2, y2, w);
    }

    static float dist(float a, float b, float c, float d) { return (float) Math.hypot(a - c, b - d); }

    public static void eye(ShapeRenderer sr, float x, float y, float r, float lookX, float lookY) {
        circle(sr, x, y, r, WHITE);
        sr.setColor(INK); sr.circle(x + lookX * r * 0.35f, y + lookY * r * 0.35f, r * 0.45f, 14);
        sr.setColor(WHITE); sr.circle(x + lookX * r * 0.35f + r * 0.15f, y + lookY * r * 0.35f + r * 0.18f, r * 0.14f, 8);
    }

    // ---------- creatures ----------
    /** Generic cartoon fish. d = facing (+1 right), s = scale. */
    public static void fish(ShapeRenderer sr, float x, float y, float d, float s, float t, Color body, Color dark) {
        float wig = MathUtils.sin(t * 12) * 5 * s;
        tri(sr, x - d * 26 * s, y, x - d * 46 * s, y + 16 * s + wig, x - d * 46 * s, y - 16 * s + wig, dark);
        tri(sr, x - d * 4 * s, y + 10 * s, x + d * 8 * s, y + 10 * s, x - d * 10 * s, y + 24 * s, dark);
        oval(sr, x, y, 60 * s, 34 * s, body);
        sr.setColor(dark); sr.ellipse(x - 14 * s, y - 15 * s, 28 * s, 10 * s);
        eye(sr, x + d * 14 * s, y + 4 * s, 8 * s, d, 0);
        line(sr, x + d * 22 * s, y - 6 * s, x + d * 27 * s, y - 5 * s, 2.5f * s, INK);
    }

    public static void butter(ShapeRenderer sr, float x, float y, float d, float t) { fish(sr, x, y, d, 1f, t, BUTTER, BUTTER_DARK); }

    public static void grayFish(ShapeRenderer sr, float x, float y, float d, float t) {
        fish(sr, x, y, d, 0.95f, t * 1.6f, GRAYF, GRAY_DARK);
        line(sr, x - 6, y - 12, x - 6, y + 12, 3, GRAY_DARK);
        line(sr, x + 4 * d, y - 12, x + 4 * d, y + 12, 3, GRAY_DARK);
    }

    public static void mullet(ShapeRenderer sr, float x, float y, float d, float t, boolean gold) {
        Color b = gold ? GOLD : MULLET_C, k = gold ? GOLD_DARK : MULLET_DARK;
        float s = 2.4f, wig = MathUtils.sin(t * 5) * 8;
        tri(sr, x - d * 70, y, x - d * 120, y + 46 + wig, x - d * 120, y - 40 + wig, k);
        for (int i = 0; i < 5; i++) {
            float fx = x - d * (40 - i * 16);
            tri(sr, fx - 9, y + 30, fx + 9, y + 30, fx - d * 10, y + 62 - i * 3, k);
        }
        oval(sr, x, y, 60 * s, 34 * s * 1.05f, b);
        sr.setColor(k); sr.ellipse(x - 50, y - 38, 100, 22);
        // pouty lips
        oval(sr, x + d * 70, y - 2, 22, 12, hex("ff7f9e"));
        oval(sr, x + d * 70, y - 13, 22, 12, hex("ff7f9e"));
        eye(sr, x + d * 36, y + 12, 15, d, -0.3f);
        line(sr, x + d * 22, y + 32, x + d * 50, y + 26, 5, INK); // grumpy brow
        if (gold) for (int i = 0; i < 4; i++) {
            float a = t * 2 + i * 1.57f;
            sr.setColor(WHITE); sr.circle(x + MathUtils.cos(a) * 90, y + MathUtils.sin(a) * 60, 4 + 2 * MathUtils.sin(t * 8 + i), 8);
        }
    }

    public static void shark(ShapeRenderer sr, float x, float y, float d, float t) {
        float wig = MathUtils.sin(t * 9) * 6;
        tri(sr, x - d * 70, y + 2, x - d * 110, y + 34 + wig, x - d * 106, y - 26 + wig, SHARK_DARK);
        tri(sr, x - d * 18, y + 18, x + d * 14, y + 18, x - d * 22, y + 54, SHARK_DARK);
        oval(sr, x, y, 160, 54, SHARK_C);
        sr.setColor(WHITE); sr.ellipse(x - 50 + d * 10, y - 26, 110, 22);
        // mouth with teeth
        sr.setColor(INK); sr.ellipse(x + d * 40, y - 17, d * 38, 16);
        for (int i = 0; i < 4; i++) {
            float tx = x + d * (44 + i * 8);
            sr.setColor(WHITE); sr.triangle(tx, y - 3, tx + d * 6, y - 3, tx + d * 3, y - 11);
        }
        eye(sr, x + d * 44, y + 10, 7, d, 0);
        line(sr, x + d * 34, y + 22, x + d * 56, y + 15, 4, INK);
        line(sr, x - d * 4, y + 4, x - d * 4, y - 8, 2.5f, SHARK_DARK);
        line(sr, x - d * 12, y + 4, x - d * 12, y - 8, 2.5f, SHARK_DARK);
    }

    public static void jelly(ShapeRenderer sr, float x, float y, float t) {
        for (int i = 0; i < 4; i++) {
            float tx = x - 21 + i * 14;
            float px = tx, py = y - 6;
            for (int k = 1; k <= 6; k++) {
                float nx = tx + MathUtils.sin(t * 3 + k * 0.9f + i) * 7, ny = y - 6 - k * 8;
                line(sr, px, py, nx, ny, 4, JELLY_TENT);
                px = nx; py = ny;
            }
        }
        float pulse = 1 + MathUtils.sin(t * 4) * 0.06f;
        sr.setColor(INK); sr.arc(x, y - 6, 34 * pulse + O, 0, 180, 24);
        sr.setColor(JELLY_C); sr.arc(x, y - 6, 34 * pulse, 0, 180, 24);
        sr.setColor(JELLY_STRIPE);
        sr.rect(x - 22 * pulse, y - 6, 7, 20); sr.rect(x - 3, y - 6, 7, 28); sr.rect(x + 16 * pulse, y - 6, 7, 20);
        sr.setColor(INK); sr.rect(x - 34 * pulse - O, y - 6 - O, 68 * pulse + 2 * O, O + 3);
        eye(sr, x - 9, y + 10, 5, 0, -0.5f);
        eye(sr, x + 9, y + 10, 5, 0, -0.5f);
    }

    /** Crab walks upside-down on the underside of the ice; y is its body centre. */
    public static void crab(ShapeRenderer sr, float x, float y, float d, float t) {
        for (int i = 0; i < 3; i++) {
            float a = MathUtils.sin(t * 14 + i * 2) * 6;
            line(sr, x - 14 - i * 6, y + 4, x - 30 - i * 6 + a, y + 18, 4, CRAB_DARK);
            line(sr, x + 14 + i * 6, y + 4, x + 30 + i * 6 - a, y + 18, 4, CRAB_DARK);
        }
        // claws pointing in the walking direction
        oval(sr, x + d * 34, y - 6, 22, 16, CRAB_C);
        tri(sr, x + d * 40, y - 6, x + d * 54, y - 2 + MathUtils.sin(t * 10) * 4, x + d * 50, y - 12, CRAB_C);
        oval(sr, x, y, 50, 28, CRAB_C);
        line(sr, x - 8, y - 12, x - 10, y - 24, 3, INK);
        line(sr, x + 8, y - 12, x + 10, y - 24, 3, INK);
        eye(sr, x - 10, y - 26, 5, d, -1);
        eye(sr, x + 10, y - 26, 5, d, -1);
    }

    public static void barrel(ShapeRenderer sr, float x, float y, float t) {
        float r = MathUtils.sin(t * 1.5f) * 8;
        ovalRot(sr, x, y, 58, 74, r, WOOD);
        sr.setColor(WOOD_DARK);
        sr.ellipse(x - 30, y + 14, 60, 8, r); sr.ellipse(x - 30, y - 22, 60, 8, r);
        sr.setColor(hex("f1e3c2")); sr.ellipse(x - 16, y - 9, 32, 18, r);
        sr.setColor(RED); sr.ellipse(x - 9, y - 4, 18, 8, r);
    }

    public static void boot(ShapeRenderer sr, float x, float y, float d, float t) {
        float b = MathUtils.sin(t * 2) * 3;
        rrect(sr, x - 14, y - 6 + b, 28, 42, 6, BOOT_C);
        rrect(sr, x - 16 + (d > 0 ? 0 : -28), y - 22 + b, 60, 20, 9, BOOT_C);
        sr.setColor(WOOD_DARK); sr.rect(x - 16 + (d > 0 ? 0 : -28), y - 24 + b, 60, 6);
        sr.setColor(hex("c9a074")); sr.rect(x - 14, y + 26 + b, 28, 6);
    }

    public static void can(ShapeRenderer sr, float x, float y, float t) {
        for (int i = 0; i < 3; i++) {
            float wx = x - 10 + i * 10, wy = y + 22 + MathUtils.sin(t * 6 + i) * 4;
            line(sr, wx, y + 14, wx + MathUtils.sin(t * 5 + i) * 6, wy + 8, 6, WORM);
        }
        rrect(sr, x - 18, y - 22, 36, 40, 4, TIN);
        sr.setColor(hex("e6edf2")); sr.rect(x - 18, y - 6, 36, 10);
        sr.setColor(WORM); sr.circle(x, y - 1, 5, 10);
    }

    public static final Color[] POWER_COL = {GOLD, hex("5ee0ff"), RED, hex("8a5a3c"), hex("ff5ee0")};

    public static void power(ShapeRenderer sr, float x, float y, int type, float t) {
        float r = 26 + MathUtils.sin(t * 4) * 2;
        sr.setColor(alpha(WHITE, 0.35f)); sr.circle(x, y, r + 4, 24);
        circle(sr, x, y, r, alpha(POWER_COL[type], 0.85f));
        sr.setColor(alpha(WHITE, 0.7f)); sr.circle(x - r * 0.4f, y + r * 0.4f, r * 0.22f, 10);
        switch (type) {
            case Lake.P_DOUBLE:
                for (int i = 0; i < 4; i++) line(sr, x - 12 + i * 8, y + (i % 2 == 0 ? 4 : -4), x - 4 + i * 8, y + (i % 2 == 0 ? -4 : 4), 6, hex("fff6b0"));
                break;
            case Lake.P_SHIELD:
                sr.setColor(WHITE); sr.arc(x, y - 4, 13, 0, 180, 16); sr.setColor(POWER_COL[1]); sr.arc(x, y - 4, 8, 0, 180, 16);
                break;
            case Lake.P_MAGNET:
                line(sr, x - 9, y + 10, x - 9, y - 4, 7, WHITE); line(sr, x + 9, y + 10, x + 9, y - 4, 7, WHITE);
                sr.setColor(WHITE); sr.arc(x, y - 4, 12.5f, 180, 180, 16); sr.setColor(POWER_COL[2]); sr.arc(x, y - 4, 5.5f, 180, 180, 12);
                break;
            case Lake.P_COCOA:
                sr.setColor(WHITE); sr.rect(x - 10, y - 10, 18, 18); sr.circle(x + 10, y, 6, 10);
                sr.setColor(POWER_COL[3]); sr.circle(x + 10, y, 3, 8); sr.setColor(hex("6b3b1c")); sr.rect(x - 8, y + 2, 14, 4);
                break;
            default:
                for (int i = 0; i < 5; i++) {
                    float a = i * 72 * MathUtils.degRad + t * 3;
                    line(sr, x, y, x + MathUtils.cos(a) * 13, y + MathUtils.sin(a) * 13, 4, WHITE);
                }
                break;
        }
    }

    /** Snorkelling seal pup that tows the warning banner. */
    public static void seal(ShapeRenderer sr, float x, float y, float d, float t) {
        float b = MathUtils.sin(t * 5) * 4;
        line(sr, x - d * 40, y + b, x - d * 80, y + b + 4, 3, INK);
        tri(sr, x - d * 30, y + b, x - d * 48, y + 12 + b, x - d * 48, y - 12 + b, SEAL_C);
        oval(sr, x, y + b, 64, 40, SEAL_C);
        oval(sr, x + d * 6, y - 10 + b, 20, 12, SEAL_C);
        eye(sr, x + d * 16, y + 8 + b, 7, d, 0);
        sr.setColor(INK); sr.circle(x + d * 30, y + b, 4, 8);
        line(sr, x + d * 4, y + 20 + b, x + d * 4, y + 40 + b, 6, hex("38d27a")); // snorkel
        oval(sr, x + d * 14, y + 10 + b, 22, 14, alpha(hex("bff3ff"), 0.8f));
    }

    /** Banner tail behind the seal; text is drawn later by the screen. */
    public static void banner(ShapeRenderer sr, float x, float y, float d, float t) {
        float b = MathUtils.sin(t * 5) * 4;
        float bx = d > 0 ? x - 80 - 300 : x + 80;
        rrect(sr, bx, y - 22 + b, 300, 46, 8, BANNER);
    }

    public static void hook(ShapeRenderer sr, float x, float y, boolean worm, float t) {
        sr.setColor(hex("c8ccd2"));
        sr.arc(x - 6, y - 6, 9, 180, 200, 12);
        sr.setColor(hex("2b5cb5")); sr.circle(x - 6, y - 6, 5, 10);
        line(sr, x, y + 6, x + 2, y - 6, 3, hex("c8ccd2"));
        if (worm) {
            float w = MathUtils.sin(t * 8) * 4;
            line(sr, x - 12, y - 4, x - 6, y - 14 + w, 6, WORM);
            line(sr, x - 6, y - 14 + w, x + 2, y - 6, 6, WORM);
            sr.setColor(WORM); sr.circle(x - 12, y - 4, 3, 8);
        }
    }

    /** Sitting penguin facing left with a rod. Returns nothing; rod tip is at (x-170, y+130). */
    public static void penguinSitting(ShapeRenderer sr, float x, float y, float t, float reel) {
        float bob = MathUtils.sin(t * 2) * 2;
        // rod behind body
        line(sr, x - 20, y + 40, x - 172, y + 132, 7, INK);
        line(sr, x - 20, y + 40, x - 170, y + 130, 4, hex("8b5a2b"));
        oval(sr, x, y + 50 + bob, 100, 116, INK);            // body
        flat(sr, x - 14, y + 44 + bob, 66, 90, WHITE);         // belly
        // life vest
        rrect(sr, x - 50, y + 36 + bob, 30, 46, 6, ORANGE);
        rrect(sr, x + 16, y + 36 + bob, 30, 46, 6, ORANGE);
        // feet
        oval(sr, x - 34, y + 2, 34, 16, ORANGE);
        oval(sr, x + 6, y + 2, 34, 16, ORANGE);
        // head
        oval(sr, x - 6, y + 118 + bob, 78, 70, INK);
        flat(sr, x - 22, y + 112 + bob, 42, 40, WHITE);
        tri(sr, x - 40, y + 116 + bob, x - 64, y + 110 + bob, x - 40, y + 104 + bob, ORANGE);
        eye(sr, x - 26, y + 124 + bob, 7, -1, 0);
        eye(sr, x - 8, y + 125 + bob, 7, -1, 0);
        // beanie
        sr.setColor(INK); sr.arc(x - 6, y + 136 + bob, 37 + O, 0, 180, 20);
        sr.setColor(RED); sr.arc(x - 6, y + 136 + bob, 37, 0, 180, 20);
        rrect(sr, x - 46, y + 132 + bob, 80, 12, 5, hex("fbe7e1"));
        circle(sr, x - 6, y + 176 + bob, 9, WHITE);
        // flipper on the rod, cranking when reeling
        float ca = reel * 12;
        oval(sr, x - 40 + MathUtils.cos(ca) * 4, y + 64 + MathUtils.sin(ca) * 4 + bob, 28, 18, INK);
    }

    /** Walking penguin for the scouting map, facing d. */
    public static void penguinWalk(ShapeRenderer sr, float x, float y, float d, float t, boolean moving, float swing) {
        float step = moving ? MathUtils.sin(t * 14) : 0;
        float bob = Math.abs(step) * 4;
        oval(sr, x - 12 + step * 8, y + 4, 28, 12, ORANGE);
        oval(sr, x + 12 - step * 8, y + 4, 28, 12, ORANGE);
        oval(sr, x, y + 46 + bob, 76, 90, INK);
        flat(sr, x + d * 8, y + 42 + bob, 48, 70, WHITE);
        rrect(sr, x - 34, y + 34 + bob, 22, 34, 5, ORANGE);
        rrect(sr, x + 12, y + 34 + bob, 22, 34, 5, ORANGE);
        oval(sr, x + d * 2, y + 102 + bob, 62, 56, INK);
        flat(sr, x + d * 12, y + 98 + bob, 34, 32, WHITE);
        tri(sr, x + d * 28, y + 102 + bob, x + d * 48, y + 97 + bob, x + d * 28, y + 92 + bob, ORANGE);
        eye(sr, x + d * 10, y + 108 + bob, 6, d, 0);
        eye(sr, x + d * 24, y + 108 + bob, 6, d, 0);
        sr.setColor(INK); sr.arc(x + d * 2, y + 116 + bob, 30 + O, 0, 180, 18);
        sr.setColor(RED); sr.arc(x + d * 2, y + 116 + bob, 30, 0, 180, 18);
        rrect(sr, x - 30 + d * 2, y + 112 + bob, 64, 10, 4, hex("fbe7e1"));
        circle(sr, x + d * 2, y + 148 + bob, 7, WHITE);
        // ice pick (swing 0..1 raises it)
        if (swing >= 0) {
            float a = (40 + 120 * swing) * MathUtils.degRad * d;
            float hx = x + d * 30, hy = y + 60 + bob;
            float tx = hx + MathUtils.sin(a) * 60, ty = hy + MathUtils.cos(a) * 60;
            line(sr, hx, hy, tx, ty, 7, INK); line(sr, hx, hy, tx, ty, 4, hex("8b5a2b"));
            tri(sr, tx - 4, ty - 4, tx + d * 24, ty - 18, tx + 6, ty + 6, hex("c8ccd2"));
        }
    }

    public static void bucket(ShapeRenderer sr, float x, float y) {
        sr.setColor(INK);
        sr.triangle(x - 64 - O, y + 70 + O, x + 64 + O, y + 70 + O, x - 50 - O, y - O);
        sr.triangle(x + 64 + O, y + 70 + O, x + 50 + O, y - O, x - 50 - O, y - O);
        sr.setColor(BUCKET);
        sr.triangle(x - 64, y + 70, x + 64, y + 70, x - 50, y);
        sr.triangle(x + 64, y + 70, x + 50, y, x - 50, y);
        sr.setColor(hex("c49a5d")); sr.rect(x - 48, y + 6, 96, 6);
        rrect(sr, x - 70, y + 66, 140, 14, 7, BUCKET_RIM);
    }

    public static void snowflake(ShapeRenderer sr, float x, float y, float r) {
        sr.setColor(alpha(WHITE, 0.85f)); sr.circle(x, y, r, 6);
    }
}
