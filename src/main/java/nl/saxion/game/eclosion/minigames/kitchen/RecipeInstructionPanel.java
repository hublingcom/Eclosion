
package nl.saxion.game.eclosion.minigames.kitchen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import nl.saxion.gameapp.GameApp;

import java.util.List;

public class RecipeInstructionPanel {

    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;

    // GOTHIC COLOURS
    private final Color darkPanel =
            new Color(0.075f, 0.025f, 0.09f, 0.98f);

    private final Color innerPanel =
            new Color(0.14f, 0.045f, 0.14f, 1f);

    private final Color borderPink =
            new Color(0.65f, 0.25f, 0.52f, 1f);

    private final Color brightPink =
            new Color(0.98f, 0.48f, 0.78f, 1f);

    private final Color softPink =
            new Color(0.83f, 0.66f, 0.80f, 1f);

    private final Color buttonBackground =
            new Color(0.25f, 0.075f, 0.23f, 1f);

    private final Color white =
            new Color(1f, 0.91f, 0.97f, 1f);

    // FONTS
    private final String titleFont = "Fraunces";
    private final String normalFont = "Satisfy";
    private final String riddleFont = "Fraunces2";


    // CREATE RESOURCES
    public void create() {

        if (shapeRenderer == null) {
            shapeRenderer = new ShapeRenderer();
        }

        camera = new OrthographicCamera();
        camera.setToOrtho(false, 1280, 720);
    }

    // ENABLE BLENDING
    private void enableBlending() {

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapeRenderer.setProjectionMatrix(camera.combined);
    }

    // GOTHIC PANEL
    private void drawPanel(
            float x,
            float y,
            float width,
            float height
    ) {

        // MAIN BACKGROUND
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(darkPanel);
        shapeRenderer.rect(x, y, width, height);

        shapeRenderer.setColor(innerPanel);
        shapeRenderer.rect(
                x + 12,
                y + 12,
                width - 24,
                height - 24
        );

        shapeRenderer.end();

        // BORDERS AND DECORATIONS
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        // OUTER BORDER
        shapeRenderer.setColor(borderPink);
        shapeRenderer.rect(x, y, width, height);

        // INNER BORDER
        shapeRenderer.setColor(brightPink);
        shapeRenderer.rect(
                x + 7,
                y + 7,
                width - 14,
                height - 14
        );

        // INNER DECORATIVE BORDER
        shapeRenderer.setColor(borderPink);
        shapeRenderer.rect(
                x + 14,
                y + 14,
                width - 28,
                height - 28
        );

        // CORNER DECORATIONS
        float corner = 30;

        // TOP LEFT
        shapeRenderer.setColor(brightPink);
        shapeRenderer.line(
                x, y + height - corner,
                x + corner, y + height
        );

        // TOP RIGHT
        shapeRenderer.line(
                x + width - corner, y + height,
                x + width, y + height - corner
        );

        // BOTTOM LEFT
        shapeRenderer.line(
                x, y + corner,
                x + corner, y
        );

        // BOTTOM RIGHT
        shapeRenderer.line(
                x + width - corner, y,
                x + width, y + corner
        );

        // SMALL CORNER DETAILS
        shapeRenderer.setColor(borderPink);

        shapeRenderer.line(
                x + 15, y + height - 45,
                x + 45, y + height - 15
        );

        shapeRenderer.line(
                x + width - 45, y + height - 15,
                x + width - 15, y + height - 45
        );

        shapeRenderer.line(
                x + 15, y + 45,
                x + 45, y + 15
        );

        shapeRenderer.line(
                x + width - 45, y + 15,
                x + width - 15, y + 45
        );

        shapeRenderer.end();

        // SMALL DECORATIVE DIAMONDS
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(brightPink);

        float diamondSize = 5;

        shapeRenderer.triangle(
                x + width / 2,
                y + height - 12,
                x + width / 2 + diamondSize,
                y + height - 20,
                x + width / 2,
                y + height - 28
        );

        shapeRenderer.triangle(
                x + width / 2,
                y + height - 12,
                x + width / 2 - diamondSize,
                y + height - 20,
                x + width / 2,
                y + height - 28
        );

        shapeRenderer.end();
    }

    // DECORATIVE DIVIDER
    private void drawDivider(float centerX, float y, float width) {

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(borderPink);

        shapeRenderer.line(
                centerX - width / 2,
                y,
                centerX - 15,
                y
        );

        shapeRenderer.line(
                centerX + 15,
                y,
                centerX + width / 2,
                y
        );

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(brightPink);

        shapeRenderer.circle(centerX, y, 4);

        shapeRenderer.end();
    }

    // GOTHIC BUTTON
    private void drawButton(
            float x,
            float y,
            float width,
            float height
    ) {

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(buttonBackground);

        shapeRenderer.rect(x, y, width, height);

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(brightPink);

        shapeRenderer.rect(x, y, width, height);

        shapeRenderer.setColor(borderPink);

        shapeRenderer.rect(
                x + 5,
                y + 5,
                width - 10,
                height - 10
        );

        shapeRenderer.end();
    }

    // INTERACTION PROMPT
    public void drawInteractionPrompt() {

        enableBlending();

        drawPanel(390, 85, 500, 115);

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "EXAMINE THE COOKER?",
                470,
                155,
                brightPink
        );

        GameApp.drawText(
                normalFont,
                "PRESS E TO INTERACT",
                495,
                115,
                white
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // INITIAL INSTRUCTIONS

    public void drawInstructions() {

        enableBlending();

        // MAIN BOARD
        drawPanel(220, 120, 840, 480);

        // ENTER BUTTON - moved further inside the board
        drawButton(400, 155, 480, 60);

        // DECORATIVE DIVIDER
        drawDivider(640, 485, 500);

        GameApp.startSpriteRendering();

        // TITLE - CENTRED
        GameApp.drawText(
                titleFont,
                "THE FORGOTTEN RECIPE",
                485,
                520,
                brightPink
        );

        // INSTRUCTIONS - ONE LINE EACH
        GameApp.drawText(
                normalFont,
                "A forgotten recipe is waiting to be discovered.",
                460,
                435,
                white
        );

        GameApp.drawText(
                normalFont,
                "Solve riddles to discover its ingredients.",
                480,
                390,
                white
        );

        GameApp.drawText(
                normalFont,
                "Collect every ingredient to reveal the meal.",
                480,
                345,
                white
        );

        GameApp.drawText(
                normalFont,
                "Then put everything in the correct order.",
                485,
                300,
                white
        );

        // ENTER TEXT - CENTRED BELOW INSTRUCTIONS
        GameApp.drawText(
                normalFont,
                "PRESS ENTER TO BEGIN",
                530,
                178,
                brightPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }


    public void drawCookingInstructions() {

        enableBlending();

        // MAIN BOARD
        drawPanel(220, 120, 840, 480);

        // BUTTON
        drawButton(400, 155, 480, 60);

        // DIVIDER
        drawDivider(640, 485, 500);

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "THE FINAL RECIPE",
                510,
                520,
                brightPink
        );

        GameApp.drawText(
                normalFont,
                "You've collected all the ingredients!",
                455,
                435,
                white
        );

        GameApp.drawText(
                normalFont,
                "Now arrange them in the correct cooking order.",
                430,
                390,
                white
        );

        GameApp.drawText(
                normalFont,
                "Drag each ingredient into a numbered slot.",
                445,
                345,
                white
        );

        GameApp.drawText(
                normalFont,
                "You can swap ingredients before submitting.",
                435,
                300,
                white
        );

        GameApp.drawText(
                normalFont,
                "PRESS ENTER TO BEGIN",
                530,
                178,
                brightPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // INGREDIENT RIDDLE SCREEN

    public void drawIngredientRiddle(RecipeGame recipeGame) {

        GameApp.startSpriteRendering();

        // Smaller chopping board at the bottom
        GameApp.drawTexture(
                "cutting_board",
                400,
                5,
                575,
                208
        );

        // Riddle title
        GameApp.drawText(titleFont, "A MYSTERY INGREDIENT", 478, 175, Color.BLACK);

        GameApp.drawText(riddleFont, "INGREDIENT  " + (recipeGame.getCollectedCount())
                + " / " + recipeGame.getTotalIngredients(), 515, 145, white);

        drawWrappedText(
                riddleFont,
                recipeGame.getCurrentRiddle(),
                475,
                108,
                48,
                22,
                white
        );

        GameApp.drawText(riddleFont, recipeGame.getFeedback(), 470, 35, Color.BLACK);

        GameApp.endSpriteRendering();
    }


    // COLLECTED INGREDIENTS
    public void drawCollectedIngredients(RecipeGame recipeGame) {

        enableBlending();

        drawPanel(250, 100, 780, 500);

        List<String> ingredients =
                recipeGame.getCollectedIngredients();

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "INGREDIENTS COLLECTED",
                425,
                545,
                brightPink
        );

        drawDivider(640, 510, 420);

        int y = 450;

        for (String ingredient : ingredients) {

            GameApp.drawText(
                    normalFont,
                    "- " + ingredient,
                    400,
                    y,
                    white
            );

            y -= 55;
        }

        GameApp.drawText(
                normalFont,
                ingredients.size() + " INGREDIENTS FOUND",
                430,
                170,
                softPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // MYSTERY MEAL REVEAL
    public void drawMealReveal(RecipeGame recipeGame) {

        enableBlending();

        drawPanel(250, 140, 780, 420);

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "THE MYSTERY HAS BEEN SOLVED!",
                340,
                500,
                brightPink
        );

        drawDivider(640, 465, 420);

        GameApp.drawText(
                normalFont,
                "YOUR MEAL IS:",
                470,
                420,
                softPink
        );

        GameApp.drawText(
                titleFont,
                recipeGame.getMealName().toUpperCase(),
                380,
                350,
                brightPink
        );

        GameApp.drawText(
                normalFont,
                "NOW PUT THE INGREDIENTS IN ORDER.",
                330,
                250,
                white
        );

        GameApp.drawText(
                normalFont,
                "PRESS ENTER TO CONTINUE",
                420,
                185,
                softPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // COOKING ORDER SCREEN
    public void drawCookingOrder(RecipeGame recipeGame) {

        enableBlending();

        drawPanel(200, 75, 880, 570);

        List<String> ingredients =
                recipeGame.getPlayerOrder();

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "BUILD YOUR RECIPE",
                450,
                585,
                brightPink
        );

        drawDivider(640, 550, 420);

        GameApp.drawText(
                normalFont,
                "YOUR CURRENT ORDER:",
                360,
                510,
                softPink
        );

        int y = 440;

        for (int i = 0; i < ingredients.size(); i++) {

            GameApp.drawText(
                    normalFont,
                    (i + 1) + ". " + ingredients.get(i),
                    400,
                    y,
                    white
            );

            y -= 55;
        }

        GameApp.drawText(
                normalFont,
                "ENTER: CHECK ORDER",
                390,
                160,
                brightPink
        );

        GameApp.drawText(
                normalFont,
                recipeGame.getFeedback(),
                340,
                115,
                softPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // SUCCESS SCREEN
    public void drawCookingFinished(RecipeGame recipeGame) {

        enableBlending();

        drawPanel(250, 170, 780, 380);

        GameApp.startSpriteRendering();

        GameApp.drawText(
                titleFont,
                "RECIPE COMPLETED!",
                430,
                460,
                brightPink
        );

        drawDivider(640, 420, 400);

        GameApp.drawText(
                normalFont,
                "YOU MADE " + recipeGame.getMealName().toUpperCase(),
                350,
                365,
                white
        );

        GameApp.drawText(
                normalFont,
                "THE FORGOTTEN RECIPE IS RESTORED.",
                340,
                275,
                softPink
        );

        GameApp.endSpriteRendering();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // DISPOSE RESOURCES
    public void dispose() {

        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
    private int drawWrappedText(
            String font, String text, float x, int y,
            int maxCharacters, int lineSpacing, Color color) {

        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            if (currentLine.length() + word.length() + 1 > maxCharacters
                    && currentLine.length() > 0) {

                GameApp.drawText(font, currentLine.toString(), x, y, color);
                y -= lineSpacing;
                currentLine.setLength(0);
            }

            if (currentLine.length() > 0) {
                currentLine.append(" ");
            }

            currentLine.append(word);
        }

        if (currentLine.length() > 0) {
            GameApp.drawText(font, currentLine.toString(), x, y, color);
            y -= lineSpacing;
        }

        return y;
    }
}
