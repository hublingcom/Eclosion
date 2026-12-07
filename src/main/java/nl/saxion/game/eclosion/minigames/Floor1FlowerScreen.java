package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.audio.SongNotes;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.game.eclosion.save.SaveSystem;
import nl.saxion.game.eclosion.ui.ClickEffect;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.game.eclosion.ui.DialogueLine;
import nl.saxion.game.eclosion.ui.ScreenFader;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;

/**
 * FLOOR 1 MINIGAME - "Queen of the Night", on the terrace of the second floor at night, over Crimson Lake.
 *
 * Flowers fall from the sky. Move Ageha left/right (A/D or the arrow keys) and catch them. No intro text and no
 * time limit: the night starts at once and gets harder until RAMP_TIME.
 *  - Won  : PASS_TARGET flowers caught -> the knives stop, a wooden key falls slowly from the middle of the top;
 *           caught: "*Wooden key obtained", then black, the evening curtain and the main hall at night
 *  - Lost : no health left -> the darkness spreads out from Ageha, then the score (see LostEnding); back to the
 *           hall, still day (he has to talk to Bluma again)
 *  - Knives (see KnifeRain): each one that touches him takes KNIFE_DAMAGE health, with a blood splash and a stab.
 *  - Purple flowers now and then: catching one takes PURPLE_PENALTY flowers away.
 *  - Things that fall now and then (Pickup): the bandage (+health), the wine bottle (faster, and the next knives
 *    don't hurt), the butterfly of Ageha's pendant (the red flowers drift to him for a while), and once a night,
 *    near the end, the cat food (for the true ending; the game stands still 1 s: "*Cat food obtained").
 *  - What is written on screen: see FlowerHud. Esc goes back to the hall at any time.
 *
 * Made by Dawon (branch Dawon). Changed for this game by the team: see README.md, "Packages".
 */
public class Floor1FlowerScreen extends ScalableGameScreen {

    // ---------- tuning ----------
    static final int PASS_TARGET = 50;
    static final float RAMP_TIME = 45f;          // after this many seconds flowers and knives come as often as they ever will

    // Ageha
    static final float AGEHA_SPEED = 430f;       // top speed
    static final float AGEHA_ACCEL = 2400f;      // pixels/s^2: how fast he gets to top speed (about 0.18 s) ...
    static final float AGEHA_BRAKE = 3200f;      // ... and how fast he stops when the key is let go
    static final float STEP_TIME = 0.11f;        // seconds per walk frame at top speed
    static final float AGEHA_HEIGHT = 125f;
    static final float AGEHA_WIDTH = AGEHA_HEIGHT * 243f / 330f;   // the game's Ageha walk frames are 243 x 330
    static final float AGEHA_Y = 24f;            // his feet on the terrace floor, in front of the railing
    static final float CATCH_WIDTH = 110f;       // the flower catch zone: wider than the sprite ...
    static final float CATCH_HEIGHT = 90f;       // ... upper body + head
    static final float MAX_DELTA = 1f / 30f;     // a slow frame never makes things jump further than this
    static final int MAX_HEALTH = 100;
    static final int KNIFE_DAMAGE = 10;

    // the flowers (about 90 fall in a night, so 50 can be caught)
    static final float SPAWN_START = 0.65f;      // seconds between flowers at the start of the night ...
    static final float SPAWN_END = 0.35f;        // ... and once it is as hard as it gets
    static final float FALL_MIN = 150f;
    static final float FALL_MAX = 240f;
    static final float FALL_BONUS_END = 120f;    // extra speed when it is as hard as it gets
    static final float FLOWER_DRAW_SCALE = 2.6f; // the picture is this many times the catch radius
    static final int PURPLE_PENALTY = 1;
    static final float PURPLE_FIRST = 8f;        // the first purple flower, then one every 6 - 9 seconds
    static final float PURPLE_EVERY_MIN = 6f;
    static final float PURPLE_EVERY_MAX = 9f;

    // things that fall: texture, size, fall speed, first time, then every min - max seconds
    static final int BANDAGE_HEAL = 20;
    static final float WINE_TIME = 7f;           // seconds the wine works
    static final int WINE_SHIELD = 5;            // knives that don't hurt while it works
    static final float WINE_SPEED = 1.45f;       // Ageha's top speed times this while it works
    static final float BUTTERFLY_TIME = 6f;
    static final float BUTTERFLY_PULL = 320f;    // pixels per second a red flower drifts towards Ageha
    static final int CAT_FOOD_AT_FLOWERS = 38;   // the cat food starts to fall when this many flowers are caught
    final Pickup bandage = new Pickup("f1_bandage", 48, 21, 140, 12, 13, 19);
    final Pickup wine = new Pickup("f1_wine_bottle", 24, 72, 130, 22, 24, 32);
    final Pickup butterfly = new Pickup("f1_butterfly", 44, 47, 95, 14, 16, 22);
    final Pickup catFood = new Pickup("f1_cat_food", 36, 45, 115, 9999, 9999, 9999);   // only sent down once

    // something found (cat food, the key): the game stands still with the text box of the inner voice
    static final float ITEM_PAUSE = 1f;
    static final String ITEM_SOUND = "f1_item_get";  // "Coin01" of "Level up, power up, Coin get" by wobbleboxx (CC0)

    // the end: the wooden key
    static final String KEY_TEXTURE = "f1_wooden_key";
    static final float KEY_W = 30, KEY_H = 63;
    static final float KEY_FALL = 70f;           // pixels per second: slowly, from the middle of the top

    // a knife hit: a blood splash ("Blood3_Blast" of Reactorcore's "Gore Blood Gibs", CC0) and a stab sound
    // (one of three, from Breviceps' "Piercing impact / Stabbing", CC0)
    static final int BLOOD_FRAMES = 13;          // textures/minigame1/blood/blood_blast_1..13.png (34 x 34)
    static final float BLOOD_FRAME_TIME = 0.045f;
    static final float BLOOD_SIZE = 52f;
    static final String[] STAB_SOUNDS = {"f1_stab_1", "f1_stab_2", "f1_stab_3"};

    // the notes fit the music: music_minigame1_notes.txt says which notes sound at every moment of it. A caught
    // flower plays the next higher of those notes; a knife hit plays the strongest one an octave lower.
    static final String NOTE = "f1_music_box_note";

    // the background: the terrace at night, Crimson Lake below; its stars twinkle (world x, y)
    static final String BACKGROUND = "f1_terrace_background";
    static final float[][] STARS = {{632, 655}, {128, 627}, {794, 620}, {1223, 570}, {403, 569}};
    static final String NEXT_SCREEN = "MainHallScreen";
    static final String[] AGEHA_DIRECTIONS = {"left", "right", "down"};

    // ---------- state ----------
    // PLAYING: the night; KEY: all flowers caught, the knives fade, the key comes down; LOST: no health left
    enum State { PLAYING, KEY, LOST }
    State state = State.PLAYING;

    final ScreenFader fader = new ScreenFader();
    final FlowerHud hud = new FlowerHud(this);
    final KnifeRain knifeRain = new KnifeRain(1280, 720, this::knifeHit);
    final LostEnding lost = new LostEnding(1280, 720);
    final DialogueBox itemBox = new DialogueBox();
    Texture flowerTexture, purpleTexture;
    SongNotes songNotes;

    // Ageha
    float agehaX;                 // left x of the sprite
    float agehaVelocity = 0f;     // pixels per second, + = right
    boolean facingLeft = false;
    boolean moving = false;
    float walkTimer = 0f;

    // the night
    final ArrayList<Flower> flowers = new ArrayList<>();
    final ArrayList<float[]> bloodSplashes = new ArrayList<>();   // {x, y, seconds since the hit}
    float spawnTimer, purpleTimer;
    float elapsed = 0;            // seconds into the night
    float totalTime = 0f;         // seconds since the screen opened (for things that move by themselves)
    int caught = 0;
    int health = MAX_HEALTH;
    int lastNote = -1;            // semitones above C5 of the last flower note
    int lastStab = -1;

    // what the things that fell still do
    float wineLeft = 0f;          // seconds the wine still works (0 = not)
    int shieldLeft = 0;           // knives that still don't hurt
    float butterflyLeft = 0f;     // seconds the butterfly still pulls
    boolean catFoodSent = false;
    boolean catFoodFound = false; // caught it this night (for the true ending)
    boolean keyFound = false;
    float keyX, keyY;
    float itemPause = 0f;         // > 0: everything stands still, the text box is shown
    float knivesFade = 1f;        // after all flowers: the knives still there fade away (1 -> 0)
    boolean leaving = false;      // fading out to the main hall

    // short flashes (seconds left) and where they are
    float healFlash, catFoodFlash, purpleFlash, knifeFlash, blockFlash;
    float purpleX, purpleY, knifeX, knifeY, blockX, blockY;

    public Floor1FlowerScreen() {
        super(1280, 720);
    }

    // ---------- setting up ----------

    @Override
    public void show() {
        hud.load();
        lost.load();
        knifeRain.load();
        DialogueBox.loadAssets();                  // the text box (for "*Cat food obtained")
        GameApp.addSound("catch", "audio/sfx_catch.wav");   // soft glass chime (Kenney, CC0)
        GameApp.addSound(NOTE, "audio/sfx_music_box_note.wav");
        GameApp.addSound(ITEM_SOUND, "audio/sfx_item_get.wav");
        for (int i = 0; i < STAB_SOUNDS.length; i++) {
            GameApp.addSound(STAB_SOUNDS[i], "audio/sfx_stab_" + (i + 1) + ".wav");
        }
        songNotes = new SongNotes("audio/music_minigame1_notes.txt");
        Bgm.play(Bgm.MINIGAME1, 0.45f);            // "4 Music Box Tracks" by Aureolus_Omicron (CC0)

        flowerTexture = smoothTexture("textures/minigame1/flower.png");
        purpleTexture = smoothTexture("textures/minigame1/flower_purple.png");
        for (int i = 1; i <= BLOOD_FRAMES; i++) {
            addTexture(bloodFrame(i), "textures/minigame1/blood/blood_blast_" + i + ".png", true);
        }
        addTexture(bandage.texture, "textures/minigame1/bandage.png", true);
        addTexture(wine.texture, "textures/minigame1/wine_bottle.png", true);
        addTexture(catFood.texture, "textures/minigame1/cat_food.png", true);
        addTexture(KEY_TEXTURE, "textures/minigame1/wooden_key.png", true);
        addTexture(butterfly.texture, "textures/minigame1/butterfly.png", false);
        addTexture(BACKGROUND, "textures/minigame1/terrace_background.png", false);
        for (String d : AGEHA_DIRECTIONS) {        // the same Ageha walk frames as in the rooms
            for (int n = 1; n <= 3; n++) {
                GameApp.addTexture(agehaFrame(d, n), "textures/sprites/" + agehaFrame(d, n) + ".png");
            }
        }

        fader.fadeIn();
        GameApp.enableTransparency();
        state = State.PLAYING;                     // no intro text: the night starts as soon as the screen is there
        leaving = false;
        agehaVelocity = 0;
        resetRound();
    }

    /** A picture drawn smaller and turning: with mipmaps, so its lines stay clean. */
    private static Texture smoothTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), true);
        texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return texture;
    }

    /** pixelArt = sharp pixels when drawn bigger; otherwise smooth. */
    private static void addTexture(String name, String path, boolean pixelArt) {
        GameApp.addTexture(name, path);
        Texture.TextureFilter filter = pixelArt ? Texture.TextureFilter.Nearest : Texture.TextureFilter.Linear;
        GameApp.getTexture(name).setFilter(filter, filter);
    }

    void resetRound() {
        flowers.clear();
        bloodSplashes.clear();
        knifeRain.reset();
        hud.clear();
        for (Pickup p : new Pickup[]{bandage, wine, catFood, butterfly}) {
            p.reset();
        }
        agehaX = getWorldWidth() / 2 - AGEHA_WIDTH / 2;
        spawnTimer = 0f;
        purpleTimer = PURPLE_FIRST;
        elapsed = 0;
        caught = 0;
        health = MAX_HEALTH;
        lastNote = -1;
        wineLeft = 0f;
        shieldLeft = 0;
        butterflyLeft = 0f;
        catFoodSent = false;
        catFoodFound = false;
        keyFound = false;
        itemPause = 0f;
        itemBox.start();
        knivesFade = 1f;
        healFlash = catFoodFlash = purpleFlash = knifeFlash = blockFlash = 0f;
    }

    // ---------- every frame ----------

    @Override
    public void render(float delta) {
        super.render(delta);
        totalTime += delta;
        SaveSystem.countPlayTime(delta);           // the play time in the journal counts minigames too

        fader.update(delta);
        if (fader.busy()) {
            if (leaving && fader.isDoneFadingOut()) {
                backToHall();                      // black: now the main hall
                return;
            }
            draw();
            fader.render(getWorldWidth(), getWorldHeight());
            return;                                // no input while the screen fades
        }
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();                          // give up: back to the main hall
            return;
        }

        if (itemPause > 0) {
            // something was found: everything stands still for a moment, the text box tells what it was
            itemPause -= delta;
            itemBox.update(delta);
            if (itemPause <= 0) {
                itemBox.start();                   // the box goes away ...
                if (keyFound) {
                    winNight();                    // ... the key: the night is won (the cat food: it goes on)
                }
            }
        } else if (state == State.PLAYING) {
            updatePlaying(Math.min(delta, MAX_DELTA));
        } else if (state == State.KEY) {
            updateKey(Math.min(delta, MAX_DELTA));
        } else if (state == State.LOST && lost.update(delta, getMouseX(), getMouseY())) {
            leaving = true;                        // lost: no night, the day goes on
            fader.fadeOut();
        }

        draw();
        ClickEffect.updateAndDraw(getMouseX(), getMouseY());
    }

    void updatePlaying(float delta) {
        moveAgeha(delta);
        elapsed += delta;
        float progress = Math.min(1f, elapsed / RAMP_TIME);   // 0 at the start -> 1 after RAMP_TIME seconds

        spawnTimer -= delta;
        if (spawnTimer <= 0) {
            spawnFlower(progress, false);
            spawnTimer = SPAWN_START + (SPAWN_END - SPAWN_START) * progress;
        }
        purpleTimer -= delta;
        if (purpleTimer <= 0) {
            spawnFlower(progress, true);
            purpleTimer = GameApp.random(PURPLE_EVERY_MIN, PURPLE_EVERY_MAX);
        }
        if (!catFoodSent && caught >= CAT_FOOD_AT_FLOWERS) {
            catFoodSent = true;
            catFood.timer = 0.6f;                  // near the end: the cat food comes down (only this once)
        }

        moveFlowers(delta, true);
        knifeRain.update(delta, progress, elapsed, agehaMiddle());
        updatePickups(delta);
        updateTimers(delta);

        if (health <= 0) {
            state = State.LOST;                    // no health left: the darkness spreads from Ageha
            lost.start(agehaMiddle(), AGEHA_Y + AGEHA_HEIGHT * 0.5f);
        } else if (caught >= PASS_TARGET) {
            state = State.KEY;                     // all flowers: no new flowers or knives; the key comes down
            keyX = getWorldWidth() / 2;
            keyY = getWorldHeight() + KEY_H;
            knivesFade = 1f;
        }
    }

    /** All flowers caught: the knives fade away, the wooden key falls slowly from the middle; caught, the night is won. */
    void updateKey(float delta) {
        moveAgeha(delta);
        moveFlowers(delta, false);                 // the flowers still falling just fall past
        knivesFade = Math.max(0, knivesFade - delta / 0.6f);
        if (knivesFade <= 0) knifeRain.knives.clear();
        updateTimers(delta);

        keyY -= KEY_FALL * delta;
        if (GameApp.rectOverlap(catchX(), catchY(), CATCH_WIDTH, CATCH_HEIGHT, keyX - KEY_W / 2, keyY - KEY_H / 2, KEY_W, KEY_H)) {
            keyFound = true;
            itemFound("*Wooden key obtained");
        } else if (keyY < -KEY_H) {
            keyY = getWorldHeight() + KEY_H;       // missed: it comes down again
        }
    }

    /** The key is found: the night is won. Back to the main hall, where the evening comes (the curtain). */
    void winNight() {
        // TODO: save catFoodFound (true ending) and the wooden key somewhere global before switching
        TimeOfDay.flowerGamePlayed();              // the night comes when Ageha is back in the hall (+ the dream)
        Items.give(Items.HAIR_TIE);                // memory item: shown back in the main hall
        leaving = true;
        fader.fadeOut();
    }

    /** The game stands still for ITEM_PAUSE seconds, the coin sound, the text box at the top with this line. */
    private void itemFound(String line) {
        GameApp.getSound(ITEM_SOUND).play(0.6f * Sfx.volume);
        itemPause = ITEM_PAUSE;
        itemBox.setPortraits(null, null);
        itemBox.setAtTop(true);                    // at the top: Ageha and what pops up over him stay in sight
        itemBox.start(DialogueLine.narration(line));
    }

    /** The flashes, the wine and butterfly time, and the blood splashes go on. */
    private void updateTimers(float delta) {
        hud.update(delta);
        wineLeft = Math.max(0, wineLeft - delta);
        butterflyLeft = Math.max(0, butterflyLeft - delta);
        healFlash -= delta;
        catFoodFlash -= delta;
        purpleFlash -= delta;
        knifeFlash -= delta;
        blockFlash -= delta;
        for (float[] b : bloodSplashes) b[2] += delta;
        bloodSplashes.removeIf(b -> b[2] >= BLOOD_FRAMES * BLOOD_FRAME_TIME);
    }

    // ---------- Ageha ----------

    /** Left / right (A / D): he speeds up and slows down instead of starting and stopping at once. */
    void moveAgeha(float delta) {
        int input = 0;
        if (GameApp.isKeyPressed(Input.Keys.LEFT) || GameApp.isKeyPressed(Input.Keys.A)) input -= 1;
        if (GameApp.isKeyPressed(Input.Keys.RIGHT) || GameApp.isKeyPressed(Input.Keys.D)) input += 1;
        float target = input * AGEHA_SPEED * (wineLeft > 0 ? WINE_SPEED : 1f);
        float rate = (input != 0 && Math.signum(target) == Math.signum(agehaVelocity)) || agehaVelocity == 0
                ? AGEHA_ACCEL : AGEHA_BRAKE;
        if (agehaVelocity < target) agehaVelocity = Math.min(target, agehaVelocity + rate * delta);
        else if (agehaVelocity > target) agehaVelocity = Math.max(target, agehaVelocity - rate * delta);
        agehaX += agehaVelocity * delta;
        if (agehaX < 0 || agehaX > getWorldWidth() - AGEHA_WIDTH) {
            agehaX = GameApp.clamp(agehaX, 0, getWorldWidth() - AGEHA_WIDTH);
            agehaVelocity = 0;                     // against the edge: stop
        }
        if (input != 0) facingLeft = input < 0;
        moving = Math.abs(agehaVelocity) > 25;
        if (moving) walkTimer += delta * Math.abs(agehaVelocity) / AGEHA_SPEED;   // steps as fast as he walks
    }

    float agehaMiddle() {
        return agehaX + AGEHA_WIDTH / 2;
    }

    float catchX() {
        return agehaMiddle() - CATCH_WIDTH / 2;
    }

    float catchY() {
        return AGEHA_Y + AGEHA_HEIGHT - CATCH_HEIGHT;
    }

    // ---------- flowers ----------

    void spawnFlower(float progress, boolean purple) {
        Flower f = new Flower();
        f.purple = purple;
        f.radius = GameApp.random(16, 22);
        f.startX = GameApp.random(60, getWorldWidth() - 60);
        f.x = f.startX;
        f.y = getWorldHeight() + f.radius;
        f.speed = GameApp.random(FALL_MIN, FALL_MAX) + FALL_BONUS_END * progress;
        f.swayAmount = GameApp.random(10, 40);
        f.swayTime = GameApp.random(0, 6.28f);
        f.rotation = GameApp.random(0, 360);
        flowers.add(f);
    }

    /** The flowers fall, sway and turn; canCatch = Ageha can catch them (not while the key falls). */
    void moveFlowers(float delta, boolean canCatch) {
        for (Flower f : flowers) {
            if (butterflyLeft > 0 && !f.purple) {
                // the butterfly is there: the red flowers drift sideways to Ageha (faster when they are low)
                float pull = BUTTERFLY_PULL * (0.6f + 0.4f * (1 - f.y / getWorldHeight())) * delta;
                float gap = agehaMiddle() - f.x;
                f.startX += Math.signum(gap) * Math.min(Math.abs(gap), pull);
                f.swayAmount = Math.max(0, f.swayAmount - 30 * delta);   // and stop swaying
            }
            f.swayTime += delta;
            f.y -= f.speed * delta;
            f.x = f.startX + (float) Math.sin(f.swayTime * 2f) * f.swayAmount;
            f.rotation += 40f * delta;
            if (canCatch && GameApp.rectCircleOverlap(catchX(), catchY(), CATCH_WIDTH, CATCH_HEIGHT, f.x, f.y, f.radius)) {
                f.caught = true;
                flowerCaught(f);
            } else if (f.y < -f.radius) {
                f.missed = true;
            }
        }
        flowers.removeIf(f -> f.caught || f.missed);
    }

    private void flowerCaught(Flower f) {
        if (f.purple) {
            caught = Math.max(0, caught - PURPLE_PENALTY);   // a purple one takes a flower away
            purpleFlash = 0.8f;
            purpleX = f.x;
            purpleY = f.y;
            GameApp.getSound(NOTE).play(0.4f * Sfx.volume, SongNotes.pitch(-11), 0f);   // a low, wrong note
        } else {
            caught++;
            hud.flowerCaught(f.x, f.y);
            playCatchSound();
        }
    }

    /** The next higher note that sounds in the music now (C5 ... C6); above the top, start low again. */
    void playCatchSound() {
        int next = -1;
        for (int n : songNotes.at(Bgm.position())) {
            for (int semitones : new int[]{n, n + 12}) {
                if (semitones <= 12 && semitones > lastNote && (next < 0 || semitones < next)) next = semitones;
            }
        }
        if (next < 0) {
            lastNote = -1;
            for (int n : songNotes.at(Bgm.position())) {
                if (next < 0 || n < next) next = n;
            }
        }
        lastNote = next;
        GameApp.getSound(NOTE).play(0.45f * Sfx.volume, SongNotes.pitch(next), 0f);
    }

    // ---------- knives and the things that fall ----------

    /** A knife touched Ageha: the wine stops it, or it hurts (blood, a stab, a low note). */
    private void knifeHit(Knife k) {
        if (wineLeft > 0 && shieldLeft > 0) {
            shieldLeft--;
            blockFlash = 0.35f;
            blockX = k.x;
            blockY = k.y;
            GameApp.getSound("catch").play(0.35f * Sfx.volume, 0.75f, 0f);
            return;
        }
        health = Math.max(0, health - KNIFE_DAMAGE);
        knifeFlash = 0.6f;
        knifeX = k.x;
        knifeY = k.y;
        bloodSplashes.add(new float[]{k.x, k.y, 0});
        playStabSound();
        int root = songNotes.at(Bgm.position())[0];  // the strongest note now, an octave lower
        GameApp.getSound(NOTE).play(0.5f * Sfx.volume, SongNotes.pitch(root - 12), 0f);
    }

    /** One of the three stab sounds, never the same one twice in a row. */
    void playStabSound() {
        int i;
        do {
            i = (int) GameApp.random(0, STAB_SOUNDS.length);
        } while (i == lastStab || i >= STAB_SOUNDS.length);
        lastStab = i;
        GameApp.getSound(STAB_SOUNDS[i]).play(0.6f * Sfx.volume);
    }

    /** The bandage, the wine, the butterfly and the cat food: each falls now and then; caught, it does its thing. */
    void updatePickups(float delta) {
        float w = getWorldWidth(), h = getWorldHeight(), x = catchX(), y = catchY();
        if (bandage.update(delta, w, h, x, y, CATCH_WIDTH, CATCH_HEIGHT)) {
            health = Math.min(MAX_HEALTH, health + BANDAGE_HEAL);
            healFlash = 0.8f;
            GameApp.getSound("catch").play(0.5f * Sfx.volume, 1.5f, 0f);   // the chime, high: something good
        }
        if (wine.update(delta, w, h, x, y, CATCH_WIDTH, CATCH_HEIGHT)) {
            wineLeft = WINE_TIME;
            shieldLeft = WINE_SHIELD;
            GameApp.getSound("catch").play(0.5f * Sfx.volume, 1.25f, 0f);
        }
        if (butterfly.update(delta, w, h, x, y, CATCH_WIDTH, CATCH_HEIGHT)) {
            butterflyLeft = BUTTERFLY_TIME;
            GameApp.getSound("catch").play(0.5f * Sfx.volume, 1.7f, 0f);   // a high, light chime
        }
        if (catFood.update(delta, w, h, x, y, CATCH_WIDTH, CATCH_HEIGHT)) {
            catFoodFound = true;
            catFoodFlash = 1.2f;
            itemFound("*Cat food obtained");
        }
    }

    // ---------- drawing ----------

    void draw() {
        GameApp.clearScreen(12, 12, 16);
        GameApp.startSpriteRendering();
        GameApp.drawTexture(BACKGROUND, 0, 0, getWorldWidth(), getWorldHeight());
        GameApp.endSpriteRendering();

        GameApp.enableTransparency();              // SpriteBatch.end() turns blending off, so turn it on again
        GameApp.startShapeRenderingFilled();
        drawStars();
        drawGlows();
        knifeRain.drawLockedSpot();
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        for (Flower f : flowers) drawFlower(f);
        if (state == State.PLAYING) {
            bandage.draw();
            wine.draw();
            catFood.draw();
            butterfly.drawFlapping(totalTime);
        }
        if (state == State.KEY && !keyFound) {
            GameApp.drawTexture(KEY_TEXTURE, keyX - KEY_W / 2, keyY - KEY_H / 2, KEY_W, KEY_H);
        }
        drawAgeha();
        drawButterflyAroundAgeha();
        knifeRain.draw(state == State.KEY ? knivesFade : 1);
        drawBlood();
        if (state != State.LOST) {
            hud.drawTexts();
        }
        GameApp.endSpriteRendering();
        if (state != State.LOST) {
            hud.drawBox(getWorldWidth(), getWorldHeight());
        }
        if (itemPause > 0) {
            itemBox.render(getWorldWidth(), getWorldHeight());
        }
        if (state == State.LOST) {
            lost.draw(caught, PASS_TARGET, getMouseX(), getMouseY());
        }
    }

    /** The stars of the background picture twinkle (a soft pale glow that comes and goes, each in its own time). */
    void drawStars() {
        for (int i = 0; i < STARS.length; i++) {
            float twinkle = 0.5f + 0.5f * (float) Math.sin(totalTime * (1.1f + 0.23f * i) + i * 1.7f);
            GameApp.drawCircle(STARS[i][0], STARS[i][1], 4.5f, new Color(0.85f, 0.82f, 1f, 0.10f * twinkle));
            GameApp.drawCircle(STARS[i][0], STARS[i][1], 1.6f, new Color(0.95f, 0.93f, 1f, 0.55f * twinkle));
        }
    }

    /** The soft circles: the wine around Ageha, a knife the wine stopped, a purple flower, the cat food, a knife hit. */
    void drawGlows() {
        float cx = agehaMiddle();
        if (wineLeft > 0 && state == State.PLAYING) {
            float k = Math.min(1, wineLeft) * (0.55f + 0.2f * (float) Math.sin(totalTime * 5));   // breathing
            float cy = AGEHA_Y + AGEHA_HEIGHT * 0.5f;
            GameApp.drawCircle(cx, cy, AGEHA_HEIGHT * 0.62f, new Color(0.55f, 0.08f, 0.16f, 0.16f * k));
            GameApp.drawCircle(cx, cy, AGEHA_HEIGHT * 0.46f, new Color(0.65f, 0.12f, 0.2f, 0.16f * k));
        }
        if (blockFlash > 0) {
            float b = blockFlash / 0.35f;
            GameApp.drawCircle(blockX, blockY, 14 + (1 - b) * 30, new Color(1, 1, 1, 0.45f * b));
        }
        if (purpleFlash > 0) {
            float k = purpleFlash / 0.8f;
            GameApp.drawCircle(purpleX, purpleY, 26 + (1 - k) * 70, new Color(0.62f, 0.38f, 0.82f, 0.45f * k));
        }
        if (catFoodFlash > 0) {
            float k = catFoodFlash / 1.2f;
            GameApp.drawCircle(cx, AGEHA_Y + AGEHA_HEIGHT * 0.6f, AGEHA_HEIGHT * (0.4f + 0.5f * (1 - k)),
                    new Color(1f, 0.85f, 0.55f, 0.3f * k));
        }
        if (knifeFlash > 0) {
            float k = knifeFlash / 0.6f;
            GameApp.drawCircle(knifeX, knifeY, 30 + (1 - k) * 60, new Color(0.45f, 0.05f, 0.08f, 0.5f * k));
        }
    }

    /** A falling flower, turning slowly (call between start/endSpriteRendering). */
    void drawFlower(Flower f) {
        float size = f.radius * FLOWER_DRAW_SCALE;
        float half = size / 2;
        Texture t = f.purple ? purpleTexture : flowerTexture;
        GameApp.getSpriteBatch().draw(t, f.x - half, f.y - half, half, half, size, size, 1, 1, f.rotation,
                0, 0, t.getWidth(), t.getHeight(), false, false);
    }

    void drawAgeha() {
        String name;
        if (state != State.LOST && moving) {
            int[] cycle = {1, 2, 3, 2};                                   // step, between, step, between
            int frame = cycle[((int) (walkTimer / STEP_TIME)) % cycle.length];
            name = agehaFrame(facingLeft ? "left" : "right", frame);
        } else {
            name = agehaFrame("down", 2);                              // standing
        }
        GameApp.drawTexture(name, agehaX, AGEHA_Y, AGEHA_WIDTH, AGEHA_HEIGHT);
    }

    /** While the butterfly pulls: it flies in a loop around Ageha's head, its wings beating; it fades at the end. */
    void drawButterflyAroundAgeha() {
        if (butterflyLeft <= 0 || state != State.PLAYING) {
            return;
        }
        float t = totalTime;
        float x = agehaMiddle() + (float) Math.cos(t * 2.6f) * 52;
        float y = AGEHA_Y + AGEHA_HEIGHT + 12 + (float) Math.sin(t * 5.2f) * 14;
        float w = 38 * (0.35f + 0.65f * Math.abs((float) Math.sin(t * 11)));
        float h = 38 * 47f / 44f;
        GameApp.getSpriteBatch().setColor(1, 1, 1, Math.min(1, butterflyLeft));
        GameApp.drawTexture(butterfly.texture, x - w / 2, y - h / 2, w, h);
        GameApp.getSpriteBatch().setColor(Color.WHITE);
    }

    /** The blood splashes where knives hit Ageha. */
    void drawBlood() {
        GameApp.getSpriteBatch().setColor(0.72f, 0.42f, 0.42f, 1);   // a darker blood red than the bright picture
        for (float[] b : bloodSplashes) {
            int frame = Math.min(BLOOD_FRAMES, 1 + (int) (b[2] / BLOOD_FRAME_TIME));
            GameApp.drawTexture(bloodFrame(frame), b[0] - BLOOD_SIZE / 2, b[1] - BLOOD_SIZE / 2, BLOOD_SIZE, BLOOD_SIZE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
    }

    static String bloodFrame(int number) {
        return "f1_blood_" + number;
    }

    static String agehaFrame(String direction, int number) {
        return "ageha_walk_" + direction + "_" + number;
    }

    // ---------- leaving ----------

    /** Back to the main hall, Ageha standing in front of Bluma. */
    void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen(NEXT_SCREEN);
    }

    @Override
    public void hide() {
        hud.dispose();
        lost.dispose();
        knifeRain.dispose();
        DialogueBox.disposeAssets();
        GameApp.disposeSound("catch");
        GameApp.disposeSound(NOTE);
        GameApp.disposeSound(ITEM_SOUND);
        for (String stab : STAB_SOUNDS) {
            GameApp.disposeSound(stab);
        }
        flowerTexture.dispose();
        purpleTexture.dispose();
        for (int i = 1; i <= BLOOD_FRAMES; i++) {
            GameApp.disposeTexture(bloodFrame(i));
        }
        for (String texture : new String[]{bandage.texture, wine.texture, catFood.texture, butterfly.texture,
                KEY_TEXTURE, BACKGROUND}) {
            GameApp.disposeTexture(texture);
        }
        for (String d : AGEHA_DIRECTIONS) {
            for (int n = 1; n <= 3; n++) {
                GameApp.disposeTexture(agehaFrame(d, n));
            }
        }
        // (the music stops when the main hall plays its own again)
    }
}
