
package nl.saxion.game.eclosion.minigames.kitchen;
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

    // INGREDIENT COLLECTION ANIMATION
    private String animatingIngredient = "";
    private float collectionAnimationTime = 0f;

    private static final float COLLECTION_ANIMATION_DURATION = 1.5f;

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
    private final Rectangle cheeseBounds =
            new Rectangle(65, 316, 40, 40);

    private final Rectangle chickenBounds =
            new Rectangle(145, 316, 40, 40);

    private final Rectangle vegetablesBounds =
            new Rectangle(65, 245, 40, 40);

    private final Rectangle breadBounds =
            new Rectangle(145, 245, 40, 40);

    private final Rectangle butterBounds =
            new Rectangle(65, 175, 40, 40);

    private final Rectangle steakBounds =
            new Rectangle(145, 175, 40, 40);

    // LEFT SHELVES
    private final Rectangle pastaBounds =
            new Rectangle(45, 590, 40, 40);

    private final Rectangle garlicBounds =
            new Rectangle(125, 590, 40, 40);

    private final Rectangle riceBounds =
            new Rectangle(205, 590, 40, 40);

    private final Rectangle tomatoSauceBounds =
            new Rectangle(45, 485, 40, 40);

    private final Rectangle ketchupBounds =
            new Rectangle(125, 485, 40, 40);

    private final Rectangle soySauceBounds =
            new Rectangle(205, 485, 40, 40);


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
        ageha.loadSprites();
        Sfx.load();                                           // his footsteps
        ageha.placeFeetAt(640, 130, "up");                    // at the bottom of the kitchen, facing the counter
        wasWalkingFreely = false;

        if (!assetsLoaded) {                                  // the rest is loaded only the first time
            assetsLoaded = true;


            // CREATE PANEL RESOURCES
            instructionPanel.create();
            kitchenMinigame.create();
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

            GameApp.addTexture(
                    "pasta",
                    "textures/KitchenGamePlayImages/ingredients/pasta.png"
            );

            GameApp.addTexture(
                    "tomato_sauce",
                    "textures/KitchenGamePlayImages/ingredients/tomato_sauce.png"
            );

            GameApp.addTexture(
                    "garlic",
                    "textures/KitchenGamePlayImages/ingredients/garlic.png"
            );

            GameApp.addTexture(
                    "cheese",
                    "textures/KitchenGamePlayImages/ingredients/cheese.png"
            );

            GameApp.addTexture(
                    "rice",
                    "textures/KitchenGamePlayImages/ingredients/rice.png"
            );

            GameApp.addTexture(
                    "chicken",
                    "textures/KitchenGamePlayImages/ingredients/chicken.png"
            );

            GameApp.addTexture(
                    "vegetables",
                    "textures/KitchenGamePlayImages/ingredients/vegetables.png"
            );

            GameApp.addTexture(
                    "soy_sauce",
                    "textures/KitchenGamePlayImages/ingredients/soy_sauce.png"
            );

            GameApp.addTexture(
                    "bread",
                    "textures/KitchenGamePlayImages/ingredients/bread.png"
            );

            GameApp.addTexture(
                    "butter",
                    "textures/KitchenGamePlayImages/ingredients/butter.png"
            );

            GameApp.addTexture(
                    "steak",
                    "textures/KitchenGamePlayImages/ingredients/steak.png"
            );

            GameApp.addTexture(
                    "ketchup",
                    "textures/KitchenGamePlayImages/ingredients/ketchup.png"
            );

            GameApp.addTexture(
                    "tomato_pasta",
                    "textures/KitchenGamePlayImages/tomato_pasta.png"
            );

            GameApp.addTexture(
                    "grilled_cheese",
                    "textures/KitchenGamePlayImages/grilled_cheese.png"
            );

            GameApp.addTexture(
                    "rice_bowl",
                    "textures/KitchenGamePlayImages/rice_bowl.png"
            );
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

            // ESCAPE THE MINIGAME
            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.ESCAPE && gameStarted) {
                    GameApp.playSound("sfx_cancel");
                    // RETURN TO NORMAL KITCHEN
                    gameStarted = false;
                    cookingPhase = false;
                    recipeRiddleActive = false;

                    // CLOSE PANELS
                    showInstructions = false;
                    showCookingInstructions = false;
                    pendingCookingInstructions = false;

                    // RESET REVEAL AND FEEDBACK
                    mealRevealed = false;
                    cookingFeedback = "";

                    // STOP DRAGGING
                    draggingIngredient = false;
                    draggingSlot = false;

                    draggedIngredientIndex = -1;
                    selectedSlotIndex = -1;

                    // RESET ANIMATION
                    animatingIngredient = "";
                    collectionAnimationTime = 0f;

                    // RESET RECIPE
                    recipeGame.reset();

                    return true;
                }

                return false;
            }


            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                if (!cookingPhase ||
                        button != Input.Buttons.LEFT) {
                    return false;
                }

                List<String> slots =
                        cookingGame.getCookingSlots();

                float gameX =
                        screenX * (1280f / Gdx.graphics.getWidth());

                float gameY =
                        720 - screenY * (720f / Gdx.graphics.getHeight());

                mouseX = gameX;
                mouseY = gameY;

                int slotCount = slots.size();

                float totalWidth =
                        slotCount * SLOT_WIDTH
                                + (slotCount - 1) * SLOT_GAP;

                float startX = (1280 - totalWidth) / 2f;

                // CHECK IF A FILLED SLOT WAS CLICKED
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

                // CHECK IF AN INGREDIENT WAS CLICKED
                List<String> ingredients =
                        cookingGame.getIngredients();

                for (int i = 0; i < ingredients.size(); i++) {

                    if (ingredients.get(i) == null) {
                        continue;
                    }

                    float ingredientTotalWidth =
                            ingredients.size() * INGREDIENT_SIZE
                                    + (ingredients.size() - 1)
                                    * INGREDIENT_GAP;

                    float ingredientStartX =
                            (1280 - ingredientTotalWidth) / 2f;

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

                mouseX =
                        screenX * (1280f / Gdx.graphics.getWidth());

                mouseY =
                        720 - screenY * (720f / Gdx.graphics.getHeight());

                return true;
            }


            @Override
            public boolean touchUp(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                if (!cookingPhase) {
                    return false;
                }

                float gameX =
                        screenX * (1280f / Gdx.graphics.getWidth());

                float gameY =
                        720 - screenY * (720f / Gdx.graphics.getHeight());

                // CHECK SUBMIT BUTTON
                if (!mealRevealed
                        && gameX >= 510
                        && gameX <= 770
                        && gameY >= 65
                        && gameY <= 140) {

                    GameApp.playSound("sfx_submit");
                    checkCookingOrder();

                    return true;
                }

                // MOVE OR SWAP A FILLED SLOT
                if (draggingSlot && selectedSlotIndex != -1) {

                    int slotCount =
                            cookingGame.getCookingSlots().size();

                    float totalWidth =
                            slotCount * SLOT_WIDTH
                                    + (slotCount - 1) * SLOT_GAP;

                    float startX =
                            (1280 - totalWidth) / 2f;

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

                // PLACE AN INGREDIENT INTO A SLOT
                if (draggingIngredient &&
                        draggedIngredientIndex != -1) {

                    int slotCount =
                            cookingGame.getCookingSlots().size();

                    float totalWidth =
                            slotCount * SLOT_WIDTH
                                    + (slotCount - 1) * SLOT_GAP;

                    float startX =
                            (1280 - totalWidth) / 2f;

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
        if (!animatingIngredient.isEmpty()) {

            collectionAnimationTime += delta;

            if (collectionAnimationTime >=
                    COLLECTION_ANIMATION_DURATION) {

                animatingIngredient = "";
                collectionAnimationTime = 0f;

                if (pendingCookingInstructions) {

                    pendingCookingInstructions = false;
                    showCookingInstructions = true;
                }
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
            drawIngredientSprites();
        }

        if (gameStarted && cookingPhase) {
            drawCookingIngredients();
        }


        // DRAW COOKING BOARD
        if (gameStarted && cookingPhase) {

            if (mealRevealed) {

                cookingBoardUI.drawMealReveal(
                        recipeGame.getMealName()
                );

            } else {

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
        drawCollectionAnimation();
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
                    && !(draggingIngredient && i == draggedIngredientIndex))  {

                GameApp.drawTexture(
                        ingredient.toLowerCase().replace(" ", "_"),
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

        String selectedIngredient = "";

        if (pastaBounds.contains(x, y)) {
            selectedIngredient = "Pasta";
        }
        else if (tomatoSauceBounds.contains(x, y)) {
            selectedIngredient = "Tomato sauce";
        }
        else if (garlicBounds.contains(x, y)) {
            selectedIngredient = "Garlic";
        }
        else if (cheeseBounds.contains(x, y)) {
            selectedIngredient = "Cheese";
        }
        else if (riceBounds.contains(x, y)) {
            selectedIngredient = "Rice";
        }
        else if (chickenBounds.contains(x, y)) {
            selectedIngredient = "Chicken";
        }
        else if (vegetablesBounds.contains(x, y)) {
            selectedIngredient = "Vegetables";
        }
        else if (soySauceBounds.contains(x, y)) {
            selectedIngredient = "Soy sauce";
        }
        else if (breadBounds.contains(x, y)) {
            selectedIngredient = "Bread";
        }
        else if (butterBounds.contains(x, y)) {
            selectedIngredient = "Butter";
        }
        else if (steakBounds.contains(x, y)) {
            selectedIngredient = "Steak";
        }
        else if (ketchupBounds.contains(x, y)) {
            selectedIngredient = "Ketchup";
        }


        if (!selectedIngredient.isEmpty()) {

            boolean correct =
                    recipeGame.trySelectIngredient(selectedIngredient);

            if (recipeGame.getCollectedCount() ==
                    recipeGame.getTotalIngredients()) {

                cookingGame.startCooking(
                        recipeGame.getCollectedIngredients()
                );

                mealRevealed = false;
                cookingFeedback = "";

                pendingCookingInstructions = true;
                cookingPhase = false;
                recipeRiddleActive = false;
            }

            if (correct) {

                GameApp.playSound("sfx_correct");
                GameApp.playSound("sfx_collect");

                animatingIngredient = selectedIngredient;
                collectionAnimationTime = 0f;

            } else {

                GameApp.playSound("sfx_wrong");
            }
        }
    }


    private void drawIngredientSprites() {

        GameApp.startSpriteRendering();

        List<String> collected =
                recipeGame.getCollectedIngredients();


        // DRAW INGREDIENTS THAT HAVE NOT BEEN COLLECTED
        if (!collected.contains("Pasta")) {
            GameApp.drawTexture(
                    "pasta",
                    pastaBounds.x,
                    pastaBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Tomato sauce")) {
            GameApp.drawTexture(
                    "tomato_sauce",
                    tomatoSauceBounds.x,
                    tomatoSauceBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Garlic")) {
            GameApp.drawTexture(
                    "garlic",
                    garlicBounds.x,
                    garlicBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Cheese")) {
            GameApp.drawTexture(
                    "cheese",
                    cheeseBounds.x,
                    cheeseBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Rice")) {
            GameApp.drawTexture(
                    "rice",
                    riceBounds.x,
                    riceBounds.y,
                    60,
                    55
            );
        }

        if (!collected.contains("Chicken")) {
            GameApp.drawTexture(
                    "chicken",
                    chickenBounds.x,
                    chickenBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Vegetables")) {
            GameApp.drawTexture(
                    "vegetables",
                    vegetablesBounds.x,
                    vegetablesBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Soy sauce")) {
            GameApp.drawTexture(
                    "soy_sauce",
                    soySauceBounds.x,
                    soySauceBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Bread")) {
            GameApp.drawTexture(
                    "bread",
                    breadBounds.x,
                    breadBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Butter")) {
            GameApp.drawTexture(
                    "butter",
                    butterBounds.x,
                    butterBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Steak")) {
            GameApp.drawTexture(
                    "steak",
                    steakBounds.x,
                    steakBounds.y,
                    40,
                    40
            );
        }

        if (!collected.contains("Ketchup")) {
            GameApp.drawTexture(
                    "ketchup",
                    ketchupBounds.x,
                    ketchupBounds.y,
                    25,
                    40
            );
        }


        // DRAW COLLECTED INGREDIENTS ON THE COUNTER
        for (int i = 0; i < collected.size(); i++) {

            String ingredient = collected.get(i);

            if (ingredient.equals(animatingIngredient)) {
                continue;
            }

            float counterX = 520 + (i * 65);
            float counterY = 230;

            switch (ingredient) {

                case "Pasta":
                    GameApp.drawTexture(
                            "pasta", counterX, counterY, 55, 55
                    );
                    break;

                case "Tomato sauce":
                    GameApp.drawTexture(
                            "tomato_sauce", counterX, counterY, 55, 55
                    );
                    break;

                case "Garlic":
                    GameApp.drawTexture(
                            "garlic", counterX, counterY, 55, 55
                    );
                    break;

                case "Cheese":
                    GameApp.drawTexture(
                            "cheese", counterX, counterY, 55, 55
                    );
                    break;

                case "Rice":
                    GameApp.drawTexture(
                            "rice", counterX, counterY, 55, 55
                    );
                    break;

                case "Chicken":
                    GameApp.drawTexture(
                            "chicken", counterX, counterY, 55, 55
                    );
                    break;

                case "Vegetables":
                    GameApp.drawTexture(
                            "vegetables", counterX, counterY, 55, 55
                    );
                    break;

                case "Soy sauce":
                    GameApp.drawTexture(
                            "soy_sauce", counterX, counterY, 55, 55
                    );
                    break;

                case "Bread":
                    GameApp.drawTexture(
                            "bread", counterX, counterY, 55, 55
                    );
                    break;

                case "Butter":
                    GameApp.drawTexture(
                            "butter", counterX, counterY, 55, 55
                    );
                    break;
            }
        }

        GameApp.endSpriteRendering();
    }


    private void drawSparkles() {

        if (sparkleRenderer == null ||
                animatingIngredient.isEmpty()) {
            return;
        }

        float pulse = 0.5f + 0.5f *
                com.badlogic.gdx.math.MathUtils.sin(
                        collectionAnimationTime * 12f
                );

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


    private void drawSparkle(
            float x,
            float y,
            float radius
    ) {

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


    private void drawCollectionAnimation() {

        if (animatingIngredient.isEmpty()) {
            return;
        }

        float progress =
                collectionAnimationTime /
                        COLLECTION_ANIMATION_DURATION;

        // INGREDIENT START POSITION
        float startX = 640f - 65f;
        float startY = 390f - 65f;

        int ingredientIndex =
                recipeGame.getCollectedIngredients().size() - 1;

        float targetX = 520f + ingredientIndex * 65f;
        float targetY = 230f;

        float x = startX + (targetX - startX) * progress;
        float y = startY + (targetY - startY) * progress;

        float size = 130f - (75f * progress);

        GameApp.startSpriteRendering();

        // DRAW SELECTED INGREDIENT
        switch (animatingIngredient) {

            case "Pasta":
                GameApp.drawTexture("pasta", x, y, size, size);
                break;

            case "Tomato sauce":
                GameApp.drawTexture("tomato_sauce", x, y, size, size);
                break;

            case "Garlic":
                GameApp.drawTexture("garlic", x, y, size, size);
                break;

            case "Cheese":
                GameApp.drawTexture("cheese", x, y, size, size);
                break;

            case "Rice":
                GameApp.drawTexture("rice", x, y, size, size);
                break;

            case "Chicken":
                GameApp.drawTexture("chicken", x, y, size, size);
                break;

            case "Vegetables":
                GameApp.drawTexture("vegetables", x, y, size, size);
                break;

            case "Soy sauce":
                GameApp.drawTexture("soy_sauce", x, y, size, size);
                break;

            case "Bread":
                GameApp.drawTexture("bread", x, y, size, size);
                break;

            case "Butter":
                GameApp.drawTexture("butter", x, y, size, size);
                break;
        }

        GameApp.endSpriteRendering();


        // DRAW INGREDIENT BANNER
        sparkleRenderer.begin(ShapeRenderer.ShapeType.Filled);

        sparkleRenderer.setColor(
                0.20f,
                0.08f,
                0.22f,
                0.95f
        );

        sparkleRenderer.rect(
                520,
                y - 55,
                240,
                32
        );

        sparkleRenderer.end();


        // DRAW BANNER BORDER
        sparkleRenderer.begin(ShapeRenderer.ShapeType.Line);

        sparkleRenderer.setColor(
                0.85f,
                0.48f,
                0.72f,
                1f
        );

        sparkleRenderer.rect(
                520,
                y - 55,
                240,
                32
        );

        // DECORATIVE SCROLL ENDS
        sparkleRenderer.line(
                520, y - 55,
                508, y - 49
        );

        sparkleRenderer.line(
                508, y - 49,
                520, y - 39
        );

        sparkleRenderer.line(
                760, y - 55,
                772, y - 49
        );

        sparkleRenderer.line(
                772, y - 49,
                760, y - 39
        );

        sparkleRenderer.end();


        // DRAW INGREDIENT NAME
        float textWidth =
                animatingIngredient.length() * 14f;

        float textX = 640f - textWidth / 2f;

        GameApp.startSpriteRendering();

        GameApp.drawText(
                "Zeyada",
                animatingIngredient.toUpperCase(),
                textX,
                y - 48f,
                com.badlogic.gdx.graphics.Color.WHITE
        );

        GameApp.endSpriteRendering();

        drawSparkles();
    }


    private void checkCookingOrder() {

        if (cookingGame.isCorrectOrder(
                recipeGame.getCorrectOrder()
        )) {

            cookingBoardUI.resetReveal();   // see the note below
            mealRevealed = true;
            GameApp.playSound("sfx_reveal");

            cookingFeedback =
                    "Correct! You remembered the recipe!";
            TimeOfDay.minigamePlayed();   // won: back in the hall the night comes, like the other minigames
            Items.give(Items.SILVER_SPOON);   // memory item: shown back in the main hall

        } else {

            GameApp.playSound("sfx_order_bad");

            cookingFeedback =
                    "Not quite! Try rearranging the ingredients.";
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

            GameApp.drawTexture(
                    ingredient.toLowerCase().replace(" ", "_"),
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
