package nl.saxion.game.eclosion.save;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The contents of one save: simple names and values (text, numbers, true/false).
 * A place gets its own section, so two places can both use a name like "seen" without mixing them up.
 *
 * <pre>{@code
 * // saving, in a room (ExploreScreen.saveRoom):
 * data.put("safeOpen", safeOpen);
 * // loading (ExploreScreen.loadRoom):
 * safeOpen = data.getBoolean("safeOpen", false);
 * }</pre>
 */
public class SaveData {
    private final Map<String, String> values;
    private final String prefix;

    /** A new, empty save. */
    public SaveData() {
        this(new HashMap<>(), "");
    }

    private SaveData(Map<String, String> values, String prefix) {
        this.values = values;
        this.prefix = prefix;
    }

    /** The part of the save for one place (e.g. "AgehaRoomScreen"): its names don't mix with the others. */
    public SaveData section(String name) {
        return new SaveData(values, prefix + name + ".");
    }

    public void put(String name, String value) {
        values.put(prefix + name, value);
    }

    public void put(String name, int value) {
        put(name, String.valueOf(value));
    }

    public void put(String name, float value) {
        put(name, String.valueOf(value));
    }

    public void put(String name, long value) {
        put(name, String.valueOf(value));
    }

    public void put(String name, boolean value) {
        put(name, String.valueOf(value));
    }

    /** A list of names (e.g. the things Ageha has looked at), stored as one text with | between them. */
    public void putList(String name, List<String> list) {
        put(name, String.join("|", list));
    }

    public boolean has(String name) {
        return values.containsKey(prefix + name);
    }

    public String getString(String name, String otherwise) {
        return values.getOrDefault(prefix + name, otherwise);
    }

    public int getInt(String name, int otherwise) {
        try {
            return Integer.parseInt(values.get(prefix + name));
        } catch (Exception e) {
            return otherwise;               // missing or broken: use the default
        }
    }

    public float getFloat(String name, float otherwise) {
        try {
            return Float.parseFloat(values.get(prefix + name));
        } catch (Exception e) {
            return otherwise;
        }
    }

    public long getLong(String name, long otherwise) {
        try {
            return Long.parseLong(values.get(prefix + name));
        } catch (Exception e) {
            return otherwise;
        }
    }

    public boolean getBoolean(String name, boolean otherwise) {
        String value = values.get(prefix + name);
        return value == null ? otherwise : Boolean.parseBoolean(value);
    }

    public List<String> getList(String name) {
        String value = values.get(prefix + name);
        if (value == null || value.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(value.split("\\|")));
    }

    /** All names and values (for writing the save to its file). */
    Map<String, String> all() {
        return values;
    }
}
