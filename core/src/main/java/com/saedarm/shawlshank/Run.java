package com.saedarm.shawlshank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All the rules of one run. Draws nothing and plays nothing, so a bot can run it without a screen. */
final class Run {
    static final float DT = 1 / 120f;

    // ---- running and jumping ----
    static final float START_SPEED = 8, TOP_SPEED = 16, TOP_SPEED_AT = 1300; // metres a second, metres
    static final float DOUBLE = 12, BOARD_HOP = 9.5f;                        // upward speed (first jump is in Grandma)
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

    // ---- energy ----
    static final float FULL = 100, START_ENERGY = 60; // full = Senior Moment
    static final float DRAIN = 3.2f, DRAIN_LATE = 9.5f, DRAIN_LATE_AT = 3000; // a second, at the start and by this many metres
    static final float CANDY = 3.5f, WHACK = 12, BUMP = 18;
    static final float CHOPPER_AT = 45;   // below this the helicopter starts closing in
    static final float SAFE_AFTER_BUMP = 1.2f;
    static final float FOE_CHANCE = .45f; // how often the next piece is one with foes

    // ---- Senior Moment ----
    static final float AFTER_MOMENT = 50, PER_HIT = 4, PERFECT_BONUS = 8; // energy she comes out with

    // ---- purse ----
    static final float UNDO = .18f; // a swipe starts with a touch, which starts a jump. Within this long, take the jump back

    // ---- street and boss ----
    static final int FIRST_STREET = 250, NEXT_STREET = 450; // metres of roof
    static final int FIRST_BOSS = 2, NEXT_BOSS = 3;         // Senior Moments
    static final float REST = 4;                            // seconds of plain roof between special things
    static final float BOSS_PRIZE = 45;
    static final int ROOF = 0, ZIP = 1, STREET = 2, TO_BOSS = 3, BOSS_FIGHT = 4;
    static final float ZIP_TIME = 1.5f, TO_BOSS_TIME = .9f, IRIS = .35f; // the black circle that closes and opens between scenes

    // ---- events for the screen ----
    static final int JUMPED = 0, DOUBLED = 1, LANDED = 2, VAULTED = 3, BOARDED = 4, HOPPED = 5, BONKED = 6, FELL = 7,
        SWUNG = 8, WHACKED = 9, CLANGED = 10, BUMPED = 11, ATE = 12, NETTED = 13, CAUGHT = 14,
        MOMENT = 15, STRUCK = 16, PERFECT = 17, MOMENT_OVER = 18,
        FIRED = 19, SPLAT = 20, CRASHED = 21, LATCHED = 22, SHOOK = 23, RAMPED = 24, LANE = 25, LAUNCHED = 26, ZIPPED = 27,
        SCENE = 28, CAKE_UP = 29, BINGO_UP = 30, RETURNED = 31, BOSS_HIT = 32, BOSS_DOWN = 33, READY = 34;
    static final class Event { final int type; final float x, y; Event(int t, float x, float y) { type = t; this.x = x; this.y = y; } }

    static final class Roof { float x, y, w, hintX; int style, hint = -1; float end() { return x + w; } }
    static final class Board { float x, y, w, h; int style; float end() { return x + w; } }
    static final class Candy { float x, y; int style; }
    static final class Foe {
        int kind, style; float home, y, roll, hitAt = -1, hitX; boolean passed, clanged;
        /** Carts roll at her. Their place depends only on where she is, so it's the same every time. */
        float at(float herX) { return kind == Chunks.CART ? home + Math.max(0, Math.min(roll, (home - herX) * .2f)) : home; }
        boolean down() { return hitAt >= 0; }
        float half() { return kind == Chunks.CART ? .55f : .35f; }
        float height() { return kind == Chunks.CART ? .95f : 1.7f; }
    }

    static final int GROUND = 0, AIR = 1, BOARD = 2, BONK = 3, NET = 4;

    /** Her body. Small and copyable so the bot can try a jump before doing it. */
    static final class Body {
        float x, y, vy, coyote, buffer;
        int state = GROUND, jumps = 1;
        void set(Body b) { x = b.x; y = b.y; vy = b.vy; coyote = b.coyote; buffer = b.buffer; state = b.state; jumps = b.jumps; }
    }

    final List<Roof> roofs = new ArrayList<>();
    final List<Board> boards = new ArrayList<>();
    final List<Candy> candy = new ArrayList<>();
    final List<Foe> foes = new ArrayList<>();
    final List<Event> events = new ArrayList<>();
    final Body body = new Body();
    final float startX;
    float prevX, prevY, time, energy = START_ENERGY, swungAt = -9, safeUntil;
    int whacks, sweets, bumps, moments, perfects;
    boolean over, caught, ready; // ready: the bar filled, waiting for a safe spot
    Moment moment;
    Street street;
    Boss boss;
    int scene = ROOF, streets, bosses;
    float sceneTime = 9, caughtFor;
    final Grandma who;
    private float resumedAt = -9, rested, farther;
    private int nextStreet = FIRST_STREET, nextBoss = FIRST_BOSS;
    private boolean arena;
    private final Body before = new Body(); // as she was when the last touch began
    private float touchedAt = -9;
    private final Random rng;
    private final Chunks.Chunk[] script;
    private int scriptAt;
    private String lastName = "";

    /** The script plays first, then random chunks. */
    Run(long seed, float startAt, Chunks.Chunk[] script, Grandma who) {
        this.who = who;
        rng = new Random(seed);
        this.script = script;
        startX = startAt;
        Roof r = new Roof();
        r.x = startAt - 12; r.w = 12 + speedAt(startAt) * 1.5f;
        roofs.add(r);
        body.x = prevX = startAt;
        fill();
    }
    /** One endless flat roof with nothing on it, for the boss fight. */
    static Run flat(Grandma who) {
        Run r = new Run(1, 600, new Chunks.Chunk[0], who);
        r.roofs.clear(); r.boards.clear(); r.candy.clear(); r.foes.clear();
        Roof roof = new Roof();
        roof.x = 560; roof.w = 50000; roof.style = 1;
        r.roofs.add(roof);
        r.arena = true;
        return r;
    }
    /** For tests: straight to a scene. */
    void jumpTo(int to) {
        if (to == STREET) street = new Street(rng, streets++);
        if (to == BOSS_FIGHT) boss = new Boss(rng, bosses, who);
        if (to == ZIP) sceneTime = 0;
        go(to);
    }
    void calm() { rested = 0; } // for tests: no special scenes
    void say(int type) { say(events, type, body); }

    static float speedAt(float x) {
        float t = Math.min(1, Math.max(0, x) / TOP_SPEED_AT);
        return START_SPEED + (TOP_SPEED - START_SPEED) * t;
    }
    private static float stretch(float x) { return 1 + STRETCH * Math.min(1, Math.max(0, (x - STRETCH_FROM) / (STRETCH_AT - STRETCH_FROM))); }
    static float drainAt(float x) { return DRAIN + (DRAIN_LATE - DRAIN) * Math.min(1, Math.max(0, x) / DRAIN_LATE_AT); }
    /** How many metres the screen shows. Widens with speed so gaps always show up in time. */
    static float viewWidth(float speed) { return 21 + 5 * (speed - START_SPEED) / (TOP_SPEED - START_SPEED); }
    static final float PLAYER_AT = .24f; // how far across the screen she runs

    private float fast(float x) { return speedAt(x) * who.speed; }
    float speed() { return arena ? 12 : fast(body.x); }
    float reach() { return who.reach + .08f * (speed() - START_SPEED); }
    int metres() { return (int) (body.x - startX + farther); }
    boolean swinging() { return time - swungAt < who.swing; }

    // ---- building the rooftops ----
    private void fill() {
        while (scriptAt < script.length || roofs.get(roofs.size() - 1).end() < body.x + 70) add(pick());
        float gone = body.x - 25;
        while (roofs.size() > 2 && roofs.get(0).end() < gone) roofs.remove(0);
        while (!boards.isEmpty() && boards.get(0).end() < gone) boards.remove(0);
        while (!foes.isEmpty() && foes.get(0).home < gone) foes.remove(0);
        while (!candy.isEmpty() && candy.get(0).x < gone) candy.remove(0);
    }
    private Chunks.Chunk pick() {
        if (scriptAt < script.length) return script[scriptAt++];
        Roof last = roofs.get(roofs.size() - 1);
        boolean wantFoe = rng.nextFloat() < FOE_CHANCE;
        for (int tries = 0; ; tries++) {
            int first = wantFoe && tries < 25 ? Chunks.FIRST_FOE_CHUNK : 0;
            Chunks.Chunk c = Chunks.ALL[first + rng.nextInt(Chunks.ALL.length - first)];
            float y = last.y + c.rise();
            // Out of range is allowed if it heads back, so there is always a legal piece.
            if (c.from > last.end() || (y < -4 && c.rise() <= 0) || (y > 5 && c.rise() >= 0) || (c.name.equals(lastName) && tries < 40)) continue;
            lastName = c.name;
            return c;
        }
    }
    private void add(Chunks.Chunk c) {
        int lesson = script == Chunks.LESSONS && c == script[scriptAt - 1] ? scriptAt - 1 : -1;
        for (Chunks.Seg s : c.segs) {
            Roof a = roofs.get(roofs.size() - 1);
            float v = fast(a.end()), g = stretch(a.end()) * v, along = v * 1.1f / stretch(a.end());
            Roof r = new Roof();
            r.x = a.end() + s.gap * g;
            r.w = s.roof * along;
            r.y = a.y + s.rise;
            r.style = rng.nextInt(1000);
            if (s.boardLen > 0) {
                Board b = new Board();
                b.x = a.end() + s.boardAt * g;
                b.w = s.boardLen * g;
                b.y = a.y + BOARD_LOW;
                b.h = BOARD_HIGH - BOARD_LOW;
                b.style = rng.nextInt(1000);
                boards.add(b);
                for (int i = 0; i < 6; i++) sweet(b.x + b.w * (i + .7f) / 6, b.y + 1.9f);
            } else {
                // candy along the path a good jump takes
                float high = s.gap < .5f ? 1.5f : s.gap < .9f ? 2.6f : 4f;
                for (int i = 1; i <= 4; i++) {
                    float t = i / 5f;
                    sweet(a.end() + (r.x - a.end()) * t, a.y + s.rise * t + 1 + high * 4 * t * (1 - t));
                }
            }
            for (int i = 0; i < s.foes.length; i += 2) {
                Foe f = new Foe();
                f.kind = (int) s.foes[i];
                f.home = r.x + (float) s.foes[i + 1] * along;
                f.roll = Math.min(4, r.end() - 1 - f.home);
                f.y = r.y;
                f.style = rng.nextInt(1000);
                foes.add(f);
            }
            if (s.foes.length == 0 && s.roof >= 1 && rng.nextFloat() < .6f)
                for (int i = 0; i < 4; i++) sweet(r.x + r.w * (.35f + .1f * i), r.y + .9f);
            if (lesson >= 0) {
                Roof on = s.foes.length > 0 ? r : a;
                on.hint = lesson;
                on.hintX = s.foes.length > 0 ? foes.get(foes.size() - 1).home - 2 : a.end() - 4;
            }
            roofs.add(r);
        }
    }
    private void sweet(float x, float y) { Candy c = new Candy(); c.x = x; c.y = y; c.style = rng.nextInt(1000); candy.add(c); }

    // ---- one tick ----
    void step(boolean pressed, boolean held) {
        prevX = body.x; prevY = body.y;
        if (over) return;
        sceneTime += DT;
        if (caught) {
            caughtFor += DT;
            time += DT;
            Body b = scene == BOSS_FIGHT ? boss.stage.body : body;
            if (boss != null) { boss.stage.prevX = b.x; boss.stage.prevY = b.y; }
            b.y += Math.min(9, caughtFor * 7) * DT;
            b.x += 3 * DT;
            if (caughtFor > 1.5f) { over = true; say(events, CAUGHT, body); }
            return;
        }
        if (moment != null) { during(); return; }
        if (scene != ROOF) { elsewhere(pressed, held); return; }
        time += DT;
        if (pressed) { before.set(body); touchedAt = time; }
        step(body, pressed, held, events);
        if (arena) return;
        rested += DT;
        fill();
        if (body.state != BONK) {
            eat();
            fight();
            if (energy >= FULL && !ready) { ready = true; say(READY); }
            energy -= drainAt(body.x) * who.drain * DT;
            if (rested > REST && safeSpot()) {
                if (ready) {
                    ready = false; rested = 0;
                    moment = new Moment(rng, moments++);
                    say(MOMENT);
                    return;
                }
                if (moments >= nextBoss) { nextBoss = moments + NEXT_BOSS; go(TO_BOSS); return; }
                if (body.x - startX > nextStreet) { nextStreet = (int) (body.x - startX) + NEXT_STREET; go(ZIP); say(ZIPPED); return; }
            }
            starve();
        }
        if (body.y < floorUnder(body.x) - 9) { over = true; say(events, FELL, body); }
    }

    /** On a roof, with room ahead and nobody close, so nothing nasty is waiting when time starts again. */
    private boolean safeSpot() {
        if (body.state != GROUND) return false;
        Roof r = roofAt(body.x);
        if (r == null || r.end() - body.x < speed() * .75f) return false;
        for (Foe f : foes) if (!f.down() && !f.passed && Math.abs(f.at(body.x) - body.x) < speed()) return false;
        return true;
    }
    private void during() {
        Moment m = moment;
        Moment.Leaper l = m.step(DT);
        if (l != null) {
            whacks++;
            events.add(new Event(STRUCK, body.x + l.x, body.y + l.y + 1));
            if (m.struck == m.leapers.size()) { perfects++; say(events, PERFECT, body); }
        }
        if (!m.done) return;
        rested = 0;
        energy = AFTER_MOMENT + PER_HIT * m.hits.size() + (m.perfect() ? PERFECT_BONUS : 0);
        moment = null;
        resumedAt = time;
        say(events, MOMENT_OVER, body);
    }
    /** How fast time runs. It eases back in after a Senior Moment. */
    float pace() { return moment != null ? 1 : Math.min(1, .3f + (time - resumedAt) * 1.6f); }

    private void starve() {
        if (energy > 0) return;
        energy = 0; caught = true;
        if (scene == ROOF) body.state = NET;
        if (boss != null) boss.stage.body.state = NET;
        say(events, NETTED, scene == BOSS_FIGHT ? boss.stage.body : body);
    }
    private void go(int to) { scene = to; sceneTime = 0; say(SCENE); }
    private void backToRoof() {
        street = null; boss = null; rested = 0;
        resumedAt = time;
        safeUntil = time + 1;
        go(ROOF);
    }
    /** Everything that isn't the rooftops. The roof run is frozen meanwhile, so coming back is always fair. */
    private void elsewhere(boolean pressed, boolean held) {
        if (scene == ZIP) {
            if (sceneTime >= ZIP_TIME) { street = new Street(rng, streets++); go(STREET); }
        } else if (scene == TO_BOSS) {
            if (sceneTime >= TO_BOSS_TIME) { boss = new Boss(rng, bosses, who); go(BOSS_FIGHT); }
        } else if (scene == STREET) {
            int w = street.whacks, c = street.sweets;
            float change = street.step(DT);
            whacks += street.whacks - w; sweets += street.sweets - c;
            farther += street.speed * DT;
            events.addAll(street.events); street.events.clear();
            energy = Math.min(FULL, energy + change);
            if (street.launchedAt < 0) { energy -= drainAt(body.x) * who.drain * DT; starve(); }
            if (street.done) backToRoof();
        } else {
            energy = Math.min(FULL, energy + boss.step(pressed, held));
            farther += boss.stage.speed() * DT;
            events.addAll(boss.stage.events); boss.stage.events.clear();
            if (boss.beatenAt < 0) { if (boss.time > Boss.INTRO) energy -= DRAIN * .6f * who.drain * DT; starve(); }
            if (boss.done) { bosses++; energy = Math.min(FULL - 5, energy + BOSS_PRIZE); backToRoof(); }
        }
    }
    /** 0 = the whole screen shows, 1 = black. */
    float iris() {
        float in = 1 - sceneTime / IRIS, out = 0;
        if (scene == ZIP) out = (sceneTime - ZIP_TIME + IRIS) / IRIS;
        if (scene == TO_BOSS) out = (sceneTime - TO_BOSS_TIME + IRIS) / IRIS;
        if (scene == STREET && street.launchedAt >= 0) out = (street.time - street.launchedAt - Street.LAUNCH_TIME + IRIS) / IRIS;
        if (scene == BOSS_FIGHT && boss.beatenAt >= 0) out = (boss.time - boss.beatenAt - Boss.BEATEN_TIME + IRIS) / IRIS;
        if (scene == ZIP || scene == TO_BOSS) in = 0;
        return Math.max(0, Math.min(1, Math.max(in, out)));
    }

    /** Swing the purse. undoJump: this came from a swipe, so take back the jump its first touch started. */
    void swing(boolean undoJump) {
        if (over || caught || moment != null || body.state == BONK) return;
        if (scene == BOSS_FIGHT) { boss.stage.swing(undoJump); return; }
        if (scene != ROOF) return;
        if (undoJump && time - touchedAt < UNDO && body.state == AIR) {
            if (before.state == GROUND) {
                // Only if she can be put back on this roof. At the very edge the jump stands.
                Roof r = roofAt(body.x);
                if (r != null && body.x + speed() * .2f < r.end() && body.y - r.y < 2.2f) body.vy = -14;
            } else if (body.jumps < before.jumps) {
                body.jumps = before.jumps;
                body.vy = before.vy - GRAVITY * (time - touchedAt);
            }
            body.buffer = 0;
        }
        touchedAt = -9;
        if (time - swungAt < who.again) return;
        swungAt = time;
        say(events, SWUNG, body);
    }

    private void eat() {
        for (int i = candy.size() - 1; i >= 0; i--) {
            Candy c = candy.get(i);
            float dx = c.x - body.x, dy = c.y - body.y - .9f;
            if (dx * dx + dy * dy > 1.3f) continue;
            candy.remove(i);
            energy = Math.min(FULL, energy + CANDY);
            sweets++;
            events.add(new Event(ATE, c.x, c.y));
        }
    }
    private void fight() {
        for (Foe f : foes) {
            if (f.down() || f.passed) continue;
            float x = f.at(body.x), dx = x - body.x;
            if (dx < -1.2f) { f.passed = true; continue; }
            float apart = body.y - f.y;
            if (swinging() && dx > -.5f && dx < reach() && apart > -2.2f && apart < f.height() + 1) {
                if (f.kind == Chunks.ORDERLY) {
                    f.hitAt = time; f.hitX = x;
                    whacks++;
                    energy = Math.min(FULL, energy + WHACK + who.bonus);
                    events.add(new Event(WHACKED, x, f.y + 1.2f));
                    continue;
                }
                if (!f.clanged) { f.clanged = true; events.add(new Event(CLANGED, x, f.y + .8f)); }
            }
            if (time > safeUntil && Math.abs(dx) < f.half() + HALF * .7f && apart < f.height() && apart > -1.5f) {
                safeUntil = time + SAFE_AFTER_BUMP;
                energy = Math.max(0, energy - BUMP);
                bumps++;
                events.add(new Event(BUMPED, x, f.y + 1));
            }
        }
    }
    private float floorUnder(float x) {
        float low = Float.MAX_VALUE;
        for (Roof r : roofs) if (r.end() > x - 12 && r.x < x + 12) low = Math.min(low, r.y);
        return low == Float.MAX_VALUE ? 0 : low;
    }

    /** Moves any body through this run's rooftops. The bot passes a copy and null events. */
    void step(Body b, boolean pressed, boolean held, List<Event> out) {
        if (b.state == BONK) { b.vy = Math.max(-MAX_FALL, b.vy - GRAVITY * DT); b.y += b.vy * DT; return; }
        b.x += (arena ? 12 : fast(b.x)) * DT;
        b.buffer = pressed ? BUFFER : b.buffer - DT;
        b.coyote -= DT;

        Board board = boardAt(b.x, b.y + 1);
        if (b.state == BOARD) {
            if (board == null || !held) {
                b.state = AIR; b.vy = BOARD_HOP; b.jumps = 1; b.buffer = 0;
                say(out, HOPPED, b);
            } else {
                b.vy = 0;
                float top = board.y + board.h - 1.7f;
                b.y = b.y > top ? Math.max(top, b.y - 4 * DT) : Math.min(top, b.y + BOARD_CLIMB * DT);
            }
        } else if (b.state == AIR && held && board != null && b.vy < 5) {
            b.state = BOARD; b.vy = 0; b.buffer = 0;
            say(out, BOARDED, b);
        }

        if (b.buffer > 0) {
            if (b.state == GROUND || (b.state == AIR && b.coyote > 0)) {
                b.state = AIR; b.vy = who.jump; b.jumps = 1; b.buffer = 0; b.coyote = 0;
                say(out, JUMPED, b);
            } else if (b.state == AIR && b.jumps > 0 && pressed && !aboutToLand(b)) {
                b.vy = DOUBLE; b.jumps--; b.buffer = 0;
                say(out, DOUBLED, b);
            }
        }

        if (b.state == AIR) {
            b.vy = Math.max(-MAX_FALL, b.vy - (b.vy > 0 && held ? HOLD_GRAVITY : GRAVITY) * DT);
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
        Roof r = roofAt(b.x + fast(b.x) * EARLY);
        return r != null && b.y >= r.y && b.y + b.vy * EARLY - GRAVITY * EARLY * EARLY / 2 <= r.y;
    }
    static void say(List<Event> out, int type, Body b) { if (out != null) out.add(new Event(type, b.x, b.y)); }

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
