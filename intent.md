# Intent: The Shawlshank Redemption

Status: Sam picked the theme, name, orientation and art style. Lines marked (proposed) are Claude's suggestions and not yet confirmed. Working title was Assisted Leaving.

## Problem / why
Sam wants a fun Android runner built on the mechanics of TMNT: Rooftop Run, with its own theme and characters. Grandmas break out of a nursing home and flee across the rooftops while the home's helicopter chases them.

## Core loop (proposed)
1. Pick a grandma. She runs right on her own.
2. Rooftop section: jump gaps, run along billboards, hit orderlies. Energy always drains. Hard candy and landed hits refill it.
3. When energy is low, the helicopter closes in. At zero it nets her and the run ends. Falling also ends the run.
4. Fill the bar to trigger a Senior Moment: time slows, you draw a line through the enemies on screen, and she hits them in that order.
5. A zip-line drops her to the street for a three-lane mobility scooter section: change lanes, hit ramps, fire dentures, swerve to shake off orderlies.
6. Back up to the roofs, faster. The boss shows up after the third Senior Moment.

## Controls (proposed)
| Action | Rooftop | Street |
|---|---|---|
| Tap | Jump, tap again to double jump | Fire dentures |
| Hold | Higher jump, or run along a billboard | - |
| Swipe right | Attack | - |
| Swipe left / right | - | Change lane |

Jump and attack are separate inputs because reviewers of the original said sharing one tap caused wrong moves.

## Characters (proposed)
| Grandma | Attack | What's different |
|---|---|---|
| Dolores | Swings a heavy purse | Longest reach. Starter |
| Mabel | Vaults on her walker | Higher jump, slower attack |
| Roxie | Ex-roller-derby hip check | Faster, but energy drains faster |

v1 ships the first two. The others unlock by completing challenges, not by grinding coins.

## What done looks like (v1, proposed)
- One rooftop district, one street section, two grandmas, three enemy types, one boss (the Activities Director).
- Runs get faster and harder the longer they last.
- The camera looks far enough ahead that every gap is visible in time to react.
- Title, character select, pause, settings, results and HUD.
- Best distance, coins and unlocks save on the phone.
- Sounds and music, synthesized as in the other games.
- An APK that installs on the Galaxy S23.

## Constraints
- libGDX, Java, Android.
- One thumb.
- Rules in plain Java with no drawing, so a bot can play thousands of runs to check that every gap is clearable.
- Original characters, names, art and sounds. Nothing from TMNT.
- No real-money purchases or ads (proposed).
- Lean project: core and android, plus a small desktop launcher for testing.

## Out of scope for v1 (proposed)
- Online play and leaderboards
- Branching high and low routes
- Revenge ghost and daily run
- More districts and costumes (the third grandma, Roxie, did make it in)

## Open questions
None.

## Decided by Sam (2026-12-19)
- Name: The Shawlshank Redemption. It plays on a movie title, so recheck it before any Play Store release.
- Landscape.
- 2D cartoon with thick outlines, drawn in code.
- The grandmas are invented, not based on real people.
- Build the whole game at once, with menus, sounds, pause and optional music.
