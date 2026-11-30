package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * Open ways out (the end of a hallway): walking into one goes to another place, no E needed.
 * A way to a place that is not made yet only has a text: Ageha steps back and the text is shown.
 *
 * <pre>{@code
 * ExitZones exits = new ExitZones();
 * exits.add(picture.imageRect(1450, 523, 20, 93), "MainHallScreen");
 * exits.addNotMadeYet(picture.imageRect(779, 0, 111, 130), "(This part is not ready yet.)");
 *
 * // render():
 * float oldX = ageha.x, oldY = ageha.y;
 * ageha.update(delta, map);
 * ExitZones.Exit exit = exits.check(ageha.feetBox());
 * if (exit != null && exit.leadsSomewhere()) {
 *     travel.goTo(exit.targetScreen());
 * } else if (exit != null) {
 *     ageha.bounceBack(oldX, oldY, map);
 *     dialogue.start(DialogueLine.narration(exit.notYet()));
 * }
 * }</pre>
 */
public class ExitZones {
    /** zone in world units; targetScreen = where it leads, or null with a notYet text. */
    public record Exit(Rectangle zone, String targetScreen, String notYet) {
        public boolean leadsSomewhere() {
            return targetScreen != null;
        }
    }

    private final List<Exit> exits = new ArrayList<>();

    /** Walking into this area (world units) goes to the other screen. */
    public void add(Rectangle zone, String targetScreen) {
        exits.add(new Exit(zone, targetScreen, null));
    }

    /**
     * A way out to a place that is not made yet (PLACEHOLDER): walking into it shows this line.
     * Later: replace it with add(zone, "TheNewScreen").
     */
    public void addNotMadeYet(Rectangle zone, String notYet) {
        exits.add(new Exit(zone, null, notYet));
    }

    /** The first exit these feet stand in, or null. */
    public Exit check(Rectangle feet) {
        for (Exit exit : exits) {
            if (feet.overlaps(exit.zone())) {
                return exit;
            }
        }
        return null;
    }
}
