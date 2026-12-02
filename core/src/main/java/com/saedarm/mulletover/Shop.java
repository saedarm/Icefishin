package com.saedarm.mulletover;

/** Tackle shop upgrades, bought with coins banked across trips. */
public class Shop {
    public enum Item {
        AUGER("Better Auger", "Each good swing breaks more ice.", new int[]{60, 150, 300}),
        SONAR("Fish Finder", "Faster pings, wider range, exact readings.", new int[]{50, 140, 280}),
        TACKLE("Tackle Box", "+1 worm at the start of every trip.", new int[]{150, 400}),
        LURE("Flashing Lure", "Gray fish (8 coins) show up at every hole.", new int[]{220}),
        LUCKY("Lucky Beanie", "More power-up bubbles and Golden Mullet odds.", new int[]{80, 200, 400}),
        THERMOS("Big Thermos", "+60 seconds of daylight per trip.", new int[]{90, 250});

        public final String title, desc;
        public final int[] costs;

        Item(String title, String desc, int[] costs) { this.title = title; this.desc = desc; this.costs = costs; }

        public int max() { return costs.length; }
    }

    /** Returns true and pays if the item could be bought. */
    public static boolean buy(Save s, Item it) {
        int lvl = s.upgrades[it.ordinal()];
        if (lvl >= it.max()) return false;
        int cost = it.costs[lvl];
        if (s.coinsBank < cost) return false;
        s.coinsBank -= cost;
        s.upgrades[it.ordinal()]++;
        s.save();
        return true;
    }
}
