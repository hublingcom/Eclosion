package nl.saxion.game;
import nl.saxion.game.eclosion.minigames.kitchen.KitchenMinigame;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.save.SaveSystem;
import nl.saxion.game.eclosion.minigames.Floor1FlowerScreen;
import nl.saxion.game.eclosion.minigames.FindOddColor;
import nl.saxion.game.eclosion.minigames.PianoMemory;
import nl.saxion.game.eclosion.minigames.ShadowGarden;
import nl.saxion.game.eclosion.minigames.kitchen.KitchenScreen;
import nl.saxion.game.eclosion.rooms.AgehaRoomScreen;
import nl.saxion.game.eclosion.rooms.CorridorScreen;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.game.eclosion.ui.Settings;
import nl.saxion.game.eclosion.ui.TitleScreen;
import nl.saxion.gameapp.GameApp;

public class Main {
    public static void main(String[] args) {
        // Menus
        GameApp.addScreen("TitleScreen", new TitleScreen());

        addStoryScreens();

        // Start on the title screen (any key -> menu -> New Game -> Ageha's room)
        // opens in fullscreen right away if that was saved (no small black window first)
        GameApp.start("Eclosion", 1280, 720, 60, Settings.savedFullscreen(), "KitchenScreen");
    }

    /**
     * All the places and minigames, made new. Called at the start and again on New Game,
     * so a new game really starts from the beginning (Niri at the door again, nothing seen yet, day).
     */
    public static void addStoryScreens() {
        TimeOfDay.newGame();
        Items.reset();          // no memory items found yet (Dawon's collection)
        SaveSystem.newGame();

        // Floor 1 (ground floor): the places Ageha walks around in (also known to the save system)
        addPlace("AgehaRoomScreen", new AgehaRoomScreen());
        addPlace("CorridorScreen", new CorridorScreen());
        addPlace("MainHallScreen", new MainHallScreen());

        // Minigames (started from Bluma's options in the main hall)
        GameApp.addScreen("Floor1FlowerScreen", new Floor1FlowerScreen());   // minigame 1 (from Dawon's branch)
        GameApp.addScreen("FindOddColor", new FindOddColor());               // minigame 2 (from Giang's branch)
        GameApp.addScreen("PianoMemory", new PianoMemory());                 // minigame 3 (from Giang's branch)
        GameApp.addScreen("KitchenScreen", new KitchenScreen());             // minigame 4: the kitchen (from Chidera's branch)
        GameApp.addScreen("ShadowGarden", new ShadowGarden());               // minigame 5: the shadow garden maze (Dawon)
    }

    /** A place Ageha can walk around in: a screen, and saved with every save (see SaveSystem). */
    private static void addPlace(String name, ExploreScreen place) {
        GameApp.addScreen(name, place);
        SaveSystem.addPlace(name, place);
    }
}
