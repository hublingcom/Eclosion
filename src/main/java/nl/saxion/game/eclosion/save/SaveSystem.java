package nl.saxion.game.eclosion.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.Main;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.gameapp.GameApp;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Saving and loading the game, like Omori and Saihate Station: the player writes in the journal on
 * Ageha's desk (7 pages = 7 saves), and after every minigame the game saves by itself (the autosave,
 * a page of its own, so it never writes over the player's saves).
 *
 * A save holds: the place Ageha is in and where he stands, the day and whether it is night, the play
 * time, and for every place what happened there (what he looked at, Niri at the door, the safe, ...),
 * plus a small picture of the screen at that moment (see {@link SaveScreenshot}).
 * Each save is a small file in the user's home folder (Windows: C:\Users\name\.prefs\eclosion-save-1,
 * and its picture eclosion-save-1.png), so it is still there after the game is closed.
 *
 * <pre>{@code
 * SaveSystem.save(3, ...)               // page 3 of the journal (ExploreScreen.saveGame does this)
 * SaveSystem.autosave(...)              // after a minigame (the main hall does this)
 * SaveSystem.Info info = SaveSystem.info(3);     // null = empty page
 * String screen = SaveSystem.load(3);   // everything back as it was; then GameApp.switchScreen(screen)
 * }</pre>
 */
public final class SaveSystem {
    /** Pages in the journal the player can write in. */
    public static final int PAGES = 7;
    /** Save number 0 is the autosave; 1 ... PAGES are the journal pages. */
    public static final int AUTOSAVE = 0;
    /** arrivedFrom() of a place right after a save was loaded (Ageha stands where he was, no door, no cutscene). */
    public static final String FROM_SAVE = "SaveFile";

    private static final String FOLDER = ".prefs/";            // where libGDX keeps its small files (in the home folder)
    private static String file = "eclosion-save-";
    private static final int VERSION = 1;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy  HH:mm", Locale.ENGLISH);

    // the places of the game (filled by Main.addStoryScreens), so a save can ask each one what happened there
    private static final Map<String, ExploreScreen> places = new LinkedHashMap<>();
    private static float playSeconds = 0;
    private static int lastPage = 1;                 // the page the player wrote on last (the journal opens there)
    private static boolean autosavePictureWanted = false;

    // "Autosaved" in the corner for a moment
    private static final float NOTE_TIME = 2.6f;
    private static float noteLeft = 0;
    private static final GlyphLayout layout = new GlyphLayout();

    private SaveSystem() {
    }

    /** What the journal shows about a save. */
    public record Info(String place, String roomPicture, FileHandle screenshot, int day, boolean night,
                       float playSeconds, long savedAt) {
        public String dayText() {
            return "Day " + day + (night ? ", night" : "");
        }

        public String playTimeText() {
            int s = (int) playSeconds;
            return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
        }

        public String dateText() {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(savedAt), ZoneId.systemDefault()).format(DATE);
        }
    }

    /** For trying things out: use other save files, so the real saves are not touched (e.g. "eclosion-test-save-"). */
    public static void useFiles(String name) {
        file = name;
    }

    // ---------- a new game ----------

    /** A new game: no places yet, play time 0 (Main.addStoryScreens calls this). */
    public static void newGame() {
        places.clear();
        playSeconds = 0;
        noteLeft = 0;
        autosavePictureWanted = false;
    }

    /** A place of the game; it is saved and loaded with every save. */
    public static void addPlace(String screenName, ExploreScreen place) {
        places.put(screenName, place);
    }

    /** A place of the game by its screen name (e.g. "AgehaRoomScreen"), or null. */
    public static ExploreScreen place(String screenName) {
        return places.get(screenName);
    }

    /** Call every frame while the game is played (not in menus): counts the play time. */
    public static void countPlayTime(float delta) {
        playSeconds += delta;
    }

    /** The page the journal opens on: the one written on last. */
    public static int lastPage() {
        return lastPage;
    }

    // ---------- saving ----------

    /**
     * Saves the game on this page (1 ... PAGES, or AUTOSAVE). here = the place Ageha is in now;
     * place / picture = how the journal shows it; x, y, facing = where Ageha stands.
     * The screenshot taken last (SaveScreenshot.take) is written next to it.
     * Returns false when it could not be written (the journal then says so).
     */
    public static boolean save(int number, String here, String place, String picture, float x, float y, String facing) {
        SaveData data = new SaveData();
        data.put("version", VERSION);
        data.put("screen", here);
        data.put("place", place);
        data.put("picture", picture);
        data.put("x", x);
        data.put("y", y);
        data.put("facing", facing);
        data.put("day", TimeOfDay.day());
        data.put("night", TimeOfDay.isNight());
        data.put("flowerNight", TimeOfDay.isFlowerNight());
        data.put("playSeconds", playSeconds);
        data.putList("items", Items.ownedIds());       // the memory items found so far
        data.put("savedAt", System.currentTimeMillis());
        try {
            for (Map.Entry<String, ExploreScreen> entry : places.entrySet()) {
                entry.getValue().saveTo(data.section(entry.getKey()));
            }
            Preferences prefs = Gdx.app.getPreferences(file + number);
            prefs.clear();                  // the old save on this page is gone
            prefs.put(data.all());
            prefs.flush();
            SaveScreenshot.write(screenshotFile(number));
        } catch (Exception e) {
            Gdx.app.error("SaveSystem", "Could not save on page " + number, e);
            return false;
        }
        if (number != AUTOSAVE) {
            lastPage = number;
        }
        return true;
    }

    /**
     * The automatic save after a minigame, with a small "Autosaved" in the corner. It happens while the
     * screen is still black, so its picture is taken a moment later (see wantsAutosavePicture).
     */
    public static void autosave(String here, String place, String picture, float x, float y, String facing) {
        SaveScreenshot.forget();
        if (save(AUTOSAVE, here, place, picture, x, y, facing)) {
            noteLeft = NOTE_TIME;
            autosavePictureWanted = true;
        }
    }

    /** True when the autosave still needs its picture: take it once the place can be seen. */
    public static boolean wantsAutosavePicture() {
        return autosavePictureWanted;
    }

    /**
     * Call in render() after the place is drawn (no text box yet): the picture of the autosave.
     * part = the room picture in world units (worldW x worldH), so the black around it is left out.
     */
    public static void takeAutosavePicture(Rectangle part, float worldW, float worldH) {
        autosavePictureWanted = false;
        try {
            SaveScreenshot.take(part, worldW, worldH);
            SaveScreenshot.write(screenshotFile(AUTOSAVE));
        } catch (Exception e) {
            Gdx.app.error("SaveSystem", "Could not save the autosave picture", e);
        }
    }

    private static FileHandle screenshotFile(int number) {
        return Gdx.files.external(FOLDER + file + number + ".png");
    }

    // ---------- reading ----------

    /** What is on this page, or null when it is empty (or can't be read). */
    public static Info info(int number) {
        SaveData data = read(number);
        if (data == null) {
            return null;
        }
        FileHandle shot = screenshotFile(number);
        return new Info(data.getString("place", "?"), data.getString("picture", null), shot.exists() ? shot : null,
                data.getInt("day", 1), data.getBoolean("night", false), data.getFloat("playSeconds", 0),
                data.getLong("savedAt", 0));
    }

    /** True when there is at least one save (then Continue can be chosen on the title screen). */
    public static boolean anySave() {
        return newest() >= 0;
    }

    /** The page with the newest save, or -1. */
    public static int newest() {
        int best = -1;
        long bestTime = -1;
        for (int i = 0; i <= PAGES; i++) {
            Info info = info(i);
            if (info != null && info.savedAt() > bestTime) {
                best = i;
                bestTime = info.savedAt();
            }
        }
        return best;
    }

    private static SaveData read(int number) {
        try {
            Map<String, ?> stored = Gdx.app.getPreferences(file + number).get();
            if (!stored.containsKey("screen")) {
                return null;
            }
            SaveData data = new SaveData();
            for (Map.Entry<String, ?> entry : stored.entrySet()) {
                data.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
            return data;
        } catch (Exception e) {
            Gdx.app.error("SaveSystem", "Could not read page " + number, e);
            return null;                    // a broken file counts as an empty page
        }
    }

    // ---------- loading ----------

    /**
     * Puts the game back as it was in this save: fresh places (like New Game), then what happened in
     * each of them, the day, the night and the play time. Returns the screen to switch to.
     */
    public static String load(int number) {
        SaveData data = read(number);
        Main.addStoryScreens();             // everything new first (this also calls newGame())
        if (data == null) {
            return "AgehaRoomScreen";
        }
        playSeconds = data.getFloat("playSeconds", 0);
        TimeOfDay.restore(data.getInt("day", 1), data.getBoolean("night", false), data.getBoolean("flowerNight", false));
        Items.restore(data.getList("items"));
        for (Map.Entry<String, ExploreScreen> entry : places.entrySet()) {
            entry.getValue().loadFrom(data.section(entry.getKey()));
        }
        if (number != AUTOSAVE) {
            lastPage = number;
        }
        String screen = data.getString("screen", "AgehaRoomScreen");
        ExploreScreen here = places.get(screen);
        if (here == null) {
            return "AgehaRoomScreen";
        }
        here.startAt(data.getFloat("x", 0), data.getFloat("y", 0), data.getString("facing", "down"));
        ExploreScreen.comeBackFrom(FROM_SAVE);
        return screen;
    }

    // ---------- "Autosaved" ----------

    /** Draws "Autosaved" in the bottom right corner for a moment after an autosave. Uses the dialogue font. */
    public static void renderNote(float delta, float worldW) {
        if (noteLeft <= 0) {
            return;
        }
        noteLeft -= delta;
        float shown = NOTE_TIME - noteLeft;
        float alpha = Math.max(0, Math.min(1, Math.min(shown / 0.4f, noteLeft / 0.6f)));
        float pulse = 0.6f + 0.4f * (float) Math.sin(shown * 6);

        BitmapFont font = GameApp.getFont(DialogueBox.TEXT_FONT);
        layout.setText(font, "Autosaved");
        float x = worldW - 30 - layout.width, y = 30 + layout.height;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        // a small dark red diamond in front of the word, breathing
        float cx = x - 16, cy = y - layout.height / 2, r = 5;
        GameApp.setColor(new Color(150 / 255f, 60 / 255f, 70 / 255f, alpha * pulse));
        GameApp.getShapeRenderer().triangle(cx - r, cy, cx + r, cy, cx, cy + r);
        GameApp.getShapeRenderer().triangle(cx - r, cy, cx + r, cy, cx, cy - r);
        GameApp.endShapeRendering();
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        font.setColor(232 / 255f, 228 / 255f, 220 / 255f, alpha * 0.85f);
        font.draw(GameApp.getSpriteBatch(), "Autosaved", Math.round(x), Math.round(y));
        GameApp.endSpriteRendering();
    }
}
