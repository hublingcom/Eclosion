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
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;

/**
 * MINIGAME 2 - "Find the odd colour" (made by Giang, branch Giang).
 * Ageha walks into the library; pressing E at the gold spot on the table starts the game.
 *
 * Gameplay:
 * - 9 circles appear on the floor and continuously shift random decoy colours at an increasing speed each round.
 * - Walking onto a circle reveals its true colour; one circle has a slightly different shade (the difference shrinks
 *   each round). Stand still on a circle for 1 second to lock in your choice.
 * - Each round lasts 15 seconds. Finding the odd circle awards 200 points; reaching 1500 points wins the game and
 *   grants the Bookmark item. Choosing a wrong circle disables it and costs 1 life (3 lives total).
 *
 * Room & Flow:
 * - Esc returns to the main hall (if not won yet, it stays day). Enter after winning returns to the main hall and
 *   advances the time of day to night (evening curtain). Play time is tracked here, and Ageha walks in again
 *   each time the screen opens.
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
    int round;
    private float previewTimer;
    private static final float chooseTime = 1f;   // standing still for 1s selects the circle
    int standingOn = -1;
    float standTime = 0;
    boolean isCompleted = false;
    int targetScore = 1500;
    int maxLives = 3;
    int live = maxLives;
    float changeTimer;
    float changeInterval;
    boolean[] wrongCircle = new boolean[9];
    int revealRadius = 38;
    public static final String audioRoom = "audio/minigame2/find_odd_library.ogg";
    public static final String audioPlaying = "audio/minigame2/find_odd_color.ogg";
    public static final String audioResult = "audio/minigame2/find_odd_rule.ogg";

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
        Bgm.play(audioRoom, 0.45f);
        state = 4;
        agehaComeIn.loadSprites();
        agehaComeIn.placeFeetAt(675, 135, "up");
        agehaPlaying.placeFeetAt(320, 135, "right");
        GameApp.addTexture("library_intro", "textures/Background/Library/library_intro.png");
        GameApp.addTexture("library_game", "textures/Background/Library/library.png");
        GameApp.addTexture("library_while_playing", "textures/Background/Library/library_while_playing.jpeg");
        GameApp.addFont("rule", PixelFont.make(20));
        GameApp.addFont("score", PixelFont.make(25));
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
            GameApp.drawText("rule", "Step on a circle to reveal its real color", 435, 405, "black");
            GameApp.drawText("rule", "Stand still 1s to choose - 15s per round", 450, 360, "black");
            GameApp.drawText("rule", "Reach 1500 points to win (3 lives)", 460, 315, "black");
            GameApp.drawText("rule", "Press [Y] to start ", 540, 255, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) {
                state = 1;
                round = 0;
                diff = 60;
                score = 0;
                live = maxLives;
                Bgm.play(audioPlaying,0.45f);
                agehaPlaying.placeFeetAt(320, 135, "right");
                agehaPlaying.stop();
                newRound();
            }

            // Active mini-game screen
        } else if (state == 1) {
            agehaPlaying.update(delta, playingMap);

            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_while_playing", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("score", "Score:" + score, 855, 300, "black");
            GameApp.drawText("score", "Lives:" + live, 855, 275, "black");
            GameApp.drawText("score", "Time:" + (int) Math.ceil(Math.max(0, countdown)), 855, 242, "black");
            GameApp.endSpriteRendering();

            GameApp.enableTransparency();
            GameApp.startShapeRenderingFilled();
            GameApp.getShapeRenderer().setColor(1f, 1f, 1f, 0.25f);
            GameApp.getShapeRenderer().circle(agehaPlaying.feetX(), agehaPlaying.feetY(), revealRadius);
            if (standingOn >= 0 && standTime > 0) {
                float degrees = 360f * Math.min(1f, standTime / chooseTime);
                GameApp.getShapeRenderer().setColor(1f, 1f, 1f, 0.9f);
                GameApp.getShapeRenderer().arc(circleX[standingOn], circleY[standingOn],
                        radius + 7, 270 - degrees, degrees, 48);
            }
            int revealed = circleUnderFeet();
            for (int i = 0; i < 9; i++) {
                if (previewTimer > 0) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "white");
                } else if (wrongCircle[i]) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "black");
                } else if (i == revealed) {
                    if (i == oddCircle) {
                        GameApp.drawCircle(circleX[i], circleY[i], radius, "odd");
                    } else {
                        GameApp.drawCircle(circleX[i], circleY[i], radius, "normal");
                    }
                } else {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "fake" + i);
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
                changeTimer -= delta;
                if (changeTimer <= 0) {
                    shuffleColors();
                    changeTimer = changeInterval;
                }
                chooseByStanding(delta);
            }

            // Victory screen
        } else if (state == 2) {
            Bgm.play(audioResult,0.45f);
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
            Bgm.play(audioResult,0.45f);
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("title", "Game Over", 545, 400, "black");
            GameApp.drawText("rule", "Press [Y] to restart ", 540, 255, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) {
                Bgm.play(audioPlaying,0.45f);
                diff = 60;
                state = 1;
                round = 0;
                score = 0;
                live = maxLives;
                agehaPlaying.placeFeetAt(320, 135, "right");
                agehaPlaying.stop();
                newRound();
            }

            // Normal library exploration room
        } else if (state == 4) {
            Bgm.play(audioRoom,0.45f);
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
            if (wrongCircle[i]) {
                continue;
            }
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
        if (standTime >= chooseTime) {
            choose(under);
        }
    }

    public void choose(int circle) {
        standingOn = -1;
        standTime = 0;
        if (circle == oddCircle) {
            diff = Math.max(5, diff - 5);
            round++;
            score = score + 200;
            if (score >= targetScore) {
                isCompleted = true;
                state = 2;
                TimeOfDay.minigamePlayed();
                Items.give(Items.BOOKMARK);
            } else {
                newRound();
            }
        } else {
            wrongCircle[circle] = true;
            live--;
            if (live <= 0) {
                state = 3;
            }
        }
    }

    public void shuffleColors() {
        for (int i = 0; i < 9; i++) {
            GameApp.addColor("fake" + i,
                    GameApp.randomInt(40, 220),
                    GameApp.randomInt(40, 220),
                    GameApp.randomInt(40, 220)
            );
        }
    }

    public void newRound() {
        previewTimer = 1f;
        countdown = 15f;
        standingOn = -1;
        standTime = 0;
        oddCircle = GameApp.randomInt(0, 9);
        r = GameApp.randomInt(40, 200);
        g = GameApp.randomInt(40, 200);
        b = GameApp.randomInt(40, 200);
        GameApp.addColor("odd", Math.min(255, r + diff), Math.min(255, g + diff), Math.min(255, b + diff));
        GameApp.addColor("normal", r, g, b);
        changeInterval = Math.max(0.20f, 1.4f - round * 0.18f);
        changeTimer = changeInterval;
        shuffleColors();
        for (int i = 0; i < 9; i++) {
            wrongCircle[i] = false;
        }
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