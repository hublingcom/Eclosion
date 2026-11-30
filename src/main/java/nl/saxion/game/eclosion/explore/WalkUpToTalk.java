package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;

import java.util.List;

/**
 * Before talking, Ageha walks up to the character (to the side he is on, around furniture on the way).
 * When he gets there they turn to each other and the conversation starts. If someone else already
 * stands at that side, he walks to the front of the character instead.
 * A click or the arrow keys on the way cancel it (call cancel()).
 *
 * <pre>{@code
 * WalkUpToTalk walkUp = new WalkUpToTalk();
 *
 * // E at Bluma (e.g. an Interactions.addSpecial action):
 * walkUp.start(bluma, () -> dialogue.start(...), ageha, clicks, allNpcs);
 *
 * // render():
 * ageha.update(delta, map, clicks);
 * if (ageha.usedKeyboard()) walkUp.cancel();
 * walkUp.update(ageha, clicks);                      // arrived: they face each other, the talk starts
 * }</pre>
 */
public class WalkUpToTalk {
    private static final float GAP = 6;

    private Npc talkTo = null;                               // who Ageha is walking up to
    private Runnable startTalk = null;                       // the conversation to start when he gets there

    /**
     * Ageha starts walking up to npc; conversation runs when he is there.
     * others = all characters in the place (so he doesn't stand on top of one of them).
     */
    public void start(Npc npc, Runnable conversation, AgehaWalker ageha, ClickToWalk clicks, List<Npc> others) {
        Rectangle block = npc.blockArea();
        float npcCenterX = block.x + block.width / 2;
        float dx = ageha.feetX() - npcCenterX;
        float dy = ageha.feetY() - (block.y + block.height / 2);
        float apart = npc.width() * 0.36f + ageha.width() * 0.36f;   // far enough that the two sprites don't overlap
        float sideX = dx < 0 ? npcCenterX - apart : npcCenterX + apart;
        float targetX, targetY;
        if (Math.abs(dx) > Math.abs(dy) && !spotTaken(sideX, npc.y, npc, ageha, others)) {
            targetX = sideX;                                     // stand beside them
            targetY = npc.y + CollisionMap.FEET_MIDDLE;
        } else {
            // stand in front of them (below), or behind them (above) when he comes from behind
            boolean front = dy < 0 || Math.abs(dx) > Math.abs(dy);
            targetX = npcCenterX;
            targetY = front ? block.y - GAP - CollisionMap.FEET_MIDDLE : block.y + block.height + GAP + CollisionMap.FEET_MIDDLE;
        }
        clicks.headTo(targetX, targetY, ageha.feetX(), ageha.feetY());   // walks around furniture on the way
        talkTo = npc;
        startTalk = conversation;
    }

    /** True while Ageha is on his way to someone. */
    public boolean isWalkingUp() {
        return startTalk != null;
    }

    /** The player wants to go somewhere else. */
    public void cancel() {
        talkTo = null;
        startTalk = null;
    }

    /**
     * Call every frame after Ageha moved: once the walk is over (arrived, or something was in the way)
     * they look at each other and the conversation starts. Returns true in that frame.
     */
    public boolean update(AgehaWalker ageha, ClickToWalk clicks) {
        if (startTalk == null || clicks.isWalking()) {
            return false;
        }
        talkTo.faceEachOther(ageha);
        Runnable talk = startTalk;
        talkTo = null;
        startTalk = null;
        clicks.cancel();
        ageha.stop();
        talk.run();
        return true;
    }

    /** True when another visible character stands about here (middle of the feet), so Ageha would overlap them. */
    private boolean spotTaken(float feetX, float feetY, Npc except, AgehaWalker ageha, List<Npc> others) {
        for (Npc other : others) {
            if (other == except || !other.isVisible()) {
                continue;
            }
            float minApart = other.width() * 0.36f + ageha.width() * 0.36f;
            if (Math.abs(feetX - other.feetX()) < minApart && Math.abs(feetY - other.y) < 30) {
                return true;
            }
        }
        return false;
    }
}
