package nl.saxion.game.eclosion.minigames;

import nl.saxion.gameapp.GameApp;

/**
 * Something that now and then falls from the top in the flower minigame and can be caught
 * (the bandage, the wine bottle). It sways a little while it falls.
 *
 *   Pickup bandage = new Pickup("f1_bandage", 48, 21, 140, 12, 13, 19);
 *   if (bandage.update(delta, worldW, worldH, catchX, catchY, catchW, catchH)) { ...caught... }
 *   bandage.draw();                                  // between start/endSpriteRendering
 */
public class Pickup {
    final String texture;
    final float width, height;     // drawn this big
    final float fallSpeed;         // pixels per second
    final float first;             // seconds before the first one
    final float everyMin, everyMax;  // then one every min - max seconds

    float timer;
    boolean falling;
    float x, y, sway;

    public Pickup(String texture, float width, float height, float fallSpeed, float first, float everyMin, float everyMax) {
        this.texture = texture;
        this.width = width;
        this.height = height;
        this.fallSpeed = fallSpeed;
        this.first = first;
        this.everyMin = everyMin;
        this.everyMax = everyMax;
        reset();
    }

    /** A new round: nothing falling, the first one after `first` seconds. */
    void reset() {
        timer = first;
        falling = false;
    }

    /** Moves it; true when it was caught this frame (then the next one comes after a while). */
    boolean update(float delta, float worldW, float worldH, float catchX, float catchY, float catchW, float catchH) {
        if (!falling) {
            timer -= delta;
            if (timer <= 0) {
                falling = true;
                x = GameApp.random(100, worldW - 100);
                y = worldH + height;
                sway = GameApp.random(0, 6.28f);
            }
            return false;
        }
        sway += delta;
        y -= fallSpeed * delta;
        float cx = swayX();
        if (GameApp.rectOverlap(catchX, catchY, catchW, catchH, cx - width / 2, y - height / 2, width, height)) {
            falling = false;
            timer = GameApp.random(everyMin, everyMax);
            return true;
        }
        if (y < -height) {
            falling = false;                     // missed it
            timer = GameApp.random(everyMin, everyMax);
        }
        return false;
    }

    void draw() {
        if (falling) {
            GameApp.drawTexture(texture, swayX() - width / 2, y - height / 2, width, height);
        }
    }

    /** Like draw(), but the wings beat: the picture gets narrower and wider (for the butterfly). */
    void drawFlapping(float time) {
        if (falling) {
            float w = width * (0.35f + 0.65f * Math.abs((float) Math.sin(time * 9)));
            GameApp.drawTexture(texture, swayX() - w / 2, y - height / 2, w, height);
        }
    }

    private float swayX() {
        return x + (float) Math.sin(sway * 1.5f) * 14;
    }
}
