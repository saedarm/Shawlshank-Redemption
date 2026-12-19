package com.saedarm.shawlshank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The mobility scooter. Three lanes seen from behind. Distances ahead (z) are metres, lanes are 0, 1 and 2. */
final class Street {
    static final int CAR = 0, TRASH = 1, HOLE = 2, ORDERLY = 3, RAMP = 4, SWEET = 5;
    static final float FIRE_AGAIN = .24f, LANE_TIME = .13f, SEE = 75;
    static final float CRASH = 15, TRASH_HIT = 8, CLING_DRAIN = 7, SAFE = 1.2f, LAUNCH_TIME = 1.1f;
    static final int SHAKES = 3;

    static final class Thing { int kind, lane, style; float z, y; boolean gone, passed; float hitAt = -1; }
    static final class Shot { float lane, z, from; boolean gone; }

    final List<Thing> things = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Run.Event> events = new ArrayList<>();
    final float speed, length;
    final int number;
    float time, dist, x = 1, y, vy, safeUntil = 1, firedAt = -9, launchedAt = -1;
    int lane = 1, shakes, whacks, sweets;
    boolean clinging, done;
    private int lastDir;

    Street(Random rng, int number) {
        this.number = number;
        speed = Math.min(29, 20 + 2.2f * number);
        length = speed * Math.min(30, 20 + 2.5f * number);
        float gap = speed * Math.max(.68f, .95f - .06f * number), z = speed * 2.2f;
        int free = 1;
        boolean airborne = false;
        while (z < length - speed * 1.5f) {
            int was = free;
            free = rng.nextInt(3);
            int a = (free + 1) % 3, b = (free + 2) % 3;
            float roll = rng.nextFloat();
            if (airborne) {
                // she may be in the air over the last ramp's lane, so its landing is always clear
                put(CAR, (was + 1) % 3, z, rng); put(rng.nextBoolean() ? CAR : TRASH, (was + 2) % 3, z, rng);
                free = was; airborne = false;
            } else if (roll < .28f) {
                put(CAR, a, z, rng); sweets(free, z - gap * .3f, gap * .6f, 0, rng);
            } else if (roll < .5f) {
                put(CAR, a, z, rng); put(rng.nextBoolean() ? CAR : HOLE, b, z, rng); sweets(free, z - gap * .3f, gap * .6f, 0, rng);
            } else if (roll < .68f) {
                put(CAR, a, z, rng); put(HOLE, b, z, rng); put(rng.nextFloat() < .6f ? ORDERLY : TRASH, free, z, rng);
            } else if (roll < .84f) {
                put(ORDERLY, free, z, rng); put(TRASH, a, z, rng);
            } else {
                put(RAMP, free, z, rng); put(CAR, a, z, rng);
                sweets(free, z + speed * .25f, speed * .5f, 2.2f, rng);
                z += gap * .35f; airborne = true;
            }
            z += gap;
        }
        for (int i = 0; i < 3; i++) put(RAMP, i, length, rng);
    }
    private void put(int kind, int lane, float z, Random rng) {
        Thing t = new Thing(); t.kind = kind; t.lane = lane; t.z = z; t.style = rng.nextInt(1000); things.add(t);
    }
    private void sweets(int lane, float z, float span, float y, Random rng) {
        for (int i = 0; i < 4; i++) { put(SWEET, lane, z + span * i / 3, rng); things.get(things.size() - 1).y = y; }
    }
    private void say(int type, float lane, float z) { events.add(new Run.Event(type, lane, z)); }

    void steer(int dir) {
        if (launchedAt >= 0) return;
        int to = Math.max(0, Math.min(2, lane + dir));
        if (clinging && dir != lastDir) {
            lastDir = dir;
            if (++shakes >= SHAKES) { clinging = false; whacks++; say(Run.SHOOK, x, 0); }
        }
        if (to == lane) return;
        lane = to;
        say(Run.LANE, x, 0);
    }
    void fire() {
        if (launchedAt >= 0 || time - firedAt < FIRE_AGAIN) return;
        firedAt = time;
        Shot s = new Shot(); s.lane = x; s.z = s.from = dist + 1.5f;
        shots.add(s);
        say(Run.FIRED, x, 0);
    }

    /** One tick. Returns how much energy changed, not counting the normal drain. */
    float step(float dt) {
        float energy = 0;
        time += dt;
        dist += speed * dt;
        x += Math.max(-dt / LANE_TIME, Math.min(dt / LANE_TIME, lane - x));
        if (launchedAt >= 0) {
            y += 13 * dt;
            if (time - launchedAt > LAUNCH_TIME) done = true;
            return 0;
        }
        if (y > 0 || vy > 0) {
            vy -= 21 * dt; y += vy * dt;
            if (y <= 0) { y = vy = 0; say(Run.LANDED, x, 0); }
        }
        if (clinging) energy -= CLING_DRAIN * dt;
        for (Shot s : shots) {
            if (s.gone) continue;
            float was = s.z;
            s.z += (speed + 48) * dt;
            if (s.z - s.from > 60) s.gone = true;
            for (Thing t : things) {
                if (t.z > s.z + 2) continue;
                if (t.gone || t.hitAt >= 0 || t.z < was - 1.5f || Math.abs(t.lane - s.lane) > .5f || t.kind > ORDERLY || t.kind == HOLE) continue;
                s.gone = true;
                if (t.kind == CAR) { say(Run.CLANGED, t.lane, t.z - dist); break; }
                t.hitAt = time;
                if (t.kind == ORDERLY) { whacks++; energy += 10; } else energy += 3;
                say(t.kind == ORDERLY ? Run.WHACKED : Run.SPLAT, t.lane, t.z - dist);
                break;
            }
        }
        shots.removeIf(s -> s.gone);
        for (Thing t : things) {
            float dz = t.z - dist;
            if (dz > 4) continue;
            if (dz < -6) { t.gone = true; continue; }
            if (t.hitAt >= 0 || t.passed) continue;
            boolean over = Math.abs(t.lane - x) < .6f;
            if (t.kind == SWEET) {
                if (Math.abs(dz) < 1.4f && Math.abs(t.lane - x) < .7f && Math.abs(t.y - y) < 1.3f) {
                    t.passed = t.gone = true; sweets++; energy += Run.CANDY * .7f; say(Run.ATE, t.lane, 0);
                }
            } else if (Math.abs(dz) < (t.kind == CAR ? 1.5f : .8f) && over) {
                if (t.kind == RAMP) {
                    if (y > .5f) continue;
                    t.passed = true;
                    if (t.z >= length - 1) { launchedAt = time; clinging = false; say(Run.LAUNCHED, x, 0); return energy; }
                    vy = 10; y = .01f; say(Run.RAMPED, x, 0);
                } else if (y < (t.kind == CAR ? 1.1f : .6f)) {
                    if (t.kind == ORDERLY) {
                        t.passed = t.gone = true;
                        if (!clinging) { clinging = true; shakes = 0; lastDir = 0; say(Run.LATCHED, x, 0); }
                    } else if (time > safeUntil) {
                        t.passed = true;
                        safeUntil = time + SAFE;
                        energy -= t.kind == TRASH ? TRASH_HIT : CRASH;
                        if (t.kind == TRASH) t.hitAt = time;
                        say(Run.CRASHED, t.lane, 0);
                    }
                }
            }
        }
        things.removeIf(t -> t.gone);
        return energy;
    }
}
