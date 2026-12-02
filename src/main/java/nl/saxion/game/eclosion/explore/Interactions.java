package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.game.eclosion.ui.DialogueLine;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.List;

/**
 * The things Ageha can look at or use with E (only E; clicking only walks).
 * An item shows one text the first time and another one after that (his inner voice: no name,
 * no portrait, with the "examine" sound). A special thing runs your own code (a door, a keypad, ...).
 * Ageha must stand close: the item has to touch the area around his feet.
 *
 * <pre>{@code
 * Interactions things = new Interactions();
 * DialogueBox dialogue = new DialogueBox();          // DialogueBox.loadAssets() and Sfx.load() in show()
 *
 * things.addItem("Book", picture.imageRect(610, 470, 60, 50),
 *         Interactions.lines("An old book..."),       // first time
 *         Interactions.lines("Still the same book.")); // after that
 * things.addSpecial("Door", picture.imageRect(900, 480, 90, 40), () -> GameApp.switchScreen("CorridorScreen"));
 *
 * // render(), when no text is shown:
 * things.update(ageha, dialogue);                    // E near something: look at it / use it
 * }</pre>
 */
public class Interactions {
    /** How far around the feet things can be reached (world units). */
    public static final float REACH = 28;

    private final List<Interactable> items = new ArrayList<>();

    /** Looking at things is Ageha's inner voice: no name, no portrait. */
    public static DialogueLine[] lines(String... texts) {
        DialogueLine[] result = new DialogueLine[texts.length];
        for (int i = 0; i < texts.length; i++) {
            result[i] = DialogueLine.narration(texts[i]);
        }
        return result;
    }

    /** Something to look at with E: one text the first time, another one after that. */
    public Interactable addItem(String name, Rectangle area, DialogueLine[] firstTime, DialogueLine[] again) {
        Interactable item = new Interactable(name, area, firstTime, again, null);
        items.add(item);
        return item;
    }

    /** Something that does its own thing when Ageha presses E at it (a door, a keypad, a cutscene, ...). */
    public Interactable addSpecial(String name, Rectangle area, Runnable action) {
        Interactable item = new Interactable(name, area, null, null, action);
        items.add(item);
        return item;
    }

    /**
     * E pressed while Ageha is near something: he stops and looks at it / uses it. Returns true when
     * that happened (with click-to-walk, also call clicks.cancel() then). Call it only while no text is shown.
     */
    public boolean update(AgehaWalker ageha, DialogueBox dialogue) {
        Interactable near = nearest(ageha);
        if (near != null && GameApp.isKeyJustPressed(Input.Keys.E)) {
            ageha.stop();
            lookAt(near, dialogue);
            return true;
        }
        return false;
    }

    /** The closest enabled thing within reach of Ageha's feet, or null. */
    public Interactable nearest(AgehaWalker ageha) {
        return nearest(ageha.feetBox(), ageha.feetX(), ageha.y);
    }

    /** The closest enabled thing within reach of these feet (feetMiddleX, bottomY = the sprite's feet), or null. */
    public Interactable nearest(Rectangle feet, float feetMiddleX, float bottomY) {
        Rectangle reach = new Rectangle(feet.x - REACH, feet.y - REACH, feet.width + REACH * 2, feet.height + REACH * 2);
        Interactable best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Interactable item : items) {
            if (!item.enabled || !reach.overlaps(item.area)) continue;
            float cx = item.area.x + item.area.width / 2 - feetMiddleX;
            float cy = item.area.y + item.area.height / 2 - bottomY;
            float distance = cx * cx + cy * cy;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = item;
            }
        }
        return best;
    }

    /** The names of the things Ageha has looked at (for a save). */
    public List<String> seenNames() {
        List<String> names = new ArrayList<>();
        for (Interactable item : items) {
            if (item.seen) names.add(item.name);
        }
        return names;
    }

    /** Loading a save: these things were looked at already (they show their "again" text). */
    public void markSeen(List<String> names) {
        for (Interactable item : items) {
            item.seen = names.contains(item.name);
        }
    }

    /** Looks at an item (its text in the dialogue box) or runs a special thing's action. */
    public void lookAt(Interactable item, DialogueBox dialogue) {
        if (item.action != null) {
            item.action.run();
        } else {
            Sfx.play(Sfx.EXAMINE);          // looking at something
            dialogue.start(item.seen ? item.again : item.firstTime);
        }
        item.seen = true;
    }
}
