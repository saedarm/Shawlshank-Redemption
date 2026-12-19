package com.saedarm.shawlshank;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.MathUtils;

import static com.saedarm.shawlshank.Art.*;

/** Draws the scooter street in simple perspective. The screen is 540 units tall. */
final class StreetView {
    private static final float H = 540, HORIZON = 345, CAM_UP = 3.4f, CAM_BACK = 6.2f, F = 560, LANE = 3.1f;
    private final ShapeRenderer s;
    private final Art art;
    private float w, camX;

    StreetView(ShapeRenderer s, Art art) { this.s = s; this.art = art; }

    private float scale(float z) { return F / (z + CAM_BACK); }
    private float px(float x, float z) { return w / 2 + (x - camX) * scale(z); }
    private float py(float y, float z) { return HORIZON - (CAM_UP - y) * scale(z); }
    private static float lane(float l) { return (l - 1) * LANE; }
    float herX(Street t) { return px(lane(t.x), 0); }
    float herY(Street t) { return py(t.y, 0); }
    float laneX(Street t, float l, float z) { return px(lane(l), Math.max(-3, z)); }
    float placeY(float y, float z) { return py(y, Math.max(-3, z)); }

    private void ground(Color c, float x1, float x2, float z1, float z2) {
        z1 = Math.max(z1, -4.4f);
        if (z2 <= z1) return;
        s.setColor(c);
        float a = px(x1, z1), b = px(x2, z1), d = px(x2, z2), e = px(x1, z2), y1 = py(0, z1), y2 = py(0, z2);
        s.triangle(a, y1, b, y1, d, y2); s.triangle(a, y1, d, y2, e, y2);
    }

    void draw(Run run, float alpha, float w, float shake) {
        Street t = run.street;
        this.w = w;
        camX = lane(t.x) * .45f;
        float dist = t.dist - t.speed * Run.DT * (1 - alpha);
        s.begin(ShapeType.Filled);
        s.rect(0, HORIZON - 2, w, H - HORIZON + 2, DUSK, DUSK, NIGHT, NIGHT);
        s.setColor(LIP); s.circle(w * .72f, 448, 34, 40);
        s.setColor(Color.valueOf("4A3568"));
        for (int i = 0; i < 40; i++) { float bw = w / 24f, tall = 24 + ((i * 37) % 50); s.rect(i * bw - camX * 4 - bw * 6, HORIZON - 2, bw + 1, tall); }
        s.setColor(Color.valueOf("5C4A6E")); s.rect(0, 0, w, HORIZON);
        float edge = LANE * 1.5f + .5f, far = 110;
        ground(Color.valueOf("8A7F9C"), -edge - 2.6f, edge + 2.6f, -5, far);
        ground(INK, -edge - .25f, edge + .25f, -5, far);
        ground(ROAD, -edge, edge, -5, far);
        for (float z = -(dist % 8) - 8; z < far; z += 8) for (int i = -1; i <= 1; i += 2)
            ground(LIP, i * LANE / 2 - .09f, i * LANE / 2 + .09f, z, z + 3.6f);
        // buildings down both sides, farthest first
        int first = (int) (dist / 12);
        for (int i = first + 9; i >= first - 1; i--) {
            float z = i * 12 - dist;
            for (int side = -1; side <= 1; side += 2) building(side, edge + 2.6f, z, z + 11.4f, i * 2 + (side > 0 ? 1 : 0));
        }
        for (int i = t.things.size() - 1; i >= 0; i--) {
            // things are stored near to far except candy over ramps, which is close enough
            Street.Thing g = t.things.get(i);
            float z = g.z - dist;
            if (z < Street.SEE && z > 0) thing(g, z, t, run);
        }
        for (Street.Shot b : t.shots) {
            float z = b.z - dist, k = scale(z), x = px(lane(b.lane), z), y = py(1f, z);
            float bite = Math.abs(MathUtils.sin(t.time * 30)) * .14f;
            art.at(x, y - .8f * k, k * 1.3f, 0);
            for (int i = -1; i <= 1; i += 2) { art.box(PINK, -.2f, .8f + i * (.07f + bite) - .05f, .4f, .09f); art.fill(Color.WHITE, -.16f, .83f + i * bite, .16f, .83f + i * bite, .16f, .77f + i * bite, -.16f, .77f + i * bite); }
        }
        float x = herX(t), y = herY(t), k = scale(0);
        blend();
        s.setColor(INK.r, INK.g, INK.b, .4f); s.ellipse(x - .8f * k, py(0, 0) - .16f * k, 1.6f * k, .32f * k, 30);
        boolean blink = t.time < t.safeUntil && t.safeUntil > 1.1f && (int) (t.time * 14) % 2 == 0;
        float tilt = (t.x - t.lane) * 14;
        if (run.caught) y += run.caughtFor * run.caughtFor * 140;
        if (!blink) art.scooter(run.who, x, y, k, tilt, t.time, t.clinging);
        for (int i = t.things.size() - 1; i >= 0; i--) { Street.Thing g = t.things.get(i); float z = g.z - dist; if (z <= 0 && z > -3.4f) thing(g, z, t, run); }
        // the helicopter hangs overhead as energy runs low
        float near = run.caught ? 1 : MathUtils.clamp(1 - run.energy / Run.CHOPPER_AT, 0, 1);
        if (near > .02f) {
            float hx = MathUtils.lerp(-160, x, near), hy = 415 + MathUtils.sin(t.time * 2.3f) * 5;
            blend(); s.setColor(1, .95f, .6f, .25f); s.triangle(hx, hy, x - 80, py(0, 0), x + 80, py(0, 0));
            if (run.caught) { s.setColor(INK); s.rectLine(hx, hy, x, y + 2.5f * k, 5); art.net(x, y, k); }
            art.at(hx, hy, 46, -5); art.helicopter(t.time * 40);
        }
        s.end();
    }

    private void building(int side, float x, float z1, float z2, int style) {
        z1 = Math.max(z1, -4.6f);
        if (z2 <= z1) return;
        float tall = 9 + (style * 7 % 5) * 1.6f, a = px(side * x, z1), b = px(side * x, z2);
        Color c = WALLS[Math.abs(style * 5 + style / 3) % WALLS.length];
        float y1 = py(0, z1), y2 = py(0, z2), t1 = py(tall, z1), t2 = py(tall, z2);
        s.setColor(INK); s.triangle(a, y1, b, y2, b, t2 + 2); s.triangle(a, y1, b, t2 + 2, a, t1 + 4);
        s.setColor(c.r * .8f, c.g * .8f, c.b * .85f, 1); s.triangle(a, y1, b, y2, b, t2); s.triangle(a, y1, b, t2, a, t1);
        float step = (z2 - z1) / 3;
        if (z1 > -4) for (int i = 0; i < 3; i++) for (int f = 0; f < 4; f++) {
            float za = z1 + step * (i + .25f), zb = za + step * .5f, lo = 1.5f + f * 2, hi = lo + 1.1f;
            s.setColor((style * 31 + i * 7 + f * 13) % 10 > 5 ? YELLOW : UNLIT);
            float xa = px(side * x, za), xb = px(side * x, zb);
            s.triangle(xa, py(lo, za), xb, py(lo, zb), xb, py(hi, zb)); s.triangle(xa, py(lo, za), xb, py(hi, zb), xa, py(hi, za));
        }
    }

    private void thing(Street.Thing g, float z, Street t, Run run) {
        float x = px(lane(g.lane), z), k = scale(z), y = py(g.y, z), turn = 0;
        if (g.kind == Street.HOLE) {
            s.setColor(LIP); s.ellipse(x - 1.15f * k, y - .42f * k, 2.3f * k, .84f * k, 30);
            s.setColor(INK); s.ellipse(x - 1f * k, y - .34f * k, 2f * k, .68f * k, 30);
            art.at(x + 1.2f * k, y, k, 0); art.quad(ORANGE, -.06f, .9f, .06f, .9f, .26f, .05f, -.26f, .05f);
            return;
        }
        if (g.kind == Street.RAMP) {
            art.at(x, y, k, 0);
            art.quad(YELLOW, -1.05f, .95f, 1.05f, .95f, 1.35f, 0, -1.35f, 0);
            for (int i = 0; i < 2; i++) { float o = .12f + i * .36f; art.stroke(-.5f, o, 0, o + .3f, .12f, INK); art.stroke(.5f, o, 0, o + .3f, .12f, INK); }
            return;
        }
        if (g.kind == Street.SWEET) { art.candy(x, py(g.y + .8f, z) + MathUtils.sin(t.time * 5 + g.z) * .06f * k, k * 1.25f, g.style); return; }
        if (g.hitAt >= 0) {
            float a = t.time - g.hitAt;
            if (a > 1) return;
            x += (g.style % 2 == 0 ? 9 : -9) * a * k; y += (11 * a - 14 * a * a) * k; turn = 600 * a;
        }
        if (g.hitAt < 0) { blend(); s.setColor(INK.r, INK.g, INK.b, .35f); float r = g.kind == Street.CAR ? 1.25f : .6f; s.ellipse(x - r * k, y - .12f * k, 2 * r * k, .26f * k, 24); }
        art.at(x, y, k * (g.kind == Street.CAR ? 1.05f : 1.15f), turn);
        if (g.kind == Street.CAR) art.car(g.style);
        else if (g.kind == Street.TRASH) art.trash();
        else art.orderlyFront(t.time, g.style);
    }
}
