
package nl.saxion.game.eclosion.minigames.kitchen;
import java.util.ArrayList;
import java.util.ArrayList;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.math.Rectangle;

import java.util.List;

import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.explore.AgehaWalker;
import nl.saxion.game.eclosion.explore.CollisionMap;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.FootShadow;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;
import java.util.ArrayList;

/**
 * MINIGAME 4 - the kitchen (Chidera): a quiz-based cooking game.
 * Ageha walks around the kitchen with the team's walking engine (AgehaWalker + CollisionMap, see README,
 * "Using the mechanics in your own screen"). E at the cooker starts the game. Esc while walking: back to the main hall.
 */
public class KitchenScreen extends ScalableGameScreen {

    private final CookingBoardUI cookingBoardUI = new CookingBoardUI();

    // PLAYER (the team's walking engine)
    private static final float AGEHA_HEIGHT = 100;            // his height on screen in this kitchen
    private final AgehaWalker ageha = new AgehaWalker(AGEHA_HEIGHT);
    private final CollisionMap map = new CollisionMap();
    private boolean wasWalkingFreely = false;                 // Esc only leaves if he was already walking last frame
    private static boolean assetsLoaded = false;              // pictures, fonts and sounds are loaded once

    // KITCHEN WALKABLE AREA
    private final Rectangle kitchenFloor =
            new Rectangle(190, 98, 945, 340);

    private final Rectangle[] kitchenWalkableAreas = {
            kitchenFloor
    };

    // KITCHEN OBSTACLES
    private final Rectangle fridge =
            new Rectangle(276, 379, 105, 213);

    private final Rectangle shelves =
            new Rectangle(408, 512, 96, 80);

    private final Rectangle kitchenCounter =
            new Rectangle(387, 371, 557, 114);

    private final Rectangle cupboard =
            new Rectangle(956, 374, 127, 232);

    private final Rectangle plant =
            new Rectangle(1067, 317, 45, 111);

    private final Rectangle sideTable =
            new Rectangle(160, 195, 100, 145);

    private final Rectangle trash =
            new Rectangle(176, 142, 50, 70);

    private final Rectangle diningTable =
            new Rectangle(504, 186, 296, 138);

    private final Rectangle[] kitchenObstacles = {
            fridge,
            shelves,
            kitchenCounter,
            cupboard,
            plant,
            sideTable,
            trash,
            diningTable
    };

    // COOKER INTERACTION
    private final Rectangle cookerBounds =
            new Rectangle(540, 330, 110, 65);

    // COOKING BOARD SETTINGS
    private static final float SLOT_WIDTH = 170f;
    private static final float SLOT_HEIGHT = 150f;
    private static final float SLOT_GAP = 25f;
    private static final float SLOT_Y = 390f;

    private static final float INGREDIENT_SIZE = 75f;
    private static final float INGREDIENT_GAP = 45f;
    private static final float INGREDIENT_Y = 270f;

    // STATES
    private boolean showInteractionPrompt = false;
    private boolean showInstructions = false;
    private boolean gameStarted = false;
    private boolean recipeRiddleActive = false;
    private boolean cookingPhase = false;
    private boolean mealRevealed = false;
    private boolean fullCourseRevealed = false;

    private String cookingFeedback = "";

    private int draggedIngredientIndex = -1;
    private int selectedSlotIndex = -1;

    private float mouseX;
    private float mouseY;

    private boolean draggingIngredient = false;
    private boolean draggingSlot = false;

    private boolean showCookingInstructions = false;
    private boolean pendingCookingInstructions = false;

    // RECIPE GAME
    private final RecipeGame recipeGame = new RecipeGame();
    private final CookingGame cookingGame = new CookingGame();



    // KITCHEN MINIGAME
    private final KitchenMinigame kitchenMinigame =
            new KitchenMinigame();

    // INSTRUCTION PANEL
    private final RecipeInstructionPanel instructionPanel =
            new RecipeInstructionPanel();

    private ShapeRenderer sparkleRenderer;

    // INPUT
    private InputProcessor previousInputProcessor;
    private InputMultiplexer inputMultiplexer;

    private InputAdapter riddleInputProcessor;
    private InputAdapter cookingInputProcessor;

    // FRIDGE
    private static class IngredientIcon {
        String name;
        String textureKey;
        Rectangle bounds;

        IngredientIcon(String name, String textureKey, float x, float y) {
            this.name = name;
            this.textureKey = textureKey;
            this.bounds = new Rectangle(x, y, 48, 48);
        }
    }

    private final List<IngredientIcon> pantryIngredients = new ArrayList<>();

    private void createPantryIngredients() {
        pantryIngredients.clear();

        // First row
        pantryIngredients.add(new IngredientIcon("Asparagus", "asparagus", 95, 245));
        pantryIngredients.add(new IngredientIcon("Bacon", "bacon", 60, 315));
        pantryIngredients.add(new IngredientIcon("Basil", "basil", 140, 245));
        pantryIngredients.add(new IngredientIcon("Biscuits", "biscuits", 180, 590));
        pantryIngredients.add(new IngredientIcon("Bread", "bread", 125, 590));
        pantryIngredients.add(new IngredientIcon("Burger Bun", "burger_bun", 70, 590));

        // Second row
        pantryIngredients.add(new IngredientIcon("Butter", "butter", 140, 175));
        pantryIngredients.add(new IngredientIcon("Carrot", "carrot", 185, 245));
        pantryIngredients.add(new IngredientIcon("Cheese", "cheese", 140, 110));
        pantryIngredients.add(new IngredientIcon("Chicken", "chicken", 140, 315));
        pantryIngredients.add(new IngredientIcon("Chicken Wings Ingredient", "chicken_wings_ingredient", 95, 315));
        pantryIngredients.add(new IngredientIcon("Chocolate", "chocolate", 253, 60));

        // Third row
        pantryIngredients.add(new IngredientIcon("Cream Cheese", "cream_cheese", 95, 110));
        pantryIngredients.add(new IngredientIcon("Eggs", "eggs", 60, 110));
        pantryIngredients.add(new IngredientIcon("Flour", "flour", 1115, 590));
        pantryIngredients.add(new IngredientIcon("Garlic", "garlic", 125, 485));
        pantryIngredients.add(new IngredientIcon("Ice", "ice", 240, 163));
        pantryIngredients.add(new IngredientIcon("Lemons", "lemons", 245, 280));

        // Fourth row
        pantryIngredients.add(new IngredientIcon("Lettuce", "lettuce", 60, 245));
        pantryIngredients.add(new IngredientIcon("Mayonnaise", "mayonnaise", 235, 590));
        pantryIngredients.add(new IngredientIcon("Minced Beef", "minced_beef", 185, 315));
        pantryIngredients.add(new IngredientIcon("Onion", "onions", 70, 485));
        pantryIngredients.add(new IngredientIcon("Paprika", "paprika", 295, 153));
        pantryIngredients.add(new IngredientIcon("Potatoes", "potatoes", 1060, 590));

        // Fifth row
        pantryIngredients.add(new IngredientIcon("Salmon", "salmon", 60, 175));
        pantryIngredients.add(new IngredientIcon("Shrimp", "shrimp", 95, 175));
        pantryIngredients.add(new IngredientIcon("Sour Cream", "sour_cream", 185, 175));
        pantryIngredients.add(new IngredientIcon("Spaghetti", "spaghetti", 1170, 590));
        pantryIngredients.add(new IngredientIcon("Strawberries", "strawberries", 165, 55));
        pantryIngredients.add(new IngredientIcon("Sugar", "sugar", 180, 485));

        // Sixth row
        pantryIngredients.add(new IngredientIcon("Tomatoes", "tomatoes", 60, 55));
        pantryIngredients.add(new IngredientIcon("Tomato sauce", "tomato_sauce", 235, 485));
        pantryIngredients.add(new IngredientIcon("Water", "water", 185, 110));

        // ITALIAN MEALS
        GameApp.addTexture("tomato_bruschetta", "textures/KitchenGamePlayImages/food_dishes/Tomato_Bruschetta.png");
        GameApp.addTexture("spaghetti_bolognese", "textures/KitchenGamePlayImages/food_dishes/Spaghetti_Bolognese.png");
        GameApp.addTexture("homemade_lemonade", "textures/KitchenGamePlayImages/food_dishes/Homemade_Lemonade.png");

// CHICKEN MEALS
        GameApp.addTexture("chicken_wings", "textures/KitchenGamePlayImages/food_dishes/Chicken_Wings.png");
        GameApp.addTexture("roast_chicken_dinner", "textures/KitchenGamePlayImages/food_dishes/Roast_Chicken_Dinner.png");
        GameApp.addTexture("chocolate_brownie", "textures/KitchenGamePlayImages/food_dishes/Chocolate_Brownie.png");

// AMERICAN MEALS
        GameApp.addTexture("loaded_potato_skins", "textures/KitchenGamePlayImages/food_dishes/Loaded_Potato_Skins.png");
        GameApp.addTexture("cheeseburger", "textures/KitchenGamePlayImages/food_dishes/Cheeseburger.png");
        GameApp.addTexture("strawberry_cheesecake", "textures/KitchenGamePlayImages/food_dishes/Strawberry_Cheesecake.png");

// FANCY MEALS
        GameApp.addTexture("shrimp_cocktail", "textures/KitchenGamePlayImages/food_dishes/Shrimp_Cocktail.png");
        GameApp.addTexture("grilled_salmon", "textures/KitchenGamePlayImages/food_dishes/Grilled_Salmon.png");
        GameApp.addTexture("chocolate_lava_cake", "textures/KitchenGamePlayImages/food_dishes/Chocolate_Lava_Cake.png");
    }

    public KitchenScreen() {
        super(1280, 720);
        // where he may walk, and what he can't walk through (the same rectangles as before)
        map.floor = kitchenFloor;
        for (Rectangle obstacle : kitchenObstacles) {
            map.solids.add(obstacle);
        }
    }

    /** True when Ageha stands close enough to the cooker to use it. */
    private boolean nearCooker() {
        Rectangle feet = ageha.feetBox();
        Rectangle reach = new Rectangle(feet.x - 30, feet.y - 10, feet.width + 60, feet.height + 50);
        return reach.overlaps(cookerBounds);
    }

    /** Back to the main hall (like the other minigames). */
    private void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen("MainHallScreen");
    }


    @Override
    public void show() {
        createPantryIngredients();
        ageha.loadSprites();
        Sfx.load();                                           // his footsteps
        ageha.placeFeetAt(640, 130, "up");                    // at the bottom of the kitchen, facing the counter
        wasWalkingFreely = false;

        if (!assetsLoaded) {                                  // the rest is loaded only the first time
            assetsLoaded = true;


            // CREATE PANEL RESOURCES
            instructionPanel.create();
            kitchenMinigame.create();
            kitchenMinigame.createPantryIngredients();
            cookingBoardUI.create();

            sparkleRenderer = new ShapeRenderer();

            sparkleRenderer.setProjectionMatrix(
                    new com.badlogic.gdx.math.Matrix4()
                            .setToOrtho2D(0, 0, 1280, 720)
            );

            // LOAD AGEHA TEXTURES
            GameApp.addTexture(
                    "ageha_down_idle",
                    "textures/Ageha_move/ageha_down_idle.png"
            );

            GameApp.addTexture(
                    "ageha_down_a",
                    "textures/Ageha_move/ageha_down_a.png"
            );

            GameApp.addTexture(
                    "ageha_down_b",
                    "textures/Ageha_move/ageha_down_b.png"
            );

            GameApp.addTexture(
                    "ageha_up_idle",
                    "textures/Ageha_move/ageha_up_idle.png"
            );

            GameApp.addTexture(
                    "ageha_up_a",
                    "textures/Ageha_move/ageha_up_a.png"
            );

            GameApp.addTexture(
                    "ageha_up_b",
                    "textures/Ageha_move/ageha_up_b.png"
            );

            GameApp.addTexture(
                    "ageha_left_idle",
                    "textures/Ageha_move/ageha_left_idle.png"
            );

            GameApp.addTexture(
                    "ageha_left_a",
                    "textures/Ageha_move/ageha_left_a.png"
            );

            GameApp.addTexture(
                    "ageha_left_b",
                    "textures/Ageha_move/ageha_left_b.png"
            );

            GameApp.addTexture(
                    "ageha_right_idle",
                    "textures/Ageha_move/ageha_right_idle.png"
            );

            GameApp.addTexture(
                    "ageha_right_a",
                    "textures/Ageha_move/ageha_right_a.png"
            );

            GameApp.addTexture(
                    "ageha_right_b",
                    "textures/Ageha_move/ageha_right_b.png"
            );

            // LOAD KITCHEN BACKGROUND
            GameApp.addTexture(
                    "kitchen",
                    "textures/backgrounds/kitchen.png"
            );

            GameApp.addTexture(
                    "cooking_background",
                    "textures/KitchenGamePlayImages/cooking_background.png"
            );

            // LOAD FONTS
            GameApp.addFont(
                    "DotGothic",
                    "fonts/DotGothic16-Regular.ttf",
                    17
            );

            GameApp.addFont(
                    "GrenzeGotisch",
                    "fonts/GrenzeGotisch.ttf",
                    24
            );

            GameApp.addFont(
                    "Fraunces",
                    "fonts/Fraunces_72pt-Bold.ttf",
                    24
            );

            GameApp.addFont(
                    "Satisfy",
                    "fonts/Satisfy-Regular.ttf",
                    24
            );

            GameApp.addFont(
                    "Zeyada",
                    "fonts/Zeyada-Regular.ttf",
                    24
            );

            GameApp.addFont(
                    "Fraunces2",
                    "fonts/Fraunces_72pt_Soft-SemiBoldItalic.ttf",
                    22
            );

            // LOAD GAME TEXTURES
            GameApp.addTexture(
                    "cutting_board",
                    "textures/KitchenGamePlayImages/cutting_board.png"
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

            GameApp.addSound("sfx_ui_open",   "audio/sfx/ui_open.wav");
            GameApp.addSound("sfx_ui_start",  "audio/sfx/ui_start.wav");
            GameApp.addSound("sfx_correct",   "audio/sfx/ingredient_correct.wav");
            GameApp.addSound("sfx_wrong",     "audio/sfx/ingredient_wrong.wav");
            GameApp.addSound("sfx_collect",   "audio/sfx/collect.wav");
            GameApp.addSound("sfx_pickup",    "audio/sfx/pickup.wav");
            GameApp.addSound("sfx_place",     "audio/sfx/place.wav");
            GameApp.addSound("sfx_swap",      "audio/sfx/swap.wav");
            GameApp.addSound("sfx_submit",    "audio/sfx/submit_click.wav");
            GameApp.addSound("sfx_order_bad", "audio/sfx/order_wrong.wav");
            GameApp.addSound("sfx_reveal",    "audio/sfx/meal_reveal.wav");
            GameApp.addSound("sfx_cancel",    "audio/sfx/cancel.wav");

// COMPLETE MEAL TABLES
            GameApp.addTexture("table_1",
                    "textures/KitchenGamePlayImages/food_dishes/Table_1.png");

            GameApp.addTexture("table_2",
                    "textures/KitchenGamePlayImages/food_dishes/Table_2.png");

            GameApp.addTexture("table_3",
                    "textures/KitchenGamePlayImages/food_dishes/Table_3.png");

            GameApp.addTexture("table_4",
                    "textures/KitchenGamePlayImages/food_dishes/Table_4.png");
        }

        // SET UP INPUT
        previousInputProcessor = Gdx.input.getInputProcessor();

        // RIDDLE INPUT PROCESSOR
        riddleInputProcessor = new InputAdapter() {

            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                if (!recipeRiddleActive ||
                        button != Input.Buttons.LEFT) {
                    return false;
                }

                float mouseX =
                        screenX * 1280f / Gdx.graphics.getWidth();

                float mouseY =
                        (Gdx.graphics.getHeight() - screenY)
                                * 720f / Gdx.graphics.getHeight();

                handleIngredientClick(mouseX, mouseY);

                return true;
            }


            @Override
            public boolean keyDown(int keycode) {

                // START COOKING GAME
                if (showCookingInstructions &&
                        keycode == Input.Keys.ENTER) {

                    showCookingInstructions = false;
                    cookingPhase = true;
                    GameApp.playSound("sfx_ui_start");

                    return true;
                }

                // ESCAPE THE RECIPE RIDDLE GAME
                if (keycode == Input.Keys.ESCAPE &&
                        recipeRiddleActive) {

                    recipeRiddleActive = false;
                    gameStarted = false;
                    showInstructions = false;
                    GameApp.playSound("sfx_cancel");
                    recipeGame.reset();

                    return true;
                }

                if (!recipeRiddleActive) {
                    return false;
                }

                return true;
            }
        };



// COOKING INPUT PROCESSOR
        cookingInputProcessor = new InputAdapter() {

            // KEYBOARD INPUT
            @Override
            public boolean keyDown(int keycode) {

                // CONTINUE AFTER A COURSE HAS BEEN REVEALED
                if (mealRevealed && keycode == Input.Keys.ENTER) {

                    recipeGame.advanceToNextCourse();

                    if (!recipeGame.isGameComplete()) {

                        mealRevealed = false;
                        cookingPhase = false;
                        recipeRiddleActive = true;

                        cookingFeedback = "";
                        pendingCookingInstructions = false;
                        showCookingInstructions = false;

                        draggingIngredient = false;
                        draggingSlot = false;
                        draggedIngredientIndex = -1;
                        selectedSlotIndex = -1;

                        kitchenMinigame.resetCollectionAnimation();

                        GameApp.playSound("sfx_ui_start");

                    } else {

                        mealRevealed = false;
                        cookingPhase = false;
                        recipeRiddleActive = false;

                        fullCourseRevealed = true;

                        cookingBoardUI.resetReveal();
                        cookingFeedback = "";

                        GameApp.playSound("sfx_reveal");
                    }

                    return true;
                }

// CLOSE FINAL TABLE AND GIVE REWARD
                if (fullCourseRevealed && keycode == Input.Keys.ENTER) {

                    fullCourseRevealed = false;
                    gameStarted = false;

                    cookingPhase = false;
                    recipeRiddleActive = false;

                    TimeOfDay.minigamePlayed();
                    Items.give(Items.SILVER_SPOON);

                    GameApp.playSound("sfx_ui_start");

                    return true;
                }

                // ESCAPE THE MINIGAME
                if (keycode == Input.Keys.ESCAPE && gameStarted) {

                    GameApp.playSound("sfx_cancel");

                    gameStarted = false;
                    cookingPhase = false;
                    recipeRiddleActive = false;

                    showInstructions = false;
                    showCookingInstructions = false;
                    pendingCookingInstructions = false;

                    mealRevealed = false;
                    cookingFeedback = "";

                    draggingIngredient = false;
                    draggingSlot = false;

                    draggedIngredientIndex = -1;
                    selectedSlotIndex = -1;

                    kitchenMinigame.resetCollectionAnimation();
                    recipeGame.reset();

                    return true;
                }

                return false;
            }

            // TOUCH INPUT
            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                if (!cookingPhase || button != Input.Buttons.LEFT) {
                    return false;
                }

                List<String> slots = cookingGame.getCookingSlots();

                float gameX =
                        screenX * 1280f / Gdx.graphics.getWidth();

                float gameY =
                        720f - screenY * 720f / Gdx.graphics.getHeight();

                mouseX = gameX;
                mouseY = gameY;

                int slotCount = slots.size();

                float totalWidth =
                        slotCount * SLOT_WIDTH
                                + (slotCount - 1) * SLOT_GAP;

                float startX = (1280 - totalWidth) / 2f;

                // CHECK FILLED SLOTS
                for (int i = 0; i < slotCount; i++) {

                    float slotX =
                            startX + i * (SLOT_WIDTH + SLOT_GAP);

                    if (slots.get(i) != null
                            && gameX >= slotX
                            && gameX <= slotX + SLOT_WIDTH
                            && gameY >= SLOT_Y
                            && gameY <= SLOT_Y + SLOT_HEIGHT) {

                        selectedSlotIndex = i;
                        draggingSlot = true;

                        GameApp.playSound("sfx_pickup");
                        return true;
                    }
                }

                // CHECK INGREDIENTS
                List<String> ingredients = cookingGame.getIngredients();

                float ingredientTotalWidth =
                        ingredients.size() * INGREDIENT_SIZE
                                + (ingredients.size() - 1) * INGREDIENT_GAP;

                float ingredientStartX =
                        (1280 - ingredientTotalWidth) / 2f;

                for (int i = 0; i < ingredients.size(); i++) {

                    if (ingredients.get(i) == null) {
                        continue;
                    }

                    float ingredientX =
                            ingredientStartX
                                    + i * (INGREDIENT_SIZE + INGREDIENT_GAP);

                    if (gameX >= ingredientX
                            && gameX <= ingredientX + INGREDIENT_SIZE
                            && gameY >= INGREDIENT_Y
                            && gameY <= INGREDIENT_Y + INGREDIENT_SIZE) {

                        draggedIngredientIndex = i;
                        draggingIngredient = true;

                        GameApp.playSound("sfx_pickup");
                        return true;
                    }
                }

                return true;
            }

            @Override
            public boolean touchDragged(
                    int screenX,
                    int screenY,
                    int pointer
            ) {

                if (!cookingPhase) {
                    return false;
                }

                mouseX = screenX * 1280f / Gdx.graphics.getWidth();

                mouseY = 720f
                        - screenY * 720f / Gdx.graphics.getHeight();

                return true;
            }

            @Override
            public boolean touchUp(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                if (!cookingPhase || button != Input.Buttons.LEFT) {
                    return false;
                }

                float gameX =
                        screenX * 1280f / Gdx.graphics.getWidth();

                float gameY =
                        720f - screenY * 720f / Gdx.graphics.getHeight();

                // SUBMIT BUTTON
                if (!mealRevealed
                        && gameX >= 510
                        && gameX <= 770
                        && gameY >= 65
                        && gameY <= 140) {

                    GameApp.playSound("sfx_submit");
                    checkCookingOrder();

                    return true;
                }

                // MOVE OR SWAP A SLOT
                if (draggingSlot && selectedSlotIndex != -1) {

                    int slotCount = cookingGame.getCookingSlots().size();

                    float totalWidth =
                            slotCount * SLOT_WIDTH
                                    + (slotCount - 1) * SLOT_GAP;

                    float startX = (1280 - totalWidth) / 2f;

                    for (int i = 0; i < slotCount; i++) {

                        float slotX =
                                startX + i * (SLOT_WIDTH + SLOT_GAP);

                        if (gameX >= slotX
                                && gameX <= slotX + SLOT_WIDTH
                                && gameY >= SLOT_Y
                                && gameY <= SLOT_Y + SLOT_HEIGHT) {

                            GameApp.playSound("sfx_swap");
                            cookingGame.swapSlots(selectedSlotIndex, i);
                            break;
                        }
                    }

                    selectedSlotIndex = -1;
                    draggingSlot = false;
                }

                // PLACE AN INGREDIENT
                if (draggingIngredient && draggedIngredientIndex != -1) {

                    int slotCount = cookingGame.getCookingSlots().size();

                    float totalWidth =
                            slotCount * SLOT_WIDTH
                                    + (slotCount - 1) * SLOT_GAP;

                    float startX = (1280 - totalWidth) / 2f;

                    for (int i = 0; i < slotCount; i++) {

                        float slotX =
                                startX + i * (SLOT_WIDTH + SLOT_GAP);

                        if (gameX >= slotX
                                && gameX <= slotX + SLOT_WIDTH
                                && gameY >= SLOT_Y
                                && gameY <= SLOT_Y + SLOT_HEIGHT) {

                            GameApp.playSound("sfx_place");

                            cookingGame.placeIngredient(
                                    draggedIngredientIndex,
                                    i
                            );

                            break;
                        }
                    }

                    draggedIngredientIndex = -1;
                    draggingIngredient = false;
                }

                return true;
            }
        };



        // INPUT MULTIPLEXER
        inputMultiplexer = new InputMultiplexer(
                cookingInputProcessor,
                riddleInputProcessor
        );

        if (previousInputProcessor != null) {
            inputMultiplexer.addProcessor(previousInputProcessor);
        }

        Gdx.input.setInputProcessor(inputMultiplexer);
    }

    @Override
    public void render(float delta) {

        GameApp.clearScreen();
        // KEEP DRAG POSITION UP TO DATE EVERY FRAME
        if (draggingIngredient || draggingSlot) {
            mouseX = Gdx.input.getX() * 1280f / Gdx.graphics.getWidth();
            mouseY = 720f - Gdx.input.getY() * 720f / Gdx.graphics.getHeight();
        }
        // UPDATE INGREDIENT COLLECTION ANIMATION
        if (kitchenMinigame.updateCollectionAnimation(delta)) {

            if (pendingCookingInstructions) {
                pendingCookingInstructions = false;
                showCookingInstructions = true;
            }
        }


        // DRAW BACKGROUND
        if (gameStarted) {

            if (cookingPhase) {
                kitchenMinigame.drawCookingBackground();
            } else {
                kitchenMinigame.drawBackground();
            }

        } else {

            GameApp.startSpriteRendering();

            GameApp.drawTexture(
                    "kitchen",
                    0,
                    0,
                    1280,
                    720
            );

            GameApp.endSpriteRendering();
        }


        // DRAW INGREDIENTS
        if (gameStarted && !cookingPhase) {
            kitchenMinigame.drawIngredientSprites(
                    recipeGame,
                    kitchenMinigame.getAnimatingIngredient()
            );
        }


        // DRAW COOKING BOARD
        if (gameStarted && fullCourseRevealed) {

            cookingBoardUI.drawFinalTableReveal(recipeGame.getMenuName());

        } else if (gameStarted && cookingPhase) {

            if (mealRevealed) {

                cookingBoardUI.drawMealReveal(recipeGame.getMealName());

            } else {

                drawCookingIngredients();
                drawCookingSlots();
                cookingBoardUI.drawTitle();
                cookingBoardUI.drawSubmitButton();
                drawDraggedIngredient();
            }
        }


        // DRAW COOKING FEEDBACK
        if (gameStarted && cookingPhase) {

            GameApp.startSpriteRendering();

            if (!mealRevealed &&
                    !cookingFeedback.isEmpty()) {

                GameApp.drawText(
                        "Fraunces",
                        cookingFeedback,
                        350,
                        550,
                        com.badlogic.gdx.graphics.Color.WHITE
                );
            }

            GameApp.endSpriteRendering();
        }


        // UPDATE AGEHA WHEN MINIGAME IS NOT ACTIVE
        if (!gameStarted
                && !showInstructions
                && !recipeRiddleActive
                && !cookingPhase
                && !showCookingInstructions) {

            ageha.update(delta, map);
        } else {
            ageha.stop();
        }

        // Esc while walking around: back to the main hall
        boolean walkingFreely = !gameStarted && !showInstructions && !recipeRiddleActive
                && !cookingPhase && !showCookingInstructions;
        if (walkingFreely && wasWalkingFreely && GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();
            return;
        }
        wasWalkingFreely = walkingFreely;


        // CHECK DISTANCE TO COOKER
        showInteractionPrompt =
                !gameStarted
                        && nearCooker();


        // OPEN RECIPE INSTRUCTIONS
        if (!gameStarted
                && !showInstructions
                && showInteractionPrompt
                && Gdx.input.isKeyJustPressed(Input.Keys.E)) {

            showInstructions = true;
            GameApp.playSound("sfx_ui_open");
        }


        // START RECIPE GAME
        if (showInstructions
                && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {

            showInstructions = false;
            gameStarted = true;
            recipeRiddleActive = true;

            recipeGame.startNewGame();
            GameApp.playSound("sfx_ui_start");
        }


        // DRAW AGEHA
        if (!gameStarted
                && !showInstructions
                && !recipeRiddleActive
                && !cookingPhase
                && !showCookingInstructions) {

            FootShadow.draw(ageha.feetX(), ageha.y, ageha.width(), 0.4f);   // the soft shadow under his feet
            GameApp.startSpriteRendering();

            ageha.draw(null);                                 // null = no room light

            GameApp.endSpriteRendering();
        }


        // DRAW COOKER INTERACTION PROMPT
        if (showInteractionPrompt && !showInstructions) {
            // Interaction prompt can be drawn here.
        }


        // DRAW INSTRUCTIONS
        if (showInstructions) {
            instructionPanel.drawInstructions();
        }


        // DRAW COOKING INSTRUCTIONS
        if (showCookingInstructions) {
            instructionPanel.drawCookingInstructions();
        }


        // DRAW INGREDIENT RIDDLE
        if (recipeRiddleActive) {
            instructionPanel.drawIngredientRiddle(recipeGame);
        }


        // DRAW INGREDIENT COLLECTION ANIMATION
        kitchenMinigame.drawCollectionAnimation(recipeGame);
    }


    private void drawCookingIngredients() {

        List<String> ingredients =
                cookingGame.getIngredients();

        float totalWidth =
                ingredients.size() * INGREDIENT_SIZE
                        + (ingredients.size() - 1) * INGREDIENT_GAP;

        float startX = (1280 - totalWidth) / 2f;

        GameApp.startSpriteRendering();

        for (int i = 0; i < ingredients.size(); i++) {

            String ingredient = ingredients.get(i);

            if (ingredient != null
                    && !(draggingIngredient && i == draggedIngredientIndex)) {

                String textureKey = ingredient.toLowerCase().replace(" ", "_");

                // The registered texture key is plural
                if (textureKey.equals("onion")) {
                    textureKey = "onions";
                }

                GameApp.drawTexture(
                        textureKey,
                        startX + i * (INGREDIENT_SIZE + INGREDIENT_GAP),
                        INGREDIENT_Y,
                        INGREDIENT_SIZE,
                        INGREDIENT_SIZE
                );
            }
        }

        GameApp.endSpriteRendering();
    }


    private void drawCookingSlots() {

        List<String> slots =
                new ArrayList<>(cookingGame.getCookingSlots());

        // HIDE THE SLOT ITEM WHILE IT IS BEING DRAGGED
        if (draggingSlot && selectedSlotIndex != -1) {
            slots.set(selectedSlotIndex, null);
        }

        cookingBoardUI.drawSlots(
                slots,
                SLOT_WIDTH,
                SLOT_HEIGHT,
                SLOT_GAP,
                SLOT_Y
        );
    }


    private void handleIngredientClick(float x, float y) {

        KitchenMinigame.IngredientIcon ingredient =
                kitchenMinigame.handleIngredientClick(
                        x,
                        y,
                        recipeGame
                );

        if (ingredient == null) {
            return;
        }

        kitchenMinigame.startCollectionAnimation(ingredient);

        if (recipeGame.getCollectedCount()
                == recipeGame.getTotalIngredients()) {

            cookingGame.startCooking(
                    recipeGame.getCollectedIngredients()
            );

            mealRevealed = false;
            cookingFeedback = "";

            pendingCookingInstructions = true;
            cookingPhase = false;
            recipeRiddleActive = false;
        }
    }


    private IngredientIcon getIngredientIcon(String name) {

        for (IngredientIcon ingredient : pantryIngredients) {

            if (ingredient.name.equalsIgnoreCase(name)) {
                return ingredient;
            }
        }

        return null;
    }





    private void checkCookingOrder() {

        List<String> playerOrder =
                cookingGame.getCookingSlots();

        List<String> correctOrder =
                recipeGame.getCorrectOrder();

        int correctPositions = 0;

        for (int i = 0; i < correctOrder.size(); i++) {

            String playerIngredient = playerOrder.get(i);
            String correctIngredient = correctOrder.get(i);

            if (playerIngredient != null &&
                    playerIngredient.equalsIgnoreCase(correctIngredient)) {

                correctPositions++;
            }
        }

        if (correctPositions == correctOrder.size()) {

            cookingBoardUI.resetReveal();

            mealRevealed = true;

            cookingFeedback = "Perfect! You remembered the recipe!";

            GameApp.playSound("sfx_reveal");

        } else {

            GameApp.playSound("sfx_order_bad");

            cookingFeedback =
                    correctPositions +
                            " ingredients are in the correct positions!";
        }
    }

    private void drawDraggedIngredient() {

        String ingredient = null;

        if (draggingIngredient && draggedIngredientIndex != -1) {
            ingredient = cookingGame.getIngredients()
                    .get(draggedIngredientIndex);

        } else if (draggingSlot && selectedSlotIndex != -1) {
            ingredient = cookingGame.getCookingSlots()
                    .get(selectedSlotIndex);
        }

        if (ingredient != null) {

            GameApp.startSpriteRendering();

            String textureKey = ingredient.toLowerCase().replace(" ", "_");

            if (textureKey.equals("onion")) {
                textureKey = "onions";
            }

            GameApp.drawTexture(
                    textureKey,
                    mouseX - INGREDIENT_SIZE / 2f,
                    mouseY - INGREDIENT_SIZE / 2f,
                    INGREDIENT_SIZE,
                    INGREDIENT_SIZE
            );

            GameApp.endSpriteRendering();
        }
    }


    @Override
    public void hide() {
        ageha.disposeSprites();

        // RESTORE PREVIOUS INPUT PROCESSOR
        if (previousInputProcessor != null) {

            Gdx.input.setInputProcessor(
                    previousInputProcessor
            );

        } else {

            Gdx.input.setInputProcessor(null);
        }
    }


    @Override
    public void dispose() {

        cookingBoardUI.dispose();
        instructionPanel.dispose();

        if (sparkleRenderer != null) {
            sparkleRenderer.dispose();
        }
    }
}
