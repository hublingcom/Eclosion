package nl.saxion.game.eclosion.rooms;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.game.eclosion.ui.DialogueLine;
import nl.saxion.game.eclosion.ui.NightClock;
import nl.saxion.game.eclosion.ui.ScreenFader;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The cutscenes with Ageha in his bed, played in his room. Each one is a list of steps:
 *
 * {@link #OPENING} - the start of the game. Four card pictures (red chalk handwriting on the dark charcoal
 *   background, textures/cutscenes/intro_card_1..4), one after the other without fades (each stays 4 seconds; a
 *   click / key makes it go sooner; between them the sound of a slide projector changing the slide, not after the
 *   last one), with the projector running in the background: "This is the very beginning / of a new cycle", "Hold my hand, Ageha",
 *   "It's time to leave this place behind us", "Forever". Then at once the room: Ageha sleeps,
 *   three knocks, he doesn't wake up. White handwritten words (Gaegu, like the cards) are typed over the room
 *   ("Ignore it", "Forget it,"), then the screen goes black and fills with "Forget it". "Forget" is typed in the
 *   middle and gets three # signs (a name he can't remember), each with a hard hit. The room comes back, quicker
 *   knocks wake him up: he opens his eyes and says "...". There is no getting-up animation: the screen goes black and he stands next to the bed.
 *
 * {@link #GO_TO_SLEEP} - at night, E at the bed. A short black, then he lies in bed and slowly closes
 *   his eyes. Black while the night passes, then the morning: he opens his eyes and stands next to
 *   the bed again.
 *
 * {@link #FLOWER_DREAM_NIGHT} - the first night after the flower minigame: like GO_TO_SLEEP, but after he falls
 *   asleep the room goes black and he dreams (pictures from textures/cutscenes, the whole drawing in the middle on
 *   black; the lines in gothic letters at the bottom, no box, no portraits; only "Wake up." trembles):
 *   Ageha in the flowers with closed eyes; with open eyes ("Where am I?", "I can't move my body..." - his inner
 *   voice, no name); black; Hal with his face in the dark ("How long are you planning to ignore it.", "Wake up." -
 *   dark red under his censored name ###); black; a hand reaching out, at once ("You murderer", a little slower,
 *   can't be skipped). Then at once (no fade) it is morning, a knock, and he wakes up.
 *
 * Change the order or the timing in those lists. The room is told what to show through {@link Room}.
 */
class BedCutscene {

    /** What the cutscene needs from the room it plays in. */
    interface Room {
        /** Show this bed picture (one of the pictures below) and hide the others. */
        void showBedPicture(String picture);

        /** Lines in the text box (no portraits); the cutscene waits until {@link #textFinished()}. */
        void say(DialogueLine... lines);

        /** Called while the screen is black at the end: Ageha is out of bed now. */
        void outOfBed();

        /** Called while the screen is black at night: Ageha lies in bed now (eyes open). */
        void lieDown();

        /** Called while the screen is black after he fell asleep: the night is over. */
        void nightIsOver();
    }

    // ---------- the bed pictures (props of the room) ----------
    static final String EMPTY_BED = "ageha_bed";
    static final String ASLEEP = "ageha_bed_sleeping";
    static final String HALF_OPEN = "ageha_bed_halfopen";
    static final String AWAKE = "ageha_bed_awake";
    static final String[] BED_WITH_AGEHA = {ASLEEP, HALF_OPEN, AWAKE};

    // ---------- the dream (full-screen pictures, textures/cutscenes) ----------
    private static final String DREAM_AGEHA_CLOSED = "ageha_flowers_night_eyes_closed";
    private static final String DREAM_AGEHA_OPEN = "ageha_flowers_night_eyes_open";
    private static final String DREAM_HAL_DARK = "hal_upper_night_dark";
    private static final String DREAM_HAND = "hand_reaching_night";
    private static final String[] DREAM_PICTURES = {DREAM_AGEHA_CLOSED, DREAM_AGEHA_OPEN, DREAM_HAL_DARK, DREAM_HAND};
    private static final float DREAM_FADE = 1.2f;            // seconds for one picture to fade into the next
    private static final float DREAM_CUT = 0.15f;            // ... or almost at once (the hand)
    private static final float TO_BLACK = 0.8f;              // a picture fading to black between Ageha and Hal, Hal and the hand
    private static final float BLACK_BETWEEN = 1.4f;         // how long it stays black there
    // the whole drawing stands in the middle, as high as the screen, on black; the text at the bottom, no box
    private static final Map<String, Texture> dreamTextures = new HashMap<>();
    /** The dark charcoal picture used instead of plain black (behind the dream and the words of the opening). */
    private static final String BACKGROUND = "dream_background";
    private static final float SHADE_HEIGHT = 190;           // the soft dark fade at the bottom, behind the text
    private static final float SHADE_DARKNESS = 0.6f;        // how dark it is at the very bottom
    // the dream lines: gothic letters (like "Forget it"), in the middle at the bottom, typed; only "Wake up." trembles
    private static final String DREAM_FONT = "dream_line_text";
    private static final float DREAM_LINE_Y = 104;           // the middle of the line (from the bottom of the screen)
    private static final float DREAM_NAME_GAP = 44;          // Hal's ### above his line
    private static final float DREAM_LETTERS = 22;           // letters per second (the same as "Ignore it")
    private static final Color AGEHA_THOUGHT = new Color(226 / 255f, 222 / 255f, 230 / 255f, 1f);   // pale white
    private static final Color HAL_LINE = new Color(200 / 255f, 30 / 255f, 34 / 255f, 1f);          // dark red
    private static final Color HAL_NAME = new Color(165 / 255f, 42 / 255f, 62 / 255f, 1f);          // his bordeaux
    private static final String NAME_FLICKER = "%&@*?";      // what a # of his name turns into for a moment

    // ---------- the text cards at the very start (red handwriting on the charcoal background) ----------
    // the cards are finished pictures (textures/cutscenes/intro_card_1..4.png, 1920 x 1080): the charcoal background
    // with the words in red chalk handwriting (made from the font Nothing You Could Do, OFL, by a script)
    private static final String[] CARD_PICTURES = {"intro_card_1", "intro_card_2", "intro_card_3", "intro_card_4"};
    private static final float CARD_HOLD = 4.0f;             // a card stays 4 seconds, then the next one is there at once (no fade)
    // sfx_slide_change (0.5 s): the lever, the rattle, then the big clack of the slide at 0.37 s; the card changes
    // exactly on that clack, and the sound is over just after it
    private static final float SLIDE_CLACK = 0.37f;
    // a slide projector running in the background while the cards are shown (comes and goes with the background)
    private static final String PROJECTOR_LOOP = "audio/sfx_projector_loop.wav";
    private static final float PROJECTOR_VOLUME = 0.35f;
    private static final float WAKE_UP_SHAKE = 2.4f;         // how much "Wake up." trembles (pixels)
    private static final float INTO_THE_DREAM = 1.4f;        // the room slowly going black before the dream
    private static final float LAST_LINE_HOLD = 0.35f;       // "You murderer" is there this long, then the room (no click needed)
    private static final float SLOW_LETTERS = 12;            // "You murderer": letters per second (normal: 22)

    // ---------- the words over the room: white, typed letter by letter, trembling ----------
    private static final String BIG_FONT = "opening_big_text";
    private static final String FLOOD_FONT = "opening_flood_text";
    private static final String HANDWRITING = "fonts/Gaegu-Regular.ttf";
    private static final Color TEXT_COLOR = new Color(235 / 255f, 232 / 255f, 228 / 255f, 1f);
    private static final float LETTERS_PER_SECOND = 22;      // "Ignore it", "Forget it,": a bit slower than the text box (40)
    private static final float SLOW_LETTERS_PER_SECOND = 5;  // "Forget": slowly, letter by letter
    private static final float TEXT_HOLD = 0.8f, TEXT_FADE_OUT = 0.4f, TEXT_GAP = 0.25f;
    private static final float SHAKE = 1.2f;                 // how much the words tremble (pixels)

    // "Forget ###": the # signs come one by one, a hard hit with each; the line shakes harder with each #
    private static final float FIRST_HASH_PAUSE = 0.6f;      // after "Forget" is typed
    private static final float HASH_DELAY = 1.3f;            // between the # signs
    private static final float HASH_HOLD = 0.4f, HASH_FADE_OUT = 0f, HASH_GAP = 0f;   // cut off right after the last #
    private static final float HASH_SHAKE = 1.4f;            // extra trembling per #

    // "Forget" with each #: white -> red at the first #, then a deeper, darker red; the # signs stay white
    private static final Color[] WORD_REDS = {
            new Color(200 / 255f, 30 / 255f, 34 / 255f, 1f),     // after the 1st #
            new Color(150 / 255f, 14 / 255f, 20 / 255f, 1f),     // after the 2nd #
            new Color(105 / 255f, 4 / 255f, 10 / 255f, 1f)};     // after the 3rd #: dark blood red
    private static final float RED_FADE_TIME = 0.35f;        // how fast the colour changes after each #

    // the screen filling up with "Forget it"; the words stay while "Forget" is typed in the middle
    private static final int FLOOD_WORDS = 60;
    private static final float FLOOD_INTERVAL = 0.05f;       // a new word every ... seconds
    private static final float FLOOD_HOLD = 0.6f;            // all words there, before "Forget" starts
    private static final float FLOOD_DIM = 0.45f;            // the words get dimmer while "Forget" is typed ...
    private static final float FLOOD_FADE_OUT = 1.2f;        // ... and fade away once it is there
    private static final float[][] FLOOD_SPOTS = floodSpots(); // x, y (0..1 of the screen), brightness

    private static final float DARK_TIME = 0.4f;             // the room going black after "Forget it,"
    private static final float NIGHT_PASSING = 1.6f;         // how long it stays black while he sleeps
    private static final float GETTING_UP = 0.6f;            // how long it stays black while he gets up
    private static final float LYING_DOWN = 0.6f;            // how long it stays black while he lies down

    // ---------- the steps ----------
    private enum Kind { PICTURE, WAIT, SOUND, DARK, LIGHT, TYPE_TEXT, FLOOD, SAY, LIE_DOWN, SLEEP, STAND_UP, DREAM, DREAM_LINE, CARD, MORNING, CLOCK }

    /**
     * One step of the cutscene. count = number of # signs (TYPE_TEXT) or flood words (FLOOD);
     * lines = the text box (SAY); fade = how long a dream picture takes to come in (DREAM).
     * DREAM_LINE: value = the line, count = 0 Ageha's thoughts / 1 Hal / 2 Hal trembling, fade = letters per second,
     * seconds > 0: goes on by itself that long after it is typed (0 = waits for the player).
     */
    private record Step(Kind kind, String value, float seconds, int count, DialogueLine[] lines, float fade) {
        Step(Kind kind, String value, float seconds, int count) {
            this(kind, value, seconds, count, null, 0);
        }

        Step(Kind kind, String value, float seconds) {
            this(kind, value, seconds, 0);
        }
    }

    private static Step picture(String bedPicture) {
        return new Step(Kind.PICTURE, bedPicture, 0);
    }

    private static Step waitFor(float seconds) {
        return new Step(Kind.WAIT, null, seconds);
    }

    private static Step sound(String sfx) {
        return new Step(Kind.SOUND, sfx, 0);
    }

    /** White words typed letter by letter in the middle, then they fade away. */
    private static Step typeText(String text) {
        return new Step(Kind.TYPE_TEXT, text, text.length() / LETTERS_PER_SECOND + TEXT_HOLD + TEXT_FADE_OUT + TEXT_GAP);
    }

    /** Words typed slowly, then # signs added one by one with a hard hit (a name he can't remember). */
    private static Step typeTextWithHashes(String text, int hashes) {
        return new Step(Kind.TYPE_TEXT, text, text.length() / SLOW_LETTERS_PER_SECOND + FIRST_HASH_PAUSE
                + HASH_DELAY * (hashes - 1) + HASH_HOLD + HASH_FADE_OUT + HASH_GAP, hashes);
    }

    /** The same words appear again and again until they cover the whole screen (they stay for the next step). */
    private static Step flood(String text) {
        return new Step(Kind.FLOOD, text, FLOOD_WORDS * FLOOD_INTERVAL + FLOOD_HOLD, FLOOD_WORDS);
    }

    /** The whole screen fades to black. */
    private static Step dark() {
        return dark(DARK_TIME);
    }

    private static Step dark(float seconds) {
        return new Step(Kind.DARK, null, seconds);
    }

    /** The black is gone at once: the room is back. */
    private static Step light() {
        return new Step(Kind.LIGHT, null, 0);
    }

    /** Ageha's inner voice (no name). */
    private static Step say(String text) {
        return say(DialogueLine.narration(text));
    }

    /** One or more boxes of text; the cutscene goes on when the player has read them. */
    private static Step say(DialogueLine... lines) {
        return new Step(Kind.SAY, null, 0, 0, lines, 0);
    }

    /** A card: one of the card pictures over the whole screen. */
    private static Step card(String picture) {
        return new Step(Kind.CARD, picture, 0);
    }

    /** A dream line of Ageha's inner voice (no name); the cutscene goes on when the player clicks / presses a key. */
    private static Step ageha(String text) {
        return new Step(Kind.DREAM_LINE, text, 0, 0, null, DREAM_LETTERS);
    }

    /** A dream line of Hal, under his censored name (###). */
    private static Step hal(String text) {
        return hal(text, DREAM_LETTERS);
    }

    /** ... typed at its own speed (letters per second). */
    private static Step hal(String text, float lettersPerSecond) {
        return new Step(Kind.DREAM_LINE, text, 0, 1, null, lettersPerSecond);
    }

    /** A line of Hal the player can't skip or click away: it goes on by itself `hold` seconds after it is typed. */
    private static Step halThenGoOn(String text, float lettersPerSecond, float hold) {
        return new Step(Kind.DREAM_LINE, text, hold, 1, null, lettersPerSecond);
    }

    /** A dream line of Hal that trembles (with his name above it). */
    private static Step halTrembling(String text) {
        return new Step(Kind.DREAM_LINE, text, 0, 2, null, DREAM_LETTERS);
    }

    /** A full-screen dream picture fades in over the one before (or over the black), then stays. */
    private static Step dream(String picture, float stay) {
        return dream(picture, DREAM_FADE, stay);
    }

    private static Step dream(String picture, float fade, float stay) {
        return new Step(Kind.DREAM, picture, fade + stay, 0, null, fade);
    }

    /** The last dream picture fades away to black. */
    private static Step dreamEnds() {
        return dreamEnds(DREAM_FADE);
    }

    /** ... in this many seconds (the next dream picture then comes in over the black). */
    private static Step dreamEnds(float fade) {
        return new Step(Kind.DREAM, null, fade, 0, null, fade);
    }

    /** It is morning at once (while the screen is black, without a fade): the night is over. */
    private static Step morning() {
        return new Step(Kind.MORNING, null, 0);
    }

    /** The dream is over at once (no fade): with light() the room is there straight away. */
    private static Step dreamGone() {
        return new Step(Kind.DREAM, null, 0, 0, null, 0);
    }

    /** All black at once (the room can't be seen). */
    private static Step black() {
        return dark(0);
    }

    /** The room slowly comes out of the black. */
    private static Step light(float seconds) {
        return new Step(Kind.LIGHT, null, seconds);
    }


    /** Black, then he lies in bed (eyes open). */
    private static Step lieDown() {
        return new Step(Kind.LIE_DOWN, null, 0);
    }

    /** Black while the night passes, then the room comes back in the morning (he still lies in bed). */
    private static Step sleep() {
        return new Step(Kind.SLEEP, null, 0);
    }

    /** Over the black: the clock races through the night (Dawon); the next step comes when it is done. */
    private static Step nightClock() {
        return new Step(Kind.CLOCK, null, 0);
    }

    /** Black, then he stands next to the bed. */
    private static Step standUp() {
        return new Step(Kind.STAND_UP, null, 0);
    }

    private static final Step[] OPENING = {
            black(), picture(ASLEEP),                            // black; behind it he sleeps in his bed
            waitFor(1.0f),
            card("intro_card_1"),                                // "This is the very beginning / of a new cycle"
            card("intro_card_2"),                                // "Hold my hand, Ageha"
            card("intro_card_3"),                                // "It's time to leave this place behind us"
            card("intro_card_4"),                                // "Forever"
            light(), sound(Sfx.KNOCK),                           // at once the room (no fade), he is asleep, and the knocks
            waitFor(1.4f),                                       // he doesn't wake up yet
            typeText("Ignore it"),
            typeText("Forget it"),
            dark(),                                              // from here on: all black
            flood("Forget it"),                                  // the whole screen fills with it ...
            typeTextWithHashes("Forget,", 3),                    // ... "Forget," in the middle, then #  ##  ###
            light(),                                             // right after the last #: black and words gone at once
            waitFor(0.4f),
            sound(Sfx.KNOCK_FAST), waitFor(0.5f),                // the knocks again, quicker now: they wake him up
            picture(HALF_OPEN), waitFor(0.5f),                   // he slowly opens his eyes
            picture(AWAKE), waitFor(1.2f),                       // and they stay open
            say("..."),                                          // then he gets up
            waitFor(0.4f),
            standUp(),                                           // black, then he stands by the bed
    };

    private static final Step[] GO_TO_SLEEP = {
            lieDown(),                                           // black, then he lies in bed at night
            picture(AWAKE), waitFor(1.2f),
            picture(HALF_OPEN), waitFor(0.7f),                   // he slowly closes his eyes
            picture(ASLEEP), waitFor(1.4f),
            sleep(),                                             // black: the clock races through the night (NightClock)
            waitFor(1.2f),                                       // morning, still asleep
            picture(HALF_OPEN), waitFor(0.5f),                   // he slowly opens his eyes
            picture(AWAKE), waitFor(1.0f),
            standUp(),                                           // black, then he stands by the bed
    };

    /**
     * GO_TO_SLEEP with the dream (the first night after the flower minigame): he falls asleep, the room goes
     * black, the dream plays; after "You murderer" it is morning at once (no fade), a knock, and he wakes up.
     */
    private static final Step[] FLOWER_DREAM_NIGHT = {
            lieDown(),                                           // black, then he lies in bed at night
            picture(AWAKE), waitFor(1.2f),
            picture(HALF_OPEN), waitFor(0.7f),                   // he slowly closes his eyes
            picture(ASLEEP), waitFor(1.4f),
            dark(INTO_THE_DREAM), waitFor(1.0f),                 // the room slowly goes black
            dream(DREAM_AGEHA_CLOSED, 2.8f),                     // Ageha in the flowers, eyes closed
            dream(DREAM_AGEHA_OPEN, 0.8f),                       // he opens his eyes
            ageha("Where am I?"),
            ageha("I can't move my body..."),
            dreamEnds(TO_BLACK), waitFor(BLACK_BETWEEN),         // all black between Ageha and Hal
            dream(DREAM_HAL_DARK, 0.8f),                         // Hal, his face in the dark, comes out of the black
            hal("How long are you planning to ignore it."),
            halTrembling("Wake up."),                            // the only line that trembles
            dreamEnds(TO_BLACK), waitFor(BLACK_BETWEEN),         // black again
            dream(DREAM_HAND, DREAM_CUT, 0.3f),                  // the hand reaching out, at once
            halThenGoOn("You murderer", SLOW_LETTERS, LAST_LINE_HOLD),   // can't be skipped; then at once ...
            dreamGone(), black(), nightClock(),                  // black: the clock races through the night (Dawon)
            morning(), light(),                                  // ... the room in the morning, he still sleeps
            sound(Sfx.KNOCK), waitFor(0.9f),                     // a knock wakes him up
            picture(HALF_OPEN), waitFor(0.5f),
            picture(AWAKE), waitFor(1.2f),
            standUp(),                                           // black, then he stands by the bed
    };

    /** Where the flood words go: a loose grid over the whole screen, in a random order (the same every time). */
    private static float[][] floodSpots() {
        Random random = new Random(7);
        List<float[]> spots = new ArrayList<>();
        int cols = 5, rows = 12;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = (c + 0.5f + (r % 2) * 0.5f - 0.25f + (random.nextFloat() - 0.5f) * 0.4f) / cols;
                float y = (r + 0.5f + (random.nextFloat() - 0.5f) * 0.3f) / rows;
                spots.add(new float[]{x, y, 0.45f + random.nextFloat() * 0.55f});
            }
        }
        Collections.shuffle(spots, random);
        return spots.toArray(new float[0][]);
    }

    // ---------- state ----------
    private final Room room;
    private final ScreenFader fader = new ScreenFader();
    private final NightClock clock = new NightClock();   // the night passing (Dawon), during sleep()
    private boolean clockDone = false;
    private final Random shake = new Random();
    private final GlyphLayout layout = new GlyphLayout();

    private Step[] script = OPENING;         // the cutscene that is playing
    private boolean playing = false;         // the cutscene is on (the player can't walk)
    private int stepIndex = 0;
    private float stepTimer = 0;
    private boolean waitingForText = false;  // a SAY step: wait until the player has read it
    private Kind blackout = null;            // LIE_DOWN, SLEEP or STAND_UP: fading to black and back
    private int lettersTyped = 0;            // for the typing sound
    private float slideStartedAt = -1;       // a CARD step: when the slide sound started (-1 = not yet)
    private float charcoal = 0;              // 0 = the "black" is plain black, 1 = the charcoal background (only for the cards)
    private Music projector;                 // the projector sound while the cards are shown (null = not playing)
    private int hashesShown = 0;             // for the hit with each #
    private String floodText = null;         // the flood words, while they are on screen
    private int floodCount = 0;
    private String dreamShown = null;        // the dream picture fading in (null = fading to black)
    private String dreamBefore = null;       // the dream picture it fades in over (null = black)
    private float dreamMix = 0;              // 0 = dreamBefore, 1 = dreamShown
    private float floodAlpha = 0;
    private float darkness = 0;              // 0 = the room, 1 = all black (while the words are shown)
    private boolean nightCounted = false;    // the NightClock already moved the day on in this cutscene
    private float skipHeld = 0;              // seconds the skip key has been held down

    // ---------- skipping (Dawon): hold Tab to jump to the end of the cutscene (handy when testing) ----------
    private static final int SKIP_KEY = Input.Keys.TAB;
    private static final float SKIP_HOLD = 0.7f;             // seconds to hold it (a short press does nothing)

    BedCutscene(Room room) {
        this.room = room;
        fader.fadeOutTime = 1.0f;   // slowly to black ...
        fader.fadeInTime = 1.0f;    // ... and slowly back
    }

    // ---------- what the room calls ----------
    /** The start of the game (Ageha asleep, the knocks, the words). */
    void startOpening() {
        start(OPENING);
    }

    /** At night, at the bed: he sleeps until the next morning (with the dream if flowerDream). */
    void startSleeping(boolean flowerDream) {
        start(flowerDream ? FLOWER_DREAM_NIGHT : GO_TO_SLEEP);
    }

    private void start(Step[] steps) {
        script = steps;
        playing = true;
        stepIndex = -1;
        waitingForText = false;
        blackout = null;
        floodText = null;
        floodCount = 0;
        darkness = 0;
        charcoal = 0;
        stopSounds();
        dreamShown = null;
        dreamBefore = null;
        nightCounted = false;
        skipHeld = 0;
        nextStep();
    }

    boolean isPlaying() {
        return playing;
    }

    /** True while the text box shows his "..." (then the room lets the text box work). */
    boolean isWaitingForText() {
        return waitingForText;
    }

    /** The room calls this when the text of a SAY step is closed. */
    void textFinished() {
        if (waitingForText) {
            waitingForText = false;
            nextStep();
        }
    }

    void update(float delta) {
        if (!playing) {
            return;
        }
        // hold Tab: skip to the end (not while the text box waits for the player: Enter closes that one)
        if (!waitingForText && Gdx.input.isKeyPressed(SKIP_KEY)) {
            skipHeld += delta;
            if (skipHeld >= SKIP_HOLD) {
                skipToEnd();
                return;
            }
        } else {
            skipHeld = 0;
        }
        if (blackout != null) {
            updateBlackout(delta);
            return;
        }
        stepTimer += delta;
        if (stepIndex >= script.length) {
            return;
        }
        Step step = script[stepIndex];
        // the charcoal background is only there while the text cards are shown; the rest of the cutscene is black
        charcoal = step.kind() == Kind.CARD ? 1 : 0;         // at once, like the cards
        updateProjector();
        if (step.kind() == Kind.CARD) {
            updateCard();                        // waits for the player, not for the time
            return;
        }
        if (step.kind() == Kind.DREAM_LINE) {
            updateDreamLine(step);               // waits for the player, not for the time
            return;
        }
        if (step.kind() == Kind.CLOCK) {
            clock.update(delta);                 // waits for the clock, not for the time
            if (!clock.isRunning()) {
                nightCounted = true;
                nextStep();
            }
            return;
        }
        switch (step.kind()) {
            case DARK -> darkness = Math.min(1, stepTimer / step.seconds());
            case LIGHT -> darkness = Math.max(0, 1 - stepTimer / step.seconds());
            case DREAM -> dreamMix = Math.min(1, stepTimer / step.fade());
            case FLOOD -> updateFlood(step);
            case TYPE_TEXT -> updateTyping(step);
            default -> { }
        }
        if (stepTimer >= step.seconds()) {
            if (step.kind() == Kind.FLOOD) {
                floodCount = step.count();
            }
            nextStep();
        }
    }

    /** Draws the black, the words and the fade (over the room, under the text box). */
    void render(float worldW, float worldH) {
        if (playing && blackout == null) {
            drawDarkness(worldW, worldH);
            GameApp.enableTransparency();
            GameApp.startSpriteRendering();
            drawDream(worldW, worldH);
            drawDreamLine(worldW);
            drawCard(worldW, worldH);
            drawFlood(worldW, worldH);
            drawLine(worldW, worldH);
            GameApp.endSpriteRendering();
            GameApp.disableTransparency();
        }
        fader.render(worldW, worldH);
        clock.render(worldW, worldH);            // only while the night is passing
        drawSkipHint(worldW);
    }

    /** Grenze Gotisch for the words; call when the room is shown. */
    static void loadFonts() {
        // the words of the opening in the same handwriting as the cards (Gaegu, OFL, Latin letters only)
        GameApp.addFont(BIG_FONT, smoothFont(HANDWRITING, 72));
        GameApp.addFont(FLOOD_FONT, smoothFont(HANDWRITING, 46));
        GameApp.addFont(DREAM_FONT, gothicFont(46));
    }

    static void disposeFonts() {
        GameApp.disposeFont(BIG_FONT);
        GameApp.disposeFont(FLOOD_FONT);
        GameApp.disposeFont(DREAM_FONT);
    }

    /**
     * The dream pictures; call when the room is shown.
     * Loaded with mipmaps: the drawings (1254 x 1254) are drawn smaller, and this keeps their thin lines clean.
     */
    static void loadPictures() {
        for (String picture : DREAM_PICTURES) {
            Texture texture = new Texture(Gdx.files.internal("textures/cutscenes/" + picture + ".png"), true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            dreamTextures.put(picture, texture);
        }
        for (String picture : CARD_PICTURES) {
            Texture texture = new Texture(Gdx.files.internal("textures/cutscenes/" + picture + ".png"), true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            dreamTextures.put(picture, texture);
        }
        Texture background = new Texture(Gdx.files.internal("textures/cutscenes/" + BACKGROUND + ".png"));
        background.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        dreamTextures.put(BACKGROUND, background);
    }

    static void disposePictures() {
        for (Texture texture : dreamTextures.values()) {
            texture.dispose();
        }
        dreamTextures.clear();
    }

    /**
     * Jumps to the end of the cutscene, as if all of it was played: the night is counted (the day goes on) if it
     * still had to pass, the morning comes, and Ageha stands next to his bed. Sounds and pictures stop at once.
     */
    void skipToEnd() {
        boolean nightStillToCome = false, morningStillToCome = false;
        int from = Math.max(0, stepIndex);
        for (int i = from; i < script.length; i++) {
            Kind k = script[i].kind();
            if ((k == Kind.SLEEP || k == Kind.CLOCK) && !nightCounted) nightStillToCome = true;
            if (k == Kind.SLEEP || k == Kind.CLOCK || k == Kind.MORNING) morningStillToCome = true;
        }
        if (nightStillToCome) {
            if (clock.isRunning()) {
                clock.skipToEnd();               // the clock was racing: it moves the day on itself
            } else {
                NightClock.day++;                // the clock didn't start yet: move the day on here
            }
            nightCounted = true;
        }
        if (morningStillToCome) {
            room.nightIsOver();
        }
        room.outOfBed();
        stopSounds();
        dreamShown = null;
        dreamBefore = null;
        dreamMix = 0;
        floodText = null;
        floodCount = 0;
        darkness = 0;
        charcoal = 0;
        blackout = null;
        waitingForText = false;
        skipHeld = 0;
        stepIndex = script.length;
        playing = false;
        fader.clear();                           // straight back to the room (no black left over)
    }

    /** Bottom right while a cutscene plays: "Hold TAB to skip", with a small bar that fills while it is held. */
    private void drawSkipHint(float worldW) {
        if (!playing || waitingForText) {
            return;
        }
        float k = Math.min(1f, skipHeld / SKIP_HOLD);
        float x = worldW - 30, y = 32;
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        BitmapFont font = GameApp.getFont(DialogueBox.TEXT_FONT);
        String text = "Hold TAB to skip";
        layout.setText(font, text);
        font.setColor(0.85f, 0.83f, 0.8f, 0.55f + 0.45f * k);
        font.draw(GameApp.getSpriteBatch(), layout, Math.round(x - layout.width), Math.round(y + layout.height / 2 + 6));
        font.setColor(Color.WHITE);
        GameApp.endSpriteRendering();
        if (k > 0) {
            GameApp.startShapeRenderingFilled();
            GameApp.drawRect(x - layout.width, y - 12, layout.width, 3, new Color(1, 1, 1, 0.2f));
            GameApp.drawRect(x - layout.width, y - 12, layout.width * k, 3, new Color(0.85f, 0.83f, 0.8f, 0.9f));
            GameApp.endShapeRendering();
        }
        GameApp.disableTransparency();
    }

    // ---------- going through the steps ----------
    /** Starts the next step; steps that take no time are done straight away. */
    private void nextStep() {
        stepTimer = 0;
        lettersTyped = 0;
        hashesShown = 0;
        slideStartedAt = -1;
        if (dreamShown == null && dreamMix >= 1) {
            dreamBefore = null;                  // the last dream picture has faded to black: the dream is over
        }
        while (++stepIndex < script.length) {
            Step step = script[stepIndex];
            if (step.kind() != Kind.FLOOD && step.kind() != Kind.TYPE_TEXT) {
                floodText = null;                // the flood only stays for the line that follows it
            }
            switch (step.kind()) {
                case PICTURE -> room.showBedPicture(step.value());
                case SOUND -> Sfx.play(step.value());
                case MORNING -> room.nightIsOver();
                case CLOCK -> {
                    if (!nightCounted) {
                        clock.start();           // the clock races through the night (in update)
                        return;
                    }
                }
                case LIGHT -> {
                    if (step.seconds() <= 0) {
                        darkness = 0;            // at once
                    } else {
                        return;                  // slowly (in update)
                    }
                }
                case DARK -> {
                    if (step.seconds() <= 0) {
                        darkness = 1;            // at once
                    } else {
                        return;                  // slowly (in update)
                    }
                }
                case DREAM -> {                  // the next picture fades in over the one before
                    if (step.value() == null && step.fade() <= 0) {
                        dreamShown = null;       // dreamGone(): the dream is over at once
                        dreamBefore = null;
                        continue;
                    }
                    dreamBefore = dreamShown;
                    dreamShown = step.value();
                    dreamMix = 0;
                    return;
                }
                case SAY -> {
                    room.say(step.lines());
                    waitingForText = true;
                    return;
                }
                case LIE_DOWN, SLEEP, STAND_UP -> {
                    blackout = step.kind();
                    clockDone = false;
                    fader.blackTime = switch (step.kind()) {
                        case SLEEP -> NIGHT_PASSING;
                        case LIE_DOWN -> LYING_DOWN;
                        default -> GETTING_UP;
                    };
                    if (darkness >= 1) {         // already black: no fade, no flash of the room
                        darkness = 0;
                        dreamBefore = null;
                        fader.goBlack();
                    } else {
                        fader.fadeOut();
                    }
                    return;
                }
                default -> {                     // the other steps take time
                    return;
                }
            }
        }
        playing = false;                         // all steps done: the player can walk again
    }

    /** Fading to black and back; while it is black he lies down, the night passes or he gets up. */
    private void updateBlackout(float delta) {
        fader.update(delta);
        if (fader.isDoneFadingOut()) {
            // while it is black after he fell asleep, the clock races through the night (Dawon)
            if (blackout == Kind.SLEEP && !clockDone) {
                if (!clock.isRunning()) {
                    clock.start();
                }
                clock.update(delta);
                if (clock.isRunning()) {
                    return;
                }
                clockDone = true;
                nightCounted = true;
            }
            switch (blackout) {
                case LIE_DOWN -> room.lieDown();
                case SLEEP -> room.nightIsOver();
                default -> room.outOfBed();
            }
            fader.fadeIn();
        } else if (!fader.busy()) {
            blackout = null;                     // the screen is back
            nextStep();
        }
    }

    private void updateFlood(Step step) {
        floodText = step.value();
        floodAlpha = 1;
        int shown = Math.min(step.count(), (int) (stepTimer / FLOOD_INTERVAL));
        for (int i = floodCount; i < shown; i++) {
            if (i % 2 == 0) {                    // a soft blip with every other word
                GameApp.getSound(DialogueBox.BLIP_SOUND).play(0.16f * Sfx.volume, 0.75f + (i % 5) * 0.04f, 0f);
            }
        }
        floodCount = shown;
    }

    /** A dream line: typed letter by letter; a key or click shows it all, the next one goes on. */
    private void updateDreamLine(Step step) {
        int letters = dreamLetters(step);
        boolean hal = step.count() >= 1;
        boolean slow = step.fade() < DREAM_LETTERS;
        for (int i = lettersTyped; i < letters; i++) {
            if ((slow || i % 2 == 0) && Character.isLetter(step.value().charAt(i))) {
                // Hal: low voice; Ageha's thoughts: quieter, like his inner voice in the text box
                GameApp.getSound(DialogueBox.BLIP_SOUND).play((hal ? 0.26f : 0.16f) * Sfx.volume, hal ? (slow ? 0.66f : 0.74f) : 0.95f, 0f);
            }
        }
        lettersTyped = letters;
        // a line with its own time (seconds > 0) goes on by itself that long after it is fully typed
        float typedTime = step.value().length() / step.fade();
        if (step.seconds() > 0 && stepTimer >= typedTime + step.seconds()) {
            nextStep();
            return;
        }
        if (step.seconds() > 0) {
            return;                              // a line that goes on by itself can't be skipped with a click
        }
        if (goOnPressed()) {
            if (letters < step.value().length()) {
                stepTimer = 9999;                // show the whole line at once
                lettersTyped = step.value().length();
            } else {
                nextStep();
            }
        }
    }

    /** The projector runs in the background as long as the charcoal background is there, just as loud as it is seen. */
    private void updateProjector() {
        if (charcoal > 0 && projector == null) {
            projector = Gdx.audio.newMusic(Gdx.files.internal(PROJECTOR_LOOP));
            projector.setLooping(true);
            projector.setVolume(0);
            projector.play();
        }
        if (projector != null) {
            projector.setVolume(PROJECTOR_VOLUME * Sfx.volume * charcoal);
            if (charcoal <= 0) {
                stopSounds();
            }
        }
    }

    /** Stops the projector at once (also when the room is left). */
    void stopSounds() {
        if (projector != null) {
            projector.stop();
            projector.dispose();
            projector = null;
        }
    }

    /**
     * A card: there at once; after CARD_HOLD seconds (or a click / key) the next step comes at once.
     * Before the next card the slide projector changes the slide: its sound starts a little earlier, so the card
     * changes exactly on the big clack (SLIDE_CLACK) and the sound ends just after it. After the last card: no sound.
     */
    private void updateCard() {
        boolean nextIsCard = stepIndex + 1 < script.length && script[stepIndex + 1].kind() == Kind.CARD;
        if (!nextIsCard) {
            if (stepTimer >= CARD_HOLD || goOnPressed()) {
                nextStep();
            }
            return;
        }
        if (slideStartedAt < 0 && (stepTimer >= CARD_HOLD - SLIDE_CLACK || goOnPressed())) {
            Sfx.play(Sfx.SLIDE_CHANGE);
            slideStartedAt = stepTimer;
        }
        if (slideStartedAt >= 0 && stepTimer - slideStartedAt >= SLIDE_CLACK) {
            nextStep();                          // on the clack: the next card
        }
    }

    /** Space, Enter, E or a left click: go on (the same keys as the text box). */
    private static boolean goOnPressed() {
        return GameApp.isKeyJustPressed(Input.Keys.SPACE) || GameApp.isKeyJustPressed(Input.Keys.ENTER)
                || GameApp.isKeyJustPressed(Input.Keys.E) || GameApp.isButtonJustPressed(Input.Buttons.LEFT);
    }

    private int dreamLetters(Step step) {
        return Math.min(step.value().length(), (int) (stepTimer * step.fade()));
    }

    private void updateTyping(Step step) {
        boolean withHashes = step.count() > 0;
        float speed = withHashes ? SLOW_LETTERS_PER_SECOND : LETTERS_PER_SECOND;
        int letters = Math.min(step.value().length(), (int) (stepTimer * speed));
        for (int i = lettersTyped; i < letters; i++) {
            if ((withHashes || i % 2 == 0) && Character.isLetter(step.value().charAt(i))) {
                GameApp.getSound(DialogueBox.BLIP_SOUND).play(0.22f * Sfx.volume, withHashes ? 0.7f : 0.85f, 0f);
            }
        }
        lettersTyped = letters;

        float typed = step.value().length() / speed;
        if (floodText != null) {
            // the flood gets dimmer while the word is typed, then fades away
            floodAlpha = stepTimer < typed
                    ? 1 - (1 - FLOOD_DIM) * stepTimer / typed
                    : Math.max(0, FLOOD_DIM * (1 - (stepTimer - typed) / FLOOD_FADE_OUT));
            if (floodAlpha <= 0) {
                floodText = null;
            }
        }
        if (withHashes && stepTimer >= typed + FIRST_HASH_PAUSE) {
            int shown = Math.min(step.count(), (int) ((stepTimer - typed - FIRST_HASH_PAUSE) / HASH_DELAY) + 1);
            if (shown > hashesShown) {
                Sfx.play(Sfx.KNOCK_HARD);        // a hard hit with each #
                hashesShown = shown;
            }
        }
    }

    // ---------- drawing ----------
    /**
     * The "black" of the cutscene, fading in over the room. Behind the text cards it is the dark, cloudy charcoal
     * picture (textures/cutscenes/dream_background.png); behind the dream and the words it is plain black.
     */
    private void drawDarkness(float worldW, float worldH) {
        if (darkness <= 0) {
            return;
        }
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(-10, -10, worldW + 20, worldH + 20, new Color(0, 0, 0, darkness));
        GameApp.endShapeRendering();
        if (charcoal > 0) {
            GameApp.enableTransparency();
            GameApp.startSpriteRendering();
            drawCharcoal(darkness * charcoal, worldW, worldH);
            GameApp.endSpriteRendering();
        }
        GameApp.disableTransparency();
    }

    /** The charcoal picture over the whole screen (call between start/endSpriteRendering). */
    private void drawCharcoal(float alpha, float worldW, float worldH) {
        SpriteBatch batch = GameApp.getSpriteBatch();
        batch.setColor(1, 1, 1, alpha);
        batch.draw(dreamTextures.get(BACKGROUND), -10, -10, worldW + 20, worldH + 20);
        batch.setColor(Color.WHITE);
    }

    /**
     * The dream: the whole drawing (never cut off) as high as the screen in the middle, black on both sides.
     * A soft dark fade at the bottom for the text.
     */
    private void drawDream(float worldW, float worldH) {
        if (dreamShown == null && dreamBefore == null) {
            return;
        }
        if (dreamShown != null) {
            if (dreamBefore != null) {
                drawDreamPicture(dreamBefore, 1, worldW, worldH);
            }
            drawDreamPicture(dreamShown, dreamMix, worldW, worldH);
        } else {
            drawDreamPicture(dreamBefore, 1 - dreamMix, worldW, worldH);   // the last picture fading to black
        }
        // the dark fade at the bottom (over black it can't be seen, so it can always be drawn)
        Color dark = new Color(0, 0, 0, SHADE_DARKNESS), clear = new Color(0, 0, 0, 0);
        GameApp.endSpriteRendering();
        GameApp.enableTransparency();                // (ending the sprite batch switches blending off)
        GameApp.startShapeRenderingFilled();
        // colours: bottom-left, bottom-right, top-right, top-left
        GameApp.getShapeRenderer().rect(-10, -10, worldW + 20, SHADE_HEIGHT + 10, dark, dark, clear, clear);
        GameApp.endShapeRendering();
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
    }

    /** The card picture over the whole screen. */
    private void drawCard(float worldW, float worldH) {
        if (stepIndex >= script.length || script[stepIndex].kind() != Kind.CARD) {
            return;
        }
        GameApp.getSpriteBatch().draw(dreamTextures.get(script[stepIndex].value()), 0, 0, worldW, worldH);
    }

    /** The dream line in the middle at the bottom (with a dark edge so it can be read on the picture). */
    private void drawDreamLine(float worldW) {
        if (stepIndex >= script.length || script[stepIndex].kind() != Kind.DREAM_LINE) {
            return;
        }
        Step step = script[stepIndex];
        boolean hal = step.count() >= 1;
        String shown = step.value().substring(0, dreamLetters(step));
        BitmapFont font = GameApp.getFont(DREAM_FONT);
        layout.setText(font, step.value());                  // centred on the whole line, so it doesn't move while typed
        float shake = step.count() == 2 ? WAKE_UP_SHAKE : 0;   // only "Wake up." trembles
        float x = worldW / 2 - layout.width / 2 + jitter(shake);
        float y = DREAM_LINE_Y + layout.height / 2 + jitter(shake);
        Color color = hal ? HAL_LINE : AGEHA_THOUGHT;
        drawWithEdge(font, shown, x, y, color);
        if (hal) {
            drawHiddenName(worldW, y + DREAM_NAME_GAP, shake);
        }
        if (shown.length() == step.value().length() && (stepTimer % 1f) < 0.6f) {
            drawNextArrow(worldW);
        }
    }

    /** Text with a soft dark edge around it (drawn a few times in black, a little moved), then the text itself. */
    private void drawWithEdge(BitmapFont font, String text, float x, float y, Color color) {
        font.setColor(0, 0, 0, 0.55f);
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dy = -2; dy <= 2; dy += 2) {
                if (dx != 0 || dy != 0) {
                    font.draw(GameApp.getSpriteBatch(), text, Math.round(x + dx), Math.round(y + dy));
                }
            }
        }
        font.setColor(color);
        font.draw(GameApp.getSpriteBatch(), text, Math.round(x), Math.round(y));
    }

    /**
     * Hal's censored name: one # for each letter; now and then one of them flickers into another mark for a moment -
     * as if the name is almost there, but it can't be read (the same # as in "Forget ###"). It trembles with its line.
     */
    private void drawHiddenName(float worldW, float y, float shake) {
        StringBuilder marks = new StringBuilder();
        long tick = (long) (stepTimer * 9);                  // changes about 9 times a second
        for (int i = 0; i < 3; i++) {
            long seed = tick * 31 + i * 17;
            boolean flicker = (seed * 2654435761L >>> 7) % 23 == 0;
            marks.append(flicker ? NAME_FLICKER.charAt((int) (seed % NAME_FLICKER.length())) : '#');
        }
        BitmapFont font = GameApp.getFont(DialogueBox.NAME_FONT);
        layout.setText(font, marks);
        drawWithEdge(font, marks.toString(), worldW / 2 - layout.width / 2 + jitter(shake), y + jitter(shake), HAL_NAME);
    }

    /** The small blinking red arrow under the line: click or press a key to go on. */
    private void drawNextArrow(float worldW) {
        float ax = worldW / 2, ay = 40;
        GameApp.endSpriteRendering();
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.setColor(new Color(150 / 255f, 60 / 255f, 70 / 255f, 1f));
        GameApp.getShapeRenderer().triangle(ax - 7, ay + 6, ax + 7, ay + 6, ax, ay - 3);
        GameApp.endShapeRendering();
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
    }

    private void drawDreamPicture(String picture, float alpha, float worldW, float worldH) {
        if (alpha <= 0) {
            return;
        }
        SpriteBatch batch = GameApp.getSpriteBatch();
        batch.setColor(1, 1, 1, alpha);
        batch.draw(dreamTextures.get(picture), worldW / 2 - worldH / 2, 0, worldH, worldH);
        batch.setColor(Color.WHITE);
    }

    private void drawFlood(float worldW, float worldH) {
        if (floodText == null || floodAlpha <= 0) {
            return;
        }
        BitmapFont font = GameApp.getFont(FLOOD_FONT);
        layout.setText(font, floodText);
        for (int i = 0; i < Math.min(floodCount, FLOOD_SPOTS.length); i++) {
            float[] spot = FLOOD_SPOTS[i];
            font.setColor(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, floodAlpha * spot[2]);
            font.draw(GameApp.getSpriteBatch(), layout,
                    Math.round(spot[0] * worldW - layout.width / 2 + jitter(SHAKE)),
                    Math.round(spot[1] * worldH + layout.height / 2 + jitter(SHAKE)));
        }
    }

    /** The line in the middle ("Ignore it", "Forget it,", "Forget ###"). */
    private void drawLine(float worldW, float worldH) {
        if (stepIndex >= script.length || script[stepIndex].kind() != Kind.TYPE_TEXT || lettersTyped == 0) {
            return;
        }
        Step step = script[stepIndex];
        boolean withHashes = step.count() > 0;
        float fadeOut = withHashes ? HASH_FADE_OUT : TEXT_FADE_OUT;
        float fadeOutStart = step.seconds() - (withHashes ? HASH_GAP : TEXT_GAP) - fadeOut;
        float alpha = stepTimer < fadeOutStart ? 1
                : fadeOut <= 0 ? 0
                : Math.max(0, 1 - (stepTimer - fadeOutStart) / fadeOut);
        if (alpha <= 0) {
            return;
        }

        // centred on the whole line (with all its # signs), so it doesn't move while it is typed
        String fullText = withHashes ? step.value() + " " + "#".repeat(step.count()) : step.value();
        BitmapFont font = GameApp.getFont(BIG_FONT);
        layout.setText(font, fullText);
        float left = worldW / 2 - layout.width / 2;
        float top = worldH / 2 + layout.height / 2;
        float amount = SHAKE + hashesShown * HASH_SHAKE;
        float dx = jitter(amount), dy = jitter(amount);

        if (hashesShown > 0) {
            // "Forget" turns redder with every #; the # signs stay white
            Color word = wordColor();
            font.setColor(word.r, word.g, word.b, alpha);
            layout.setText(font, step.value() + " ");
            float hashX = left + layout.width;
            font.draw(GameApp.getSpriteBatch(), layout, Math.round(left + dx), Math.round(top + dy));
            font.setColor(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, alpha);
            layout.setText(font, "#".repeat(hashesShown));
            font.draw(GameApp.getSpriteBatch(), layout, Math.round(hashX + dx), Math.round(top + dy));
        } else {
            font.setColor(TEXT_COLOR.r, TEXT_COLOR.g, TEXT_COLOR.b, alpha);
            layout.setText(font, step.value().substring(0, lettersTyped));
            font.draw(GameApp.getSpriteBatch(), layout, Math.round(left + dx), Math.round(top + dy));
        }
    }

    /** The colour of "Forget" now: moving smoothly to the next red after each #. */
    private Color wordColor() {
        float typed = script[stepIndex].value().length() / SLOW_LETTERS_PER_SECOND;
        float sinceLast = stepTimer - typed - FIRST_HASH_PAUSE - (hashesShown - 1) * HASH_DELAY;
        float t = Math.min(1, Math.max(0, sinceLast / RED_FADE_TIME));
        int i = Math.min(hashesShown, WORD_REDS.length) - 1;
        Color from = i == 0 ? TEXT_COLOR : WORD_REDS[i - 1];
        return new Color(from).lerp(WORD_REDS[i], t);
    }

    /** A small random move every frame: the words tremble. */
    private float jitter(float amount) {
        return (shake.nextFloat() * 2 - 1) * amount;
    }

    /** Grenze Gotisch (OFL licence, resources/fonts), smooth. */
    private static BitmapFont gothicFont(int size) {
        return smoothFont("fonts/GrenzeGotisch.ttf", size);
    }

    /** A font from resources/fonts, smooth (not pixel-sharp). */
    private static BitmapFont smoothFont(String file, int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(file));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = size;
        parameter.color = Color.WHITE;
        parameter.minFilter = Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        return font;
    }
}