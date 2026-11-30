package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;
import nl.saxion.gameapp.GameApp;

/**
 * A piece of furniture cut out of the room picture (textures/props). It is drawn again on top
 * when a character walks behind it, so it covers them. Its base line is the front edge on the floor:
 * use it with {@link DepthSorter} (characters above the line are behind it).
 *
 * <pre>{@code
 * // the sofa: picture spot (x, y, w, h) and its front edge, all image pixels
 * Prop sofa = new Prop("hall_sofa", picture.imageRect(226, 724, 280, 108), picture.imageRect(0, 826, 0, 0).y);
 *
 * // show():   sofa.load();
 * // render(): sorter.add(sofa.baseY(), sofa::draw);   then sorter.drawAll();
 * // hide():   sofa.dispose();
 * }</pre>
 */
public class Prop {
    final String texture;
    final Rectangle area;   // where it is drawn (world), exactly over the same spot in the picture
    final float baseY;      // world y of its front edge: characters above this line are behind it
    /** A place can hide it (e.g. the empty bed while Ageha sleeps in it). */
    public boolean visible = true;

    public Prop(String texture, Rectangle area, float baseY) {
        this.texture = texture;
        this.area = area;
        this.baseY = baseY;
    }

    public String texture() {
        return texture;
    }

    public float baseY() {
        return baseY;
    }

    public void load() {
        GameApp.addTexture(texture, "textures/props/" + texture + ".png");
    }

    public void dispose() {
        GameApp.disposeTexture(texture);
    }

    /** Call between GameApp.startSpriteRendering() and endSpriteRendering(). */
    public void draw() {
        GameApp.drawTexture(texture, area.x, area.y, area.width, area.height);
    }
}
