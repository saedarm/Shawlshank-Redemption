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
    private static final String[] HINTS = {"TAP", "HOLD to jump farther", "TAP, then TAP AGAIN in the air", "JUMP, then HOLD to run the billboard"};

    final OrthographicCamera cam = new OrthographicCamera();
    private final ShapeRenderer s;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final float[] puff = new float[64 * 5]; // x, y, vx, vy, life
    private int nextPuff;
    private float camY, legs, squash, lastX;

    View(ShapeRenderer s, SpriteBatch batch, BitmapFont font) { this.s = s; this.batch = batch; this.font = font; }

    void reset(Run r) { camY = r.body.y; lastX = r.body.x; squash = 0; java.util.Arrays.fill(puff, 0); }

    void event(Run.Event e) {
        switch (e.type) {
            case Run.LANDED: puffs(e, 5, 1.5f); squash = 1; break;
            case Run.VAULTED: puffs(e, 3, 1f); squash = .6f; break;
            case Run.JUMPED: puffs(e, 3, 1f); squash = -.7f; break;
            case Run.DOUBLED: puffs(e, 6, 2f); squash = -.9f; break;
            case Run.HOPPED: puffs(e, 4, 1.5f); squash = -.6f; break;
            case Run.BONKED: puffs(e, 10, 4f); break;
        }
    }
    private void puffs(Run.Event e, int n, float power) {
        for (int i = 0; i < n; i++) {
            int p = nextPuff; nextPuff = (nextPuff + 5) % puff.length;
            puff[p] = e.x + MathUtils.random(-.3f, .3f); puff[p + 1] = e.y + .1f;
            puff[p + 2] = MathUtils.random(-power, power) + 2; puff[p + 3] = MathUtils.random(.3f, 1f) * power; puff[p + 4] = 1;
        }
    }

    void draw(Run run, float alpha, float dt, float aspect, boolean hints) {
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
        cam.position.set(left + w / 2, low + h / 2, 0);
        cam.update();
        s.setProjectionMatrix(cam.combined);

        s.begin(ShapeType.Filled);
        s.rect(left, low, w, h, SKY_LOW, SKY_LOW, SKY_TOP, SKY_TOP);
        s.setColor(LIP); s.circle(left + w * .78f, low + h * .74f, h * .09f, 40);
        skyline(left, low, w, h, .12f, 2.6f, h * .52f, FAR);
        skyline(left, low, w, h, .3f, 3.4f, h * .36f, NEAR);
        for (Run.Board d : run.boards) if (d.x < left + w && d.end() > left) board(d, low);
        for (Run.Roof r : run.roofs) if (r.x < left + w + 1 && r.end() > left - 1) building(r, low, left, w);
        s.end();

        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        for (Run.Board d : run.boards) text(AD_TEXT[d.style % AD_TEXT.length], d.x + d.w / 2, d.y + d.h / 2, Math.min(1.5f, d.w / 7f), INK);
        for (Run.Roof r : run.roofs) if (hints && r.hint >= 0) text(HINTS[r.hint], r.end() - 5f, r.y + 3.9f, .75f, Color.WHITE);
        batch.end();

        s.begin(ShapeType.Filled);
        for (int i = 0; i < puff.length; i += 5) if (puff[i + 4] > 0) {
            puff[i] += puff[i + 2] * dt; puff[i + 1] += puff[i + 3] * dt; puff[i + 4] -= dt * 2.6f;
            s.setColor(LIP); s.circle(puff[i], puff[i + 1], .2f * Math.max(0, puff[i + 4]), 12);
        }
        legs += Math.max(0, px - lastX) * 2.3f; lastX = px;
        squash *= (float) Math.exp(-11 * dt);
        dolores(px, py, b, run.time);
        s.end();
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

    private void dolores(float x, float y, Run.Body b, float time) {
        boolean running = b.state == Run.GROUND || b.state == Run.BOARD;
        float lean = b.state == Run.BONK ? 60 : b.state == Run.BOARD ? 14 : running ? -8 : MathUtils.clamp(b.vy * 1.1f, -14, 10);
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
        ball(hx - .12f, hy - .38f, .21f, PURSE);
        limb(0, 1.25f, hx, hy, .08f, SKIN);                                                           // near arm
        ball(-.3f, 2.03f, .17f, HAIR); ball(-.03f, 1.78f, .36f, HAIR); ball(.1f, 1.7f, .28f, SKIN);
        ball(.22f, 1.74f, .11f, Color.WHITE); ball(.02f, 1.74f, .11f, Color.WHITE);
        s.setColor(INK); s.circle(wx(.25f, 1.74f), wy(.25f, 1.74f), .04f, 8); s.circle(wx(.05f, 1.74f), wy(.05f, 1.74f), .04f, 8);
        s.rectLine(wx(.08f, 1.54f), wy(.08f, 1.54f), wx(.24f, 1.56f), wy(.24f, 1.56f), .05f);
    }
}
