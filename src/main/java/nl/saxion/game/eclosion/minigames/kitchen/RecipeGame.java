
package nl.saxion.game.eclosion.minigames.kitchen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class RecipeGame {

    public enum CourseType {
        STARTER,
        MAIN_COURSE,
        FINAL_COURSE,
        COMPLETE
    }

    private static class Ingredient {
        String name;
        String riddle;

        Ingredient(String name, String riddle) {
            this.name = name;
            this.riddle = riddle;
        }
    }

    private static class Course {
        String name;
        CourseType type;
        List<Ingredient> ingredients;

        Course(String name, CourseType type, Ingredient... ingredients) {
            this.name = name;
            this.type = type;
            this.ingredients = Arrays.asList(ingredients);
        }
    }

    private static class Menu {
        String name;
        List<Course> courses;

        Menu(String name, Course... courses) {
            this.name = name;
            this.courses = Arrays.asList(courses);
        }
    }

    private final Random random = new Random();

    private final List<Menu> menus = new ArrayList<>();

    private Menu selectedMenu;
    private Course currentCourse;

    private List<Ingredient> shuffledIngredients = new ArrayList<>();
    private final List<String> collectedIngredients = new ArrayList<>();

    private int currentCourseIndex = 0;
    private int currentIngredientIndex = 0;

    private String feedback = "";
    private String lastCollectedIngredient = "";

    private boolean recipeComplete = false;
    private boolean gameComplete = false;

    public RecipeGame() {
        createMenus();
    }

    private void createMenus() {

        // ITALIAN MENU
        menus.add(new Menu("Italian Meal",

                new Course("Tomato Bruschetta", CourseType.STARTER,
                        new Ingredient("Bread",
                                "I'm the crunchy foundation of a snack. Without me, your toppings would need a plate of their own."),
                        new Ingredient("Tomatoes",
                                "I'm red, juicy and often mistaken for a vegetable. I make salads and sauces much happier."),
                        new Ingredient("Garlic",
                                "I'm small, powerful and famous for making vampires reconsider their life choices."),
                        new Ingredient("Basil",
                                "I'm a fragrant green leaf. Pesto and Italian dishes would miss me terribly.")
                ),

                new Course("Spaghetti Bolognese", CourseType.MAIN_COURSE,
                        new Ingredient("Spaghetti",
                                "I'm long, thin and slippery. Eating me neatly is an Olympic-level challenge."),
                        new Ingredient("Minced beef",
                                "I'm beef, but somebody has already done the hard work of chopping me up."),
                        new Ingredient("Tomato sauce",
                                "I'm red, smooth and love swimming around pasta."),
                        new Ingredient("Onion",
                                "I can make people cry without saying a single word.")
                ),

                new Course("Homemade Lemonade", CourseType.FINAL_COURSE,
                        new Ingredient("Lemons",
                                "I'm yellow, sour and make your face do a funny dance."),
                        new Ingredient("Sugar",
                                "I'm sweet and often disappear into tea, cakes and drinks."),
                        new Ingredient("Water",
                                "I'm clear, essential and definitely not something you should forget in a drink."),
                        new Ingredient("Ice",
                                "I'm frozen water. I keep drinks cool but don't enjoy warm weather.")
                )
        ));

        // CHICKEN MENU
        menus.add(new Menu("Chicken Dinner",

                new Course("Chicken Wings", CourseType.STARTER,
                        new Ingredient("Chicken Wings",
                                "I'm a bird's favourite body part to fly with, but on a plate I'm usually covered in sauce."),
                        new Ingredient("Flour",
                                "I'm a fine powder made from grain. Bakers would be lost without me."),
                        new Ingredient("Paprika",
                                "I'm a red spice that adds colour and a little warmth to food."),
                        new Ingredient("Garlic",
                                "I'm small, powerful and famous for making vampires reconsider their life choices.")
                ),

                new Course("Roast Chicken Dinner", CourseType.MAIN_COURSE,
                        new Ingredient("Chicken",
                                "I cluck around on a farm, but today I'm the centre of dinner."),
                        new Ingredient("Potatoes",
                                "I'm a humble vegetable that can become fries, mash or roast dinner royalty."),
                        new Ingredient("Carrot",
                                "I'm orange, crunchy and supposedly loved by rabbits."),
                        new Ingredient("Butter",
                                "I'm creamy and melt when things get hot. Toast absolutely loves me.")
                ),

                new Course("Chocolate Brownie", CourseType.FINAL_COURSE,
                        new Ingredient("Chocolate",
                                "I'm sweet, brown and disappear mysteriously whenever someone opens the cupboard."),
                        new Ingredient("Flour",
                                "I'm a fine powder made from grain. Bakers would be lost without me."),
                        new Ingredient("Eggs",
                                "I come in a shell and help cakes hold themselves together."),
                        new Ingredient("Sugar",
                                "I'm sweet and often disappear into tea, cakes and drinks.")
                )
        ));

        // AMERICAN-STYLE MENU
        menus.add(new Menu("American Dinner",

                new Course("Loaded Potato Skins", CourseType.STARTER,
                        new Ingredient("Potatoes",
                                "I'm a humble vegetable that can become fries, mash or roast dinner royalty."),
                        new Ingredient("Cheese",
                                "I'm made from milk and can stretch dramatically when melted."),
                        new Ingredient("Bacon",
                                "I'm crispy, salty and often the first thing to disappear from breakfast."),
                        new Ingredient("Sour cream",
                                "I'm cool, creamy and a little tangy. I often sit on top of potatoes.")
                ),

                new Course("Cheeseburger", CourseType.MAIN_COURSE,
                        new Ingredient("Burger bun",
                                "I'm a soft round hat for a burger. Without me, dinner gets messy."),
                        new Ingredient("Minced beef",
                                "I'm beef, but somebody has already done the hard work of chopping me up."),
                        new Ingredient("Lettuce",
                                "I'm leafy, green and add a satisfying crunch to sandwiches."),
                        new Ingredient("Cheese",
                                "I'm made from milk and can stretch dramatically when melted.")
                ),

                new Course("Strawberry Cheesecake", CourseType.FINAL_COURSE,
                        new Ingredient("Cream cheese",
                                "I'm soft, creamy and spreadable. Cheesecake would be very sad without me."),
                        new Ingredient("Strawberries",
                                "I'm a red fruit with tiny seeds on the outside and a sweet personality."),
                        new Ingredient("Biscuits",
                                "I'm crunchy, sweet and can be crushed to make a cheesecake base."),
                        new Ingredient("Sugar",
                                "I'm sweet and often disappear into tea, cakes and drinks.")
                )
        ));

        // FANCY MENU
        menus.add(new Menu("Fancy Dinner",

                new Course("Shrimp Cocktail", CourseType.STARTER,
                        new Ingredient("Shrimp",
                                "I'm a little sea creature who would rather swim than attend a fancy dinner."),
                        new Ingredient("Lettuce",
                                "I'm leafy, green and add a satisfying crunch to sandwiches."),
                        new Ingredient("Mayonnaise",
                                "I'm creamy, pale and often found hiding in sandwiches and sauces."),
                        new Ingredient("Lemons",
                                "I'm yellow, sour and make your face do a funny dance.")
                ),

                new Course("Grilled Salmon", CourseType.MAIN_COURSE,
                        new Ingredient("Salmon",
                                "I swim upstream and have a lovely pink colour when served for dinner."),
                        new Ingredient("Potatoes",
                                "I'm a humble vegetable that can become fries, mash or roast dinner royalty."),
                        new Ingredient("Asparagus",
                                "I'm a green vegetable with long, spear-like stalks. I'm quite fancy on a dinner plate."),
                        new Ingredient("Butter",
                                "I'm creamy and melt when things get hot. Toast absolutely loves me.")
                ),

                new Course("Chocolate Lava Cake", CourseType.FINAL_COURSE,
                        new Ingredient("Chocolate",
                                "I'm sweet, brown and disappear mysteriously whenever someone opens the cupboard."),
                        new Ingredient("Butter",
                                "I'm creamy and melt when things get hot. Toast absolutely loves me."),
                        new Ingredient("Eggs",
                                "I come in a shell and help cakes hold themselves together."),
                        new Ingredient("Flour",
                                "I'm a fine powder made from grain. Bakers would be lost without me.")
                )
        ));
    }
    public void reset() {
        selectedMenu = null;
        currentCourse = null;

        shuffledIngredients.clear();
        collectedIngredients.clear();

        currentCourseIndex = 0;
        currentIngredientIndex = 0;

        feedback = "";
        lastCollectedIngredient = "";

        recipeComplete = false;
        gameComplete = false;
    }

    // Starts a new randomly selected three-course menu.
    public void startNewGame() {

        selectedMenu = menus.get(random.nextInt(menus.size()));

        currentCourseIndex = 0;
        gameComplete = false;

        startCurrentCourse();
    }

    // Starts the current course's ingredient-riddle stage.
    private void startCurrentCourse() {

        if (currentCourseIndex >= selectedMenu.courses.size()) {
            gameComplete = true;
            currentCourse = null;
            return;
        }

        currentCourse = selectedMenu.courses.get(currentCourseIndex);

        shuffledIngredients = new ArrayList<>(currentCourse.ingredients);
        Collections.shuffle(shuffledIngredients);

        collectedIngredients.clear();

        currentIngredientIndex = 0;
        feedback = "";
        lastCollectedIngredient = "";

        recipeComplete = false;
    }

    // Returns the current riddle.
    public String getCurrentRiddle() {

        if (recipeComplete || gameComplete) {
            return "You have discovered all the ingredients!";
        }

        return shuffledIngredients.get(currentIngredientIndex).riddle;
    }

    // Checks whether the selected physical ingredient is correct.
    public boolean trySelectIngredient(String selectedName) {

        if (recipeComplete || gameComplete) {
            return false;
        }

        Ingredient correctIngredient =
                shuffledIngredients.get(currentIngredientIndex);

        if (correctIngredient.name.equalsIgnoreCase(selectedName)) {

            collectedIngredients.add(correctIngredient.name);

            lastCollectedIngredient = correctIngredient.name;

            feedback = "Correct! You found " + correctIngredient.name + "!";

            currentIngredientIndex++;

            if (currentIngredientIndex >= shuffledIngredients.size()) {
                recipeComplete = true;
                feedback = "You found all four ingredients! Time to cook!";
            }

            return true;

        } else {

            feedback = "Not quite! That's not the ingredient we're looking for. Try again!";

            return false;
        }
    }

    // Called after the player correctly arranges the current course.
    public void advanceToNextCourse() {

        if (!recipeComplete || gameComplete) {
            return;
        }

        currentCourseIndex++;

        if (currentCourseIndex >= selectedMenu.courses.size()) {
            gameComplete = true;
            currentCourse = null;
            feedback = "You completed the entire menu!";
        } else {
            startCurrentCourse();
        }
    }

    // Returns all ingredient names in the selected menu.
    // Useful for displaying the available ingredient images.
    public List<String> getAllIngredientNames() {

        Set<String> names = new LinkedHashSet<>();

        if (selectedMenu != null) {
            for (Course course : selectedMenu.courses) {
                for (Ingredient ingredient : course.ingredients) {
                    names.add(ingredient.name);
                }
            }
        }

        return new ArrayList<>(names);
    }

    // Returns the ingredients belonging to the current course.
    public List<String> getCurrentCourseIngredients() {

        List<String> names = new ArrayList<>();

        if (currentCourse != null) {
            for (Ingredient ingredient : currentCourse.ingredients) {
                names.add(ingredient.name);
            }
        }

        return names;
    }

    // Returns the ingredients already collected in this course.
    public List<String> getCollectedIngredients() {
        return new ArrayList<>(collectedIngredients);
    }

    // Returns the correct cooking order for this course.
    public List<String> getCorrectOrder() {
        return getCurrentCourseIngredients();
    }

    // Kept for compatibility with the old class.
    public List<String> getPlayerOrder() {
        return new ArrayList<>();
    }

    public String getFeedback() {
        return feedback;
    }

    public String getLastCollectedIngredient() {
        return lastCollectedIngredient;
    }

    public int getCollectedCount() {
        return collectedIngredients.size();
    }

    public int getTotalIngredients() {
        return 4;
    }

    public boolean isRecipeComplete() {
        return recipeComplete;
    }

    public boolean isGameComplete() {
        return gameComplete;
    }

    public String getMealName() {
        return currentCourse == null ? "" : currentCourse.name;
    }

    public String getRevealMealName() {
        return selectedMenu == null ? "" : selectedMenu.name;
    }

    public String getMenuName() {
        return selectedMenu == null ? "" : selectedMenu.name;
    }

    public CourseType getCurrentCourseType() {
        return currentCourse == null
                ? CourseType.COMPLETE
                : currentCourse.type;
    }

    public int getCurrentCourseNumber() {
        return currentCourseIndex + 1;
    }

    public String getCurrentCourseLabel() {

        if (currentCourse == null) {
            return "Complete";
        }

        switch (currentCourse.type) {
            case STARTER:
                return "Starter";
            case MAIN_COURSE:
                return "Main Course";
            case FINAL_COURSE:
                return "Dessert / Drink";
            default:
                return "Complete";
        }
    }
}
