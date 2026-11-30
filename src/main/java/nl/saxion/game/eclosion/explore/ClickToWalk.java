package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Click somewhere and Ageha walks there, around furniture and walls.
 *
 * A click is first pulled onto the floor (a click on a wall = the floor below it), then moved to the
 * nearest spot where the feet fit. {@link WalkGrid} (A*) plans the way; this class walks it point by
 * point, slows down near the end and gives up when it is stuck against something.
 * All points are "the middle of the feet" in world units.
 *
 * It does not move anybody itself: {@link AgehaWalker#update(float, CollisionMap, ClickToWalk)} asks it
 * every frame which way to go. Make it AFTER the CollisionMap is filled in (the grid is made once).
 *
 * <pre>{@code
 * // show(), after filling in the map:
 * ClickToWalk clicks = new ClickToWalk(map, ageha.width(), picture);
 *
 * // render():
 * if (GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
 *     clicks.walkToClick(getMouseX(), getMouseY(), ageha.feetX(), ageha.feetY());
 * }
 * ageha.update(delta, map, clicks);
 *
 * // something that blocks the way came or went (map.solids changed):
 * clicks.rebuild();
 * }</pre>
 */
public class ClickToWalk {
    private static final float ARRIVE_DISTANCE = 40;         // starts slowing down this close to the spot
    private static final float STUCK_SPEED = 8f;             // getting closer slower than this ...
    private static final float STUCK_TIME = 0.35f;           // ... for this long = stuck, stop
    private static final float WAYPOINT_REACHED = 4;         // this close to a way point: go on to the next

    private final CollisionMap map;
    private final float bodyW;
    private final float areaW, areaBottom, areaH;
    private WalkGrid grid;

    private boolean hasTarget = false;
    private float targetX, targetY;                          // where the middle of the feet should go
    private float lastDistance = Float.MAX_VALUE;            // to notice when the walk is stuck
    private float stuckTime = 0;
    /** Way points still to walk to after the current target. */
    private final List<float[]> path = new ArrayList<>();

    // the answer of steer() for this frame
    private float dirX, dirY, speedFactor;
    private boolean stoppedShort;

    /**
     * bodyW = width of the walking sprite; the grid covers the area areaW wide, from areaBottom
     * up to areaBottom + areaH (world units).
     */
    public ClickToWalk(CollisionMap map, float bodyW, float areaW, float areaBottom, float areaH) {
        this.map = map;
        this.bodyW = bodyW;
        this.areaW = areaW;
        this.areaBottom = areaBottom;
        this.areaH = areaH;
        rebuild();
    }

    /** The grid covers the whole room picture. */
    public ClickToWalk(CollisionMap map, float bodyW, RoomPicture picture) {
        this(map, bodyW, RoomPicture.WORLD_W, picture.roomY, picture.height());
    }

    /** Something that blocks the way came or went: make the walk grid again. */
    public void rebuild() {
        grid = new WalkGrid((mx, my) -> map.canStandAt(mx - bodyW / 2, my - CollisionMap.FEET_MIDDLE, bodyW),
                areaW, areaBottom, areaH);
    }

    /**
     * A left click at (mouseX, mouseY): walk there, starting from the middle of the feet (fromX, fromY).
     * Returns false when there is nowhere near to stand (the click is ignored).
     */
    public boolean walkToClick(float mouseX, float mouseY, float fromX, float fromY) {
        float cx = mouseX, cy = mouseY;
        Rectangle floor = map.floor;
        if (!map.onFloor(cx, cy) && !map.onSteps(cx, cy)) {
            // clicked outside the room (black area, a wall): first pull it onto the floor
            // (things on the wall are reached from the floor below them)
            cx = clamp(cx, floor.x + bodyW * 0.25f, floor.x + floor.width - bodyW * 0.25f);
            cy = clamp(cy, floor.y + 1, floor.y + floor.height - 15);
        }
        // then the nearest spot where his feet really fit (not inside furniture, not half on a wall)
        float[] spot = grid.nearestFreeSpot(cx, cy);
        if (spot == null) {
            return false;
        }
        headTo(spot[0], spot[1], fromX, fromY);
        return true;
    }

    /**
     * Plans a way around furniture and walls from (fromX, fromY) to (tx, ty) and starts walking it.
     * If the spot can't be reached, the walk ends at the closest spot that can be reached.
     */
    public void headTo(float tx, float ty, float fromX, float fromY) {
        path.clear();
        hasTarget = false;
        float[] spot = grid.nearestFreeSpot(tx, ty);
        if (spot == null) {
            return;
        }
        path.addAll(grid.findPath(fromX, fromY, spot[0], spot[1]));
        nextWaypoint();
    }

    /** True while there is somewhere to walk to. */
    public boolean isWalking() {
        return hasTarget;
    }

    /** Stop the click walk (the keyboard took over, a door was used, ...). */
    public void cancel() {
        hasTarget = false;
        path.clear();
    }

    /**
     * Every frame while walking: which way to go from the middle of the feet (feetX, feetY).
     * True = walk in the direction dirX(), dirY() at speedFactor() (0..1).
     * False = the walk is over (arrived, or stuck: then stoppedShort() is true and the walker
     * should stop at once).
     */
    public boolean steer(float feetX, float feetY, float delta) {
        stoppedShort = false;
        if (!hasTarget) {
            return false;
        }
        float tx = targetX - feetX;
        float ty = targetY - feetY;
        float distance = (float) Math.sqrt(tx * tx + ty * ty);
        if (!path.isEmpty() && distance < WAYPOINT_REACHED) {
            nextWaypoint();                     // a corner of the way: on to the next point
            tx = targetX - feetX;
            ty = targetY - feetY;
            distance = (float) Math.sqrt(tx * tx + ty * ty);
        }
        // not getting closer for a moment (walking against something): give up and stand still
        if (lastDistance - distance < STUCK_SPEED * delta) {
            stuckTime += delta;
        } else {
            stuckTime = 0;
        }
        lastDistance = distance;
        if ((distance < 2f && path.isEmpty()) || stuckTime > STUCK_TIME) {
            hasTarget = false;          // arrived (or can't get any closer)
            path.clear();
            stoppedShort = distance >= 2f;
            return false;
        }
        dirX = tx / distance;
        dirY = ty / distance;
        speedFactor = path.isEmpty() ? Math.min(1f, distance / ARRIVE_DISTANCE) : 1f;   // slow down near the end
        return true;
    }

    public float dirX() {
        return dirX;
    }

    public float dirY() {
        return dirY;
    }

    /** 1 = full speed, less = slowing down near the end. */
    public float speedFactor() {
        return speedFactor;
    }

    /** True when the last steer() ended the walk before arriving (stuck). */
    public boolean stoppedShort() {
        return stoppedShort;
    }

    /** The spot closest to (x, y) (middle of the feet) where the feet fit, or null. */
    public float[] nearestFreeSpot(float x, float y) {
        return grid.nearestFreeSpot(x, y);
    }

    /** Walks on to the next point of the way (or stops when there is none left). */
    private void nextWaypoint() {
        if (path.isEmpty()) {
            hasTarget = false;
            return;
        }
        float[] p = path.remove(0);
        targetX = p[0];
        targetY = p[1];
        hasTarget = true;
        lastDistance = Float.MAX_VALUE;
        stuckTime = 0;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
