package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import nl.saxion.game.eclosion.ui.GameFont;
import nl.saxion.gameapp.GameApp;

/**
 * The end of the flower minigame when Ageha has no health left: everything stops, the darkness spreads out from
 * where he stood (with a soft edge) until all is black; then only the words are left: "The petals faded...",
 * the flowers caught (48/50) and "Press Enter to continue" (Enter / Space / E, or a click on it).
 *
 * <pre>{@code
 * lost.start(agehaMiddleX, agehaChestY);
 * if (lost.update(delta, mouseX, mouseY)) { ...go back... }   // every frame
 * lost.draw(caught, target, mouseX, mouseY);                   // over everything
 * }</pre>
 */
class LostEnding {
    static final float DARK_SPREAD = 2.6f;               // seconds until all is black
    static final float TEXT_IN = 0.9f;                   // then the words fade in
    static final String TITLE_FONT = "f1_lost_title", SCORE_FONT = "f1_lost", SMALL_FONT = "f1_lost_small";
    static final Color TITLE = new Color(0.86f, 0.46f, 0.52f, 1f);   // a pale petal red
    static final String CONTINUE = "Press Enter to continue";

    private final float worldW, worldH;
    private final GlyphLayout layout = new GlyphLayout();
    private float timer = 0f;
    private float x, y;                                  // where the darkness starts (Ageha)

    LostEnding(float worldW, float worldH) {
        this.worldW = worldW;
        this.worldH = worldH;
    }

    void load() {
        GameApp.addFont(TITLE_FONT, GameFont.make(GameFont.PIRATA_ONE, 78, false));
        GameApp.addFont(SCORE_FONT, GameFont.make(GameFont.PIRATA_ONE, 50, false));
        GameApp.addFont(SMALL_FONT, GameFont.make(GameFont.PIRATA_ONE, 32, false));
    }

    void dispose() {
        GameApp.disposeFont(TITLE_FONT);
        GameApp.disposeFont(SCORE_FONT);
        GameApp.disposeFont(SMALL_FONT);
    }

    /** The darkness starts spreading from here. */
    void start(float fromX, float fromY) {
        timer = 0f;
        x = fromX;
        y = fromY;
    }

    /** True when the player chose to go on (only once the words are there). */
    boolean update(float delta, float mouseX, float mouseY) {
        timer += delta;
        if (timer < DARK_SPREAD + TEXT_IN * 0.5f) {
            return false;
        }
        boolean click = GameApp.isButtonJustPressed(Input.Buttons.LEFT) && overContinue(mouseX, mouseY);
        return click || GameApp.isKeyJustPressed(Input.Keys.ENTER) || GameApp.isKeyJustPressed(Input.Keys.SPACE)
                || GameApp.isKeyJustPressed(Input.Keys.E);
    }

    /** True when this point is on "Press Enter to continue" (it can be clicked). */
    private boolean overContinue(float mx, float my) {
        layout.setText(GameApp.getFont(SMALL_FONT), CONTINUE);
        float top = continueY();
        return mx >= worldW / 2 - layout.width / 2 - 12 && mx <= worldW / 2 + layout.width / 2 + 12
                && my >= top - layout.height - 12 && my <= top + 12;
    }

    private float continueY() {
        return worldH / 2 - 95;
    }

    void draw(int caught, int target, float mouseX, float mouseY) {
        float far = (float) Math.hypot(Math.max(x, worldW - x), Math.max(y, worldH - y)) + 140;
        float t = Math.min(1, timer / DARK_SPREAD);
        float r = far * t * t * (3 - 2 * t);
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        if (t >= 1) {
            GameApp.drawRect(-10, -10, worldW + 20, worldH + 20, new Color(0, 0, 0, 1));
        } else {
            for (int i = 12; i >= 1; i--) {                                    // a soft edge ...
                GameApp.drawCircle(x, y, r + i * 14, new Color(0, 0, 0, 0.075f));
            }
            GameApp.drawCircle(x, y, r, new Color(0, 0, 0, 1));               // ... and the dark inside
        }
        GameApp.endShapeRendering();

        float a = Math.max(0, Math.min(1, (timer - DARK_SPREAD) / TEXT_IN));
        if (a <= 0) {
            return;
        }
        float soft = overContinue(mouseX, mouseY) ? 1f : 0.62f;
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        drawCentered(TITLE_FONT, "The petals faded...", worldH / 2 + 120, TITLE, a);
        drawCentered(SCORE_FONT, caught + "/" + target, worldH / 2 + 20, Color.WHITE, a);
        drawCentered(SMALL_FONT, CONTINUE, continueY(), new Color(soft, soft, soft, 1), a);
        GameApp.endSpriteRendering();
    }

    private void drawCentered(String fontName, String text, float top, Color color, float alpha) {
        BitmapFont font = GameApp.getFont(fontName);
        layout.setText(font, text);
        font.setColor(color.r, color.g, color.b, color.a * alpha);
        font.draw(GameApp.getSpriteBatch(), text, worldW / 2 - layout.width / 2, top);
        font.setColor(Color.WHITE);
    }
}
