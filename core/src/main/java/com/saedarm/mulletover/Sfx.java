package com.saedarm.mulletover;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.ObjectMap;

/** Loads wavs from assets, throttles repeats, crossfades music. Survives having no audio device. */
public class Sfx {
    static final String[] NAMES = {"splash", "bite", "reel", "bank", "chomp", "zap", "snip", "bonk", "thud", "worms",
            "powerup", "lose_worm", "fish_lost", "mullet", "mullet_appear", "gameover", "bubble", "step", "ping",
            "chip", "chip_miss", "crack", "break", "click", "coin"};
    final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    final ObjectMap<String, Long> last = new ObjectMap<>();
    final ObjectMap<String, Music> music = new ObjectMap<>();
    Music current, fading;
    float fade;
    public float sfxVol = 0.8f, musicVol = 0.5f;

    public Sfx() {
        for (String n : NAMES) {
            try { sounds.put(n, Gdx.audio.newSound(Gdx.files.classpath("sfx/" + n + ".wav"))); }
            catch (Throwable e) { try { sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav"))); } catch (Throwable ignored) {} }
        }
        for (String n : new String[]{"menu", "play", "scout"}) {
            try { Music m = Gdx.audio.newMusic(Gdx.files.classpath("music/" + n + ".wav")); m.setLooping(true); music.put(n, m); }
            catch (Throwable e) { try { Music m = Gdx.audio.newMusic(Gdx.files.internal("music/" + n + ".wav")); m.setLooping(true); music.put(n, m); } catch (Throwable ignored) {} }
        }
    }

    public void play(String name) { play(name, 1f, 1f, 0f); }

    /** x in 0..1280 screen space gives pan. */
    public void playAt(String name, float x) { play(name, 1f, 1f, Math.max(-1, Math.min(1, (x - 640) / 640f)) * 0.6f); }

    public void play(String name, float vol, float pitch, float pan) {
        Sound s = sounds.get(name);
        if (s == null || sfxVol <= 0) return;
        long now = System.currentTimeMillis();
        Long l = last.get(name);
        if (l != null && now - l < 40) return;
        last.put(name, now);
        try { s.play(vol * sfxVol, pitch, pan); } catch (Throwable ignored) {}
    }

    public void music(String name) {
        Music m = music.get(name);
        if (m == current) return;
        if (fading != null) try { fading.stop(); } catch (Throwable ignored) {}
        fading = current;
        current = m;
        fade = 0;
        if (current != null) try { current.setVolume(0); current.play(); } catch (Throwable ignored) {}
    }

    public void update(float dt) {
        fade = Math.min(1, fade + dt * 1.5f);
        try {
            if (current != null) current.setVolume(musicVol * fade);
            if (fading != null) {
                fading.setVolume(musicVol * (1 - fade));
                if (fade >= 1) { fading.stop(); fading = null; }
            }
        } catch (Throwable ignored) {}
    }

    public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        for (Music m : music.values()) m.dispose();
    }
}
