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
    private static int day = 1;                      // which day it is (the journal shows it)

    private TimeOfDay() {
    }

    /** A new game: day 1, daytime (Main.addStoryScreens calls this). */
    public static void newGame() {
        startDay();
        day = 1;
    }

    /** Which day it is: 1 at the start, one more after each night. */
    public static int day() {
        return day;
    }

    /** Loading a save: the day and the night as they were. */
    public static void restore(int savedDay, boolean savedNight, boolean savedFlowerNight) {
        day = savedDay;
        night = savedNight;
        flowerNight = savedFlowerNight;
        minigamePlayed = false;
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

    /** The morning after a night (and the start of a new game): one day further. */
    public static void startDay() {
        day++;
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
