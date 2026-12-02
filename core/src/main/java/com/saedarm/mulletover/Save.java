package com.saedarm.mulletover;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and progression, stored with libGDX Preferences. */
public class Save {
    Preferences p;
    public float sfx = 0.8f, music = 0.5f;
    public boolean fullscreen, showFps, autoBank;
    public int stamps;
    public int bestCoins, mullets, totalFish, coinsBank;
    /** Upgrade levels bought in the tackle shop, indexed by Shop.Item ordinal. */
    public int[] upgrades = new int[Shop.Item.values().length];

    public void load() {
        try {
            p = Gdx.app.getPreferences("mullet-over");
            sfx = p.getFloat("sfx", sfx);
            music = p.getFloat("music", music);
            fullscreen = p.getBoolean("fullscreen", false);
            showFps = p.getBoolean("fps", false);
            autoBank = p.getBoolean("autoBank", false);
            stamps = p.getInteger("stamps", 0);
            bestCoins = p.getInteger("best", 0);
            mullets = p.getInteger("mullets", 0);
            totalFish = p.getInteger("totalFish", 0);
            coinsBank = p.getInteger("bank", 0);
            for (int i = 0; i < upgrades.length; i++) upgrades[i] = p.getInteger("up" + i, 0);
        } catch (Throwable ignored) {}
    }

    public void save() {
        if (p == null) return;
        p.putFloat("sfx", sfx);
        p.putFloat("music", music);
        p.putBoolean("fullscreen", fullscreen);
        p.putBoolean("fps", showFps);
        p.putBoolean("autoBank", autoBank);
        p.putInteger("stamps", stamps);
        p.putInteger("best", bestCoins);
        p.putInteger("mullets", mullets);
        p.putInteger("totalFish", totalFish);
        p.putInteger("bank", coinsBank);
        for (int i = 0; i < upgrades.length; i++) p.putInteger("up" + i, upgrades[i]);
        p.flush();
    }
}
