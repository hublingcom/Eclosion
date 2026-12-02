package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import nl.saxion.game.eclosion.ui.GameFont;
import nl.saxion.game.eclosion.ui.PixelFont;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;

import static nl.saxion.game.eclosion.minigames.Floor1FlowerScreen.AGEHA_HEIGHT;
import static nl.saxion.game.eclosion.minigames.Floor1FlowerScreen.AGEHA_WIDTH;
import static nl.saxion.game.eclosion.minigames.Floor1FlowerScreen.AGEHA_Y;

/**
 * Everything written on screen in the flower minigame:
 *  - top right: a black box with a dark bordeaux line, Flowers and Health under each other (Pirata One)
 *  - top left: how long the wine / the butterfly still works (the pixel font)
 *  - the numbers that pop up and rise (Jacquard 24): "+1" in the flower's colour for every caught flower,
 *    "+20" (bandage), blue "+1" (cat food), "-1" (purple flower), "-10" (knife)
 */
class FlowerHud {
    static final String SMALL_FONT = "f1_small";
    static final String BOX_FONT = "f1_hud";
    static final String POP_FONT = "f1_pop";
    static final Color BOX_LINE = new Color(110 / 255f, 22 / 255f, 38 / 255f, 1f);
    static final Color FLOWER_POP = new Color(0.9f, 0.5f, 0.56f, 1f);   // the colour of the red flower
    static final float POP_TIME = 0.8f;

    private final Floor1FlowerScreen game;
    private final GlyphLayout layout = new GlyphLayout();
    private final ArrayList<float[]> flowerPops = new ArrayList<>();   // {x, y, seconds}

    FlowerHud(Floor1FlowerScreen game) {
        this.game = game;
    }

    void load() {
        GameApp.addFont(SMALL_FONT, PixelFont.make(20));
        GameApp.addFont(BOX_FONT, GameFont.make(GameFont.PIRATA_ONE, 26, false));
        GameApp.addFont(POP_FONT, GameFont.make(GameFont.JACQUARD, 48, true));
    }

    void dispose() {
        GameApp.disposeFont(SMALL_FONT);
        GameApp.disposeFont(BOX_FONT);
        GameApp.disposeFont(POP_FONT);
    }

    void clear() {
        flowerPops.clear();
    }

    /** A red flower was caught here: a "+1" rises from it. */
    void flowerCaught(float x, float y) {
        flowerPops.add(new float[]{x, y, 0});
    }

    void update(float delta) {
        for (float[] pop : flowerPops) pop[2] += delta;
        flowerPops.removeIf(pop -> pop[2] > POP_TIME);
    }

    /** The numbers and the wine / butterfly time (call between start/endSpriteRendering). */
    void drawTexts() {
        BitmapFont pop = GameApp.getFont(POP_FONT);
        for (float[] p : flowerPops) {
            float k = p[2] / POP_TIME;
            pop.setColor(FLOWER_POP.r, FLOWER_POP.g, FLOWER_POP.b, 1 - k * k);
            pop.draw(GameApp.getSpriteBatch(), "+1", p[0] - 14, p[1] + 34 + k * 40);
        }
        pop.setColor(Color.WHITE);

        if (game.wineLeft > 0) {
            GameApp.drawText(SMALL_FONT, "Wine: " + (int) Math.ceil(game.wineLeft) + "s, " + game.shieldLeft
                    + " knives can't hurt you", 40, 690, "red-300");
        }
        if (game.butterflyLeft > 0) {
            GameApp.drawText(SMALL_FONT, "Butterfly: " + (int) Math.ceil(game.butterflyLeft) + "s", 40,
                    game.wineLeft > 0 ? 660 : 690, "purple-200");
        }
        float overHead = AGEHA_Y + AGEHA_HEIGHT;
        float middle = game.agehaX + AGEHA_WIDTH / 2;
        if (game.healFlash > 0) {
            GameApp.drawText(POP_FONT, "+" + Floor1FlowerScreen.BANDAGE_HEAL, middle - 20,
                    overHead + 10 + (0.8f - game.healFlash) * 50, "green-400");
        }
        if (game.catFoodFlash > 0) {
            GameApp.drawText(POP_FONT, "+1", middle - 16, overHead + 20 + (1.2f - game.catFoodFlash) * 45, "blue-400");
        }
        if (game.purpleFlash > 0) {
            GameApp.drawText(POP_FONT, "-" + Floor1FlowerScreen.PURPLE_PENALTY, game.purpleX - 12,
                    game.purpleY + 30 + (0.8f - game.purpleFlash) * 50, "purple-300");
        }
        if (game.knifeFlash > 0) {
            GameApp.drawText(POP_FONT, "-" + Floor1FlowerScreen.KNIFE_DAMAGE, game.knifeX - 15,
                    game.knifeY + 60 + (0.6f - game.knifeFlash) * 60, "red-400");
        }
    }

    /** Top right, right of the moon of the background (so it doesn't cover it): Flowers and Health. */
    void drawBox(float worldW, float worldH) {
        BitmapFont font = GameApp.getFont(BOX_FONT);
        int target = Floor1FlowerScreen.PASS_TARGET;
        layout.setText(font, "Flowers  " + target + " / " + target);   // the widest it gets
        float pad = 12, lineGap = 12;
        float lineH = font.getCapHeight();
        float boxW = layout.width + pad * 2, boxH = lineH * 2 + lineGap + pad * 2;
        float boxX = worldW - 18 - boxW, boxY = worldH - 18 - boxH;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(boxX - 3, boxY - 3, boxW + 6, boxH + 6, BOX_LINE);              // the line around it
        GameApp.drawRect(boxX, boxY, boxW, boxH, new Color(0, 0, 0, 1));                  // black inside
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        float firstLine = boxY + boxH - pad - lineH;   // drawText's y is the bottom of the letters
        GameApp.drawText(BOX_FONT, "Flowers  " + game.caught + " / " + target, boxX + pad, firstLine, "white");
        GameApp.drawText(BOX_FONT, "Health  " + game.health, boxX + pad, firstLine - lineH - lineGap,
                game.health <= 30 ? "red-400" : "white");
        GameApp.endSpriteRendering();
    }
}
