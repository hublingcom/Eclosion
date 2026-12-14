package nl.saxion.game.eclosion.minigames.kitchen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import nl.saxion.gameapp.GameApp;

import java.util.List;

public class CookingBoardUI {

    private ShapeRenderer shapeRenderer;
    private float revealTime = 0f;

    public void create() {
        shapeRenderer = new ShapeRenderer();
    }

    // --------------------------------
    // COOKING SLOTS
    // --------------------------------

    public void drawSlots(
            List<String> slots,
            float slotWidth,
            float slotHeight,
            float gap,
            float slotY
    ) {

        float totalWidth = (slotWidth * slots.size())
                + (gap * (slots.size() - 1));

        float startX = (1280 - totalWidth) / 2f;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.18f, 0.09f, 0.20f, 1f);

        for (int i = 0; i < slots.size(); i++) {
            float x = startX + i * (slotWidth + gap);
            shapeRenderer.rect(x, slotY, slotWidth, slotHeight);
        }

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        for (int i = 0; i < slots.size(); i++) {

            float x = startX + i * (slotWidth + gap);

            shapeRenderer.setColor(0.95f, 0.65f, 0.82f, 1f);
            shapeRenderer.rect(x, slotY, slotWidth, slotHeight);

            shapeRenderer.setColor(0.65f, 0.35f, 0.58f, 0.8f);
            shapeRenderer.rect(
                    x + 7,
                    slotY + 7,
                    slotWidth - 14,
                    slotHeight - 14
            );

            shapeRenderer.setColor(1f, 0.72f, 0.88f, 1f);

            shapeRenderer.line(x + 12, slotY + slotHeight - 20,
                    x + 12, slotY + slotHeight - 12);

            shapeRenderer.line(x + 12, slotY + slotHeight - 12,
                    x + 20, slotY + slotHeight - 12);

            shapeRenderer.line(x + slotWidth - 12, slotY + 12,
                    x + slotWidth - 12, slotY + 20);

            shapeRenderer.line(x + slotWidth - 12, slotY + 12,
                    x + slotWidth - 20, slotY + 12);
        }

        shapeRenderer.end();

        GameApp.startSpriteRendering();

        for (int i = 0; i < slots.size(); i++) {

            float x = startX + i * (slotWidth + gap);

            GameApp.drawText(
                    "Fraunces",
                    String.valueOf(i + 1),
                    x + 12,
                    slotY + slotHeight - 15,
                    Color.WHITE
            );

            String ingredient = slots.get(i);

            if (ingredient != null && !ingredient.isEmpty()) {

                String textureKey;

                if (ingredient.equalsIgnoreCase("Chicken Wings")) {
                    textureKey = "chicken_wings_ingredient";
                } else {
                    textureKey = ingredient.toLowerCase().replace(" ", "_");

                    if (textureKey.equals("onion")) {
                        textureKey = "onions";
                    }
                }

                GameApp.drawTexture(
                        textureKey,
                        x + 35,
                        slotY + 30,
                        slotWidth - 70,
                        slotHeight - 65
                );
            }
        }

        GameApp.endSpriteRendering();
    }

    // --------------------------------
    // CREATE YOUR RECIPE TITLE
    // --------------------------------

    public void drawTitle() {

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0.16f, 0.055f, 0.18f, 1f);
        shapeRenderer.rect(440, 590, 400, 65);

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(0.95f, 0.60f, 0.80f, 1f);
        shapeRenderer.rect(440, 590, 400, 65);

        shapeRenderer.setColor(0.65f, 0.32f, 0.58f, 1f);
        shapeRenderer.rect(448, 598, 384, 49);

        shapeRenderer.setColor(1f, 0.72f, 0.88f, 1f);

        shapeRenderer.line(465, 622, 490, 622);
        shapeRenderer.line(790, 622, 815, 622);

        shapeRenderer.end();

        GameApp.startSpriteRendering();

        GameApp.drawText(
                "Fraunces",
                "CREATE YOUR RECIPE",
                506,
                614,
                Color.WHITE
        );

        GameApp.endSpriteRendering();
    }

    // --------------------------------
    // SUBMIT RECIPE BUTTON
    // --------------------------------

    public void drawSubmitButton() {

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0.16f, 0.055f, 0.18f, 1f);
        shapeRenderer.rect(510, 65, 260, 75);

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(0.95f, 0.60f, 0.80f, 1f);
        shapeRenderer.rect(510, 65, 260, 75);

        shapeRenderer.setColor(0.65f, 0.32f, 0.58f, 1f);
        shapeRenderer.rect(517, 72, 246, 61);

        shapeRenderer.setColor(1f, 0.72f, 0.88f, 1f);

        // Left decorative diamond
        shapeRenderer.line(530, 102, 538, 110);
        shapeRenderer.line(538, 110, 546, 102);
        shapeRenderer.line(546, 102, 538, 94);
        shapeRenderer.line(538, 94, 530, 102);

        // Right decorative diamond
        shapeRenderer.line(734, 102, 742, 110);
        shapeRenderer.line(742, 110, 750, 102);
        shapeRenderer.line(750, 102, 742, 94);
        shapeRenderer.line(742, 94, 734, 102);

        shapeRenderer.end();

        GameApp.startSpriteRendering();

        // Shorter text so it fits comfortably
        GameApp.drawText(
                "Fraunces",
                "SUBMIT",
                592,
                94,
                Color.WHITE
        );

        GameApp.endSpriteRendering();
    }

    // --------------------------------
    // FINISHED MEAL REVEAL
    // --------------------------------

    public void drawMealReveal(String mealName) {

        // Advance the animation
        revealTime += Gdx.graphics.getDeltaTime();

        float progress = Math.min(revealTime / 1.2f, 1f);

        // Food image grows into position
        float imageSize = 120f * (0.65f + 0.35f * progress);

        float imageX = 640 - imageSize;
        float imageY = 350 - imageSize / 2f;

        float pulse = (float) Math.sin(revealTime * 3f);

        // --------------------------------
        // PANEL AND MAGICAL GLOW
        // --------------------------------

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Reveal panel
        shapeRenderer.setColor(0.12f, 0.045f, 0.14f, 0.97f);
        shapeRenderer.rect(390, 155, 500, 390);

        // Large glowing circles behind the food
        shapeRenderer.setColor(0.45f, 0.12f, 0.48f, 0.20f);
        shapeRenderer.circle(640, 350, 155 + pulse * 8);

        shapeRenderer.setColor(0.75f, 0.20f, 0.55f, 0.20f);
        shapeRenderer.circle(640, 350, 125 + pulse * 6);

        shapeRenderer.setColor(0.95f, 0.45f, 0.75f, 0.16f);
        shapeRenderer.circle(640, 350, 95 + pulse * 4);

        // Floating magical particles
        for (int i = 0; i < 32; i++) {

            float angle = (float) (i * Math.PI * 2 / 32)
                    + revealTime * 0.8f;

            float distance = 105 + (float) Math.sin(
                    revealTime * 2 + i
            ) * 30;

            float particleX = 640
                    + (float) Math.cos(angle) * distance;

            float particleY = 350
                    + (float) Math.sin(angle) * distance;

            float particleSize = 2.5f
                    + (float) Math.abs(Math.sin(revealTime * 3 + i)) * 3f;

            shapeRenderer.setColor(
                    1f,
                    0.55f + (i % 3) * 0.12f,
                    0.85f,
                    0.85f
            );

            shapeRenderer.circle(
                    particleX,
                    particleY,
                    particleSize
            );
        }

        shapeRenderer.end();

        // --------------------------------
        // GLOWING FRAME
        // --------------------------------

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(0.95f, 0.60f, 0.80f, 1f);
        shapeRenderer.rect(390, 155, 500, 390);

        shapeRenderer.setColor(0.65f, 0.32f, 0.58f, 1f);
        shapeRenderer.rect(400, 165, 480, 370);

        shapeRenderer.setColor(1f, 0.72f, 0.88f, 1f);

        shapeRenderer.line(425, 485, 855, 485);
        shapeRenderer.line(425, 190, 855, 190);

        shapeRenderer.end();

        // --------------------------------
        // FOOD IMAGE AND TEXT
        // --------------------------------

        String textureKey = getMealTexture(mealName);


        GameApp.startSpriteRendering();

        // Reveal heading
        GameApp.drawText(
                "Fraunces",
                "YOU MADE...",
                550,
                505,
                new Color(1f, 0.85f, 0.95f, progress)
        );

        // Finished meal image
        // Finished complete meal table image
        if (textureKey != null) {

            GameApp.drawTexture(
                    textureKey,
                    imageX,
                    imageY,
                    imageSize * 2,
                    imageSize
            );
        }

        // Meal name
        GameApp.drawText(
                "Fraunces",
                mealName,
                490,
                200,
                new Color(1f, 0.91f, 0.97f, progress)
        );

        GameApp.endSpriteRendering();
    }

    private String getTableTexture(String mealName) {

        if (mealName == null) {
            return null;
        }

        switch (mealName) {

            // ITALIAN MEAL
            case "Tomato Bruschetta":
            case "Spaghetti Bolognese":
            case "Homemade Lemonade":
                return "table_1";

            // CHICKEN MEAL
            case "Chicken Wings":
            case "Roast Chicken Dinner":
            case "Chocolate Brownie":
                return "table_2";

            // AMERICAN MEAL
            case "Loaded Potato Skins":
            case "Cheeseburger":
            case "Strawberry Cheesecake":
                return "table_3";

            // FANCY MEAL
            case "Shrimp Cocktail":
            case "Grilled Salmon":
            case "Chocolate Lava Cake":
                return "table_4";

            default:
                return null;
        }
    }

    // --------------------------------
    // MATCH MEAL TO TEXTURE
    // --------------------------------

    private String getMealTexture(String mealName) {

        if (mealName == null) {
            return null;
        }

        switch (mealName) {

            // ITALIAN MEALS
            case "Tomato Bruschetta":
                return "tomato_bruschetta";

            case "Spaghetti Bolognese":
                return "spaghetti_bolognese";

            case "Homemade Lemonade":
                return "homemade_lemonade";

            // CHICKEN MEALS
            case "Chicken Wings":
                return "chicken_wings";

            case "Roast Chicken Dinner":
                return "roast_chicken_dinner";

            case "Chocolate Brownie":
                return "chocolate_brownie";

            // AMERICAN MEALS
            case "Loaded Potato Skins":
                return "loaded_potato_skins";

            case "Cheeseburger":
                return "cheeseburger";

            case "Strawberry Cheesecake":
                return "strawberry_cheesecake";

            // FANCY MEALS
            case "Shrimp Cocktail":
                return "shrimp_cocktail";

            case "Grilled Salmon":
                return "grilled_salmon";

            case "Chocolate Lava Cake":
                return "chocolate_lava_cake";

            default:
                return null;
        }
    }
    public void drawFinalTableReveal(String menuName) {

        revealTime += Gdx.graphics.getDeltaTime();

        float progress = Math.min(revealTime / 1.2f, 1f);

        String textureKey = getFinalTableTexture(menuName);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(0.12f, 0.045f, 0.14f, 0.97f);
        shapeRenderer.rect(350, 125, 580, 470);

        shapeRenderer.setColor(0.45f, 0.12f, 0.48f, 0.20f);
        shapeRenderer.circle(640, 355, 190);

        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        shapeRenderer.setColor(0.95f, 0.60f, 0.80f, 1f);
        shapeRenderer.rect(350, 125, 580, 470);

        shapeRenderer.setColor(0.65f, 0.32f, 0.58f, 1f);
        shapeRenderer.rect(360, 135, 560, 450);

        shapeRenderer.end();

        GameApp.startSpriteRendering();

        GameApp.drawText(
                "Fraunces",
                "YOUR COMPLETE MENU!",
                510,
                550,
                new Color(1f, 0.85f, 0.95f, progress)
        );

        if (textureKey != null) {
            GameApp.drawTexture(
                    textureKey,
                    390,
                    220,
                    500,
                    280
            );
        }

        GameApp.drawText(
                "Fraunces",
                menuName,
                520,
                175,
                new Color(1f, 0.91f, 0.97f, progress)
        );

        GameApp.endSpriteRendering();
    }

    private String getFinalTableTexture(String menuName) {

        if (menuName == null) {
            return null;
        }

        switch (menuName) {
            case "Italian Meal":
                return "table_1";

            case "Chicken Dinner":
                return "table_2";

            case "American Dinner":
                return "table_3";

            case "Fancy Dinner":
                return "table_4";

            default:
                return null;
        }
    }

    // --------------------------------
    // DISPOSE
    // --------------------------------

    public void dispose() {

        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }
    public void resetReveal() {
        revealTime = 0f;
    }
}