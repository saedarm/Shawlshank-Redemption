package com.saedarm.shawlshank;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/** Plays sounds and fades between songs. If the device has no audio it stays quiet instead of crashing. */
final class Sfx {
    static final String[] SONGS = {"menu", "roof", "street", "boss"};
    private static final String[] NAMES = {"jump", "double", "land", "board", "swing", "whack", "clang", "bump", "candy", "ready", "moment", "tick", "yarn",
        "strike", "perfect", "fell", "caught", "chopper", "zip", "dentures", "splat", "crash", "latch", "shook", "lane", "ramp", "launch", "cake_up",
        "bingo_up", "return", "boss_hit", "boss_down", "unlock", "count", "go", "ui_select", "ui_back", "ui_error", "ui_slider"};
    private final Save save;
    private final Map<String, Sound> sounds = new HashMap<>();
    private final Map<String, Float> last = new HashMap<>();
    private final Music[] songs = new Music[SONGS.length];
    private final float[] level = new float[SONGS.length];
    private long chopper = -1;
    private float clock;

    Sfx(Save save) {
        this.save = save;
        for (String n : NAMES) try { sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav"))); } catch (RuntimeException e) { Gdx.app.log("sfx", "no " + n); }
        for (int i = 0; i < songs.length; i++) try {
            songs[i] = Gdx.audio.newMusic(Gdx.files.internal("music/" + SONGS[i] + ".ogg"));
            songs[i].setLooping(true);
        } catch (RuntimeException e) { Gdx.app.log("music", "no " + SONGS[i]); }
    }
    void play(String name) { play(name, 1, 0); }
    void play(String name, float volume, float spread) {
        Sound s = sounds.get(name);
        if (s == null || !save.sound || clock - last.getOrDefault(name, -1f) < .035f) return;
        last.put(name, clock);
        s.play(volume * save.soundVolume, 1 + MathUtils.random(-spread, spread), 0);
    }
    /** song: which one to fade to, or -1. duck: 1 is full, less is quieter. near: how close the helicopter is, 0 to 1. */
    void update(float dt, int song, float duck, float near) {
        clock += dt;
        for (int i = 0; i < songs.length; i++) {
            Music m = songs[i];
            if (m == null) continue;
            float want = i == song && save.music ? save.musicVolume * duck : 0;
            level[i] += MathUtils.clamp(want - level[i], -dt * 2.2f, dt * 2.2f);
            if (level[i] > .004f) { m.setVolume(level[i]); if (!m.isPlaying()) m.play(); }
            else if (m.isPlaying()) { if (i == song) m.pause(); else m.stop(); }
        }
        Sound c = sounds.get("chopper");
        float loud = save.sound ? near * .55f * save.soundVolume : 0;
        if (c == null) return;
        if (loud > .01f) { if (chopper < 0) chopper = c.loop(loud); else c.setVolume(chopper, loud); }
        else if (chopper >= 0) { c.stop(chopper); chopper = -1; }
    }
    void dispose() { for (Sound s : sounds.values()) s.dispose(); for (Music m : songs) if (m != null) m.dispose(); }
}
