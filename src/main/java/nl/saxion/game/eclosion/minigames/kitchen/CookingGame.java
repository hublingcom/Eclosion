

package nl.saxion.game.eclosion.minigames.kitchen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CookingGame {

    private final List<String> ingredients = new ArrayList<>();
    private final List<String> cookingSlots = new ArrayList<>();

    public CookingGame() {

    }
    public void startCooking(List<String> collectedIngredients) {

        ingredients.clear();
        ingredients.addAll(collectedIngredients);

        // Shuffle the ingredients
        Collections.shuffle(ingredients);

        // Create empty cooking slots
        cookingSlots.clear();

        for (int i = 0; i < ingredients.size(); i++) {
            cookingSlots.add(null);
        }
    }
    public List<String> getIngredients() {
        return ingredients;
    }
    public List<String> getCookingSlots() {
        return cookingSlots;
    }
    public void placeIngredient(int ingredientIndex, int slotIndex) {
        if (ingredientIndex < 0 || ingredientIndex >= ingredients.size()) {
            return;
        }

        if (slotIndex < 0 || slotIndex >= cookingSlots.size()) {
            return;
        }

        String ingredient = ingredients.get(ingredientIndex);

        if (ingredient == null) {
            return;
        }

        String ingredientInSlot = cookingSlots.get(slotIndex);

        // If the slot is occupied, return its ingredient to the counter
        if (ingredientInSlot != null) {
            int previousIndex = ingredients.indexOf(null);

            if (previousIndex != -1) {
                ingredients.set(previousIndex, ingredientInSlot);
            } else {
                ingredients.add(ingredientInSlot);
            }
        }

        cookingSlots.set(slotIndex, ingredient);
        ingredients.set(ingredientIndex, null);
    }
    public void swapSlots(int firstSlot, int secondSlot) {
        if (firstSlot < 0 || firstSlot >= cookingSlots.size()
                || secondSlot < 0 || secondSlot >= cookingSlots.size()) {
            return;
        }

        String firstIngredient = cookingSlots.get(firstSlot);
        String secondIngredient = cookingSlots.get(secondSlot);

        cookingSlots.set(firstSlot, secondIngredient);
        cookingSlots.set(secondSlot, firstIngredient);
    }
    public boolean isCorrectOrder(List<String> correctOrder) {
        if (correctOrder.size() != cookingSlots.size()) {
            return false;
        }

        for (int i = 0; i < correctOrder.size(); i++) {
            if (!correctOrder.get(i).equals(cookingSlots.get(i))) {
                return false;
            }
        }

        return true;
    }
    public void resetCookingSlots() {
        cookingSlots.clear();

        for (int i = 0; i < ingredients.size(); i++) {
            cookingSlots.add(null);
        }
    }

}


