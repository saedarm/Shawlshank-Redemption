package com.saedarm.shawlshank;

import java.util.Arrays;

/** Headless checks: can every pair of chunks be cleared, can you see it coming, and does it get harder? */
final class Sim {
    public static void main(String[] a) {
        int runs = a.length > 0 ? Integer.parseInt(a[0]) : 200;
        boolean ok = pairs();
        ok &= sight();
        sloppyRuns(runs);
        if (!ok) { System.out.println("FAILED"); System.exit(1); }
        System.out.println("OK");
    }

    private static boolean pairs() {
        int bad = 0, n = 0;
        float[] tight = new float[Chunks.ALL.length];
        float[] one = new float[tight.length];
        Arrays.fill(tight, 9); Arrays.fill(one, 9);
        for (int feel = 0; feel < Run.FEELS.length; feel++) for (float at : new float[]{1, 600, 2600})
            for (int i = 0; i < Chunks.ALL.length; i++) for (int j = 0; j < Chunks.ALL.length; j++) {
                Run r = new Run(1, feel, at, new Chunks.Chunk[]{Chunks.ALL[i], Chunks.ALL[j]});
                int segs = Chunks.ALL[i].segs.length, all = segs + Chunks.ALL[j].segs.length;
                float finish = r.roofs.get(all).x + .2f;
                Run.Roof mid = r.roofs.get(segs);
                Bot b = new Bot(0, 1);
                while (!r.over && r.body.x < finish) {
                    tick(r, b);
                    int c = b.target != null && b.target.x <= mid.x ? i : j;
                    if (b.window > 0 && b.target.x < finish) { tight[c] = Math.min(tight[c], b.window); one[c] = Math.min(one[c], b.oneTouch); }
                }
                n++;
                if (r.over) { bad++; System.out.println("  can't clear: " + Chunks.ALL[i].name + " -> " + Chunks.ALL[j].name + " at " + at + " m, " + Run.FEELS[feel]); }
            }
        System.out.println("Chunk pairs: " + n + " tried (3 speeds, 3 feels), " + bad + " can't be cleared");
        System.out.println("Tightest timing window per chunk at any speed, in seconds (.65 is the most it measures):\n  chunk                one touch   with a second tap");
        for (int i = 0; i < tight.length; i++) System.out.printf("  %-20s %-11s %.2f%n", Chunks.ALL[i].name, one[i] == 0 ? "needs two" : String.format("%.2f", one[i]), tight[i]);
        return bad == 0;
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

    private static void sloppyRuns(int runs) {
        System.out.println("Bot runs (" + runs + " each), normal feel:");
        for (float sloppy : new float[]{.03f, .05f, .08f}) {
            float[] d = new float[runs];
            int[] bins = new int[4], reach = new int[4];
            float[] cut = {0, 350, 700, 1300, 1e9f};
            for (int i = 0; i < runs; i++) {
                Run r = new Run(1000 + i, 1, 0);
                Bot b = new Bot(sloppy, i);
                while (!r.over && r.body.x < 4000) tick(r, b);
                d[i] = r.body.x;
                for (int c = 0; c < 4; c++) if (d[i] >= cut[c]) { reach[c]++; if (r.over && d[i] < cut[c + 1]) bins[c]++; }
            }
            Arrays.sort(d);
            System.out.printf("  thumb off by %.0f ms: typical %4.0f m, best %4.0f m | died in 0-350 m %d%%, 350-700 %d%%, 700-1300 %d%%, past 1300 %d%% (of those who got there)%n",
                sloppy * 1000, d[runs / 2], d[runs - 1], pct(bins[0], reach[0]), pct(bins[1], reach[1]), pct(bins[2], reach[2]), pct(bins[3], reach[3]));
        }
    }
    private static int pct(int a, int b) { return b == 0 ? 0 : Math.round(100f * a / b); }

    static void tick(Run r, Bot b) {
        b.think(r);
        r.events.clear();
        r.step(b.pressed, b.held);
        for (Run.Event e : r.events) if (e.type == Run.LANDED || e.type == Run.VAULTED) b.landed();
    }
}
