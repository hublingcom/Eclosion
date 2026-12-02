package nl.saxion.game.eclosion.minigames;

/**
 * One falling Queen of the Night flower (red, or now and then a purple one that takes a flower away).
 * x, y = center of the flower (LibGDX: y goes UP, so falling = y decreases).
 */
public class Flower {
    float x;
    float y;
    float startX;      // x where it spawned (used for the side-to-side sway)
    float speed;       // pixels per second downward
    float swayTime;    // own timer so every flower sways differently
    float swayAmount;  // how far it swings left/right
    float radius;
    float rotation;    // petals slowly turn while falling
    boolean purple;    // a purple flower: catching it takes a flower away
    boolean caught = false;
    boolean missed = false;
}