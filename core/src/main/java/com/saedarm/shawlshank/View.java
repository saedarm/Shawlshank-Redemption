package com.saedarm.shawlshank;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.MathUtils;

import static com.saedarm.shawlshank.Art.*;

/** Draws the rooftops, the Senior Moment and the boss fight. */
final class View {
    private static final Color FAR = Color.valueOf("6B4A7D"), NEAR = Color.valueOf("4A3568");
    private static final Color[] ADS = {Color.valueOf("FFE9A8"), Color.valueOf("BFF0E4"), Color.valueOf("FFC7D6")};
    private static final String[] AD_TEXT = {"BINGO TONIGHT", "HARD CANDY", "EARLY BIRD 4 PM", "SOFT FOODS", "ORTHOPEDIC SHOES"};
    private static final String[] HINTS = {"TAP", "HOLD to jump farther", "TAP, then TAP AGAIN in the air", "JUMP, then HOLD to run the billboard",
        "SWIPE RIGHT to swing your purse", "JUMP over the meal cart"};

    final OrthographicCamera cam = new OrthographicCamera();
    private final ShapeRenderer s;
    final Art art;
    private final Art.Pose pose = new Art.Pose();
    boolean noWords; // behind the menus
    boolean calmCamera; // reduce motion setting
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final float[] puff = new float[64 * 5]; // x, y, vx, vy, life
    private int nextPuff;
    private float camY, legs, squash, lastX, shake, hurt, chopper, spin;
    private final String[] popText = new String[8];
    private final float[] pops = new float[8 * 3]; // x, y, life
    private int nextPop;

    View(ShapeRenderer s, SpriteBatch batch, BitmapFont font) { this.s = s; art = new Art(s); this.batch = batch; this.font = font; }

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
            case Run.BOSS_HIT: shake = .5f; popAt("DIRECT HIT!", e.x + Boss.AHEAD - 2.5f, e.y + 4.4f); break;
            case Run.BOSS_DOWN: shake = .8f; break;
            case Run.CAKE_UP: popAt("SWING!", e.x + Boss.AHEAD - 4f, 3.2f); break;
            case Run.BINGO_UP: popAt("JUMP!", e.x + Boss.AHEAD - 4f, 3.2f); break;
            case Run.RETURNED: puffs(e, 8, 5f); shake = .3f; pop("BATTER UP!", e); break;
            case Run.BUMPED: puffs(e, 8, 4f); shake = .6f; hurt = 1; pop("OOF!", e); break;
            case Run.STRUCK: puffs(e, 10, 6f); shake = .4f; pop(WHACKS[MathUtils.random(WHACKS.length - 1)], e); break;
            case Run.NETTED: shake = .5f; pop("GOTCHA!", e); break;
        }
    }
    private static final String[] WHACKS = {"WHACK!", "BONK!", "NAP TIME!", "MANNERS!", "THWAP!"};
    private void pop(String t, Run.Event e) { popAt(t, e.x + 1, e.y + 1.2f); }
    private void popAt(String t, float x, float y) {
        popText[nextPop] = t; pops[nextPop * 3] = x; pops[nextPop * 3 + 1] = y; pops[nextPop * 3 + 2] = 1;
        nextPop = (nextPop + 1) % popText.length;
    }
    private void puffs(Run.Event e, int n, float power) {
        for (int i = 0; i < n; i++) {
            int p = nextPuff; nextPuff = (nextPuff + 5) % puff.length;
            puff[p] = e.x + MathUtils.random(-.3f, .3f); puff[p + 1] = e.y + .1f;
            puff[p + 2] = MathUtils.random(-power, power) + 2; puff[p + 3] = MathUtils.random(.3f, 1f) * power; puff[p + 4] = 1;
        }
    }

    void draw(Run game, float alpha, float dt, float aspect, boolean hints, boolean twoThumbs) {
        Boss boss = game.boss;
        Run run = boss != null ? boss.stage : game;
        boolean caught = game.caught;
        Run.Body b = run.body;
        float px = MathUtils.lerp(run.prevX, b.x, alpha), py = MathUtils.lerp(run.prevY, b.y, alpha);

        // Camera: follows the roofs, not every jump. Leans toward the next roof so she never lands blind.
        Run.Roof here = run.roofAt(px), next = run.roofAfter(px);
        float ground = here != null ? here.y : camY, want = next != null ? ground * .55f + next.y * .45f : ground;
        if (py > want + 3.2f) want = py - 3.2f;
        if (py < want - 2 && b.state != Run.BONK) want = py + 2;
        if (!caught && !game.over) camY += (want - camY) * (1 - (float) Math.exp(-(py > camY + 3.2f ? 10 : 4.5f) * dt));
        float w = Run.viewWidth(run.speed()), h = w / aspect;
        cam.setToOrtho(false, w, h);
        float left = px - w * Run.PLAYER_AT, low = camY - h * .34f;
        shake = Math.max(0, shake - dt * 2.2f);
        cam.position.set(left + w / 2 + wobble(), low + h / 2 + wobble(), 0);
        cam.update();
        s.setProjectionMatrix(cam.combined);

        s.begin(ShapeType.Filled);
        s.rect(left, low, w, h, DUSK, DUSK, NIGHT, NIGHT);
        s.setColor(LIP); s.circle(left + w * .78f, low + h * .74f, h * .09f, 40);
        skyline(left, low, w, h, .12f, 2.6f, h * .52f, FAR);
        skyline(left, low, w, h, .3f, 3.4f, h * .36f, NEAR);
        for (Run.Board d : run.boards) if (d.x < left + w && d.end() > left) board(d, low);
        for (Run.Roof r : run.roofs) if (r.x < left + w + 1 && r.end() > left - 1) building(r, low, left, w);
        for (Run.Candy c : run.candy) if (c.x < left + w + 1) art.candy(c.x, c.y + MathUtils.sin(run.time * 4 + c.x) * .08f, 1, c.style);
        for (Run.Foe f : run.foes) foe(f, run, px);
        if (boss != null) director(boss, px, run.roofs.get(0).y);
        helicopter(game, caught, px, py, left, low, w, h, dt);
        float zip = game.scene == Run.ZIP ? game.sceneTime : -1;
        if (zip >= 0) { s.setColor(INK); s.rectLine(px - 12, py + 6.8f, px + 30, py - 5.8f, .12f); }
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
        if (zip >= 0) { float go = zip < .25f ? 0 : (zip - .25f) * (zip - .25f) * 14; px += go; py += .8f * Math.min(1, zip / .2f) - go * .3f; }
        if (m != null) { moment(m, px, py, left, low, w, h); px += m.herX(); py += m.herY(); }
        float sw = swingAt(run);
        if (sw >= 0 && run.who != Grandma.ROXIE) swoosh(px, py, sw, run.reach());
        else if (sw >= 0) { blend(); s.setColor(1, .84f, .42f, .6f * (1 - Math.min(1, sw))); for (int i = 0; i < 3; i++) s.rectLine(px - 2.4f + i * .4f, py + .5f + i * .5f, px - .5f, py + .5f + i * .5f, .14f); }
        legs += Math.max(0, px - lastX) * 2.3f; lastX = px;
        squash *= (float) Math.exp(-11 * dt);
        boolean blink = run.time < run.safeUntil && (int) (run.time * 14) % 2 == 0;
        if (!blink) her(run, b, px, py, sw, zip);
        if (caught) art.net(px, py, 1);
        if (m != null && m.phase == Moment.DRAW) yarnLeft(m, px, py);
        s.end();
        blend();
        hurt = Math.max(0, hurt - dt * 2.5f);
        if (hurt > 0) { s.begin(ShapeType.Filled); s.setColor(RED.r, RED.g, RED.b, hurt * (calmCamera ? .15f : .35f)); s.rect(left - 1, low - 1, w + 2, h + 2); s.end(); }
        batch.begin();
        if (m != null) for (Moment.Leaper l : m.hits) if (l.hitAt < 0) text("" + (l.order + 1), px - m.herX() + l.x + 1.2f, py - m.herY() + l.y + 2.1f, .8f, YELLOW);
        for (int i = 0; i < popText.length; i++) if (pops[i * 3 + 2] > 0) {
            float life = pops[i * 3 + 2] -= dt * 1.4f;
            pops[i * 3 + 1] += dt * 1.5f;
            if (boss != null) pops[i * 3] += run.speed() * dt; // keep up with the cart
            if (life > 0 && !noWords) text(popText[i], pops[i * 3], pops[i * 3 + 1], 1.1f * Math.min(1, (1 - life) * 8 + .3f), YELLOW);
        }
        batch.end();
    }

    private float wobble() { return calmCamera ? 0 : MathUtils.random(-.4f, .4f) * shake; }
    private void her(Run run, Run.Body b, float x, float y, float sw, float zip) {
        Moment m = run.moment;
        pose.kind = zip >= 0 ? Art.HANG : m != null && m.phase >= Moment.HIT ? Art.DASH : b.state == Run.BONK ? Art.TUMBLE : b.state == Run.GROUND || b.state == Run.BOARD ? Art.RUN : Art.AIR;
        pose.still = false; pose.legs = legs; pose.time = run.time; pose.vy = b.vy; pose.squash = squash; pose.swing = sw;
        pose.lean = b.state == Run.BOARD ? 22 : 0; pose.size = 1;
        art.grandma(run.who, x, y, pose);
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
        int firstCol = Math.max(0, (int) ((left - r.x) / (r.w / cols)) - 1);
        float gap = r.w / cols;
        for (int c = firstCol; c < cols; c++) {
            float x = r.x + gap * (c + .5f) - .38f;
            if (x > left + w) break;
            for (int f = 0; r.y - 2.3f - f * 1.8f > low - 1; f++) {
                s.setColor(INK); s.rect(x - .07f, r.y - 2.3f - f * 1.8f - .07f, .9f, 1.14f);
                s.setColor(noise(r.style * 31 + c * 7 + f * 13) > .55f ? YELLOW : UNLIT); s.rect(x, r.y - 2.3f - f * 1.8f, .76f, 1f);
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

    private void foe(Run.Foe f, Run run, float herX) {
        float x = f.at(herX), y = f.y, turn = 0;
        if (f.down()) {
            float t = run.time - f.hitAt;
            if (t > 1.6f) return;
            x = f.hitX + t * (run.speed() + 9); y += 13 * t - 19 * t * t; turn = -520 * t;
        }
        art.at(x, y, 1, turn);
        if (f.kind == Chunks.CART) art.cart(); else art.orderly(f.down() ? .4f : MathUtils.sin(run.time * 7 + f.style) * .18f, f.down());
    }

    /** Off screen while she has energy. Closes in as it runs low, and hangs right over her at zero. */
    private void helicopter(Run run, boolean caught, float px, float py, float left, float low, float w, float h, float dt) {
        float want = caught ? 1 : MathUtils.clamp(1 - run.energy / Run.CHOPPER_AT, 0, 1);
        chopper += (want - chopper) * (1 - (float) Math.exp(-3 * dt));
        spin += dt * 40;
        if (chopper < .02f) return;
        float x = MathUtils.lerp(left - 4.5f, px + .4f, Math.min(1, chopper * 1.02f)), y = low + h * .77f + MathUtils.sin(run.time * 2.3f) * .15f;
        if (caught) y = Math.max(y, py + 4);
        blend();
        s.setColor(1, .95f, .6f, .28f);
        float aim = MathUtils.lerp(x + 2.5f, px, chopper);
        s.triangle(x + .3f, y - .5f, aim - 1.5f, py - .2f, aim + 1.5f, py - .2f);
        if (caught) { s.setColor(INK); s.rectLine(x, y - .4f, px, py + 2.5f, .1f); }
        art.at(x, y, 1, -5); art.helicopter(spin);
    }

    private void director(Boss b, float px, float ground) {
        for (Boss.Throw t : b.thrown) {
            float x = px + t.dx, y = ground + t.y;
            if (t.kind == Boss.BINGO) {
                art.at(x, ground, 1, 0); art.ball(0, .42f, .4f, SCRUBS); art.dot(0, .42f, .22f, Color.WHITE);
                float a = b.time * -500; art.stroke(0, .42f, .15f * MathUtils.cosDeg(a), .42f + .15f * MathUtils.sinDeg(a), .06f, INK);
            } else { art.at(x, y - .8f, 1.15f, t.back ? b.time * 700 : MathUtils.sin(b.time * 9) * 10); art.cake(0, .8f); }
        }
        boolean hurt = b.time - b.hurtAt < .25f, down = b.beatenAt >= 0;
        float in = Math.max(0, 1 - b.time / 1.2f), x = px + Boss.AHEAD + in * 14 + MathUtils.sin(b.time * 1.7f) * .3f, y = ground, turn = hurt ? 8 : 0;
        if (down) { float t = b.time - b.beatenAt; x += t * t * 4; y += Math.max(-20, 9 * t - 14 * t * t); turn = -220 * t; }
        art.at(x, y, 1.25f, turn); art.director(b.time, down ? -1 : b.winding, hurt, down);
    }

    private void swoosh(float x, float y, float t, float reach) {
        blend();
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

    /** How far through a purse swing she is, 0 to 1, or -1. */
    private static float swingAt(Run run) {
        Moment m = run.moment;
        if (m == null) return run.swinging() ? (run.time - run.swungAt) / run.who.swing : -1;
        if (m.phase != Moment.HIT || m.struck == 0) return -1;
        float t = (m.time - m.hits.get(m.struck - 1).hitAt) / .15f;
        return t < 1 ? t : -1;
    }

    private void moment(Moment m, float px, float py, float left, float low, float w, float h) {
        float fade = m.phase == Moment.INTRO ? Math.min(1, m.time / .3f) : m.phase == Moment.OUT ? Math.max(0, 1 - (m.time - m.at) / Moment.OUT_TIME) : 1;
        blend();
        s.setColor(NIGHT.r * .6f, NIGHT.g * .6f, NIGHT.b, .72f * fade); s.rect(left - 1, low - 1, w + 2, h + 2);
        // rings spreading from her, so it's clear where she is
        if (m.phase == Moment.DRAW) for (int i = 0; i < 2; i++) {
            float r = (m.time * .7f + i * .5f) % 1;
            s.setColor(1, 1, 1, .12f * (1 - r)); s.circle(px, py + 1, 1 + r * 2.2f, 40);
        }
        // the yarn: an ink edge, then the wool
        for (int pass = 0; pass < 2; pass++) {
            s.setColor(pass == 0 ? INK : PINK);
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
                s.setColor(YELLOW);
                for (int a = 0; a < 360; a += 12) s.rectLine(x + 1.3f * MathUtils.cosDeg(a), y + 1 + 1.3f * MathUtils.sinDeg(a),
                    x + 1.3f * MathUtils.cosDeg(a + 13), y + 1 + 1.3f * MathUtils.sinDeg(a + 13), .13f);
            }
            art.at(x, y, 1, turn).stretch(l.x < 0 ? -1 : 1, 1).orderly(.38f, true);
        }
    }
    /** The yarn ball by her shrinks as you draw. */
    private void yarnLeft(Moment m, float px, float py) {
        float r = .18f + .42f * m.yarnLeft / m.yarn, x = px - 1.2f, y = py + .6f;
        s.setColor(INK); s.circle(x, y, r + .07f, 24);
        s.setColor(PINK); s.circle(x, y, r, 24);
        s.setColor(LIP); for (int i = -1; i <= 1; i++) s.rectLine(x - r * .8f, y + i * r * .4f - r * .2f, x + r * .8f, y + i * r * .4f + r * .2f, .04f);
    }
}
