package com.saedarm.mulletover;

/** Headless balance run: bots of several skills play full trips. */
public class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 200;
        float[] skills = {0.0f, 0.5f, 0.8f, 1.0f};
        System.out.println("skill | avg fish | avg coins | mullet% | gold | out of worms% | sundown% | missed mullet% | holes | avg mins");
        for (float sk : skills) {
            long fishSum = 0, coinSum = 0; int mull = 0, gold = 0, worms = 0, dark = 0, miss = 0, holes = 0; double mins = 0;
            for (int r = 0; r < runs; r++) {
                Lake g = new Lake(1000 + r, null);
                Bot b = new Bot(sk, r * 7L);
                Lake.Input in = new Lake.Input();
                int guard = 0;
                while (g.phase != Lake.Phase.OVER && guard++ < 60 * 60 * 20) {
                    b.fill(g, in);
                    g.tick(in);
                    g.events.clear();
                }
                fishSum += g.fish; coinSum += g.coins; holes += g.holes.size(); mins += g.time / 60;
                if (g.reason == Lake.R_MULLET) { mull++; if (g.mulletGold) gold++; }
                if (g.reason == Lake.R_WORMS) worms++;
                if (g.reason == Lake.R_DARK) dark++;
                if (g.reason == Lake.R_MULLET_MISS) miss++;
            }
            System.out.printf("%.1f   | %8.1f | %9.1f | %6.0f%% | %4d | %12.0f%% | %7.0f%% | %13.0f%% | %5.1f | %.1f%n",
                    sk, fishSum / (float) runs, coinSum / (float) runs, 100f * mull / runs, gold, 100f * worms / runs,
                    100f * dark / runs, 100f * miss / runs, holes / (float) runs, mins / runs);
        }
    }
}
