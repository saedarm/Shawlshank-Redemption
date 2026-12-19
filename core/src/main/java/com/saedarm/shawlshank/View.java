package com.saedarm.shawlshank;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.MathUtils;

/** Draws a run with plain shapes. Real art replaces this in step 6. */
final class View {
    private static final Color INK = Color.valueOf("17122B"), SKY_TOP = Color.valueOf("2B2350"), SKY_LOW = Color.valueOf("F08A6B"),
        FAR = Color.valueOf("6B4A7D"), NEAR = Color.valueOf("4A3568"), LIP = Color.valueOf("F4E3C3"), LIT = Color.valueOf("FFD76A"),
        UNLIT = Color.valueOf("3A2E5C"), SKIN = Color.valueOf("F2C19B"), HAIR = Color.valueOf("E9E4F0"), DRESS = Color.valueOf("8E5BD0"),
        SHAWL = Color.valueOf("2FB5A0"), SOCK = Color.valueOf("D9B48F"), SLIPPER = Color.valueOf("FF6F9F"), PURSE = Color.valueOf("C9562F");
    private static final Color[] WALLS = {Color.valueOf("B5506A"), Color.valueOf("3F7CAC"), Color.valueOf("C27C3E"), Color.valueOf("5A8F5C")};
    private static final Color[] ADS = {Color.valueOf("FFE9A8"), Color.valueOf("BFF0E4"), Color.valueOf("FFC7D6")};
    private static final String[] AD_TEXT = {"BINGO TONIGHT", "HARD CANDY", "EARLY BIRD 4 PM", "SOFT FOODS", "ORTHOPEDIC SHOES"};
    private static final String[] HINTS = {"TAP", "HOLD to jump farther", "TAP, then TAP AGAIN in the air", "JUMP, then HOLD to run the billboard",
        "SWIPE RIGHT to swing your purse", "JUMP over the meal cart"};
    private static final Color SCRUBS = Color.valueOf("7FD3E6"), STEEL = Color.valueOf("B9C2D0"), RED = Color.valueOf("E5484D"), CHOPPER = Color.valueOf("F4E3C3");
    private static final Color[] SWEETS = {Color.valueOf("FF4F79"), Color.valueOf("FFD23F"), Color.valueOf("5BE38D"), Color.valueOf("FF9A3D")};

    final OrthographicCamera cam = new OrthographicCamera();
    private final ShapeRenderer s;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final float[] puff = new float[64 * 5]; // x, y, vx, vy, life
    private int nextPuff;
    private float camY, legs, squash, lastX, shake, hurt, chopper, spin;
    private final String[] popText = new String[8];
    private final float[] pops = new float[8 * 3]; // x, y, life
    private int nextPop;

    View(ShapeRenderer s, SpriteBatch batch, BitmapFont font) { this.s = s; this.batch = batch; this.font = font; }

    void reset(Run r) { camY = r.body.y; lastX = r.body.x; squash = shake = hurt = chopper = 0; java.util.Arrays.fill(pops, 0); java.util.Arrays.fill(puff, 0); }

    void event(Run.Event e) {
        switch (e.type) {
            case Run.LANDED: puffs(e, 5, 1.5f); squash = 1; break;
            case Run.VAULTED: puffs(e, 3, 1f); squash = .6f; break;
            case Run.JUMPED: puffs(e, 3, 1f); squash = -.7f; break;
            case Run.DOUBLED: puffs(e, 6, 2f); squash = -.9f; break;
            case Run.HOPPED: puffs(e, 4, 1.5f); squash = -.6f; break;
            case Run.BONKED: puffs(e, 10, 4f); shake = .5f; break;
            case Run.WHACKED: puffs(e, 8, 5f); shake = .35f; pop(WHACKS[MathUtils.random(WHACKS.length - 1)], e); break;
            case Run.CLANGED: puffs(e, 3, 2f); pop("CLANG! JUMP IT!", e); break;
            case Run.BUMPED: puffs(e, 8, 4f); shake = .6f; hurt = 1; pop("OOF!", e); break;
            case Run.STRUCK: puffs(e, 10, 6f); shake = .4f; pop(WHACKS[MathUtils.random(WHACKS.length - 1)], e); break;
            case Run.NETTED: shake = .5f; pop("GOTCHA!", e); break;
        }
    }
    private static final String[] WHACKS = {"WHACK!", "BONK!", "NAP TIME!", "MANNERS!", "THWAP!"};
    private void pop(String t, Run.Event e) {
        popText[nextPop] = t; pops[nextPop * 3] = e.x + 1; pops[nextPop * 3 + 1] = e.y + 1.2f; pops[nextPop * 3 + 2] = 1;
        nextPop = (nextPop + 1) % popText.length;
    }
    private void puffs(Run.Event e, int n, float power) {
        for (int i = 0; i < n; i++) {
            int p = nextPuff; nextPuff = (nextPuff + 5) % puff.length;
            puff[p] = e.x + MathUtils.random(-.3f, .3f); puff[p + 1] = e.y + .1f;
            puff[p + 2] = MathUtils.random(-power, power) + 2; puff[p + 3] = MathUtils.random(.3f, 1f) * power; puff[p + 4] = 1;
        }
    }

    void draw(Run run, float alpha, float dt, float aspect, boolean hints, boolean twoThumbs) {
        Run.Body b = run.body;
        float px = MathUtils.lerp(run.prevX, b.x, alpha), py = MathUtils.lerp(run.prevY, b.y, alpha);

        // Camera: follows the roofs, not every jump. Leans toward the next roof so she never lands blind.
        Run.Roof here = run.roofAt(px), next = run.roofAfter(px);
        float ground = here != null ? here.y : camY, want = next != null ? ground * .55f + next.y * .45f : ground;
        if (py > want + 3.2f) want = py - 3.2f;
        if (py < want - 2 && b.state != Run.BONK) want = py + 2;
        if (!run.over) camY += (want - camY) * (1 - (float) Math.exp(-(py > camY + 3.2f ? 10 : 4.5f) * dt));
        float w = Run.viewWidth(run.speed()), h = w / aspect;
        cam.setToOrtho(false, w, h);
        float left = px - w * Run.PLAYER_AT, low = camY - h * .34f;
        shake = Math.max(0, shake - dt * 2.2f);
        cam.position.set(left + w / 2 + MathUtils.random(-.4f, .4f) * shake, low + h / 2 + MathUtils.random(-.4f, .4f) * shake, 0);
        cam.update();
        s.setProjectionMatrix(cam.combined);

        s.begin(ShapeType.Filled);
        s.rect(left, low, w, h, SKY_LOW, SKY_LOW, SKY_TOP, SKY_TOP);
        s.setColor(LIP); s.circle(left + w * .78f, low + h * .74f, h * .09f, 40);
        skyline(left, low, w, h, .12f, 2.6f, h * .52f, FAR);
        skyline(left, low, w, h, .3f, 3.4f, h * .36f, NEAR);
        for (Run.Board d : run.boards) if (d.x < left + w && d.end() > left) board(d, low);
        for (Run.Roof r : run.roofs) if (r.x < left + w + 1 && r.end() > left - 1) building(r, low, left, w);
        for (Run.Candy c : run.candy) if (c.x < left + w + 1) candy(c, run.time);
        for (Run.Foe f : run.foes) foe(f, run, px);
        helicopter(run, px, py, left, low, w, h, dt);
        s.end();

        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        for (Run.Board d : run.boards) text(AD_TEXT[d.style % AD_TEXT.length], d.x + d.w / 2, d.y + d.h / 2, Math.min(1.5f, d.w / 7f), INK);
        for (Run.Roof r : run.roofs) if (hints && r.hint >= 0) text(r.hint == 4 && twoThumbs ? "TAP THE RIGHT SIDE to swing your purse" : HINTS[r.hint], r.hintX, r.y + 3.9f, .75f, Color.WHITE);
        batch.end();

        s.begin(ShapeType.Filled);
        for (int i = 0; i < puff.length; i += 5) if (puff[i + 4] > 0) {
            puff[i] += puff[i + 2] * dt; puff[i + 1] += puff[i + 3] * dt; puff[i + 4] -= dt * 2.6f;
            s.setColor(LIP); s.circle(puff[i], puff[i + 1], .2f * Math.max(0, puff[i + 4]), 12);
        }
        Moment m = run.moment;
        if (m != null) { moment(m, px, py, left, low, w, h); px += m.herX(); py += m.herY(); }
        float sw = swingAt(run);
        if (sw >= 0) swoosh(px, py, sw, run.reach());
        legs += Math.max(0, px - lastX) * 2.3f; lastX = px;
        squash *= (float) Math.exp(-11 * dt);
        boolean blink = run.time < run.safeUntil && (int) (run.time * 14) % 2 == 0;
        if (!blink) dolores(px, py, b, run);
        if (run.caught) net(px, py);
        if (m != null && m.phase == Moment.DRAW) yarnLeft(m, px, py);
        s.end();
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        hurt = Math.max(0, hurt - dt * 2.5f);
        if (hurt > 0) { s.begin(ShapeType.Filled); s.setColor(RED.r, RED.g, RED.b, hurt * .35f); s.rect(left - 1, low - 1, w + 2, h + 2); s.end(); }
        batch.begin();
        if (m != null) for (Moment.Leaper l : m.hits) if (l.hitAt < 0) text("" + (l.order + 1), px - m.herX() + l.x + 1.2f, py - m.herY() + l.y + 2.1f, .8f, LIT);
        for (int i = 0; i < popText.length; i++) if (pops[i * 3 + 2] > 0) {
            float life = pops[i * 3 + 2] -= dt * 1.4f;
            pops[i * 3 + 1] += dt * 1.5f;
            if (life > 0) text(popText[i], pops[i * 3], pops[i * 3 + 1], 1.1f * Math.min(1, (1 - life) * 8 + .3f), LIT);
        }
        batch.end();
    }

    private void skyline(float left, float low, float w, float h, float drift, float step, float tall, Color c) {
        s.setColor(c);
        float off = left * (1 - drift);
        for (int i = MathUtils.floor((left - off) / step) - 1; off + i * step < left + w; i++)
            s.rect(off + i * step, low, step + .02f, tall * (.55f + .45f * noise(i * 7 + (int) (step * 10))));
    }
    private static float noise(int i) { i = (i << 13) ^ i; return ((i * (i * i * 15731 + 789221) + 1376312589) & 0x7fffffff) / 2147483647f; }

    private void building(Run.Roof r, float low, float left, float w) {
        float bottom = Math.min(low - 1, r.y - 1);
        s.setColor(INK); s.rect(r.x - .12f, bottom, r.w + .24f, r.y - bottom);
        s.setColor(WALLS[r.style % WALLS.length]); s.rect(r.x, bottom, r.w, r.y - bottom - .1f);
        int cols = Math.max(1, (int) (r.w / 1.7f));
        float gap = r.w / cols;
        for (int c = 0; c < cols; c++) {
            float x = r.x + gap * (c + .5f) - .38f;
            if (x > left + w || x + 1 < left) continue;
            for (int f = 0; r.y - 2.3f - f * 1.8f > low - 1; f++) {
                s.setColor(INK); s.rect(x - .07f, r.y - 2.3f - f * 1.8f - .07f, .9f, 1.14f);
                s.setColor(noise(r.style * 31 + c * 7 + f * 13) > .55f ? LIT : UNLIT); s.rect(x, r.y - 2.3f - f * 1.8f, .76f, 1f);
            }
        }
        s.setColor(INK); s.rect(r.x - .25f, r.y - .52f, r.w + .5f, .52f);
        s.setColor(LIP); s.rect(r.x - .15f, r.y - .42f, r.w + .3f, .34f);
    }

    private void board(Run.Board d, float low) {
        s.setColor(INK);
        for (int i = 0; i <= 2; i++) s.rect(d.x + d.w * (.1f + .4f * i) - .12f, low - 1, .24f, d.y - low + 1.2f);
        s.rect(d.x - .15f, d.y - .15f, d.w + .3f, d.h + .3f);
        s.setColor(ADS[d.style % ADS.length]); s.rect(d.x, d.y, d.w, d.h);
        s.setColor(Color.WHITE); s.rect(d.x, d.y, d.w, .16f); s.rect(d.x, d.y + d.h - .16f, d.w, .16f);
    }

    private void text(String t, float x, float y, float size, Color c) {
        font.getData().setScale(size / 64f);
        layout.setText(font, t);
        if (!c.equals(INK)) { font.setColor(INK); font.draw(batch, t, x - layout.width / 2 + .06f, y + layout.height / 2 - .06f); }
        font.setColor(c); font.draw(batch, t, x - layout.width / 2, y + layout.height / 2);
        font.getData().setScale(1);
    }

    private void candy(Run.Candy c, float time) {
        float y = c.y + MathUtils.sin(time * 4 + c.x) * .08f, x = c.x;
        Color col = SWEETS[c.style % SWEETS.length];
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? .07f : 0;
            s.setColor(pass == 0 ? INK : col);
            s.triangle(x, y, x - .42f - o, y + .2f + o, x - .42f - o, y - .2f - o);
            s.triangle(x, y, x + .42f + o, y + .2f + o, x + .42f + o, y - .2f - o);
            s.circle(x, y, .2f + o, 16);
        }
        s.setColor(Color.WHITE); s.circle(x - .06f, y + .07f, .05f, 8);
    }

    private void foe(Run.Foe f, Run run, float herX) {
        float x = f.at(herX), y = f.y, turn = 0;
        if (f.down()) {
            float t = run.time - f.hitAt;
            if (t > 1.6f) return;
            x = f.hitX + t * (run.speed() + 9); y += 13 * t - 19 * t * t; turn = -520 * t;
        }
        ox = x; oy = y; cos = MathUtils.cosDeg(turn); sin = MathUtils.sinDeg(turn); sx = sy = 1;
        if (f.kind == Chunks.CART) {
            for (int i = -1; i <= 1; i += 2) ball(i * .5f, .14f, .12f, UNLIT);
            quad(STEEL, -.7f, .82f, .7f, .82f, .7f, .3f, -.7f, .3f);
            quad(LIP, -.8f, .95f, .8f, .95f, .8f, .82f, -.8f, .82f);
            for (int i = 0; i < 2; i++) ball(-.36f + i * .72f, 1.02f, .2f, i == 0 ? SWEETS[2] : SWEETS[3]); // jello
            return;
        }
        orderly(f.down() ? .4f : MathUtils.sin(run.time * 7 + f.style) * .18f, f.down());
    }
    /** Drawn at ox, oy with the turn already set. */
    private void orderly(float step, boolean armsUp) {
        limb(.1f, .75f, .1f + step, .1f, .1f, SCRUBS); limb(-.1f, .75f, -.1f - step, .1f, .1f, SCRUBS);
        quad(SCRUBS, -.3f, 1.4f, .3f, 1.4f, .3f, .65f, -.3f, .65f);
        limb(.15f, 1.3f, -.55f, armsUp ? 1.7f : 1.25f, .09f, SKIN);
        limb(-.15f, 1.3f, -.6f, armsUp ? 1.5f : .95f, .09f, SKIN);
        ball(0, 1.75f, .3f, SKIN);
        quad(Color.WHITE, -.3f, 2.12f, .3f, 2.12f, .28f, 1.9f, -.28f, 1.9f);
        s.setColor(RED); s.rect(wx(0, 2.01f) - .03f, wy(0, 2.01f) - .09f, .06f, .18f); s.rect(wx(0, 2.01f) - .09f, wy(0, 2.01f) - .03f, .18f, .06f);
        s.setColor(INK); s.circle(wx(-.18f, 1.76f), wy(-.18f, 1.76f), .045f, 8); s.circle(wx(-.02f, 1.76f), wy(-.02f, 1.76f), .045f, 8);
    }

    /** Off screen while she has energy. Closes in as it runs low, and hangs right over her at zero. */
    private void helicopter(Run run, float px, float py, float left, float low, float w, float h, float dt) {
        float want = run.caught ? 1 : MathUtils.clamp(1 - run.energy / Run.CHOPPER_AT, 0, 1);
        chopper += (want - chopper) * (1 - (float) Math.exp(-3 * dt));
        spin += dt * 40;
        if (chopper < .02f) return;
        float x = MathUtils.lerp(left - 4.5f, px + .4f, Math.min(1, chopper * 1.02f)), y = low + h * .77f + MathUtils.sin(run.time * 2.3f) * .15f;
        if (run.caught) y = Math.max(y, py + 4);
        ox = x; oy = y; cos = MathUtils.cosDeg(-5); sin = MathUtils.sinDeg(-5); sx = sy = 1;
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        s.setColor(1, .95f, .6f, .28f);
        float aim = MathUtils.lerp(x + 2.5f, px, chopper);
        s.triangle(x + .3f, y - .5f, aim - 1.5f, py - .2f, aim + 1.5f, py - .2f);
        if (run.caught) { s.setColor(INK); s.rectLine(x, y - .4f, px, py + 2.5f, .1f); }
        limb(-.8f, .9f, -2.6f, 1.2f, .13f, CHOPPER); quad(RED, -2.75f, 1.7f, -2.4f, 1.6f, -2.45f, 1f, -2.8f, 1f);
        limb(-.7f, -.1f, .8f, -.1f, .05f, STEEL); limb(-.4f, .2f, -.4f, -.1f, .04f, STEEL); limb(.5f, .2f, .5f, -.1f, .04f, STEEL);
        ball(-.25f, .75f, .62f, CHOPPER); ball(.35f, .75f, .62f, CHOPPER);
        s.setColor(CHOPPER); s.rect(wx(-.3f, .75f), wy(-.3f, .75f) - .55f, .7f, 1.1f);
        ball(.6f, .85f, .33f, SCRUBS);
        s.setColor(RED); s.rect(wx(-.3f, .75f) - .08f, wy(-.3f, .75f) - .28f, .16f, .56f); s.rect(wx(-.3f, .75f) - .28f, wy(-.3f, .75f) - .08f, .56f, .16f);
        limb(0, 1.4f, 0, 1.65f, .05f, STEEL);
        float blade = 2.2f * Math.abs(MathUtils.cos(spin)) + .3f;
        s.setColor(INK); s.rectLine(wx(-blade, 1.7f), wy(-blade, 1.7f), wx(blade, 1.7f), wy(blade, 1.7f), .13f);
    }
    /** How far through a purse swing she is, 0 to 1, or -1. */
    private static float swingAt(Run run) {
        Moment m = run.moment;
        if (m == null) return run.swinging() ? (run.time - run.swungAt) / Run.SWING : -1;
        if (m.phase != Moment.HIT || m.struck == 0) return -1;
        float t = (m.time - m.hits.get(m.struck - 1).hitAt) / .15f;
        return t < 1 ? t : -1;
    }

    private void moment(Moment m, float px, float py, float left, float low, float w, float h) {
        float fade = m.phase == Moment.INTRO ? Math.min(1, m.time / .3f) : m.phase == Moment.OUT ? Math.max(0, 1 - (m.time - m.at) / Moment.OUT_TIME) : 1;
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        s.setColor(SKY_TOP.r * .6f, SKY_TOP.g * .6f, SKY_TOP.b, .72f * fade); s.rect(left - 1, low - 1, w + 2, h + 2);
        // rings spreading from her, so it's clear where she is
        if (m.phase == Moment.DRAW) for (int i = 0; i < 2; i++) {
            float r = (m.time * .7f + i * .5f) % 1;
            s.setColor(1, 1, 1, .12f * (1 - r)); s.circle(px, py + 1, 1 + r * 2.2f, 40);
        }
        // the yarn: an ink edge, then the wool
        for (int pass = 0; pass < 2; pass++) {
            s.setColor(pass == 0 ? INK : SLIPPER);
            float t = pass == 0 ? .34f : .2f;
            for (int i = 0; i < m.line.size(); i++) {
                float[] a = m.line.get(i);
                s.circle(px + a[0], py + a[1], t / 2, 10);
                if (i > 0) { float[] b = m.line.get(i - 1); s.rectLine(px + b[0], py + b[1], px + a[0], py + a[1], t); }
            }
        }
        for (Moment.Leaper l : m.leapers) {
            float in = m.phase == Moment.INTRO ? Math.min(1, m.time / (Moment.INTRO_TIME * .8f)) : 1, x, y, turn;
            in = 1 - (1 - in) * (1 - in);
            x = px + l.fromX + (l.x - l.fromX) * in;
            y = py + l.fromY + (l.y - l.fromY) * in + MathUtils.sin(m.time * 2 + l.style) * .08f;
            turn = (l.x > 0 ? 12 : -12) + MathUtils.sin(l.style) * 8;
            if (l.hitAt >= 0) {
                float t = m.time - l.hitAt;
                x += t * 14; y += 13 * t - 19 * t * t; turn -= 620 * t;
                if (t > 1.5f) continue;
            } else if (m.phase == Moment.OUT) { float t = m.time - m.at; y -= 30 * t * t; turn += 200 * t; } // missed ones drop
            else if (l.order >= 0) {
                s.setColor(LIT);
                for (int a = 0; a < 360; a += 12) s.rectLine(x + 1.3f * MathUtils.cosDeg(a), y + 1 + 1.3f * MathUtils.sinDeg(a),
                    x + 1.3f * MathUtils.cosDeg(a + 13), y + 1 + 1.3f * MathUtils.sinDeg(a + 13), .13f);
            }
            ox = x; oy = y; cos = MathUtils.cosDeg(turn); sin = MathUtils.sinDeg(turn); sx = l.x < 0 ? -1 : 1; sy = 1;
            orderly(.38f, true);
        }
        sx = 1;
    }
    /** The yarn ball by her shrinks as you draw. */
    private void yarnLeft(Moment m, float px, float py) {
        float r = .18f + .42f * m.yarnLeft / m.yarn, x = px - 1.2f, y = py + .6f;
        s.setColor(INK); s.circle(x, y, r + .07f, 24);
        s.setColor(SLIPPER); s.circle(x, y, r, 24);
        s.setColor(LIP); for (int i = -1; i <= 1; i++) s.rectLine(x - r * .8f, y + i * r * .4f - r * .2f, x + r * .8f, y + i * r * .4f + r * .2f, .04f);
    }
    private void net(float x, float y) {
        s.setColor(LIP);
        for (int i = 0; i < 6; i++) {
            float t = i / 5f * 2 - 1, wide = .95f;
            s.rectLine(x + t * wide, y + .1f + Math.abs(t) * .3f, x + t * .15f, y + 2.5f, .05f);
            float at = y + .1f + i * .4f, half = wide * (1 - i * .15f);
            s.rectLine(x - half, at + .15f, x + half, at + .15f, .05f);
        }
    }
    private void swoosh(float x, float y, float t, float reach) {
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        float end = 130 - 190 * Math.min(1, t * 1.5f), start = Math.min(130, end + 95);
        for (float a = end; a < start; a += 8) {
            float b = a + 8, r = reach, in = reach * .55f, fade = 1 - (a - end) / 95;
            s.setColor(1, .84f, .42f, .75f * fade * (1 - t * .6f));
            float cx = x + .2f, cy = y + 1.1f;
            float ax = MathUtils.cosDeg(a), ay = MathUtils.sinDeg(a), bx = MathUtils.cosDeg(b), by = MathUtils.sinDeg(b);
            s.triangle(cx + ax * in, cy + ay * in, cx + ax * r, cy + ay * r, cx + bx * r, cy + by * r);
            s.triangle(cx + ax * in, cy + ay * in, cx + bx * r, cy + by * r, cx + bx * in, cy + by * in);
        }
    }

    // ---- Dolores ----
    private float ox, oy, cos, sin, sx, sy;
    private float wx(float x, float y) { return ox + (x * cos * sx - (y - .8f) * sin * sy); }
    private float wy(float x, float y) { return oy + .8f * sy + (x * sin * sx + (y - .8f) * cos * sy); }
    private void limb(float x1, float y1, float x2, float y2, float t, Color c) {
        for (int pass = 0; pass < 2; pass++) {
            float r = t + (pass == 0 ? .07f : 0);
            s.setColor(pass == 0 ? INK : c);
            float a = wx(x1, y1), b = wy(x1, y1), d = wx(x2, y2), e = wy(x2, y2);
            s.rectLine(a, b, d, e, r * 2); s.circle(a, b, r, 14); s.circle(d, e, r, 14);
        }
    }
    private void ball(float x, float y, float r, Color c) {
        s.setColor(INK); s.circle(wx(x, y), wy(x, y), r + .07f, 24);
        s.setColor(c); s.circle(wx(x, y), wy(x, y), r, 24);
    }
    private void quad(Color c, float... p) {
        s.setColor(INK);
        for (int i = 0; i < 8; i += 2) {
            int j = (i + 2) % 8;
            s.rectLine(wx(p[i], p[i + 1]), wy(p[i], p[i + 1]), wx(p[j], p[j + 1]), wy(p[j], p[j + 1]), .14f);
            s.circle(wx(p[i], p[i + 1]), wy(p[i], p[i + 1]), .07f, 10);
        }
        s.setColor(c);
        s.triangle(wx(p[0], p[1]), wy(p[0], p[1]), wx(p[2], p[3]), wy(p[2], p[3]), wx(p[4], p[5]), wy(p[4], p[5]));
        s.triangle(wx(p[0], p[1]), wy(p[0], p[1]), wx(p[4], p[5]), wy(p[4], p[5]), wx(p[6], p[7]), wy(p[6], p[7]));
    }

    private void dolores(float x, float y, Run.Body b, Run run) {
        float time = run.time;
        boolean dashing = run.moment != null && run.moment.phase >= Moment.HIT;
        boolean running = !dashing && (b.state == Run.GROUND || b.state == Run.BOARD);
        float lean = dashing ? -18 : b.state == Run.BONK ? 60 : b.state == Run.BOARD ? 14 : running ? -8 : MathUtils.clamp(b.vy * 1.1f, -14, 10);
        ox = x; oy = y + (running ? Math.abs(MathUtils.sin(legs)) * .08f : 0);
        cos = MathUtils.cosDeg(lean); sin = MathUtils.sinDeg(lean);
        sx = 1 + squash * .16f; sy = 1 - squash * .16f;
        float swing = running && time > 0 ? MathUtils.sin(legs) : 0, up1, up2, f1, f2;
        if (running) { f1 = swing * .5f; f2 = -f1; up1 = Math.max(0, MathUtils.cos(legs)) * .3f; up2 = Math.max(0, -MathUtils.cos(legs)) * .3f; }
        else { f1 = .45f; f2 = -.4f; up1 = b.vy > 0 ? .35f : .12f; up2 = b.vy > 0 ? .2f : .35f; }
        float flap = MathUtils.sin(time * 16) * .12f;

        limb(-.05f, .7f, f2, .1f + up2, .09f, SOCK); limb(f2, .1f + up2, f2 + .16f, .09f + up2, .09f, SLIPPER);
        limb(.15f, 1.2f, .45f - swing * .35f, .95f, .08f, SKIN);                                    // far arm
        quad(SHAWL, -.1f, 1.42f, -.75f, 1.25f + flap, -.95f, .95f + flap * 1.6f, -.15f, 1.05f);     // shawl tail
        limb(.05f, .7f, f1, .1f + up1, .09f, SOCK); limb(f1, .1f + up1, f1 + .16f, .09f + up1, .09f, SLIPPER);
        quad(DRESS, -.2f, 1.4f, .22f, 1.4f, .36f, .58f, -.38f, .58f);
        quad(SHAWL, -.24f, 1.44f, .27f, 1.42f, .3f, 1.15f, -.28f, 1.02f);
        float hx = -.15f + swing * .4f, hy = running ? .92f : 1.25f;
        float px = hx - .12f, py = hy - .38f;
        float sw = swingAt(run);
        if (sw >= 0) { // purse goes over the top and down in front
            float a = 130 - 190 * Math.min(1, sw * 1.5f);
            hx = MathUtils.cosDeg(a) * .65f; hy = 1.25f + MathUtils.sinDeg(a) * .65f;
            px = MathUtils.cosDeg(a) * 1.5f; py = 1.25f + MathUtils.sinDeg(a) * 1.5f;
            limb(hx, hy, px, py, .03f, PURSE);
        }
        ball(px, py, sw >= 0 ? .3f : .21f, PURSE);
        limb(0, 1.25f, hx, hy, .08f, SKIN);                                                           // near arm
        ball(-.3f, 2.03f, .17f, HAIR); ball(-.03f, 1.78f, .36f, HAIR); ball(.1f, 1.7f, .28f, SKIN);
        ball(.22f, 1.74f, .11f, Color.WHITE); ball(.02f, 1.74f, .11f, Color.WHITE);
        s.setColor(INK); s.circle(wx(.25f, 1.74f), wy(.25f, 1.74f), .04f, 8); s.circle(wx(.05f, 1.74f), wy(.05f, 1.74f), .04f, 8);
        s.rectLine(wx(.08f, 1.54f), wy(.08f, 1.54f), wx(.24f, 1.56f), wy(.24f, 1.56f), .05f);
    }
}
