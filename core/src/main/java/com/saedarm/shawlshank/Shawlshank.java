package com.saedarm.shawlshank;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;

/** Screens, touch input and the main loop. The menus are placeholders until step 6. */
public class Shawlshank extends ApplicationAdapter {
    // test flags, set by the desktop launcher
    public boolean solo, autoplay, skipLessons;
    public float startAt, shotTime, startEnergy = Run.START_ENERGY;
    public long seed;
    public String shotFile;

    private static final int TITLE = 0, RUNNING = 1, FALLEN = 2, PAUSED = 3;
    private static final float UI_H = 540;
    private static final Color INK = Color.valueOf("17122B"), YELLOW = Color.valueOf("FFD76A"), CREAM = Color.valueOf("FFF6E0"),
        RED = Color.valueOf("E5484D"), GREEN = Color.valueOf("5BE38D");
    private static final String[] NET_LINES = {"Back in time for pudding.", "She wants to speak to the pilot.",
        "Visiting hours are over.", "They took her purse away. Twice."};
    private static final String[] FALL_LINES = {"Bingo starts without her.", "She's fine. She landed on the awning.",
        "That's going in the incident report.", "Her hip would like a word.", "The orderlies brought a net."};

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont big, small, world;
    private final GlyphLayout layout = new GlyphLayout();
    private final OrthographicCamera ui = new OrthographicCamera();
    private final Vector3 touch = new Vector3();
    private final Rectangle pauseBox = new Rectangle();
    private final Rectangle[] swingBox = {new Rectangle(), new Rectangle()};
    private Preferences save;
    private View view;
    private Run run;
    private Bot bot;
    private int state = TITLE, best, finger = -1, finger2 = -1;
    private boolean pressed, held, newBest, swiped, twoThumbs, taught;
    private float bank, wait, clock, uiW, downAt, flickX, flickY, flickAt, freeze, barShown = 1;
    private String line = "";

    @Override public void create() {
        shapes = new ShapeRenderer(20000);
        batch = new SpriteBatch();
        save = Gdx.app.getPreferences("shawlshank");
        twoThumbs = save.getBoolean("twoThumbs", false);
        taught = save.getBoolean("taught", false);
        best = save.getInteger("bestStep3", 0); // the rules changed, so older records don't count
        float px = Gdx.graphics.getHeight() / UI_H; // fonts at the screen's real pixel size
        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/LilitaOne-Regular.ttf"));
        big = font(g, Math.round(64 * px), 1 / px);
        small = font(g, Math.round(27 * px), 1 / px);
        world = font(g, 64, 1);
        g.dispose();
        view = new View(shapes, batch, world);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new Touch());
        newRun();
        if (solo) state = RUNNING;
    }
    private static BitmapFont font(FreeTypeFontGenerator g, int size, float scale) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.minFilter = p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont f = g.generateFont(p);
        f.setUseIntegerPositions(false);
        f.getData().setScale(scale);
        return f;
    }

    private void newRun() {
        run = new Run(seed != 0 ? seed : System.nanoTime(), startAt, taught || skipLessons || startAt > 0 ? Chunks.WARM_UP : Chunks.LESSONS);
        run.energy = startEnergy;
        bot = autoplay ? new Bot(0, 0, 1) : null;
        view.reset(run);
        bank = freeze = 0; barShown = 1; pressed = held = swiped = false; finger = finger2 = -1;
    }

    private final class Touch extends InputAdapter {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            ui.unproject(touch.set(x, y, 0));
            if (state == RUNNING) {
                if (run.moment != null && !pauseBox.contains(touch.x, touch.y)) { finger = pointer; yarn(x, y); return true; }
                if (pauseBox.contains(touch.x, touch.y)) { state = PAUSED; held = false; return true; }
                if (twoThumbs && touch.x > uiW / 2) { run.swing(false); finger2 = pointer; return true; }
                pressed = held = true; finger = pointer;
                downAt = flickAt = clock; flickX = x; flickY = y; swiped = false;
            } else if (state == PAUSED) {
                state = RUNNING; held = false;
            } else {
                for (int i = 0; i < 2; i++) if (swingBox[i].contains(touch.x, touch.y)) {
                    twoThumbs = i == 1; save.putBoolean("twoThumbs", twoThumbs).flush();
                    return true;
                }
                if (wait <= 0) { newRun(); state = RUNNING; }
            }
            return true;
        }
        /** A quick move to the right swings the purse. Works at the start of a touch or in the middle of a hold. */
        @Override public boolean touchDragged(int x, int y, int pointer) {
            if (run.moment != null && state == RUNNING) { if (finger < 0) finger = pointer; if (pointer == finger) yarn(x, y); return true; }
            if (pointer != finger || state != RUNNING || twoThumbs || swiped) return true;
            if (clock - flickAt > .12f) { flickX = x; flickY = y; flickAt = clock; } // too slow to be a swipe
            float dx = x - flickX;
            if (dx > Gdx.graphics.getHeight() * .055f && dx > Math.abs(y - flickY)) {
                swiped = true;
                boolean fresh = clock - downAt < Run.UNDO;
                if (fresh) { pressed = false; held = false; }
                run.swing(fresh);
            }
            return true;
        }
        @Override public boolean touchUp(int x, int y, int pointer, int button) {
            if (pointer == finger) { if (run.moment != null && state == RUNNING) run.moment.lift(); held = false; finger = -1; }
            return true;
        }
        @Override public boolean touchCancelled(int x, int y, int pointer, int button) { return touchUp(x, y, pointer, button); }
        @Override public boolean keyDown(int key) {
            if (key == Input.Keys.BACK || key == Input.Keys.ESCAPE) {
                if (state == RUNNING) { state = PAUSED; held = false; }
                else if (state == TITLE) Gdx.app.exit();
                else { newRun(); state = TITLE; }
                return true;
            }
            if (key == Input.Keys.F && state == RUNNING) { run.swing(false); return true; }
            if (key == Input.Keys.SPACE && state == RUNNING) { pressed = held = true; return true; }
            return false;
        }
        @Override public boolean keyUp(int key) { if (key == Input.Keys.SPACE) held = false; return true; }
    }

    /** Screen place to metres from her feet. */
    private void yarn(int x, int y) {
        view.cam.unproject(touch.set(x, y, 0));
        run.moment.draw(touch.x - run.body.x, touch.y - run.body.y);
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), .1f);
        if (shotFile != null) dt = 1 / 60f; // screenshots don't depend on how fast this PC is
        clock += dt; wait -= dt;
        if (state == RUNNING && freeze > 0) freeze -= dt; // a hit stops time for a blink
        else if (state == RUNNING) {
            bank += dt * run.pace();
            while (bank >= Run.DT && state == RUNNING) {
                bank -= Run.DT;
                if (bot != null) { bot.think(run); pressed = bot.pressed; held = bot.held; if (bot.swing) run.swing(false); }
                if (run.moment != null) { pressed = held = false; swiped = true; } // a finger already down doesn't jump afterwards
                run.step(pressed, held);
                pressed = false;
                for (Run.Event e : run.events) {
                    view.event(e);
                    if (bot != null && (e.type == Run.LANDED || e.type == Run.VAULTED)) bot.landed();
                    if (e.type == Run.STRUCK) buzz(25);
                    if (e.type == Run.MOMENT) buzz(120);
                    if (e.type == Run.WHACKED) { freeze = .05f; buzz(25); }
                    if (e.type == Run.BUMPED || e.type == Run.NETTED || e.type == Run.BONKED) buzz(70);
                    if (e.type == Run.FELL || e.type == Run.CAUGHT) ended();
                }
                run.events.clear();
            }
        }
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(INK.r, INK.g, INK.b, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        float aspect = Gdx.graphics.getWidth() / (float) Math.max(1, Gdx.graphics.getHeight());
        view.draw(run, state == RUNNING ? bank / Run.DT : 1, state == PAUSED ? 0 : dt, aspect, state == RUNNING, twoThumbs);
        overlay(aspect);
        if (shotFile != null && clock >= shotTime) {
            Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), p, 6, true);
            Gdx.app.exit();
            shotFile = null;
        }
    }

    private void buzz(int ms) { if (bot == null) Gdx.input.vibrate(ms); }

    private void ended() {
        state = FALLEN; wait = .45f;
        String[] lines = run.caught ? NET_LINES : FALL_LINES;
        line = lines[MathUtils.random(lines.length - 1)];
        // Lessons are done once she has got past the last one.
        if (!taught && bot == null && run.metres() > 135) { taught = true; save.putBoolean("taught", true).flush(); }
        newBest = run.metres() > best;
        if (newBest && bot == null) { best = run.metres(); save.putInteger("bestStep3", best).flush(); }
    }

    private void overlay(float aspect) {
        uiW = UI_H * aspect;
        ui.setToOrtho(false, uiW, UI_H);
        float perPx = UI_H / Math.max(1, Gdx.graphics.getHeight());
        float l = 28 + Gdx.graphics.getSafeInsetLeft() * perPx, r = uiW - 28 - Gdx.graphics.getSafeInsetRight() * perPx;
        pauseBox.set(r - 70, UI_H - 90, 90, 90);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.setProjectionMatrix(ui.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (state != RUNNING) { shapes.setColor(INK.r, INK.g, INK.b, state == TITLE ? .35f : .55f); shapes.rect(0, 0, uiW, UI_H); }
        if (state == RUNNING) {
            if (run.moment == null) energyBar(uiW / 2 - 150); else clockBar();
            shapes.setColor(CREAM); shapes.rect(r - 34, UI_H - 62, 10, 34); shapes.rect(r - 14, UI_H - 62, 10, 34);
        }
        if (state == TITLE || state == FALLEN) for (int i = 0; i < 2; i++) {
            Rectangle b = swingBox[i].set(uiW / 2 - 260 + i * 270, 34, 250, 60);
            shapes.setColor(INK); shapes.rect(b.x - 4, b.y - 4, b.width + 8, b.height + 8);
            shapes.setColor((i == 1) == twoThumbs ? YELLOW : CREAM); shapes.rect(b.x, b.y, b.width, b.height);
        }
        shapes.end();

        batch.setProjectionMatrix(ui.combined);
        batch.begin();
        if (state == RUNNING) {
            text(small, run.metres() + " m", l, UI_H - 30, 0, CREAM);
            Moment m = run.moment;
            if (run.ready) text(small, "SENIOR MOMENT COMING...", uiW / 2, UI_H - 72, 1, YELLOW);
            if (m != null && m.phase == Moment.INTRO) text(big, "SENIOR MOMENT!", uiW / 2, UI_H - 60, 1, YELLOW);
            if (m != null && m.phase == Moment.DRAW && m.line.isEmpty()) text(small, "Draw one line of yarn through them. Don't run out!", uiW / 2, 60, 1, Color.WHITE);
            if (m != null && m.phase == Moment.DRAW && m.yarnLeft <= 0) text(small, "Out of yarn! Let go.", uiW / 2, 60, 1, YELLOW);
            if (m != null && m.phase == Moment.OUT) text(big, m.perfect() ? "PERFECT!" : m.hits.isEmpty() ? "SHE FORGOT." : m.hits.size() + " OF " + m.leapers.size(), uiW / 2, UI_H - 60, 1, YELLOW);
        } else if (state == PAUSED) {
            text(big, "PAUSED", uiW / 2, 330, 1, YELLOW);
            text(small, "Tap to keep running. Back quits.", uiW / 2, 250, 1, CREAM);
        } else {
            boolean title = state == TITLE;
            text(big, title ? "THE SHAWLSHANK REDEMPTION" : (run.caught ? "CAUGHT AT " : "FELL AT ") + run.metres() + " m", uiW / 2, 460, 1, YELLOW);
            text(small, title ? "Step 3: Senior Moments" : line, uiW / 2, 378, 1, CREAM);
            if (best > 0) text(small, !title && newBest ? "New best!" : "Best: " + best + " m", uiW / 2, 292, 1, newBest && !title ? YELLOW : CREAM);
            if (!title) text(small, "Orderlies whacked: " + run.whacks + "     Candy: " + run.sweets + "     Senior Moments: " + run.moments, uiW / 2, 335, 1, CREAM);
            if (clock % 1.2f < .85f) text(small, title ? "TAP TO ESCAPE" : "TAP TO TRY AGAIN", uiW / 2, 215, 1, Color.WHITE);
            text(small, "How to swing your purse", uiW / 2, 130, 1, CREAM);
            for (int i = 0; i < 2; i++) text(small, i == 0 ? "SWIPE RIGHT" : "TAP RIGHT HALF", swingBox[i].x + 125, swingBox[i].y + 40, 1, INK);
        }
        batch.end();
    }
    /** Time left to draw. */
    private void clockBar() {
        Moment m = run.moment;
        if (m.phase != Moment.DRAW) return;
        float w = 420 * m.drawLeft();
        shapes.setColor(INK); shapes.rect(uiW / 2 - 214, UI_H - 52, 428, 20);
        shapes.setColor(m.drawLeft() < .3f ? RED : YELLOW); shapes.rect(uiW / 2 - w / 2, UI_H - 48, w, 12);
    }
    private void energyBar(float x) {
        float y = UI_H - 56, w = 300, h = 26, e = run.energy / Run.FULL;
        barShown += (e - barShown) * .2f;
        boolean low = run.energy < Run.CHOPPER_AT;
        if (run.ready && clock % .3f < .15f) { shapes.setColor(YELLOW); shapes.rect(x - 8, y - 8, w + 16, h + 16); }
        if (low && clock % .4f < .2f) { shapes.setColor(RED); shapes.rect(x - 8, y - 8, w + 16, h + 16); }
        shapes.setColor(INK); shapes.rect(x - 4, y - 4, w + 8, h + 8);
        shapes.setColor(CREAM); shapes.rect(x, y, w * Math.max(barShown, e), h); // shows what was just lost
        shapes.setColor(low ? RED : GREEN); shapes.rect(x, y, w * e, h);
    }
    private void text(BitmapFont f, String t, float x, float y, int centred, Color c) {
        layout.setText(f, t);
        float at = x - (centred == 1 ? layout.width / 2 : 0);
        if (c != INK) { f.setColor(INK); f.draw(batch, t, at + 3, y - 3); }
        f.setColor(c); f.draw(batch, t, at, y);
    }

    @Override public void pause() { if (state == RUNNING && shotFile == null) { state = PAUSED; held = false; } }
    @Override public void dispose() { shapes.dispose(); batch.dispose(); big.dispose(); small.dispose(); world.dispose(); }
}
