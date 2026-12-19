package com.saedarm.shawlshank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A Senior Moment. The world stops, orderlies leap at her from all sides, and you draw one line of yarn through them.
 * She then hits them in that order and lands exactly where she was, so the run is never changed by it.
 * All places are metres from her feet.
 */
final class Moment {
    static final float INTRO_TIME = .8f, DRAW_TIME = 4f, FIRST_DRAW_TIME = 7f, HIT_TIME = .17f, OUT_TIME = .55f;
    static final float TOUCH = 1.15f;      // how close the yarn has to pass
    static final float SPARE_FIRST = 1.7f, SPARE_LEAST = 1.2f; // yarn given, as a multiple of the shortest route
    static final int INTRO = 0, DRAW = 1, HIT = 2, OUT = 3;

    static final class Leaper { float x, y, fromX, fromY, hitAt = -1; int order = -1, style; }

    final List<Leaper> leapers = new ArrayList<>(), hits = new ArrayList<>();
    final List<float[]> line = new ArrayList<>();
    final int[] route;                     // the shortest way through all of them, for the bot
    final float yarn, drawTime;
    final boolean first;
    float yarnLeft, time, at;              // at: when this phase began
    int phase = INTRO, struck;
    boolean done;
    private int[] best;
    private float bestLength;

    Moment(Random rng, int number) {
        first = number == 0;
        drawTime = first ? FIRST_DRAW_TIME : DRAW_TIME;
        int n = Math.min(7, 4 + number);
        for (int tries = 0; leapers.size() < n && tries < 3000; tries++) {
            Leaper l = new Leaper();
            l.x = -3 + rng.nextFloat() * 17; l.y = -.4f + rng.nextFloat() * 4f;
            boolean clear = Math.hypot(l.x, l.y) > 2.6;
            for (Leaper o : leapers) clear &= Math.hypot(l.x - o.x, l.y - o.y) > 2.6;
            if (!clear) continue;
            l.fromX = l.x + (l.x > 5 ? 9 : -9); l.fromY = l.y + 5;
            l.style = rng.nextInt(1000);
            leapers.add(l);
        }
        bestLength = Float.MAX_VALUE;
        shortest(new int[leapers.size()], 0, 0, 0);
        route = best;
        yarn = yarnLeft = bestLength * Math.max(SPARE_LEAST, SPARE_FIRST - number * .15f) + 1;
    }
    private void shortest(int[] path, int n, int used, float length) {
        if (length >= bestLength) return;
        if (n == path.length) { bestLength = length; best = path.clone(); return; }
        for (int i = 0; i < path.length; i++) if ((used >> i & 1) == 0) {
            path[n] = i;
            shortest(path, n + 1, used | 1 << i, n == 0 ? 0 : length + (float) gap(leapers.get(path[n - 1]), leapers.get(i)));
        }
    }
    private static double gap(Leaper a, Leaper b) { return Math.hypot(a.x - b.x, a.y - b.y); }

    /** The finger is at this place. */
    void draw(float x, float y) {
        if (phase != DRAW) return;
        if (line.isEmpty()) { line.add(new float[]{x, y}); touch(x, y, x, y); return; }
        if (yarnLeft <= 0) return;
        float[] last = line.get(line.size() - 1);
        float dx = x - last[0], dy = y - last[1], d = (float) Math.hypot(dx, dy);
        if (d < .12f) return;
        if (d > yarnLeft) { x = last[0] + dx * yarnLeft / d; y = last[1] + dy * yarnLeft / d; d = yarnLeft; }
        yarnLeft -= d;
        line.add(new float[]{x, y});
        touch(last[0], last[1], x, y);
        if (hits.size() == leapers.size()) go();
    }
    /** The finger lifted. One line is all you get, unless it has not caught anyone yet. */
    void lift() {
        if (phase != DRAW) return;
        if (hits.isEmpty()) { line.clear(); yarnLeft = yarn; } else go();
    }
    private void touch(float ax, float ay, float bx, float by) {
        // In the order the line meets them, even if one quick move passes several.
        for (;;) {
            Leaper next = null; float soonest = 9;
            for (Leaper l : leapers) if (l.order < 0) {
                float cx = l.x, cy = l.y + 1, dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy;
                float t = len == 0 ? 0 : Math.max(0, Math.min(1, ((cx - ax) * dx + (cy - ay) * dy) / len));
                if (Math.hypot(ax + dx * t - cx, ay + dy * t - cy) < TOUCH && t < soonest) { soonest = t; next = l; }
            }
            if (next == null) return;
            next.order = hits.size();
            hits.add(next);
        }
    }
    private void go() { phase = hits.isEmpty() ? OUT : HIT; at = time; }

    /** Returns the orderly hit on this tick, or null. */
    Leaper step(float dt) {
        time += dt;
        float t = time - at;
        if (phase == INTRO && t >= INTRO_TIME) { phase = DRAW; at = time; }
        else if (phase == DRAW && t >= drawTime) go();
        else if (phase == HIT) {
            if (struck < hits.size() && t >= (struck + 1) * HIT_TIME) {
                Leaper l = hits.get(struck++);
                l.hitAt = time;
                return l;
            }
            if (struck == hits.size() && t >= (struck + 1) * HIT_TIME) { phase = OUT; at = time; }
        } else if (phase == OUT && t >= OUT_TIME) done = true;
        return null;
    }
    boolean perfect() { return hits.size() == leapers.size(); }
    float drawLeft() { return phase == DRAW ? 1 - (time - at) / drawTime : phase == INTRO ? 1 : 0; }

    /** Where she is right now while she dashes from one to the next. */
    float herX() { return her(true); }
    float herY() { return her(false); }
    private float her(boolean x) {
        float t = time - at;
        if (phase == HIT) {
            int i = Math.min(hits.size(), (int) (t / HIT_TIME));
            float part = Math.min(1, t / HIT_TIME - i);
            part = part * part * (3 - 2 * part);
            float a = i == 0 ? 0 : spot(i - 1, x), b = i < hits.size() ? spot(i, x) : a;
            return a + (b - a) * part;
        }
        if (phase == OUT && !hits.isEmpty()) return spot(hits.size() - 1, x) * Math.max(0, 1 - t / (OUT_TIME * .7f));
        return 0;
    }
    private float spot(int i, boolean x) { return x ? hits.get(i).x - 1.1f : hits.get(i).y; }
}
