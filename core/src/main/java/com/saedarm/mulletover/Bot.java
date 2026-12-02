package com.saedarm.mulletover;

import java.util.Random;

/** Fills the same Input a player would. Used by Sim and --autoplay. skill 0..1. */
public class Bot {
    final float skill;
    final Random rng;
    float walkDir = 1, scoutTime, bestRead = -1, bestX, think, aimJitter, drillWait;
    float drillAim = 0.5f;
    boolean committed;

    public Bot(float skill, long seed) { this.skill = skill; this.rng = new Random(seed); }

    public void fill(Lake g, Lake.Input in) {
        in.moveX = 0;
        switch (g.phase) {
            case SCOUT: scout(g, in); break;
            case DRILL: drill(g, in); break;
            case FISH: fish(g, in); break;
            default: break;
        }
    }

    void scout(Lake g, Lake.Input in) {
        if (scoutTime == 0) { bestRead = -1; committed = false; walkDir = g.penX < Lake.LAKE_W / 2 ? 1 : -1; }
        scoutTime += Lake.DT;
        if (g.pingCd <= 0) in.presses |= Lake.Input.ACTION;
        if (g.pingT > Lake.PING_SHOW - Lake.DT * 2 && g.pingRead > bestRead) { bestRead = g.pingRead; bestX = g.penX; }
        // the bubble spot is visible from about half a screen
        if (Math.abs(g.hotX - g.penX) < 640 && g.holeNear(g.hotX) == null) { bestX = g.hotX; bestRead = 1; committed = true; }
        float want = 0.62f - scoutTime * 0.012f;
        if (bestRead >= want) committed = true;
        if (committed) {
            float dx = bestX - g.penX;
            if (Math.abs(dx) > 12) in.moveX = Math.signum(dx);
            else { in.presses |= Lake.Input.DRILL; scoutTime = 0; }
            return;
        }
        in.moveX = walkDir;
        if (g.penX <= Lake.SHORE + 50 || g.penX >= Lake.LAKE_W - Lake.SHORE - 50) walkDir = -walkDir;
    }

    void drill(Lake g, Lake.Input in) {
        if (g.stun > 0) return;
        drillWait -= Lake.DT;
        if (drillWait > 0) return;
        if (Math.abs(g.needle - drillAim) < 0.02f) {
            in.presses |= Lake.Input.ACTION;
            drillWait = 0.15f;
            drillAim = 0.5f + (float) rng.nextGaussian() * 0.09f * (1.2f - skill);
        }
    }

    void fish(Lake g, Lake.Input in) {
        think -= Lake.DT;
        if (think <= 0) { think = 0.05f + (1 - skill) * 0.25f; aimJitter = (float) rng.nextGaussian() * 14 * (1.2f - skill); }
        float target = g.hookY;
        // move on when the hole is fished out
        if (!g.finale && g.hooked < 0 && g.activity() < 0.22f && g.dayLeft() > 80) { in.presses |= Lake.Input.PACK; return; }

        if (g.hooked >= 0) {
            boolean finaleHold = g.finale && g.finaleFish >= 3;
            if (finaleHold) {
                // dangle the bait fish in front of the Mullet
                for (Lake.Obj o : g.objs) if (o.kind == Lake.MULLET) target = o.y + Lake.FISH_HANG;
            } else {
                target = Lake.HOOK_MAX;
                if (g.hookY >= Lake.BANK_Y) in.presses |= Lake.Input.BANK;
            }
        } else {
            Lake.Obj best = null; float bestT = 99;
            for (Lake.Obj o : g.objs) {
                boolean want = o.kind == Lake.BUTTER || o.kind == Lake.GRAY || o.kind == Lake.CAN || o.kind == Lake.POWER;
                if (!want || o.fleeing) continue;
                float dx = Lake.HOLE_X - o.x;
                if (Math.signum(dx) != Math.signum(o.vx) && Math.abs(dx) > 40) continue;
                float tArrive = Math.abs(dx) / Math.max(30, Math.abs(o.vx));
                float tReach = Math.abs(o.y - g.hookY) / Lake.HOOK_SPEED;
                if (tReach > tArrive + 0.3f) continue;
                float score = tArrive + (o.kind == Lake.GRAY ? -0.5f : 0) + (o.kind == Lake.POWER ? 0.5f : 0);
                if (score < bestT) { bestT = score; best = o; }
            }
            target = best != null ? best.y : (Lake.FLOOR + Lake.SURFACE) / 2;
            if (g.rebait > 0) target = (Lake.FLOOR + Lake.SURFACE) / 2;
        }
        target += aimJitter;
        // dodge
        if (skill > 0.2f) for (Lake.Obj o : g.objs) {
            float dx = o.x - Lake.HOLE_X;
            boolean coming = Math.signum(-dx) == Math.signum(o.vx) || Math.abs(dx) < 50;
            if (!coming || o.spent) continue;
            float tArrive = Math.abs(dx) / Math.max(30, Math.abs(o.vx));
            if (o.kind == Lake.JELLY && tArrive < 1.0f) target = Math.max(target, Math.min(o.y + 105, Lake.HOOK_MAX));
            if (o.kind == Lake.SHARK && tArrive < 0.4f + skill && (Math.abs(o.y - target) < 110 || Math.abs(o.y - g.hookY) < 110)) {
                if (g.hooked >= 0 || o.y < (Lake.FLOOR + Lake.SURFACE) / 2) target = Lake.HOOK_MAX;
                else target = Lake.FLOOR + 30;
            }
            if (o.kind == Lake.CRAB && tArrive < 0.8f) target = Lake.HOOK_MAX;
            if ((o.kind == Lake.BARREL || o.kind == Lake.BOOT) && g.hooked >= 0 && tArrive < 0.8f
                    && Math.abs(o.y - (g.hookY - Lake.FISH_HANG)) < 60) target = Lake.HOOK_MAX;
        }
        in.hookY = target;
    }
}
