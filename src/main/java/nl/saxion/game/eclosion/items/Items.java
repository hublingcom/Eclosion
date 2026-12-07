package nl.saxion.game.eclosion.items;

import java.util.LinkedHashSet;
import java.util.Set;
import nl.saxion.gameapp.GameApp;

/**
 * The memory items Ageha finds (Dawon). One per floor; the true ending needs all of them.
 *
 *   Items.give(Items.HAIR_TIE);     // when the player earns it
 *   Items.has(Items.HAIR_TIE);
 *
 * The collection (I in the rooms) shows SLOTS places: found items with their picture, the rest as "?".
 * Pictures: resources/textures/items/<id>.png
 */
public final class Items {

    public static final class Item {
        public final String id;            // also the texture name, item_<id>
        public final String name;
        public final String floor;         // where it was found
        public final String description;

        Item(String id, String name, String floor, String description) {
            this.id = id;
            this.name = name;
            this.floor = floor;
            this.description = description;
        }

        public String texture() {
            return "item_" + id;
        }

        /** Loads the picture (once). */
        public void load() {
            if (!loaded.contains(id)) {
                GameApp.addTexture(texture(), "textures/items/" + id + ".png");
                loaded.add(id);
            }
        }
    }

    // one item for winning each minigame (given with Items.give(...) where the minigame is won)
    public static final Item HAIR_TIE = new Item("hair_tie", "Hair tie", "Floor 1 - Loneliness",
            "Caught in the petals of the Queen of the Night.");                          // minigame 1 (Dawon)
    public static final Item BOOKMARK = new Item("bookmark", "Ribbon bookmark", "The library",
            "A faded ribbon, tucked between two pages of the same colour.");             // minigame 2 (Giang)
    public static final Item SHEET_MUSIC = new Item("sheet_music", "Torn sheet music", "The piano",
            "Half a lullaby. The ghost hummed the other half.");                         // minigame 3 (Giang)
    public static final Item SILVER_SPOON = new Item("silver_spoon", "Silver spoon", "The kitchen",
            "A small spoon with a moth on the handle. It still smells of soup.");       // minigame 4 (Chidera)
    public static final Item MOON_FLOWER = new Item("moon_flower", "Pressed moon flower", "The shadow garden",
            "It glows a little in the dark, as if it remembers the moon.");             // minigame 5 (Dawon)

    /** All items in the order of the minigames (add new items here). */
    public static final Item[] ALL = {HAIR_TIE, BOOKMARK, SHEET_MUSIC, SILVER_SPOON, MOON_FLOWER};

    /** Places in the collection: one per floor. */
    public static final int SLOTS = 5;

    private static final Set<String> owned = new LinkedHashSet<>();
    private static final Set<String> loaded = new LinkedHashSet<>();

    private Items() {
    }

    /** The item that was just found and not shown yet (the main hall shows it in an ItemPopup). */
    private static Item justFound = null;

    /** Gives the item. The first time, it is also shown in the main hall ("You found something"). */
    public static void give(Item item) {
        if (owned.add(item.id)) {
            justFound = item;
        }
    }

    /** The item to show now (once), or null. */
    public static Item takeJustFound() {
        Item item = justFound;
        justFound = null;
        return item;
    }

    /** The ids of all found items (for the save). */
    public static java.util.List<String> ownedIds() {
        return new java.util.ArrayList<>(owned);
    }

    /** Loading a save: exactly these items are found. */
    public static void restore(java.util.List<String> ids) {
        owned.clear();
        justFound = null;
        for (Item item : ALL) {
            if (ids.contains(item.id)) {
                owned.add(item.id);
            }
        }
    }

    public static boolean has(Item item) {
        return owned.contains(item.id);
    }

    public static int count() {
        return owned.size();
    }

    /** New game: nothing found yet. */
    public static void reset() {
        owned.clear();
        justFound = null;
    }

    /** The item in this collection place, or null if there is none (yet). */
    public static Item inSlot(int slot) {
        return slot < ALL.length ? ALL[slot] : null;
    }
}
