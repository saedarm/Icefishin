# Mullet Over

A libGDX desktop remake of Club Penguin's Ice Fishing, with new parts added before the fishing. You're a penguin in a beanie and a life vest. You walk across a frozen lake, use a sonar to find a good spot, break through the ice with a timing meter, and then play the classic game: raise and lower one line through the hole, catch yellow fish, dodge barrels, boots, jellyfish, sharks and crabs, and save your last fish to bait the Mullet. Everything is drawn in code (flat colours, thick black outlines) and every sound is synthesized, so there are no copied assets.

## How a trip works

1. **Scout.** The lake is 5 screens wide. Fish live in schools and like drop-offs, where the lake floor changes depth. Your sonar ping lights up the floor and the fish shadows near you, and shows 0–5 green dots for how busy the water is. Bubbles trapped in the ice mark the **bubble spot**: fish come faster there and gray fish show up without the lure. The bubble spot moves every time you pack up.
2. **Drill.** A needle swings across a red/yellow/green bar. Hit SPACE in the green. Perfect swings in a row hit harder and speed the needle up. Better spots usually have thicker ice (6" near shore, up to about 25" over the deep basins). Reopening a hole you already drilled takes only a couple of chips.
3. **Fish.** The classic game. Each hole starts with a stock of fish based on how good the spot is. Bites slow down as you fish it out (the "Bites" dots, bottom left). Press R to pack up and find a new spot. That costs daylight.
4. **The Mullet.** At 60 fish, a seal swims past with a banner, hazards stop coming, and the water clears. Three more fish come one at a time. Bank two and keep the third on the hook. The Mullet swims across once. Touch your fish to its mouth to catch it. Bank all three instead and it swims off.

A trip ends when you run out of worms, the sun goes down (5:30 of daylight), or the Mullet is caught or gets away. Coins go into your tackle box for the shop.

## Rules

| Thing | What it does |
|---|---|
| Yellow fish | 4 coins. Swims straight across. |
| Gray fish | 8 coins. Needs the Flashing Lure (shop or power-up) or a bubble spot. Stops in the middle, then darts away from your hook. |
| Mullet | 100 coins. Ends the trip. 1% chance (more with the Lucky Beanie) of a **Golden Mullet** worth 300. |
| Barrel, boot | From the start. Knocks a hooked fish off. You keep the worm. |
| Jellyfish | After 5 fish. Touching any part of the line under the ice costs a worm (and the fish). Bobs up and down. |
| Shark | After 19 fish. Biting the hook or the hooked fish costs a worm. Drifts toward your hook as it comes in. |
| Crab | After 37 fish. Walks under the ice and cuts the line if it's in the water. Pull the line out above the ice. |
| Can of worms | +1 worm (up to your starting count). Only shows up after you've lost one. |
| Seal with banner | Harmless. Announces each new hazard and the Mullet. |

You start with 3 worms (+1 per Tackle Box level). Hazards come faster as you catch more.

**Power-up bubbles** drift across the water. Touch one with the hook:

| Power-up | Effect |
|---|---|
| Golden Worm | Fish are worth double for 18 seconds |
| Bubble Shield | Blocks one jellyfish, shark or crab hit |
| Magnet Lure | Bigger catch radius, and fish near the hole swim toward it, for 18 s |
| Cocoa Break | Everything moves at half speed for 9 s |
| Flashing Lure | Gray fish show up for 18 s |

**Tackle Shop** (coins carry over between trips):

| Item | Levels | Effect |
|---|---|---|
| Better Auger | 3 | +40% drill damage per level |
| Fish Finder | 3 | Faster pings and wider range; level 2 shows the exact % |
| Tackle Box | 2 | +1 starting worm per level |
| Flashing Lure | 1 | Gray fish at every hole |
| Lucky Beanie | 3 | More power-ups, better Golden Mullet odds |
| Big Thermos | 2 | +60 s of daylight per level |

**Stamps:** Snack Attack, Shock King, Crab Cuts, Worm Win, Prize Mullet, Fly Fisher (63 fish), Gray Goodies (15 gray), Ice Breaker (only perfect swings), Hot Spot (5 fish from a bubble spot), Golden Mullet.

## Controls

| Where | Key | Action |
|---|---|---|
| Scout | A / D or arrows | Walk |
| Scout | SPACE | Sonar ping |
| Scout | E / Enter | Drill here (or reopen a hole) |
| Drill | SPACE or click | Swing |
| Drill | R / Backspace | Cancel |
| Fish | Mouse up/down (or W/S) | Move the hook |
| Fish | Click or SPACE | Drop the fish in the bucket (hook above the ice) |
| Fish | R | Pack up and move |
| Anywhere | Esc / P | Pause |
| Anywhere | F11 | Fullscreen |

Settings has an **Auto-drop fish** option if you'd rather not click to bank, like the Club Penguin Journey version.

## Running it

- **Windows:** double-click `Play Mullet Over.bat`. The first run builds the jar (needs Java 17+; it also finds Android Studio's bundled JDK).
- **Terminal:** `./gradlew lwjgl3:run`
- **Jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/MulletOver.jar`

Debug flags: `--solo` (straight into a trip), `--autoplay` (a bot plays), `--screen shop|stamps|help|settings|late|finale` (`late` starts at 40 fish, `finale` at 59), `--shot file.png seconds` (save a screenshot and quit), `--sim 200` (headless balance run).

## Project layout

```
core/      all game code
lwjgl3/    Launcher.java + the runnable-jar build
assets/    sfx/*.wav, music/*.wav, fonts/LilitaOne-Regular.ttf (SIL Open Font License, OFL.txt)
tools/     make_sfx.py
```

| File | What it does |
|---|---|
| `Lake.java` | All rules: lake profile, scouting, drilling, fishing, hazards, power-ups, Mullet finale, stamps. No drawing or sound. |
| `Bot.java` | Fills the same `Input` a player does. Used by `Sim` and `--autoplay`. |
| `Sim.java` | Headless balance run with bots of 4 skill levels. |
| `MulletOver.java` | Screens, input, HUD, effects, turns rule events into sounds and particles. |
| `Art.java` | Every character and object drawn with ShapeRenderer. |
| `Sfx.java` | Loads the WAVs, throttles repeats, crossfades the 3 music loops. |
| `Shop.java` | Upgrade list and prices. |
| `Save.java` | Settings, coins, upgrades and stamps in libGDX Preferences. |

## How events reach the screen

`Lake.tick()` runs at a fixed 1/60 s. When something happens (a bite, a zap, a broken hole) it adds an `Event(type, a, x, y)` to a list. `MulletOver.handleEvents()` reads the list after every tick and plays the sound, spawns splashes or sparkles, shows a banner or floating text, and shakes the screen. The rules never know about the screen.

## Tuning constants (top of `Lake.java`)

- `FISH_SPAWN = 1.15` seconds between fish at a full-activity hole
- `JELLY_AT 5, SHARK_AT 19, CRAB_AT 37, MULLET_AT 60`, the fish counts from the original
- `DAY_LEN = 330` seconds of daylight
- `GREEN = 0.075, YELLOW = 0.2`, half-widths of the drill meter zones
- `PING_CD = 2.4`, `PING_RADIUS = 480`
- Hole stock is `10 + 34 × spot quality` fish

To replace a sound, drop in a WAV with the same name in `assets/sfx` or `assets/music`. Run `python tools/make_sfx.py` to regenerate the originals.

## Last balance run (200 trips per skill)

| Bot skill | Avg fish | Avg coins | Caught Mullet | Out of worms | Sundown | Avg trip |
|---|---|---|---|---|---|---|
| 0.0 (never dodges) | 26 | 131 | 0% | 100% | 0% | 1.0 min |
| 0.5 | 56 | 357 | 69% | 31% | 1% | 3.8 min |
| 0.8 | 54 | 337 | 61% | 39% | 1% | 3.6 min |
| 1.0 | 53 | 335 | 59% | 41% | 1% | 3.5 min |

A full run pays about 350 coins, which matches what Club Penguin Rewritten's wiki says a normal 63-fish + Mullet run paid. The bots almost never move holes, so they don't test how much daylight relocating costs.

## Not in this version

- No real speeds, hitbox sizes or spawn timers from the original. Those exist only in the archived SWF, and nobody has decompiled it. Everything here is tuned by hand.
- No Time Trial mode, no second line or tip-up, no fish catalog.
- Coins are single-player only. No online play.
