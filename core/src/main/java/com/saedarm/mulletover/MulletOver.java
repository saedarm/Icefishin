package com.saedarm.mulletover;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.ArrayList;
import java.util.zip.Deflater;

import static com.saedarm.mulletover.Art.*;

/** Screens, input, drawing and effects. Game rules live in Lake. */
public class MulletOver extends ApplicationAdapter {
    public static class Flags {
        public boolean solo, autoplay;
        public String shotFile, startScreen;
        public float shotSeconds;
    }

    enum Screen { TITLE, PLAY, RESULTS, SHOP, STAMPS, HELP, SETTINGS }

    static class Txt { BitmapFont f; String s; float x, y, w; Color c = new Color(); int align; }
    static class Part { float x, y, vx, vy, life, max, size, grav; Color c = new Color(); boolean world; }
    static class Floater { String s; float x, y, life; Color c = new Color(); }

    final Flags flags;
    Save save;
    Sfx sfx;
    OrthographicCamera cam;
    FitViewport vp;
    ShapeRenderer sr;
    SpriteBatch batch;
    BitmapFont f18, f26, f26o, f46, f110;
    final GlyphLayout gl = new GlyphLayout();

    Screen screen = Screen.TITLE;
    boolean paused;
    Lake lake;
    Bot bot;
    final Lake.Input in = new Lake.Input();
    float acc, t, realT, shake, freeze, flash, fadeIn;
    float kbHook = 300, lastMouseY = -1, reelAnim, swingAnim = -1, drillCrack;
    boolean useMouse = true, clicked;
    final Vector3 mouse = new Vector3();
    final ArrayList<Txt> texts = new ArrayList<>();
    int textN;
    final ArrayList<Part> parts = new ArrayList<>();
    final ArrayList<Floater> floaters = new ArrayList<>();
    String banner; float bannerT; Color bannerC = new Color();
    final ArrayList<Integer> newStamps = new ArrayList<>();
    int lastCoins, tripStartBank;
    String shopMsg = ""; float shopMsgT;
    final Color tmpC = new Color();
    float[] snowX = new float[70], snowY = new float[70];

    public MulletOver(Flags f) { flags = f == null ? new Flags() : f; }

    // ===================================================== setup
    @Override public void create() {
        save = new Save(); save.load();
        sfx = new Sfx(); sfx.sfxVol = save.sfx; sfx.musicVol = save.music;
        cam = new OrthographicCamera();
        vp = new FitViewport(1280, 720, cam);
        vp.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        sr = new ShapeRenderer(8000);
        batch = new SpriteBatch();
        FileHandle fh = Gdx.files.classpath("fonts/LilitaOne-Regular.ttf");
        if (!fh.exists()) fh = Gdx.files.internal("fonts/LilitaOne-Regular.ttf");
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(fh);
        f18 = font(gen, 20, 0); f26 = font(gen, 28, 0); f26o = font(gen, 28, 2.5f); f46 = font(gen, 48, 3.5f); f110 = font(gen, 112, 7);
        gen.dispose();
        for (int i = 0; i < snowX.length; i++) { snowX[i] = MathUtils.random(1280f); snowY[i] = MathUtils.random(720f); }
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        String s = flags.startScreen;
        if (s != null) {
            switch (s) {
                case "shop": screen = Screen.SHOP; break;
                case "stamps": screen = Screen.STAMPS; break;
                case "help": screen = Screen.HELP; break;
                case "settings": screen = Screen.SETTINGS; break;
                default: break;
            }
        }
        if (flags.solo) startTrip();
        sfx.music(screen == Screen.PLAY ? "scout" : "menu");
    }

    BitmapFont font(FreeTypeFontGenerator gen, int size, float border) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size; p.borderWidth = border; p.borderColor = INK; p.color = Color.WHITE;
        p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
        p.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
        BitmapFont f = gen.generateFont(p);
        f.setUseIntegerPositions(false);
        return f;
    }

    void startTrip() {
        lake = new Lake(System.nanoTime(), save.upgrades.clone());
        lake.autoBank = save.autoBank;
        bot = new Bot(0.85f, System.nanoTime());
        screen = Screen.PLAY; paused = false;
        parts.clear(); floaters.clear(); newStamps.clear(); banner = null;
        tripStartBank = save.coinsBank;
        fadeIn = 1; lastCoins = 0;
        if ("late".equals(flags.startScreen)) { lake.fish = 40; lake.nextHazardBanner = 3; }
        if ("finale".equals(flags.startScreen)) { lake.fish = 59; lake.nextHazardBanner = 3; }
        sfx.music("scout");
        showBanner("Find a good spot!", WHITE);
    }

    @Override public void resize(int w, int h) { vp.update(w, h, true); }

    // ===================================================== frame
    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        realT += dt;
        sfx.update(dt);
        vp.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY(), 0));
        clicked = Gdx.input.justTouched();

        if (screen == Screen.PLAY) updatePlay(dt);
        else t += dt;
        updateFx(dt);

        Gdx.gl.glClearColor(0.07f, 0.13f, 0.3f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        vp.apply();
        float sx = shake > 0 ? MathUtils.random(-1f, 1f) * shake * 14 : 0, sy = shake > 0 ? MathUtils.random(-1f, 1f) * shake * 14 : 0;
        cam.position.set(640 + sx, 360 + sy, 0);
        cam.update();
        sr.setProjectionMatrix(cam.combined);
        batch.setProjectionMatrix(cam.combined);
        textN = 0;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        switch (screen) {
            case TITLE: drawTitle(); break;
            case PLAY: drawPlay(); break;
            case RESULTS: drawResults(); break;
            case SHOP: drawShop(); break;
            case STAMPS: drawStamps(); break;
            case HELP: drawHelp(); break;
            case SETTINGS: drawSettings(); break;
        }
        if (fadeIn > 0) { sr.setColor(1, 1, 1, fadeIn); sr.rect(-50, -50, 1400, 820); }
        sr.end();
        batch.begin();
        for (int i = 0; i < textN; i++) {
            Txt x = texts.get(i);
            x.f.setColor(x.c);
            x.f.draw(batch, x.s, x.x, x.y, x.w, x.align, true);
        }
        if (save.showFps) { f18.setColor(Color.WHITE); f18.draw(batch, Gdx.graphics.getFramesPerSecond() + " fps", 8, 714); }
        batch.end();

        if (Gdx.input.isKeyJustPressed(Keys.F11)) toggleFullscreen();
        shot();
    }

    void toggleFullscreen() {
        save.fullscreen = !save.fullscreen; save.save();
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        else Gdx.graphics.setWindowedMode(1280, 720);
    }

    void shot() {
        if (flags.shotFile == null || realT < flags.shotSeconds) return;
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(flags.shotFile), pm, Deflater.DEFAULT_COMPRESSION, true);
        pm.dispose();
        flags.shotFile = null;
        Gdx.app.exit();
    }

    // ===================================================== play update
    void updatePlay(float dt) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Keys.P)) { paused = !paused; sfx.play("click"); }
        if (paused) return;
        if (freeze > 0) { freeze -= dt; return; }
        t += dt;
        readInput(dt);
        acc += dt;
        while (acc >= Lake.DT) {
            acc -= Lake.DT;
            if (flags.autoplay) bot.fill(lake, in);
            lake.tick(in);
            handleEvents();
            if (lake.phase == Lake.Phase.OVER) break;
        }
        if (lake.phase == Lake.Phase.FISH && lake.hooked >= 0 && lake.hookY > Lake.SURFACE - 200) reelAnim += dt * 3;
        if (swingAnim >= 0) { swingAnim += dt * 5; if (swingAnim > 1) swingAnim = -1; }
        for (Lake.Obj o : lake.objs) if (o.kind != Lake.CRAB && MathUtils.random() < dt * 0.6f) bubble(o.x, o.y, false);
        if (MathUtils.random() < dt * 3) bubble(MathUtils.random(1280f), Lake.FLOOR + 10, false);
        if (lake.coins != lastCoins) lastCoins = lake.coins;
    }

    void readInput(float dt) {
        if (flags.autoplay) return;
        boolean left = Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT);
        boolean right = Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT);
        in.moveX = (right ? 1 : 0) - (left ? 1 : 0);
        boolean space = Gdx.input.isKeyJustPressed(Keys.SPACE);
        switch (lake.phase) {
            case SCOUT:
                if (space) in.presses |= Lake.Input.ACTION;
                if (Gdx.input.isKeyJustPressed(Keys.E) || Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.S)
                        || Gdx.input.isKeyJustPressed(Keys.DOWN)) in.presses |= Lake.Input.DRILL;
                break;
            case DRILL:
                if (space || clicked) in.presses |= Lake.Input.ACTION;
                if (Gdx.input.isKeyJustPressed(Keys.R) || Gdx.input.isKeyJustPressed(Keys.BACKSPACE)) in.presses |= Lake.Input.PACK;
                break;
            case FISH: {
                boolean up = Gdx.input.isKeyPressed(Keys.W) || Gdx.input.isKeyPressed(Keys.UP);
                boolean down = Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN);
                if (up || down) { useMouse = false; kbHook = MathUtils.clamp(kbHook + ((up ? 1 : 0) - (down ? 1 : 0)) * 650 * dt, Lake.HOOK_MIN, Lake.HOOK_MAX); }
                if (Math.abs(mouse.y - lastMouseY) > 0.5f) { if (lastMouseY >= 0) useMouse = true; lastMouseY = mouse.y; }
                if (useMouse) kbHook = mouse.y;
                in.hookY = kbHook;
                if (clicked || space) in.presses |= Lake.Input.BANK;
                if (Gdx.input.isKeyJustPressed(Keys.R)) in.presses |= Lake.Input.PACK;
                in.moveX = 0;
                break;
            }
            default: break;
        }
    }

    void handleEvents() {
        for (Lake.Event e : lake.events) {
            switch (e.type) {
                case Lake.E_STEP: sfx.play("step", 0.5f, MathUtils.random(0.9f, 1.1f), 0); snowPuff(640 + (e.x - camX()) - 640, 3); break;
                case Lake.E_PING: sfx.play("ping"); break;
                case Lake.E_DRILL_START: showBanner(e.a == 1 ? "Chip the skin of ice!" : "SPACE when the needle is in the green!", WHITE); sfx.play("click"); break;
                case Lake.E_CHIP:
                    swingAnim = 0;
                    drillCrack = 1 - e.y;
                    if (e.a == 2) { sfx.play("chip", 1, 1 + lake.combo * 0.05f, 0); iceChips(14); if (lake.combo >= 2) floater("x" + lake.combo, scoutPenScreenX(), 300, GOLD); }
                    else if (e.a == 1) { sfx.play("chip", 0.7f, 0.8f, 0); iceChips(6); }
                    else { sfx.play("chip_miss"); floater("Slipped!", scoutPenScreenX(), 300, ICE); }
                    if (e.a > 0 && e.y < 0.5f) sfx.play("crack", 0.6f, 1, 0);
                    break;
                case Lake.E_BREAK: case Lake.E_REOPEN:
                    sfx.play("break"); sfx.play("splash");
                    flash = 1; fadeIn = 0.9f;
                    sfx.music("play");
                    Lake.Hole h = lake.drillHole;
                    if (h != null && h.hot) showBanner("Bubble spot! Fish are biting!", GOLD);
                    else showBanner(h == null ? "" : activityWord(h.density), WHITE);
                    break;
                case Lake.E_SPLASH: splash(Lake.HOLE_X, Lake.ICE_TOP - 10, 18); break;
                case Lake.E_BITE: sfx.play("bite"); sfx.play("splash", 0.4f, 1.4f, 0); splash(e.x, e.y, 6); break;
                case Lake.E_BANK: {
                    sfx.play("bank"); sfx.play("coin", 0.6f, 1, 0);
                    floater("+" + (int) e.x, 420, 600, GOLD);
                    splash(Lake.HOLE_X, Lake.ICE_TOP, 5);
                    break;
                }
                case Lake.E_KNOCK: sfx.play(e.a == Lake.BARREL ? "bonk" : e.a == Lake.BOOT ? "thud" : "fish_lost"); if (e.a >= 0) floater("Knocked off!", e.x, e.y, WHITE); shake = Math.max(shake, 0.2f); break;
                case Lake.E_ZAP: sfx.play("zap"); shake = 0.6f; flash = 0.6f; floater("ZAP!", e.x, e.y + 30, hex("fff27a")); break;
                case Lake.E_CHOMP: sfx.play("chomp"); shake = 0.5f; floater("CHOMP!", e.x, e.y + 30, WHITE); break;
                case Lake.E_SNIP: sfx.play("snip"); shake = 0.35f; floater("SNIP!", Lake.HOLE_X, Lake.SURFACE - 40, WHITE); break;
                case Lake.E_WORM_LOST: sfx.play("lose_worm", 0.8f, 1, 0); if (e.a > 0) floater(e.a + (e.a == 1 ? " worm left" : " worms left"), 150, 640, WORM); break;
                case Lake.E_WORMS: sfx.play("worms"); floater("+1 worm", e.x, e.y + 20, WORM); break;
                case Lake.E_POWER: sfx.play("powerup"); showBanner(Lake.POWER_NAMES[e.a] + "!", POWER_COL[e.a]); sparkle(e.x, e.y, POWER_COL[e.a]); break;
                case Lake.E_POWER_END: floater(Lake.POWER_NAMES[e.a] + " wore off", 640, 520, WHITE); break;
                case Lake.E_SHIELD: sfx.play("bubble"); sfx.play("bonk", 0.5f, 1.6f, 0); floater("Shield popped!", e.x, e.y + 30, POWER_COL[1]); sparkle(e.x, e.y, POWER_COL[1]); break;
                case Lake.E_BANNER: sfx.play("bubble"); break;
                case Lake.E_MULLET_APPEAR: sfx.play("mullet_appear"); showBanner(e.a == 1 ? "The GOLDEN Mullet!" : "Here comes the Mullet!", e.a == 1 ? GOLD : hex("ff8a6a")); shake = 0.3f; break;
                case Lake.E_MULLET_CATCH: sfx.play("mullet"); sfx.play("reel"); freeze = 0.6f; flash = 1; shake = 0.8f; showBanner("YOU CAUGHT THE MULLET!", GOLD); sparkle(e.x, e.y, GOLD); sparkle(e.x, e.y, WHITE); break;
                case Lake.E_MULLET_MISS: sfx.play("fish_lost"); showBanner("The Mullet got away...", WHITE); break;
                case Lake.E_PACK: sfx.play("click"); sfx.music("scout"); showBanner("Packed up. Find a new spot!", WHITE); fadeIn = 0.7f; break;
                case Lake.E_FISHED_OUT: showBanner("Bites are slowing down... (R to move)", ICE); break;
                case Lake.E_DUSK: showBanner("Sun's going down! 1 minute left", ORANGE); break;
                case Lake.E_STAMP: {
                    int bit = 1 << e.a;
                    if ((save.stamps & bit) == 0) { save.stamps |= bit; newStamps.add(e.a); sfx.play("coin"); floater("STAMP: " + Lake.STAMPS[e.a], 640, 560, GOLD); }
                    break;
                }
                case Lake.E_OVER: endTrip(); break;
                default: break;
            }
        }
        lake.events.clear();
    }

    String activityWord(float d) {
        if (d > 0.8f) return "Great spot! The water's busy.";
        if (d > 0.5f) return "Decent spot.";
        if (d > 0.25f) return "Kind of quiet down there...";
        return "Dead water. Maybe move?";
    }

    void endTrip() {
        sfx.play(lake.reason == Lake.R_MULLET ? "mullet" : "gameover");
        save.coinsBank += lake.coins;
        save.totalFish += lake.fish;
        if (lake.reason == Lake.R_MULLET) save.mullets++;
        if (lake.coins > save.bestCoins) save.bestCoins = lake.coins;
        save.save();
        resultsDelay = lake.reason == Lake.R_MULLET ? 2.2f : 1.4f;
    }

    float resultsDelay = -1;

    void updateFx(float dt) {
        shake = Math.max(0, shake - dt * 1.8f);
        flash = Math.max(0, flash - dt * 2.5f);
        fadeIn = Math.max(0, fadeIn - dt * 2.2f);
        bannerT -= dt;
        shopMsgT -= dt;
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part p = parts.get(i);
            p.life -= dt; p.x += p.vx * dt; p.y += p.vy * dt; p.vy += p.grav * dt;
            if (p.life <= 0) parts.remove(i);
        }
        for (int i = floaters.size() - 1; i >= 0; i--) {
            Floater f = floaters.get(i);
            f.life -= dt; f.y += 40 * dt;
            if (f.life <= 0) floaters.remove(i);
        }
        for (int i = 0; i < snowX.length; i++) {
            snowY[i] -= (30 + i % 5 * 8) * dt; snowX[i] += MathUtils.sin(realT + i) * 15 * dt;
            if (snowY[i] < 0) { snowY[i] = 730; snowX[i] = MathUtils.random(1280f); }
        }
        if (resultsDelay > 0) { resultsDelay -= dt; if (resultsDelay <= 0) { screen = Screen.RESULTS; sfx.music("menu"); fadeIn = 0.8f; } }
    }

    // ===================================================== fx helpers
    void showBanner(String s, Color c) { if (s == null || s.isEmpty()) return; banner = s; bannerT = 2.6f; bannerC.set(c); }

    void floater(String s, float x, float y, Color c) {
        Floater f = new Floater(); f.s = s; f.x = x; f.y = y; f.life = 1.4f; f.c.set(c); floaters.add(f);
    }

    Part part(float x, float y, float vx, float vy, float life, float size, Color c, float grav) {
        Part p = new Part(); p.x = x; p.y = y; p.vx = vx; p.vy = vy; p.life = p.max = life; p.size = size; p.c.set(c); p.grav = grav;
        parts.add(p); return p;
    }

    void bubble(float x, float y, boolean big) {
        part(x + MathUtils.random(-6f, 6f), y, MathUtils.random(-8f, 8f), MathUtils.random(40f, 80f), 2.5f, big ? 6 : MathUtils.random(2f, 4.5f), hex("d8f3ff"), 0);
    }

    void splash(float x, float y, int n) {
        for (int i = 0; i < n; i++) part(x, y, MathUtils.random(-120f, 120f), MathUtils.random(120f, 320f), 0.8f, MathUtils.random(3f, 7f), hex("bfe9ff"), -700);
    }

    void sparkle(float x, float y, Color c) {
        for (int i = 0; i < 18; i++) { float a = MathUtils.random(6.28f), v = MathUtils.random(80f, 260f); part(x, y, MathUtils.cos(a) * v, MathUtils.sin(a) * v, 0.9f, MathUtils.random(3f, 6f), c, 0); }
    }

    void iceChips(int n) {
        float x = scoutPenScreenX() + lake.facing * 50;
        for (int i = 0; i < n; i++) part(x, SY, MathUtils.random(-160f, 160f), MathUtils.random(100f, 300f), 0.7f, MathUtils.random(2.5f, 6f), i % 2 == 0 ? WHITE : ICE, -800);
    }

    void snowPuff(float x, int n) {
        for (int i = 0; i < n; i++) part(x, SY + 4, MathUtils.random(-50f, 50f), MathUtils.random(20f, 70f), 0.5f, MathUtils.random(2f, 4f), SNOW, -150);
    }

    // ===================================================== text + buttons
    void text(BitmapFont f, String s, float x, float y, Color c, int align, float w) {
        if (textN >= texts.size()) texts.add(new Txt());
        Txt tx = texts.get(textN++);
        tx.f = f; tx.s = s; tx.x = align == Align.center ? x - w / 2 : align == Align.right ? x - w : x; tx.y = y; tx.c.set(c); tx.align = align; tx.w = w;
    }

    void textC(BitmapFont f, String s, float x, float y, Color c) { text(f, s, x, y, c, Align.center, 1200); }

    boolean button(String label, float cx, float cy, float w, float h) { return button(label, cx, cy, w, h, true); }

    boolean button(String label, float cx, float cy, float w, float h, boolean enabled) {
        boolean hover = enabled && Math.abs(mouse.x - cx) < w / 2 && Math.abs(mouse.y - cy) < h / 2;
        float g = hover ? 4 : 0;
        float x = cx - w / 2 - g / 2, y = cy - h / 2 - g / 2;
        rr(sr, x - O, y - O - 4, w + g + 2 * O, h + g + 2 * O, h / 2 + O, alpha(INK, 0.5f));
        rrect(sr, x, y, w + g, h + g, (h + g) / 2, enabled ? hex(hover ? "d9fbff" : "a9e7f7") : hex("8aa0ad"));
        rr(sr, x + 6, y + (h + g) * 0.5f, w + g - 12, (h + g) * 0.42f, (h + g) * 0.21f, alpha(WHITE, enabled ? 0.75f : 0.3f));
        text(f26, label, cx, cy + 12, enabled ? NAVY : hex("4b5a66"), Align.center, w);
        if (hover && clicked) { sfx.play("click"); return true; }
        return false;
    }

    void panel(float x, float y, float w, float h) {
        rr(sr, x + 6, y - 8, w, h, 22, alpha(INK, 0.35f));
        rrect(sr, x, y, w, h, 22, hex("2f6fc9"));
        rr(sr, x + 10, y + 10, w - 20, h - 20, 16, hex("4d8fe0"));
    }

    // ===================================================== scenes: fishing
    static final float PEN_X = 800;

    void drawWaterScene(float time, boolean withHole) {
        // sky
        sr.rect(0, Lake.SURFACE, 1280, 720 - Lake.SURFACE, SKY_BOT, SKY_BOT, SKY_TOP, SKY_TOP);
        // far hills and trees
        for (int i = 0; i < 6; i++) flat(sr, i * 260 + 60, 520, 420, 170, hex("dcefff"));
        for (int i = 0; i < 9; i++) {
            float x = i * 150 + 30 + (i % 2) * 40;
            sr.setColor(hex("3e7e78")); sr.triangle(x - 26, 510, x + 26, 510, x, 590 + (i % 3) * 14);
            sr.setColor(WHITE); sr.triangle(x - 10, 560 + (i % 3) * 10, x + 10, 560 + (i % 3) * 10, x, 590 + (i % 3) * 14);
        }
        flat(sr, 640, 480, 1600, 110, SNOW_SHADE);
        // snow surface and ice cross-section
        sr.setColor(SNOW); sr.rect(0, Lake.SURFACE, 1280, Lake.ICE_TOP - Lake.SURFACE + 14);
        sr.rect(0, Lake.SURFACE, 1280, 16, ICE_DARK, ICE_DARK, ICE, ICE);
        // water
        sr.rect(0, Lake.FLOOR, 1280, Lake.SURFACE - Lake.FLOOR, WATER_BOT, WATER_BOT, WATER_TOP, WATER_TOP);
        // light rays
        for (int i = 0; i < 4; i++) {
            float x = 200 + i * 300 + MathUtils.sin(time * 0.4f + i) * 30;
            sr.setColor(1, 1, 1, 0.06f);
            sr.triangle(x - 40, Lake.SURFACE, x + 40, Lake.SURFACE, x + 120, Lake.FLOOR + 40);
        }
        // floor rocks
        sr.setColor(ROCK_DARK); sr.rect(0, 0, 1280, Lake.FLOOR);
        for (int i = 0; i < 14; i++) {
            float x = i * 100 + (i * 37 % 50);
            oval(sr, x, Lake.FLOOR + 2, 90 + (i * 13 % 40), 34 + (i * 7 % 20), i % 2 == 0 ? ROCK : hex("4aa19a"));
        }
        for (int i = 0; i < 7; i++) {
            float x = 80 + i * 190;
            for (int k = 0; k < 4; k++) line(sr, x, Lake.FLOOR + k * 18, x + MathUtils.sin(time * 1.5f + i + k) * 8, Lake.FLOOR + 18 + k * 18, 7, hex("3fb37f"));
        }
        // ice edge line and the hole cut through it
        sr.setColor(INK); sr.rect(0, Lake.SURFACE - 3, 1280, 3);
        sr.setColor(INK); sr.rect(0, Lake.ICE_TOP + 12, 1280, 2);
        if (withHole) {
            sr.rect(Lake.HOLE_X - 58, Lake.SURFACE - 3, 116, Lake.ICE_TOP - Lake.SURFACE + 14, WATER_TOP, WATER_TOP, hex("3a78c9"), hex("3a78c9"));
            sr.setColor(INK); sr.rect(Lake.HOLE_X - 61, Lake.SURFACE - 3, 3, Lake.ICE_TOP - Lake.SURFACE + 17); sr.rect(Lake.HOLE_X + 58, Lake.SURFACE - 3, 3, Lake.ICE_TOP - Lake.SURFACE + 17);
            oval(sr, Lake.HOLE_X, Lake.ICE_TOP + 12, 130, 26, hex("2f62b0"));
            flat(sr, Lake.HOLE_X, Lake.ICE_TOP + 14, 100, 14, hex("4f8fe0"));
        }
    }

    void drawPlay() {
        if (lake.phase == Lake.Phase.FISH || (lake.phase == Lake.Phase.OVER && lake.hole != null)) drawFishing();
        else drawScout();
        drawParts(false);
        // floaters + banner
        for (Floater f : floaters) textC(f26o, f.s, f.x, f.y, alpha(f.c, Math.min(1, f.life * 2)));
        if (banner != null && bannerT > 0) {
            float pop = Math.min(1, (2.6f - bannerT) * 6);
            float a = Math.min(1, bannerT * 2);
            rr(sr, 640 - 380, 610 - 34 * pop, 760, 68 * pop, 30, alpha(INK, 0.45f * a));
            textC(f46, banner, 640, 632, alpha(bannerC, a));
        }
        if (flash > 0) { sr.setColor(1, 1, 1, flash * 0.5f); sr.rect(0, 0, 1280, 720); }
        if (paused) drawPause();
    }

    void drawFishing() {
        Lake g = lake;
        drawWaterScene(t, true);
        if (g.powerT[Lake.P_COCOA] > 0) { sr.setColor(0.6f, 0.35f, 0.15f, 0.12f); sr.rect(0, Lake.FLOOR, 1280, Lake.SURFACE - Lake.FLOOR); }
        drawParts(true);
        // objects
        for (Lake.Obj o : g.objs) {
            float d = Math.signum(o.vx == 0 ? 1 : o.vx);
            switch (o.kind) {
                case Lake.BUTTER: butter(sr, o.x, o.y, d, o.t); break;
                case Lake.GRAY: grayFish(sr, o.x, o.y, d, o.t); break;
                case Lake.MULLET: mullet(sr, o.x, o.y, d, o.t, o.sub == 1); break;
                case Lake.SHARK: shark(sr, o.x, o.y, d, o.t); break;
                case Lake.JELLY: jelly(sr, o.x, o.y, o.t); break;
                case Lake.CRAB: crab(sr, o.x, o.y, d, o.t); break;
                case Lake.BARREL: barrel(sr, o.x, o.y, o.t); break;
                case Lake.BOOT: boot(sr, o.x, o.y, d, o.t); break;
                case Lake.CAN: can(sr, o.x, o.y, o.t); break;
                case Lake.POWER: power(sr, o.x, o.y, o.sub, o.t); break;
                case Lake.SEAL:
                    banner(sr, o.x, o.y, d, o.t);
                    seal(sr, o.x, o.y, d, o.t);
                    float bx = d > 0 ? o.x - 80 - 150 : o.x + 80 + 150;
                    textC(f26, sealText(o.sub), bx, o.y + 14 + MathUtils.sin(o.t * 5) * 4, NAVY);
                    break;
                default: break;
            }
        }
        // bucket + caught pile
        float bx = 380, by = Lake.ICE_TOP + 4;
        int pile = Math.min(g.fish, 14);
        for (int i = 0; i < pile; i++) {
            float px = bx - 110 - (i % 5) * 26 + (i / 5) * 12, py = by + 8 + (i / 5) * 18;
            butter(sr, px, py, i % 2 == 0 ? 1 : -1, 0);
        }
        bucket(sr, bx, by);
        textC(f26, g.fish + " Fish", bx, by + 52, NAVY);
        // penguin, rod and line
        float tipX = PEN_X - 170, tipY = Lake.ICE_TOP + 4 + 130 + MathUtils.sin(t * 2) * 2;
        penguinSitting(sr, PEN_X, Lake.ICE_TOP + 4, t, reelAnim);
        float hy = g.hookY;
        if (hy < Lake.ICE_TOP + 10) {
            line(sr, tipX, tipY, Lake.HOLE_X, Lake.ICE_TOP + 16, 2, hex("f2f6fa"));
            line(sr, Lake.HOLE_X, Lake.ICE_TOP + 16, Lake.HOLE_X, hy + 6, 2, hex("f2f6fa"));
        } else line(sr, tipX, tipY, Lake.HOLE_X, hy + 6, 2, hex("f2f6fa"));
        if (g.shield) { sr.setColor(0.37f, 0.88f, 1, 0.35f); sr.circle(Lake.HOLE_X, hy - (g.hooked >= 0 ? 18 : 0), 46 + MathUtils.sin(t * 6) * 3, 28); }
        if (g.powerT[Lake.P_MAGNET] > 0) { sr.setColor(1, 0.3f, 0.3f, 0.18f + 0.08f * MathUtils.sin(t * 10)); sr.circle(Lake.HOLE_X, hy, 50, 24); }
        if (g.hooked >= 0) {
            float fy = hy - Lake.FISH_HANG + MathUtils.sin(t * 9) * 3;
            if (g.hooked == Lake.GRAY) grayFish(sr, Lake.HOLE_X + 28, fy, -1, t * 2); else butter(sr, Lake.HOLE_X + 28, fy, -1, t * 2);
        }
        hook(sr, Lake.HOLE_X, hy, g.hooked < 0 && g.rebait <= 0, t);
        if (g.powerT[Lake.P_DOUBLE] > 0) { sr.setColor(GOLD); sr.circle(Lake.HOLE_X - 6, hy - 10, 5 + MathUtils.sin(t * 8), 8); }
        if (g.hooked >= 0 && hy >= Lake.BANK_Y && !g.autoBank && !(g.finale && g.finaleFish >= 3))
            textC(f26o, "CLICK!", Lake.HOLE_X, hy + 70 + MathUtils.sin(t * 8) * 4, GOLD);
        drawHud(true);
    }

    String sealText(int k) {
        switch (k) {
            case Lake.JELLY: return "JELLYFISH AHEAD!";
            case Lake.SHARK: return "SHARKS! WATCH OUT!";
            case Lake.CRAB: return "CRABS CUT LINES!";
            default: return "THE MULLET IS NEAR!";
        }
    }

    void drawHud(boolean fishing) {
        Lake g = lake;
        // worms + coins panel
        rr(sr, 14, 640, 330, 66, 18, alpha(INK, 0.35f));
        rr(sr, 18, 646, 322, 56, 15, alpha(WHITE, 0.7f));
        for (int i = 0; i < 3; i++) line(sr, 42 + i * 9, 674 + (i % 2) * 8, 51 + i * 9, 674 + ((i + 1) % 2) * 8, 8, WORM);
        text(f26, "x" + g.worms, 76, 688, NAVY, Align.left, 80);
        circle(sr, 150, 674, 13, GOLD);
        text(f26, "" + g.coins, 170, 688, NAVY, Align.left, 90);
        text(f18, g.finale ? "MULLET!" : g.fish + "/" + Lake.MULLET_AT, 250, 684, g.finale ? RED : NAVY, Align.left, 90);
        // day clock: sun moving across an arc
        float frac = Math.min(1, g.time / g.dayLen);
        float cx = 1100, cy = 650;
        rr(sr, 990, 640, 220, 66, 18, alpha(INK, 0.35f));
        rr(sr, 994, 646, 212, 56, 15, alpha(WHITE, 0.7f));
        float a = MathUtils.PI * (1 - frac);
        Color sun = frac > 0.8f ? ORANGE : GOLD;
        circle(sr, cx - 50 + MathUtils.cos(a) * 40, cy + 4 + MathUtils.sin(a) * 28, 9, sun);
        int left = (int) g.dayLeft();
        text(f26, left / 60 + ":" + String.format("%02d", left % 60), 1150, 688, left < 60 ? RED : NAVY, Align.center, 100);
        // powers
        float px = 380;
        for (int p = 0; p < Lake.NPOWER; p++) {
            boolean on = g.powerT[p] > 0 || (p == Lake.P_SHIELD && g.shield);
            if (!on) continue;
            power(sr, px, 674, p, t);
            if (p != Lake.P_SHIELD) text(f18, "" + (int) Math.ceil(g.powerT[p]), px, 646, WHITE, Align.center, 60);
            px += 66;
        }
        if (fishing) {
            // hole activity
            rr(sr, 14, 14, 250, 48, 14, alpha(INK, 0.35f));
            text(f18, "Bites", 28, 46, WHITE, Align.left, 60);
            int dots = Math.round(g.activity() / 1.4f * 5 + 0.4f);
            for (int i = 0; i < 5; i++) { sr.setColor(i < dots ? BUTTER : alpha(WHITE, 0.25f)); sr.circle(100 + i * 30, 38, 10, 12); }
            if (!g.finale) text(f18, "R: pack up and move    ESC: pause", 1266, 44, alpha(WHITE, 0.8f), Align.right, 600);
            else text(f18, g.finaleFish >= 3 ? "Keep a fish on the hook for the Mullet!" : "Catch 2, keep the 3rd on the hook!", 1266, 44, GOLD, Align.right, 700);
        }
    }

    // ===================================================== scenes: scouting
    static final float SY = 330;   // snow surface on the scouting map
    static final float SCALE_ICE = 4.2f;

    float camX() { return MathUtils.clamp(lake.penX - 640, 0, Lake.LAKE_W - 1280); }

    float scoutPenScreenX() { return lake.penX - camX(); }

    float floorY(float wx) { return 24 + (1 - lake.depthAt(wx)) * 150; }

    void drawScout() {
        Lake g = lake;
        float cx = camX();
        // sky + parallax mountains
        sr.rect(0, SY - 10, 1280, 730 - SY, SKY_BOT, SKY_BOT, SKY_TOP, SKY_TOP);
        for (int i = -1; i < 8; i++) {
            float x = i * 260 - (cx * 0.15f) % 260;
            sr.setColor(hex("c6def0")); sr.triangle(x - 170, SY + 20, x + 170, SY + 20, x, SY + 230 + (i & 1) * 50);
            sr.setColor(WHITE); sr.triangle(x - 50, SY + 168 + (i & 1) * 36, x + 50, SY + 168 + (i & 1) * 36, x, SY + 230 + (i & 1) * 50);
        }
        for (int i = -1; i < 8; i++) {
            float x = i * 200 - (cx * 0.4f) % 200;
            flat(sr, x, SY + 34, 260, 90, hex("e3f2fc"));
        }
        // water body under the ice
        sr.rect(0, 0, 1280, SY, WATER_DEEP, WATER_DEEP, hex("2a5aa8"), hex("2a5aa8"));
        // lake floor, faint unless sonar reveals it
        for (int sx = 0; sx < 1280; sx += Lake.CELL) {
            float wx = cx + sx;
            float rev = reveal(wx);
            sr.setColor(tmpC.set(WATER_DEEP).lerp(ROCK, 0.3f + 0.65f * rev));
            sr.rect(sx, 0, Lake.CELL, floorY(wx));
        }
        // fish shadows
        for (Lake.Shadow s : g.shadows) {
            float x = s.x - cx;
            if (x < -60 || x > 1340) continue;
            float top = SY - g.thickAt(s.x) * SCALE_ICE - 20, bot = floorY(s.x) + 16;
            float y = bot + s.y * (top - bot);
            float rev = reveal(s.x);
            float near = s.y > 0.8f ? 0.12f : 0.05f;
            float a = near + 0.6f * rev;
            float d = Math.signum(s.vx);
            sr.setColor(alpha(rev > 0.2f ? BUTTER : INK, a));
            sr.ellipse(x - 18 * s.size, y - 7 * s.size, 36 * s.size, 14 * s.size);
            sr.triangle(x - d * 16 * s.size, y, x - d * 30 * s.size, y + 9 * s.size, x - d * 30 * s.size, y - 9 * s.size);
        }
        // bubble spot: bubbles rise from the bottom and collect under the ice
        float hx = g.hotX - cx;
        if (hx > -200 && hx < 1480) {
            for (int i = 0; i < 12; i++) {
                float ph = (t * 0.5f + i * 0.083f) % 1f;
                float by = floorY(g.hotX) + ph * (SY - g.thickAt(g.hotX) * SCALE_ICE - floorY(g.hotX));
                sr.setColor(alpha(WHITE, 0.55f)); sr.circle(hx + MathUtils.sin(t * 2 + i) * 24 + (i % 5 - 2) * 14, by, 3 + i % 3, 8);
            }
            for (int i = 0; i < 7; i++) flat(sr, hx - 70 + i * 22, SY + 3, 16 + (i % 3) * 6, 5, alpha(hex("bfe9ff"), 0.9f));
        }
        // ice slab, thickness from the profile; cracks where it is thin
        for (int sx = 0; sx < 1280; sx += Lake.CELL) {
            float wx = cx + sx;
            float th = g.thickAt(wx) * SCALE_ICE;
            sr.setColor(ICE); sr.rect(sx, SY - th, Lake.CELL + 1, th);
            sr.setColor(ICE_DARK); sr.rect(sx, SY - th, Lake.CELL + 1, 4);
            if (g.thickAt(wx) < 9 && ((int) (wx / Lake.CELL)) % 3 == 0) line(sr, sx, SY, sx + 10, SY - th * 0.7f, 2, alpha(WHITE, 0.9f));
        }
        sr.setColor(SNOW); sr.rect(0, SY - 2, 1280, 10);
        // shores with pines
        drawShore(Lake.SHORE - cx, -1);
        drawShore(Lake.LAKE_W - Lake.SHORE - cx, 1);
        // holes
        for (Lake.Hole h : g.holes) {
            float x = h.x - cx;
            if (x < -80 || x > 1360) continue;
            oval(sr, x, SY + 6, 74, 18, hex("2f62b0"));
            line(sr, x + 40, SY + 4, x + 40, SY + 60, 3, INK);
            tri(sr, x + 40, SY + 60, x + 40, SY + 40, x + 66, SY + 50, h.stock > h.stockMax * 0.25f ? RED : hex("888888"));
        }
        // ping ring
        if (g.pingT > 0) {
            float r = (Lake.PING_SHOW - g.pingT) / Lake.PING_SHOW * g.pingRadius() * 1.1f;
            float px = g.pingX - cx;
            for (int i = 0; i < 40; i++) {
                float a0 = i / 40f * MathUtils.PI2, a1 = (i + 1) / 40f * MathUtils.PI2;
                line(sr, px + MathUtils.cos(a0) * r, SY - 40 + MathUtils.sin(a0) * r * 0.55f, px + MathUtils.cos(a1) * r, SY - 40 + MathUtils.sin(a1) * r * 0.55f, 3, alpha(hex("7dffb0"), g.pingT / Lake.PING_SHOW));
            }
        }
        drawParts(true);
        // penguin
        float px = g.penX - cx;
        boolean moving = in.moveX != 0 && g.phase == Lake.Phase.SCOUT;
        penguinWalk(sr, px, SY + 4, g.facing, t, moving, g.phase == Lake.Phase.DRILL ? (swingAnim >= 0 ? 1 - swingAnim : 1) : -1);
        // drilling: cracks and the timing meter
        if (g.phase == Lake.Phase.DRILL) {
            float dx = g.drillX - cx;
            float dmg = 1 - Math.max(0, g.iceHp) / g.iceMax;
            for (int i = 0; i < 7; i++) {
                float a = -MathUtils.PI / 2 + (i - 3) * 0.35f;
                float len = dmg * (40 + (i * 23 % 30));
                line(sr, dx + g.facing * 50, SY, dx + g.facing * 50 + MathUtils.cos(a) * len, SY + MathUtils.sin(a) * len * 0.6f, 3, INK);
            }
            float mx = 640, my = 190, mw = 520;
            rrect(sr, mx - mw / 2 - 12, my - 50, mw + 24, 110, 18, hex("2f6fc9"));
            sr.setColor(RED); sr.rect(mx - mw / 2, my - 16, mw, 32);
            sr.setColor(GOLD); sr.rect(mx - mw * Lake.YELLOW, my - 16, mw * Lake.YELLOW * 2, 32);
            sr.setColor(hex("49d66b")); sr.rect(mx - mw * Lake.GREEN, my - 16, mw * Lake.GREEN * 2, 32);
            float nx = mx - mw / 2 + g.needle * mw;
            tri(sr, nx - 10, my + 34, nx + 10, my + 34, nx, my + 14, WHITE);
            line(sr, nx, my - 22, nx, my + 18, 4, INK);
            // ice health
            sr.setColor(alpha(INK, 0.5f)); sr.rect(mx - mw / 2, my - 42, mw, 12);
            sr.setColor(ICE); sr.rect(mx - mw / 2, my - 42, mw * Math.max(0, g.iceHp) / g.iceMax, 12);
            textC(f18, "Ice " + (int) Math.ceil(g.iceMax) + "\"   SPACE / click to swing   R to cancel", mx, my + 58, WHITE);
            if (g.combo >= 2) textC(f26o, "PERFECT x" + g.combo, mx, my + 92, GOLD);
        }
        // sonar reading over the penguin
        if (g.pingT > 0 && g.pingRead >= 0) {
            float rx = g.pingX - cx;
            int pips = Math.round(g.pingRead * 5);
            rrect(sr, rx - 82, SY + 176, 164, 40, 14, hex("10233f"));
            for (int i = 0; i < 5; i++) { sr.setColor(i < pips ? hex("7dffb0") : alpha(WHITE, 0.15f)); sr.circle(rx - 56 + i * 28, SY + 196, 9, 12); }
            if (g.up[Shop.Item.SONAR.ordinal()] >= 2) textC(f18, (int) (g.pingRead * 100) + "%", rx, SY + 246, hex("7dffb0"));
        }
        // HUD
        drawHud(false);
        drawMinimap();
        if (g.phase == Lake.Phase.SCOUT) {
            Lake.Hole near = g.holeNear(g.penX);
            String hint = near != null ? "E: reopen this hole    SPACE: sonar ping    A/D: walk"
                    : "A/D: walk    SPACE: sonar ping    E: drill here (ice " + (int) g.thickAt(g.penX) + "\")";
            rr(sr, 640 - 400, 14, 800, 44, 14, alpha(INK, 0.4f));
            textC(f18, hint, 640, 46, WHITE);
        }
    }

    float reveal(float wx) {
        if (lake.pingT <= 0) return 0;
        float r = lake.pingRadius();
        float d = Math.abs(wx - lake.pingX);
        if (d > r) return 0;
        return (1 - d / r) * Math.min(1, lake.pingT / 0.8f);
    }

    void drawShore(float x, int side) {
        if (x < -400 && side < 0) return;
        if (x > 1680 && side > 0) return;
        float x0 = side < 0 ? -2000 : x, x1 = side < 0 ? x : 3400;
        sr.setColor(SNOW); sr.rect(x0, 0, x1 - x0, SY + 26);
        sr.setColor(SNOW_SHADE); sr.rect(x0, SY + 18, x1 - x0, 8);
        for (int i = 0; i < 6; i++) {
            float tx = x - side * (-60 - i * 70);
            if (side > 0) tx = x + 60 + i * 70; else tx = x - 60 - i * 70;
            float h = 90 + (i * 31 % 50);
            tri(sr, tx - 34, SY + 26, tx + 34, SY + 26, tx, SY + 26 + h, hex("3e7e78"));
            sr.setColor(WHITE); sr.triangle(tx - 14, SY + 26 + h * 0.62f, tx + 14, SY + 26 + h * 0.62f, tx, SY + 26 + h);
        }
    }

    void drawMinimap() {
        Lake g = lake;
        float mx = 400, my = 650, mw = 560, mh = 50;
        rr(sr, mx - 4, my - 4, mw + 8, mh + 8, 12, alpha(INK, 0.35f));
        rr(sr, mx, my, mw, mh, 10, alpha(hex("dff3ff"), 0.85f));
        float k = mw / Lake.LAKE_W;
        sr.setColor(ICE); sr.rect(mx + Lake.SHORE * k, my + 8, (Lake.LAKE_W - 2 * Lake.SHORE) * k, mh - 16);
        for (Lake.Hole h : g.holes) { sr.setColor(hex("2f62b0")); sr.circle(mx + h.x * k, my + mh / 2, 5, 10); }
        // pings you have made are remembered as marks
        float cx = camX();
        sr.setColor(alpha(NAVY, 0.4f)); sr.rect(mx + cx * k, my + 2, 1280 * k, mh - 4);
        sr.setColor(RED); sr.circle(mx + g.penX * k, my + mh / 2, 6, 10);
        textC(f18, "Lake", mx + mw / 2, my + mh + 26, alpha(WHITE, 0));
    }

    void drawParts(boolean world) {
        for (Part p : parts) {
            sr.setColor(p.c.r, p.c.g, p.c.b, Math.min(1, p.life / p.max * 1.5f));
            sr.circle(p.x, p.y, p.size, 8);
        }
    }

    void drawPause() {
        sr.setColor(alpha(INK, 0.55f)); sr.rect(0, 0, 1280, 720);
        panel(440, 170, 400, 400);
        textC(f46, "Paused", 640, 540, WHITE);
        if (button("Resume", 640, 440, 280, 60)) paused = false;
        if (button("Settings", 640, 360, 280, 60)) { settingsBack = Screen.PLAY; screen = Screen.SETTINGS; }
        if (button("Quit trip", 640, 280, 280, 60)) { paused = false; lake.phase = Lake.Phase.OVER; lake.reason = Lake.R_DARK; endTrip(); resultsDelay = 0.01f; }
    }

    // ===================================================== menus
    Screen settingsBack = Screen.TITLE;

    void menuBackdrop() {
        drawWaterScene(t, true);
        butter(sr, (t * 90) % 1500 - 100, 200, 1, t);
        grayFish(sr, 1380 - (t * 70) % 1600, 300, -1, t);
        jelly(sr, 200 + MathUtils.sin(t * 0.3f) * 60, 140 + MathUtils.sin(t) * 20, t);
        penguinSitting(sr, PEN_X, Lake.ICE_TOP + 4, t, 0);
        line(sr, PEN_X - 170, Lake.ICE_TOP + 134, Lake.HOLE_X, Lake.ICE_TOP + 16, 2, hex("f2f6fa"));
        line(sr, Lake.HOLE_X, Lake.ICE_TOP + 16, Lake.HOLE_X, 260, 2, hex("f2f6fa"));
        hook(sr, Lake.HOLE_X, 254, true, t);
        bucket(sr, 380, Lake.ICE_TOP + 4);
        for (int i = 0; i < snowX.length; i++) snowflake(sr, snowX[i], snowY[i], 2 + i % 3);
    }

    void drawTitle() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.25f)); sr.rect(0, 0, 1280, 720);
        float bob = MathUtils.sin(t * 2) * 6;
        textC(f110, "MULLET OVER", 640, 650 + bob, BUTTER);
        textC(f26o, "an ice fishing trip", 640, 520 + bob, WHITE);
        float y = 430;
        if (button("Go Fishing!", 640, y, 320, 66)) startTrip();
        if (button("Tackle Shop", 640, y - 80, 320, 60)) screen = Screen.SHOP;
        if (button("Stamps", 470, y - 160, 220, 56)) screen = Screen.STAMPS;
        if (button("How to Play", 810, y - 160, 220, 56)) screen = Screen.HELP;
        if (button("Settings", 470, y - 230, 220, 56)) { settingsBack = Screen.TITLE; screen = Screen.SETTINGS; }
        if (button("Quit", 810, y - 230, 220, 56)) Gdx.app.exit();
        rr(sr, 20, 20, 360, 52, 14, alpha(INK, 0.45f));
        circle(sr, 46, 46, 13, GOLD);
        text(f26, save.coinsBank + " coins    Best: " + save.bestCoins, 70, 60, WHITE, Align.left, 320);
        text(f18, "Mullets caught: " + save.mullets, 1260, 52, WHITE, Align.right, 400);
        if (Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.SPACE)) startTrip();
    }

    void drawResults() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.45f)); sr.rect(0, 0, 1280, 720);
        panel(290, 90, 700, 560);
        String head;
        switch (lake.reason) {
            case Lake.R_MULLET: head = lake.mulletGold ? "GOLDEN MULLET!" : "You caught the Mullet!"; break;
            case Lake.R_MULLET_MISS: head = "The Mullet got away"; break;
            case Lake.R_DARK: head = "Too dark to fish"; break;
            default: head = "Out of worms!"; break;
        }
        textC(f46, head, 640, 620, lake.reason == Lake.R_MULLET ? GOLD : WHITE);
        if (lake.reason == Lake.R_MULLET) mullet(sr, 640, 480, 1, t, lake.mulletGold);
        else { butter(sr, 560, 490, 1, t); butter(sr, 720, 490, -1, t + 1); }
        float y = 390;
        textC(f26, "Fish: " + lake.fish + "   Gray fish: " + lake.grays + "   Holes drilled: " + lake.holes.size(), 640, y, WHITE);
        textC(f46, "+" + lake.coins + " coins", 640, y - 40, GOLD);
        textC(f18, "Tackle box total: " + save.coinsBank + " coins", 640, y - 96, WHITE);
        if (!newStamps.isEmpty()) {
            StringBuilder sb = new StringBuilder("New stamps: ");
            for (int i = 0; i < newStamps.size(); i++) sb.append(i > 0 ? ", " : "").append(Lake.STAMPS[newStamps.get(i)]);
            textC(f18, sb.toString(), 640, y - 126, GOLD);
        }
        save.save();
        if (button("Fish Again", 470, 150, 260, 60)) startTrip();
        if (button("Tackle Shop", 810, 150, 260, 60)) screen = Screen.SHOP;
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) { screen = Screen.TITLE; }
    }

    void drawShop() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.45f)); sr.rect(0, 0, 1280, 720);
        panel(110, 70, 1060, 600);
        textC(f46, "Tackle Shop", 640, 650, WHITE);
        circle(sr, 560, 590, 12, GOLD);
        text(f26, save.coinsBank + " coins", 580, 604, GOLD, Align.left, 300);
        Shop.Item[] items = Shop.Item.values();
        for (int i = 0; i < items.length; i++) {
            Shop.Item it = items[i];
            float x = 160 + (i % 2) * 500, y = 470 - (i / 2) * 130;
            rr(sr, x, y - 46, 460, 112, 16, alpha(hex("1d4f9e"), 0.8f));
            int lvl = save.upgrades[it.ordinal()];
            text(f26, it.title, x + 16, y + 52, WHITE, Align.left, 300);
            text(f18, it.desc, x + 16, y + 14, hex("dff3ff"), Align.left, 290);
            for (int k = 0; k < it.max(); k++) { sr.setColor(k < lvl ? GOLD : alpha(WHITE, 0.25f)); sr.circle(x + 250 + k * 24, y + 40, 8, 12); }
            boolean maxed = lvl >= it.max();
            String lab = maxed ? "Maxed" : it.costs[lvl] + "c";
            if (button(lab, x + 380, y - 6, 130, 50, !maxed && save.coinsBank >= it.costs[lvl])) {
                if (Shop.buy(save, it)) { sfx.play("powerup"); shopMsg = "Bought " + it.title + "!"; shopMsgT = 2; }
            }
        }
        if (shopMsgT > 0) textC(f26o, shopMsg, 640, 120, GOLD);
        if (button("Back", 640, 70, 200, 52) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) screen = Screen.TITLE;
    }

    void drawStamps() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.45f)); sr.rect(0, 0, 1280, 720);
        panel(110, 70, 1060, 600);
        textC(f46, "Stamps", 640, 650, WHITE);
        for (int i = 0; i < Lake.STAMPS.length; i++) {
            float x = 160 + (i % 2) * 500, y = 560 - (i / 2) * 92;
            boolean got = (save.stamps & (1 << i)) != 0;
            circle(sr, x + 30, y, 26, got ? GOLD : alpha(WHITE, 0.2f));
            if (got) { sr.setColor(WOOD_DARK); sr.circle(x + 30, y, 12, 5); }
            text(f26, Lake.STAMPS[i], x + 70, y + 26, got ? GOLD : WHITE, Align.left, 380);
            text(f18, Lake.STAMP_HOW[i], x + 70, y - 6, hex("dff3ff"), Align.left, 400);
        }
        if (button("Back", 640, 70, 200, 52) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) screen = Screen.TITLE;
    }

    void drawHelp() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.45f)); sr.rect(0, 0, 1280, 720);
        panel(80, 70, 1120, 610);
        textC(f46, "How to Play", 640, 660, WHITE);
        // four panels like the original instruction card
        String[][] cards = {
                {"1. SCOUT", "Walk the lake with A/D. SPACE pings sonar: green dots = fish below, and it lights up the lake floor. Fish like drop-offs. Bubbles in the ice mark a bubble spot."},
                {"2. DRILL", "E starts drilling. SPACE when the needle is in the green. Perfect swings in a row hit harder. Better spots usually have thicker ice."},
                {"3. FISH", "Move the mouse (or W/S) to raise and lower the hook. Fish bite the worm. Pull the fish above the ice and click to drop it in the bucket."},
                {"4. DANGER", "Barrels and boots knock fish off. Jellyfish zap the whole line. Sharks bite the hook. Crabs cut the line, so lift it out of the water."}};
        for (int i = 0; i < 4; i++) {
            float x = 120 + (i % 2) * 530, y = 380 - (i / 2) * 200;
            rr(sr, x, y - 40, 510, 210, 16, alpha(hex("1d4f9e"), 0.85f));
            text(f26, cards[i][0], x + 18, y + 156, GOLD, Align.left, 300);
            text(f18, cards[i][1], x + 18, y + 116, WHITE, Align.left, 470);
        }
        butter(sr, 560, 520, -1, t); shark(sr, 1110, 300, -1, t); jelly(sr, 1120, 470, t);
        text(f18, "Worms are lives. Grab worm cans and power-up bubbles with the hook. Bites slow down as a hole gets fished out: press R to move. Catch 60 fish and the Mullet shows up.", 640, 136, hex("fff3c4"), Align.center, 1060);
        if (button("Back", 640, 70, 200, 52) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) screen = Screen.TITLE;
    }

    void drawSettings() {
        menuBackdrop();
        sr.setColor(alpha(INK, 0.45f)); sr.rect(0, 0, 1280, 720);
        panel(340, 110, 600, 540);
        textC(f46, "Settings", 640, 630, WHITE);
        float y = 520;
        text(f26, "Sound " + Math.round(save.sfx * 10), 420, y + 12, WHITE, Align.left, 240);
        if (button("-", 740, y, 60, 50)) save.sfx = Math.max(0, save.sfx - 0.1f);
        if (button("+", 820, y, 60, 50)) save.sfx = Math.min(1, save.sfx + 0.1f);
        y -= 80;
        text(f26, "Music " + Math.round(save.music * 10), 420, y + 12, WHITE, Align.left, 240);
        if (button("-", 740, y, 60, 50)) save.music = Math.max(0, save.music - 0.1f);
        if (button("+", 820, y, 60, 50)) save.music = Math.min(1, save.music + 0.1f);
        y -= 80;
        text(f26, "Fullscreen (F11)", 420, y + 12, WHITE, Align.left, 300);
        if (button(save.fullscreen ? "On" : "Off", 780, y, 140, 50)) toggleFullscreen();
        y -= 80;
        text(f26, "Auto-drop fish", 420, y + 12, WHITE, Align.left, 300);
        if (button(save.autoBank ? "On" : "Off", 780, y, 140, 50)) { save.autoBank = !save.autoBank; if (lake != null) lake.autoBank = save.autoBank; }
        y -= 80;
        text(f26, "Show FPS", 420, y + 12, WHITE, Align.left, 300);
        if (button(save.showFps ? "On" : "Off", 780, y, 140, 50)) save.showFps = !save.showFps;
        sfx.sfxVol = save.sfx; sfx.musicVol = save.music;
        if (button("Back", 640, 140, 200, 52) || Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            save.save();
            screen = settingsBack;
            if (settingsBack == Screen.PLAY) paused = true;
        }
    }

    @Override public void dispose() {
        save.save();
        sfx.dispose(); sr.dispose(); batch.dispose();
        f18.dispose(); f26.dispose(); f26o.dispose(); f46.dispose(); f110.dispose();
    }
}
