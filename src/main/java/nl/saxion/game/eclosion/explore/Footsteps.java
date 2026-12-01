package nl.saxion.game.eclosion.explore;

import nl.saxion.game.eclosion.audio.Sfx;

/**
 * Footstep sounds: one each time a foot comes down (the two "step" frames of the walk,
 * see {@link WalkAnimation}). On the carpet {@code Sfx.step()}, on stairs {@code Sfx.stairStep()}.
 *
 * <pre>{@code
 * Footsteps footsteps = new Footsteps();
 *
 * // render(), after moving the character (Sfx.load() must have been called in show()):
 * footsteps.update(walking, walkedSoFar, WalkAnimation.stepLength(98), map.onSteps(feetX, feetY));
 * }</pre>
 */
public class Footsteps {
    private int lastStepIndex = -1;

    /**
     * walking = the character moves right now, distance = distance walked since it started moving,
     * onStairs = the feet are on wooden stairs.
     */
    public void update(boolean walking, float distance, float stepLength, boolean onStairs) {
        if (!walking) {
            lastStepIndex = -1;             // next time he starts with a step
            return;
        }
        int stepIndex = WalkAnimation.stepIndex(distance, stepLength);
        if (stepIndex != lastStepIndex) {
            lastStepIndex = stepIndex;
            if (WalkAnimation.WALK_CYCLE[stepIndex % WalkAnimation.WALK_CYCLE.length] != 2) {
                if (onStairs) {
                    Sfx.stairStep();        // wooden stairs
                } else {
                    Sfx.step();             // carpet
                }
            }
        }
    }
}
