
package nl.saxion.game.eclosion.minigames.kitchen;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;
import nl.saxion.gameapp.GameApp;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.graphics.Color;

public class KitchenMinigame  {
    // INGREDIENT COLLECTION ANIMATION
    private String animatingIngredient = "";
    private float collectionAnimationTime = 0f;

    private static final float COLLECTION_ANIMATION_DURATION = 1.5f;

    private ShapeRenderer sparkleRenderer;
    // Load the minigame kitchen image
    // Stores information about each food icon
    public static class IngredientIcon {
        String name;
        String textureKey;
        Rectangle bounds;

        IngredientIcon(String name, String textureKey, float x, float y) {
            this.name = name;
            this.textureKey = textureKey;
            this.bounds = new Rectangle(x, y, 48, 48);
        }
    }

    // All 33 food icons
    private final List<IngredientIcon> pantryIngredients = new ArrayList<>();

    public void createPantryIngredients() {
        pantryIngredients.clear();

        pantryIngredients.add(new IngredientIcon("Asparagus", "asparagus", 95, 245));
        pantryIngredients.add(new IngredientIcon("Bacon", "bacon", 60, 315));
        pantryIngredients.add(new IngredientIcon("Basil", "basil", 140, 245));
        pantryIngredients.add(new IngredientIcon("Biscuits", "biscuits", 180, 590));
        pantryIngredients.add(new IngredientIcon("Bread", "bread", 125, 590));
        pantryIngredients.add(new IngredientIcon("Burger Bun", "burger_bun", 70, 590));

        pantryIngredients.add(new IngredientIcon("Butter", "butter", 140, 175));
        pantryIngredients.add(new IngredientIcon("Carrot", "carrot", 185, 245));
        pantryIngredients.add(new IngredientIcon("Cheese", "cheese", 140, 110));
        pantryIngredients.add(new IngredientIcon("Chicken", "chicken", 140, 315));
        pantryIngredients.add(new IngredientIcon("Chicken Wings", "chicken_wings_ingredient", 95, 315));
        pantryIngredients.add(new IngredientIcon("Chocolate", "chocolate", 253, 60));

        pantryIngredients.add(new IngredientIcon("Cream Cheese", "cream_cheese", 95, 110));
        pantryIngredients.add(new IngredientIcon("Eggs", "eggs", 60, 110));
        pantryIngredients.add(new IngredientIcon("Flour", "flour", 1115, 590));
        pantryIngredients.add(new IngredientIcon("Garlic", "garlic", 125, 485));
        pantryIngredients.add(new IngredientIcon("Ice", "ice", 240, 163));
        pantryIngredients.add(new IngredientIcon("Lemons", "lemons", 245, 280));

        pantryIngredients.add(new IngredientIcon("Lettuce", "lettuce", 60, 245));
        pantryIngredients.add(new IngredientIcon("Mayonnaise", "mayonnaise", 235, 590));
        pantryIngredients.add(new IngredientIcon("Minced Beef", "minced_beef", 185, 315));
        pantryIngredients.add(new IngredientIcon("Onion", "onions", 70, 485));
        pantryIngredients.add(new IngredientIcon("Paprika", "paprika", 295, 153));
        pantryIngredients.add(new IngredientIcon("Potatoes", "potatoes", 1060, 590));

        pantryIngredients.add(new IngredientIcon("Salmon", "salmon", 60, 175));
        pantryIngredients.add(new IngredientIcon("Shrimp", "shrimp", 95, 175));
        pantryIngredients.add(new IngredientIcon("Sour Cream", "sour_cream", 185, 175));
        pantryIngredients.add(new IngredientIcon("Spaghetti", "spaghetti", 1170, 590));
        pantryIngredients.add(new IngredientIcon("Strawberries", "strawberries", 165, 55));
        pantryIngredients.add(new IngredientIcon("Sugar", "sugar", 180, 485));

        pantryIngredients.add(new IngredientIcon("Tomatoes", "tomatoes", 60, 55));
        pantryIngredients.add(new IngredientIcon("Tomato sauce", "tomato_sauce", 235, 485));
        pantryIngredients.add(new IngredientIcon("Water", "water", 185, 110));
    }

    public List<IngredientIcon> getPantryIngredients() {
        return pantryIngredients;
    }
    public void create() {
        GameApp.addTexture(
                "kitchen_gameplay",
                "textures/KitchenGamePlayImages/kitchen_gameplay.png"
        );

        // Load all 33 ingredient textures
        GameApp.addTexture("asparagus", "textures/KitchenGamePlayImages/food_icons/Asparagus.png");
        GameApp.addTexture("bacon", "textures/KitchenGamePlayImages/food_icons/Bacon.png");
        GameApp.addTexture("basil", "textures/KitchenGamePlayImages/food_icons/Basil.png");
        GameApp.addTexture("biscuits", "textures/KitchenGamePlayImages/food_icons/Biscuits.png");
        GameApp.addTexture("bread", "textures/KitchenGamePlayImages/food_icons/bread.png");
        GameApp.addTexture("burger_bun", "textures/KitchenGamePlayImages/food_icons/Burger_Bun.png");
        GameApp.addTexture("butter", "textures/KitchenGamePlayImages/food_icons/butter.png");
        GameApp.addTexture("carrot", "textures/KitchenGamePlayImages/food_icons/Carrot.png");
        GameApp.addTexture("cheese", "textures/KitchenGamePlayImages/food_icons/cheese.png");
        GameApp.addTexture("chicken", "textures/KitchenGamePlayImages/food_icons/chicken.png");
        GameApp.addTexture("chicken_wings_ingredient", "textures/KitchenGamePlayImages/food_icons/Chicken_Wings.png");
        GameApp.addTexture("chocolate", "textures/KitchenGamePlayImages/food_icons/Chocolate.png");
        GameApp.addTexture("cream_cheese", "textures/KitchenGamePlayImages/food_icons/Cream_Cheese.png");
        GameApp.addTexture("eggs", "textures/KitchenGamePlayImages/food_icons/Eggs.png");
        GameApp.addTexture("flour", "textures/KitchenGamePlayImages/food_icons/Flour.png");
        GameApp.addTexture("garlic", "textures/KitchenGamePlayImages/food_icons/garlic.png");
        GameApp.addTexture("ice", "textures/KitchenGamePlayImages/food_icons/Ice.png");
        GameApp.addTexture("lemons", "textures/KitchenGamePlayImages/food_icons/Lemons.png");
        GameApp.addTexture("lettuce", "textures/KitchenGamePlayImages/food_icons/Lettuce.png");
        GameApp.addTexture("mayonnaise", "textures/KitchenGamePlayImages/food_icons/Mayonnaise.png");
        GameApp.addTexture("minced_beef", "textures/KitchenGamePlayImages/food_icons/Minced_Beef.png");
        GameApp.addTexture("onions", "textures/KitchenGamePlayImages/food_icons/onions.png");
        GameApp.addTexture("paprika", "textures/KitchenGamePlayImages/food_icons/Paprika.png");
        GameApp.addTexture("potatoes", "textures/KitchenGamePlayImages/food_icons/Potatoes.png");
        GameApp.addTexture("salmon", "textures/KitchenGamePlayImages/food_icons/Salmon.png");
        GameApp.addTexture("shrimp", "textures/KitchenGamePlayImages/food_icons/Shrimp.png");
        GameApp.addTexture("sour_cream", "textures/KitchenGamePlayImages/food_icons/Sour_Cream.png");
        GameApp.addTexture("spaghetti", "textures/KitchenGamePlayImages/food_icons/Spaghetti.png");
        GameApp.addTexture("strawberries", "textures/KitchenGamePlayImages/food_icons/Strawberries.png");
        GameApp.addTexture("sugar", "textures/KitchenGamePlayImages/food_icons/Sugar.png");
        GameApp.addTexture("tomatoes", "textures/KitchenGamePlayImages/food_icons/Tomatoes.png");
        GameApp.addTexture("tomato_sauce", "textures/KitchenGamePlayImages/food_icons/tomato_sauce.png");
        GameApp.addTexture("water", "textures/KitchenGamePlayImages/food_icons/Water.png");

        sparkleRenderer = new ShapeRenderer();

        sparkleRenderer.setProjectionMatrix(
                new Matrix4().setToOrtho2D(0, 0, 1280, 720)
        );
    }

    // Draw the minigame kitchen background
    public void drawBackground() {

        GameApp.startSpriteRendering();

        GameApp.drawTexture(
                "kitchen_gameplay",
                0,
                0,
                1280,
                720
        );

        GameApp.endSpriteRendering();
    }
    public void drawCookingBackground() {
        GameApp.startSpriteRendering();

        GameApp.drawTexture("cooking_background", 0, 0, 1280, 720);

        GameApp.endSpriteRendering();
    }

    // Draw the food icons and the ingredients already collected.
    public void drawIngredientSprites(
            RecipeGame recipeGame,
            String animatingIngredient
    ) {
        GameApp.startSpriteRendering();

        List<String> collected =
                recipeGame.getCollectedIngredients();

        // Draw ingredients that have not been collected.
        for (IngredientIcon ingredient : pantryIngredients) {

            if (!collected.contains(ingredient.name)) {

                GameApp.drawTexture(
                        ingredient.textureKey,
                        ingredient.bounds.x,
                        ingredient.bounds.y,
                        ingredient.bounds.width,
                        ingredient.bounds.height
                );
            }
        }

        // Draw collected ingredients on the counter.
        for (int i = 0; i < collected.size(); i++) {

            String ingredientName = collected.get(i);

            if (ingredientName.equals(animatingIngredient)) {
                continue;
            }

            IngredientIcon ingredient =
                    getIngredientIcon(ingredientName);

            if (ingredient != null) {

                float counterX = 520 + (i * 65);
                float counterY = 230;

                GameApp.drawTexture(
                        ingredient.textureKey,
                        counterX,
                        counterY,
                        55,
                        55
                );
            }
        }

        GameApp.endSpriteRendering();
    }

    // Check whether the player tapped a correct ingredient.
    public IngredientIcon handleIngredientClick(
            float x,
            float y,
            RecipeGame recipeGame
    ) {

        for (IngredientIcon ingredient : pantryIngredients) {

            if (ingredient.bounds.contains(x, y)) {

                boolean correct =
                        recipeGame.trySelectIngredient(ingredient.name);

                if (correct) {

                    GameApp.playSound("sfx_correct");
                    GameApp.playSound("sfx_collect");

                    return ingredient;

                } else {

                    GameApp.playSound("sfx_wrong");
                    return null;
                }
            }
        }

        return null;
    }

    // Find an ingredient by its name.
    public IngredientIcon getIngredientIcon(String name) {

        for (IngredientIcon ingredient : pantryIngredients) {

            if (ingredient.name.equalsIgnoreCase(name)) {
                return ingredient;
            }
        }

        return null;
    }

    public void startCollectionAnimation(IngredientIcon ingredient) {
        if (ingredient == null) {
            return;
        }

        animatingIngredient = ingredient.name;
        collectionAnimationTime = 0f;
    }

    public String getAnimatingIngredient() {
        return animatingIngredient;
    }

    // Returns true when the animation finishes.
    public boolean updateCollectionAnimation(float delta) {

        if (animatingIngredient.isEmpty()) {
            return false;
        }

        collectionAnimationTime += delta;

        if (collectionAnimationTime >= COLLECTION_ANIMATION_DURATION) {
            animatingIngredient = "";
            collectionAnimationTime = 0f;
            return true;
        }

        return false;
    }

    public void drawCollectionAnimation(RecipeGame recipeGame) {

        if (animatingIngredient.isEmpty()) {
            return;
        }

        IngredientIcon ingredient = getIngredientIcon(animatingIngredient);

        if (ingredient == null) {
            return;
        }

        float progress = Math.min(
                collectionAnimationTime / COLLECTION_ANIMATION_DURATION,
                1f
        );

        float startX = ingredient.bounds.x;
        float startY = ingredient.bounds.y;

        float startSize = Math.max(
                ingredient.bounds.width,
                ingredient.bounds.height
        );

        int ingredientIndex =
                recipeGame.getCollectedIngredients().size() - 1;

        float targetX = 520f + ingredientIndex * 65f;
        float targetY = 230f;

        float x = startX + (targetX - startX) * progress;
        float y = startY + (targetY - startY) * progress;

        float size = startSize - ((startSize - 55f) * progress);

        GameApp.startSpriteRendering();

        GameApp.drawTexture(
                ingredient.textureKey,
                x,
                y,
                size,
                size
        );

        GameApp.endSpriteRendering();

        // Ingredient banner
        sparkleRenderer.begin(ShapeRenderer.ShapeType.Filled);

        sparkleRenderer.setColor(0.20f, 0.08f, 0.22f, 0.95f);
        sparkleRenderer.rect(520, y - 55, 240, 32);

        sparkleRenderer.end();

        // Banner border and decorative ends
        sparkleRenderer.begin(ShapeRenderer.ShapeType.Line);

        sparkleRenderer.setColor(0.85f, 0.48f, 0.72f, 1f);

        sparkleRenderer.rect(520, y - 55, 240, 32);

        sparkleRenderer.line(520, y - 55, 508, y - 49);
        sparkleRenderer.line(508, y - 49, 520, y - 39);

        sparkleRenderer.line(760, y - 55, 772, y - 49);
        sparkleRenderer.line(772, y - 49, 760, y - 39);

        sparkleRenderer.end();

        // Ingredient name
        float textWidth = animatingIngredient.length() * 14f;
        float textX = 640f - textWidth / 2f;

        GameApp.startSpriteRendering();

        GameApp.drawText(
                "Zeyada",
                animatingIngredient.toUpperCase(),
                textX,
                y - 48f,
                Color.WHITE
        );

        GameApp.endSpriteRendering();

        drawSparkles();
    }

    private void drawSparkles() {

        if (sparkleRenderer == null || animatingIngredient.isEmpty()) {
            return;
        }

        float pulse = 0.5f + 0.5f *
                MathUtils.sin(collectionAnimationTime * 12f);

        float radius = 5f + pulse * 9f;

        sparkleRenderer.begin(ShapeRenderer.ShapeType.Line);

        sparkleRenderer.setColor(
                0.98f,
                0.48f,
                0.78f,
                0.5f + pulse * 0.5f
        );

        drawSparkle(560, 445, radius);
        drawSparkle(720, 445, radius);
        drawSparkle(555, 345, radius);
        drawSparkle(725, 345, radius);
        drawSparkle(640, 480, radius);

        sparkleRenderer.end();
    }

    private void drawSparkle(float x, float y, float radius) {

        sparkleRenderer.line(
                x - radius, y,
                x + radius, y
        );

        sparkleRenderer.line(
                x, y - radius,
                x, y + radius
        );

        sparkleRenderer.line(
                x - radius * 0.6f,
                y - radius * 0.6f,
                x + radius * 0.6f,
                y + radius * 0.6f
        );

        sparkleRenderer.line(
                x - radius * 0.6f,
                y + radius * 0.6f,
                x + radius * 0.6f,
                y - radius * 0.6f
        );
    }
    public void dispose() {
        if (sparkleRenderer != null) {
            sparkleRenderer.dispose();
            sparkleRenderer = null;
        }
    }
    public void resetCollectionAnimation() {
        animatingIngredient = "";
        collectionAnimationTime = 0f;
    }

}

