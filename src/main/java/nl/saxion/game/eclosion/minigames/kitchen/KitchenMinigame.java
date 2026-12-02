
package nl.saxion.game.eclosion.minigames.kitchen;

import nl.saxion.gameapp.GameApp;

public class KitchenMinigame {

    // Load the minigame kitchen image
    public void create() {
        GameApp.addTexture(
                "kitchen_gameplay",
                "textures/KitchenGamePlayImages/kitchen_gameplay.png"
        );

        GameApp.addTexture("pasta", "textures/KitchenGamePlayImages/ingredients/pasta.png");
        GameApp.addTexture("tomato_sauce", "textures/KitchenGamePlayImages/ingredients/tomato_sauce.png");
        GameApp.addTexture("garlic", "textures/KitchenGamePlayImages/ingredients/garlic.png");
        GameApp.addTexture("cheese", "textures/KitchenGamePlayImages/ingredients/cheese.png");
        GameApp.addTexture("rice", "textures/KitchenGamePlayImages/ingredients/rice.png");
        GameApp.addTexture("chicken", "textures/KitchenGamePlayImages/ingredients/chicken.png");
        GameApp.addTexture("vegetables", "textures/KitchenGamePlayImages/ingredients/vegetables.png");
        GameApp.addTexture("soy_sauce", "textures/KitchenGamePlayImages/ingredients/soy_sauce.png");
        GameApp.addTexture("bread", "textures/KitchenGamePlayImages/ingredients/bread.png");
        GameApp.addTexture("butter", "textures/KitchenGamePlayImages/ingredients/butter.png");
        GameApp.addTexture("steak", "textures/KitchenGamePlayImages/ingredients/steak.png");
        GameApp.addTexture("ketchup", "textures/KitchenGamePlayImages/ingredients/ketchup.png");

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
}

