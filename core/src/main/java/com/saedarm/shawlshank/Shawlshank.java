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
    public boolean solo, autoplay;
    public float startAt, shotTime;
    public long seed;
    public String shotFile;

    private static final int TITLE = 0, RUNNING = 1, FALLEN = 2, PAUSED = 3;
    private static final float UI_H = 540;
    private static final Color INK = Color.valueOf("17122B"), YELLOW = Color.valueOf("FFD76A"), CREAM = Color.valueOf("FFF6E0");
    private static final String[] FALL_LINES = {"Bingo starts without her.", "She's fine. She landed on the awning.",
        "That's going in the incident report.", "Her hip would like a word.", "The orderlies brought a net."};

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont big, small, world;
    private final GlyphLayout layout = new GlyphLayout();
    private final OrthographicCamera ui = new OrthographicCamera();
    private final Vector3 touch = new Vector3();
    private final Rectangle pauseBox = new Rectangle();
    private final Rectangle[] feelBox = {new Rectangle(), new Rectangle(), new Rectangle()};
    private Preferences save;
    private View view;
    private Run run;
    private Bot bot;
    private int state = TITLE, feel = 1, best, finger = -1;
    private boolean pressed, held, newBest;
    private float bank, wait, clock, uiW;
    private String line = "";

    @Override public void create() {
        shapes = new ShapeRenderer(20000);
        batch = new SpriteBatch();
        save = Gdx.app.getPreferences("shawlshank");
        feel = MathUtils.clamp(save.getInteger("feel", 1), 0, 2);
        best = save.getInteger("best", 0);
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
        run = new Run(seed != 0 ? seed : System.nanoTime(), feel, startAt);
        bot = autoplay ? new Bot(0, 1) : null;
        view.reset(run);
        bank = 0; pressed = held = false; finger = -1;
    }

    private final class Touch extends InputAdapter {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            ui.unproject(touch.set(x, y, 0));
            if (state == RUNNING) {
                if (pauseBox.contains(touch.x, touch.y)) { state = PAUSED; held = false; return true; }
                pressed = held = true; finger = pointer;
            } else if (state == PAUSED) {
                state = RUNNING; held = false;
            } else {
                for (int i = 0; i < 3; i++) if (feelBox[i].contains(touch.x, touch.y)) {
                    feel = i; save.putInteger("feel", i).flush();
                    return true;
                }
                if (wait <= 0) { newRun(); state = RUNNING; }
            }
            return true;
        }
        @Override public boolean touchUp(int x, int y, int pointer, int button) {
            if (pointer == finger) { held = false; finger = -1; }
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
            if (key == Input.Keys.SPACE && state == RUNNING) { pressed = held = true; return true; }
            return false;
        }
        @Override public boolean keyUp(int key) { if (key == Input.Keys.SPACE) held = false; return true; }
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), .1f);
        if (shotFile != null) dt = 1 / 60f; // screenshots don't depend on how fast this PC is
        clock += dt; wait -= dt;
        if (state == RUNNING) {
            bank += dt;
            while (bank >= Run.DT && state == RUNNING) {
                bank -= Run.DT;
                if (bot != null) { bot.think(run); pressed = bot.pressed; held = bot.held; }
                run.step(pressed, held);
                pressed = false;
                for (Run.Event e : run.events) {
                    view.event(e);
                    if (bot != null && (e.type == Run.LANDED || e.type == Run.VAULTED)) bot.landed();
                    if (e.type == Run.FELL) fell();
                }
                run.events.clear();
            }
        }
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(INK.r, INK.g, INK.b, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        float aspect = Gdx.graphics.getWidth() / (float) Math.max(1, Gdx.graphics.getHeight());
        view.draw(run, state == RUNNING ? bank / Run.DT : 1, state == PAUSED ? 0 : dt, aspect, state == RUNNING);
        overlay(aspect);
        if (shotFile != null && clock >= shotTime) {
            Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), p, 6, true);
            Gdx.app.exit();
            shotFile = null;
        }
    }

    private void fell() {
        state = FALLEN; wait = .45f;
        line = FALL_LINES[MathUtils.random(FALL_LINES.length - 1)];
        newBest = run.metres() > best;
        if (newBest && bot == null) { best = run.metres(); save.putInteger("best", best).flush(); }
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
            shapes.setColor(CREAM); shapes.rect(r - 34, UI_H - 62, 10, 34); shapes.rect(r - 14, UI_H - 62, 10, 34);
        }
        if (state == TITLE || state == FALLEN) for (int i = 0; i < 3; i++) {
            Rectangle b = feelBox[i].set(uiW / 2 - 290 + i * 200, 40, 180, 64);
            shapes.setColor(INK); shapes.rect(b.x - 4, b.y - 4, b.width + 8, b.height + 8);
            shapes.setColor(i == feel ? YELLOW : CREAM); shapes.rect(b.x, b.y, b.width, b.height);
        }
        shapes.end();

        batch.setProjectionMatrix(ui.combined);
        batch.begin();
        if (state == RUNNING) {
            text(small, run.metres() + " m", l, UI_H - 30, 0, CREAM);
        } else if (state == PAUSED) {
            text(big, "PAUSED", uiW / 2, 330, 1, YELLOW);
            text(small, "Tap to keep running. Back quits.", uiW / 2, 250, 1, CREAM);
        } else {
            boolean title = state == TITLE;
            text(big, title ? "THE SHAWLSHANK REDEMPTION" : run.metres() + " m", uiW / 2, 450, 1, YELLOW);
            text(small, title ? "Step 1: jump test" : line, uiW / 2, 365, 1, CREAM);
            if (best > 0) text(small, !title && newBest ? "New best!" : "Best: " + best + " m", uiW / 2, 320, 1, CREAM);
            if (clock % 1.2f < .85f) text(small, title ? "TAP TO ESCAPE" : "TAP TO TRY AGAIN", uiW / 2, 240, 1, Color.WHITE);
            text(small, "Jump feel", uiW / 2, 140, 1, CREAM);
            for (int i = 0; i < 3; i++) text(small, Run.FEELS[i], feelBox[i].x + 90, feelBox[i].y + 42, 1, INK);
        }
        batch.end();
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
