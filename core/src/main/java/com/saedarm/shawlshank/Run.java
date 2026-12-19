package com.saedarm.shawlshank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All the rules of one run. Draws nothing and plays nothing, so a bot can run it without a screen. */
final class Run {
    static final float DT = 1 / 120f;

    // ---- feel ----
    static final float START_SPEED = 8, TOP_SPEED = 16, TOP_SPEED_AT = 1300; // metres a second, metres
    static final float JUMP = 13, DOUBLE = 12, BOARD_HOP = 9.5f;             // upward speed
    static final float GRAVITY = 46, HOLD_GRAVITY = 26;                      // holding while rising = higher jump
    static final float MAX_FALL = 24;
    static final float COYOTE = .09f;  // can still jump this long after running off an edge
    static final float BUFFER = .13f;  // a tap this long before landing still counts
    static final float EARLY = .10f;   // a tap this close to landing is the next jump, not a double jump
    static final float LEDGE = 1f;     // missing a roof by less than this, she scrambles up
    static final float BOARD_CLIMB = .6f;
    static final float STRETCH = .28f, STRETCH_FROM = 300, STRETCH_AT = 2500; // gaps get up to 28% longer
    static final float HALF = .3f;     // half her width
    static final float BOARD_LOW = 1.0f, BOARD_HIGH = 4.6f; // billboard edges above the roof before it

    /** Jump feel presets: same jump height, quicker or slower through the air. */
    static final String[] FEELS = {"FLOATY", "NORMAL", "SNAPPY"};
    private static final float[] FEEL_K = {.87f, 1f, 1.14f};

    // ---- events for the screen ----
    static final int JUMPED = 0, DOUBLED = 1, LANDED = 2, VAULTED = 3, BOARDED = 4, HOPPED = 5, BONKED = 6, FELL = 7;
    static final class Event { final int type; final float x, y; Event(int t, float x, float y) { type = t; this.x = x; this.y = y; } }

    static final class Roof { float x, y, w; int style, hint = -1; float end() { return x + w; } }
    static final class Board { float x, y, w, h, base; int style; float end() { return x + w; } }

    static final int GROUND = 0, AIR = 1, BOARD = 2, BONK = 3;

    /** Dolores. Small and copyable so the bot can try a jump before doing it. */
    static final class Body {
        float x, y, vy, coyote, buffer;
        int state = GROUND, jumps = 1;
        boolean held;
        void set(Body b) {
            x = b.x; y = b.y; vy = b.vy; coyote = b.coyote; buffer = b.buffer;
            state = b.state; jumps = b.jumps; held = b.held;
        }
    }

    final List<Roof> roofs = new ArrayList<>();
    final List<Board> boards = new ArrayList<>();
    final List<Event> events = new ArrayList<>();
    final Body body = new Body();
    final float startX;
    float prevX, prevY, time;
    boolean over;
    private final float k;
    private final Random rng;
    private final Chunks.Chunk[] script;
    private int scriptAt;
    private String lastName = "";

    Run(long seed, int feel, float startAt) { this(seed, feel, startAt, startAt > 0 ? new Chunks.Chunk[0] : Chunks.OPENING); }

    /** The script plays first, then random chunks. */
    Run(long seed, int feel, float startAt, Chunks.Chunk[] script) {
        rng = new Random(seed);
        k = FEEL_K[feel];
        this.script = script;
        startX = startAt;
        Roof r = new Roof();
        r.x = startAt - 12; r.w = 12 + speedAt(startAt) * 1.5f; r.y = 0;
        roofs.add(r);
        body.x = prevX = startAt;
        fill();
    }

    static float speedAt(float x) {
        float t = Math.min(1, Math.max(0, x) / TOP_SPEED_AT);
        return START_SPEED + (TOP_SPEED - START_SPEED) * t;
    }
    private static float stretch(float x) { return 1 + STRETCH * Math.min(1, Math.max(0, (x - STRETCH_FROM) / (STRETCH_AT - STRETCH_FROM))); }
    /** How many metres the screen shows. Widens with speed so gaps always show up in time. */
    static float viewWidth(float speed) { return 21 + 5 * (speed - START_SPEED) / (TOP_SPEED - START_SPEED); }
    static final float PLAYER_AT = .18f; // how far across the screen she runs

    float speed() { return speedAt(body.x); }
    int metres() { return (int) (body.x - startX); }

    // ---- building the rooftops ----
    private void fill() {
        while (scriptAt < script.length || roofs.get(roofs.size() - 1).end() < body.x + 70) add(pick());
        while (roofs.size() > 2 && roofs.get(0).end() < body.x - 25) roofs.remove(0);
        while (!boards.isEmpty() && boards.get(0).end() < body.x - 25) boards.remove(0);
    }
    private Chunks.Chunk pick() {
        if (scriptAt < script.length) return script[scriptAt++];
        Roof last = roofs.get(roofs.size() - 1);
        for (int tries = 0; ; tries++) {
            Chunks.Chunk c = Chunks.ALL[rng.nextInt(Chunks.ALL.length)];
            float y = last.y + c.rise();
            // Out of range is allowed if it heads back, so there is always a legal piece.
            if (c.from > last.end() || (y < -4 && c.rise() <= 0) || (y > 5 && c.rise() >= 0) || (c.name.equals(lastName) && tries < 40)) continue;
            lastName = c.name;
            return c;
        }
    }
    private void add(Chunks.Chunk c) {
        if (script == Chunks.OPENING && scriptAt <= script.length && c == script[scriptAt - 1]) roofs.get(roofs.size() - 1).hint = scriptAt - 1;
        for (Chunks.Seg s : c.segs) {
            Roof a = roofs.get(roofs.size() - 1);
            float v = speedAt(a.end()), g = stretch(a.end()) / k * v;
            Roof r = new Roof();
            r.x = a.end() + s.gap * g;
            r.w = s.roof * v * 1.1f / stretch(a.end());
            r.y = a.y + s.rise;
            r.style = rng.nextInt(1000);
            if (s.boardLen > 0) {
                Board b = new Board();
                b.x = a.end() + s.boardAt / k * v;
                b.w = s.boardLen * g;
                b.y = a.y + BOARD_LOW;
                b.h = BOARD_HIGH - BOARD_LOW;
                b.base = a.y;
                b.style = rng.nextInt(1000);
                boards.add(b);
            }
            roofs.add(r);
        }
    }

    // ---- one tick ----
    void step(boolean pressed, boolean held) {
        prevX = body.x; prevY = body.y;
        if (over) return;
        time += DT;
        step(body, pressed, held, events);
        fill();
        if (body.y < floorUnder(body.x) - 9) { over = true; events.add(new Event(FELL, body.x, body.y)); }
    }
    private float floorUnder(float x) {
        float low = Float.MAX_VALUE;
        for (Roof r : roofs) if (r.end() > x - 12 && r.x < x + 12) low = Math.min(low, r.y);
        return low == Float.MAX_VALUE ? 0 : low;
    }

    /** Moves any body through this run's rooftops. The bot passes a copy and null events. */
    void step(Body b, boolean pressed, boolean held, List<Event> out) {
        b.held = held;
        if (b.state == BONK) { b.vy = Math.max(-MAX_FALL, b.vy - GRAVITY * DT); b.y += b.vy * DT; return; }
        b.x += speedAt(b.x) * DT;
        b.buffer = pressed ? BUFFER : b.buffer - DT;
        b.coyote -= DT;

        Board board = boardAt(b.x, b.y + 1);
        if (b.state == BOARD) {
            if (board == null || !held) {
                b.state = AIR; b.vy = BOARD_HOP * k; b.jumps = 1; b.buffer = 0;
                say(out, HOPPED, b);
            } else {
                b.vy = 0;
                float top = board.y + board.h - 1.7f;
                b.y = b.y > top ? Math.max(top, b.y - 4 * DT) : Math.min(top, b.y + BOARD_CLIMB * DT);
            }
        } else if (b.state == AIR && held && board != null && b.vy < 5 * k) {
            b.state = BOARD; b.vy = 0; b.buffer = 0;
            say(out, BOARDED, b);
        }

        if (b.buffer > 0) {
            if (b.state == GROUND || (b.state == AIR && b.coyote > 0)) {
                b.state = AIR; b.vy = JUMP * k; b.jumps = 1; b.buffer = 0; b.coyote = 0;
                say(out, JUMPED, b);
            } else if (b.state == AIR && b.jumps > 0 && pressed && !aboutToLand(b)) {
                b.vy = DOUBLE * k; b.jumps--; b.buffer = 0;
                say(out, DOUBLED, b);
            }
        }

        if (b.state == AIR) {
            float g = (b.vy > 0 && held ? HOLD_GRAVITY : GRAVITY) * k * k;
            b.vy = Math.max(-MAX_FALL * k, b.vy - g * DT);
            b.y += b.vy * DT;
        }

        Roof r = roofAt(b.x);
        if (b.state == GROUND) {
            if (r == null) { b.state = AIR; b.vy = 0; b.coyote = COYOTE; b.jumps = 1; }
        } else if (b.state == AIR && r != null && b.y <= r.y) {
            float under = r.y - b.y;
            if (under > LEDGE) {
                b.state = BONK; b.vy = 2; b.x = r.x - HALF;
                say(out, BONKED, b);
            } else {
                boolean vault = under > .35f || b.vy > 0;
                b.y = r.y; b.vy = 0; b.state = GROUND; b.jumps = 1;
                say(out, vault ? VAULTED : LANDED, b);
            }
        }
    }
    private boolean aboutToLand(Body b) {
        if (b.vy >= 0) return false;
        Roof r = roofAt(b.x + speedAt(b.x) * EARLY);
        return r != null && b.y >= r.y && b.y + b.vy * EARLY - GRAVITY * k * k * EARLY * EARLY / 2 <= r.y;
    }
    private static void say(List<Event> out, int type, Body b) { if (out != null) out.add(new Event(type, b.x, b.y)); }

    Roof roofAt(float x) {
        for (Roof r : roofs) if (x + HALF > r.x && x - HALF < r.end()) return r;
        return null;
    }
    Roof roofAfter(float x) {
        for (Roof r : roofs) if (r.x > x) return r;
        return null;
    }
    private Board boardAt(float x, float y) {
        for (Board b : boards) if (x > b.x && x < b.end() && y > b.y && y < b.y + b.h) return b;
        return null;
    }
}
