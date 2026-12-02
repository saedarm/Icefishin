package com.saedarm.mulletover;

import java.util.ArrayList;
import java.util.Random;

/**
 * All game rules. Plain Java, no drawing, no sound. Fixed tick of DT.
 * A trip goes SCOUT (walk the lake, ping sonar) -> DRILL (timing meter) -> FISH (the classic game)
 * and can loop back to SCOUT to move holes. Ends on no worms, sundown, or the Mullet.
 * Fishing view coordinates are the 1280x720 screen: y up, water between FLOOR and SURFACE.
 */
public class Lake {
    public static final float DT = 1 / 60f;

    // ---- fishing view geometry ----
    public static final float W = 1280, H = 720;
    public static final float SURFACE = 430;     // underside of the ice
    public static final float ICE_TOP = 466;     // snow line where the penguin sits
    public static final float FLOOR = 40;
    public static final float HOLE_X = 600;
    public static final float HOOK_MIN = FLOOR + 24, HOOK_MAX = 560;
    public static final float BANK_Y = ICE_TOP + 24;  // hook must be this high to drop a fish in the bucket
    public static final float HOOK_SPEED = 1200;
    public static final float FISH_HANG = 30;         // hooked fish centre sits this far under the hook

    // ---- lake / scouting ----
    public static final float LAKE_W = 6400, SHORE = 260, WALK = 300;
    public static final int CELL = 20, CELLS = (int) (LAKE_W / CELL);
    public static final float PING_CD = 2.4f, PING_SHOW = 2.6f, PING_RADIUS = 480;
    public static final float HOT_R = 130;

    // ---- drilling ----
    public static final float NEEDLE_HZ = 0.85f, GREEN = 0.075f, YELLOW = 0.2f;
    public static final float GREEN_DMG = 3f, YELLOW_DMG = 1.4f, MISS_STUN = 0.45f;
    public static final float REOPEN_HP = 2.5f;

    // ---- fishing ----
    public static final int START_WORMS = 3, MAX_WORMS = 6;
    public static final int JELLY_AT = 5, SHARK_AT = 19, CRAB_AT = 37, MULLET_AT = 60;
    public static final int COIN_BUTTER = 4, COIN_GRAY = 8, COIN_MULLET = 100, COIN_GOLD = 300;
    public static final float FISH_SPAWN = 1.15f;     // seconds between fish at activity 1.0
    public static final float REBAIT = 1.1f;
    public static final float DAY_LEN = 330, THERMOS_ADD = 60;
    public static final float POWER_DUR = 18f, COCOA_DUR = 9f;

    // ---- kinds ----
    public static final int BUTTER = 0, GRAY = 1, MULLET = 2, SHARK = 3, JELLY = 4, CRAB = 5, BARREL = 6, BOOT = 7,
            CAN = 8, POWER = 9, SEAL = 10;
    public static final int P_DOUBLE = 0, P_SHIELD = 1, P_MAGNET = 2, P_COCOA = 3, P_LURE = 4, NPOWER = 5;
    public static final String[] POWER_NAMES = {"Golden Worm", "Bubble Shield", "Magnet Lure", "Cocoa Break", "Flashing Lure"};

    // ---- events ----
    public static final int E_STEP = 0, E_PING = 1, E_DRILL_START = 2, E_CHIP = 3, E_BREAK = 4, E_BITE = 5, E_BANK = 6,
            E_KNOCK = 7, E_ZAP = 8, E_CHOMP = 9, E_SNIP = 10, E_WORM_LOST = 11, E_WORMS = 12, E_POWER = 13,
            E_SHIELD = 14, E_BANNER = 15, E_MULLET_APPEAR = 16, E_MULLET_CATCH = 17, E_MULLET_MISS = 18, E_OVER = 19,
            E_PACK = 20, E_POWER_END = 21, E_FISHED_OUT = 22, E_STAMP = 23, E_SPLASH = 24, E_REOPEN = 25, E_DUSK = 26;
    public static final int R_WORMS = 0, R_DARK = 1, R_MULLET = 2, R_MULLET_MISS = 3;

    // ---- stamps ----
    public static final String[] STAMPS = {"Snack Attack", "Shock King", "Crab Cuts", "Worm Win", "Prize Mullet",
            "Fly Fisher", "Gray Goodies", "Ice Breaker", "Hot Spot", "Golden Mullet"};
    public static final String[] STAMP_HOW = {"Let a shark eat a hooked fish", "3 jellyfish shocks, then catch the Mullet",
            "3 crab cuts, then catch the Mullet", "Catch the Mullet without losing a worm", "Catch the Mullet",
            "Bank 63 fish in one trip", "Bank 15 gray fish in one trip", "Break the ice with only perfect swings",
            "Bank 5 fish from a bubble spot", "Catch the Golden Mullet"};

    public enum Phase { SCOUT, DRILL, FISH, OVER }

    public static class Event {
        public int type, a; public float x, y;
        Event(int type, int a, float x, float y) { this.type = type; this.a = a; this.x = x; this.y = y; }
    }

    public static class Input {
        public float moveX;          // scouting walk -1..1
        public float hookY = 300;    // where the player wants the hook
        public int presses;          // latched until the next tick
        public static final int ACTION = 1, DRILL = 2, PACK = 4, BANK = 8;
    }

    public static class Obj {
        public int kind, sub, id;
        public float x, y, vx, vy, t, baseY, phase;
        public boolean dead, spent, fleeing;
        public int state;            // gray fish: 0 enter, 1 hover, 2 dart, 3 leave
    }

    public static class Shadow { public float x, y, home, vx, size; }

    public static class Hole {
        public float x, density, stock, stockMax; public boolean hot; public int hotCaught;
        public float depth;
    }

    // ---- state ----
    public final Random rng;
    public final int[] up;
    public final ArrayList<Event> events = new ArrayList<>();
    public Phase phase = Phase.SCOUT;
    public float time, dayLen, slowT;
    public int coins, fish, grays, worms, wormsLost, zaps, snips, reason = -1;
    public boolean finale, mulletOut, mulletGold, perfectDrill;
    public boolean autoBank;

    // profile of the lake
    public final float[] density = new float[CELLS], thick = new float[CELLS], depth = new float[CELLS];
    public final ArrayList<Shadow> shadows = new ArrayList<>();
    public float hotX = -9999;
    public final ArrayList<Hole> holes = new ArrayList<>();

    // scouting
    public float penX = SHORE + 140, facing = 1, pingCd, pingT, pingX, pingRead = -1, stepT;
    // drilling
    public float needle, needleDir = 1, iceHp, iceMax, stun, drillX; public int combo, swings;
    public Hole drillHole;
    // fishing
    public Hole hole;
    public float hookY = 380, rebait, fishTimer = 0.6f, hazTimer = 3f, powTimer = 12f, canTimer = 8f;
    public int hooked = -1;      // kind of the fish on the hook, -1 none
    public boolean hookedGold;
    public final ArrayList<Obj> objs = new ArrayList<>();
    public final float[] powerT = new float[NPOWER];
    public boolean shield;
    public int finaleFish;       // fish spawned during the finale
    public float finaleT;
    public int nextHazardBanner = 0; // 0 jelly,1 shark,2 crab,3 mullet
    public final boolean[] stampsEarned = new boolean[STAMPS.length];
    int nextId;

    public Lake(long seed, int[] upgrades) {
        rng = new Random(seed);
        up = upgrades == null ? new int[Shop.Item.values().length] : upgrades;
        worms = START_WORMS + up[Shop.Item.TACKLE.ordinal()];
        dayLen = DAY_LEN + THERMOS_ADD * up[Shop.Item.THERMOS.ordinal()];
        buildProfile();
        moveHotSpot();
    }

    // ================= lake profile =================
    void buildProfile() {
        // depth: shallow at both shores, a couple of basins
        float[] bc = {1500 + rng.nextFloat() * 1200, 3600 + rng.nextFloat() * 1600, 5200 + rng.nextFloat() * 500};
        for (int i = 0; i < CELLS; i++) {
            float x = i * CELL;
            float edge = Math.min(1, Math.min(x - SHORE, LAKE_W - SHORE - x) / 900f);
            float d = 0.25f;
            for (int b = 0; b < bc.length; b++) d += 0.55f * (float) Math.exp(-sq((x - bc[b]) / 700f));
            depth[i] = clamp(d * Math.max(0.05f, edge), 0.05f, 1);
        }
        // fish like drop-offs: the slope of the bottom plus a few schools
        int schools = 4;
        float[] sx = new float[schools];
        for (int s = 0; s < schools; s++) sx[s] = SHORE + 500 + rng.nextFloat() * (LAKE_W - 2 * SHORE - 1000);
        for (int i = 0; i < CELLS; i++) {
            float x = i * CELL;
            float slope = Math.abs(depth[Math.min(CELLS - 1, i + 10)] - depth[Math.max(0, i - 10)]) * 3f;
            float d = 0.08f + Math.min(0.35f, slope);
            for (int s = 0; s < schools; s++) d += (0.55f + 0.1f * s) * (float) Math.exp(-sq((x - sx[s]) / (260f + 60 * s)));
            density[i] = clamp(d, 0.05f, 1);
            // thicker ice over deep water and good spots; thin near shore
            thick[i] = 6 + 13 * depth[i] + 4 * density[i] + rng.nextFloat() * 1.5f;
        }
        smooth(thick, 4);
        // shadows drawn under the ice, placed by density
        for (int n = 0; n < 90; n++) {
            float x;
            do { x = SHORE + rng.nextFloat() * (LAKE_W - 2 * SHORE); } while (rng.nextFloat() > densityAt(x));
            Shadow s = new Shadow();
            s.x = s.home = x; s.y = rng.nextFloat(); s.vx = (rng.nextBoolean() ? 1 : -1) * (12 + rng.nextFloat() * 20);
            s.size = 0.6f + rng.nextFloat() * 0.8f;
            shadows.add(s);
        }
    }

    void smooth(float[] a, int k) {
        float[] b = a.clone();
        for (int i = 0; i < a.length; i++) {
            float s = 0; int n = 0;
            for (int j = -k; j <= k; j++) { int q = i + j; if (q >= 0 && q < a.length) { s += b[q]; n++; } }
            a[i] = s / n;
        }
    }

    void moveHotSpot() {
        for (int tries = 0; tries < 50; tries++) {
            float x = SHORE + 400 + rng.nextFloat() * (LAKE_W - 2 * SHORE - 800);
            if (densityAt(x) > 0.25f && Math.abs(x - penX) > 700) { hotX = x; return; }
        }
        hotX = LAKE_W / 2;
    }

    public float densityAt(float x) { return density[cell(x)]; }
    public float thickAt(float x) { return thick[cell(x)]; }
    public float depthAt(float x) { return depth[cell(x)]; }
    public boolean hotAt(float x) { return Math.abs(x - hotX) < HOT_R; }
    int cell(float x) { return Math.max(0, Math.min(CELLS - 1, (int) (x / CELL))); }

    /** What the fish finder says at x: 0..1, coarse unless the sonar is upgraded. */
    public float sonarRead(float x) {
        float d = densityAt(x) + (hotAt(x) ? 0.5f : 0);
        Hole h = holeNear(x);
        if (h != null) d *= 0.3f + 0.7f * h.stock / h.stockMax;
        return clamp(d, 0, 1);
    }

    public Hole holeNear(float x) {
        for (Hole h : holes) if (Math.abs(h.x - x) < 45) return h;
        return null;
    }

    public float pingCooldown() { return PING_CD * (1 - 0.22f * up[Shop.Item.SONAR.ordinal()]); }
    public float pingRadius() { return PING_RADIUS + 120 * up[Shop.Item.SONAR.ordinal()]; }
    public float dayLeft() { return Math.max(0, dayLen - time); }

    // ================= tick =================
    public void tick(Input in) {
        if (phase == Phase.OVER) { in.presses = 0; return; }
        time += DT;
        float prevLeft = dayLen - time + DT;
        if (prevLeft > 60 && dayLeft() <= 60) ev(E_DUSK, 0, 0, 0);
        if (dayLeft() <= 0 && !finale) { end(R_DARK); in.presses = 0; return; }
        for (Shadow s : shadows) {
            s.x += s.vx * DT;
            if (Math.abs(s.x - s.home) > 160) s.vx = -s.vx;
        }
        switch (phase) {
            case SCOUT: scout(in); break;
            case DRILL: drill(in); break;
            case FISH: fishTick(in); break;
            default: break;
        }
        in.presses = 0;
    }

    // ---------------- scouting ----------------
    void scout(Input in) {
        pingCd -= DT; pingT -= DT;
        float mx = clamp(in.moveX, -1, 1);
        if (mx != 0) {
            facing = Math.signum(mx);
            penX = clamp(penX + mx * WALK * DT, SHORE + 40, LAKE_W - SHORE - 40);
            stepT -= DT;
            if (stepT <= 0) { stepT = 0.22f; ev(E_STEP, 0, penX, 0); }
        }
        if ((in.presses & Input.ACTION) != 0 && pingCd <= 0) {
            pingCd = pingCooldown(); pingT = PING_SHOW; pingX = penX; pingRead = sonarRead(penX);
            ev(E_PING, (int) (pingRead * 100), penX, 0);
        }
        if ((in.presses & Input.DRILL) != 0) startDrill();
    }

    void startDrill() {
        Hole h = holeNear(penX);
        drillX = h != null ? h.x : penX;
        drillHole = h;
        iceMax = iceHp = h != null ? REOPEN_HP : thickAt(drillX);
        combo = 0; swings = 0; stun = 0; needle = 0; needleDir = 1; perfectDrill = true;
        phase = Phase.DRILL;
        ev(E_DRILL_START, h != null ? 1 : 0, drillX, 0);
    }

    // ---------------- drilling ----------------
    void drill(Input in) {
        stun -= DT;
        float speed = NEEDLE_HZ * 2 * (1 + 0.08f * Math.min(combo, 6));
        needle += needleDir * speed * DT;
        if (needle > 1) { needle = 2 - needle; needleDir = -1; }
        if (needle < 0) { needle = -needle; needleDir = 1; }
        if (in.moveX != 0 && swings == 0) { phase = Phase.SCOUT; return; } // walk away before starting
        if ((in.presses & Input.PACK) != 0) { phase = Phase.SCOUT; return; }
        if ((in.presses & Input.ACTION) != 0 && stun <= 0) {
            swings++;
            float off = Math.abs(needle - 0.5f);
            float mult = 1 + 0.4f * up[Shop.Item.AUGER.ordinal()];
            int q;
            if (off < GREEN) { q = 2; combo++; iceHp -= GREEN_DMG * mult * (1 + 0.15f * Math.min(combo - 1, 4)); }
            else if (off < YELLOW) { q = 1; combo = 0; perfectDrill = false; iceHp -= YELLOW_DMG * mult; }
            else { q = 0; combo = 0; perfectDrill = false; stun = MISS_STUN; }
            ev(E_CHIP, q, drillX, iceHp / iceMax);
            if (iceHp <= 0) breakThrough();
        }
    }

    void breakThrough() {
        if (drillHole == null) {
            Hole h = new Hole();
            h.x = drillX;
            h.hot = hotAt(drillX);
            h.density = clamp(densityAt(drillX) + (h.hot ? 0.45f : 0), 0.08f, 1.4f);
            h.depth = depthAt(drillX);
            h.stockMax = h.stock = 10 + 34 * h.density;
            holes.add(h);
            drillHole = h;
            if (perfectDrill && swings >= 4) stamp(7);
            ev(E_BREAK, 0, drillX, 0);
        } else ev(E_REOPEN, 0, drillX, 0);
        enterFishing(drillHole);
    }

    void enterFishing(Hole h) {
        hole = h;
        phase = Phase.FISH;
        objs.clear();
        hooked = -1;
        hookY = SURFACE - 60;
        rebait = 0;
        fishTimer = 0.5f; hazTimer = 3.5f; canTimer = 6f;
        powTimer = 6f + rng.nextFloat() * 6;
        ev(E_SPLASH, 0, HOLE_X, SURFACE);
    }

    // ---------------- fishing ----------------
    public float activity() {
        if (hole == null) return 0;
        return clamp(hole.density * (0.3f + 0.7f * hole.stock / hole.stockMax), 0.1f, 1.4f);
    }

    public boolean hasLure() { return up[Shop.Item.LURE.ordinal()] > 0 || powerT[P_LURE] > 0 || (hole != null && hole.hot); }

    void fishTick(Input in) {
        float ts = slowT > 0 ? 0.5f : 1f;
        slowT -= DT;
        for (int p = 0; p < NPOWER; p++) if (powerT[p] > 0) { powerT[p] -= DT; if (powerT[p] <= 0) ev(E_POWER_END, p, 0, 0); }
        if (powerT[P_COCOA] > 0) slowT = 0.05f;

        // hook
        float target = clamp(in.hookY, HOOK_MIN, HOOK_MAX);
        float step = HOOK_SPEED * DT;
        hookY += clamp(target - hookY, -step, step);
        if (rebait > 0) rebait -= DT;

        // bank
        if (hooked >= 0 && hookY >= BANK_Y && ((in.presses & (Input.BANK | Input.ACTION)) != 0 || autoBank)) bank();

        // pack up and move
        if ((in.presses & Input.PACK) != 0 && !finale && hooked < 0) {
            phase = Phase.SCOUT; penX = hole.x; pingRead = -1;
            moveHotSpot();
            ev(E_PACK, 0, hole.x, 0);
            hole = null;
            return;
        }

        spawn(ts);

        float hx = HOLE_X;
        boolean inWater = hookY < SURFACE;
        float fishY = hookY - FISH_HANG;
        for (int i = 0; i < objs.size(); i++) {
            Obj o = objs.get(i);
            if (o.dead) continue;
            move(o, ts);
            if (o.dead) continue;
            switch (o.kind) {
                case BUTTER: case GRAY:
                    if (!o.fleeing && inWater && hooked < 0 && rebait <= 0
                            && Math.abs(o.x - hx) < 30 + catchR() && Math.abs(o.y - hookY) < 14 + catchR()) {
                        if (finale && finaleFish >= 3 && mulletOut && o.kind == BUTTER) { /* last bait fish still bites */ }
                        hooked = o.kind; hookedGold = false; o.dead = true;
                        ev(E_BITE, o.kind, hx, hookY);
                    }
                    break;
                case MULLET:
                    if (hooked >= 0 && inWater && !o.spent) {
                        float mouthX = o.x + Math.signum(o.vx) * 70;
                        if (Math.abs(mouthX - hx) < 40 && Math.abs(o.y + 6 - fishY) < 40) {
                            o.dead = true; mulletCaught();
                            return;
                        }
                    }
                    break;
                case SHARK:
                    if (!o.spent && inWater) {
                        boolean hitHook = Math.abs(o.x - hx) < 62 && Math.abs(o.y - hookY) < 26;
                        boolean hitFish = hooked >= 0 && Math.abs(o.x - hx) < 70 && Math.abs(o.y - fishY) < 30;
                        if (hitHook || hitFish) {
                            o.spent = true;
                            if (hooked >= 0) stamp(0);
                            hit(E_CHOMP, o);
                        }
                    }
                    break;
                case JELLY:
                    if (!o.spent && inWater && Math.abs(o.x - hx) < 34 && o.y + 30 > hookY - (hooked >= 0 ? FISH_HANG + 14 : 0) && o.y - 30 < SURFACE) {
                        o.spent = true; zaps++;
                        hit(E_ZAP, o);
                    }
                    break;
                case CRAB:
                    if (!o.spent && inWater && Math.abs(o.x - hx) < 12) {
                        o.spent = true; snips++;
                        hit(E_SNIP, o);
                    }
                    break;
                case BARREL: case BOOT:
                    if (hooked >= 0 && !o.spent && Math.abs(o.x - hx) < 58 && Math.abs(o.y - fishY) < 34) {
                        o.spent = true;
                        knockOff(o.kind);
                    }
                    break;
                case CAN:
                    if (inWater && Math.abs(o.x - hx) < 34 && Math.abs(o.y - hookY) < 34) {
                        o.dead = true;
                        worms = Math.min(MAX_WORMS, worms + 1);
                        ev(E_WORMS, worms, hx, hookY);
                    }
                    break;
                case POWER:
                    if (inWater && Math.abs(o.x - hx) < 36 && Math.abs(o.y - hookY) < 36) {
                        o.dead = true;
                        if (o.sub == P_SHIELD) shield = true; else powerT[o.sub] = o.sub == P_COCOA ? COCOA_DUR : POWER_DUR;
                        ev(E_POWER, o.sub, hx, hookY);
                    }
                    break;
                default: break;
            }
            if (phase != Phase.FISH) return;
        }
        objs.removeIf(o -> o.dead);

        if (finale && mulletOut) {
            boolean any = false;
            for (Obj o : objs) if (o.kind == MULLET) any = true;
            if (!any) { ev(E_MULLET_MISS, 0, 0, 0); end(R_MULLET_MISS); }
        }
    }

    float catchR() { return powerT[P_MAGNET] > 0 ? 34 : 10; }

    void move(Obj o, float ts) {
        float dt = DT * ts;
        o.t += dt;
        switch (o.kind) {
            case GRAY:
                if (o.state == 0) {
                    o.x += o.vx * dt;
                    if ((o.vx > 0 && o.x > o.phase) || (o.vx < 0 && o.x < o.phase)) { o.state = 1; o.t = 0; }
                } else if (o.state == 1) {
                    o.y = o.baseY + (float) Math.sin(o.t * 6) * 3;
                    boolean near = Math.abs(o.x - HOLE_X) < 130 && Math.abs(o.y - hookY) < 110 && hookY < SURFACE;
                    if (o.t > 1.6f || near) {
                        o.state = 2; o.t = 0;
                        float mid = (FLOOR + SURFACE) / 2;
                        float ty = o.y > mid + 80 ? FLOOR + 50 : o.y < mid - 80 ? SURFACE - 50 : o.y + 70;
                        o.vy = (ty - o.y) / 0.6f;
                        o.vx = Math.signum(o.vx) * 300;
                        if (near) o.vx = Math.signum(o.x - HOLE_X + 0.01f) * 300;
                    }
                } else if (o.state == 2) {
                    o.x += o.vx * dt; o.y += o.vy * dt;
                    if (o.t > 0.6f) { o.state = 3; o.vx = Math.signum(o.vx) * 120; }
                } else o.x += o.vx * dt;
                break;
            case JELLY:
                o.x += o.vx * dt;
                o.y = o.baseY + (float) Math.sin(o.t * 1.3f + o.phase) * 45;
                break;
            case SHARK: {
                o.x += o.vx * dt;
                boolean approaching = (o.vx > 0 && o.x < HOLE_X) || (o.vx < 0 && o.x > HOLE_X);
                if (approaching && Math.abs(o.x - HOLE_X) < 320 && hookY < SURFACE)
                    o.y += clamp(hookY - o.y, -32 * dt, 32 * dt);
                o.y = clamp(o.y, FLOOR + 30, SURFACE - 30);
                break;
            }
            case CRAB:
                o.x += o.vx * dt;
                break;
            case MULLET:
                o.x += o.vx * dt;
                if (hooked >= 0 && hookY < SURFACE) o.y += clamp(hookY - FISH_HANG - o.y, -30 * dt, 30 * dt);
                break;
            case BUTTER:
                if (powerT[P_MAGNET] > 0 && hooked < 0 && hookY < SURFACE && Math.abs(o.x - HOLE_X) < 220)
                    o.y += clamp(hookY - o.y, -80 * dt, 80 * dt);
                o.x += o.vx * dt; o.y += o.vy * dt;
                break;
            default:
                o.x += o.vx * dt;
                o.y = o.baseY + (float) Math.sin(o.t * 2 + o.phase) * 10 + o.vy * o.t;
                break;
        }
        if (o.x < -200 || o.x > W + 200) o.dead = true;
    }

    void spawn(float ts) {
        float dt = DT * ts;
        int hazardGate = fish;
        // banners announce a new hazard tier
        int[] gates = {JELLY_AT, SHARK_AT, CRAB_AT};
        if (nextHazardBanner < 3 && fish >= gates[nextHazardBanner]) {
            int[] k = {JELLY, SHARK, CRAB};
            add(SEAL, k[nextHazardBanner], 1, SURFACE - 70 - rng.nextFloat() * 40, 95);
            ev(E_BANNER, k[nextHazardBanner], 0, 0);
            nextHazardBanner++;
        }

        if (finale) { finaleSpawn(dt); return; }

        fishTimer -= dt;
        if (fishTimer <= 0) {
            float act = activity();
            fishTimer = FISH_SPAWN / act * (0.7f + rng.nextFloat() * 0.6f);
            boolean gray = hasLure() && rng.nextFloat() < (hole.hot ? 0.35f : 0.3f) * (0.6f + hole.depth);
            float speed = 75 + rng.nextFloat() * 70 + fish * 0.8f;
            Obj o = add(gray ? GRAY : BUTTER, 0, rng.nextBoolean() ? 1 : -1, FLOOR + 40 + rng.nextFloat() * (SURFACE - FLOOR - 90), speed);
            if (gray) { o.phase = 250 + rng.nextFloat() * 700; o.vx = Math.signum(o.vx) * 170; }
        }

        hazTimer -= dt;
        if (hazTimer <= 0) {
            float ramp = Math.max(0.55f, 1 - 0.007f * fish);
            hazTimer = (2.6f + rng.nextFloat() * 2.2f) * ramp;
            float dep = hole.depth;
            float wObs = 1.0f, wJelly = hazardGate >= JELLY_AT ? 0.9f : 0, wShark = hazardGate >= SHARK_AT ? 0.5f + 0.8f * dep : 0,
                    wCrab = hazardGate >= CRAB_AT ? 0.9f - 0.5f * dep : 0;
            float r = rng.nextFloat() * (wObs + wJelly + wShark + wCrab);
            int dir = rng.nextBoolean() ? 1 : -1;
            float y = FLOOR + 50 + rng.nextFloat() * (SURFACE - FLOOR - 110);
            if ((r -= wObs) < 0) {
                Obj o = add(rng.nextBoolean() ? BARREL : BOOT, 0, dir, y, 55 + rng.nextFloat() * 45);
                o.vy = -4;
            } else if ((r -= wJelly) < 0) add(JELLY, 0, dir, FLOOR + 90 + rng.nextFloat() * (SURFACE - FLOOR - 170), 40 + rng.nextFloat() * 35);
            else if ((r -= wShark) < 0) add(SHARK, 0, dir, y, 170 + rng.nextFloat() * 70 + fish);
            else add(CRAB, 0, dir, SURFACE - 16, 95 + rng.nextFloat() * 30);
        }

        canTimer -= dt;
        if (canTimer <= 0) {
            canTimer = 9 + rng.nextFloat() * 6;
            if (wormsLost > 0 && worms < START_WORMS + up[Shop.Item.TACKLE.ordinal()] && rng.nextFloat() < 0.55f)
                add(CAN, 0, rng.nextBoolean() ? 1 : -1, FLOOR + 60 + rng.nextFloat() * 250, 55);
        }

        powTimer -= dt;
        if (powTimer <= 0) {
            powTimer = (15 + rng.nextFloat() * 10) * (1 - 0.15f * up[Shop.Item.LUCKY.ordinal()]);
            int p = rng.nextInt(NPOWER);
            if (p == P_LURE && up[Shop.Item.LURE.ordinal()] > 0) p = P_DOUBLE;
            add(POWER, p, rng.nextBoolean() ? 1 : -1, FLOOR + 60 + rng.nextFloat() * 270, 70);
        }
    }

    void finaleSpawn(float dt) {
        finaleT += dt;
        boolean clear = true;
        for (Obj o : objs) if (o.kind != SEAL && o.kind != MULLET) clear = false;
        if (finaleFish == 0 && !clear) finaleT = 0;  // wait for the water to clear first
        if (finaleT > 2.5f && finaleFish < 3) {
            boolean fishOut = false;
            for (Obj o : objs) if (o.kind == BUTTER) fishOut = true;
            if (!fishOut && (clear || finaleFish > 0)) {
                add(BUTTER, 0, rng.nextBoolean() ? 1 : -1, FLOOR + 80 + rng.nextFloat() * 220, 95);
                finaleFish++;
            }
        }
        // the Mullet comes when the third fish has been offered and either it is gone or you are holding a fish
        if (finaleFish >= 3 && !mulletOut) {
            boolean fishOut = false;
            for (Obj o : objs) if (o.kind == BUTTER) fishOut = true;
            if (!fishOut) {
                Obj m = add(MULLET, mulletGold ? 1 : 0, rng.nextBoolean() ? 1 : -1, FLOOR + 110 + rng.nextFloat() * 120, 70);
                m.x = m.vx > 0 ? -170 : W + 170;
                mulletOut = true;
                ev(E_MULLET_APPEAR, mulletGold ? 1 : 0, 0, 0);
            }
        }
    }

    Obj add(int kind, int sub, int dir, float y, float speed) {
        Obj o = new Obj();
        o.kind = kind; o.sub = sub; o.id = nextId++;
        o.x = dir > 0 ? -90 : W + 90;
        o.y = o.baseY = y;
        o.vx = dir * speed;
        o.phase = rng.nextFloat() * 6.28f;
        objs.add(o);
        return o;
    }

    void hit(int type, Obj o) {
        if (shield) { shield = false; ev(E_SHIELD, o.kind, HOLE_X, hookY); return; }
        ev(type, hooked, HOLE_X, hookY);
        loseWorm();
    }

    void loseWorm() {
        if (hooked >= 0) ev(E_KNOCK, -1, HOLE_X, hookY - FISH_HANG);
        hooked = -1;
        worms--; wormsLost++;
        rebait = REBAIT;
        ev(E_WORM_LOST, worms, HOLE_X, hookY);
        if (worms <= 0) end(R_WORMS);
    }

    void knockOff(int by) {
        ev(E_KNOCK, by, HOLE_X, hookY - FISH_HANG);
        Obj f = add(hooked, 0, rng.nextBoolean() ? 1 : -1, hookY - FISH_HANG, 260);
        f.x = HOLE_X; f.fleeing = true; f.state = 3;
        hooked = -1;
    }

    void bank() {
        int value = hooked == GRAY ? COIN_GRAY : COIN_BUTTER;
        if (powerT[P_DOUBLE] > 0) value *= 2;
        coins += value;
        fish++;
        if (hooked == GRAY) grays++;
        hole.stock = Math.max(0, hole.stock - 1);
        if (hole.hot) { hole.hotCaught++; if (hole.hotCaught >= 5) stamp(8); }
        ev(E_BANK, hooked, value, fish);
        hooked = -1;
        if (grays >= 15) stamp(6);
        if (fish >= 63) stamp(5);
        if (hole.stock <= hole.stockMax * 0.25f && hole.stock + 1 > hole.stockMax * 0.25f) ev(E_FISHED_OUT, 0, 0, 0);
        if (fish >= MULLET_AT && !finale) {
            finale = true; finaleT = 0;
            float gold = 0.01f + 0.01f * up[Shop.Item.LUCKY.ordinal()];
            mulletGold = rng.nextFloat() < gold;
            add(SEAL, MULLET, 1, SURFACE - 70, 95);
            ev(E_BANNER, MULLET, 0, 0);
        }
    }

    void mulletCaught() {
        int value = mulletGold ? COIN_GOLD : COIN_MULLET;
        coins += value;
        hooked = -1;
        stamp(4);
        if (wormsLost == 0) stamp(3);
        if (zaps >= 3) stamp(1);
        if (snips >= 3) stamp(2);
        if (mulletGold) stamp(9);
        ev(E_MULLET_CATCH, mulletGold ? 1 : 0, HOLE_X, hookY);
        end(R_MULLET);
    }

    void stamp(int id) {
        if (stampsEarned[id]) return;
        stampsEarned[id] = true;
        ev(E_STAMP, id, 0, 0);
    }

    void end(int r) {
        if (phase == Phase.OVER) return;
        reason = r;
        phase = Phase.OVER;
        ev(E_OVER, r, coins, fish);
    }

    void ev(int type, int a, float x, float y) { events.add(new Event(type, a, x, y)); }

    static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    static float sq(float v) { return v * v; }
}
