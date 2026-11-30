package nl.saxion.game.eclosion.explore;

/**
 * Day or night, for the whole house.
 *
 * After a minigame that was really played (a round won or lost, not just opened and left with Esc)
 * it is night: every place is dark except around its lamps, and Ageha has to go to his bed and
 * sleep (E at the bed) before the next day starts.
 * A new game always starts during the day (Main.addStoryScreens calls startDay()).
 *
 * <pre>{@code
 * if (TimeOfDay.isNight()) { ... }                   // e.g. a character is gone at night
 * TimeOfDay.minigamePlayed();                        // in a minigame: a round is over (night comes in the hall)
 * TimeOfDay.startDay();                              // after sleeping
 * }</pre>
 */
public final class TimeOfDay {
    private static boolean night = false;
    private static boolean minigamePlayed = false;   // a minigame round ended since the last check
    private static boolean flowerNight = false;      // tonight comes after the flower minigame (its dream plays)

    private TimeOfDay() {
    }

    /** The flower minigame calls this when a round is over: tonight Ageha dreams (BedCutscene.FLOWER_DREAM_NIGHT). */
    public static void flowerGamePlayed() {
        minigamePlayed();
        flowerNight = true;
    }

    /** True when tonight comes after the flower minigame (until the morning). */
    public static boolean isFlowerNight() {
        return flowerNight;
    }

    public static boolean isNight() {
        return night;
    }

    public static void startNight() {
        night = true;
    }

    public static void startDay() {
        night = false;
        minigamePlayed = false;
        flowerNight = false;
    }

    /** A minigame calls this when a round is over (won or lost): back in the hall it becomes night. */
    public static void minigamePlayed() {
        minigamePlayed = true;
    }

    /** True (once) when a minigame was played since the last call; the hall then starts the night. */
    public static boolean takeMinigamePlayed() {
        boolean played = minigamePlayed;
        minigamePlayed = false;
        return played;
    }
}
