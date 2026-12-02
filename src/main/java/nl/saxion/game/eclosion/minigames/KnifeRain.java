package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.function.Consumer;

import static nl.saxion.game.eclosion.minigames.Floor1FlowerScreen.AGEHA_HEIGHT;
import static nl.saxion.game.eclosion.minigames.Floor1FlowerScreen.AGEHA_Y;

/**
 * The knives of the flower minigame: when and where they come, how they move, and touching Ageha.
 *
 *  - clean     : alone, straight down from the top, fast
 *  - sweep     : a row of clean knives along the top, one after the other, with a gap to stand in
 *  - diagonal  : a short row from a top corner, aimed at where Ageha is
 *  - lock-on   : 7 knives in a half circle above him are locked on him for LOCK_AIM seconds (0.5), then they
 *                fly at the spot they were locked on (so he can still step away)
 *  - spiral    : bloody knives come out of a point in the sky in two arms, slowly turning and opening up
 *
 * All of them start slow and get faster after 15 s and after 30 s (KNIFE_SPEED). They only hurt when they touch
 * Ageha's body (a narrow box); then whenHit gets the knife.
 *
 * <pre>{@code
 * KnifeRain knives = new KnifeRain(1280, 720, knife -> ...hurt Ageha...);
 * knives.load(); knives.reset();
 * knives.update(delta, progress, secondsIntoTheNight, agehaMiddleX);   // every frame while playing
 * knives.draw(1);                                                       // between start/endSpriteRendering
 * }</pre>
 */
class KnifeRain {
    // the pictures: "Pixel Art Knife - Clean/Bloody" by Frontline Studios, CC BY-SA 4.0 (see textures/CREDITS.txt)
    static final String KNIFE_CLEAN = "f1_knife_clean";
    static final String KNIFE_BLOODY = "f1_knife_bloody";
    static final float KNIFE_SIZE = 64f;             // the 32x32 pictures drawn twice as big
    static final float KNIFE_HIT_RADIUS = 9f;        // how close to the middle of a knife counts as touching
    // knives only hit Ageha's body itself: a narrow box, much smaller than the flower catch zone
    static final float KNIFE_HIT_WIDTH = 36f;
    static final float KNIFE_HIT_HEIGHT = 95f;
    static final float KNIFE_FADE_IN = 0.18f;        // a knife that comes out (spiral) fades in, not pops in
    static final float KNIFE_GROW_IN = 0.25f;        // ... and grows from half size to full size
    static final float KNIFE_TURN_SMOOTH = 10f;      // how fast a knife turns to where it flies (higher = quicker)

    // all knives start slow, get faster after 15 s and again after 30 s, then stay that fast until the night ends
    // (1 = the speeds below; the change takes KNIFE_SPEED_RAMP seconds, so it is smooth)
    static final float[] KNIFE_SPEED_AT = {0f, 15f, 30f};
    static final float[] KNIFE_SPEED = {0.6f, 0.85f, 1.1f};
    static final float KNIFE_SPEED_RAMP = 1.5f;

    // clean knives: straight down from the top, fast
    static final float CLEAN_EVERY_START = 2.4f;     // seconds between single clean knives at the start of the night
    static final float CLEAN_EVERY_END = 1.4f;       // ...and at the end
    static final float CLEAN_FALL_MIN = 240f;        // faster than the flowers (150 - 240)
    static final float CLEAN_FALL_MAX = 300f;

    // a sweep: clean knives fall one after the other from the left edge to the right edge (or right to left),
    // even faster; somewhere in the row there is a gap to stand in
    static final float SWEEP_FIRST = 5f;
    static final float SWEEP_EVERY_START = 10f;
    static final float SWEEP_EVERY_END = 7f;
    static final int SWEEP_KNIVES = 14;              // places along the top (2 of them, next to each other, stay empty)
    static final float SWEEP_STEP = 0.12f;           // seconds between two knives of a sweep
    static final float SWEEP_FALL = 380f;

    // diagonal knives: now and then a short row of clean knives flies in from a top corner, aimed at Ageha
    static final float DIAGONAL_FIRST = 8f;
    static final float DIAGONAL_EVERY_START = 9f;
    static final float DIAGONAL_EVERY_END = 5.5f;
    static final int DIAGONAL_KNIVES = 3;
    static final float DIAGONAL_STEP = 0.22f;        // seconds between them
    static final float DIAGONAL_SPEED = 360f;

    // locked on: 7 knives in a half circle above Ageha
    static final float LOCK_FIRST = 16f;
    static final float LOCK_EVERY_START = 15f;
    static final float LOCK_EVERY_END = 10f;
    static final int LOCK_KNIVES = 7;
    static final float LOCK_RADIUS = 270f;           // how far from Ageha they appear
    static final float LOCK_AIM = 0.5f;              // seconds they are locked on (follow Ageha) ...
    static final float LOCK_HOLD = 0f;               // ... then they fly straight at that spot
    static final float LOCK_SPEED = 560f;

    // bloody knives: a spiral of two arms, many knives far apart, slow
    static final float SPIRAL_FIRST = 11f;
    static final float SPIRAL_EVERY_START = 14f;
    static final float SPIRAL_EVERY_END = 10f;
    static final int SPIRAL_ARMS = 2;
    static final int SPIRAL_PER_ARM = 6;             // 12 knives in one spiral (14 near the end)
    static final float SPIRAL_GAP_TIME = 0.45f;      // seconds between two knives of an arm
    static final float SPIRAL_ARM_STEP = 26f;        // degrees each next knife of an arm starts further round
    static final float SPIRAL_GROW = 60f;            // pixels per second the spiral opens up
    static final float SPIRAL_TURN = 30f;            // degrees per second the spiral turns
    static final float SPIRAL_EASE_IN = 0.9f;        // a spiral knife starts slowly and reaches full speed in this time

    final ArrayList<Knife> knives = new ArrayList<>();
    float cleanTimer, spiralTimer, sweepTimer, diagonalTimer, lockTimer;
    private final float worldW, worldH;
    private final Consumer<Knife> whenHit;

    KnifeRain(float worldW, float worldH, Consumer<Knife> whenHit) {
        this.worldW = worldW;
        this.worldH = worldH;
        this.whenHit = whenHit;
    }

    void load() {
        GameApp.addTexture(KNIFE_CLEAN, "textures/minigame1/knife_clean.png");
        GameApp.addTexture(KNIFE_BLOODY, "textures/minigame1/knife_bloody.png");
        // smooth filtering: the knives turn and move without the pixels flickering
        GameApp.getTexture(KNIFE_CLEAN).setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        GameApp.getTexture(KNIFE_BLOODY).setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void dispose() {
        GameApp.disposeTexture(KNIFE_CLEAN);
        GameApp.disposeTexture(KNIFE_BLOODY);
    }

    /** A new night: no knives, the first of each kind after its own time. */
    void reset() {
        knives.clear();
        cleanTimer = CLEAN_EVERY_START;
        spiralTimer = SPIRAL_FIRST;
        sweepTimer = SWEEP_FIRST;
        diagonalTimer = DIAGONAL_FIRST;
        lockTimer = LOCK_FIRST;
    }

    /** How fast the knives are now: slow at first, faster after 15 s and after 30 s (smoothly), then the same. */
    static float speedAt(float secondsIntoTheNight) {
        float speed = KNIFE_SPEED[0];
        for (int i = 1; i < KNIFE_SPEED.length; i++) {
            float into = Math.max(0, Math.min(1, (secondsIntoTheNight - KNIFE_SPEED_AT[i]) / KNIFE_SPEED_RAMP));
            speed += (KNIFE_SPEED[i] - KNIFE_SPEED[i - 1]) * into * into * (3 - 2 * into);
        }
        return speed;
    }

    /**
     * New knives, moving them, and touching Ageha. progress = 0 at the start of the night, 1 when it is as hard as
     * it gets; agehaMiddle = the middle of Ageha (x).
     */
    void update(float delta, float progress, float secondsIntoTheNight, float agehaMiddle) {
        spawnNew(delta, progress, agehaMiddle);
        float hitX = agehaMiddle - KNIFE_HIT_WIDTH / 2;
        float hitY = AGEHA_Y + 8;
        float aimY = AGEHA_Y + AGEHA_HEIGHT * 0.5f;
        float kd = delta * speedAt(secondsIntoTheNight);   // the knives move this far this frame
        for (Knife k : knives) {
            if (k.delay > 0) {                   // not out yet (sweeps and spirals let them out one by one)
                k.delay -= delta;
                continue;
            }
            k.age += delta;
            if (k.lockOn && (k.aim > 0 || k.hold > 0)) {
                aimAndLock(k, delta, agehaMiddle, aimY);
                continue;                        // can't hurt while it aims or waits
            }
            if (k.bloody) {
                moveInSpiral(k, delta, kd);
            } else {
                k.x += k.vx * kd;
                k.y += k.vy * kd;
                if (k.y < -KNIFE_SIZE || k.x < -2 * KNIFE_SIZE || k.x > worldW + 2 * KNIFE_SIZE
                        || (k.lockOn && k.y > worldH + 2 * KNIFE_SIZE)) k.gone = true;
            }
            if (GameApp.rectCircleOverlap(hitX, hitY, KNIFE_HIT_WIDTH, KNIFE_HIT_HEIGHT, k.x, k.y, KNIFE_HIT_RADIUS)) {
                k.hit = true;
                whenHit.accept(k);
            }
        }
        knives.removeIf(k -> k.hit || k.gone);
    }

    private void spawnNew(float delta, float progress, float agehaMiddle) {
        cleanTimer -= delta;
        if (cleanTimer <= 0) {
            spawnClean();
            cleanTimer = lerp(CLEAN_EVERY_START, CLEAN_EVERY_END, progress);
        }
        spiralTimer -= delta;
        if (spiralTimer <= 0) {
            spawnSpiral(progress);
            spiralTimer = lerp(SPIRAL_EVERY_START, SPIRAL_EVERY_END, progress);
        }
        sweepTimer -= delta;
        if (sweepTimer <= 0) {
            spawnSweep();
            sweepTimer = lerp(SWEEP_EVERY_START, SWEEP_EVERY_END, progress);
        }
        diagonalTimer -= delta;
        if (diagonalTimer <= 0) {
            spawnDiagonal(agehaMiddle);
            diagonalTimer = lerp(DIAGONAL_EVERY_START, DIAGONAL_EVERY_END, progress);
        }
        lockTimer -= delta;
        if (lockTimer <= 0) {
            spawnLockOn(agehaMiddle);
            lockTimer = lerp(LOCK_EVERY_START, LOCK_EVERY_END, progress);
        }
    }

    private static float lerp(float start, float end, float progress) {
        return start + (end - start) * progress;
    }

    /** Lock-on: first it turns after Ageha (aim), then it points at the spot he was in (hold), then it flies there. */
    private void aimAndLock(Knife k, float delta, float agehaMiddle, float aimY) {
        if (k.aim > 0) {
            double dir = Math.atan2(aimY - k.y, agehaMiddle - k.x);
            k.rotation = turnTowards(k.rotation, (float) Math.toDegrees(dir) - 45, delta);
            k.aim -= delta;
            if (k.aim <= 0) {
                k.targetX = agehaMiddle;         // locked: this spot, he can still step away
                k.targetY = aimY;
                k.hold = LOCK_HOLD;
            }
            return;
        }
        double dir = Math.atan2(k.targetY - k.y, k.targetX - k.x);
        k.rotation = turnTowards(k.rotation, (float) Math.toDegrees(dir) - 45, delta);
        k.hold -= delta;
        if (k.hold <= 0) {
            k.vx = (float) Math.cos(dir) * LOCK_SPEED;
            k.vy = (float) Math.sin(dir) * LOCK_SPEED;
            k.rotation = (float) Math.toDegrees(dir) - 45;
        }
    }

    /** A spiral knife: it starts slowly, goes round the centre and further out; the blade turns the way it moves. */
    private void moveInSpiral(Knife k, float delta, float kd) {
        float oldX = k.x, oldY = k.y;
        float t = Math.min(1, k.age / SPIRAL_EASE_IN);
        float ease = t * t * (3 - 2 * t);
        k.distance += SPIRAL_GROW * (0.25f + 0.75f * ease) * kd;
        k.angle += SPIRAL_TURN * (0.25f + 0.75f * ease) * kd;
        double a = Math.toRadians(k.angle);
        k.x = k.centerX + (float) Math.cos(a) * k.distance;
        k.y = k.centerY + (float) Math.sin(a) * k.distance;
        if (k.x != oldX || k.y != oldY) {
            float want = (float) Math.toDegrees(Math.atan2(k.y - oldY, k.x - oldX)) - 45;
            k.rotation = k.age < delta * 1.5f ? want : turnTowards(k.rotation, want, delta);
        }
        boolean offScreen = k.x < -KNIFE_SIZE || k.x > worldW + KNIFE_SIZE || k.y < -KNIFE_SIZE || k.y > worldH + KNIFE_SIZE;
        if (offScreen && k.distance > worldW) k.gone = true;
    }

    /** Turns an angle (degrees) a bit towards another, the short way round: smooth turning. */
    static float turnTowards(float from, float to, float delta) {
        float diff = ((to - from) % 360 + 540) % 360 - 180;
        return from + diff * Math.min(1, KNIFE_TURN_SMOOTH * delta);
    }

    // ---------- new knives ----------

    /** A clean knife somewhere along the top, point down. */
    private void spawnClean() {
        Knife k = new Knife();
        k.x = GameApp.random(80, worldW - 80);
        k.y = worldH + KNIFE_SIZE;
        k.vy = -GameApp.random(CLEAN_FALL_MIN, CLEAN_FALL_MAX);
        k.rotation = -90 - 45;                   // the picture points up-right; turned so the point is down
        knives.add(k);
    }

    /** Two arms of bloody knives from a point in the upper half of the sky, coming out one after the other. */
    private void spawnSpiral(float progress) {
        float cx = GameApp.random(300, worldW - 300);
        float cy = GameApp.random(worldH * 0.55f, worldH - 120);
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

    /** 7 clean knives in a half circle above Ageha (they aim, lock and fly, see aimAndLock). */
    private void spawnLockOn(float agehaMiddle) {
        float cy = AGEHA_Y + AGEHA_HEIGHT * 0.5f;
        for (int i = 0; i < LOCK_KNIVES; i++) {
            double a = Math.toRadians(20 + i * 140.0 / (LOCK_KNIVES - 1));   // from right-up to left-up
            Knife k = new Knife();
            k.lockOn = true;
            k.x = GameApp.clamp(agehaMiddle + (float) Math.cos(a) * LOCK_RADIUS, 40, worldW - 40);
            k.y = Math.min(worldH - 40, cy + (float) Math.sin(a) * LOCK_RADIUS);
            k.rotation = (float) Math.toDegrees(Math.atan2(cy - k.y, agehaMiddle - k.x)) - 45;
            k.delay = i * 0.05f;                 // they appear one after the other, quickly
            k.aim = LOCK_AIM + (LOCK_KNIVES - 1 - i) * 0.05f;   // ... and all fly at the same moment
            knives.add(k);
        }
    }

    /** A short row of clean knives from a top corner (left or right), flying at Ageha's place at that moment. */
    private void spawnDiagonal(float agehaMiddle) {
        boolean fromLeft = GameApp.random(0f, 1f) < 0.5f;
        float startX = fromLeft ? -KNIFE_SIZE : worldW + KNIFE_SIZE;
        float startY = GameApp.random(worldH * 0.55f, worldH * 0.9f);
        float targetX = agehaMiddle + GameApp.random(-60, 60);
        float targetY = AGEHA_Y + 40;
        double dir = Math.atan2(targetY - startY, targetX - startX);
        for (int i = 0; i < DIAGONAL_KNIVES; i++) {
            Knife k = new Knife();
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
    private void spawnSweep() {
        boolean leftToRight = GameApp.random(0f, 1f) < 0.5f;
        float margin = 50;
        float step = (worldW - 2 * margin) / (SWEEP_KNIVES - 1);
        int gap = (int) GameApp.random(1, SWEEP_KNIVES - 3);   // these two places stay empty
        for (int i = 0; i < SWEEP_KNIVES; i++) {
            if (i == gap || i == gap + 1) {
                continue;
            }
            int place = leftToRight ? i : SWEEP_KNIVES - 1 - i;
            Knife k = new Knife();
            k.x = margin + place * step;
            k.y = worldH + KNIFE_SIZE;
            k.vy = -SWEEP_FALL;
            k.rotation = -90 - 45;
            k.delay = i * SWEEP_STEP;
            knives.add(k);
        }
    }

    // ---------- drawing ----------

    /** The knives, turned the way they point. alpha = 1, less while they fade away at the end. */
    void draw(float alpha) {
        SpriteBatch batch = GameApp.getSpriteBatch();
        Texture clean = GameApp.getTexture(KNIFE_CLEAN);
        Texture bloody = GameApp.getTexture(KNIFE_BLOODY);
        float half = KNIFE_SIZE / 2;
        for (Knife k : knives) {
            if (k.delay > 0) {
                continue;                        // not out yet
            }
            Texture t = k.bloody ? bloody : clean;
            batch.setColor(1, 1, 1, Math.min(1, k.age / KNIFE_FADE_IN) * alpha);   // fades in where it comes out ...
            float grow = 0.5f + 0.5f * Math.min(1, k.age / KNIFE_GROW_IN);          // ... and grows to its size
            batch.draw(t, k.x - half, k.y - half, half, half, KNIFE_SIZE, KNIFE_SIZE, grow, grow, k.rotation,
                    0, 0, t.getWidth(), t.getHeight(), false, false);
        }
        batch.setColor(Color.WHITE);
    }

    /** A small dark red mark on the spot the lock-on knives locked on, while they wait (shape rendering). */
    void drawLockedSpot() {
        for (Knife k : knives) {
            if (k.lockOn && k.aim <= 0 && k.hold > 0) {
                GameApp.drawCircle(k.targetX, k.targetY, 10, new Color(0.6f, 0.08f, 0.14f, 0.35f));
                return;                          // all of them have the same spot
            }
        }
    }
}
