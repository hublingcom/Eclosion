package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.gameapp.GameApp;

/**
 * Another character in a place (Bluma, Niri, ...): stands still or walks somewhere with the same walk
 * animation as Ageha, fades in and out, is lit like Ageha and is sized to match him.
 * (x, y) is the bottom-left of the sprite in world units.
 *
 * <pre>{@code
 * // Bluma: frames 284 x 428, she is 412 high inside them, as tall as Ageha (1), Ageha is 98 here
 * Npc bluma = new Npc("bluma_walk", 284, 428, 412, 1f, 98);
 *
 * // show():
 * bluma.loadSprites();
 * bluma.showAt(500, 300, "down");                    // middle of the feet at this world spot
 * map.solids.add(bluma.blockArea());                 // optional: Ageha can't walk through her
 *
 * // render():
 * boolean there = bluma.moveToward(700, 300, 105, delta);   // walk (call every frame until true)
 * GameApp.startSpriteRendering();
 * bluma.draw(null);                                  // or draw(roomLight)
 * GameApp.endSpriteRendering();
 *
 * bluma.fadeOut();  ...  if (bluma.isFadedOut()) bluma.hide();
 * }</pre>
 */
public class Npc {
    /** Ageha's figure fills 311 of the 330 pixels of his frame; other characters are sized to match him. */
    static final float AGEHA_FIGURE = 311f / 330f;
    private static final float FADE_SPEED = 1.6f;    // fading in/out takes about 0.6 s

    final String spritePrefix;      // e.g. "bluma_walk" -> textures/sprites/bluma_walk_down_2.png
    final float frameRatio;         // frame width / height
    final float heightFactor;       // drawn height = agehaHeight * heightFactor
    /** Ageha's height in this place: the character is sized from it, and so are the steps. */
    public float agehaHeight;
    /** Bottom-left of the sprite (world). */
    public float x, y;
    /** "down", "up", "left" or "right". */
    public String facing = "down";
    Color tint = new Color(Color.WHITE);
    boolean visible = true;         // a character can come in later
    float vx = 0, vy = 0;           // speed while going somewhere (moveToward), for a soft start and stop
    boolean moving = false;         // walking right now (moveToward): the walk frames play
    float walkDistance = 0;         // for the walk frames
    float alpha = 1;                // 0 = invisible ... 1 = fully there (for fading in and out)
    float fadeTo = 1;
    Rectangle block = null;         // the part Ageha can't walk into (null = he can walk through)

    /**
     * frameW/frameH = size of the sprite frames, figureH = how tall the character is inside a frame,
     * relativeHeight: 1 = as tall as Ageha, agehaHeight = Ageha's height in this place.
     */
    public Npc(String spritePrefix, float frameW, float frameH, float figureH, float relativeHeight, float agehaHeight) {
        this.spritePrefix = spritePrefix;
        this.frameRatio = frameW / frameH;
        // same figure height as Ageha (times relativeHeight), whatever padding the frame has
        this.heightFactor = AGEHA_FIGURE * (frameH / figureH) * relativeHeight;
        this.agehaHeight = agehaHeight;
    }

    public void loadSprites() {
        WalkAnimation.loadFrames(spritePrefix);
    }

    public void disposeSprites() {
        WalkAnimation.disposeFrames(spritePrefix);
    }

    // ---------- size ----------
    public float height() {
        return agehaHeight * heightFactor;
    }

    public float width() {
        return height() * frameRatio;
    }

    /** Middle of the feet (x). */
    public float feetX() {
        return x + width() / 2;
    }

    /** The part Ageha can't walk into: the feet AND the lower part of the body. */
    public Rectangle blockArea() {
        return new Rectangle(x + width() * 0.25f, y, width() * 0.5f, height() * 0.22f);
    }

    /** The area around the body, for talking to them with E. */
    public Rectangle talkArea() {
        return new Rectangle(x + width() * 0.2f, y, width() * 0.6f, height() * 0.9f);
    }

    // ---------- showing and hiding ----------
    /** Puts the middle of the feet at this world spot (does not show a hidden character). */
    public void placeFeetAt(float wx, float wy, String facingDirection) {
        x = wx - width() / 2;
        y = wy;
        facing = facingDirection;
    }

    /** Shows the character at once, with the middle of the feet at this world spot. */
    public void showAt(float wx, float wy, String facingDirection) {
        placeFeetAt(wx, wy, facingDirection);
        visible = true;
        alpha = 1;
        fadeTo = 1;
    }

    public void hide() {
        visible = false;
    }

    public boolean isVisible() {
        return visible;
    }

    /** The character slowly appears (from invisible). */
    public void fadeIn() {
        alpha = 0;
        fadeTo = 1;
    }

    /** The character slowly disappears (call hide() when isFadedOut()). */
    public void fadeOut() {
        fadeTo = 0;
    }

    /** True once a character that is fading out can't be seen any more. */
    public boolean isFadedOut() {
        return alpha <= 0;
    }

    /** True when a shadow should be drawn under them (visible, not in the middle of a fade). */
    public boolean showsShadow() {
        return visible && alpha > 0.5f;
    }

    // ---------- walking ----------
    /**
     * Moves the character a bit toward this world spot (middle of the feet), speed in world units
     * per second, with a soft start and stop. Call it every frame; returns true once it is there.
     */
    public boolean moveToward(float wx, float wy, float speed, float delta) {
        float tx = wx - width() / 2, ty = wy;
        float dx = tx - x, dy = ty - y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 1.5f) {
            stopAt(tx, ty);
            return true;
        }
        // glide: speed up softly at the start and slow down softly near the spot
        float wanted = speed * Math.min(1, distance / (speed * 0.5f));
        float targetVx = dx / distance * wanted, targetVy = dy / distance * wanted;
        float smooth = Math.min(1, delta * 4);
        vx += (targetVx - vx) * smooth;
        vy += (targetVy - vy) * smooth;
        float step = (float) Math.sqrt(vx * vx + vy * vy) * delta;
        if (step >= distance) {
            stopAt(tx, ty);
            return true;
        }
        x += vx * delta;
        y += vy * delta;
        moving = true;
        walkDistance += step;
        // look where they are going
        if (Math.abs(vx) > Math.abs(vy)) {
            facing = vx > 0 ? "right" : "left";
        } else {
            facing = vy > 0 ? "up" : "down";
        }
        return false;
    }

    /** Arrived: standing still at (tx, ty), bottom-left of the sprite. */
    private void stopAt(float tx, float ty) {
        x = tx;
        y = ty;
        vx = 0;
        vy = 0;
        moving = false;
        walkDistance = 0;
    }

    /** This character and Ageha turn to look at each other (for when he talks to them). */
    public void faceEachOther(AgehaWalker ageha) {
        float dx = ageha.feetX() - feetX();
        float dy = ageha.y - y;
        if (Math.abs(dx) > Math.abs(dy)) {
            facing = dx < 0 ? "left" : "right";
            ageha.facing = dx < 0 ? "right" : "left";
        } else {
            facing = dy > 0 ? "up" : "down";
            ageha.facing = dy > 0 ? "down" : "up";
        }
    }

    // ---------- light and drawing ----------
    /** Starts the character with the right colour of the room's light at once (no fade-in). */
    public void startLight(RoomLight light) {
        tint = light.newTint();
        light.lightAt(feetX(), y + 4, tint);
    }

    /** The colour of the character in the room's light (for the shadow under them). */
    public Color tint() {
        return tint;
    }

    /**
     * Fades, follows the light and draws the character (only when visible).
     * Call between GameApp.startSpriteRendering() and endSpriteRendering(). light may be null.
     */
    public void draw(RoomLight light) {
        if (!visible) {
            return;
        }
        float dt = Gdx.graphics.getDeltaTime();
        if (light != null) {
            light.update(tint, feetX(), y + 4, dt);
        }
        if (alpha < fadeTo) {
            alpha = Math.min(fadeTo, alpha + dt * FADE_SPEED);
        } else if (alpha > fadeTo) {
            alpha = Math.max(fadeTo, alpha - dt * FADE_SPEED);
        }
        GameApp.getSpriteBatch().setColor(tint.r, tint.g, tint.b, tint.a * alpha);
        // standing, or walking like Ageha: step frames and a tiny bob on each step
        float step = WalkAnimation.stepLength(agehaHeight);
        String texture = WalkAnimation.frameName(spritePrefix, facing, WalkAnimation.frame(moving, walkDistance, step));
        GameApp.drawTexture(texture, x, y + WalkAnimation.bob(moving, walkDistance, step), width(), height());
        GameApp.getSpriteBatch().setColor(Color.WHITE);
    }
}
