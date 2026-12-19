package com.saedarm.shawlshank;

import java.util.Arrays;

/** Headless checks: can every pair of chunks be cleared unhurt, can you see it coming, how do runs end? */
final class Sim {
    public static void main(String[] a) {
        int runs = a.length > 0 ? Integer.parseInt(a[0]) : 200;
        boolean ok = true;
        for (Grandma g : Grandma.values()) ok &= pairs(g);
        ok &= sight();
        ok &= scenes();
        people(runs);
        if (!ok) { System.out.println("FAILED"); System.exit(1); }
        System.out.println("OK");
    }

    private static boolean pairs(Grandma g) {
        int bad = 0, n = 0;
        float[] tight = new float[Chunks.ALL.length], one = new float[tight.length];
        Arrays.fill(tight, 9); Arrays.fill(one, 9);
        for (float at : new float[]{1, 600, 2600})
            for (int i = 0; i < Chunks.ALL.length; i++) for (int j = 0; j < Chunks.ALL.length; j++) {
                Run r = new Run(1, at, new Chunks.Chunk[]{Chunks.ALL[i], Chunks.ALL[j]}, g);
                int segs = Chunks.ALL[i].segs.length, all = segs + Chunks.ALL[j].segs.length;
                float finish = r.roofs.get(all).end() - 1;
                Run.Roof mid = r.roofs.get(segs);
                Bot b = new Bot(0, 0, 1);
                while (!r.over && r.body.x < finish) {
                    r.energy = 70; r.calm();
                    tick(r, b);
                    int c = b.target != null && b.target.x <= mid.x ? i : j;
                    if (b.window > 0 && b.target.x < finish) { tight[c] = Math.min(tight[c], b.window); one[c] = Math.min(one[c], b.oneTouch); }
                }
                n++;
                if (r.over || r.bumps > 0) { bad++; System.out.println("  " + (r.over ? "can't clear: " : "can't avoid a bump: ") + Chunks.ALL[i].name + " -> " + Chunks.ALL[j].name + " at " + at + " m"); }
            }
        System.out.println(g.title + ": chunk pairs " + n + " tried at 3 speeds, " + bad + " can't be cleared unhurt");
        if (g != Grandma.DOLORES) return bad == 0;
        System.out.println("Tightest timing window per chunk, in seconds (.65 is the most it measures):\n  chunk                one touch   with a second tap");
        for (int i = 0; i < tight.length; i++)
            System.out.printf("  %-20s %-11s %.2f%n", Chunks.ALL[i].name, one[i] == 0 ? "needs two" : String.format("%.2f", one[i]), tight[i]);
        return bad == 0;
    }

    /** A perfect player should get through any street and any boss untouched. */
    private static boolean scenes() {
        int crashes = 0, grabs = 0, hits = 0, lost = 0;
        float longest = 0;
        for (int i = 0; i < 300; i++) {
            Run r = new Run(i, 800, new Chunks.Chunk[0], Grandma.values()[i % 3]);
            for (int n = 0; n < i % 7; n++) r.streets++;
            r.jumpTo(Run.STREET);
            Bot b = new Bot(0, 0, i);
            while (r.scene == Run.STREET && !r.over) {
                r.energy = 60;
                b.think(r);
                r.events.clear();
                if (b.steer != 0) r.street.steer(b.steer);
                if (b.fire) r.street.fire();
                r.step(false, false);
                for (Run.Event e : r.events) { if (e.type == Run.CRASHED) crashes++; if (e.type == Run.LATCHED) grabs++; }
            }
        }
        for (int i = 0; i < 150; i++) {
            Run r = new Run(i, 800, new Chunks.Chunk[0], Grandma.values()[i % 3]);
            r.bosses = i % 5;
            r.jumpTo(Run.BOSS_FIGHT);
            Bot b = new Bot(0, 0, i);
            float t = 0;
            while (r.scene == Run.BOSS_FIGHT && !r.over && t < 200) {
                r.energy = 60; t += Run.DT;
                tick(r, b);
                for (Run.Event e : r.events) if (e.type == Run.BUMPED) hits++;
            }
            if (r.over || t >= 200) lost++;
            longest = Math.max(longest, t);
        }
        System.out.println("Perfect play, 300 streets: " + crashes + " crashes, " + grabs + " orderlies grabbed on");
        System.out.printf("Perfect play, 150 boss fights: hit %d times, lost %d, longest fight %.0f s%n", hits, lost, longest);
        return crashes == 0 && hits == 0 && lost == 0;
    }

    private static boolean sight() {
        float worst = 9;
        for (float x = 0; x < 2000; x += 10) {
            float v = Run.speedAt(x);
            worst = Math.min(worst, Run.viewWidth(v) * (1 - Run.PLAYER_AT) / v);
        }
        System.out.printf("A gap is on screen at least %.2f s before she reaches it%n", worst);
        return worst >= 1;
    }

    /** Pretend players: how far off their thumb is, and how often they miss a foe completely. */
    private static void people(int runs) {
        System.out.println("Bot runs (" + runs + " each, stopped at 6000 m):");
        String[] who = {"beginner", "decent", "good", "perfect"};
        float[] sloppy = {.11f, .08f, .05f, 0}, lapse = {.5f, .25f, .08f, 0};
        for (int p = 0; p < who.length; p++) {
            float[] d = new float[runs];
            int fell = 0, caught = 0, whacks = 0, moments = 0, perfect = 0, streets = 0, bosses = 0;
            for (int i = 0; i < runs; i++) {
                Run r = new Run(1000 + i, 0, Chunks.WARM_UP, Grandma.DOLORES);
                Bot b = new Bot(sloppy[p], lapse[p], i);
                while (!r.over && r.body.x < 6000) tick(r, b);
                d[i] = r.metres();
                whacks += r.whacks; moments += r.moments; perfect += r.perfects; streets += r.streets; bosses += r.bosses;
                if (r.caught) caught++; else if (r.over) fell++;
            }
            Arrays.sort(d);
            System.out.printf("  %-9s typical %4.0f m, worst tenth %4.0f, best tenth %4.0f | caught %d%%, fell %d%% | a run: %d orderlies, %.1f Senior Moments, %.1f streets, %.1f bosses beaten%n",
                who[p], d[runs / 2], d[runs / 10], d[runs * 9 / 10], 100 * caught / runs, 100 * fell / runs, whacks / runs, moments / (float) runs, streets / (float) runs, bosses / (float) runs);
        }
    }

    static void tick(Run r, Bot b) {
        b.think(r);
        r.events.clear();
        if (b.swing) r.swing(false);
        if (b.steer != 0) r.street.steer(b.steer);
        if (b.fire) r.street.fire();
        r.step(b.pressed, b.held);
        for (Run.Event e : r.events) if (e.type == Run.LANDED || e.type == Run.VAULTED) b.landed();
    }
}
