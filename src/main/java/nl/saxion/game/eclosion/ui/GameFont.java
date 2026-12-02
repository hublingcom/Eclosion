package nl.saxion.game.eclosion.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

/**
 * A font from resources/fonts in any size (the other fonts besides the pixel font of PixelFont):
 *
 *   GameApp.addFont("hud", GameFont.make(GameFont.PIRATA_ONE, 30, false));   // smooth
 *   GameApp.addFont("pop", GameFont.make(GameFont.JACQUARD, 48, true));      // sharp pixels
 */
public final class GameFont {
    /** Pirata One (OFL): a gothic letter that is still easy to read (the minigame's Flowers / Health box). */
    public static final String PIRATA_ONE = "fonts/PirataOne-Regular.ttf";
    /** Jacquard 24 (OFL): gothic letters made of pixels (the numbers that pop up: -10, +20, -1). */
    public static final String JACQUARD = "fonts/Jacquard24-Regular.ttf";

    private GameFont() {
    }

    /** pixelSharp = no smoothing (for pixel fonts, best at multiples of their pixel size). */
    public static BitmapFont make(String file, int size, boolean pixelSharp) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(file));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = size;
        parameter.color = Color.WHITE;
        Texture.TextureFilter filter = pixelSharp ? Texture.TextureFilter.Nearest : Texture.TextureFilter.Linear;
        parameter.minFilter = filter;
        parameter.magFilter = filter;
        if (pixelSharp) {
            parameter.mono = true;
            parameter.hinting = FreeTypeFontGenerator.Hinting.None;
        }
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        return font;
    }
}
