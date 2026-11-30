package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import nl.saxion.gameapp.GameApp;

/**
 * The night: a dark shade over the whole place, lighter in a soft pool around each lamp of the
 * {@link RoomLight}. It is only drawn while {@link TimeOfDay#isNight()} is true.
 * The shade picture is made the first time it is needed (after the lamps are added).
 *
 * <pre>{@code
 * // show(), after making the RoomLight and adding its lamps:
 * NightShade night = new NightShade(light);
 *
 * // render(), after the characters, before the text box:
 * night.render(getWorldWidth(), getWorldHeight());
 *
 * // hide():
 * night.dispose();
 * }</pre>
 */
public class NightShade {
    /** 0 = like the day, 1 = all black. */
    public static final float DARKNESS = 0.70f;
    private static final float LAMP_REACH = 1.8f;      // lamps light up a bigger pool than by day
    private static final int CELL = 4;                 // world units per pixel of the shade

    private final RoomLight light;
    private Texture shade;

    public NightShade(RoomLight light) {
        this.light = light;
    }

    /** Draws the shade over the screen (only at night). */
    public void render(float worldW, float worldH) {
        if (!TimeOfDay.isNight()) {
            return;
        }
        if (shade == null) {
            shade = makeShade();
        }
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        GameApp.getSpriteBatch().draw(shade, 0, 0, worldW, worldH);
        GameApp.endSpriteRendering();
        GameApp.disableTransparency();
    }

    /** A small picture of the darkness (one pixel per CELL world units), stretched smoothly. */
    private Texture makeShade() {
        float worldW = RoomPicture.WORLD_W, worldH = RoomPicture.WORLD_H;
        int w = (int) (worldW / CELL), h = (int) (worldH / CELL);
        Pixmap pixels = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                float wx = (px + 0.5f) * CELL;
                float wy = worldH - (py + 0.5f) * CELL;     // pixmap rows go down, the world goes up
                float alpha = DARKNESS * (1 - 0.85f * light.glowAt(wx, wy, LAMP_REACH));
                pixels.drawPixel(px, py, Color.rgba8888(0.01f, 0.01f, 0.03f, alpha));   // almost black, a touch of blue
            }
        }
        Texture texture = new Texture(pixels);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixels.dispose();
        return texture;
    }

    public void dispose() {
        if (shade != null) {
            shade.dispose();
            shade = null;
        }
    }
}
