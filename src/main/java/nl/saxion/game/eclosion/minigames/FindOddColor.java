package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.explore.AgehaWalker;
import nl.saxion.game.eclosion.explore.CollisionMap;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.game.eclosion.save.SaveSystem;
import nl.saxion.game.eclosion.ui.PixelFont;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * MINIGAME 2 - "Find the odd colour" (made by Giang, branch Giang).
 * Ageha walks into the library; E at the gold spot on the table starts the game. 9 circles on the floor, one has a
 * slightly different colour; walk onto it and stand still for 1 second to choose it. 10 rounds, 7 seconds each.
 *
 * Added when it was merged into the game (the rest is Giang's): started from Bluma in the main hall and goes back
 * there - Esc goes back (before winning it stays day), Enter after winning goes back and the night comes (the
 * evening curtain); the play time counts here too; every time it opens Ageha walks in again.
 */
public class FindOddColor extends ScalableGameScreen {
    // Initialize AgehaWalker (98 = character height in world units)
    AgehaWalker agehaComeIn = new AgehaWalker(98);
    AgehaWalker agehaPlaying = new AgehaWalker(98);

    // Walkable floor area and furniture footprints
    Rectangle[] obstacles = {
            new Rectangle(243, 495, 793, 141),// topWall
            new Rectangle(243, 85, 11, 551),// leftWall
            new Rectangle(1025, 85, 11, 551),// rightWall
            new Rectangle(243, 85, 428, 10), // bottomWallLeft
            new Rectangle(763, 85, 273, 10),// bottomWallRight
            new Rectangle(481, 362, 332, 130),  // table base
            new Rectangle(276, 376, 52, 100),   // globe base
            new Rectangle(876, 360, 44, 124),   // statue base
            new Rectangle(398, 426, 36, 108),   // left candle
            new Rectangle(940, 426, 36, 108)    // right candle
    };
    Rectangle floor = new Rectangle(254, 95, 771, 400);
    Rectangle[] playingObstacles = {
            obstacles[0], obstacles[1], obstacles[2], obstacles[3], obstacles[4],
            obstacles[5], obstacles[6], obstacles[7], obstacles[8], obstacles[9],
            new Rectangle(816, 160, 189, 180)  // scoreboard
    };

    CollisionMap normalMap = buildMap(floor, obstacles);
    CollisionMap playingMap = buildMap(floor, playingObstacles);


    Rectangle item = new Rectangle(560, 320, 170, 60);
    int circleX[] = {562, 640, 718, 562, 640, 718, 562, 640, 718};
    int circleY[] = {296, 296, 296, 219, 219, 219, 142, 142, 142};
    int score = 0;
    int radius = 32;
    int oddCircle;
    int r;
    int g;
    int b;
    int diff = 60;
    int state = 4;
    private float countdown;
    int maxRound = 10;
    int round;
    private float previewTimer;
    private static final float CHOOSE_TIME = 1f;   // standing still for 1s selects the circle
    int standingOn = -1;
    float standTime = 0;
    boolean isCompleted = false;

    public FindOddColor() {
        super(1280, 720);
    }

    private static CollisionMap buildMap(Rectangle floor, Rectangle[] solids) {
        CollisionMap map = new CollisionMap(floor);
        for (Rectangle solid : solids) {
            map.solids.add(solid);
        }
        return map;
    }

    /** Back to the main hall, Ageha standing in front of Bluma. */
    private void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen("MainHallScreen");
    }

    @Override
    public void show() {
        state = 4;                                    // every time: Ageha walks into the library
        agehaComeIn.stop();
        agehaComeIn.loadSprites();
        agehaComeIn.placeFeetAt(675, 135, "up");
        agehaPlaying.placeFeetAt(320, 135, "right");

        GameApp.addTexture("library_intro", "textures/Background/Library/library_intro.png");
        GameApp.addTexture("library_game", "textures/Background/Library/library.png");
        GameApp.addTexture("library_while_playing", "textures/Background/Library/library_while_playing.jpeg");
        // the game's pixel font in world sizes (the same size in a window and in fullscreen)
        GameApp.addFont("rule", PixelFont.make(22));
        GameApp.addFont("score", PixelFont.make(30));
        GameApp.addFont("title", PixelFont.make(40));
        GameApp.addColor("black", Color.BLACK);
        GameApp.addColor("gold", Color.GOLD);
        GameApp.addColor("white", Color.WHITE);
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen("black");
        SaveSystem.countPlayTime(delta);              // the play time in the journal counts minigames too
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();                             // give up: back to Bluma, it stays day
            return;
        }

        // Game introduction screen
        if (state == 0) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("title", "Rule", 600, 460, "black");
            GameApp.drawText("rule", "Find the circle with a different color", 435, 400, "black");
            GameApp.drawText("rule", "10 rounds - 7 seconds per round", 480, 350, "black");
            GameApp.drawText("rule", "Press [Y] to start ", 540, 255, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) {
                state = 1;
                round = 0;
                diff = 60;
                score = 0;
                agehaPlaying.placeFeetAt(320, 135, "right");
                agehaPlaying.stop();
                newRound();
            }

            // Active mini-game screen
        } else if (state == 1) {
            agehaPlaying.update(delta, playingMap);

            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_while_playing", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("score", "Score:" + score, 855, 275, "black");
            GameApp.endSpriteRendering();

            GameApp.enableTransparency();
            GameApp.startShapeRenderingFilled();
            if (standingOn >= 0 && standTime > 0) {
                float degrees = 360f * Math.min(1f, standTime / CHOOSE_TIME);
                GameApp.getShapeRenderer().setColor(1f, 1f, 1f, 0.9f);
                GameApp.getShapeRenderer().arc(circleX[standingOn], circleY[standingOn],
                        radius + 7, 270 - degrees, degrees, 48);
            }
            for (int i = 0; i < 9; i++) {
                if (previewTimer > 0) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "white");
                } else if (i == oddCircle) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "odd");
                } else {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "normal");
                }
            }
            GameApp.endShapeRendering();
            GameApp.disableTransparency();

            GameApp.startSpriteRendering();
            agehaPlaying.draw(null);
            GameApp.endSpriteRendering();

            if (previewTimer > 0) {
                previewTimer -= delta;
            } else {
                countdown -= delta;
                if (countdown < 0) {
                    state = 3;
                    return;
                }
                chooseByStanding(delta);
            }

            // Victory screen
        } else if (state == 2) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("title", "You Win", 565, 400, "black");
            GameApp.drawText("rule", "Press [Enter] to go back", 510, 255, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
                backToHall();
                return;
            }

            // Game over screen
        } else if (state == 3) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("title", "Game Over", 545, 400, "black");
            GameApp.drawText("rule", "Press [Y] to restart ", 540, 255, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) {
                diff = 60;
                state = 1;
                round = 0;
                score = 0;
                agehaPlaying.placeFeetAt(320, 135, "right");
                agehaPlaying.stop();
                newRound();
            }

            // Normal library exploration room
        } else if (state == 4) {
            agehaComeIn.update(delta, normalMap);

            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_game", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.endSpriteRendering();

            // Collectible/interactable indicator
            if (!isCompleted) {
                GameApp.startShapeRenderingFilled();
                GameApp.drawCircle(645, 475, 10, "gold");
                GameApp.endShapeRendering();
            }

            GameApp.startSpriteRendering();
            agehaComeIn.draw(null);
            GameApp.endSpriteRendering();

            if (!isCompleted && item.overlaps(agehaComeIn.feetBox())) {
                if (GameApp.isKeyJustPressed(Input.Keys.E)) {
                    state = 0;
                }
            }
        }
    }

    public int circleUnderFeet() {
        for (int i = 0; i < 9; i++) {
            if (GameApp.pointInCircle(agehaPlaying.feetX(), agehaPlaying.feetY(),
                    circleX[i], circleY[i], radius)) {
                return i;
            }
        }
        return -1;
    }

    public void chooseByStanding(float delta) {
        int under = circleUnderFeet();
        if (under < 0 || agehaPlaying.isWalking()) {
            standingOn = under;
            standTime = 0;
            return;
        }
        if (under != standingOn) {
            standingOn = under;
            standTime = 0;
        }
        standTime += delta;
        if (standTime >= CHOOSE_TIME) {
            choose(under);
        }
    }

    public void choose(int circle) {
        standingOn = -1;
        standTime = 0;
        if (circle == oddCircle) {
            diff = Math.max(5, diff - 5);
            round++;
            score++;
            if (round >= maxRound) {
                isCompleted = true;
                state = 2;
                TimeOfDay.minigamePlayed();           // won: back in the hall the night comes (also when he leaves with Esc)
                Items.give(Items.BOOKMARK);           // memory item: shown back in the main hall
            } else {
                newRound();
            }
        } else {
            state = 3;
        }
    }

    public void newRound() {
        previewTimer = 1f;
        countdown = 7f;
        standingOn = -1;
        standTime = 0;
        oddCircle = GameApp.randomInt(0, 9);
        r = GameApp.randomInt(40, 200);
        g = GameApp.randomInt(40, 200);
        b = GameApp.randomInt(40, 200);
        GameApp.addColor("odd", Math.min(255, r + diff), Math.min(255, g + diff), Math.min(255, b + diff));
        GameApp.addColor("normal", r, g, b);
    }

    @Override
    public void hide() {
        agehaComeIn.disposeSprites();

        GameApp.disposeFont("score");
        GameApp.disposeFont("rule");
        GameApp.disposeFont("title");
        GameApp.disposeTexture("library_game");
        GameApp.disposeTexture("library_intro");
        GameApp.disposeTexture("library_while_playing");
    }
}
