package com.saedarm.shawlshank.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.saedarm.shawlshank.Shawlshank;

/** Flags: --solo, --autoplay, --at METRES (start further in), --seed N, --energy 0-100, --taught (skip the lessons), --all (unlock everyone),
 * --grandma 0-2, --screen TITLE|GRANDMAS|HOW_TO|SETTINGS|PAUSE|RESULTS, --scene street|zip|boss, --mute, --shot file.png SECONDS, --size W H */
public class Launcher {
    public static void main(String[] args) {
        Shawlshank g = new Shawlshank();
        boolean mute = false;
        int w = 1170, h = 540; // half of the S23's 2340x1080
        for (int i = 0; i < args.length; i++) switch (args[i]) {
            case "--solo": g.solo = true; break;
            case "--autoplay": g.autoplay = true; break;
            case "--at": g.startAt = Float.parseFloat(args[++i]); break;
            case "--seed": g.seed = Long.parseLong(args[++i]); break;
            case "--energy": g.startEnergy = Float.parseFloat(args[++i]); break;
            case "--taught": g.skipLessons = true; break;
            case "--all": g.everything = true; break;
            case "--grandma": g.grandma = Integer.parseInt(args[++i]); break;
            case "--screen": g.openScreen = args[++i]; break;
            case "--scene": g.openScene = args[++i]; break;
            case "--mute": mute = true; break;
            case "--shot": g.shotFile = args[++i]; g.shotTime = Float.parseFloat(args[++i]); break;
            case "--size": w = Integer.parseInt(args[++i]); h = Integer.parseInt(args[++i]); break;
        }
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("The Shawlshank Redemption (test launcher)");
        c.setWindowedMode(w, h);
        c.setBackBufferConfig(8, 8, 8, 8, 16, 0, 4);
        c.disableAudio(mute);
        new Lwjgl3Application(g, c);
    }
}
