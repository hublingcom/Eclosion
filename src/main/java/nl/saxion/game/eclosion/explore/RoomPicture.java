package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.math.Rectangle;
import nl.saxion.gameapp.GameApp;

/**
 * The picture of a place (the room drawing), drawn as wide as the screen and centred vertically.
 * It also turns IMAGE pixels (x, y from the top-left, like in Krita) into game WORLD units (y going up).
 *
 * <pre>{@code
 * // in your screen (world 1280 x 720):
 * RoomPicture picture = new RoomPicture("library", "textures/rooms/library.png", 1670, 942);
 *
 * // show():   picture.load();
 * // render(): picture.render();                       // first thing after clearScreen
 * // hide():   picture.dispose();
 *
 * Rectangle table = picture.imageRect(600, 520, 120, 40);   // image pixels -> world rectangle
 * }</pre>
 */
public class RoomPicture {
    public static final float WORLD_W = 1280, WORLD_H = 720;

    public final String textureName;
    public final String imagePath;
    public final float imgW, imgH;   // size of the picture file in pixels
    public final float scale;        // image pixels -> world units
    public final float roomY;        // world y of the bottom of the picture (centres it vertically)

    public RoomPicture(String textureName, String imagePath, float imgW, float imgH) {
        this.textureName = textureName;
        this.imagePath = imagePath;
        this.imgW = imgW;
        this.imgH = imgH;
        this.scale = WORLD_W / imgW;
        this.roomY = (WORLD_H - imgH * scale) / 2;
    }

    public void load() {
        GameApp.addTexture(textureName, imagePath);
    }

    public void dispose() {
        GameApp.disposeTexture(textureName);
    }

    /** Draws the picture (starts and ends its own sprite batch). */
    public void render() {
        GameApp.startSpriteRendering();
        GameApp.drawTexture(textureName, 0, roomY, imgW * scale, imgH * scale);
        GameApp.endSpriteRendering();
    }

    /** Image pixels (x, y from the top) -> world rectangle (y going up). */
    public Rectangle imageRect(float ix, float iy, float iw, float ih) {
        return new Rectangle(ix * scale, roomY + (imgH - iy - ih) * scale, iw * scale, ih * scale);
    }

    /** World width of the drawn picture. */
    public float width() {
        return imgW * scale;
    }

    /** World height of the drawn picture. */
    public float height() {
        return imgH * scale;
    }

    /** World x -> image pixel x. */
    public float imageX(float worldX) {
        return worldX / scale;
    }

    /** World y -> image pixel y (from the top). */
    public float imageY(float worldY) {
        return imgH - (worldY - roomY) / scale;
    }
}
