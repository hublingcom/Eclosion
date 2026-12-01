package nl.saxion.game.eclosion.explore;

import nl.saxion.gameapp.GameApp;

/**
 * The walk animation of the chibi characters (Ageha, Bluma, Niri, ...).
 *
 * Sprite files: {@code textures/sprites/<prefix>_<down/up/left/right>_<1-3>.png}
 * (1 and 3 = a step, 2 = standing). The frame changes with the DISTANCE walked, not the time,
 * so the feet don't slide when a character speeds up or slows down. Every step has a tiny bob.
 *
 * <pre>{@code
 * // show():
 * WalkAnimation.loadFrames("bluma_walk");
 *
 * // render(), inside startSpriteRendering() ... endSpriteRendering():
 * float step = WalkAnimation.stepLength(98);                  // 98 = Ageha's height in this place
 * String frame = WalkAnimation.frameName("bluma_walk", facing, WalkAnimation.frame(moving, walked, step));
 * GameApp.drawTexture(frame, x, y + WalkAnimation.bob(moving, walked, step), w, h);
 *
 * // hide():
 * WalkAnimation.disposeFrames("bluma_walk");
 * }</pre>
 */
public final class WalkAnimation {
    public static final String[] DIRECTIONS = {"down", "up", "left", "right"};
    /** step, stand, step, stand */
    public static final int[] WALK_CYCLE = {1, 2, 3, 2};
    /** Ageha's height the step length is made for. */
    public static final float NORMAL_HEIGHT = 110;
    /** Distance walked per animation frame (at NORMAL_HEIGHT). */
    public static final float STEP_LENGTH = 24;
    /** Tiny up/down movement while walking. */
    public static final float BOB = 1.5f;

    private WalkAnimation() {
    }

    /** Distance per animation frame when Ageha is agehaHeight tall (smaller = shorter steps). */
    public static float stepLength(float agehaHeight) {
        return STEP_LENGTH * (agehaHeight / NORMAL_HEIGHT);
    }

    /** e.g. frameName("ageha_walk", "left", 2) = "ageha_walk_left_2". */
    public static String frameName(String prefix, String direction, int number) {
        return prefix + "_" + direction + "_" + number;
    }

    /** Loads the 12 walk frames of a character (textures/sprites/prefix_...). */
    public static void loadFrames(String prefix) {
        for (String d : DIRECTIONS) {
            for (int n = 1; n <= 3; n++) {
                String name = frameName(prefix, d, n);
                GameApp.addTexture(name, "textures/sprites/" + name + ".png");
            }
        }
    }

    public static void disposeFrames(String prefix) {
        for (String d : DIRECTIONS) {
            for (int n = 1; n <= 3; n++) {
                GameApp.disposeTexture(frameName(prefix, d, n));
            }
        }
    }

    /** How many animation frames fit in the distance walked. */
    public static int stepIndex(float distance, float stepLength) {
        return (int) (distance / stepLength);
    }

    /** Which walk frame to draw (1 and 3 = a step, 2 = standing), from the distance walked. */
    public static int frame(boolean moving, float distance, float stepLength) {
        if (!moving) {
            return 2;
        }
        return WALK_CYCLE[stepIndex(distance, stepLength) % WALK_CYCLE.length];
    }

    /** How far up the sprite goes right now (a little up on each step). */
    public static float bob(boolean moving, float distance, float stepLength) {
        if (!moving) {
            return 0;
        }
        float steps = distance / stepLength;
        return (float) Math.abs(Math.sin(steps * Math.PI / 2)) * BOB;
    }
}
