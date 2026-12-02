
package nl.saxion.game.eclosion.minigames.kitchen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class RecipeGame {

    private static class Ingredient {
        String name;
        String riddle;

        Ingredient(String name, String riddle) {
            this.name = name;
            this.riddle = riddle;
        }
    }

    private static class Meal {
        String name;
        List<Ingredient> ingredients;

        Meal(String name, Ingredient... ingredients) {
            this.name = name;
            this.ingredients = new ArrayList<>();
            Collections.addAll(this.ingredients, ingredients);
        }
    }

    private final Random random = new Random();
    private final String[] correctMessages = {
            "Look at you! A functioning kitchen detective!",
            "Well done! Your brain is actually working!",
            "Another ingredient rescued from the fridge!",
            "Okay chef, I see you!",
            "You're suspiciously good at this.",
            "The kitchen spirits are impressed!"
    };

    private final String[] wrongMessages = {
            "Interesting choice. Absolutely not.",
            "The fridge is judging you right now.",
            "Are we cooking or just guessing?",
            "That ingredient has nothing to do with this!",
            "Even the cooker knows that's wrong.",
            "Please put that back. Immediately."
    };
    private final List<Meal> meals = new ArrayList<>();

    private Meal selectedMeal;
    private List<Ingredient> shuffledIngredients;

    private final List<String> collectedIngredients = new ArrayList<>();

    private int currentIngredientIndex;
    private String feedback = "";
    private String lastCollectedIngredient = "";

    private boolean recipeComplete;

    public RecipeGame() {
        createMeals();
        startNewGame();
    }

    private void createMeals() {

        meals.add(new Meal(
                "Tomato Pasta",
                new Ingredient("Pasta", "I'm a long piece of dough with a complicated relationship with a fork."),
                new Ingredient("Tomato sauce", "I'm what happens when tomatoes have a breakdown and end up in a jar."),
                new Ingredient("Garlic", "I'm tiny, powerful, and responsible for making your breath socially unacceptable."),
                new Ingredient("Cheese", "I start as milk, go through an identity crisis, and become everyone's favourite topping.")
        ));

        meals.add(new Meal(
                "Chicken Rice Bowl",
                new Ingredient("Rice", "I'm a tiny grain with big responsibilities. Leave me in water long enough and I become dinner."),
                new Ingredient("Chicken", "I used to have wings, but now I'm the main character of someone's dinner."),
                new Ingredient("Vegetables", "I'm a colourful group trying to convince you that eating healthy isn't a punishment."),
                new Ingredient("Soy sauce", "I'm dark, salty, and usually the reason your food suddenly has a personality.")
        ));

        meals.add(new Meal(
                "Grilled Cheese Sandwich",
                new Ingredient("Bread", "I'm a fluffy rectangle that gets judged by how well I handle heat."),
                new Ingredient("Cheese", "I start as milk, go through an identity crisis, and become everyone's favourite topping."),
                new Ingredient("Butter", "I'm the reason bread stops being boring. I melt under pressure, literally.")
        ));
    }

    public void startNewGame() {

        selectedMeal = meals.get(random.nextInt(meals.size()));

        shuffledIngredients = new ArrayList<>(selectedMeal.ingredients);
        Collections.shuffle(shuffledIngredients);

        currentIngredientIndex = 0;
        collectedIngredients.clear();

        feedback = "";
        lastCollectedIngredient = "";
        recipeComplete = false;
    }

    // Returns the current riddle
    public String getCurrentRiddle() {

        if (recipeComplete) {
            return "You solved every ingredient mystery!";
        }

        return shuffledIngredients.get(currentIngredientIndex).riddle;
    }

    // Checks whether the selected ingredient is correct
    public boolean trySelectIngredient(String selectedName) {

        if (recipeComplete) {
            return false;
        }

        Ingredient current = shuffledIngredients.get(currentIngredientIndex);

        if (current.name.equalsIgnoreCase(selectedName)) {

            collectedIngredients.add(current.name);
            lastCollectedIngredient = current.name;

            feedback = correctMessages[random.nextInt(correctMessages.length)];

            currentIngredientIndex++;

            if (currentIngredientIndex >= shuffledIngredients.size()) {
                recipeComplete = true;
                feedback = "YOU DID IT! Somehow, dinner is happening!";
            }

            return true;
        }

        feedback = wrongMessages[random.nextInt(wrongMessages.length)];

        return false;
    }

    // All possible ingredients that can appear in the kitchen
    public List<String> getAllIngredientNames() {

        List<String> names = new ArrayList<>();

        names.add("Pasta");
        names.add("Tomato sauce");
        names.add("Garlic");
        names.add("Cheese");
        names.add("Rice");
        names.add("Chicken");
        names.add("Vegetables");
        names.add("Soy sauce");
        names.add("Bread");
        names.add("Butter");

        return names;
    }

    public String getFeedback() {
        return feedback;
    }

    public String getLastCollectedIngredient() {
        return lastCollectedIngredient;
    }

    public List<String> getCollectedIngredients() {
        return new ArrayList<>(collectedIngredients);
    }

    public int getCollectedCount() {
        return collectedIngredients.size();
    }

    public int getTotalIngredients() {
        return selectedMeal.ingredients.size();
    }

    public boolean isRecipeComplete() {
        return recipeComplete;
    }

    public String getMealName() {
        return selectedMeal.name;
    }

    public String getRevealedMealName() {
        return recipeComplete ? selectedMeal.name : "";
    }

    public void reset() {
        startNewGame();
    }
    public List<String> getPlayerOrder() {
        return new ArrayList<>();
    }
    public List<String> getCorrectOrder() {

        switch (getMealName()) {

            case "Tomato Pasta":
                return List.of(
                        "Garlic",
                        "Tomato sauce",
                        "Pasta",
                        "Cheese"
                );

            case "Chicken Rice Bowl":
                return List.of(
                        "Rice",
                        "Chicken",
                        "Vegetables",
                        "Soy sauce"
                );

            case "Grilled Cheese Sandwich":
                return List.of(
                        "Bread",
                        "Butter",
                        "Cheese"
                );

            default:
                return new ArrayList<>();
        }
    }
}
