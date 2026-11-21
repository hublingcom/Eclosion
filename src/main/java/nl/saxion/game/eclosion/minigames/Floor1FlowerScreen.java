package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.game.eclosion.ui.ClickEffect;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.game.eclosion.ui.ItemPopup;
import nl.saxion.game.eclosion.ui.PixelFont;
import nl.saxion.game.eclosion.ui.ScreenFader;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * FLOOR 1 MINIGAME - "Queen of the Night"
 *
 * Flowers fall from the dark sky (the red night flower of the dream pictures). Move Ageha left/right and catch them.
 *  - Pass criterion  : catch PASS_TARGET flowers before the night ends  -> next floor
 *  - Item criterion  : catch ITEM_TARGET flowers                         -> memory item + photo piece
 *  - Knives: clean ones fall fast from the top (alone, or in a sweep from left to right / right to left with
 *    a gap), bloody ones come out of a point in the sky and spread slowly in a spiral.
 *    Knives also fly in from a top corner now and then. Ageha has MAX_HEALTH health, each knife takes
 *    KNIFE_DAMAGE (with a blood splash and a stab sound); at 0 the night is lost. Now and then a wine bottle
 *    falls: catching it gives WINE_HEAL health back.
 *  - No harsh game over: when the night ends you just try again.
 *
 * Controls: A/D or LEFT/RIGHT to move, Enter / Space / E / click to start / continue, Esc = back.
 *
 * Made by Dawon (branch Dawon, eclosion.floor1.Floor1FlowerScreen). Changed for this version:
 * started from Bluma in the main hall and goes back there, the game's pixel font, Ageha walk frames,
 * sounds and music, fade-in, click circle, and the same keys as the rest of the game.
 * The withered (grey) flowers of Dawon's version are gone: knives took their place. The helper ghost is gone too.
 */
public class Floor1FlowerScreen extends ScalableGameScreen {

    // ---------- tuning (team can change these numbers in Sprint 0) ----------
    static final int PASS_TARGET = 15;
    static final int ITEM_TARGET = 25;
    static final float NIGHT_LENGTH = 45f;       // seconds

    static final float AGEHA_SPEED = 430f;
    static final float AGEHA_HEIGHT = 125f;      // (was 160: smaller, so the knives are easier to dodge)
    static final float AGEHA_WIDTH = AGEHA_HEIGHT * 243f / 330f;   // the game's Ageha walk frames are 243 x 330
    static final float AGEHA_Y = 40f;
    static final float CATCH_WIDTH = 110f;       // width of the flower catch zone (wider than the sprite)
    static final float CATCH_HEIGHT = 90f;       // upper body + head
    // knives only hit Ageha's body itself: a narrow box, much smaller than the flower catch zone
    static final float KNIFE_HIT_WIDTH = 36f;
    static final float KNIFE_HIT_HEIGHT = 95f;

    static final float SPAWN_START = 0.95f;      // seconds between flowers at start of the night
    static final float SPAWN_END = 0.45f;        // ...and at the end
    static final float FALL_MIN = 150f;
    static final float FALL_MAX = 240f;
    static final float FALL_BONUS_END = 120f;    // extra speed reached at the end of the night

    // Knives (the twist): touching one takes flowers away
    // (pictures: "Pixel Art Knife - Clean/Bloody" by Frontline Studios, CC BY-SA 4.0, see textures/CREDITS.txt)
    static final String KNIFE_CLEAN = "f1_knife_clean";
    static final String KNIFE_BLOODY = "f1_knife_bloody";
    // the flowers: the red night flower of the dream pictures (textures/minigame1/flower.png, cut out of
    // Hal_upper_night_v1), drawn this many times their catch radius, turning slowly while they fall
    static final float FLOWER_DRAW_SCALE = 2.6f;
    Texture flowerTexture;

    static final float KNIFE_SIZE = 64f;             // the 32x32 pictures drawn twice as big (sharp pixels)
    static final float KNIFE_HIT_RADIUS = 9f;        // how close to the middle of a knife counts as touching
    // health: knives don't take flowers, they hurt Ageha; at 0 health the night is lost
    static final int MAX_HEALTH = 100;
    static final int KNIFE_DAMAGE = 10;

    // a knife hit: a blood splash ("Blood3_Blast" of Reactorcore's "Gore Blood Gibs", CC0) and a stab sound
    // (one of three, from Breviceps' "Piercing impact / Stabbing", CC0)
    static final int BLOOD_FRAMES = 13;              // textures/minigame1/blood/blood_blast_1..13.png (34 x 34)
    static final float BLOOD_FRAME_TIME = 0.045f;    // seconds per frame (the whole splash about 0.6 s)
    static final float BLOOD_SIZE = 52f;             // drawn this big: a small splash on Ageha (sharp pixels)
    static final String[] STAB_SOUNDS = {"f1_stab_1", "f1_stab_2", "f1_stab_3"};

    // the wine bottle: now and then (rarely) it falls from the top; catching it gives health back
    // (picture: the red wine of "Bottles Pixel Asset Pack" by Pop Shop Packs)
    static final String WINE = "f1_wine_bottle";
    static final int WINE_HEAL = 20;
    static final float WINE_FIRST = 14f;             // the first one can come after 14 seconds ...
    static final float WINE_EVERY_MIN = 14f;         // ... then every 14 - 20 seconds
    static final float WINE_EVERY_MAX = 20f;
    static final float WINE_FALL = 140f;             // slower than the flowers, so it can be reached
    static final float WINE_W = 24f, WINE_H = 72f;   // the 20 x 60 picture a bit bigger

    // clean knives: straight down from the top, fast
    static final float CLEAN_EVERY_START = 2.4f;     // seconds between single clean knives at the start of the night
    static final float CLEAN_EVERY_END = 1.4f;       // ...and at the end
    static final float CLEAN_FALL_MIN = 240f;        // faster than the flowers (150 - 240)
    static final float CLEAN_FALL_MAX = 300f;

    // a sweep: clean knives fall one after the other from the left edge to the right edge (or right to left),
    // even faster; somewhere in the row there is a gap to stand in
    static final float SWEEP_FIRST = 5f;             // the first sweep comes after 5 seconds
    static final float SWEEP_EVERY_START = 10f;      // seconds between sweeps at the start ...
    static final float SWEEP_EVERY_END = 7f;         // ... and at the end of the night
    static final int SWEEP_KNIVES = 14;              // places along the top (2 of them, next to each other, stay empty)
    static final float SWEEP_STEP = 0.12f;           // seconds between two knives of a sweep
    static final float SWEEP_FALL = 380f;

    // diagonal knives: now and then a short row of clean knives flies in from a top corner, aimed at Ageha
    static final float DIAGONAL_FIRST = 8f;          // the first ones come after 8 seconds
    static final float DIAGONAL_EVERY_START = 9f;    // seconds between them at the start ...
    static final float DIAGONAL_EVERY_END = 5.5f;    // ... and at the end of the night
    static final int DIAGONAL_KNIVES = 3;            // knives in one row
    static final float DIAGONAL_STEP = 0.22f;        // seconds between them
    static final float DIAGONAL_SPEED = 360f;

    // bloody knives: they come out of a point in the sky one after the other, in two arms, each going round
    // and outward: a spiral. Many knives, far apart, slow.
    static final float SPIRAL_FIRST = 11f;           // the first spiral comes after 11 seconds
    static final float SPIRAL_EVERY_START = 11f;     // seconds between spirals at the start ...
    static final float SPIRAL_EVERY_END = 8f;        // ... and at the end of the night
    static final int SPIRAL_ARMS = 2;
    static final int SPIRAL_PER_ARM = 7;             // 14 knives in one spiral (16 near the end)
    static final float SPIRAL_GAP_TIME = 0.45f;      // seconds between two knives of an arm (the space between them)
    static final float SPIRAL_ARM_STEP = 26f;        // degrees each next knife of an arm starts further round
    static final float SPIRAL_GROW = 60f;            // pixels per second the spiral opens up (slow)
    static final float SPIRAL_TURN = 30f;            // degrees per second the spiral turns (slow)

    // Started from Bluma's options in the main hall, so it goes back there
    // (Dawon's demo went to "EveningRoomScreen" here)
    static final String NEXT_SCREEN = "MainHallScreen";

    // ---------- state ----------
    enum State { INTRO, PLAYING, RESULT }
    State state = State.INTRO;

    float agehaX;                 // left x of the sprite
    boolean facingLeft = false;
    boolean moving = false;
    float walkTimer = 0f;

    ArrayList<Flower> flowers = new ArrayList<>();
    float spawnTimer = 0f;
    ArrayList<Knife> knives = new ArrayList<>();
    float cleanKnifeTimer = 0f;
    float spiralTimer = 0f;
    float sweepTimer = 0f;
    float diagonalTimer = 0f;
    int health = MAX_HEALTH;
    ArrayList<float[]> bloodSplashes = new ArrayList<>();   // {x, y, seconds since the hit}
    float wineTimer = 0f;
    boolean wineFalling = false;
    float wineX, wineY, wineSway;
    float healFlash = 0f;         // "+20" over Ageha after catching the wine
    int lastStab = -1;
    boolean died = false;         // the night ended because Ageha had no health left
    float timeLeft = NIGHT_LENGTH;
    int caught = 0;
    int missed = 0;
    boolean passed = false;
    boolean gotItem = false;
    final ItemPopup itemPopup = new ItemPopup();   // "memory item found" panel (Dawon's item system)
    boolean showingItem = false;                    // the panel is open; when it closes: back to the hall

    // pentatonic scale -> every caught flower plays the next note (a little melody)
    static final float[] NOTE_PITCHES = {1.0f, 1.125f, 1.25f, 1.5f, 1.667f, 2.0f};

    float catchFlash = 0f;        // little white flash when catching
    float flashX, flashY;
    float knifeFlash = 0f;        // dark red flash + "-2" when a knife touches Ageha
    float knifeX, knifeY;

    float[] starX = new float[60];
    float[] starY = new float[60];
    float[] starPhase = new float[60];
    float totalTime = 0f;

    public Floor1FlowerScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        // the game's pixel font (like the dialogue box) instead of basic.ttf
        GameApp.addFont("f1_big", PixelFont.make(48));
        GameApp.addFont("f1_mid", PixelFont.make(28));
        GameApp.addFont("f1_small", PixelFont.make(20));
        // the game's own sounds: soft glass chime (Kenney, CC0) and
        // "PS2 horror / mystery ambient theme" (Tarush Singhal, CC0) as music
        GameApp.addSound("catch", "audio/sfx_catch.wav");
        DialogueBox.loadAssets();   // the fonts of the item panel
        flowerTexture = new Texture(Gdx.files.internal("textures/minigame1/flower.png"), true);   // with mipmaps:
        flowerTexture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear); // drawn small, clean
        for (int i = 1; i <= BLOOD_FRAMES; i++) {
            GameApp.addTexture(bloodFrame(i), "textures/minigame1/blood/blood_blast_" + i + ".png");
            GameApp.getTexture(bloodFrame(i)).setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        for (int i = 0; i < STAB_SOUNDS.length; i++) {
            GameApp.addSound(STAB_SOUNDS[i], "audio/sfx_stab_" + (i + 1) + ".wav");
        }
        GameApp.addTexture(WINE, "textures/minigame1/wine_bottle.png");
        GameApp.getTexture(WINE).setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        GameApp.addTexture(KNIFE_CLEAN, "textures/minigame1/knife_clean.png");
        GameApp.addTexture(KNIFE_BLOODY, "textures/minigame1/knife_bloody.png");
        // pixel art: sharp pixels when drawn bigger or turned
        GameApp.getTexture(KNIFE_CLEAN).setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        GameApp.getTexture(KNIFE_BLOODY).setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        Bgm.play(Bgm.MINIGAME1, 0.45f);

        // the same Ageha walk frames as in the rooms (textures/sprites/ageha_walk_*)
        for (String d : AGEHA_DIRECTIONS) {
            for (int n = 1; n <= 3; n++) {
                GameApp.addTexture(agehaFrame(d, n), "textures/sprites/" + agehaFrame(d, n) + ".png");
            }
        }
        fader.fadeIn();

        for (int i = 0; i < starX.length; i++) {
            starX[i] = GameApp.random(0, getWorldWidth());
            starY[i] = GameApp.random(200, getWorldHeight());
            starPhase[i] = GameApp.random(0, 6.28f);
        }

        GameApp.enableTransparency();
        state = State.INTRO;
        showingItem = false;
        resetRound();
    }

    void resetRound() {
        flowers.clear();
        knives.clear();
        cleanKnifeTimer = CLEAN_EVERY_START;
        spiralTimer = SPIRAL_FIRST;
        sweepTimer = SWEEP_FIRST;
        diagonalTimer = DIAGONAL_FIRST;
        health = MAX_HEALTH;
        died = false;
        bloodSplashes.clear();
        wineTimer = WINE_FIRST;
        wineFalling = false;
        healFlash = 0f;
        agehaX = getWorldWidth() / 2 - AGEHA_WIDTH / 2;
        spawnTimer = 0f;
        timeLeft = NIGHT_LENGTH;
        caught = 0;
        missed = 0;
        passed = false;
        gotItem = false;
        catchFlash = 0f;
        knifeFlash = 0f;
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        totalTime += delta;

        fader.update(delta);
        if (fader.busy()) {
            draw();
            fader.render(getWorldWidth(), getWorldHeight());
            return;                      // no input while the screen fades in
        }

        // Escape: give up and go back to the main hall
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();
            return;
        }

        if (showingItem) {                 // the item panel: when it closes, back to the hall
            itemPopup.update(delta);
            if (!itemPopup.isOpen()) {
                backToHall();
                return;
            }
            draw();
            itemPopup.render(getWorldWidth(), getWorldHeight());
            return;
        }

        if (state == State.INTRO) {
            if (confirmPressed()) {
                resetRound();
                state = State.PLAYING;
            }
        } else if (state == State.PLAYING) {
            updatePlaying(delta);
        } else if (state == State.RESULT) {
            if (confirmPressed()) {
                if (passed && gotItem) {
                    // the memory item: into the collection (I), and the "memory item found" panel first
                    Items.give(Items.HAIR_TIE);
                    itemPopup.open(Items.HAIR_TIE);
                    showingItem = true;
                } else if (passed) {
                    backToHall();
                    return;
                } else {
                    resetRound();
                    state = State.PLAYING;
                }
            }
        }

        draw();
        ClickEffect.updateAndDraw(getMouseX(), getMouseY());
    }

    /** Like everywhere in the game, Enter / Space / E / a click goes on. */
    boolean confirmPressed() {
        return GameApp.isKeyJustPressed(Input.Keys.ENTER) || GameApp.isKeyJustPressed(Input.Keys.SPACE)
                || GameApp.isKeyJustPressed(Input.Keys.E) || GameApp.isButtonJustPressed(Input.Buttons.LEFT);
    }

    static final String[] AGEHA_DIRECTIONS = {"left", "right", "down"};

    static String agehaFrame(String direction, int number) {
        return "ageha_walk_" + direction + "_" + number;
    }

    final ScreenFader fader = new ScreenFader();

    // ---------- update ----------

    void updatePlaying(float delta) {
        // --- move Ageha ---
        moving = false;
        if (GameApp.isKeyPressed(Input.Keys.LEFT) || GameApp.isKeyPressed(Input.Keys.A)) {
            agehaX -= AGEHA_SPEED * delta;
            facingLeft = true;
            moving = true;
        }
        if (GameApp.isKeyPressed(Input.Keys.RIGHT) || GameApp.isKeyPressed(Input.Keys.D)) {
            agehaX += AGEHA_SPEED * delta;
            facingLeft = false;
            moving = true;
        }
        agehaX = GameApp.clamp(agehaX, 0, getWorldWidth() - AGEHA_WIDTH);
        if (moving) walkTimer += delta;

        // --- timer ---
        timeLeft -= delta;
        float progress = 1f - timeLeft / NIGHT_LENGTH;   // 0 at start -> 1 at end of night

        // --- spawn flowers ---
        spawnTimer -= delta;
        if (spawnTimer <= 0) {
            spawnFlower(progress);
            spawnTimer = SPAWN_START + (SPAWN_END - SPAWN_START) * progress;
        }

        // --- move flowers + catch check ---
        float catchW = CATCH_WIDTH;
        float catchX = agehaX + AGEHA_WIDTH / 2 - catchW / 2;
        float catchY = AGEHA_Y + AGEHA_HEIGHT - CATCH_HEIGHT;

        for (Flower f : flowers) {
            f.swayTime += delta;
            f.y -= f.speed * delta;
            f.x = f.startX + (float) Math.sin(f.swayTime * 2f) * f.swayAmount;
            f.rotation += 40f * delta;

            if (GameApp.rectCircleOverlap(catchX, catchY, catchW, CATCH_HEIGHT, f.x, f.y, f.radius)) {
                f.caught = true;
                caught++;
                catchFlash = 0.25f;
                flashX = f.x;
                flashY = f.y;
                playCatchSound();
            } else if (f.y < -f.radius) {
                f.missed = true;
                missed++;
            }
        }
        flowers.removeIf(f -> f.caught || f.missed);

        updateKnives(delta, progress, catchX, catchY, catchW);

        updateWine(delta, catchX, catchY, catchW);
        for (float[] b : bloodSplashes) b[2] += delta;
        bloodSplashes.removeIf(b -> b[2] >= BLOOD_FRAMES * BLOOD_FRAME_TIME);

        if (catchFlash > 0) catchFlash -= delta;
        if (knifeFlash > 0) knifeFlash -= delta;
        if (healFlash > 0) healFlash -= delta;

        // --- end of night (or all flowers for the item already caught) ---
        if (health <= 0 || timeLeft <= 0 || caught >= ITEM_TARGET) {
            timeLeft = Math.max(0, timeLeft);
            died = health <= 0;
            passed = !died && caught >= PASS_TARGET;
            gotItem = !died && caught >= ITEM_TARGET;
            state = State.RESULT;
            TimeOfDay.flowerGamePlayed();            // the night comes when Ageha is back in the hall (+ the dream)
        }
    }

    /** New knives, moving them, and touching Ageha (the same catch area as the flowers). */
    void updateKnives(float delta, float progress, float catchX, float catchY, float catchW) {

        cleanKnifeTimer -= delta;
        if (cleanKnifeTimer <= 0) {
            spawnCleanKnife();
            cleanKnifeTimer = CLEAN_EVERY_START + (CLEAN_EVERY_END - CLEAN_EVERY_START) * progress;
        }
        spiralTimer -= delta;
        if (spiralTimer <= 0) {
            spawnSpiral(progress);
            spiralTimer = SPIRAL_EVERY_START + (SPIRAL_EVERY_END - SPIRAL_EVERY_START) * progress;
        }
        sweepTimer -= delta;
        if (sweepTimer <= 0) {
            spawnSweep();
            sweepTimer = SWEEP_EVERY_START + (SWEEP_EVERY_END - SWEEP_EVERY_START) * progress;
        }

        diagonalTimer -= delta;
        if (diagonalTimer <= 0) {
            spawnDiagonal();
            diagonalTimer = DIAGONAL_EVERY_START + (DIAGONAL_EVERY_END - DIAGONAL_EVERY_START) * progress;
        }

        // knives only hit Ageha's body (a narrow box in the middle of the sprite)
        float hitX = agehaX + AGEHA_WIDTH / 2 - KNIFE_HIT_WIDTH / 2;
        float hitY = AGEHA_Y + 8;

        for (Knife k : knives) {
            if (k.delay > 0) {                   // not out yet (sweeps and spirals let them out one by one)
                k.delay -= delta;
                continue;
            }
            if (k.bloody) {
                k.distance += SPIRAL_GROW * delta;
                k.angle += SPIRAL_TURN * delta;
                double a = Math.toRadians(k.angle);
                k.x = k.centerX + (float) Math.cos(a) * k.distance;
                k.y = k.centerY + (float) Math.sin(a) * k.distance;
                // the blade points the way it moves: outward and a bit along the turn
                double dx = Math.cos(a) * SPIRAL_GROW - Math.sin(a) * Math.toRadians(SPIRAL_TURN) * k.distance;
                double dy = Math.sin(a) * SPIRAL_GROW + Math.cos(a) * Math.toRadians(SPIRAL_TURN) * k.distance;
                k.rotation = (float) Math.toDegrees(Math.atan2(dy, dx)) - 45;
                boolean offScreen = k.x < -KNIFE_SIZE || k.x > getWorldWidth() + KNIFE_SIZE
                        || k.y < -KNIFE_SIZE || k.y > getWorldHeight() + KNIFE_SIZE;
                if (offScreen && k.distance > getWorldWidth()) k.gone = true;
            } else {
                k.x += k.vx * delta;
                k.y += k.vy * delta;
                if (k.y < -KNIFE_SIZE || k.x < -2 * KNIFE_SIZE || k.x > getWorldWidth() + 2 * KNIFE_SIZE) k.gone = true;
            }

            if (GameApp.rectCircleOverlap(hitX, hitY, KNIFE_HIT_WIDTH, KNIFE_HIT_HEIGHT, k.x, k.y, KNIFE_HIT_RADIUS)) {
                k.hit = true;
                health = Math.max(0, health - KNIFE_DAMAGE);
                knifeFlash = 0.6f;
                knifeX = k.x;
                knifeY = k.y;
                bloodSplashes.add(new float[]{k.x, k.y, 0});
                playStabSound();
            }
        }
        knives.removeIf(k -> k.hit || k.gone);
    }

    /** A clean knife somewhere along the top, point down. */
    void spawnCleanKnife() {
        Knife k = new Knife();
        k.bloody = false;
        k.x = GameApp.random(80, getWorldWidth() - 80);
        k.y = getWorldHeight() + KNIFE_SIZE;
        k.vy = -GameApp.random(CLEAN_FALL_MIN, CLEAN_FALL_MAX);
        k.rotation = -90 - 45;                   // the picture points up-right; turned so the point is down
        knives.add(k);
    }

    /**
     * A spiral of bloody knives from a point in the upper half of the sky: two arms; the knives of an arm come
     * out one after the other (SPIRAL_GAP_TIME apart, each a bit further round), so they lie far apart along
     * a turning, opening curve.
     */
    void spawnSpiral(float progress) {
        float cx = GameApp.random(300, getWorldWidth() - 300);
        float cy = GameApp.random(getWorldHeight() * 0.55f, getWorldHeight() - 120);
        int perArm = progress > 0.6f ? SPIRAL_PER_ARM + 1 : SPIRAL_PER_ARM;
        float start = GameApp.random(0, 360);
        for (int arm = 0; arm < SPIRAL_ARMS; arm++) {
            for (int i = 0; i < perArm; i++) {
                Knife k = new Knife();
                k.bloody = true;
                k.centerX = cx;
                k.centerY = cy;
                k.angle = start + arm * 360f / SPIRAL_ARMS + i * SPIRAL_ARM_STEP;
                k.distance = 10;
                k.x = cx;
                k.y = cy;
                k.delay = i * SPIRAL_GAP_TIME;
                knives.add(k);
            }
        }
    }

    /** A short row of clean knives from a top corner (left or right), flying at Ageha's place at that moment. */
    void spawnDiagonal() {
        boolean fromLeft = GameApp.random(0f, 1f) < 0.5f;
        float startX = fromLeft ? -KNIFE_SIZE : getWorldWidth() + KNIFE_SIZE;
        float startY = GameApp.random(getWorldHeight() * 0.55f, getWorldHeight() * 0.9f);
        float targetX = agehaX + AGEHA_WIDTH / 2 + GameApp.random(-60, 60);
        float targetY = AGEHA_Y + 40;
        double dir = Math.atan2(targetY - startY, targetX - startX);
        for (int i = 0; i < DIAGONAL_KNIVES; i++) {
            Knife k = new Knife();
            k.bloody = false;
            k.x = startX;
            k.y = startY;
            k.vx = (float) Math.cos(dir) * DIAGONAL_SPEED;
            k.vy = (float) Math.sin(dir) * DIAGONAL_SPEED;
            k.rotation = (float) Math.toDegrees(dir) - 45;   // the point flies first
            k.delay = i * DIAGONAL_STEP;
            knives.add(k);
        }
    }

    /** A sweep: fast clean knives one after the other along the top, left to right or right to left, with a gap. */
    void spawnSweep() {
        boolean leftToRight = GameApp.random(0f, 1f) < 0.5f;
        float margin = 50;
        float step = (getWorldWidth() - 2 * margin) / (SWEEP_KNIVES - 1);
        int gap = (int) GameApp.random(1, SWEEP_KNIVES - 3);   // these two places stay empty
        for (int i = 0; i < SWEEP_KNIVES; i++) {
            if (i == gap || i == gap + 1) {
                continue;
            }
            int place = leftToRight ? i : SWEEP_KNIVES - 1 - i;
            Knife k = new Knife();
            k.bloody = false;
            k.x = margin + place * step;
            k.y = getWorldHeight() + KNIFE_SIZE;
            k.vy = -SWEEP_FALL;
            k.rotation = -90 - 45;
            k.delay = i * SWEEP_STEP;
            knives.add(k);
        }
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

    /** The wine bottle: rarely one falls; catching it gives WINE_HEAL health back (not more than MAX_HEALTH). */
    void updateWine(float delta, float catchX, float catchY, float catchW) {
        if (!wineFalling) {
            wineTimer -= delta;
            if (wineTimer <= 0) {
                wineFalling = true;
                wineX = GameApp.random(100, getWorldWidth() - 100);
                wineY = getWorldHeight() + WINE_H;
                wineSway = GameApp.random(0, 6.28f);
            }
            return;
        }
        wineSway += delta;
        wineY -= WINE_FALL * delta;
        float x = wineX + (float) Math.sin(wineSway * 1.5f) * 14;
        if (GameApp.rectOverlap(catchX, catchY, catchW, CATCH_HEIGHT, x - WINE_W / 2, wineY - WINE_H / 2, WINE_W, WINE_H)) {
            health = Math.min(MAX_HEALTH, health + WINE_HEAL);
            healFlash = 0.8f;
            GameApp.getSound("catch").play(0.5f * Sfx.volume, 1.5f, 0f);   // the chime, high: something good
            wineFalling = false;
            wineTimer = GameApp.random(WINE_EVERY_MIN, WINE_EVERY_MAX);
        } else if (wineY < -WINE_H) {
            wineFalling = false;                 // missed it
            wineTimer = GameApp.random(WINE_EVERY_MIN, WINE_EVERY_MAX);
        }
    }

    static String bloodFrame(int number) {
        return "f1_blood_" + number;
    }

    void playCatchSound() {
        float pitch = NOTE_PITCHES[(caught - 1) % NOTE_PITCHES.length];
        // volume 0.6, pitch = note, pan 0 (center)
        GameApp.getSound("catch").play(0.45f * Sfx.volume, pitch, 0f);
    }

    void spawnFlower(float progress) {
        Flower f = new Flower();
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

    // ---------- draw ----------

    void draw() {
        // Black-and-white world (color returns after this floor -> yellow)
        GameApp.clearScreen(12, 12, 16);

        GameApp.enableTransparency();   // SpriteBatch.end() turns blending off, so turn it on again
        GameApp.startShapeRenderingFilled();
        drawBackground();
        if (catchFlash > 0) {
            int a = (int) (255 * (catchFlash / 0.25f));
            GameApp.drawCircle(flashX, flashY, 30 + (0.25f - catchFlash) * 120, new Color(1, 1, 1, a / 255f * 0.5f));
        }
        if (knifeFlash > 0) {
            float k = knifeFlash / 0.6f;
            GameApp.drawCircle(knifeX, knifeY, 30 + (1 - k) * 60, new Color(0.45f, 0.05f, 0.08f, 0.5f * k));
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        for (Flower f : flowers) drawFlower(f);
        if (wineFalling && state == State.PLAYING) {
            float x = wineX + (float) Math.sin(wineSway * 1.5f) * 14;
            GameApp.drawTexture(WINE, x - WINE_W / 2, wineY - WINE_H / 2, WINE_W, WINE_H);
        }
        drawAgeha();
        drawKnives();
        drawBlood();
        drawHud();
        GameApp.endSpriteRendering();

        if (state == State.INTRO) drawOverlay(introLines());
        if (state == State.RESULT) drawOverlay(resultLines());
    }

    void drawBackground() {
        // twinkling stars
        for (int i = 0; i < starX.length; i++) {
            float b = 0.4f + 0.3f * (float) Math.sin(totalTime * 1.5f + starPhase[i]);
            GameApp.drawCircle(starX[i], starY[i], 1.6f, new Color(b, b, b, 1));
        }
        // moon
        GameApp.drawCircle(1100, 610, 55, new Color(0.85f, 0.85f, 0.85f, 1));
        GameApp.drawCircle(1120, 625, 50, new Color(12 / 255f, 12 / 255f, 16 / 255f, 1)); // crescent cut
        // garden floor
        GameApp.drawRect(0, 0, getWorldWidth(), AGEHA_Y + 8, new Color(0.18f, 0.18f, 0.2f, 1));
        // mansion silhouette on the left
        GameApp.drawRect(0, AGEHA_Y, 140, 380, new Color(0.08f, 0.08f, 0.1f, 1));
        GameApp.drawRect(40, AGEHA_Y + 380, 60, 60, new Color(0.08f, 0.08f, 0.1f, 1));
        GameApp.drawRect(30, AGEHA_Y + 200, 30, 45, new Color(0.25f, 0.25f, 0.25f, 1)); // dim window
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

    /** The knives, turned the way they point (over Ageha, so you see them when they hit). */
    void drawKnives() {
        SpriteBatch batch = GameApp.getSpriteBatch();
        Texture clean = GameApp.getTexture(KNIFE_CLEAN);
        Texture bloody = GameApp.getTexture(KNIFE_BLOODY);
        float half = KNIFE_SIZE / 2;
        for (Knife k : knives) {
            if (k.delay > 0) {
                continue;                        // not out yet
            }
            Texture t = k.bloody ? bloody : clean;
            batch.draw(t, k.x - half, k.y - half, half, half, KNIFE_SIZE, KNIFE_SIZE, 1, 1, k.rotation,
                    0, 0, t.getWidth(), t.getHeight(), false, false);
        }
    }

    /** A falling flower: the red night flower picture, turning slowly (call between start/endSpriteRendering). */
    void drawFlower(Flower f) {
        float size = f.radius * FLOWER_DRAW_SCALE;
        float half = size / 2;
        GameApp.getSpriteBatch().draw(flowerTexture, f.x - half, f.y - half, half, half, size, size, 1, 1, f.rotation,
                0, 0, flowerTexture.getWidth(), flowerTexture.getHeight(), false, false);
    }

    void drawAgeha() {
        String name;
        if (state == State.PLAYING && moving) {
            String dir = facingLeft ? "left" : "right";
            int frame = ((int) (walkTimer / 0.15f)) % 2 == 0 ? 1 : 3;   // the two step frames
            name = agehaFrame(dir, frame);
        } else {
            name = agehaFrame("down", 2);                              // standing
        }
        GameApp.drawTexture(name, agehaX, AGEHA_Y, AGEHA_WIDTH, AGEHA_HEIGHT);
    }

    void drawHud() {
        if (state == State.INTRO) return;
        GameApp.drawText("f1_mid", "Flowers: " + caught + " / " + PASS_TARGET, 170, 690, "white");
        String star = caught >= ITEM_TARGET ? "  (item!)" : "  (item: " + ITEM_TARGET + ")";
        GameApp.drawText("f1_small", star, 170, 645, "gray-400");
        GameApp.drawText("f1_mid", "Night: " + (int) Math.ceil(timeLeft) + "s", 900, 690, "white");
        GameApp.drawText("f1_mid", "Health: " + health, 900, 645, health <= 30 ? "red-400" : "white");
        if (healFlash > 0) {
            GameApp.drawText("f1_mid", "+" + WINE_HEAL, agehaX + AGEHA_WIDTH / 2 - 20,
                    AGEHA_Y + AGEHA_HEIGHT + 10 + (0.8f - healFlash) * 50, "green-400");
        }
        if (knifeFlash > 0) {
            GameApp.drawText("f1_mid", "-" + KNIFE_DAMAGE, knifeX - 15, knifeY + 60 + (0.6f - knifeFlash) * 60, "red-400");
        }
    }

    void drawOverlay(String[] lines) {
        GameApp.enableTransparency();   // SpriteBatch.end() turns blending off, so turn it on again
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(0, 0, getWorldWidth(), getWorldHeight(), new Color(0, 0, 0, 0.7f));
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        float y = getWorldHeight() / 2 + 120;
        GameApp.drawTextCentered("f1_big", lines[0], getWorldWidth() / 2, y, "white");
        for (int i = 1; i < lines.length; i++) {
            GameApp.drawTextCentered("f1_small", lines[i], getWorldWidth() / 2, y - 70 - (i - 1) * 40, "gray-300");
        }
        GameApp.endSpriteRendering();
    }

    String[] introLines() {
        return new String[]{
                "Floor 1 - Queen of the Night",
                "\"...Flowers? Falling from the ceiling?\"",
                "They only bloom for one night. Catch them before they hit the ground.",
                "Catch " + PASS_TARGET + " to clear the floor. Catch " + ITEM_TARGET + " for something more.",
                "Don't touch the knives. Each one takes " + KNIFE_DAMAGE + " of your " + MAX_HEALTH + " health.",
                "A / D or LEFT / RIGHT to move",
                "Press Enter to start"
        };
    }

    String[] resultLines() {
        if (passed && gotItem) {
            return new String[]{
                    "The night is over.",
                    "You caught " + caught + " flowers.",
                    "Something is tangled between the petals... a hair tie?",
                    "Press Enter to continue"
            };
        } else if (passed) {
            return new String[]{
                    "The night is over.",
                    "You caught " + caught + " flowers. The floor is cleared.",
                    "(You feel like you missed something here...)",
                    "Press Enter to continue"
            };
        } else {
            return new String[]{
                    "The petals faded...",
                    "You caught " + caught + " / " + PASS_TARGET + ".",
                    "The flowers will bloom again tonight.",
                    "Press Enter to try again"
            };
        }
    }

    /** Back to the main hall, Ageha standing in front of Bluma. */
    void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen(NEXT_SCREEN);
    }

    @Override
    public void hide() {
        GameApp.disposeFont("f1_big");
        GameApp.disposeFont("f1_mid");
        GameApp.disposeFont("f1_small");
        GameApp.disposeSound("catch");
        DialogueBox.disposeAssets();
        flowerTexture.dispose();
        for (int i = 1; i <= BLOOD_FRAMES; i++) {
            GameApp.disposeTexture(bloodFrame(i));
        }
        for (String stab : STAB_SOUNDS) {
            GameApp.disposeSound(stab);
        }
        GameApp.disposeTexture(WINE);
        GameApp.disposeTexture(KNIFE_CLEAN);
        GameApp.disposeTexture(KNIFE_BLOODY);
        // (the music stops when the main hall plays its own again)
        for (String d : AGEHA_DIRECTIONS) {
            for (int n = 1; n <= 3; n++) {
                GameApp.disposeTexture(agehaFrame(d, n));
            }
        }
    }
}