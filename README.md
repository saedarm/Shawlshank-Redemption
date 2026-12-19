# The Shawlshank Redemption

An Android rooftop runner made with libGDX. Grandmas break out of a nursing home and flee across the rooftops. Landscape, one thumb. The mechanics come from side-scrolling runners like Rooftop Run; the characters, art and name are original.

**Status: step 1 of 7, the jump test.** Dolores runs, jumps, double jumps, runs along billboards and falls. There are no enemies, energy, sounds or real menus yet. The idea is in `intent.md` and the build order is in `plan.md`.

## Controls

| Do this | What happens |
| --- | --- |
| Tap | Short jump |
| Hold | Higher, longer jump |
| Tap again in the air | Second jump |
| Hold while passing a billboard | Runs along it. Let go, or reach the end, and she hops off |
| Pause button or phone's Back | Pause. Back again returns to the title |

On a PC: left mouse button or Space, Esc to pause.

**Jump feel** (title and results screens): Floaty, Normal or Snappy. All three jump the same height; Snappy spends less time in the air. Gaps resize to match. This is for testing and goes away once one is picked.

## Forgiving rules

- She can still jump 0.09 s after running off an edge.
- A tap within 0.10 s of landing counts as the next jump, not a double jump.
- If she misses a roof by less than 1 m, she scrambles up. More than that and she hits the wall and falls.

## Building

Needs JDK 17+ and the Android SDK with platform 36. Set `ANDROID_HOME`, or put `sdk.dir=...` in `local.properties`.

```
./gradlew android:assembleDebug   # APK -> android/build/outputs/apk/debug/android-debug.apk
./gradlew core:sim                # bot checks, takes a few minutes
./gradlew lwjgl3:run              # test on a PC
```

Test launcher flags: `--solo`, `--autoplay`, `--at METRES`, `--seed N`, `--shot file.png SECONDS`, `--size W H`.

The APKs sent so far were signed with `android/debug.keystore`, which is not in this repo because the repo is public. It is in `Shawlshank-source.zip`. Copy it into `android/` and your builds will install over those APKs. Without it, Gradle uses your own debug key, and you have to uninstall the old app first.

## Files

| File | What it does |
| --- | --- |
| `Run.java` | All the rules. Draws nothing. Feel numbers are at the top |
| `Chunks.java` | The rooftop pieces, measured in seconds of running so timing is the same at any speed |
| `Bot.java` | Plays the game by testing jumps on a copy of Dolores |
| `Sim.java` | Runs the checks below |
| `View.java` | Draws the run with plain shapes |
| `Shawlshank.java` | Screens, touch input, main loop |

`Run` adds an event (jumped, landed, fell...) to a list when something happens. The screen turns events into effects.

## Last check

- All 2,601 combinations of chunk pair, speed and jump feel can be cleared.
- A gap is on screen at least 1.33 s before she reaches it.
- Speed goes from 8 to 16 m/s over 1,300 m. Gaps get up to 28% longer by 2,500 m.
- A bot whose thumb is off by 50 ms almost never dies. At 80 ms, 30% of the runs that pass 1,300 m die before 4,000 m. The bot always picks the best jump, so people will fall much more.

## Not tested yet

Nothing has been run on a real phone: touch delay, 120 Hz and the camera cutout need checking on the S23.
