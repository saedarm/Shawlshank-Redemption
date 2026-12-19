# The Shawlshank Redemption

An Android game made with libGDX. Grandmas break out of a nursing home and flee across the rooftops while the home's helicopter chases them. Landscape, one thumb. The mechanics come from side-scrolling runners like Rooftop Run; the characters, art, sounds and name are original.

**Status: version 1.0, every planned step is built.** It still needs playing on a real phone (see "Not tested yet").

## How a run works

- She runs on her own and speeds up from 8 to 16 m/s over the first 1,300 m of rooftop. Gaps get up to 28% longer by 2,500 m.
- Energy drains all the time, faster the further she gets. Below 45 the helicopter closes in. At 0 it nets her and the run ends. Falling off a roof ends the run too.
- Fill the bar to 100 and she has a Senior Moment.
- After 250 m of rooftop, and every 450 m after that, she zip-lines down to the street.
- After her second Senior Moment, and every third one after that, the Activities Director shows up.
- The first run teaches one thing at a time. Get past 135 m once and later runs skip the lessons.

| Thing | Energy |
| --- | --- |
| Start of a run | 60 |
| Drain | 3.2 a second at the start, 9.5 a second by 3,000 m |
| Hard candy | +3.5 on the roofs, +2.5 on the street |
| Whacking an orderly | +12 (Mabel +16) |
| Running into an orderly or a cart | -18, then 1.2 s where nothing can hurt her |

- **Orderlies** stand in the way. Hit them or jump them.
- **Meal carts** roll at her. The purse just clangs off, so jump them.

### Senior Moments

1. The game waits until she's on a roof with room ahead and nobody close. Then the world stops.
2. Orderlies leap at her from all sides: 4 the first time, one more each time, up to 7.
3. Draw one line of yarn through them. You get 7 seconds the first time in a run and 4 after that.
4. Let go, catch them all, or run out of time, and she hits them in the order you drew. Anyone you missed just falls.

The yarn is limited: 1.7 times the shortest route the first time, shrinking to 1.2 times. She comes out with 50 energy, plus 4 for each hit and 8 more for getting everyone.

### The street

Three lanes, 20 to 30 seconds, faster each time.

| Thing | What it does | What to do |
| --- | --- | --- |
| Car | -15 energy | Change lanes. Dentures bounce off |
| Open manhole | -15 | Change lanes |
| Trash can | -8 | Shoot it (+3) or change lanes |
| Orderly | Grabs the scooter and drains 7 a second | Shoot him (+10), or swipe back and forth 3 times to shake him off |
| Ramp | Launches her over everything, through candy | Take it |

### The Activities Director

She drives a party cart ahead of you. It takes 4 hits to beat her, one more each time, up to 7. Winning gives 45 energy.

- **Bingo balls** roll low. Jump them.
- **Cakes** fly at head height. Swing and they go back at her.
- She calls out which one is coming. When she's losing she throws one right after the other.

## Grandmas

| Grandma | What's different | How to get her |
| --- | --- | --- |
| Dolores | Longest reach | From the start |
| Mabel | Jumps higher, swings her walker slower, hits pay 4 more energy | Whack 40 orderlies, over any number of runs |
| Roxie | 7% faster, hits last longer, energy drains 12% quicker | Beat the Activities Director once |

## Controls

| Do this | What happens |
| --- | --- |
| Tap | Short jump |
| Hold | Higher, longer jump |
| Tap again in the air | Second jump |
| Hold while passing a billboard | Runs along it. Let go, or reach the end, and she hops off |
| Swipe right | Swings. Works in the air and in the middle of a hold |
| Senior Moment: drag | Draws the yarn |
| Street: swipe left or right | Changes lanes |
| Street: tap | Fires dentures |
| Pause button or phone's Back | Pause |

Settings has a two-thumb option: left half of the screen jumps, right half swings.

On a PC: left mouse button or Space jumps and fires, drag right or F swings, Left/Right change lanes, Esc pauses.

### Forgiving rules

- She can still jump 0.09 s after running off an edge.
- A tap within 0.10 s of landing counts as the next jump, not a double jump.
- If she misses a roof by less than 1 m, she scrambles up. More than that and she hits the wall and falls.
- A swipe starts with a touch, and a touch starts a jump. If the swipe is seen within 0.18 s, the jump is taken back.
- The rooftops are frozen during Senior Moments, streets and boss fights, so she always comes back to the same safe spot.

## Menus

Title (with a bot playing behind it), Pick a Grandma, How to Play, Settings, Pause, a 3-2-1 countdown after unpausing, and Results.

Settings: music on/off and volume, sound on/off and volume, vibration, less shaking and flashing, how to swing, show the lessons again, and reset progress (asks first). Music can also be switched off from the title screen. Everything saves on the phone. The game pauses itself when you leave the app.

Look: night-purple background, yellow main button, cream panels with a knitted stitch round the edge. Font: Lilita One (OFL).

## Sound

`tools/make_sfx.py` makes all 39 sounds and 4 songs from scratch (menu, rooftops, street, boss). To use your own, drop in a file with the same name in `assets/sfx` or `assets/music`.

## Building

Needs JDK 17+ and the Android SDK with platform 36. Set `ANDROID_HOME`, or put `sdk.dir=...` in `local.properties`.

```
./gradlew android:assembleDebug   # APK -> android/build/outputs/apk/debug/android-debug.apk
./gradlew core:sim                # bot checks, about 3 minutes
./gradlew lwjgl3:run              # test on a PC
python3 tools/make_sfx.py         # remake every sound (numpy, scipy, ffmpeg)
```

Test launcher flags: `--solo`, `--autoplay`, `--taught` (skip the lessons), `--all` (unlock everyone), `--grandma 0-2`, `--at METRES`, `--energy 0-100`, `--seed N`, `--screen TITLE|GRANDMAS|HOW_TO|SETTINGS|PAUSE|RESULTS`, `--scene street|zip|boss`, `--mute`, `--shot file.png SECONDS`, `--size W H`.

The APKs sent so far were signed with `android/debug.keystore`, which is not in this repo because the repo is public. It is in `Shawlshank-source.zip`. Copy it into `android/` and your builds will install over those APKs. Without it, Gradle uses your own debug key, and you have to uninstall the old app first. The Play Store would need a separate release key.

## Files

| File | What it does |
| --- | --- |
| `Run.java` | The rooftop rules and which scene is on. The numbers to tune are at the top |
| `Chunks.java` | The rooftop pieces and where foes stand, measured in seconds of running so timing is the same at any speed |
| `Moment.java` | The Senior Moment |
| `Street.java` | The scooter street |
| `Boss.java` | The Activities Director |
| `Grandma.java` | Who you can play and how they differ |
| `Bot.java` | Plays the game, for testing and behind the menus |
| `Sim.java` | Runs the checks below |
| `Art.java` | Draws every character and prop |
| `View.java` | Draws the rooftops, Senior Moment and boss fight |
| `StreetView.java` | Draws the street in perspective |
| `Ui.java` | Buttons, switches, sliders, panels, fonts |
| `Sfx.java` | Sounds, and fading between songs |
| `Save.java` | Settings and progress |
| `Shawlshank.java` | Screens, touch input, main loop |

`Run`, `Moment`, `Street` and `Boss` draw nothing and play nothing. When something happens they add an event (jumped, whacked, crashed...) to a list, and `Shawlshank.happened()` turns it into sound, vibration and effects.

## Last check

- All 1,875 combinations of chunk pair and speed can be cleared without getting hurt, by each of the three grandmas.
- A gap is on screen at least 1.24 s before she reaches it.
- A perfect bot got through 300 streets without a crash and won 150 boss fights without being hit. The longest fight was 23 s.
- 100 bot runs for each kind of pretend player:

| Player | Thumb off by | Misses foes | Typical run | Best tenth | A run has |
| --- | --- | --- | --- | --- | --- |
| Beginner | 110 ms | 50% | 614 m | 1,209 m | 0.8 Senior Moments, 0.8 streets, 0.1 bosses beaten |
| Decent | 80 ms | 25% | 1,897 m | 3,346 m | 2.2, 1.9, 0.6 |
| Good | 50 ms | 8% | 3,555 m | 5,008 m | 4.7, 3.3, 1.4 |
| Perfect | 0 | never | 5,753 m | 6,654 m | 6.3, 4.7, 1.9 |

Bots always pick the best jump, so real runs will be shorter.

## Not tested yet

Nothing has been run on a real phone. On the S23, check: touch delay, swipes, drawing the yarn, vibration, 120 Hz, the camera cutout, and how the music sounds and loops.
