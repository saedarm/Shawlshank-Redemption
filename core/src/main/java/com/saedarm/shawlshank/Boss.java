package com.saedarm.shawlshank;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The Activities Director. She drives a party cart ahead of you on one long roof and throws things.
 * Bingo balls roll low: jump them. Cakes fly at head height: hit them back at her.
 */
final class Boss {
    static final int BINGO = 0, CAKE = 1;
    static final float AHEAD = 11, INTRO = 2.4f, BEATEN_TIME = 2.2f, WINDUP = .45f, HURT = 16;

    static final class Throw { int kind, style; float dx, y, v; boolean back, gone; }

    final Run stage;             // one endless flat roof with the usual running and jumping
    final List<Throw> thrown = new ArrayList<>();
    final int number, full;
    int hp, winding = -1, lows;
    float time, nextAt = INTRO, windAt, hurtAt = -9, beatenAt = -1, safeUntil;
    boolean done;
    private int queued = -1;
    private final Random rng;

    Boss(Random rng, int number, Grandma who) {
        this.rng = rng;
        this.number = number;
        hp = full = Math.min(7, 4 + number);
        stage = Run.flat(who);
    }

    /** One tick. Returns how much energy changed. */
    float step(boolean pressed, boolean held) {
        float energy = 0;
        time += Run.DT;
        stage.step(pressed, held);
        float anger = (full - hp) / (float) full;
        if (beatenAt >= 0) { if (time - beatenAt > BEATEN_TIME) done = true; return 0; }
        if (winding < 0 && time > nextAt) {
            winding = queued >= 0 ? queued : lows >= 2 || rng.nextFloat() < .55f ? CAKE : BINGO;
            lows = winding == BINGO ? lows + 1 : 0;
            queued = -1;
            windAt = time;
            stage.say(winding == CAKE ? Run.CAKE_UP : Run.BINGO_UP);
        }
        if (winding >= 0 && time - windAt > WINDUP) {
            Throw t = new Throw();
            t.kind = winding; t.dx = AHEAD - 1; t.y = winding == CAKE ? 1.3f : .4f; t.style = rng.nextInt(1000);
            t.v = -(9 + number * .6f + anger * 2.5f);
            thrown.add(t);
            winding = -1;
            nextAt = time + Math.max(.45f, 1.15f - .4f * anger - .06f * number);
            // when she's losing she throws a low one and a cake close together
            if (t.kind == BINGO && anger >= .5f && rng.nextFloat() < .6f) { queued = CAKE; nextAt = time + .25f; }
        }
        float y = stage.body.y;
        for (Iterator<Throw> i = thrown.iterator(); i.hasNext(); ) {
            Throw t = i.next();
            t.dx += t.v * Run.DT;
            if (t.back) {
                if (t.dx > AHEAD) {
                    i.remove();
                    hurtAt = time;
                    energy += 8;
                    stage.say(Run.BOSS_HIT);
                    if (--hp <= 0) { beatenAt = time; thrown.clear(); winding = -1; stage.say(Run.BOSS_DOWN); return energy; }
                }
                continue;
            }
            if (t.dx < -8) { i.remove(); continue; }
            if (stage.swinging() && t.dx > -.6f && t.dx < stage.reach() && y < 2.4f) {
                if (t.kind == CAKE) { t.back = true; t.v = 27; stage.say(Run.RETURNED); continue; }
            }
            boolean hit = t.kind == CAKE ? Math.abs(t.dx) < .55f && y < 1.6f : Math.abs(t.dx) < .6f && y < .7f;
            if (hit && time > safeUntil) {
                i.remove();
                safeUntil = stage.safeUntil = time + 1; // stage.time and time run together
                energy -= HURT;
                stage.say(Run.BUMPED);
            }
        }
        return energy;
    }
}
