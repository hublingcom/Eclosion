package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.gameapp.GameApp;

/**
 * Ageha, the player: where he stands, which way he looks, walking with WASD / the arrow keys,
 * his walk animation and his footsteps.
 *
 * Walking feels soft: he speeds up and slows down smoothly, slides along furniture instead of getting
 * stuck, and slips around corners that are just a little off (narrow stairs, a doorway).
 * Clicking to walk is optional: pass a {@link ClickToWalk} to update().
 * (x, y) is the bottom-left of his sprite in world units.
 *
 * <pre>{@code
 * AgehaWalker ageha = new AgehaWalker(98);          // 98 = his height on screen in this place
 *
 * // show():
 * ageha.loadSprites();
 * ageha.placeFeetAt(640, 300, "down");
 *
 * // render():
 * ageha.update(delta, map);                        // keyboard only  (or: update(delta, map, clicks))
 * GameApp.startSpriteRendering();
 * ageha.draw(null);                                // null = no room light (or pass your RoomLight)
 * GameApp.endSpriteRendering();
 *
 * // hide():
 * ageha.disposeSprites();
 * }</pre>
 */
public class AgehaWalker {
    public static final String SPRITES = "ageha_walk";
    private static final float FRAME_RATIO = 243f / 330f;   // width / height of his frames
    private static final float SPEED = 240;                 // world units per second (at WalkAnimation.NORMAL_HEIGHT)
    private static final float ACCELERATION = 10;           // how fast he gets up to speed (higher = snappier)
    private static final float DECELERATION = 13;           // how fast he stops
    private static final float CORNER_HELP = 16f;           // keyboard: slip around edges up to this far off

    /** Bottom-left corner of the sprite (world). */
    public float x, y;
    /** "down", "up", "left" or "right". */
    public String facing = "down";
    /** Height on screen (world units). */
    public float height;
    /** His colour in the room's light (see RoomLight); white = no light. */
    public Color tint = new Color(Color.WHITE);

    private float vx = 0, vy = 0;                           // current speed
    private boolean walking = false;
    private float walkDistance = 0;                         // distance walked since he started moving
    private boolean usedKeyboard = false;
    private final Footsteps footsteps = new Footsteps();

    public AgehaWalker(float height) {
        this.height = height;
    }

    public void loadSprites() {
        WalkAnimation.loadFrames(SPRITES);
    }

    public void disposeSprites() {
        WalkAnimation.disposeFrames(SPRITES);
    }

    // ---------- size and position ----------
    public float width() {
        return height * FRAME_RATIO;
    }

    /** Middle of the feet. */
    public float feetX() {
        return x + width() / 2;
    }

    public float feetY() {
        return y + CollisionMap.FEET_MIDDLE;
    }

    /** The feet box (the only part that collides). */
    public Rectangle feetBox() {
        return CollisionMap.feetBox(x, y, width());
    }

    /** Puts him with the middle of his feet at this world spot (bottom of the feet at wy). */
    public void placeFeetAt(float wx, float wy, String facingDirection) {
        x = wx - width() / 2;
        y = wy;
        facing = facingDirection;
    }

    /** Distance per animation frame (a smaller Ageha takes shorter steps). */
    public float stepLength() {
        return WalkAnimation.stepLength(height);
    }

    public boolean isWalking() {
        return walking;
    }

    /** True when the arrow keys / WASD were held in the last update(). */
    public boolean usedKeyboard() {
        return usedKeyboard;
    }

    // ---------- moving ----------
    /** Keyboard walking only. */
    public void update(float delta, CollisionMap map) {
        update(delta, map, null);
    }

    /** Keyboard walking; when no key is held he follows the click walk (clicks may be null). */
    public void update(float delta, CollisionMap map, ClickToWalk clicks) {
        // 1. Which way does the player want to go? (length 0..1)
        float dx = 0, dy = 0;
        if (GameApp.isKeyPressed(Input.Keys.LEFT) || GameApp.isKeyPressed(Input.Keys.A)) dx -= 1;
        if (GameApp.isKeyPressed(Input.Keys.RIGHT) || GameApp.isKeyPressed(Input.Keys.D)) dx += 1;
        if (GameApp.isKeyPressed(Input.Keys.UP) || GameApp.isKeyPressed(Input.Keys.W)) dy += 1;
        if (GameApp.isKeyPressed(Input.Keys.DOWN) || GameApp.isKeyPressed(Input.Keys.S)) dy -= 1;
        float wanted = 1f;                  // 1 = full speed, less = slowing down

        usedKeyboard = dx != 0 || dy != 0;
        if (usedKeyboard) {
            if (clicks != null) {
                clicks.cancel();            // the keyboard takes over from a click
            }
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            dx /= length;                   // diagonal is not faster than straight
            dy /= length;
        } else if (clicks != null && clicks.isWalking()) {
            if (clicks.steer(feetX(), feetY(), delta)) {
                dx = clicks.dirX();
                dy = clicks.dirY();
                wanted = clicks.speedFactor();
            } else if (clicks.stoppedShort()) {
                vx = 0;                     // stuck against something: stand still at once
                vy = 0;
            }
        }
        boolean clickWalking = clicks != null && clicks.isWalking();

        // 2. Speed up / slow down smoothly instead of starting and stopping instantly
        float speedNow = SPEED * (height / WalkAnimation.NORMAL_HEIGHT) * wanted;   // a smaller Ageha also walks a bit slower
        float targetVx = dx * speedNow, targetVy = dy * speedNow;
        float ease = 1f - (float) Math.exp(-((dx != 0 || dy != 0) ? ACCELERATION : DECELERATION) * delta);
        vx += (targetVx - vx) * ease;
        vy += (targetVy - vy) * ease;
        if (Math.abs(vx) < 1f && dx == 0) vx = 0;
        if (Math.abs(vy) < 1f && dy == 0) vy = 0;

        // 3. Turn to face the way he walks (with a little margin, so he doesn't flicker on diagonals)
        if (dx != 0 || dy != 0) {
            updateFacing(dx, dy);
        }

        // 4. Move, checking furniture for X and Y separately
        float stepX = vx * delta, stepY = vy * delta;
        boolean blockedX = stepX != 0 && !map.canStandAt(x + stepX, y, width());
        boolean blockedY = stepY != 0 && !map.canStandAt(x, y + stepY, width());
        // slide along furniture instead of getting stuck (a click-walk follows a planned way,
        // so it only brushes corners; if it really can't get on, the stuck check stops it)
        if (blockedX) vx = 0; else x += stepX;
        if (blockedY) vy = 0; else y += stepY;
        // walking straight into an edge that is just a little off (the narrow stairs, a doorway):
        // slide him sideways onto the free way
        if (!clickWalking && dx == 0 && dy != 0 && blockedY) {
            cornerHelp(map, 0, dy, delta);
        } else if (!clickWalking && dy == 0 && dx != 0 && blockedX) {
            cornerHelp(map, dx, 0, delta);
        }

        // 5. Legs move with the distance walked, so the feet don't slide when he speeds up or slows down
        float speed = (float) Math.sqrt(vx * vx + vy * vy);
        walking = speed > 25f;
        if (walking) {
            walkDistance += speed * delta;
        } else {
            walkDistance = 0;               // next time he starts with a step
        }
        footsteps.update(walking, walkDistance, stepLength(), walking && map.onSteps(feetX(), feetY()));
    }

    /**
     * He walked into something he has to back off from (a way that is not made yet):
     * he steps back from (oldX, oldY), the spot before this frame's move, and stops.
     */
    public void bounceBack(float oldX, float oldY, CollisionMap map) {
        float backX = oldX + (oldX - x) * 4;
        float backY = oldY + (oldY - y) * 4;
        boolean free = map.canStandAt(backX, backY, width());
        x = free ? backX : oldX;
        y = free ? backY : oldY;
        stop();
    }

    /** Stands still at once. */
    public void stop() {
        vx = 0;
        vy = 0;
        walking = false;
        walkDistance = 0;
    }

    /** For cutscenes that move him themselves: show his walk frames for this distance walked so far. */
    public void showWalking(float distanceSoFar) {
        walking = true;
        walkDistance = distanceSoFar;
    }

    /**
     * He walks (keyboard) straight into something. If the way is free a few units to the side,
     * move him a bit towards that side, so he slips around the corner instead of getting stuck.
     */
    private void cornerHelp(CollisionMap map, float dx, float dy, float delta) {
        float push = SPEED * (height / WalkAnimation.NORMAL_HEIGHT) * 0.6f * delta;
        float aheadX = Math.signum(dx) * 3, aheadY = Math.signum(dy) * 3;
        for (float o = 1; o <= CORNER_HELP; o += 1) {
            for (int side = -1; side <= 1; side += 2) {
                float ox = dy != 0 ? side * o : 0;   // walking up/down: look left/right
                float oy = dx != 0 ? side * o : 0;   // walking left/right: look up/down
                if (map.canStandAt(x + ox, y + oy, width()) && map.canStandAt(x + ox + aheadX, y + oy + aheadY, width())) {
                    float step = Math.min(push, o);
                    x += Math.signum(ox) * step;
                    y += Math.signum(oy) * step;
                    return;
                }
            }
        }
    }

    private void updateFacing(float dx, float dy) {
        boolean horizontal = Math.abs(dx) > Math.abs(dy);
        boolean nearlyDiagonal = Math.abs(Math.abs(dx) - Math.abs(dy)) < 0.25f;
        boolean stillFits = (facing.equals("left") && dx < 0) || (facing.equals("right") && dx > 0)
                || (facing.equals("up") && dy > 0) || (facing.equals("down") && dy < 0);
        if (nearlyDiagonal && stillFits) {
            return;                         // keep the current direction
        }
        if (horizontal) facing = dx < 0 ? "left" : "right";
        else facing = dy > 0 ? "up" : "down";
    }

    // ---------- drawing ----------
    /**
     * Draws him (call between GameApp.startSpriteRendering() and endSpriteRendering()).
     * light = the room's light (his colour follows the light at his feet), or null.
     */
    public void draw(RoomLight light) {
        if (light != null) {
            light.update(tint, feetX(), y + 4, Gdx.graphics.getDeltaTime());
        }
        GameApp.getSpriteBatch().setColor(tint);
        // exact (not rounded) positions: he glides smoothly instead of jumping a pixel at a time
        float step = stepLength();
        GameApp.drawTexture(WalkAnimation.frameName(SPRITES, facing, WalkAnimation.frame(walking, walkDistance, step)),
                x, y + WalkAnimation.bob(walking, walkDistance, step), width(), height);
        GameApp.getSpriteBatch().setColor(Color.WHITE);
    }
}
