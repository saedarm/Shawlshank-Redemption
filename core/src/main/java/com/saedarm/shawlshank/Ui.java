package com.saedarm.shawlshank;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.List;

import static com.saedarm.shawlshank.Art.*;

/** Touch widgets: if (ui.button(...)) { }. The screen is 540 units tall. Panels have a knitted stitch round the edge. */
final class Ui {
    static final float H = 540;
    static final int PLAIN = 0, MAIN = 1, DANGER = 2;
    final ShapeRenderer s;
    final SpriteBatch batch;
    final BitmapFont tiny, small, mid, big;
    final OrthographicCamera cam = new OrthographicCamera();
    float w, left, right;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector3 at = new Vector3();
    private final List<Label> labels = new ArrayList<>();
    private float downX, downY, x, y, quiet;
    private boolean down, up;
    Sfx sfx;
    private static final class Label { BitmapFont f; String t; float x, y; int align; Color c; float alpha; }

    Ui(ShapeRenderer s, SpriteBatch batch) {
        this.s = s; this.batch = batch;
        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/LilitaOne-Regular.ttf"));
        float px = Math.max(1, Gdx.graphics.getHeight()) / H; // fonts at the screen's real pixel size
        tiny = font(g, 20, px); small = font(g, 25, px); mid = font(g, 36, px); big = font(g, 62, px);
        g.dispose();
    }
    private static BitmapFont font(FreeTypeFontGenerator g, int size, float px) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = Math.round(size * px);
        p.minFilter = p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont f = g.generateFont(p);
        f.setUseIntegerPositions(false);
        f.getData().setScale(1 / px);
        return f;
    }

    void resize() {
        float per = H / Math.max(1, Gdx.graphics.getHeight());
        w = Gdx.graphics.getWidth() * per;
        left = 28 + Gdx.graphics.getSafeInsetLeft() * per;
        right = w - 28 - Gdx.graphics.getSafeInsetRight() * per;
        cam.setToOrtho(false, w, H);
    }
    float toX(int sx, int sy) { return cam.unproject(at.set(sx, sy, 0)).x; }
    float toY(int sx, int sy) { return cam.unproject(at.set(sx, sy, 0)).y; }
    void press(int sx, int sy) { x = downX = toX(sx, sy); y = downY = toY(sx, sy); down = true; }
    void drag(int sx, int sy) { x = toX(sx, sy); y = toY(sx, sy); }
    void release(int sx, int sy) { drag(sx, sy); if (down) up = true; down = false; }
    /** After a screen change, so one tap can't press two things. */
    void settle() { quiet = .12f; down = up = false; downX = -999; }

    void begin(float dt) {
        quiet -= dt;
        blend();
        s.setProjectionMatrix(cam.combined);
        s.begin(ShapeRenderer.ShapeType.Filled);
    }
    /** Draws the words so far. Call between layers, so a pop-up covers what's under it. */
    void flush() {
        s.end();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        for (Label l : labels) {
            layout.setText(l.f, l.t);
            float lx = l.x - (l.align == 1 ? layout.width / 2 : l.align == 2 ? layout.width : 0);
            if (l.c.r + l.c.g + l.c.b > 1.9f) { l.f.setColor(INK.r, INK.g, INK.b, l.alpha); l.f.draw(batch, l.t, lx + 2.5f, l.y - 2.5f); }
            l.f.setColor(l.c.r, l.c.g, l.c.b, l.alpha); l.f.draw(batch, l.t, lx, l.y);
        }
        labels.clear();
        batch.end();
        blend();
        s.begin(ShapeRenderer.ShapeType.Filled);
    }
    void end() { flush(); s.end(); up = false; }

    /** align: 0 left, 1 centre, 2 right. y is the top of the letters. */
    void text(BitmapFont f, String t, float x, float y, int align, Color c) { text(f, t, x, y, align, c, 1); }
    void text(BitmapFont f, String t, float x, float y, int align, Color c, float alpha) {
        Label l = new Label(); l.f = f; l.t = t; l.x = x; l.y = y; l.align = align; l.c = c; l.alpha = alpha; labels.add(l);
    }
    float width(BitmapFont f, String t) { layout.setText(f, t); return layout.width; }

    void round(float x, float y, float w, float h, float r, Color c) {
        s.setColor(c);
        r = Math.min(r, Math.min(w, h) / 2);
        s.rect(x + r, y, w - 2 * r, h); s.rect(x, y + r, r, h - 2 * r); s.rect(x + w - r, y + r, r, h - 2 * r);
        s.arc(x + r, y + r, r, 180, 90, 12); s.arc(x + w - r, y + r, r, 270, 90, 12); s.arc(x + w - r, y + h - r, r, 0, 90, 12); s.arc(x + r, y + h - r, r, 90, 90, 12);
    }
    void dim(float a) { blend(); s.setColor(INK.r, INK.g, INK.b, a); s.rect(0, 0, w, H); }
    void panel(float x, float y, float w, float h, Color c) {
        round(x - 5, y - 11, w + 10, h + 16, 22, INK);
        round(x, y, w, h, 18, c);
        s.setColor(INK.r, INK.g, INK.b, .22f);
        float m = 10;
        for (float i = x + 22; i < x + w - 26; i += 15) { s.rectLine(i, y + m, i + 8, y + m, 2.5f); s.rectLine(i, y + h - m, i + 8, y + h - m, 2.5f); }
        for (float i = y + 22; i < y + h - 26; i += 15) { s.rectLine(x + m, i, x + m, i + 8, 2.5f); s.rectLine(x + w - m, i, x + w - m, i + 8, 2.5f); }
    }

    private boolean inside(float px, float py, float x, float y, float w, float h) { return px >= x - 4 && px <= x + w + 4 && py >= y - 6 && py <= y + h + 4; }
    boolean held(float x, float y, float w, float h) { return quiet <= 0 && down && inside(downX, downY, x, y, w, h) && inside(this.x, this.y, x, y, w, h); }
    boolean tapped(float x, float y, float w, float h) { return quiet <= 0 && up && inside(downX, downY, x, y, w, h) && inside(this.x, this.y, x, y, w, h); }

    boolean button(String label, float x, float y, float w, float h, int style) {
        boolean in = held(x, y, w, h);
        float d = in ? -5 : 0;
        round(x - 4, y - 10, w + 8, h + 14, 18, INK);
        round(x, y + d, w, h, 14, style == MAIN ? in ? ORANGE : YELLOW : style == DANGER ? RED : in ? LIP : CREAM);
        s.setColor(1, 1, 1, .35f); s.rect(x + 14, y + d + h - 9, w - 28, 3.5f);
        BitmapFont f = h >= 74 ? mid : small;
        text(f, label, x + w / 2, y + d + h / 2 + f.getCapHeight() / 2, 1, style == DANGER ? Color.WHITE : INK);
        boolean hit = tapped(x, y, w, h);
        if (hit && sfx != null) sfx.play("ui_select");
        return hit;
    }
    /** Returns true when it was switched. */
    boolean toggle(String label, float x, float y, float w, boolean on) {
        text(small, label, x, y + 32, 0, INK);
        float sx = x + w - 92;
        round(sx - 3, y - 3, 98, 50, 25, INK);
        round(sx, y, 92, 44, 22, on ? GREEN : STEEL);
        text(tiny, on ? "ON" : "OFF", on ? sx + 28 : sx + 64, y + 29, 1, INK);
        s.setColor(INK); s.circle(on ? sx + 70 : sx + 22, y + 22, 20, 30); s.setColor(CREAM); s.circle(on ? sx + 70 : sx + 22, y + 22, 17, 30);
        boolean hit = tapped(x, y - 4, w, 52);
        if (hit && sfx != null) sfx.play("ui_select");
        return hit;
    }
    float slider(float x, float y, float w, float v, boolean live) {
        boolean in = live && held2(x - 14, y - 12, w + 28, 48);
        if (in) {
            float was = v;
            v = Math.round(Math.max(0, Math.min(1, (this.x - x) / w)) * 20) / 20f;
            if (v != was && sfx != null) sfx.play("ui_slider");
        }
        round(x - 3, y + 4, w + 6, 18, 9, INK);
        round(x, y + 7, w, 12, 6, LIP);
        if (v > .04f) round(x, y + 7, w * v, 12, 6, live ? TEAL : STEEL);
        s.setColor(INK); s.circle(x + w * v, y + 13, 17, 26); s.setColor(live ? YELLOW : STEEL); s.circle(x + w * v, y + 13, 14, 26);
        return v;
    }
    private boolean held2(float x, float y, float w, float h) { return quiet <= 0 && down && inside(downX, downY, x, y, w, h); }
    void dispose() { tiny.dispose(); small.dispose(); mid.dispose(); big.dispose(); }
}
