# The Shawlshank Redemption

An Android rooftop runner made with libGDX. Grandmas break out of a nursing home and flee across the rooftops. Landscape, one thumb. The mechanics come from side-scrolling runners like Rooftop Run; the characters, art and name are original.

**Status: step 3 of 7.** Dolores runs, jumps, swings her purse, eats hard candy, gets chased by the home's helicopter and has Senior Moments. No sound or real menus yet. The idea is in `intent.md` and the build order is in `plan.md`.

## How a run works

- She runs on her own and speeds up from 8 to 16 m/s over the first 1,300 m. Gaps get up to 28% longer by 2,500 m.
- Energy drains all the time, faster the further she gets. Below 45 the helicopter closes in. At 0 it nets her and the run ends. Falling ends the run too.
- Fill the bar to 100 and she has a Senior Moment (below).
- The first run teaches one thing at a time. Get past 135 m once and later runs skip the lessons.

| Thing | Energy |
| --- | --- |
| Start of a run | 60 |
| Drain | 3.2 a second at the start, 9.5 a second by 3,000 m |
| Hard candy | +3.5 |
| Whacking an orderly | +12 |
| Running into an orderly or a cart | -18, then 1.2 s where nothing can hurt her |

- **Orderlies** stand in the way. Hit them or jump them.
- **Meal carts** roll at her. The purse just clangs off, so jump them.

## Senior Moments

1. When the bar fills, the game waits until she's on a roof with room ahead and nobody close. Then the world stops.
2. Orderlies leap at her from all sides: 4 the first time, one more each time, up to 7.
3. Draw one line of yarn through them. You get 7 seconds the first time in a run and 4 after that.
4. Let go, catch them all, or run out of time, and she hits them in the order you drew. Anyone you missed just falls.
5. She lands exactly where she was and time eases back in.

The yarn is limited. You get 1.7 times the shortest route the first time, shrinking to 1.2 times, so later ones need a good route. A line that hits nobody can be redrawn.

She comes out with 50 energy, plus 4 for each hit and 8 more for getting everyone.

## Controls

| Do this | What happens |
| --- | --- |
| Tap | Short jump |
| Hold | Higher, longer jump |
| Tap again in the air | Second jump |
| Hold while passing a billboard | Runs along it. Let go, or reach the end, and she hops off |
| Swipe right | Swings the purse. Works in the air and in the middle of a hold |
| During a Senior Moment, drag | Draws the yarn |
| Pause button or phone's Back | Pause. Back again returns to the title |

The title and results screens have a second option, **Tap right half**: left side of the screen jumps, right side swings.

On a PC: left mouse button or Space jumps, drag right or F swings, Esc pauses.

## Forgiving rules

- She can still jump 0.09 s after running off an edge.
- A tap within 0.10 s of landing counts as the next jump, not a double jump.
- If she misses a roof by less than 1 m, she scrambles up. More than that and she hits the wall and falls.
- A swipe starts with a touch, and a touch starts a jump. If the swipe is seen within 0.18 s, the jump is taken back: she drops to the roof in about 0.1 s, or gets her second jump back if she was in the air.

## Building

Needs JDK 17+ and the Android SDK with platform 36. Set `ANDROID_HOME`, or put `sdk.dir=...` in `local.properties`.

```
./gradlew android:assembleDebug   # APK -> android/build/outputs/apk/debug/android-debug.apk
./gradlew core:sim                # bot checks, about a minute
./gradlew lwjgl3:run              # test on a PC
```

Test launcher flags: `--solo`, `--autoplay`, `--taught` (skip the lessons), `--at METRES`, `--energy 0-100`, `--seed N`, `--shot file.png SECONDS`, `--size W H`.

The APKs sent so far were signed with `android/debug.keystore`, which is not in this repo because the repo is public. It is in `Shawlshank-source.zip`. Copy it into `android/` and your builds will install over those APKs. Without it, Gradle uses your own debug key, and you have to uninstall the old app first.

## Files

| File | What it does |
| --- | --- |
| `Run.java` | All the rules. Draws nothing. The numbers to tune are at the top |
| `Chunks.java` | The rooftop pieces and where foes stand, measured in seconds of running so timing is the same at any speed |
| `Moment.java` | The Senior Moment: where orderlies leap, the yarn, the hits |
| `Bot.java` | Plays the game by testing jumps on a copy of Dolores |
| `Sim.java` | Runs the checks below |
| `View.java` | Draws the run with plain shapes |
| `Shawlshank.java` | Screens, touch input, main loop |

`Run` adds an event (jumped, whacked, caught...) to a list when something happens. The screen turns events into effects and vibration.

## Last check

- All 1,875 combinations of chunk pair and speed can be cleared without getting hurt.
- A gap is on screen at least 1.24 s before she reaches it.
- 100 bot runs for each kind of pretend player:

| Player | Thumb off by | Misses foes | Typical run | Best tenth | Senior Moments a run |
| --- | --- | --- | --- | --- | --- |
| Beginner | 110 ms | 50% | 370 m | 750 m | 0.9 |
| Decent | 80 ms | 25% | 757 m | 1,667 m | 1.8 |
| Good | 50 ms | 8% | 1,791 m | 2,514 m | 3.5 |
| Perfect | 0 | never | 2,237 m | 2,732 m | 4.2 |

- Yarn: in 300 random layouts, going through the orderlies in no particular order still gets everyone 90% of the time in the first Senior Moment, 19% in the third and about 5% from the fourth on.

Bots don't go out of their way for candy, and they pick the best jump every time, so real runs will differ.

## Not tested yet

Nothing has been run on a real phone: touch delay, swipes, drawing the yarn, vibration, 120 Hz and the camera cutout need checking on the S23.
