package com.saedarm.shawlshank;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import static com.saedarm.shawlshank.Art.*;

/** Screens, touch input and the main loop. */
public class Shawlshank extends ApplicationAdapter {
    // test flags, set by the desktop launcher
    public boolean solo, autoplay, skipLessons, everything;
    public float startAt, shotTime, startEnergy = Run.START_ENERGY;
    public long seed;
    public int grandma = -1;
    public String shotFile, openScreen, openScene;

    private enum Screen { TITLE, GRANDMAS, HOW_TO, SETTINGS, PLAY, PAUSE, COUNT, RESULTS }
    private static final String[] FALL_LINES = {"Bingo starts without her.", "She's fine. She landed on the awning.",
        "That's going in the incident report.", "Her hip would like a word.", "She meant to do that."};
    private static final String[] NET_LINES = {"Back in time for pudding.", "She wants to speak to the pilot.",
        "Visiting hours are over.", "They took her purse away. Twice."};

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont world;
    private Save save;
    private Sfx sfx;
    private Ui ui;
    private View view;
    private StreetView streetView;
    private final Art.Pose pose = new Art.Pose();
    private final Vector3 touch = new Vector3();
    private Screen screen = Screen.TITLE, settingsFrom = Screen.TITLE;
    private Run run;
    private Bot bot;
    private boolean demo, pressed, held, swiped, newBest, asking, counted;
    private int finger = -1, countTick;
    private float bank, clock, since, downAt, flickX, flickY, flickAt, freeze, barShown, streetShake, red, lastTick;
    private String line = "";
    private Grandma unlocked;
    private final String[] popText = new String[6];
    private final float[] pops = new float[6 * 3];
    private int nextPop;

    @Override public void create() {
        shapes = new ShapeRenderer(30000);
        batch = new SpriteBatch();
        save = new Save();
        save.everything = everything;
        if (grandma >= 0) save.who = grandma;
        sfx = new Sfx(save);
        ui = new Ui(shapes, batch);
        ui.sfx = sfx;
        FreeTypeFontGenerator g = new FreeTypeFontGenerator(Gdx.files.internal("fonts/LilitaOne-Regular.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = 64; p.minFilter = p.magFilter = Texture.TextureFilter.Linear;
        world = g.generateFont(p);
        world.setUseIntegerPositions(false);
        g.dispose();
        view = new View(shapes, batch, world);
        streetView = new StreetView(shapes, view.art);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new Touch());
        if (solo) play(); else demo();
        if (openScene != null) run.jumpTo(openScene.equals("street") ? Run.STREET : openScene.equals("zip") ? Run.ZIP : Run.BOSS_FIGHT);
        if (openScreen != null) {
            screen = Screen.valueOf(openScreen);
            if (screen == Screen.RESULTS) { unlocked = Grandma.MABEL; run.caught = true; line = NET_LINES[1]; newBest = true; }
        }
    }

    private Grandma who() { return Grandma.values()[save.who]; }
    private void go(Screen to) { screen = to; since = 0; asking = false; ui.settle(); }

    /** The bot plays behind the menus. */
    private void demo() {
        demo = true;
        start(Chunks.WARM_UP, Grandma.values()[MathUtils.random(2)]);
        bot = new Bot(.03f, .05f, MathUtils.random(1000));
        go(Screen.TITLE);
    }
    private void play() {
        demo = false;
        start(save.taught || skipLessons || startAt > 0 ? Chunks.WARM_UP : Chunks.LESSONS, who());
        run.energy = startEnergy;
        bot = autoplay ? new Bot(0, 0, 1) : null;
        go(Screen.PLAY);
    }
    private void start(Chunks.Chunk[] script, Grandma g) {
        run = new Run(seed != 0 ? seed : System.nanoTime(), startAt, script, g);
        view.reset(run);
        bank = freeze = red = streetShake = 0; barShown = run.energy / Run.FULL;
        pressed = held = swiped = false; finger = -1;
        java.util.Arrays.fill(pops, 0);
    }

    // ---------------------------------------------------------------- touch
    private final class Touch extends InputAdapter {
        @Override public boolean touchDown(int x, int y, int pointer, int button) {
            if (screen != Screen.PLAY) { if (pointer == 0) ui.press(x, y); return true; }
            float tx = ui.toX(x, y), ty = ui.toY(x, y);
            if (tx > ui.right - 76 && ty > Ui.H - 84) { stop(); return true; }
            if (bot != null) return true;
            finger = pointer; downAt = flickAt = clock; flickX = x; flickY = y; swiped = false;
            if (run.moment != null) yarn(x, y);
            else if (run.scene == Run.STREET) run.street.fire();
            else if (save.twoThumbs && tx > ui.w / 2) { run.swing(false); finger = -1; }
            else pressed = held = true;
            return true;
        }
        /** A quick move to the right swings the purse. Works at the start of a touch or in the middle of a hold. */
        @Override public boolean touchDragged(int x, int y, int pointer) {
            if (screen != Screen.PLAY) { if (pointer == 0) ui.drag(x, y); return true; }
            if (bot != null) return true;
            if (run.moment != null) { if (finger < 0) finger = pointer; if (pointer == finger) yarn(x, y); return true; }
            if (pointer != finger) return true;
            if (clock - flickAt > .12f) { flickX = x; flickY = y; flickAt = clock; } // too slow to be a swipe
            float dx = x - flickX, far = Gdx.graphics.getHeight() * .055f;
            if (run.scene == Run.STREET) {
                if (Math.abs(dx) > far && Math.abs(dx) > Math.abs(y - flickY)) {
                    run.street.steer(dx > 0 ? 1 : -1);
                    flickX = x + dx * .6f; flickY = y; flickAt = clock + .05f; // one lane a swipe, but back and forth without lifting is fine
                }
                return true;
            }
            if (save.twoThumbs || swiped) return true;
            if (dx > far && dx > Math.abs(y - flickY)) {
                swiped = true;
                boolean fresh = clock - downAt < Run.UNDO;
                if (fresh) pressed = held = false;
                run.swing(fresh);
            }
            return true;
        }
        @Override public boolean touchUp(int x, int y, int pointer, int button) {
            if (screen != Screen.PLAY) { if (pointer == 0) ui.release(x, y); return true; }
            if (pointer == finger) { if (run.moment != null && bot == null) run.moment.lift(); held = false; finger = -1; }
            return true;
        }
        @Override public boolean touchCancelled(int x, int y, int pointer, int button) { return touchUp(x, y, pointer, button); }
        @Override public boolean keyDown(int key) {
            if (key == Input.Keys.BACK || key == Input.Keys.ESCAPE) { back(); return true; }
            if (screen != Screen.PLAY || bot != null) return false;
            if (run.scene == Run.STREET) {
                if (key == Input.Keys.LEFT || key == Input.Keys.A) run.street.steer(-1);
                if (key == Input.Keys.RIGHT || key == Input.Keys.D) run.street.steer(1);
                if (key == Input.Keys.SPACE) run.street.fire();
                return true;
            }
            if (key == Input.Keys.F) run.swing(false);
            if (key == Input.Keys.SPACE) pressed = held = true;
            return true;
        }
        @Override public boolean keyUp(int key) { if (key == Input.Keys.SPACE) held = false; return true; }
    }
    /** Screen place to metres from her feet. */
    private void yarn(int x, int y) {
        view.cam.unproject(touch.set(x, y, 0));
        int n = run.moment.hits.size();
        run.moment.draw(touch.x - run.body.x, touch.y - run.body.y);
        if (run.moment != null && run.moment.hits.size() > n) { sfx.play("candy", .9f, 0); buzz(15); }
    }
    private void stop() {
        if (screen != Screen.PLAY) return;
        held = pressed = false; finger = -1;
        sfx.play("ui_back");
        go(Screen.PAUSE);
    }
    private void back() {
        sfx.play("ui_back");
        if (asking) { asking = false; ui.settle(); return; }
        switch (screen) {
            case PLAY: stop(); break;
            case PAUSE: case COUNT: if (screen == Screen.PAUSE) resumeRun(); else go(Screen.PAUSE); break;
            case SETTINGS: save.store(); go(settingsFrom); break;
            case RESULTS: demo(); break;
            case TITLE: Gdx.app.exit(); break;
            default: go(Screen.TITLE);
        }
    }
    private void resumeRun() { countTick = 4; go(Screen.COUNT); }

    // ---------------------------------------------------------------- loop
    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), .1f);
        if (shotFile != null) dt = 1 / 60f; // screenshots don't depend on how fast this PC is
        clock += dt; since += dt;
        boolean moving = screen == Screen.PLAY || demo;
        if (moving && freeze > 0) freeze -= dt; // a hit stops time for a blink
        else if (moving) tick(dt);
        view.calmCamera = save.calm; view.noWords = demo;
        ui.resize();
        sound(dt);

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(INK.r, INK.g, INK.b, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        float alpha = moving ? Math.min(1, bank / Run.DT) : 1, vdt = moving ? dt : 0;
        if (run.scene == Run.STREET) {
            streetShake = Math.max(0, streetShake - vdt * 2.2f);
            ui.cam.position.set(ui.w / 2 + shake(), Ui.H / 2 + shake(), 0);
            ui.cam.update();
            shapes.setProjectionMatrix(ui.cam.combined);
            streetView.draw(run, alpha, ui.w, streetShake);
            ui.resize();
        } else view.draw(run, alpha, vdt, Gdx.graphics.getWidth() / (float) Math.max(1, Gdx.graphics.getHeight()), !demo && screen == Screen.PLAY, save.twoThumbs);

        ui.begin(dt);
        red = Math.max(0, red - vdt * 2.5f);
        if (red > 0) { shapes.setColor(RED.r, RED.g, RED.b, red * (save.calm ? .12f : .3f)); shapes.rect(0, 0, ui.w, Ui.H); }
        iris(run.iris());
        switch (screen) {
            case TITLE: title(); break;
            case GRANDMAS: grandmas(); break;
            case HOW_TO: howTo(); break;
            case SETTINGS: settings(); break;
            case PLAY: hud(vdt); break;
            case PAUSE: paused(); break;
            case COUNT: count(); break;
            case RESULTS: results(); break;
        }
        ui.end();

        if (shotFile != null && clock >= shotTime) {
            Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), p, 6, true);
            Gdx.app.exit();
            shotFile = null;
        }
    }
    private float shake() { return save.calm ? 0 : MathUtils.random(-12f, 12f) * streetShake; }

    private void tick(float dt) {
        bank += dt * run.pace();
        while (bank >= Run.DT) {
            bank -= Run.DT;
            Run now = run;
            if (bot != null) {
                bot.think(run); pressed = bot.pressed; held = bot.held;
                if (bot.swing) run.swing(false);
                if (bot.steer != 0) run.street.steer(bot.steer);
                if (bot.fire) run.street.fire();
            }
            if (run.moment != null || run.scene == Run.STREET) { pressed = held = false; swiped = true; } // a finger already down doesn't jump afterwards
            run.step(pressed, held);
            pressed = false;
            for (Run.Event e : now.events) happened(e);
            now.events.clear();
            if (run != now || (screen != Screen.PLAY && !demo)) return;
        }
        if (run.scene == Run.STREET) for (int i = 0; i < popText.length; i++) if (pops[i * 3 + 2] > 0) { pops[i * 3 + 2] -= dt * 1.4f; pops[i * 3 + 1] += dt * 60; }
    }

    private void happened(Run.Event e) {
        boolean street = run.scene == Run.STREET;
        if (!street || e.type == Run.NETTED) view.event(e);
        if (bot != null && (e.type == Run.LANDED || e.type == Run.VAULTED)) bot.landed();
        switch (e.type) {
            case Run.JUMPED: hear("jump", .7f, .04f); break;
            case Run.DOUBLED: hear("double", .7f, .04f); break;
            case Run.HOPPED: hear("jump", .6f, .04f); break;
            case Run.LANDED: case Run.VAULTED: hear("land", .6f, .08f); break;
            case Run.BOARDED: hear("board", .7f, .05f); break;
            case Run.BONKED: hear("bump", 1, 0); buzz(70); break;
            case Run.SWUNG: hear("swing", .8f, .06f); break;
            case Run.WHACKED: hear("whack", 1, .08f); freeze = .05f; buzz(25); if (street) pop("SMACK!", e); break;
            case Run.CLANGED: hear("clang", .8f, .05f); if (street) pop("CLANK!", e); break;
            case Run.BUMPED: hear("bump", 1, .04f); buzz(70); break;
            case Run.ATE: hear("candy", .6f, .05f); break;
            case Run.READY: hear("ready", .9f, 0); break;
            case Run.MOMENT: hear("moment", 1, 0); buzz(120); lastTick = 0; break;
            case Run.STRUCK: hear("strike", 1, .08f); buzz(25); break;
            case Run.PERFECT: hear("perfect", 1, 0); break;
            case Run.ZIPPED: hear("zip", .9f, 0); break;
            case Run.FIRED: hear("dentures", .7f, .06f); break;
            case Run.SPLAT: hear("splat", .8f, .08f); pop("+3", e); break;
            case Run.CRASHED: hear("crash", 1, .04f); buzz(80); streetShake = .8f; red = 1; pop("OOF!", e); break;
            case Run.LATCHED: hear("latch", .9f, 0); buzz(60); break;
            case Run.SHOOK: hear("shook", .9f, 0); pop("GET OFF!", e); break;
            case Run.LANE: hear("lane", .8f, .08f); break;
            case Run.RAMPED: hear("ramp", .8f, .04f); break;
            case Run.LAUNCHED: hear("launch", .9f, 0); break;
            case Run.CAKE_UP: hear("cake_up", .9f, 0); break;
            case Run.BINGO_UP: hear("bingo_up", .9f, 0); break;
            case Run.RETURNED: hear("return", 1, .04f); freeze = .05f; buzz(30); break;
            case Run.BOSS_HIT: hear("boss_hit", 1, .05f); break;
            case Run.BOSS_DOWN: hear("boss_down", 1, 0); buzz(200); break;
            case Run.NETTED: hear("caught", 1, 0); buzz(150); break;
            case Run.SCENE: java.util.Arrays.fill(pops, 0); if (run.scene == Run.ROOF) view.reset(run); if (run.scene == Run.BOSS_FIGHT) view.reset(run.boss.stage); break;
            case Run.FELL: hear("fell", .9f, 0); ended(); break;
            case Run.CAUGHT: ended(); break;
        }
    }
    private void hear(String name, float volume, float spread) { if (!demo) sfx.play(name, volume, spread); }
    private void buzz(int ms) { if (bot == null && save.vibrate) Gdx.input.vibrate(ms); }
    private void pop(String t, Run.Event e) {
        popText[nextPop] = t;
        pops[nextPop * 3] = streetView.laneX(run.street, e.x, e.y); pops[nextPop * 3 + 1] = streetView.placeY(2.6f, e.y); pops[nextPop * 3 + 2] = 1;
        nextPop = (nextPop + 1) % popText.length;
    }

    private void sound(float dt) {
        int song = 0;
        float duck = .8f, near = 0;
        if (!demo && screen != Screen.RESULTS) {
            song = run.scene == Run.STREET || run.scene == Run.ZIP ? 2 : run.scene == Run.BOSS_FIGHT || run.scene == Run.TO_BOSS ? 3 : 1;
            duck = run.moment != null ? .35f : run.caught ? .3f : 1;
            if (screen != Screen.PLAY) duck = .3f;
            else near = run.caught ? 1 : MathUtils.clamp(1 - run.energy / Run.CHOPPER_AT, 0, 1);
        }
        sfx.update(dt, song, duck, near);
        Moment m = run.moment;
        if (!demo && screen == Screen.PLAY && m != null && m.phase == Moment.DRAW && clock - lastTick > (m.drawLeft() < .35f ? .2f : .45f)) { lastTick = clock; hear("tick", .8f, 0); }
    }

    private void ended() {
        if (demo) { demo2(); return; }
        line = (run.caught ? NET_LINES : FALL_LINES)[MathUtils.random(run.caught ? NET_LINES.length - 1 : FALL_LINES.length - 1)];
        record();
        go(Screen.RESULTS);
    }
    /** The bot lost behind a menu: start it again without leaving the menu. */
    private void demo2() { Screen was = screen; float s = since; demo(); screen = was; since = s; }
    /** Adds this run to the totals. Also when you quit partway, so nothing is lost. */
    private void record() {
        newBest = false; unlocked = null;
        if (bot != null) return;
        boolean[] had = new boolean[3];
        for (Grandma g : Grandma.values()) had[g.ordinal()] = save.open(g);
        save.whacks += run.whacks; save.bosses += run.bosses; save.runs++;
        if (run.metres() > save.best) { save.best = run.metres(); newBest = true; }
        if (run.metres() > 135) save.taught = true;
        for (Grandma g : Grandma.values()) if (!had[g.ordinal()] && save.open(g)) unlocked = g;
        save.store();
        if (unlocked != null) sfx.play("unlock");
    }

    // ---------------------------------------------------------------- screens
    private void iris(float closed) {
        if (closed <= 0) return;
        float r = (1 - closed) * ui.w * .62f, cx = ui.w / 2, cy = Ui.H / 2, far = ui.w;
        shapes.setColor(INK);
        for (int i = 0; i < 48; i++) {
            float a = i * 7.5f, b = a + 7.7f, ax = MathUtils.cosDeg(a), ay = MathUtils.sinDeg(a), bx = MathUtils.cosDeg(b), by = MathUtils.sinDeg(b);
            shapes.triangle(cx + ax * r, cy + ay * r, cx + ax * far, cy + ay * far, cx + bx * far, cy + by * far);
            shapes.triangle(cx + ax * r, cy + ay * r, cx + bx * far, cy + by * far, cx + bx * r, cy + by * r);
        }
    }

    private void hud(float dt) {
        ui.text(ui.mid, run.metres() + " m", ui.left, Ui.H - 22, 0, CREAM);
        float px = ui.right - 44, py = Ui.H - 62;
        ui.round(px - 4, py - 4, 52, 52, 14, INK); ui.round(px, py, 44, 44, 11, CREAM);
        shapes.setColor(INK); shapes.rect(px + 12, py + 11, 7, 22); shapes.rect(px + 25, py + 11, 7, 22);
        Moment m = run.moment;
        float cx = ui.w / 2;
        if (m == null) energyBar(cx - 150, dt); else if (m.phase == Moment.DRAW) {
            ui.round(cx - 214, Ui.H - 52, 428, 20, 10, INK);
            float w = 420 * m.drawLeft(); if (w > 8) ui.round(cx - w / 2, Ui.H - 48, w, 12, 6, m.drawLeft() < .3f ? RED : YELLOW);
        }
        if (m != null) {
            if (m.phase == Moment.INTRO) ui.text(ui.big, "SENIOR MOMENT!", cx, Ui.H - 40, 1, YELLOW);
            if (m.phase == Moment.DRAW && m.line.isEmpty()) ui.text(ui.small, "Draw one line of yarn through them. Don't run out!", cx, 62, 1, Color.WHITE);
            if (m.phase == Moment.DRAW && m.yarnLeft <= 0) ui.text(ui.small, "Out of yarn! Let go.", cx, 62, 1, YELLOW);
            if (m.phase == Moment.OUT) ui.text(ui.big, m.perfect() ? "PERFECT!" : m.hits.isEmpty() ? "SHE FORGOT." : m.hits.size() + " OF " + m.leapers.size(), cx, Ui.H - 40, 1, YELLOW);
            return;
        }
        if (run.ready && run.scene == Run.ROOF) ui.text(ui.small, "SENIOR MOMENT COMING...", cx, Ui.H - 70, 1, YELLOW);
        if (run.scene == Run.STREET) {
            Street t = run.street;
            if (t.clinging) { if (clock % .4f < .28f) ui.text(ui.mid, "SWIPE BACK AND FORTH! " + (Street.SHAKES - t.shakes), cx, Ui.H - 98, 1, YELLOW); }
            else if (t.time > .4f && t.time < 4 && run.streets <= 2) ui.text(ui.small, "SWIPE to change lanes.  TAP to fire dentures.", cx, Ui.H - 100, 1, Color.WHITE);
            for (int i = 0; i < popText.length; i++) if (pops[i * 3 + 2] > 0) ui.text(ui.mid, popText[i], pops[i * 3], pops[i * 3 + 1], 1, YELLOW, Math.min(1, pops[i * 3 + 2] * 3));
            float done = MathUtils.clamp(t.dist / t.length, 0, 1);
            ui.round(cx - 104, Ui.H - 82, 208, 13, 6, INK); ui.round(cx - 100, Ui.H - 78.5f, Math.max(8, 200 * done), 6, 3, YELLOW);
        }
        Boss b = run.boss;
        if (b != null) {
            for (int i = 0; i < b.full; i++) {
                float x = cx + (i - (b.full - 1) / 2f) * 34, y = Ui.H - 84;
                heart(x, y, 12, i < b.hp ? PINK : UNLIT);
            }
            if (b.time < Boss.INTRO) {
                blend(); shapes.setColor(INK.r, INK.g, INK.b, .75f); shapes.rect(0, 28, ui.w, 124);
                ui.text(ui.big, "THE ACTIVITIES DIRECTOR", cx, 136, 1, YELLOW);
                ui.text(ui.small, "Jump the bingo balls. Knock the cakes back at her.", cx, 66, 1, Color.WHITE);
            }
            if (b.beatenAt >= 0) ui.text(ui.big, "ACTIVITY CANCELLED!", cx, 400, 1, YELLOW);
        }
    }
    private void heart(float x, float y, float r, Color c) {
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? 3.5f : 0;
            shapes.setColor(pass == 0 ? INK : c);
            shapes.circle(x - r * .5f, y + r * .3f, r * .58f + o, 16); shapes.circle(x + r * .5f, y + r * .3f, r * .58f + o, 16);
            shapes.triangle(x - r * 1.03f - o, y + r * .08f, x + r * 1.03f + o, y + r * .08f, x, y - r - o * 1.3f);
        }
    }
    private void energyBar(float x, float dt) {
        float y = Ui.H - 56, w = 300, h = 24, e = MathUtils.clamp(run.energy / Run.FULL, 0, 1);
        barShown += (e - barShown) * Math.min(1, dt * 7);
        boolean low = run.energy < Run.CHOPPER_AT;
        if (low && clock % .4f < .2f) ui.round(x - 8, y - 8, w + 16, h + 16, 18, RED);
        if (run.ready && clock % .3f < .15f) ui.round(x - 8, y - 8, w + 16, h + 16, 18, YELLOW);
        ui.round(x - 4, y - 4, w + 8, h + 8, 15, INK);
        if (Math.max(barShown, e) > .03f) ui.round(x, y, w * Math.max(barShown, e), h, 11, CREAM); // shows what was just lost
        if (e > .03f) ui.round(x, y, w * e, h, 11, low ? RED : GREEN);
        view.art.candy(x - 22, y + h / 2, 30, 0);
    }

    private void figure(Grandma g, float x, float y, float size, boolean locked) {
        pose.kind = Art.RUN; pose.still = true; pose.time = clock; pose.legs = 0; pose.size = size; pose.squash = MathUtils.sin(clock * 3 + g.ordinal()) * .12f; pose.swing = -1; pose.lean = 0; pose.vy = 0;
        view.art.grandma(g, x, y, pose);
        if (locked) { blend(); shapes.setColor(INK.r, INK.g, INK.b, .78f); shapes.rect(x - size * 1.1f, y - size * .12f, size * 2.1f, size * 2.45f); }
    }

    private void title() {
        blend();
        shapes.rect(ui.w * .42f, 0, ui.w * .58f, Ui.H, new Color(INK.r, INK.g, INK.b, 0), new Color(INK.r, INK.g, INK.b, .9f), new Color(INK.r, INK.g, INK.b, .9f), new Color(INK.r, INK.g, INK.b, 0));
        shapes.setColor(INK.r, INK.g, INK.b, .35f); shapes.rect(0, 0, ui.w, Ui.H);
        float bob = save.calm ? 0 : MathUtils.sin(clock * 1.6f) * 4, lx = ui.left + 14;
        ui.text(ui.mid, "THE", lx, 506 + bob, 0, CREAM);
        ui.text(ui.big, "SHAWLSHANK", lx, 468 + bob, 0, YELLOW);
        ui.text(ui.big, "REDEMPTION", lx, 402 + bob, 0, YELLOW);
        // a loose end of yarn under the name
        for (int pass = 0; pass < 2; pass++) { shapes.setColor(pass == 0 ? INK : PINK); float t = pass == 0 ? 9 : 5;
            for (int i = 0; i < 40; i++) { float a = lx + i * 9, b = a + 9; shapes.rectLine(a, 328 + bob + MathUtils.sin(i * .5f + clock * 2) * 5, b, 328 + bob + MathUtils.sin(i * .5f + .5f + clock * 2) * 5, t); } 
            shapes.circle(lx + 376, 330 + bob, pass == 0 ? 20 : 17, 24); }
        if (save.best > 0) ui.text(ui.small, "Best: " + save.best + " m", lx, 70, 0, CREAM);
        float w = 320, x = ui.right - w;
        if (ui.button("PLAY", x, 392, w, 96, Ui.MAIN)) { play(); return; }
        if (ui.button("GRANDMAS", x, 304, w, 62, Ui.PLAIN)) go(Screen.GRANDMAS);
        if (ui.button("HOW TO PLAY", x, 222, w, 62, Ui.PLAIN)) go(Screen.HOW_TO);
        if (ui.button("SETTINGS", x, 140, w, 62, Ui.PLAIN)) { settingsFrom = Screen.TITLE; go(Screen.SETTINGS); }
        if (ui.button(save.music ? "MUSIC: ON" : "MUSIC: OFF", x, 58, w, 62, Ui.PLAIN)) { save.music = !save.music; save.store(); }
    }

    private void header(String t) {
        ui.dim(.72f);
        ui.text(ui.mid, t, ui.w / 2, 512, 1, YELLOW);
        if (ui.button("BACK", ui.left, 468, 130, 54, Ui.PLAIN)) back();
    }

    private void grandmas() {
        header("PICK A GRANDMA");
        float w = Math.min(330, (ui.right - ui.left - 48) / 3), gap = 24, x = ui.w / 2 - (w * 3 + gap * 2) / 2, y = 34, h = 408;
        for (Grandma g : Grandma.values()) {
            boolean open = save.open(g), on = save.who == g.ordinal();
            ui.panel(x, y, w, h, on ? YELLOW : CREAM);
            ui.round(x + 24, y + 196, w - 48, 190, 14, on ? DUSK : PURPLE);
            figure(g, x + w / 2, y + 206, 74, false);
            ui.text(ui.mid, g.title.toUpperCase(), x + w / 2, y + 184, 1, INK);
            ui.text(ui.tiny, g.line, x + w / 2, y + 146, 1, INK);
            wrap(g.perk, x + w / 2, y + 120, w - 40);
            if (!open) {
                blend(); shapes.setColor(INK.r, INK.g, INK.b, .0f);
                ui.flush();
                ui.round(x + 24, y + 196, w - 48, 190, 14, new Color(INK.r, INK.g, INK.b, .72f));
                padlock(x + w / 2, y + 285);
                ui.round(x + 22, y + 20, w - 44, 50, 12, UNLIT);
                ui.text(ui.tiny, g.howTo(save.whacks), x + w / 2, y + 52, 1, CREAM);
                if (ui.tapped(x, y, w, h)) sfx.play("ui_error");
            } else if (on) ui.text(ui.small, "PICKED", x + w / 2, y + 56, 1, INK);
            else if (ui.button("PICK", x + 30, y + 24, w - 60, 48, Ui.PLAIN)) { save.who = g.ordinal(); save.store(); }
            x += w + gap;
        }
    }
    private void wrap(String t, float x, float y, float w) {
        StringBuilder row = new StringBuilder();
        for (String word : t.split(" ")) {
            if (row.length() > 0 && ui.width(ui.tiny, row + " " + word) > w) { ui.text(ui.tiny, row.toString(), x, y, 1, INK); y -= 23; row.setLength(0); }
            if (row.length() > 0) row.append(' ');
            row.append(word);
        }
        ui.text(ui.tiny, row.toString(), x, y, 1, INK);
    }
    private void padlock(float x, float y) {
        shapes.setColor(CREAM); shapes.arc(x, y + 16, 22, 0, 180, 20); shapes.rect(x - 22, y, 44, 18);
        shapes.setColor(UNLIT); shapes.arc(x, y + 16, 13, 0, 180, 20); shapes.rect(x - 13, y, 26, 18);
        ui.round(x - 32, y - 40, 64, 48, 8, YELLOW); shapes.setColor(INK); shapes.circle(x, y - 13, 7, 16); shapes.rect(x - 3, y - 28, 6, 14);
    }

    private void howTo() {
        header("HOW TO PLAY");
        String[] head = {"TAP", save.twoThumbs ? "TAP RIGHT SIDE" : "SWIPE RIGHT", "CANDY", "YARN", "SCOOTER", "THE DIRECTOR"};
        String[] body = {"Jump. Hold to go higher. Tap again in the air. Hold by a billboard to run on it.", "Swing at orderlies. Jump the meal carts, they just clang.",
            "Energy always drains. Candy and hits refill it. Run out and the helicopter gets you.", "Fill the bar, then draw one line through everyone. Don't run out of yarn.",
            "Swipe to change lanes, tap to fire dentures. Shake off anyone who grabs on.", "Jump the bingo balls. Knock the cakes back at her."};
        float w = (ui.right - ui.left - 40) / 3, h = 192;
        for (int i = 0; i < 6; i++) {
            float x = ui.left + (i % 3) * (w + 20), y = i < 3 ? 250 : 30, cx = x + 62, cy = y + h - 106;
            ui.panel(x, y, w, h, CREAM);
            ui.round(x + 20, y + 62, 88, 108, 12, i % 2 == 0 ? PURPLE : TEAL);
            Art a = view.art;
            if (i == 0) { pose.kind = Art.AIR; pose.vy = 8; pose.still = false; pose.time = clock; pose.size = 36; pose.swing = -1; pose.squash = 0; pose.lean = 0; a.grandma(who(), cx + 4, cy - 12 + Math.abs(MathUtils.sin(clock * 3)) * 14, pose); }
            if (i == 1) { a.at(cx + 6, cy - 36, 42, MathUtils.sin(clock * 4) * 12); a.orderly(.2f, true); }
            if (i == 2) for (int c = 0; c < 3; c++) a.candy(cx + 2, cy - 24 + c * 34, 44, c);
            if (i == 3) { shapes.setColor(INK); shapes.circle(cx + 2, cy + 10, 33, 30); shapes.setColor(PINK); shapes.circle(cx + 2, cy + 10, 29, 30); shapes.setColor(LIP); for (int c = -2; c <= 2; c++) shapes.rectLine(cx - 18, cy + 4 + c * 9, cx + 22, cy + 16 + c * 9, 2.5f); }
            if (i == 4) a.scooter(who(), cx + 2, cy - 32, 36, MathUtils.sin(clock * 2) * 8, clock, false);
            if (i == 5) { a.at(cx + 2, cy - 36, 24, 0); a.director(clock, (int) clock % 2, false, false); }
            ui.text(ui.small, head[i], x + 124, y + h - 22, 0, INK);
            left(body[i], x + 124, y + h - 58, w - 142);
        }
    }
    private void left(String t, float x, float y, float w) {
        StringBuilder row = new StringBuilder();
        for (String word : t.split(" ")) {
            if (row.length() > 0 && ui.width(ui.tiny, row + " " + word) > w) { ui.text(ui.tiny, row.toString(), x, y, 0, UNLIT); y -= 23; row.setLength(0); }
            if (row.length() > 0) row.append(' ');
            row.append(word);
        }
        ui.text(ui.tiny, row.toString(), x, y, 0, UNLIT);
    }

    private void settings() {
        header("SETTINGS");
        float w = Math.min(500, (ui.right - ui.left - 30) / 2), x1 = ui.w / 2 - w - 15, x2 = ui.w / 2 + 15, in = 28;
        boolean live = !asking;
        ui.panel(x1, 34, w, 408, CREAM); ui.panel(x2, 34, w, 408, CREAM);
        float x = x1 + in, iw = w - in * 2;
        if (ui.toggle("Music", x, 372, iw, save.music) && live) save.music = !save.music;
        float v = ui.slider(x + 14, 322, iw - 28, save.musicVolume, live && save.music); if (v != save.musicVolume) save.musicVolume = v;
        if (ui.toggle("Sound effects", x, 250, iw, save.sound) && live) save.sound = !save.sound;
        v = ui.slider(x + 14, 200, iw - 28, save.soundVolume, live && save.sound); if (v != save.soundVolume) save.soundVolume = v;
        if (ui.toggle("Vibration", x, 126, iw, save.vibrate) && live) { save.vibrate = !save.vibrate; if (save.vibrate) Gdx.input.vibrate(40); }
        if (ui.toggle("Less shaking and flashing", x, 62, iw, save.calm) && live) save.calm = !save.calm;
        x = x2 + in;
        ui.text(ui.small, "Swing your purse by", x, 416, 0, INK);
        float half = (iw - 16) / 2;
        if (ui.button("SWIPING", x, 324, half, 54, save.twoThumbs ? Ui.PLAIN : Ui.MAIN) && live) save.twoThumbs = false;
        if (ui.button("RIGHT THUMB", x + half + 16, 324, half, 54, save.twoThumbs ? Ui.MAIN : Ui.PLAIN) && live) save.twoThumbs = true;
        ui.text(ui.tiny, save.twoThumbs ? "Left half jumps, right half swings." : "One thumb: tap to jump, swipe right to swing.", x, 300, 0, UNLIT);
        if (ui.button(save.taught ? "SHOW THE LESSONS AGAIN" : "LESSONS WILL SHOW", x, 196, iw, 54, Ui.PLAIN) && live) save.taught = false;
        if (ui.button("RESET PROGRESS", x, 112, iw, 54, Ui.DANGER) && live) { asking = true; ui.settle(); }
        ui.text(ui.tiny, "Best distance and unlocked grandmas.", x, 92, 0, UNLIT);
        if (!asking) return;
        ui.flush();
        ui.dim(.65f);
        float pw = 560, px = ui.w / 2 - pw / 2;
        ui.panel(px, 150, pw, 240, CREAM);
        ui.text(ui.mid, "Erase your progress?", ui.w / 2, 356, 1, INK);
        ui.text(ui.tiny, "Your best distance and unlocked grandmas", ui.w / 2, 306, 1, UNLIT);
        ui.text(ui.tiny, "will be gone for good.", ui.w / 2, 282, 1, UNLIT);
        if (ui.button("KEEP IT", px + 30, 180, pw / 2 - 45, 64, Ui.MAIN)) { asking = false; ui.settle(); }
        if (ui.button("ERASE", px + pw / 2 + 15, 180, pw / 2 - 45, 64, Ui.DANGER)) { save.wipe(); asking = false; ui.settle(); }
    }

    private void paused() {
        ui.dim(.6f);
        float w = 380, x = ui.w / 2 - w / 2;
        ui.panel(x - 30, 30, w + 60, 480, CREAM);
        ui.text(ui.mid, "PAUSED", ui.w / 2, 488, 1, INK);
        ui.text(ui.tiny, run.metres() + " m    " + run.whacks + " orderlies    " + run.sweets + " candy", ui.w / 2, 446, 1, UNLIT);
        if (ui.button("KEEP RUNNING", x, 330, w, 78, Ui.MAIN)) { resumeRun(); return; }
        if (ui.button("START OVER", x, 240, w, 60, Ui.PLAIN)) { record(); play(); return; }
        if (ui.button("SETTINGS", x, 155, w, 60, Ui.PLAIN)) { settingsFrom = Screen.PAUSE; go(Screen.SETTINGS); return; }
        if (ui.button("QUIT TO TITLE", x, 70, w, 60, Ui.PLAIN)) { record(); demo(); }
    }
    private void count() {
        ui.dim(.3f);
        int n = 3 - (int) (since / .55f);
        if (n != countTick) { countTick = n; sfx.play(n > 0 ? "count" : "go"); }
        if (n <= 0) { go(Screen.PLAY); flickAt = clock; return; }
        ui.text(ui.big, "" + n, ui.w / 2, 310, 1, YELLOW);
    }

    private void results() {
        ui.dim(.62f);
        float w = 640, x = ui.w / 2 - w / 2 + (unlocked != null ? -130 : 0);
        ui.panel(x, 130, w, 382, CREAM);
        ui.text(ui.mid, run.caught ? "CAUGHT!" : "SPLAT!", x + w / 2, 486, 1, run.caught ? RED : PURPLE);
        ui.text(ui.small, line, x + w / 2, 440, 1, UNLIT);
        float up = Math.min(1, since / .8f); up = 1 - (1 - up) * (1 - up);
        ui.text(ui.big, Math.round(run.metres() * up) + " m", x + w / 2, 398, 1, INK);
        ui.text(ui.small, newBest ? "NEW BEST!" : "Best: " + save.best + " m", x + w / 2, 328, 1, newBest ? RED : UNLIT);
        String[] name = {"Orderlies", "Candy", "Senior Moments", "Bosses"};
        int[] n = {run.whacks, run.sweets, run.moments, run.bosses};
        for (int i = 0; i < 4; i++) {
            float bw = (w - 80) / 4, bx = x + 28 + i * (bw + 8);
            ui.round(bx, 158, bw, 116, 12, LIP);
            ui.text(ui.mid, "" + n[i], bx + bw / 2, 254, 1, INK);
            ui.text(ui.tiny, name[i].startsWith("Senior") ? "Moments" : name[i], bx + bw / 2, 198, 1, UNLIT);
        }
        if (unlocked != null) {
            float ux = x + w + 24;
            ui.panel(ux, 130, 240, 382, YELLOW);
            ui.text(ui.small, "NEW GRANDMA!", ux + 120, 486, 1, INK);
            ui.round(ux + 24, 214, 192, 222, 14, DUSK);
            figure(unlocked, ux + 124, 226, 84, false);
            ui.text(ui.mid, unlocked.title.toUpperCase(), ux + 120, 196, 1, INK);
        }
        float bw = 280, gap = 22, bx = ui.w / 2 - (bw * 3 + gap * 2) / 2;
        if (since < .4f) { ui.button("RUN AGAIN", bx, 34, bw, 74, Ui.MAIN); ui.button("GRANDMAS", bx + bw + gap, 34, bw, 74, Ui.PLAIN); ui.button("TITLE", bx + 2 * (bw + gap), 34, bw, 74, Ui.PLAIN); return; }
        if (ui.button("RUN AGAIN", bx, 34, bw, 74, Ui.MAIN)) { play(); return; }
        if (ui.button("GRANDMAS", bx + bw + gap, 34, bw, 74, Ui.PLAIN)) { demo(); go(Screen.GRANDMAS); return; }
        if (ui.button("TITLE", bx + 2 * (bw + gap), 34, bw, 74, Ui.PLAIN)) demo();
    }

    @Override public void pause() { if (shotFile == null) { stop(); if (screen == Screen.COUNT) go(Screen.PAUSE); save.store(); } }
    @Override public void dispose() { shapes.dispose(); batch.dispose(); world.dispose(); ui.dispose(); sfx.dispose(); }
}
