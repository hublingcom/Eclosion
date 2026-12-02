package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a character's feet may go: the floor, more floor (hallways), stairs, and the things that
 * block the way (furniture footprints, walls, characters). All rectangles are WORLD units.
 *
 * Only the feet collide (a small box at the bottom of the sprite), so the head can overlap the wall
 * behind - that looks right in a top-down game.
 *
 * <pre>{@code
 * CollisionMap map = new CollisionMap(picture.imageRect(396, 298, 892, 405));   // the floor
 * map.extraFloor.add(picture.imageRect(1340, 523, 130, 93));                   // a hallway
 * map.stepFloor.add(picture.imageRect(1212, 341, 324, 52));                    // stairs
 * map.solids.add(picture.imageRect(600, 520, 120, 40));                        // a table
 *
 * if (map.canStandAt(spriteX, spriteY, spriteWidth)) { ... }
 * }</pre>
 */
public class CollisionMap {
    /** Height of the feet box (world units). */
    public static final float FEET_HEIGHT = 14;
    /** The middle of the feet is this far above the bottom of the sprite. */
    public static final float FEET_MIDDLE = 7;

    /** The main floor. */
    public Rectangle floor;
    /** More walkable floor (e.g. a hallway leading in). */
    public final List<Rectangle> extraFloor = new ArrayList<>();
    /**
     * Narrow places like stairs: here only the MIDDLE of the feet has to be inside, so a character
     * can walk on the whole width of the steps (the feet box is almost as wide as the stairs).
     */
    public final List<Rectangle> stepFloor = new ArrayList<>();
    /** Furniture footprints, walls, characters standing still. */
    public final List<Rectangle> solids = new ArrayList<>();

    public CollisionMap() {
    }

    /** The floor and the things on it you can't walk through (from Giang's branch, for the minigames). */
    public CollisionMap(Rectangle floor, Rectangle[] obstacles) {
        this.floor = floor;
        if (obstacles != null) {
            for (Rectangle obstacle : obstacles) {
                if (obstacle != null) {
                    solids.add(obstacle);
                }
            }
        }
    }

    public CollisionMap(Rectangle floor) {
        this.floor = floor;
    }

    /** The feet of a sprite whose bottom-left is (px, py) and that is bodyW wide. */
    public static Rectangle feetBox(float px, float py, float bodyW) {
        return new Rectangle(px + bodyW * 0.25f, py, bodyW * 0.5f, FEET_HEIGHT);
    }

    /** Can a sprite (bottom-left at px, py, bodyW wide) stand here? */
    public boolean canStandAt(float px, float py, float bodyW) {
        // on stairs: the middle of the feet on the steps is enough
        float middleX = px + bodyW / 2, middleY = py + FEET_MIDDLE;
        for (Rectangle step : stepFloor) {
            if (step.contains(middleX, middleY)) return true;
        }
        Rectangle f = feetBox(px, py, bodyW);
        // every corner of the feet must be on some floor (so the feet can cross from a hallway into the room)
        if (!onFloor(f.x, f.y) || !onFloor(f.x + f.width, f.y)
                || !onFloor(f.x, f.y + f.height) || !onFloor(f.x + f.width, f.y + f.height)) {
            return false;
        }
        for (Rectangle r : solids) {
            if (f.overlaps(r)) return false;
        }
        return true;
    }

    /** True when this point is on the stairs (stepFloor). */
    public boolean onSteps(float px, float py) {
        for (Rectangle step : stepFloor) {
            if (step.contains(px, py)) return true;
        }
        return false;
    }

    /** True when this point is on the floor or the extra floor. */
    public boolean onFloor(float px, float py) {
        if (floor != null && floor.contains(px, py)) return true;
        for (Rectangle extra : extraFloor) {
            if (extra.contains(px, py)) return true;
        }
        return false;
    }
}
