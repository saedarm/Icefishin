package com.saedarm.mulletover.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.saedarm.mulletover.MulletOver;
import com.saedarm.mulletover.Save;
import com.saedarm.mulletover.Sim;

/** Desktop entry point. Flags: --solo --autoplay --shot file.png seconds --sim runs */
public class Launcher {
    public static void main(String[] args) {
        MulletOver.Flags f = new MulletOver.Flags();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo": f.solo = true; break;
                case "--autoplay": f.autoplay = true; f.solo = true; break;
                case "--shot": f.shotFile = args[++i]; f.shotSeconds = Float.parseFloat(args[++i]); break;
                case "--screen": f.startScreen = args[++i]; break;
                case "--sim": Sim.main(new String[]{i + 1 < args.length ? args[++i] : "200"}); return;
                default: break;
            }
        }
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Mullet Over");
        c.setWindowedMode(1280, 720);
        c.useVsync(true);
        c.setForegroundFPS(60);
        c.setWindowIcon();
        new Lwjgl3Application(new MulletOver(f), c);
    }
}
