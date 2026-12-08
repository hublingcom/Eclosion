package nl.saxion.game.eclosion.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.gameapp.GameApp;

/**
 * The little things always on screen while Ageha walks around (Dawon):
 *
 *   top left     - the day: a small dark rounded card with a red edge, a sun (day) or moon (night),
 *                  "Day 2" in the gothic letter, and the date and the days left next to it.
 *   bottom right - "[I] Collection", so the player knows the memory items can be looked at.
 *
 * Both fade out while something else is on screen (dialogue, a menu, a cutscene) and come back after.
 * ExploreScreen: loadAssets() in show(), disposeAssets() in hide(), render(...) after the night is drawn.
 * The day number comes from TimeOfDay.day(); the week runs 13-19 June, Day 7 is the birthday.
 */
public final class Hud {
    private static final String DAY_FONT = "hud_day", SMALL_FONT = "hud_small", TINY_FONT = "hud_tiny";
    private static final String GOTHIC = "fonts/GrenzeGotisch.ttf";          // the letter of the dialogue box
    private static final String SERIF = "fonts/Fraunces_72pt_Soft-Light.ttf"; // calm, easy to read

    private static final Color BAND = new Color(10 / 255f, 10 / 255f, 14 / 255f, 0.8f);
    private static final Color TEXT = new Color(232 / 255f, 228 / 255f, 220 / 255f, 1f);
    private static final Color DIM = new Color(200 / 255f, 196 / 255f, 210 / 255f, 1f);
    private static final Color LINE = new Color(138 / 255f, 135 / 255f, 144 / 255f, 1f);
    private static final Color RED = new Color(150 / 255f, 60 / 255f, 70 / 255f, 1f);
    private static final Color RED_LIGHT = new Color(210 / 255f, 110 / 255f, 120 / 255f, 1f);
    private static final Color MOON = new Color(0.78f, 0.8f, 0.92f, 1f);
    private static final Color SUN = new Color(1f, 0.8f, 0.5f, 1f);

    private static final float FADE_SPEED = 4f;   // 1 / seconds to fade in or out

    private static final GlyphLayout layout = new GlyphLayout();
    private static float alpha = 0;

    private Hud() {
    }

    public static void loadAssets() {
        GameApp.addFont(DAY_FONT, GameFont.make(GOTHIC, 30, false));
        GameApp.addFont(SMALL_FONT, GameFont.make(SERIF, 15, false));
        GameApp.addFont(TINY_FONT, GameFont.make(SERIF, 13, false));
        alpha = 0;   // fades in on a new screen
    }

    public static void disposeAssets() {
        GameApp.disposeFont(DAY_FONT);
        GameApp.disposeFont(SMALL_FONT);
        GameApp.disposeFont(TINY_FONT);
    }

    /** "13 June" for day 1 ... "19 June" for day 7. */
    public static String date(int day) {
        return (12 + day) + " June";
    }

    /** "6 days left" ... "Birthday" (counting the birthday itself). */
    public static String daysLeft(int day) {
        int left = 7 - day;
        if (left <= 0) return "Birthday";
        return left == 1 ? "1 day left" : left + " days left";
    }

    /**
     * Draw the HUD. visible = nothing else is on screen right now (no dialogue, menu or cutscene).
     */
    public static void render(float delta, float worldW, float worldH, boolean visible) {
        alpha = visible ? Math.min(1f, alpha + delta * FADE_SPEED) : Math.max(0f, alpha - delta * FADE_SPEED);
        if (alpha <= 0) {
            return;
        }
        GameApp.enableTransparency();
        drawDay(worldH, alpha);
        drawCollectionHint(worldW, alpha);
        GameApp.disableTransparency();
    }

    // ---------- top left: the day ----------
    private static void drawDay(float worldH, float a) {
        int day = Math.max(1, Math.min(7, TimeOfDay.day()));
        boolean night = TimeOfDay.isNight();
        String dayText = "Day " + day, date = date(day), left = daysLeft(day);
        float dayW = textWidth(DAY_FONT, dayText);
        float rightW = Math.max(textWidth(SMALL_FONT, date), textWidth(TINY_FONT, left));
        float h = 50, x = 18 + (1 - a) * -24;           // slides in a little from the left while fading in
        float top = worldH - 18, y = top - h, cy = y + h / 2;
        float iconX = x + 25, textX = iconX + 21, lineX = textX + dayW + 14, rightX = lineX + 12;
        float w = rightX + rightW + 16 - x;
        ShapeRenderer shapes = GameApp.getShapeRenderer();

        GameApp.startShapeRenderingFilled();
        shapes.setColor(BAND.r, BAND.g, BAND.b, BAND.a * a);
        roundedRect(shapes, x, y, w, h, 10);
        shapes.setColor(RED.r, RED.g, RED.b, a);           // red edge on the left
        shapes.rect(x, y, 3, h);
        shapes.setColor(LINE.r, LINE.g, LINE.b, 0.45f * a); // thin line between "Day 2" and the date
        shapes.rect(lineX, cy - 14, 1, 28);
        if (night) {                                        // a crescent moon
            shapes.setColor(MOON.r, MOON.g, MOON.b, a);
            shapes.circle(iconX, cy, 8, 24);
            shapes.setColor(BAND.r, BAND.g, BAND.b, a);
            shapes.circle(iconX + 5, cy + 3, 8, 24);
        } else {                                            // a small sun
            shapes.setColor(SUN.r, SUN.g, SUN.b, a);
            shapes.circle(iconX, cy, 6, 20);
            for (int i = 0; i < 8; i++) {
                double ang = Math.toRadians(i * 45);
                shapes.rectLine(iconX + (float) Math.cos(ang) * 9, cy + (float) Math.sin(ang) * 9,
                        iconX + (float) Math.cos(ang) * 12, cy + (float) Math.sin(ang) * 12, 2f);
            }
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        drawLeft(DAY_FONT, dayText, textX, cy, TEXT, a);
        drawLeft(SMALL_FONT, date, rightX, cy + 8, DIM, a);
        drawLeft(TINY_FONT, left, rightX, cy - 10, RED_LIGHT, a);
        GameApp.endSpriteRendering();
    }

    /** A filled rectangle with round corners (no parts drawn twice, so it stays evenly see-through). */
    private static void roundedRect(ShapeRenderer shapes, float x, float y, float w, float h, float r) {
        shapes.rect(x + r, y, w - 2 * r, h);
        shapes.rect(x, y + r, r, h - 2 * r);
        shapes.rect(x + w - r, y + r, r, h - 2 * r);
        shapes.arc(x + r, y + r, r, 180, 90, 10);
        shapes.arc(x + w - r, y + r, r, 270, 90, 10);
        shapes.arc(x + w - r, y + h - r, r, 0, 90, 10);
        shapes.arc(x + r, y + h - r, r, 90, 90, 10);
    }

    // ---------- bottom right: "[I] Collection" ----------
    private static void drawCollectionHint(float worldW, float a) {
        float a2 = a * 0.85f;
        String label = "Collection";
        float labelW = textWidth(SMALL_FONT, label);
        float key = 24, gap = 10, margin = 20;
        float right = worldW - margin, cy = margin + key / 2;
        float keyX = right - labelW - gap - key;

        // the key cap: dark square with a light border
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(keyX, cy - key / 2, key, key, new Color(BAND.r, BAND.g, BAND.b, BAND.a * a2));
        GameApp.endShapeRendering();
        GameApp.setLineWidth(1.5f);
        GameApp.startShapeRenderingOutlined();
        GameApp.drawRect(keyX, cy - key / 2, key, key, new Color(LINE.r, LINE.g, LINE.b, a2));
        GameApp.endShapeRendering();
        GameApp.setLineWidth(1f);

        GameApp.startSpriteRendering();
        drawCentered(SMALL_FONT, "I", keyX + key / 2, cy, TEXT, a2);
        drawLeft(SMALL_FONT, label, keyX + key + gap, cy, TEXT, a2);
        GameApp.endSpriteRendering();
    }

    // ---------- text helpers (y = the middle of the text) ----------
    private static float drawLeft(String fontName, String text, float x, float y, Color c, float a) {
        BitmapFont font = GameApp.getFont(fontName);
        font.setColor(c.r, c.g, c.b, a);
        layout.setText(font, text);
        font.draw(GameApp.getSpriteBatch(), layout, Math.round(x), Math.round(y + layout.height / 2));
        font.setColor(Color.WHITE);
        return layout.width;
    }

    private static void drawCentered(String fontName, String text, float x, float y, Color c, float a) {
        BitmapFont font = GameApp.getFont(fontName);
        font.setColor(c.r, c.g, c.b, a);
        layout.setText(font, text);
        font.draw(GameApp.getSpriteBatch(), layout, Math.round(x - layout.width / 2), Math.round(y + layout.height / 2));
        font.setColor(Color.WHITE);
    }

    private static float textWidth(String fontName, String text) {
        layout.setText(GameApp.getFont(fontName), text);
        return layout.width;
    }
}
