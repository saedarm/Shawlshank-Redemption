package com.saedarm.shawlshank;

import java.util.Random;

/**
 * Plays the game. On each roof it tries a few hundred jumps on a copy of Dolores, keeps the one with the
 * most room for error, then does it. "sloppy" is how many seconds its thumb is off by, on average.
 */
final class Bot {
    private static final float STEP = .025f;
    private static final int LEADS = 22;
    private static final float[] HOLDS = {.06f, .18f, .32f, .5f, 9}, SECONDS = {0, .25f, .4f, .55f, .7f};
    private final float sloppy;
    private final Random rng;
    private final Run.Body ghost = new Run.Body();
    Run.Roof target;
    private float press1 = -1, release1 = -1, press2 = -1, release2 = -1, clock;
    /** Seconds of slack on the jump it just chose. 0 = no way across found. */
    float window, oneTouch; // oneTouch: the same, without a second tap
    boolean pressed, held, swing;
    private final float lapse; // chance of not reacting to a foe
    private Run.Foe seen;
    private boolean asleep;

    Bot(float sloppy, float lapse, long seed) { this.sloppy = sloppy; this.lapse = lapse; rng = new Random(seed); }

    void think(Run run) {
        pressed = swing = false;
        if (run.moment != null) { moment(run.moment); return; }
        Run.Body b = run.body;
        foes(run);
        if (b.state == Run.GROUND) {
            Run.Roof here = run.roofAt(b.x), next = run.roofAfter(b.x);
            if (here != null && next != null && next != target) {
                // Plan as late as possible, so landing spot and speed are known.
                float toEdge = (here.end() - b.x) / run.speed();
                if (toEdge <= (LEADS - 1) * STEP + .02f) { target = next; plan(run, toEdge); }
            }
        }
        clock += Run.DT;
        boolean want = (clock >= press1 && clock < release1) || (clock >= press2 && clock < release2);
        pressed = want && !held;
        held = want;
    }

    /** Draws the shortest route. A worse player loses the thread partway through. */
    private Moment drawing;
    private float drawn;
    private int upTo;
    private void moment(Moment m) {
        held = false;
        if (m != drawing) { drawing = m; drawn = 0; upTo = m.route.length; while (upTo > 1 && rng.nextFloat() < lapse * .6f) upTo--; }
        if (m.phase != Moment.DRAW) return;
        drawn += Run.DT * 14;
        Moment.Leaper a = m.leapers.get(m.route[0]);
        if (m.line.isEmpty()) m.draw(a.x, a.y + 1);
        float left = drawn;
        for (int i = 1; i < upTo; i++) {
            Moment.Leaper b = m.leapers.get(m.route[i]);
            float d = (float) Math.hypot(b.x - a.x, b.y - a.y), t = Math.min(1, left / d);
            if (t < 1) { m.draw(a.x + (b.x - a.x) * t, a.y + 1 + (b.y - a.y) * t); return; }
            left -= d;
            a = b;
        }
        m.draw(a.x, a.y + 1);
        m.lift();
    }

    /** Swing at orderlies, hop over carts. */
    private void foes(Run run) {
        Run.Body b = run.body;
        Run.Foe next = null;
        for (Run.Foe f : run.foes) if (!f.down() && !f.passed && f.at(b.x) > b.x) { next = f; break; }
        if (next == null) return;
        if (next != seen) { seen = next; asleep = rng.nextFloat() < lapse; }
        float away = next.at(b.x) - b.x, v = run.speed();
        if (asleep) return;
        if (next.kind == Chunks.ORDERLY) swing = away < run.reach() * .8f && Math.abs(b.y - next.y) < 2 && run.time - run.swungAt > Run.SWING_AGAIN;
        else if (b.state == Run.GROUND && away < v * .27f && clock > release1 && b.y - next.y < .5f && b.y - next.y > -.5f) {
            clock = 0; press1 = 0; release1 = .2f; press2 = release2 = 1e9f;
        }
    }

    private void plan(Run run, float toEdge) {
        window = oneTouch = 0;
        float best = 0, p1 = 0, h1 = 0, p2 = 0, h2 = 0;
        boolean[] ok = new boolean[LEADS + 4];
        for (float hold : HOLDS) for (float second : SECONDS) for (float hold2 : HOLDS) {
            if (second == 0 && hold2 != HOLDS[0]) continue;
            if (second > 0 && (hold > second - .04f || hold2 > 1)) continue;
            for (int i = 0; i < ok.length; i++) ok[i] = lands(run, i * STEP, hold, second, hold2);
            for (int i = 0; i < ok.length; i++) {
                int j = i;
                while (j < ok.length && ok[j]) j++;
                float w = (j - i) * STEP, score = w - (second > 0 ? .2f : 0);
                if (second == 0) oneTouch = Math.max(oneTouch, w);
                if (w > 0 && score > best) { best = score; window = w; p1 = (i + j - 1) / 2f * STEP; h1 = hold; p2 = second; h2 = hold2; }
                i = j;
            }
        }
        clock = 0;
        press1 = Math.max(0, p1 + miss());
        release1 = press1 + Math.max(.03f, h1 + (h1 > 1 ? 0 : miss()));
        press2 = p2 > 0 ? Math.max(release1 + .03f, press1 + p2 + miss()) : 1e9f;
        release2 = press2 + Math.max(.03f, h2 + miss());
        if (h1 > 1) release1 = press1 + 9;
    }
    private float miss() { return sloppy == 0 ? 0 : (float) rng.nextGaussian() * sloppy; }

    private boolean lands(Run run, float p1, float h1, float second, float h2) {
        ghost.set(run.body);
        boolean was = false;
        float p2 = second > 0 ? p1 + second : 1e9f;
        for (float t = 0; t < 6; t += Run.DT) {
            boolean want = (t >= p1 && t < p1 + h1) || (t >= p2 && t < p2 + h2);
            run.step(ghost, want && !was, want, null);
            was = want;
            if (ghost.state == Run.BONK || ghost.y < run.body.y - 12) return false;
            if (ghost.state == Run.GROUND && ghost.x > target.x - 1) return true;
        }
        return false;
    }
    /** Let go once she's down, so a billboard hold doesn't carry over. */
    void landed() { if (clock > press1 + .1f) { release1 = Math.min(release1, clock); release2 = Math.min(release2, clock); } }
}
