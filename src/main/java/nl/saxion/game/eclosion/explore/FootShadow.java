package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;

/**
 * A soft dark oval under a character's feet, so they stand on the floor instead of floating over it.
 * Draw it BEFORE the characters (it starts and ends its own shape rendering).
 *
 * <pre>{@code
 * // render(), after the room picture, before the characters:
 * FootShadow.draw(ageha.feetX(), ageha.y, ageha.width(), 0.4f);
 * // with a RoomLight: the shadow is a bit darker where it is bright
 * FootShadow.draw(ageha.feetX(), ageha.y, ageha.width(), light.shadowAlpha(ageha.tint));
 * }</pre>
 */
public final class FootShadow {
    private FootShadow() {
    }

    /** centerX = middle of the feet, feetY = bottom of the sprite, width = sprite width, alpha = darkness 0..1. */
    public static void draw(float centerX, float feetY, float width, float alpha) {
        float cy = feetY + 4;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        // two ovals: a wide faint one and a smaller darker one, for a soft edge
        GameApp.drawEllipseCentered(centerX, cy, width * 0.80f, 16, new Color(0, 0, 0, alpha * 0.5f));
        GameApp.drawEllipseCentered(centerX, cy, width * 0.55f, 10, new Color(0, 0, 0, alpha * 0.6f));
        GameApp.endShapeRendering();
        GameApp.disableTransparency();
    }
}
