# Plan: The Shawlshank Redemption (from intent.md 2026-12-19)

Status: approved 2026-12-19. Steps 1 to 3 are built. Sam said to use best guesses, so the jump is locked to Normal. Not tried on the S23 yet. No APK on GitHub until the game is finished. Next: step 4.

## Approach
All the rules live in one plain Java class, `Run.java`, stepped at a fixed 120 times a second. It draws nothing, so a bot can play it without a screen. Rooftops are built from hand-made chunks (a gap, a billboard, a pair of orderlies) joined in random order, with harder chunks allowed as the run goes on. Street sections use the same class with a second mode: three lanes seen from behind the scooter. The screen code reads the run and draws it, and turns events (jump, hit, fall) into sounds and effects, the same way Hordes d'Oeuvres does. Characters and scenery are drawn in code with thick outlines.

## Files
Files marked * don't exist yet. They get added in the step that needs them.

| File | What it does |
|---|---|
| `core/Run.java` | Rules for roof, street, Senior Moment and boss |
| `core/Chunks.java` | Roof and street chunks, difficulty, district |
| `core/Moment.java` | The Senior Moment |
| `core/Defs.java` * | Grandmas, enemies, challenges, all tuning numbers |
| `core/Bot.java` | Plays the game for testing |
| `core/Sim.java` | Runs the bot many times and prints results |
| `core/Shawlshank.java` | Screens, touch input, main loop |
| `core/View.java` | Draws the run and the HUD |
| `core/Art.java` * | Grandmas, enemies, buildings |
| `core/Ui.java` * | Buttons, panels, fonts |
| `core/Sfx.java` * | Sounds and music |
| `core/Save.java` * | Best distance, coins, unlocks, settings |
| `android/` | Launcher, manifest, icon |
| `lwjgl3/` | Small desktop launcher for testing and screenshots |
| `tools/make_sfx.py` * | Generates every sound |

## Order of work
1. **Rooftop feel.** (Built.) Dolores runs, jumps, double jumps, runs billboards and falls. Plain shapes only. APK for Sam to try on the S23.
2. **Danger.** (Built.) Energy drain, hard candy, purse attack, orderlies, helicopter, results screen. Added while building: meal carts that have to be jumped, and a second control option (left half jumps, right half swings) in case swiping feels bad.
3. **Senior Moment.** (Built.) Added while building: the line is yarn and there's a limited amount, so the route matters. Time slows, draw a line through enemies, hits play in order.
4. **Street section.** Zip-line down, three lanes, ramps, dentures, shaking off orderlies.
5. **Boss and Mabel.** The Activities Director, the second grandma, her unlock challenge.
6. **Look and sound.** Menu mockups for Sam to approve, then final art, menus, music, effects.
7. **Balance.** Bot runs, tuning, README.

Sam plays the APK after step 1 and step 4. If the jump doesn't feel good at step 1, fix that before going on.

## Risks
- **Jump feel.** Can't be judged from a desktop. Needs Sam's thumb on the S23.
- **Swipe read as a tap.** Jump must fire the instant a finger lands, so a swipe to attack could cause a small hop. Done: if the swipe is seen within 180 ms, the jump is taken back. Needs trying on the phone.
- **Drawing a line through fast enemies.** Done: the world stops completely and the yarn only has to pass within about 1.2 m. Needs trying on the phone.
- **Unfair chunk pairs.** Two fair chunks can join into an impossible jump. The bot check covers this.

## Proof it works
- `./gradlew android:assembleDebug` exits 0 and produces an APK.
- `./gradlew core:sim` plays every pair of roof chunks at three speeds and reports zero that can't be cleared.
- The same sim shows the bot dying sooner as difficulty rises.
- Desktop screenshots at the S23's shape show every gap on screen at least 1 second before she reaches it.
- Sam installs the APK and plays a full roof, street, roof loop.

## Concerns
- `lwjgl3/` is there because it's the only way to run the game and take screenshots without a phone. It isn't a desktop release.
- The name plays on a movie title. Fine for sideloading; recheck before the Play Store.
