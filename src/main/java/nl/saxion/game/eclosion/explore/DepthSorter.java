package nl.saxion.game.eclosion.explore;

import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws characters and furniture in depth order: whatever stands further back (higher up on the
 * screen) is drawn first, so whatever stands in front covers it.
 *
 * <pre>{@code
 * DepthSorter sorter = new DepthSorter();
 *
 * // render(), every frame:
 * sorter.add(ageha.y, () -> ageha.draw(light));      // the y of the feet
 * sorter.add(bluma.y, () -> bluma.draw(light));
 * sorter.add(sofa.baseY(), sofa::draw);               // the front edge of the furniture
 * sorter.drawAll();                                   // sorts, draws (own sprite batch), empties the list
 * }</pre>
 */
public class DepthSorter {
    /** Something to draw, sorted by how far back it stands. */
    private record Layer(float baseY, Runnable draw) { }

    private final List<Layer> layers = new ArrayList<>();

    public void add(float baseY, Runnable draw) {
        layers.add(new Layer(baseY, draw));
    }

    /** Draws everything added since the last call, back to front (things added first win a tie). */
    public void drawAll() {
        layers.sort((a, b) -> Float.compare(b.baseY(), a.baseY()));
        GameApp.startSpriteRendering();
        for (Layer layer : layers) {
            layer.draw().run();
        }
        GameApp.endSpriteRendering();
        layers.clear();
    }
}
