package nl.saxion.game.eclosion.minigames;

/**
 * One knife in the flower minigame. Touching it costs health.
 * Two kinds:
 *   - clean  : flies fast in a straight line: down from the top (alone or in a sweep) or in from a top corner
 *   - bloody : one of the knives of a spiral that slowly spreads out from a point in the sky
 * x, y = the middle of the knife (LibGDX: y goes UP).
 */
public class Knife {
    boolean bloody;

    float x;
    float y;
    float rotation;    // degrees the picture is turned (the picture itself points up-right, 45 degrees)

    // clean knife: moves in a straight line (straight down, or diagonal from a corner)
    float vx;          // pixels per second (right = +)
    float vy;          // pixels per second (up = +, so falling is -)

    // bloody knife: spiral around (centerX, centerY)
    float centerX;
    float centerY;
    float angle;       // degrees around the centre
    float distance;    // distance from the centre (grows: the spiral opens up)

    float delay;       // seconds before it comes out (knives of a sweep or spiral come one by one)

    boolean hit = false;
    boolean gone = false;
}
