# Plan: The Shawlshank Redemption (from intent.md 2026-12-19)

Status: approved 2026-12-19. Sam asked for the whole game in one go, so steps 4 to 7 were built without stopping for the menu mockups or the phone check after step 4. All 7 steps are built (version 1.0). Sam puts the APK on GitHub himself once he's happy with it. Next: play it on the S23 and fix what feels wrong.

## Approach
All the rules live in one plain Java class, `Run.java`, stepped at a fixed 120 times a second. It draws nothing, so a bot can play it without a screen. Rooftops are built from hand-made chunks (a gap, a billboard, a pair of orderlies) joined in random order, with harder chunks allowed as the run goes on. Street sections use the same class with a second mode: three lanes seen from behind the scooter. The screen code reads the run and draws it, and turns events (jump, hit, fall) into sounds and effects, the same way Hordes d'Oeuvres does. Characters and scenery are drawn in code with thick outlines.

## Files
See the table in README.md.

## Order of work
1. **Rooftop feel.** (Built.) Dolores runs, jumps, double jumps, runs billboards and falls. Plain shapes only. APK for Sam to try on the S23.
2. **Danger.** (Built.) Energy drain, hard candy, purse attack, orderlies, helicopter, results screen. Added while building: meal carts that have to be jumped, and a second control option (left half jumps, right half swings) in case swiping feels bad.
3. **Senior Moment.** (Built.) Added while building: the line is yarn and there's a limited amount, so the route matters. Time slows, draw a line through enemies, hits play in order.
4. **Street section.** (Built.) Zip-line down, three lanes, ramps, dentures, shaking off orderlies. Lanes change with left and right swipes, because the street is seen from behind.
5. **Boss and Mabel.** (Built.) The Activities Director, Mabel and her unlock challenge. Roxie too.
6. **Look and sound.** (Built.) Art, menus, settings, music, effects, icon.
7. **Balance.** (Built, but only against bots.) Bot runs, tuning, README.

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
