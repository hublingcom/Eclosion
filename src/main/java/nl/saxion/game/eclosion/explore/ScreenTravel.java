package nl.saxion.game.eclosion.explore;

import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.ScreenFader;
import nl.saxion.gameapp.GameApp;

/**
 * Going from one place to another: the screen fades to black, the next screen is switched to and
 * fades in. Through a door: the door opens here and closes behind Ageha in the next place.
 * Otherwise (a hallway, a minigame) the transition sound plays.
 * It also remembers where Ageha came from ({@link #arrivedFrom()}), so the next place can put him at
 * the right door.
 *
 * <pre>{@code
 * ScreenTravel travel = new ScreenTravel();
 *
 * // show():
 * Sfx.load();
 * travel.arrive();                                   // fades in (+ the door closing, if he came through one)
 * if ("CorridorScreen".equals(ScreenTravel.arrivedFrom())) { ... }
 *
 * // somewhere (a door, an exit, a menu):
 * travel.goThroughDoor("CorridorScreen");            // or travel.goTo("MainHallScreen")
 *
 * // render():
 * travel.update(delta);                              // first
 * if (travel.busy()) { ...no walking... }
 * ...draw everything...
 * travel.render(getWorldWidth(), getWorldHeight());  // last, on top
 * travel.switchWhenBlack("LibraryScreen");           // the very end: this screen's name
 * }</pre>
 */
public class ScreenTravel {
    /** Name of the screen Ageha just came from (set when he goes through a door or a hallway). */
    private static String arrivedFrom = null;
    /** True while Ageha goes through a door (the next place then plays the door closing). */
    private static boolean throughDoor = false;

    private final ScreenFader fader = new ScreenFader();
    private String nextScreen = null;                        // where to go once the screen is black

    /** Where Ageha came from (the screen name), or null at the start of a game. */
    public static String arrivedFrom() {
        return arrivedFrom;
    }

    /** For screens that are not rooms (minigames, the title screen): say where Ageha comes back from. */
    public static void comeBackFrom(String screenName) {
        arrivedFrom = screenName;
    }

    /** Call in show(): the door closes behind him (if he came through one) and the screen fades in. */
    public void arrive() {
        if (throughDoor) {
            Sfx.play(Sfx.DOOR_CLOSE);        // came in through a door: it closes behind him
            throughDoor = false;
        }
        nextScreen = null;
        fader.fadeIn();
    }

    /** Opens a door and goes through it (door sound now, closing sound in the next place). */
    public void goThroughDoor(String screenName) {
        throughDoor = true;
        goTo(screenName);
    }

    /** Fades to black and switches to that screen (with a door or transition sound). */
    public void goTo(String screenName) {
        nextScreen = screenName;
        fader.fadeOut();
        if (throughDoor) {
            Sfx.play(Sfx.DOOR_OPEN);
        } else {
            Sfx.play(Sfx.TRANSITION);       // a hallway, a minigame, ...
        }
    }

    /** True while the screen fades (in or out): no walking or looking then. */
    public boolean busy() {
        return fader.busy();
    }

    /** True once goTo() was called (on the way out). */
    public boolean isLeaving() {
        return nextScreen != null;
    }

    public void update(float delta) {
        fader.update(delta);
    }

    /** Draw last, on top of everything. */
    public void render(float worldW, float worldH) {
        fader.render(worldW, worldH);
    }

    /**
     * Call at the very end of render(), after everything is drawn: once the screen is black,
     * switches to the next screen. thisScreen = the name of this screen (becomes arrivedFrom).
     */
    public void switchWhenBlack(String thisScreen) {
        if (nextScreen != null && fader.isDoneFadingOut()) {
            String target = nextScreen;
            nextScreen = null;
            arrivedFrom = thisScreen;
            GameApp.switchScreen(target);
        }
    }
}
