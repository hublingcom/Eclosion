# Eclosion – game code

Everything of the game lives in this package (`nl.saxion.game.eclosion`).
The template files of `nl.saxion.game.yourgamename` were never used and are gone (on `main` they are gone too).

## Running

**IntelliJ:** File > Open > choose the project folder (the one with `build.gradle`) and let IntelliJ load the
Gradle project. Then pick the run configuration **Eclosion** (top right) and press Run.
You need JDK 21 installed (File > Project Structure > SDK > Download JDK > version 21 if you don't have it).
Gradle always runs itself on JDK 21 (`gradle/gradle-daemon-jvm.properties`), so it also works when
IntelliJ's default JDK is newer (Gradle 8.12 does not run on JDK 25).

**Terminal:**

```
gradlew run
```

The game starts on the title screen: **any key → New Game** → the opening cutscene in Ageha's room
(first the dream, then the room).
If fullscreen was switched on in the settings, the game opens in fullscreen straight away.

## Controls

| What | Keys |
|---|---|
| Walk | WASD / arrow keys, or **left click** somewhere (Ageha finds a way around furniture) |
| Look at something / use a door | **E** (only E – clicking only walks) |
| Next line of text | Space / Enter / E / click. **Double click** = jump to the end of the conversation |
| Choose an option | Up/Down (W/S) + Enter/Space/E, or click it |
| Pause menu | **Esc** (Resume / Settings / Title Screen / Quit Game) |

## The flow of the demo

```
TitleScreen ──New Game──► AgehaRoomScreen
                            1. opening cutscene (four cards → knocks, he sleeps → words → quicker knocks wake him → stands by the bed)
                            2. first time at the door: Niri is there ("Follow me to the main hall")
                            3. after that the door leads out
                                   │ door (E)
                                   ▼
                          CorridorScreen ◄──hallway──► MainHallScreen (Bluma + Niri)
                                                          │ Bluma: "Minigame 1" / "Minigame 2"
                                                          ▼
                                              Floor1FlowerScreen   /   FindOddColor   /   PianoMemory
                                              (back to the hall when done or with Esc)
                                                          │
                                                          ▼
                             NIGHT: the whole house is dark, Niri is gone from the hall,
                             Bluma only says "You should go sleep, Ageha." (no minigames).
                             Ageha walks back to his room, E at the bed: he lies down and
                             closes his eyes; the next morning he wakes up and it is day again.
```

**New Game** makes all places new (`Main.addStoryScreens()`), so a new game really starts from the beginning
(the cutscene plays again, Niri is at the door again, nothing has been looked at yet).
**Continue** shows the saves and goes on from the chosen one (see "Saving" below).

## Packages

| Package | What is in it |
|---|---|
| `explore` | The walking engine. **`ExploreScreen`** is the base class of every place Ageha walks around in. It is put together from one class per mechanic (see "Using the mechanics in your own screen" below): `RoomPicture`, `CollisionMap`, `AgehaWalker`, `WalkAnimation`, `Footsteps`, `ClickToWalk` (+ `WalkGrid`, A* path finding), `RoomOutline`, `Interactions` (+ `Interactable`), `ExitZones`, `ScreenTravel`, `Npc`, `WalkUpToTalk`, `Prop`, `DepthSorter`, `FootShadow`, `RoomLight`, `NightShade`, `TimeOfDay`, `DayNightCurtain`. |
| `rooms` | The places: `AgehaRoomScreen` (+ Niri at the door, the bed, the safe keypad), `BedCutscene` (the opening of the game and going to sleep, both in Ageha's bed), `CorridorScreen`, `MainHallScreen` (+ Bluma and the minigame options). |
| `ui` | `DialogueBox` + `DialogueLine` (the text box with portraits, typing, voices, choices), `TitleScreen`, `PauseMenu`, `Settings` (saved volumes/fullscreen), `SafeKeypad`, `ScreenFader`, `ClickEffect`, `PixelFont`. |
| `items` | `Items` (made by **Dawon**): the memory items, one per floor (the true ending needs all of them); for now only the Hair tie of floor 1 is listed, and nothing gives it yet. `ui/CollectionMenu` (made by **Dawon**) shows them: Tab or I while walking around opens it (the game stands still), Tab / I / Esc closes it. |
| `save` | `SaveSystem` (saving and loading, the 7 journal pages + the autosave), `SaveData` (what is in a save), `SaveMenu` (the pages on screen). |
| `audio` | `Sfx` (all sound effects) and `Bgm` (background music, keeps playing from room to room). |
| `minigames` | `Floor1FlowerScreen` + `Flower` + `Knife` + `KnifeRain` (all knife kinds) + `FlowerHud` (what is written on screen) + `LostEnding` (the darkness and the score) + `Pickup` ("Queen of the Night", made by **Dawon**; played on the terrace of the second floor at night, over Crimson Lake (`textures/minigame1/terrace_background.png`, its stars twinkle); no intro text and no time limit; 50 flowers caught: the knives stop and a wooden key falls slowly from the middle of the top ("*Wooden key obtained", then the hall and the evening curtain); no health left: the darkness spreads out from Ageha, then "The petals faded...", 42/50 and a clickable "Press Enter to continue" (back to the hall, still day: talk to Bluma again); every caught flower shows a "+1" in its colour; Flowers and Health in a black box with a bordeaux line top right (font Pirata One), the numbers that pop up (-10, +20, -1) in Jacquard 24; the knives start slow and get faster at 15 s and 30 s (`KNIFE_SPEED`); now and then a purple flower falls (every 6-9 s): catching it takes a flower away; now and then the butterfly of Ageha's pendant flutters down: caught, it flies around him for 6 s and the red flowers drift to him; once a night, near the end (at 38 of the 50 flowers), a bag of cat food falls (caught: a blue +1, a "coin get" sound, and the game stands still for 1 s with the text box at the top: "*Cat food obtained"): not needed to clear the floor, it is the thing of this floor for the true ending (`catFoodFound`, not saved yet); now with the red night flower picture, and knives instead of withered flowers: clean ones fall fast from the top, alone or in a sweep from one side to the other with a gap, bloody ones spread slowly in a two-armed spiral; some fly in diagonally from a top corner; now and then 7 knives are locked on Ageha for 0.5 s, then fly at the spot they were locked on; Ageha has 100 health, each knife takes 10 with a blood splash and a stab sound; now and then a bandage falls that gives 20 health back, and more rarely a wine bottle: for 7 seconds Ageha is faster and the next 5 knives don't hurt him (`Pickup`); Ageha speeds up and slows down smoothly; Ageha is smaller here and knives only hit his body; no helper ghost) and `FindOddColor` ("Find the odd colour", made by **Giang**, merged from his branch: Ageha walks into the library, E at the gold spot on the table starts it; walk onto the circle with the odd colour and stand still for 1 s; 10 rounds, 7 s each; Y starts / restarts, Enter after winning goes back to the hall and the night comes, Esc goes back at any time) and `PianoMemory` ("Ghost Piano", made by **Giang**, merged from his branch: E at the ghost in the music room shows the rules, E at the piano starts; the ghost plays a whole song, the player plays it back on the keys Z..M / Q..U and the black keys S D G H J / 2 3 5 6 7 (a wrong note: the song again); 5 songs, then Free Play; the ghost (Morgana) made as tall as Ageha, and smaller when she sits at the piano; only the feet of the walls, pianos, benches, drums, instrument stands, the music stand and the ghost block the way (every free spot can be reached, the door is not floor); the pianos, benches, drums, guitar and violin, music stand, the ghost and the wisteria are also cut out of the pictures (`textures/Background/Instrument/front/`) and drawn over Ageha when he walks behind them (the wisteria always: it hangs over him); Esc goes back to the hall, after winning the night comes), all adapted to this game (see the comment at the top of each file). |

## Making a new place

Extend `ExploreScreen`, then fill in `buildRoom()` and `placePlayer()`. All positions are **pixels of the room
picture** (x, y from the top-left, like in Krita); `imageRect()` turns them into game coordinates.

```java
public class LibraryScreen extends ExploreScreen {
    public LibraryScreen() {
        super("library", "textures/rooms/library.png", 1670, 942);   // texture name, file, picture size
        agehaH = 90;                                                  // Ageha's height here (see "Sizes")
    }

    @Override
    protected void buildRoom() {
        floor = imageRect(300, 500, 1000, 300);                       // where Ageha's feet may go
        solids.add(imageRect(600, 520, 120, 40));                     // a table's footprint
        addItem("Book", imageRect(610, 470, 60, 50),
                lines("An old book..."),                              // first time
                lines("Still the same book."));                       // after that
        addDoor("Door", imageRect(900, 480, 90, 40), "CorridorScreen");
    }

    @Override
    protected void placePlayer() {
        placeFeetAtImage(940, 560, "up");
    }
}
```

Then register it in `Main.addStoryScreens()`: `GameApp.addScreen("LibraryScreen", new LibraryScreen());`

Other tools in `ExploreScreen`:

| Tool | What it does |
|---|---|
| `extraFloor`, `stepFloor` | more walkable floor (hallways), stairs |
| `addExit`, `addExitNotMadeYet` | walking into a hallway end goes somewhere (or says "not ready yet") |
| `addProp`, `setPropVisible` | furniture that covers Ageha when he walks behind it; can be switched on and off |
| `addSpecial` | E runs your own code (a keypad, a cutscene, ...) |
| `addNpc` + `walkUpTo` | a character that stands in the room; E makes Ageha walk up and talk |
| `addMovingNpc` / `addNiri`, `showNpcAtImage`, `moveNpcToward`, `fadeNpcIn/Out`, `hideNpc` | a character that comes and goes and walks around |
| `overlayOpen`, `updateOverlay`, `renderOverlay`, `onTextFinished` | hooks for your own scenes (Ageha can't walk while `overlayOpen()` is true) |
| `agehaHidden`, `showAgehaWalking` | for cutscenes that hide Ageha or move him themselves |
| `ageha` (`ageha.x`, `ageha.y`, `ageha.facing`) | Ageha himself (an `AgehaWalker`): bottom-left of his sprite and the way he looks |
| `arrivedFrom()` | the name of the screen Ageha just came from (in `placePlayer`, to put him at the right door) |
| `music()` | the music of the place (`null` = quiet) |

## Using the mechanics in your own screen

Every mechanic of `ExploreScreen` is its own class in `nl.saxion.game.eclosion.explore`, so you can use
for example only "Ageha walking" in your own screen or branch, without `ExploreScreen`.
Each class has a short usage example at the top of its file (open it in IntelliJ, or Ctrl+Q on the class name).

| Mechanic | Class | What it does |
|---|---|---|
| Room picture | `RoomPicture` | Loads and draws the room picture; `imageRect(...)` turns image pixels (Krita) into world units |
| Walkable floor, collision | `CollisionMap` | Floor, extra floor (hallways), stairs, solids; `canStandAt(...)` for the feet |
| Ageha walking (keyboard) | `AgehaWalker` | Position, facing, WASD/arrows with soft speed-up and stop, sliding along furniture, corner help, drawing |
| Walk animation | `WalkAnimation` | Which walk frame (1-2-3-2) and the small bob, from the distance walked; loads the 12 frames |
| Footsteps | `Footsteps` | A carpet or stair step sound each time a foot comes down (used by `AgehaWalker`) |
| Click to walk | `ClickToWalk` | Left click: finds a way around furniture (A*, `WalkGrid`) and walks it |
| Clicks on the black | `RoomOutline` | The black around the room: clicks there are ignored |
| Looking at things with E | `Interactions` | Items (first time / again texts) and special things (doors, keypads); E at the nearest one in reach |
| Ways out | `ExitZones` | Walking into a zone goes to another screen (or "not made yet": Ageha steps back) |
| Doors, fading between places | `ScreenTravel` | Fade out, door / transition sound, switch screen, fade in; `arrivedFrom()` |
| Other characters | `Npc` | Standing or walking characters, fading in and out, sized to Ageha, lit by the room |
| Walking up before talking | `WalkUpToTalk` | Ageha walks next to a character, they face each other, the talk starts |
| Furniture over Ageha | `Prop` | A cut-out of the furniture that is drawn over a character behind it |
| Depth order | `DepthSorter` | Draws characters and props back to front |
| Shadow under the feet | `FootShadow` | The soft dark oval under a character |
| Room light | `RoomLight` | Characters take the colour of the floor light and lamps |
| Night | `NightShade`, `TimeOfDay` | Dark shade over the place at night, lighter around lamps; day or night for the whole house |
| Text box, fading, pause menu | `ui.DialogueBox`, `ui.ScreenFader`, `ui.PauseMenu` | These were already separate classes |

A small test screen with Ageha walking (keyboard + click), and a desk he can't walk through and can look at with E:

```java
package nl.saxion.game.eclosion.rooms;   // or your own package

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.explore.AgehaWalker;
import nl.saxion.game.eclosion.explore.ClickToWalk;
import nl.saxion.game.eclosion.explore.CollisionMap;
import nl.saxion.game.eclosion.explore.FootShadow;
import nl.saxion.game.eclosion.explore.Interactions;
import nl.saxion.game.eclosion.explore.RoomPicture;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class MyTestScreen extends ScalableGameScreen {
    private final RoomPicture picture = new RoomPicture("ageha_room", "textures/rooms/ageha_room.png", 1670, 942);
    private final CollisionMap map = new CollisionMap();
    private final AgehaWalker ageha = new AgehaWalker(98);       // his height in this picture
    private final Interactions things = new Interactions();
    private final DialogueBox dialogue = new DialogueBox();
    private final ClickToWalk clicks;

    public MyTestScreen() {
        super(1280, 720);
        map.floor = picture.imageRect(396, 298, 892, 405);       // all numbers: pixels of the picture
        Rectangle desk = picture.imageRect(845, 290, 202, 95);
        map.solids.add(desk);                                    // can't walk through it
        things.addItem("Desk", desk,
                Interactions.lines("My desk."),                  // first time
                Interactions.lines("Still my desk."));           // after that
        clicks = new ClickToWalk(map, ageha.width(), picture);   // after the map is filled in
    }

    @Override
    public void show() {
        picture.load();
        ageha.loadSprites();
        DialogueBox.loadAssets();
        Sfx.load();
        Rectangle start = picture.imageRect(944, 672, 0, 0);
        ageha.placeFeetAt(start.x, start.y, "up");
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        if (dialogue.isActive()) {
            dialogue.update(delta, getMouseX(), getMouseY());    // no walking while the text is shown
            ageha.stop();
        } else {
            if (GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
                clicks.walkToClick(getMouseX(), getMouseY(), ageha.feetX(), ageha.feetY());
            }
            ageha.update(delta, map, clicks);                    // keyboard, or follow the click
            if (things.update(ageha, dialogue)) {                // E at the desk
                clicks.cancel();
            }
        }

        GameApp.clearScreen("black");
        picture.render();
        FootShadow.draw(ageha.feetX(), ageha.y, ageha.width(), 0.4f);
        GameApp.startSpriteRendering();
        ageha.draw(null);                                        // null = no RoomLight
        GameApp.endSpriteRendering();
        dialogue.render(getWorldWidth(), getWorldHeight());
    }

    @Override
    public void hide() {
        picture.dispose();
        ageha.disposeSprites();
        DialogueBox.disposeAssets();
    }
}
```

Register it in `Main` (`GameApp.addScreen("MyTestScreen", new MyTestScreen());`) and switch to it.
Want more? Add an `Npc` (+ `DepthSorter` to draw it in the right order), a `RoomLight`, `ExitZones` with
`ScreenTravel`, ... - see the example at the top of each class. `ExploreScreen` itself is the full example
of all of them together.

**Good to know**
- All positions are world units (1280 x 720, y going up). Use `picture.imageRect(...)` to take them from the picture.
- `(ageha.x, ageha.y)` is the bottom-left of his sprite; `feetX()` / `feetY()` is the middle of his feet.
- `draw(...)` of `AgehaWalker`, `Npc` and `Prop` must be called between `GameApp.startSpriteRendering()` and
  `endSpriteRendering()` (or through a `DepthSorter`, which does that for you).
- Load what you use in `show()` and dispose it in `hide()` (`loadSprites()` / `disposeSprites()`, `load()` / `dispose()`).

## The cutscenes in bed (opening, going to sleep)

`rooms/BedCutscene.java` plays the scenes with Ageha in his bed. Each scene is one list of steps:
`OPENING` (the start of the game, right after New Game), `GO_TO_SLEEP` (at night, E at the bed) and `FLOWER_DREAM_NIGHT`.

The opening starts with **four cards**: finished pictures (`textures/cutscenes/intro_card_1..4.png`, red chalk
handwriting on the dark charcoal background, made by a script with the font Waiting for the Sunrise): "This is the very
beginning / of a new cycle", "Hold my hand, Ageha", "It's time to leave this place behind us", "Forever". No fades: each
card stays 4 seconds (a click / key makes it go sooner), between the cards a slide projector changes the slide
(`sfx_slide_change`, not after the last card; the card changes exactly on its big clack and the sound ends right after), and the projector runs in the background (`sfx_projector_loop.wav`,
a seamless 17 s loop). After the last card at once Ageha's room with the knocks on his door; he sleeps on through "Ignore it" and "Forget ###" (in the same handwriting as the cards, Waiting for the Sunrise), then quicker knocks wake him up and he says "...". Then at once the room and the old opening goes on
(knocks, "Ignore it", "Forget ###", he wakes up).

**The dream** (`FLOWER_DREAM_NIGHT`) is **taken out of the game for now** (`FLOWER_DREAM_ON = false` in `AgehaRoomScreen`: that night is a normal sleep; set it to true to bring the dream back). It plays the first night after the flower minigame, when Ageha goes to sleep
(the minigame calls `TimeOfDay.flowerGamePlayed()`; once per game). He falls asleep, the room goes black, then pictures from
`textures/cutscenes`: the whole drawing (never cut off) as high as the screen in the middle. Wherever the cutscene goes "black" (behind the
dream, and behind "Forget it" in the opening) it shows a dark, cloudy charcoal picture instead (`dream_background.png`); loaded with
mipmaps so the thin lines stay clean. The lines are typed in the gothic letters of the opening ("Forget it"), in the
middle at the bottom (only "Wake up." trembles), over a soft dark fade (no box, no portraits); a click or Space/Enter/E shows the whole line, the next one goes on:

| Picture | Text |
|---|---|
| `ageha_flowers_night_eyes_closed` | – |
| `ageha_flowers_night_eyes_open` | Ageha's inner voice (pale white, no name): "Where am I?" / "I can't move my body..." |
| `hal_upper_night_dark` (face in the dark) | Hal (dark red, under a small ###): "How long are you planning to ignore it." / "Wake up." (trembling) |
| `hand_reaching_night` (comes in at once) | Hal, a little slower: "You murderer" |

Between Ageha and Hal, and between Hal and the hand, the picture fades to black and the screen stays black for a
moment (no music or sound in the dream).
As soon as "You murderer" is typed (it can't be skipped) the dream ends by itself, at once (no click, no fade): it is morning, Ageha still in his bed, a knock wakes him up and he gets up. **Hal's name is
censored**: a small ### above his line; now and then one # flickers into another mark - the same # signs
as in "Forget ###" (the name Ageha can't remember; Hal has three letters).

Steps: `picture(...)` (a bed picture), `waitFor(seconds)`, `sound(...)`, `typeText("...")`, `flood("...")`,
`typeTextWithHashes("Forget", 3)`, `dark()` / `black()` / `light()` / `light(seconds)`,
`say("...")` (inner voice in the text box), `ageha("...")` / `hal("...")` / `hal("...", lettersPerSecond)` / `halTrembling("...")` (dream lines), `dream(picture, seconds)` /
`dream(picture, fade, seconds)` / `dreamEnds()`,
`lieDown()` (black, then he lies in bed), `curtain()` (the morning curtain, see "Night"), `morning()` (it is day now) and `standUp()`
(black, he stands next to the bed).
To change the order or the timing, change those lists; the speeds and colours are constants at the top of the file.
The room only shows the bed pictures and the text box for it (`BedCutscene.Room`).

## Night

`TimeOfDay` says if it is day or night in the whole house. Coming back from a minigame that was really
played (a round won or lost: the minigames call `TimeOfDay.minigamePlayed()`) makes it night
(`MainHallScreen.placePlayer`); leaving a minigame with Esc before playing keeps it day; sleeping in the bed makes it day again (`AgehaRoomScreen.nightIsOver`); a new game
starts during the day. Sleeping: black, he lies in bed and closes his eyes, the room goes black and the morning curtain
plays, then he wakes up in the morning. At night `ExploreScreen` draws a dark shade over every place, lighter around its lamps
(the lights added in `addLights()`); `NIGHT_DARKNESS` sets how dark it is. The corridor and the hall play
a darker version of the floor theme at night (`Bgm.FLOOR1_NIGHT`).

**The day/night curtain** (`DayNightCurtain`): a little puppet theatre over the whole screen. Red curtains open,
the sun (or the moon) on a stick goes down, the sky changes colour, the moon (or the sun) comes up. 15 s, the player
can't do anything meanwhile, the music of the place goes quiet (`Bgm.setQuiet`).
Both start with the two curtains sliding open (0.95 s into the video, one swish left, one right) and the sound of the time it is now.
- **Evening** after every minigame that was played: back in the main hall it stays black for 1 s, then the curtain plays, then the hall fades in at night
  and the game saves by itself. Sounds: birds of the day from the start (fading away from 7.6 s), one wolf howling far
  away as the evening comes (7.9 s), then insects and owls for the night (from 8.6 s); they stop when the video ends.
- **Morning** when Ageha sleeps: after he closes his eyes (or after the dream) the room goes black, the curtain plays,
  then the room in the morning. Sounds: insects and owls of the night from the start (fading away from 8 s), birds as the
  sky gets light (from 9 s) and a rooster when the sun is up (11.9 s).

The videos are frames in `textures/curtains/evening` and `textures/curtains/morning` (`000.jpg` ... `269.jpg`,
960 x 540, 18 a second), read one at a time while it plays. The times of the sounds are in `DayNightCurtain.Kind`.
In your own place: `playCurtain(DayNightCurtain.Kind.EVENING, true, whenDone)` (true = the place fades in afterwards).

## Saving

Like Omori and Saihate Station, the game is saved in a journal: **E at the journal on Ageha's desk** asks
"Do you want to save?"; **Yes** opens the journal (`SaveMenu`): an old open book (`textures/ui/journal_book.png`),
written in by hand (Waiting for the Sunrise). On the left page the Autosave and the **7 pages** on ruled lines
(place, day, play time); on the right page a photo of the chosen save, a little crooked on white photo paper - a
screenshot of the room at the moment it was saved, without the text box (`SaveScreenshot`, written next to the save
as a PNG) - with the place, the day, the play time and the date. The journal opens on the page written on last. An empty page is saved on at once;
a page with a save on it asks "Write over page 3?" first (No is chosen first, to be safe). The pen scratches
(`sfx_save.wav`), the picture flashes, "Saved." and the journal closes. If the game can't be saved (e.g. the disk is
full) the journal says so. Esc or right click = back.

**After every minigame** that was really played the game saves by itself when Ageha is back in the hall
(`MainHallScreen.placePlayer` calls `autosave()`): the **Autosave** page on top of the journal. It is a page of its
own, so it never writes over the player's 7 pages, and the player can't write on it. "Autosaved" shows in the corner.

**Continue** on the title screen (grey while there is no save) opens the same list to load a save; it starts on the
newest one. Loading makes all places new (like New Game) and then puts back what was saved.

What a save holds (`SaveSystem.save`): the place Ageha is in, where he stands and which way he looks; the day,
night or not, the flower night; the play time; and for **every** place what he has looked at (`Interactions.seenNames`)
plus the place's own things (`saveRoom` / `loadRoom` in the place, e.g. Ageha's room: Niri met, mirror, safe,
the flower dream seen). A new thing to remember in a place:

```java
@Override
protected void saveRoom(SaveData data) {
    data.put("candleLit", candleLit);
}

@Override
protected void loadRoom(SaveData data) {
    candleLit = data.getBoolean("candleLit", false);   // false = what it is in a save made before it existed
}
```

A new place must be added with `addPlace(...)` in `Main.addStoryScreens()` (not `GameApp.addScreen`), so it is saved
too, and give its name in the journal with `placeName()`. The saves are small files in the user's home folder
(Windows: `C:\Users\<name>\.prefs\eclosion-save-0` = autosave, `-1` ... `-7` = the pages); deleting them deletes the saves.

## Sizes

The places are drawn at different scales, so Ageha's height (`agehaH`) is set per place, matched by things
drawn in more than one picture (the doors, the window): room **98**, corridor **84**, main hall **87**.
Other characters are sized from Ageha: Bluma as tall as him, Niri **90%** (`NIRI_HEIGHT`).
Dialogue portraits have a height per character in `DialogueBox.PORTRAIT_HEIGHTS`.

## Dialogue voices

Every speaker has the same soft "blip" while their text is typed, at their own pitch (`DialogueBox.VOICE_PITCH`).
Niri has his own blip (`dialogue_blip_niri.wav`, `DialogueBox.VOICE_SOUND`). Names have their own colour
(`DialogueBox.NAME_COLORS`).

## Assets (`src/main/resources`)

| Folder | Contents |
|---|---|
| `textures/rooms` | Room pictures |
| `textures/props` | Furniture cut out of the room pictures (drawn over Ageha), the bed with Ageha in it (`ageha_bed_*`) |
| `textures/sprites` | Walk frames: `ageha_walk_<down/up/left/right>_<1-3>`, `bluma_walk_...`, `niri_walk_...` |
| `textures/portraits` | Dialogue portraits. In use: `ageha_neutral`, `bluma_neutral`, `niri_laugh`, `niri_sad`. Ready for later: `ageha_eyes_closed/serious/small_smile`, `bluma_sad/surprised/worried`, `niri_happy/smile`, `hal_base` |
| `textures/ui`, `textures/Background` | The title screen picture (`title_screen.png`), minigame 2 backgrounds |
| `textures/curtains` | The frames of the day/night curtain videos (`evening/`, `morning/`, made by the team) |
| `audio` | Sound effects and music – sources and licences in `audio/CREDITS.txt` |
| `fonts` | DotGothic16 (pixel font for the text) and Grenze Gotisch (the words of the opening and the dream lines), both SIL Open Font License. Pirata One and Jacquard 24 (OFL, minigame 1: the Flowers / Health box and the numbers that pop up; `ui/GameFont`). Waiting for the Sunrise (OFL) is the handwriting of the intro cards (baked into the pictures) and of the opening words |

## Still to do (placeholders in the code)

- Mirror cutscene in Ageha's room (`AgehaRoomScreen`)
- The phone in the corridor (dialing)
- Real code for the safe (`SAFE_CODE`) and what is inside
- The other exits of the main hall and the second floor (`addExitNotMadeYet` in `MainHallScreen`)
- Keeping the minigame rewards (`TODO` in `Floor1FlowerScreen`); once they are kept somewhere, add them to `SaveSystem.save` / `load`
