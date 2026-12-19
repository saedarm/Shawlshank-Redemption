package com.saedarm.shawlshank;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/** Every character and prop, drawn with thick-outlined shapes. Call at() to place one, then draw it. */
final class Art {
    static final Color INK = Color.valueOf("17122B"), NIGHT = Color.valueOf("2B2350"), DUSK = Color.valueOf("F08A6B"),
        CREAM = Color.valueOf("FFF6E0"), LIP = Color.valueOf("F4E3C3"), YELLOW = Color.valueOf("FFD76A"), UNLIT = Color.valueOf("3A2E5C"),
        SKIN = Color.valueOf("F2C19B"), PINK = Color.valueOf("FF6F9F"), SCRUBS = Color.valueOf("7FD3E6"), STEEL = Color.valueOf("B9C2D0"),
        RED = Color.valueOf("E5484D"), GREEN = Color.valueOf("5BE38D"), TEAL = Color.valueOf("2FB5A0"), PURPLE = Color.valueOf("8E5BD0"),
        SOCK = Color.valueOf("D9B48F"), PURSE = Color.valueOf("C9562F"), ROAD = Color.valueOf("4B4560"), ORANGE = Color.valueOf("FF9A3D");
    static final Color[] SWEETS = {Color.valueOf("FF4F79"), Color.valueOf("FFD23F"), GREEN, ORANGE};
    static final Color[] WALLS = {Color.valueOf("B5506A"), Color.valueOf("3F7CAC"), Color.valueOf("C27C3E"), Color.valueOf("5A8F5C")};
    private static final Color[] HAIR = {Color.valueOf("E9E4F0"), Color.valueOf("BFD9FF"), Color.valueOf("FF7FB0")};
    private static final Color[] DRESS = {PURPLE, Color.valueOf("F2A33C"), Color.valueOf("2B2B45")};
    private static final Color[] SHAWL = {TEAL, Color.valueOf("E5576B"), YELLOW};

    final ShapeRenderer s;
    private float ox, oy, cos = 1, sin, sx = 1, sy = 1, k = 1;

    Art(ShapeRenderer s) { this.s = s; }

    /** Feet at x, y. Turns about the middle of a person. */
    Art at(float x, float y, float size, float degrees) {
        ox = x; oy = y; k = size; cos = MathUtils.cosDeg(degrees); sin = MathUtils.sinDeg(degrees); sx = sy = 1; return this;
    }
    Art stretch(float x, float y) { sx = x; sy = y; return this; }
    float wx(float x, float y) { return ox + k * (x * cos * sx - (y - .8f) * sin * sy); }
    float wy(float x, float y) { return oy + k * (.8f * sy + x * sin * sx + (y - .8f) * cos * sy); }

    static void blend() { Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); }

    void limb(float x1, float y1, float x2, float y2, float t, Color c) {
        float a = wx(x1, y1), b = wy(x1, y1), d = wx(x2, y2), e = wy(x2, y2);
        for (int pass = 0; pass < 2; pass++) {
            float r = k * (t + (pass == 0 ? .07f : 0));
            s.setColor(pass == 0 ? INK : c);
            s.rectLine(a, b, d, e, r * 2); s.circle(a, b, r, 14); s.circle(d, e, r, 14);
        }
    }
    void ball(float x, float y, float r, Color c) {
        s.setColor(INK); s.circle(wx(x, y), wy(x, y), k * (r + .07f), 26);
        s.setColor(c); s.circle(wx(x, y), wy(x, y), k * r, 26);
    }
    void dot(float x, float y, float r, Color c) { s.setColor(c); s.circle(wx(x, y), wy(x, y), k * r, 12); }
    void stroke(float x1, float y1, float x2, float y2, float t, Color c) { s.setColor(c); s.rectLine(wx(x1, y1), wy(x1, y1), wx(x2, y2), wy(x2, y2), k * t); }
    void quad(Color c, float... p) {
        s.setColor(INK);
        for (int i = 0; i < 8; i += 2) {
            int j = (i + 2) % 8;
            s.rectLine(wx(p[i], p[i + 1]), wy(p[i], p[i + 1]), wx(p[j], p[j + 1]), wy(p[j], p[j + 1]), .14f * k);
            s.circle(wx(p[i], p[i + 1]), wy(p[i], p[i + 1]), .07f * k, 10);
        }
        fill(c, p);
    }
    void fill(Color c, float... p) {
        s.setColor(c);
        s.triangle(wx(p[0], p[1]), wy(p[0], p[1]), wx(p[2], p[3]), wy(p[2], p[3]), wx(p[4], p[5]), wy(p[4], p[5]));
        s.triangle(wx(p[0], p[1]), wy(p[0], p[1]), wx(p[4], p[5]), wy(p[4], p[5]), wx(p[6], p[7]), wy(p[6], p[7]));
    }
    void box(Color c, float x, float y, float w, float h) { quad(c, x, y + h, x + w, y + h, x + w, y, x, y); }

    // ---- grandmas ----
    static final int RUN = 0, AIR = 1, TUMBLE = 2, DASH = 3, HANG = 4;
    static final class Pose { int kind = RUN; float legs, time, vy, squash, lean, swing = -1, size = 1; boolean still; }

    void grandma(Grandma who, float x, float y, Pose p) {
        int w = who.ordinal();
        boolean running = p.kind == RUN;
        float lean = p.lean + (p.kind == DASH ? -18 : p.kind == TUMBLE ? 60 : p.kind == HANG ? 16 : running ? (p.still ? 0 : -8) : MathUtils.clamp(p.vy * 1.1f, -14, 10));
        boolean hip = who == Grandma.ROXIE && p.swing >= 0;
        if (hip) lean += 14;
        at(x + (hip ? MathUtils.sin(Math.min(1, p.swing) * MathUtils.PI) * .6f * p.size : 0), y + (running ? Math.abs(MathUtils.sin(p.legs)) * .08f * p.size : 0), p.size, lean);
        stretch(1 + p.squash * .16f, 1 - p.squash * .16f);
        float swing = running && !p.still ? MathUtils.sin(p.legs) : 0, up1, up2, f1, f2;
        if (running) {
            f1 = p.still ? .14f : swing * .5f; f2 = -f1;
            up1 = p.still ? 0 : Math.max(0, MathUtils.cos(p.legs)) * .3f; up2 = p.still ? 0 : Math.max(0, -MathUtils.cos(p.legs)) * .3f;
        } else { f1 = .45f; f2 = -.4f; up1 = p.vy > 0 ? .35f : .12f; up2 = p.vy > 0 ? .2f : .35f; }
        float flap = MathUtils.sin(p.time * (p.still ? 3 : 16)) * .12f;
        Color shoe = who == Grandma.ROXIE ? CREAM : PINK;

        leg(who, f2, up2, shoe);
        limb(.15f, 1.2f, p.kind == HANG ? .2f : .45f - swing * .35f, p.kind == HANG ? 2.35f : .95f, .08f, SKIN);
        quad(SHAWL[w], -.1f, 1.42f, -.75f, 1.25f + flap, -.95f, .95f + flap * 1.6f, -.15f, 1.05f);
        leg(who, f1, up1, shoe);
        quad(DRESS[w], -.2f, 1.4f, .22f, 1.4f, .36f, .58f, -.38f, .58f);
        if (who == Grandma.MABEL) for (int i = 0; i < 3; i++) dot(-.16f + i * .16f, .8f + (i % 2) * .22f, .045f, CREAM);
        if (who == Grandma.ROXIE) { stroke(-.34f, .66f, .34f, .66f, .08f, PINK); }
        quad(SHAWL[w], -.24f, 1.44f, .27f, 1.42f, .3f, 1.15f, -.28f, 1.02f);

        float hx = -.15f + swing * .4f, hy = running ? .92f : 1.25f;
        if (p.kind == HANG) { hx = .05f; hy = 2.4f; }
        boolean hitting = p.swing >= 0 && who != Grandma.ROXIE;
        float a = 130 - 190 * Math.min(1, Math.max(0, p.swing) * 1.5f);
        if (hitting) { hx = MathUtils.cosDeg(a) * .65f; hy = 1.25f + MathUtils.sinDeg(a) * .65f; }
        if (who == Grandma.DOLORES) {
            float px = hitting ? MathUtils.cosDeg(a) * 1.5f : hx - .12f, py = hitting ? 1.25f + MathUtils.sinDeg(a) * 1.5f : hy - .38f;
            if (hitting) limb(hx, hy, px, py, .03f, PURSE);
            ball(px, py, hitting ? .3f : .21f, PURSE);
            dot(px, py + .08f, .05f, YELLOW);
        } else if (who == Grandma.MABEL) walker(hx, hy, hitting ? a + 90 : 12, hitting ? 1.15f : .72f);
        limb(0, 1.25f, hx, hy, .08f, SKIN);
        head(who);
    }
    private void leg(Grandma who, float f, float up, Color shoe) {
        limb(0, .7f, f, .1f + up, .09f, who == Grandma.ROXIE ? CREAM : SOCK);
        limb(f, .1f + up, f + .16f, .09f + up, .09f, shoe);
        if (who == Grandma.ROXIE) { dot(f - .04f, up - .02f, .07f, PINK); dot(f + .2f, up - .02f, .07f, PINK); }
    }
    private void walker(float x, float y, float turn, float len) {
        float c = MathUtils.cosDeg(turn), n = MathUtils.sinDeg(turn);
        float x1 = x + n * len, y1 = y - c * len, w = .34f;
        limb(x, y, x1, y1, .035f, STEEL); limb(x + c * w, y + n * w, x1 + c * (w + .1f), y1 + n * (w + .1f), .035f, STEEL);
        limb(x, y, x + c * w, y + n * w, .035f, STEEL);
        limb((x + x1) / 2, (y + y1) / 2, (x + x1) / 2 + c * (w + .05f), (y + y1) / 2 + n * (w + .05f), .035f, STEEL);
        ball(x1, y1, .07f, GREEN); ball(x1 + c * (w + .1f), y1 + n * (w + .1f), .07f, GREEN); // tennis balls
    }
    private void head(Grandma who) {
        Color hair = HAIR[who.ordinal()];
        if (who == Grandma.DOLORES) { ball(-.3f, 2.03f, .17f, hair); ball(-.03f, 1.78f, .36f, hair); }
        else if (who == Grandma.MABEL) for (int i = 0; i < 6; i++) ball(-.05f + .33f * MathUtils.cosDeg(20 + i * 38), 1.76f + .3f * MathUtils.sinDeg(20 + i * 38), .16f, hair);
        else { ball(-.36f, 1.62f, .15f, hair); ball(-.03f, 1.8f, .37f, RED); stroke(-.2f, 2.08f, .14f, 2.1f, .09f, CREAM); }
        ball(.1f, 1.7f, .28f, SKIN);
        if (who == Grandma.MABEL) { dot(.02f, 1.6f, .07f, PINK); dot(.3f, 1.6f, .06f, PINK); }
        ball(.22f, 1.74f, .11f, Color.WHITE); ball(.02f, 1.74f, .11f, Color.WHITE);
        dot(.25f, 1.74f, .04f, INK); dot(.05f, 1.74f, .04f, INK);
        stroke(.06f, 1.54f, .26f, who == Grandma.ROXIE ? 1.5f : 1.57f, .05f, INK);
    }

    /** From behind, on the mobility scooter. clinger: an orderly hanging off the side. */
    void scooter(Grandma who, float x, float y, float size, float tilt, float time, boolean clinger) {
        int w = who.ordinal();
        at(x, y, size, tilt);
        float bob = MathUtils.sin(time * 22) * .015f;
        for (int i = -1; i <= 1; i += 2) { box(INK, i * .46f - .12f, 0, .24f, .42f); }
        box(RED, -.5f, .3f + bob, 1f, .42f);
        box(CREAM, -.18f, .4f + bob, .36f, .18f);
        dot(-.4f, .55f + bob, .07f, YELLOW); dot(.4f, .55f + bob, .07f, YELLOW);
        limb(-.62f, 1.28f + bob, .62f, 1.28f + bob, .05f, STEEL);
        limb(-.3f, 1.4f + bob, -.58f, 1.28f + bob, .08f, SKIN); limb(.3f, 1.4f + bob, .58f, 1.28f + bob, .08f, SKIN);
        box(UNLIT, -.36f, .72f + bob, .72f, .5f);
        quad(DRESS[w], -.28f, 1.6f + bob, .28f, 1.6f + bob, .38f, .9f + bob, -.38f, .9f + bob);
        float flap = MathUtils.sin(time * 15) * .08f;
        quad(SHAWL[w], -.36f, 1.62f + bob, .36f, 1.62f + bob, .16f + flap, .98f + bob, -.16f + flap, .98f + bob);
        Color hair = HAIR[w];
        if (who == Grandma.ROXIE) { ball(0, 1.95f + bob, .36f, RED); stroke(-.3f, 2f + bob, .3f, 2f + bob, .09f, CREAM); }
        else { ball(0, 1.95f + bob, .36f, hair); if (who == Grandma.DOLORES) ball(0, 2.36f + bob, .17f, hair); else for (int i = 0; i < 5; i++) ball(.3f * MathUtils.cosDeg(i * 45), 2.02f + .26f * MathUtils.sinDeg(i * 45) + bob, .14f, hair); }
        if (clinger) {
            float wag = MathUtils.sin(time * 18) * .12f;
            limb(.85f + wag, .75f, 1.25f + wag * 2, .25f, .1f, SCRUBS); limb(.8f + wag, .75f, .95f + wag * 2, .15f, .1f, SCRUBS);
            quad(SCRUBS, .5f, 1.35f, 1f, 1.3f, 1.05f + wag, .65f, .6f + wag, .65f);
            limb(.6f, 1.25f, .2f, 1.35f, .08f, SKIN);
            ball(.78f, 1.6f, .27f, SKIN); box(Color.WHITE, .55f, 1.78f, .46f, .16f);
        }
    }

    // ---- the home's staff ----
    void orderly(float step, boolean armsUp) {
        limb(.1f, .75f, .1f + step, .1f, .1f, SCRUBS); limb(-.1f, .75f, -.1f - step, .1f, .1f, SCRUBS);
        quad(SCRUBS, -.3f, 1.4f, .3f, 1.4f, .3f, .65f, -.3f, .65f);
        limb(.15f, 1.3f, -.55f, armsUp ? 1.7f : 1.25f, .09f, SKIN);
        limb(-.15f, 1.3f, -.6f, armsUp ? 1.5f : .95f, .09f, SKIN);
        ball(0, 1.75f, .3f, SKIN);
        box(Color.WHITE, -.3f, 1.9f, .6f, .22f);
        cross(0, 2.01f, .09f);
        dot(-.18f, 1.76f, .045f, INK); dot(-.02f, 1.76f, .045f, INK);
        stroke(-.2f, 1.6f, -.04f, 1.6f, .04f, INK);
    }
    void cross(float x, float y, float r) { stroke(x, y - r, x, y + r, r * .66f, RED); stroke(x - r, y, x + r, y, r * .66f, RED); }
    /** Facing you, for the street. */
    void orderlyFront(float time, int style) {
        float wave = MathUtils.sin(time * 9 + style) * .15f;
        limb(.14f, .75f, .18f, .1f, .1f, SCRUBS); limb(-.14f, .75f, -.18f, .1f, .1f, SCRUBS);
        quad(SCRUBS, -.32f, 1.4f, .32f, 1.4f, .3f, .65f, -.3f, .65f);
        limb(.26f, 1.3f, .7f, 1.7f + wave, .09f, SKIN); limb(-.26f, 1.3f, -.7f, 1.7f - wave, .09f, SKIN);
        ball(0, 1.75f, .3f, SKIN); box(Color.WHITE, -.3f, 1.9f, .6f, .22f); cross(0, 2.01f, .09f);
        dot(-.1f, 1.76f, .045f, INK); dot(.1f, 1.76f, .045f, INK);
    }
    void cart() {
        ball(-.5f, .14f, .12f, UNLIT); ball(.5f, .14f, .12f, UNLIT);
        box(STEEL, -.7f, .3f, 1.4f, .52f);
        box(LIP, -.8f, .82f, 1.6f, .13f);
        ball(-.36f, 1.02f, .2f, SWEETS[2]); ball(.36f, 1.02f, .2f, SWEETS[3]);
    }
    void candy(float x, float y, float size, int style) {
        Color col = SWEETS[style % SWEETS.length];
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? .07f : 0, a = (.42f + o) * size, b = (.2f + o) * size;
            s.setColor(pass == 0 ? INK : col);
            s.triangle(x, y, x - a, y + b, x - a, y - b); s.triangle(x, y, x + a, y + b, x + a, y - b);
            s.circle(x, y, b, 16);
        }
        s.setColor(Color.WHITE); s.circle(x - .06f * size, y + .07f * size, .05f * size, 8);
    }
    void helicopter(float spin) {
        limb(-.8f, .9f, -2.6f, 1.2f, .13f, LIP); quad(RED, -2.75f, 1.7f, -2.4f, 1.6f, -2.45f, 1f, -2.8f, 1f);
        limb(-.7f, -.1f, .8f, -.1f, .05f, STEEL); limb(-.4f, .2f, -.4f, -.1f, .04f, STEEL); limb(.5f, .2f, .5f, -.1f, .04f, STEEL);
        ball(-.25f, .75f, .62f, LIP); ball(.35f, .75f, .62f, LIP);
        fill(LIP, -.3f, 1.3f, .4f, 1.3f, .4f, .2f, -.3f, .2f);
        ball(.6f, .85f, .33f, SCRUBS);
        cross(-.3f, .75f, .28f);
        limb(0, 1.4f, 0, 1.65f, .05f, STEEL);
        float blade = 2.2f * Math.abs(MathUtils.cos(spin)) + .3f;
        stroke(-blade, 1.7f, blade, 1.7f, .13f, INK);
    }
    void net(float x, float y, float size) {
        s.setColor(LIP);
        for (int i = 0; i < 6; i++) {
            float t = i / 5f * 2 - 1, wide = .95f * size;
            s.rectLine(x + t * wide, y + (.1f + Math.abs(t) * .3f) * size, x + t * .15f * size, y + 2.6f * size, .05f * size);
            float at = y + (.25f + i * .4f) * size, half = wide * (1 - i * .15f);
            s.rectLine(x - half, at, x + half, at, .05f * size);
        }
    }

    /** The Activities Director on her party cart. wind: -1, or what she's about to throw. */
    void director(float time, int wind, boolean hurt, boolean beaten) {
        float bob = MathUtils.sin(time * 14) * .03f;
        ball(-.9f, .22f, .22f, UNLIT); ball(1f, .22f, .22f, UNLIT);
        quad(PINK, -1.35f, 1f + bob, 1.45f, 1f + bob, 1.35f, .4f + bob, -1.2f, .4f + bob);
        for (int i = 0; i < 5; i++) dot(-1f + i * .52f, .7f + bob, .09f, i % 2 == 0 ? YELLOW : CREAM);
        limb(1.2f, 1f, 1.2f, 2.9f, .04f, STEEL);
        for (int i = 0; i < 3; i++) ball(.95f + i * .28f, 3.1f + (i % 2) * .28f + bob * 2, .24f, SWEETS[i]);
        float y = 1 + bob;
        limb(-.1f, y + .5f, -.15f, y, .09f, SKIN); limb(.15f, y + .5f, .2f, y, .09f, SKIN);
        quad(hurt ? Color.WHITE : YELLOW, -.34f, y + 1.35f, .34f, y + 1.35f, .46f, y + .45f, -.46f, y + .45f);
        dot(-.14f, y + .95f, .07f, RED); dot(.14f, y + .75f, .07f, TEAL); dot(.05f, y + 1.15f, .07f, PURPLE);
        boolean cake = wind == Boss.CAKE, ball = wind == Boss.BINGO;
        float hx = cake ? -.45f : ball ? -.75f : -.6f, hy = y + (cake ? 2.35f : ball ? .55f : 1.1f);
        limb(.2f, y + 1.2f, .65f, y + (beaten ? 1.9f : .9f), .09f, SKIN);
        if (!beaten) box(LIP, .5f, y + .75f, .4f, .5f);
        ball(0, y + 1.75f, .36f, SKIN);
        ball(-.02f, y + 2.12f, .3f, ORANGE); ball(.28f, y + 1.95f, .2f, ORANGE); ball(-.27f, y + 2f, .17f, ORANGE);
        dot(-.2f, y + 1.8f, .05f, INK); dot(.02f, y + 1.8f, .05f, INK);
        stroke(-.3f, y + 1.95f, -.14f, y + 1.89f, .05f, INK); stroke(-.04f, y + 1.89f, .12f, y + 1.95f, .05f, INK);
        if (beaten || hurt) ball(-.1f, y + 1.58f, .07f, INK); else stroke(-.22f, y + 1.58f, .04f, y + 1.62f, .06f, RED);
        dot(-.12f, y + 1.3f, .07f, STEEL);
        limb(-.2f, y + 1.2f, beaten ? -.6f : hx, beaten ? y + 1.95f : hy, .09f, SKIN);
        if (cake) cake(hx, hy + .2f);
        if (ball) ball(hx, hy, .32f, SCRUBS);
    }
    void cake(float x, float y) {
        box(CREAM, x - .34f, y - .1f, .68f, .34f); stroke(x - .34f, y + .04f, x + .34f, y + .04f, .08f, PINK);
        dot(x, y + .34f, .08f, RED);
    }

    // ---- street things, standing at 0,0 ----
    void car(int style) {
        Color c = WALLS[style % WALLS.length];
        box(INK, -1.02f, 0, .34f, .4f); box(INK, .68f, 0, .34f, .4f);
        quad(c, -.86f, 1.62f, .86f, 1.62f, 1.1f, .95f, -1.1f, .95f);
        quad(UNLIT, -.7f, 1.52f, .7f, 1.52f, .86f, 1.02f, -.86f, 1.02f);
        box(c, -1.12f, .26f, 2.24f, .72f);
        box(RED, -1.02f, .62f, .34f, .2f); box(RED, .68f, .62f, .34f, .2f);
        box(CREAM, -.3f, .42f, .6f, .22f);
        box(STEEL, -1.1f, .18f, 2.2f, .12f);
    }
    void trash() {
        quad(STEEL, -.42f, 1f, .42f, 1f, .34f, 0, -.34f, 0);
        for (int i = -1; i <= 1; i++) stroke(i * .2f, .1f, i * .23f, .9f, .05f, UNLIT);
        box(STEEL, -.5f, 1f, 1f, .13f); limb(-.12f, 1.22f, .12f, 1.22f, .03f, STEEL);
        ball(.2f, 1.2f, .12f, GREEN);
    }
}
