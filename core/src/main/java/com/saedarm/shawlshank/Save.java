package com.saedarm.shawlshank;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and progress, kept on the phone. */
final class Save {
    private final Preferences p = Gdx.app.getPreferences("shawlshank-v1");
    boolean music, sound, vibrate, calm, twoThumbs, taught;
    float musicVolume, soundVolume;
    int best, whacks, bosses, runs, who;
    boolean everything; // test flag: all grandmas unlocked

    Save() { load(); }
    private void load() {
        music = p.getBoolean("music", true); sound = p.getBoolean("sound", true);
        musicVolume = p.getFloat("musicVolume", .6f); soundVolume = p.getFloat("soundVolume", .9f);
        vibrate = p.getBoolean("vibrate", true); calm = p.getBoolean("calm", false); twoThumbs = p.getBoolean("twoThumbs", false);
        taught = p.getBoolean("taught", false);
        best = p.getInteger("best", 0); whacks = p.getInteger("whacks", 0); bosses = p.getInteger("bosses", 0); runs = p.getInteger("runs", 0);
        who = Math.max(0, Math.min(Grandma.values().length - 1, p.getInteger("who", 0)));
        if (!open(Grandma.values()[who])) who = 0;
    }
    void store() {
        p.putBoolean("music", music).putBoolean("sound", sound).putFloat("musicVolume", musicVolume).putFloat("soundVolume", soundVolume);
        p.putBoolean("vibrate", vibrate).putBoolean("calm", calm).putBoolean("twoThumbs", twoThumbs).putBoolean("taught", taught);
        p.putInteger("best", best).putInteger("whacks", whacks).putInteger("bosses", bosses).putInteger("runs", runs).putInteger("who", who);
        p.flush();
    }
    boolean open(Grandma g) { return everything || g.unlocked(whacks, bosses); }
    /** Progress only. Settings stay. */
    void wipe() { best = whacks = bosses = runs = who = 0; taught = false; store(); }
}
