package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.explore.AgehaWalker;
import nl.saxion.game.eclosion.explore.ExploreScreen;
import nl.saxion.game.eclosion.explore.TimeOfDay;
import nl.saxion.game.eclosion.items.Items;
import nl.saxion.game.eclosion.rooms.MainHallScreen;
import nl.saxion.game.eclosion.save.SaveSystem;
import nl.saxion.game.eclosion.ui.PixelFont;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * MINIGAME 5 - "Shadow Garden" (Dawon). A Pac-Man style maze.
 * Ageha flies through a hedge maze at night and collects all the pollen. Shadows chase him.
 * The ghost girl's shoes lie in the maze. Collect every shoe to clear the round; each shoe also scares
 * the shadows for a few seconds, so Ageha can chase them away. In round 3 there is one potion: +1 life.
 * Eat ALL the pollen in every round too, and the hidden memory item (the little red shoes) is yours.
 *
 * 3 rounds, each one harder: a bigger maze, more and faster shadows, shorter star time.
 * 3 lives in every round; game over = try that round again. Clear all 3 rounds to win (pass);
 * all the pollen in all 3 rounds as well = the memory item (needed for the true ending).
 *
 * Controls: arrow keys / WASD. A key pressed early is remembered: he turns at the next corner.
 * Esc = back to Bluma (it stays day). Enter after winning = back, the night comes.
 *
 * Everything is drawn with shapes + the normal Ageha walk sprites, so no new images are needed.
 */
public class ShadowGarden extends ScalableGameScreen {

    // ---------- the maze ----------
    // One maze per round. # = hedge, . = pollen, o = shoe (clears the round), h = potion (+1 life), - = door of the shadow house,
    // P = Ageha's start, space = empty. Row 9 is open on both sides: out on the left, back on the right (tunnel).
    // Rows 7-12 (the shadow house in the middle) must stay the same in every maze.
    private static final String[][] MAZES = {
            {   // round 1: an easy maze, long straight paths
                "###################",
                "#.................#",
                "#.#######.#######.#",
                "#o#######.#######o#",
                "#.................#",
                "####.####.####.####",
                "####.###...###.####",
                "####.#       #.####",
                "####.# ##-## #.####",
                "    .  #   #  .    ",
                "####.# ##### #.####",
                "####.#       #.####",
                "####.# ##### #.####",
                "#.................#",
                "#.######.#.######.#",
                "#o.......P.......o#",
                "#.######.#.######.#",
                "#.................#",
                "###################",
                "###################",
                "###################"
            },
            {   // round 2: more corners, a busier bottom
                "###################",
                "#.................#",
                "#o###.#######.###o#",
                "#.................#",
                "#.###.#.###.#.###.#",
                "#.....#.....#.....#",
                "####.###...###.####",
                "####.#       #.####",
                "####.# ##-## #.####",
                "    .  #   #  .    ",
                "####.# ##### #.####",
                "####.#       #.####",
                "####.# ##### #.####",
                "#........#........#",
                "#.###.##.#.##.###.#",
                "#o..#.........#..o#",
                "###.#.###P###.#.###",
                "#.....#.....#.....#",
                "#.###.#.###.#.###.#",
                "#.................#",
                "###################"
            },
            {   // round 3: the full maze, the busiest bottom, one potion
                "###################",
                "#........#........#",
                "#o##.###.#.###.##o#",
                "#.................#",
                "#.##.#.#####.#.##.#",
                "#....#...#...#....#",
                "####.###.#.###.####",
                "####.#       #.####",
                "####.# ##-## #.####",
                "    .  #   #  .    ",
                "####.# ##### #.####",
                "####.#       #.####",
                "####.# ##### #.####",
                "#........#........#",
                "#.##.###.#.###.##.#",
                "#o.#.....P.....#.o#",
                "##.#.#.#####.#.#.##",
                "#....#...#...#....#",
                "#.##.#.#.#.#.#.##.#",
                "#....#...h...#....#",
                "###################"
            }
    };
    private static final int W = 19, H = 21;
    private static final float T = 32;                        // one tile in world units
    private static final float OX = (1280 - W * T) / 2f;      // maze in the middle of the screen
    private static final float OY = (720 - H * T) / 2f;
    private static final int DOOR_X = 9, DOOR_Y = 8, HOUSE_Y = 9;

    // ---------- the 3 rounds: everything that gets harder ----------
    private static final int ROUNDS = 3;
    private static final int[] SHADOWS = {1, 2, 2};                    // how many shadows hunt
    private static final float[] SHADOW_SPEED = {0.6f, 0.66f, 0.72f};  // compared to Ageha
    private static final float[] SCARED_TIME = {8f, 7f, 6f};           // seconds after a shoe
    private static final float[] SCATTER_TIME = {9f, 8f, 7f};          // shadows go to their corner
    private static final float[] CHASE_TIME = {10f, 12f, 14f};         // shadows hunt Ageha
    private static final float[] RELEASE_GAP = {5f, 5f, 5f};           // seconds between shadows leaving the house

    private static final float AGEHA_SPEED = 6.5f;            // tiles per second
    private static final int START_LIVES = 3;

    // ---------- music and sounds (made for this minigame by Dawon, see audio/CREDITS_Dawon.txt) ----------
    private static final String THEME = "audio/music_minigame5_shadow_garden.ogg";
    private static final String SND_POLLEN = "sfx_sg_pollen", SND_STAR = "sfx_sg_star", SND_BURGER = "sfx_sg_burger",
            SND_CHASE = "sfx_sg_chase", SND_CAUGHT = "sfx_sg_caught", SND_CLEAR = "sfx_sg_clear",
            SND_WIN = "sfx_sg_win", SND_LOSE = "sfx_sg_lose", SND_READY = "sfx_sg_ready";
    private static final String[] SOUNDS = {SND_POLLEN, SND_STAR, SND_BURGER, SND_CHASE, SND_CAUGHT, SND_CLEAR,
            SND_WIN, SND_LOSE, SND_READY};
    private boolean highPollen = false;                  // the pollen blip goes up and down: tik-tok
    private static final int MAX_LIVES = 5;                    // potions can't give more than this

    // L, R, U, D (grid rows go DOWN, so up = -1)
    private static final int[] DX = {-1, 1, 0, 0};
    private static final int[] DY = {0, 0, -1, 1};
    private static final int[] OPP = {1, 0, 3, 2};
    private static final int NONE = -1, L = 0, R = 1, U = 2, D = 3;

    // ---------- states ----------
    private static final int INTRO = 0, READY = 1, PLAY = 2, DYING = 3, ROUND_CLEAR = 4, WIN = 5, LOSE = 6, CHOICE = 7;
    private int state = INTRO;
    private float stateTime = 0;

    // ---------- game ----------
    private char[][] grid = new char[H][W];
    private int pollenLeft;
    private int shoesLeft;
    private boolean shoesDone;          // every shoe found: the round is passed, the pollen is optional
    private final boolean[] allPollen = new boolean[3];   // all pollen eaten in that round?
    private int round = 0;               // 0, 1, 2
    private int lives = START_LIVES;
    private int score = 0;
    private int scoreAtRoundStart = 0;   // a retried round starts with this score again
    private float scared = 0;            // > 0 = shadows are scared
    private int eatenInARow = 0;
    private float modeTime = 0;
    private boolean scatter = true;
    private float time = 0;

    private final Mover ageha = new Mover();
    private int wanted = L;              // the direction the player pressed last
    private float flownDistance = 0;     // for the walk animation
    private final Shadow[] shadows = new Shadow[4];

    private final AgehaWalker sprite = new AgehaWalker(46);
    private BitmapFont titleFont, textFont, smallFont;
    private final GlyphLayout layout = new GlyphLayout();
    private final java.util.ArrayList<float[]> popups = new java.util.ArrayList<>();   // {x, y, points, lifetime}

    // ---------- colours ----------
    private static final Color BG = new Color(0x0e0c1dff);
    private static final Color HEDGE = new Color(0x2b2140ff);
    private static final Color HEDGE_EDGE = new Color(0x7d62b0ff);
    private static final Color HEDGE_SHADOW = new Color(0x120e22ff);
    private static final Color LEAF = new Color(0x4a6a4a66);
    private static final Color PINK = new Color(0xf2a3c4ff);
    private static final Color POLLEN = new Color(0xf6c6daff);
    private static final Color MOON = new Color(0xfbe9f2ff);
    private static final Color AMBER = new Color(0xe8a33dff);
    private static final Color INK = new Color(0xefe8f4ff);
    private static final Color DIM = new Color(0xa99cbcff);
    private static final Color SCARED = new Color(0x4a6fc4ff);
    private static final Color STAR = new Color(0xffe27aff);
    private static final Color HEART_RED = new Color(0xe0303fff);
    private static final Color BUN = new Color(0xd9913eff);
    private static final Color PATTY = new Color(0x5a3222ff);
    private static final Color CHEESE = new Color(0xf5c842ff);
    private static final Color LETTUCE = new Color(0x6fae4aff);
    private static final Color DARKEN = new Color(0, 0, 0, 0.6f);
    private static final Color FATHER = new Color(0x5a4e66ff);
    private static final Color MOTHER = new Color(0x6e3a66ff);
    private static final Color HAIR = new Color(0x2a1a2cff);
    private static final Color FATHER_GLOW = new Color(0xc0283cff);
    private static final Color MOTHER_GLOW = new Color(0xd04a8aff);
    private static final Color TIE_RED = new Color(0xc0283cff);
    private static final Color COLLAR = new Color(0xd8d0dcff);
    private static final Color EYE_GLOW = new Color(0xff4a5aff);
    private static final int[][] CORNERS = {{17, -1}, {1, 21}, {18, 21}, {0, -1}};   // red: top right, second: bottom left

    public ShadowGarden() {
        super(1280, 720);
    }

    // =====================================================================================
    // screen
    // =====================================================================================
    @Override
    public void show() {
        sprite.loadSprites();
        titleFont = PixelFont.make(40);
        textFont = PixelFont.make(22);
        smallFont = PixelFont.make(18);
        state = INTRO;
        stateTime = 0;
        newGame();
        for (String name : SOUNDS) {
            GameApp.addSound(name, "audio/" + name + ".wav");
        }
        Bgm.play(THEME, 0.5f);
    }

    @Override
    public void hide() {
        sprite.disposeSprites();
        if (titleFont != null) titleFont.dispose();
        if (textFont != null) textFont.dispose();
        if (smallFont != null) smallFont.dispose();
        titleFont = textFont = smallFont = null;
        for (String name : SOUNDS) {
            GameApp.disposeSound(name);
        }
    }

    private void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen("MainHallScreen");
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        delta = Math.min(delta, 1 / 30f);            // no huge jumps after a lag
        SaveSystem.countPlayTime(delta);
        Bgm.update(delta);
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();
            return;
        }
        if (state == WIN && GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            backToHall();      // return at once: the fonts are already disposed after switching screens
            return;
        }
        readKeys();
        update(delta);
        draw();
    }

    private void readKeys() {
        if (GameApp.isKeyJustPressed(Input.Keys.LEFT) || GameApp.isKeyJustPressed(Input.Keys.A)) wanted = L;
        if (GameApp.isKeyJustPressed(Input.Keys.RIGHT) || GameApp.isKeyJustPressed(Input.Keys.D)) wanted = R;
        if (GameApp.isKeyJustPressed(Input.Keys.UP) || GameApp.isKeyJustPressed(Input.Keys.W)) wanted = U;
        if (GameApp.isKeyJustPressed(Input.Keys.DOWN) || GameApp.isKeyJustPressed(Input.Keys.S)) wanted = D;

        if (state == INTRO && GameApp.isKeyJustPressed(Input.Keys.Y)) {
            newGame();
            startRound();
        } else if (state == LOSE && GameApp.isKeyJustPressed(Input.Keys.Y)) {
            retryRound();
        } else if (state == CHOICE) {
            if (GameApp.isKeyJustPressed(Input.Keys.C)) {
                setState(PLAY);                          // keep flying: eat the rest of the pollen
            } else if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
                endRound();                              // go on without the rest of the pollen
            }
        } else if (state == PLAY && shoesDone && GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            endRound();                                  // stop collecting: on to the next round
        }
    }

    // =====================================================================================
    // setting up
    // =====================================================================================
    private void newGame() {
        round = 0;
        lives = START_LIVES;
        score = 0;
        java.util.Arrays.fill(allPollen, false);
        buildMaze();
        placeActors();
    }

    private void buildMaze() {
        pollenLeft = 0;
        shoesLeft = 0;
        shoesDone = false;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                char c = MAZES[round][y].charAt(x);
                if (c == 'P') {
                    ageha.startX = x + 0.5f;
                    ageha.startY = y + 0.5f;
                    c = ' ';
                }
                grid[y][x] = c;
                if (c == '.') pollenLeft++;
                if (c == 'o') shoesLeft++;
            }
        }
    }

    /** Ageha and the shadows back to their start (after a new round or after losing a life). */
    private void placeActors() {
        ageha.x = ageha.startX;
        ageha.y = ageha.startY;
        ageha.dir = L;
        wanted = L;
        flownDistance = 0;
        sprite.stop();
        for (int i = 0; i < 4; i++) {
            Shadow s = new Shadow();
            s.type = i;
            s.active = i < SHADOWS[round];
            if (i == 0) {                       // the red one starts outside, above the house
                s.x = 9.5f;
                s.y = 7.5f;
                s.dir = L;
                s.mode = Shadow.OUT;
            } else {                            // the others wait in the house
                s.x = 7.5f + i;
                s.y = HOUSE_Y + 0.5f;
                s.dir = U;
                s.mode = Shadow.HOME;
                s.waitTime = RELEASE_GAP[round] * i;
            }
            shadows[i] = s;
        }
        scared = 0;
        modeTime = 0;
        scatter = true;
        popups.clear();
    }

    /** Game over: try the same round again (the rounds already won stay won). */
    private void retryRound() {
        lives = START_LIVES;
        score = scoreAtRoundStart;
        buildMaze();
        placeActors();
        startRound();
    }

    private void startRound() {
        scoreAtRoundStart = score;
        setState(READY);
    }

    private void setState(int s) {
        state = s;
        stateTime = 0;
        if (s == READY) {
            Bgm.play(THEME, 0.5f);                       // (keeps going if it is already playing)
            sound(SND_READY, 0.5f, 1f);
        } else if (s == DYING) {
            sound(SND_CAUGHT, 0.7f, 1f);
        } else if (s == ROUND_CLEAR) {
            sound(SND_CLEAR, 0.6f, 1f);
        } else if (s == WIN) {
            Bgm.fadeOutAndStop();
            sound(SND_WIN, 0.7f, 1f);
        } else if (s == LOSE) {
            Bgm.fadeOutAndStop();
            sound(SND_LOSE, 0.7f, 1f);
        }
    }

    /** Plays one of this minigame's sounds (follows the game's sound volume). */
    private void sound(String name, float volume, float pitch) {
        if (Sfx.volume <= 0) return;
        GameApp.getSound(name).play(volume * Sfx.volume, pitch, 0f);
    }

    // =====================================================================================
    // update
    // =====================================================================================
    private void update(float delta) {
        time += delta;
        stateTime += delta;
        for (int i = popups.size() - 1; i >= 0; i--) {
            popups.get(i)[3] -= delta;
            if (popups.get(i)[3] <= 0) popups.remove(i);
        }

        if (state == READY) {
            if (stateTime > 1.8f) setState(PLAY);
            return;
        }
        if (state == DYING) {
            if (stateTime > 1.4f) {
                if (lives <= 0 && shoesDone) {
                    endRound();                          // the shoes were found: the round still counts
                } else if (lives <= 0) {
                    setState(LOSE);
                } else {
                    placeActors();
                    setState(READY);
                }
            }
            return;
        }
        if (state == CHOICE) return;                     // waiting for the player's choice
        if (state == ROUND_CLEAR) {
            if (stateTime > 2f) {
                round++;
                if (round >= ROUNDS) {
                    round = ROUNDS - 1;
                    setState(WIN);
                    TimeOfDay.minigamePlayed();          // won (passed): back in the hall the night comes
                    if (gotHiddenItem()) Items.give(Items.RED_SHOES);   // all pollen in every round: memory item
                } else {
                    lives = START_LIVES;             // every round starts with 3 lives again
                    scoreAtRoundStart = score;
                    buildMaze();
                    placeActors();
                    setState(READY);
                }
            }
            return;
        }
        if (state != PLAY) return;

        // scatter / chase switching (paused while the shadows are scared)
        if (scared > 0) {
            scared -= delta;
            if (scared <= 0) {
                for (Shadow s : shadows) s.scared = false;
            }
        } else {
            modeTime += delta;
            if (modeTime > (scatter ? SCATTER_TIME[round] : CHASE_TIME[round])) {
                modeTime = 0;
                scatter = !scatter;
                for (Shadow s : shadows) {
                    if (s.active && s.mode == Shadow.OUT && s.dir != NONE) s.dir = OPP[s.dir];   // they turn around when the mode changes
                }
            }
        }

        moveAgeha(delta);
        if (state != PLAY) return;                       // the last pollen was eaten
        moveShadows(delta);
        checkHits();
    }

    private void moveAgeha(float delta) {
        if (ageha.dir == NONE && canGo(ageha, wanted, false)) ageha.dir = wanted;
        if (ageha.dir != NONE && wanted == OPP[ageha.dir]) ageha.dir = wanted;   // turning around works at once
        float before = ageha.x + ageha.y;
        step(ageha, AGEHA_SPEED * delta, true, false);
        flownDistance += Math.abs(ageha.x + ageha.y - before) * T;
    }

    private void moveShadows(float delta) {
        float base = AGEHA_SPEED * SHADOW_SPEED[round];
        for (Shadow s : shadows) {
            if (!s.active) continue;
            if (s.mode == Shadow.HOME) {
                s.waitTime -= delta;
                if (s.waitTime <= 0) {
                    s.mode = Shadow.LEAVING;
                    s.x = DOOR_X + 0.5f;
                    s.y = HOUSE_Y + 0.5f;
                    s.dir = U;
                }
                continue;
            }
            float speed = base;
            if (s.mode == Shadow.EYES) speed = AGEHA_SPEED * 2f;
            else if (s.scared) speed = base * 0.55f;
            else if (tileY(s) == HOUSE_Y && (s.x < 4 || s.x > 15)) speed = base * 0.5f;   // slow in the tunnel
            step(s, speed * delta, false, s.mode != Shadow.OUT);
        }
    }

    private void checkHits() {
        for (Shadow s : shadows) {
            if (!s.active || s.mode != Shadow.OUT) continue;
            float dx = s.x - ageha.x, dy = s.y - ageha.y;
            if (dx * dx + dy * dy < 0.7f * 0.7f) {
                if (s.scared) {
                    s.scared = false;
                    s.mode = Shadow.EYES;                // only its eyes fly back home
                    sound(SND_CHASE, 0.6f, 1f);
                    eatenInARow++;
                    int points = 200 * (1 << (eatenInARow - 1));
                    score += points;
                    popups.add(new float[]{s.x, s.y, points, 1f});
                } else {
                    lives--;
                    setState(DYING);
                    return;
                }
            }
        }
    }

    private void eat(Mover m) {
        int x = tileX(m), y = tileY(m);
        if (x < 0 || x >= W || y < 0 || y >= H) return;
        char c = grid[y][x];
        if (c == '.') {
            grid[y][x] = ' ';
            highPollen = !highPollen;
            sound(SND_POLLEN, 0.22f, highPollen ? 1.12f : 1f);
            score += 10;
            pollenLeft--;
            if (shoesDone && pollenLeft <= 0) endRound();   // the last pollen after all the shoes
        } else if (c == 'h') {                    // potion: one extra life (not needed to clear the round)
            grid[y][x] = ' ';
            if (lives < MAX_LIVES) lives++;
            sound(SND_BURGER, 0.6f, 1f);
            popups.add(new float[]{m.x, m.y, -1, 1.2f});
        } else if (c == 'o') {
            grid[y][x] = ' ';
            score += 50;
            shoesLeft--;
            scared = SCARED_TIME[round];
            sound(SND_STAR, 0.6f, 1f);
            eatenInARow = 0;
            for (Shadow s : shadows) {
                if (s.active && s.mode == Shadow.OUT) {
                    s.scared = true;
                    if (s.dir != NONE) s.dir = OPP[s.dir];
                }
            }
        }
        if (c == 'o' && shoesLeft <= 0) {         // every shoe found: the round is passed
            shoesDone = true;
            if (pollenLeft <= 0) endRound();         // the pollen was already gone too
            else setState(CHOICE);                   // next round, or stay for the rest of the pollen?
        }
    }

    /** Ends the round (the shoes are found); it counts for the hidden item only if all the pollen is gone. */
    private void endRound() {
        allPollen[round] = pollenLeft <= 0;
        setState(ROUND_CLEAR);
    }

    /** The hidden memory item: every round cleared with all the pollen eaten. */
    private boolean gotHiddenItem() {
        for (boolean b : allPollen) if (!b) return false;
        return true;
    }

    // =====================================================================================
    // moving on the grid
    // =====================================================================================
    private static class Mover {
        float x, y;            // in tiles; the middle of a tile is at .5
        int dir = NONE;
        float startX, startY;
    }

    private static class Shadow extends Mover {
        static final int HOME = 0, LEAVING = 1, OUT = 2, EYES = 3;
        int type;
        int mode;
        boolean active;
        boolean scared;
        float waitTime;
    }

    private static float middle(float v) {
        return (float) Math.floor(v) + 0.5f;
    }

    private static int tileX(Mover m) {
        return (int) Math.floor(m.x);
    }

    private static int tileY(Mover m) {
        return (int) Math.floor(m.y);
    }

    /** Is this tile a wall? Outside the maze is a wall, except in the tunnel row. ghost = may pass the door. */
    private boolean wall(int x, int y, boolean ghost) {
        if (y < 0 || y >= H) return true;
        if (x < 0 || x >= W) return y != HOUSE_Y;
        char c = grid[y][x];
        return c == '#' || (c == '-' && !ghost);
    }

    private char tileAt(int x, int y) {
        if (y < 0 || y >= H || x < 0 || x >= W) return ' ';
        return grid[y][x];
    }

    private boolean canGo(Mover m, int dir, boolean ghost) {
        if (dir == NONE) return false;
        return !wall(tileX(m) + DX[dir], tileY(m) + DY[dir], ghost);
    }

    private void wrap(Mover m) {
        if (m.x < -0.5f) m.x += W;
        else if (m.x >= W + 0.5f) m.x -= W;
    }

    /**
     * Moves along the grid. Every time it passes the middle of a tile it may turn (decide).
     * dist is in tiles.
     */
    private void step(Mover m, float dist, boolean isAgeha, boolean ghostPass) {
        int guard = 0;
        while (dist > 0.00001f && guard++ < 10) {
            float mx = middle(m.x), my = middle(m.y);
            boolean atMiddle = Math.abs(m.x - mx) < 0.001f && Math.abs(m.y - my) < 0.001f;
            if (atMiddle || m.dir == NONE) {
                m.x = mx;
                m.y = my;
                decide(m, isAgeha);
                if (m.dir == NONE) return;
                if (!canGo(m, m.dir, ghostPass)) {
                    if (isAgeha) m.dir = NONE;       // Ageha stops at a wall
                    return;
                }
                float move = Math.min(dist, 1f);
                m.x += DX[m.dir] * move;
                m.y += DY[m.dir] * move;
                dist -= move;
                wrap(m);
                if (move < 1f) return;
                continue;
            }
            int dx = DX[m.dir], dy = DY[m.dir];
            float toMiddle = dx != 0 ? (dx > 0 ? mx - m.x : m.x - mx) : (dy > 0 ? my - m.y : m.y - my);
            if (toMiddle <= 0) toMiddle += 1;
            if (dist < toMiddle) {
                m.x += dx * dist;
                m.y += dy * dist;
                wrap(m);
                return;
            }
            m.x += dx * toMiddle;
            m.y += dy * toMiddle;
            dist -= toMiddle;
            m.x = middle(m.x);
            m.y = middle(m.y);
            wrap(m);
        }
    }

    private void decide(Mover m, boolean isAgeha) {
        if (isAgeha) {
            if (canGo(m, wanted, false)) m.dir = wanted;
            if (m.dir != NONE && !canGo(m, m.dir, false)) m.dir = NONE;
            eat(m);
        } else {
            decideShadow((Shadow) m);
        }
    }

    private void decideShadow(Shadow s) {
        int tx = tileX(s), ty = tileY(s);
        if (s.mode == Shadow.EYES) {
            if (tx == DOOR_X && (ty == DOOR_Y - 1 || ty == DOOR_Y)) {
                s.dir = D;                          // into the house
                return;
            }
            if (tx == DOOR_X && ty == HOUSE_Y) {     // home again: come out as a normal shadow
                s.mode = Shadow.LEAVING;
                s.dir = U;
                return;
            }
        }
        if (s.mode == Shadow.LEAVING) {
            if (ty <= DOOR_Y - 1) {
                s.mode = Shadow.OUT;
                s.dir = L;
            } else {
                s.dir = U;
            }
            return;
        }

        boolean pass = s.mode == Shadow.EYES;
        int[] options = new int[4];
        int n = 0;
        for (int d : new int[]{U, L, D, R}) {          // this order breaks ties like the original game
            if (s.dir != NONE && d == OPP[s.dir]) continue;
            if (wall(tx + DX[d], ty + DY[d], pass)) continue;
            if (!pass && tileAt(tx + DX[d], ty + DY[d]) == '-') continue;
            options[n++] = d;
        }
        if (n == 0) {                                // dead end: turn around
            s.dir = s.dir == NONE ? U : OPP[s.dir];
            return;
        }
        if (s.scared && s.mode == Shadow.OUT) {      // scared: wander randomly
            s.dir = options[GameApp.randomInt(0, n)];
            return;
        }
        int[] goal = target(s);
        int best = options[0];
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            int d = options[i];
            float gx = tx + DX[d] - goal[0], gy = ty + DY[d] - goal[1];
            float dist = gx * gx + gy * gy;
            if (dist < bestDist) {
                bestDist = dist;
                best = d;
            }
        }
        s.dir = best;
    }

    /** Where each shadow wants to go. */
    private int[] target(Shadow s) {
        if (s.mode == Shadow.EYES) return new int[]{DOOR_X, DOOR_Y};
        if (scatter) return CORNERS[s.type];
        int px = tileX(ageha), py = tileY(ageha);
        int ad = ageha.dir == NONE ? wanted : ageha.dir;
        int fx = DX[ad], fy = DY[ad];
        switch (s.type) {
            case 0:
                return new int[]{px, py};                               // straight at Ageha
            case 1:
                return new int[]{px + fx * 4, py + fy * 4};             // 4 tiles in front of him
            case 2: {
                int bx = tileX(shadows[0]), by = tileY(shadows[0]);     // mirrored around the red one
                return new int[]{2 * (px + fx * 2) - bx, 2 * (py + fy * 2) - by};
            }
            default: {
                float dx = tileX(s) - px, dy = tileY(s) - py;
                return dx * dx + dy * dy > 64 ? new int[]{px, py} : CORNERS[s.type];   // shy when close
            }
        }
    }

    // =====================================================================================
    // drawing
    // =====================================================================================
    private float wx(float col) {
        return OX + col * T;
    }

    private float wy(float row) {
        return OY + (H - row) * T;
    }

    private void draw() {
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        ShapeRenderer sr = GameApp.getShapeRenderer();
        sr.setColor(BG);
        sr.rect(0, 0, getWorldWidth(), getWorldHeight());
        drawMaze(sr);
        for (Shadow s : shadows) {
            if (s != null && s.active) drawShadow(sr, s);
        }
        drawHearts(sr);
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        drawAgeha();
        GameApp.endSpriteRendering();

        GameApp.startSpriteRendering();
        drawSidePanels();
        for (float[] p : popups) {
            smallFont.setColor(PINK.r, PINK.g, PINK.b, Math.min(1, p[3] * 2));
            String text = p[2] < 0 ? "+1 life" : String.valueOf((int) p[2]);
            drawCentered(smallFont, text, wx(p[0]), wy(p[1]) + 10 + (1 - p[3]) * 18);
        }
        if (state == READY) {
            textFont.setColor(PINK);
            drawCentered(textFont, "ROUND " + (round + 1), wx(9.5f), wy(11.3f));
        } else if (state == ROUND_CLEAR) {
            textFont.setColor(PINK);
            drawCentered(textFont, allPollen[round] ? "ALL POLLEN!" : (round + 1 >= ROUNDS ? "ALL CLEAR!" : "ROUND CLEAR"), wx(9.5f), wy(11.3f));
        }
        GameApp.endSpriteRendering();

        if (state == INTRO || state == WIN || state == LOSE || state == CHOICE) drawOverlay();
        GameApp.disableTransparency();
    }

    private void drawMaze(ShapeRenderer sr) {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                char c = grid[y][x];
                float px = wx(x), py = wy(y + 1);           // bottom-left corner of the tile
                if (c == '#') {
                    sr.setColor(HEDGE);
                    sr.rect(px, py, T, T);
                    sr.setColor(HEDGE_EDGE);
                    if (!isHedge(x, y - 1)) sr.rect(px, py + T - 3, T, 3);   // open above
                    if (!isHedge(x - 1, y)) sr.rect(px, py, 2, T);
                    if (!isHedge(x + 1, y)) sr.rect(px + T - 2, py, 2, T);
                    if (!isHedge(x, y + 1)) {
                        sr.setColor(HEDGE_SHADOW);
                        sr.rect(px, py, T, 4);
                    }
                    if ((x * 7 + y * 3) % 5 == 0) {
                        sr.setColor(LEAF);
                        sr.circle(px + 16, py + 16, 4, 10);
                    }
                } else if (c == '-') {
                    sr.setColor(PINK);
                    sr.rect(px, py + T / 2 - 3, T, 6);
                } else if (c == '.') {
                    sr.setColor(POLLEN);
                    sr.circle(px + T / 2, py + T / 2, 3.5f, 10);
                } else if (c == 'o') {
                    drawShoe(sr, px + T / 2, py + T / 2);
                } else if (c == 'h') {
                    drawPotion(sr, px + T / 2, py + T / 2);
                }
            }
        }
    }

    private boolean isHedge(int x, int y) {
        if (y < 0 || y >= H || x < 0 || x >= W) return true;
        return grid[y][x] == '#';
    }

    /** The big pickup: one of the ghost girl's little red shoes, glowing softly. */
    private void drawShoe(ShapeRenderer sr, float cx, float cy) {
        float s = 1 + (float) Math.sin(time * 5) * 0.12f;
        cy += (float) Math.sin(time * 3) * 1.5f;
        sr.setColor(HEART_RED.r, HEART_RED.g, HEART_RED.b, 0.22f);
        sr.circle(cx, cy, 15 * s, 20);
        sr.setColor(TIE_RED);
        sr.rect(cx - 9 * s, cy - 6 * s, 18 * s, 6 * s);               // sole and front
        sr.circle(cx + 7 * s, cy - 3 * s, 4 * s, 12);                 // round toe
        sr.rect(cx - 9 * s, cy - 6 * s, 6 * s, 12 * s);               // heel and back
        sr.setColor(HEART_RED);
        sr.rect(cx - 3 * s, cy + 1 * s, 9 * s, 2 * s);                // strap
        sr.setColor(MOON);
        sr.circle(cx + 5 * s, cy + 2 * s, 1.6f * s, 8);               // buckle
        sr.rect(cx - 8 * s, cy + 3 * s, 3 * s, 1.5f * s);             // shine
    }

    /** Extra life: a small potion bottle that bobs up and down. */
    private void drawPotion(ShapeRenderer sr, float cx, float cy) {
        cy += (float) Math.sin(time * 4) * 2;
        sr.setColor(0, 0, 0, 0.3f);
        sr.ellipse(cx - 9, cy - 15, 18, 5);
        sr.setColor(PINK.r, PINK.g, PINK.b, 0.25f);
        sr.circle(cx, cy - 3, 13, 20);                                // glow
        sr.setColor(INK);
        sr.circle(cx, cy - 4, 9, 20);                                 // glass
        sr.setColor(HEART_RED);
        sr.circle(cx, cy - 5, 7, 20);                                 // red drink
        sr.setColor(INK);
        sr.rect(cx - 3, cy + 4, 6, 6);                                // neck
        sr.setColor(PATTY);
        sr.rect(cx - 4, cy + 9, 8, 4);                                // cork
        sr.setColor(MOON);
        sr.circle(cx - 3, cy - 2, 1.8f, 8);                           // shine
    }

    /** (Not used any more: the shoes took the stars' place.) */
    private void drawStar(ShapeRenderer sr, float cx, float cy) {
        float s = 1 + (float) Math.sin(time * 5) * 0.15f;
        sr.setColor(STAR.r, STAR.g, STAR.b, 0.2f);
        sr.circle(cx, cy, 15 * s, 20);
        float outer = 12 * s, inner = 5 * s;
        double turn = time * 0.8;
        sr.setColor(STAR);
        for (int i = 0; i < 5; i++) {                  // 5 points, each a triangle from the middle
            double a = turn + Math.PI * 2 * i / 5 + Math.PI / 2;
            double l = a - Math.PI / 5, r = a + Math.PI / 5;
            sr.triangle(cx + (float) Math.cos(a) * outer, cy + (float) Math.sin(a) * outer,
                    cx + (float) Math.cos(l) * inner, cy + (float) Math.sin(l) * inner,
                    cx + (float) Math.cos(r) * inner, cy + (float) Math.sin(r) * inner);
        }
        sr.circle(cx, cy, inner, 12);
        sr.setColor(MOON);
        sr.circle(cx - 1.5f * s, cy + 1.5f * s, 1.8f * s, 8);
    }

    /** Extra life: a little burger that bobs up and down (drawn from the top down, so each layer covers the one above). */
    private void drawBurger(ShapeRenderer sr, float cx, float cy) {
        cy += (float) Math.sin(time * 4) * 2;
        sr.setColor(0, 0, 0, 0.3f);
        sr.ellipse(cx - 10, cy - 15, 20, 5);
        sr.setColor(BUN);
        sr.circle(cx, cy + 2, 10, 20);                   // top bun
        sr.setColor(MOON);                               // sesame seeds
        sr.rect(cx - 5, cy + 7, 2, 1.5f);
        sr.rect(cx + 1, cy + 9, 2, 1.5f);
        sr.rect(cx + 4, cy + 5, 2, 1.5f);
        sr.setColor(LETTUCE);
        for (int i = 0; i < 5; i++) sr.circle(cx - 9 + i * 4.5f, cy - 1, 2.4f, 8);
        sr.setColor(PATTY);
        sr.rect(cx - 11, cy - 7, 22, 5);
        sr.setColor(CHEESE);
        sr.triangle(cx - 10, cy - 2, cx + 10, cy - 2, cx + 3, cy - 6);
        sr.setColor(BUN);
        sr.rect(cx - 10, cy - 12, 20, 5);                // bottom bun
    }

    /** A red heart for each life (next to "Lives" in the left panel). */
    private void drawHearts(ShapeRenderer sr) {
        for (int i = 0; i < lives; i++) {
            float x = 160 + i * 30, y = 428;
            sr.setColor(HEART_RED);
            sr.circle(x - 5, y + 3, 6, 14);
            sr.circle(x + 5, y + 3, 6, 14);
            sr.triangle(x - 10.8f, y + 1, x + 10.8f, y + 1, x, y - 11);
            sr.setColor(1, 1, 1, 0.5f);
            sr.circle(x - 6, y + 5, 1.8f, 8);
        }
    }

    /**
     * The shadows look like the grown-ups of Ageha's house: the father (broad shoulders, long coat,
     * red tie) and the mother (long hair, dress, red lips). Dark figures with a red glow and glowing eyes.
     */
    private void drawShadow(ShapeRenderer sr, Shadow s) {
        float cx = wx(s.x), cy = wy(s.y);
        if (s.mode == Shadow.HOME) cy += (float) Math.sin(time * 5 + s.type) * 3;
        boolean father = s.type % 2 == 0;
        int dir = s.dir == NONE ? L : s.dir;
        float ex = DX[dir] * 1.5f, ey = -DY[dir] * 1.5f;          // the eyes look where it goes
        if (s.mode == Shadow.EYES) {                                // chased away: only the eyes fly home
            drawShadowEyes(sr, cx, cy + 12, ex, ey, father, false);
            return;
        }
        boolean blink = s.scared && scared < 1.5f && ((int) (time * 6)) % 2 == 0;
        Color body = s.scared ? (blink ? INK : SCARED) : (father ? FATHER : MOTHER);
        Color glow = father ? FATHER_GLOW : MOTHER_GLOW;
        float wave = time * 8;

        sr.setColor(0, 0, 0, 0.35f);
        sr.ellipse(cx - 11, cy - 18, 22, 6);                       // shadow on the floor
        if (!s.scared) {
            sr.setColor(glow.r, glow.g, glow.b, 0.22f);
            sr.circle(cx, cy + 2, 19, 24);                          // red glow around the figure
        }
        if (father) {
            sr.setColor(body);
            sr.rect(cx - 9, cy - 10, 18, 16);                       // long coat
            sr.rect(cx - 13, cy + 2, 26, 6);                        // broad shoulders
            for (int i = 0; i < 4; i++) {                           // the coat fades into smoke
                sr.circle(cx - 7.5f + i * 5, cy - 10 + (float) Math.sin(wave + i * 1.7f) * 2, 3, 8);
            }
            sr.circle(cx, cy + 13, 6.5f, 16);                       // head
            sr.rect(cx - 6.5f, cy + 13, 13, 5);                     // short flat hair
            if (!s.scared) {
                sr.setColor(COLLAR);
                sr.triangle(cx - 4.5f, cy + 8, cx, cy + 8, cx - 1, cy + 4.5f);
                sr.triangle(cx, cy + 8, cx + 4.5f, cy + 8, cx + 1, cy + 4.5f);
                sr.setColor(TIE_RED);
                sr.triangle(cx - 2.2f, cy + 7, cx + 2.2f, cy + 7, cx, cy - 5);
            }
        } else {
            sr.setColor(s.scared ? body : HAIR);
            sr.ellipse(cx - 9.5f, cy - 5, 19, 25);                  // long hair behind her
            sr.setColor(body);
            sr.triangle(cx - 13, cy - 10, cx + 13, cy - 10, cx, cy + 9);   // dress
            sr.rect(cx - 5, cy, 10, 7);                             // body
            for (int i = 0; i < 5; i++) {                           // the hem fades into smoke
                sr.circle(cx - 10 + i * 5, cy - 10 + (float) Math.sin(wave + i * 1.7f) * 2, 2.8f, 8);
            }
            sr.circle(cx, cy + 12.5f, 6, 16);                       // head
            sr.setColor(s.scared ? body : HAIR);
            sr.rect(cx - 6.5f, cy + 14, 13, 4.5f);                  // fringe
            if (!s.scared) {
                sr.setColor(TIE_RED);
                sr.rect(cx - 2 + ex * 0.5f, cy + 8.3f, 4, 1.6f);    // red lips
            }
        }
        drawShadowEyes(sr, cx, cy + 12.5f, ex, ey, father, s.scared);
    }

    private void drawShadowEyes(ShapeRenderer sr, float cx, float cy, float ex, float ey, boolean father, boolean afraid) {
        if (afraid) {                                               // scared: small white eyes, wobbly mouth
            sr.setColor(MOON);
            sr.rect(cx - 4, cy, 2, 2);
            sr.rect(cx + 2, cy, 2, 2);
            for (int i = 0; i < 4; i++) sr.rect(cx - 4 + i * 2.2f, cy - 4 + (i % 2) * 1.2f, 1.6f, 1.2f);
            return;
        }
        sr.setColor(EYE_GLOW.r, EYE_GLOW.g, EYE_GLOW.b, 0.35f);
        sr.circle(cx - 2.6f + ex, cy + ey, 3.2f, 10);
        sr.circle(cx + 2.6f + ex, cy + ey, 3.2f, 10);
        sr.setColor(EYE_GLOW);
        float h = father ? 2f : 1.3f;                               // her eyes are thin and narrow
        sr.rect(cx - 4.2f + ex, cy - h / 2 + ey, 3.2f, h);
        sr.rect(cx + 1 + ex, cy - h / 2 + ey, 3.2f, h);
    }

    private void drawAgeha() {
        if (state == INTRO) return;
        String facing = "left";
        int d = ageha.dir == NONE ? wanted : ageha.dir;
        if (d == R) facing = "right";
        else if (d == U) facing = "up";
        else if (d == D) facing = "down";
        sprite.placeFeetAt(wx(ageha.x), wy(ageha.y) - 14, facing);
        if (ageha.dir != NONE && state == PLAY) sprite.showWalking(flownDistance);
        else sprite.stop();
        if (state == DYING) {                                 // fades away
            float a = Math.max(0, 1 - stateTime / 1.2f);
            sprite.tint.set(1, 1, 1, a);
        } else {
            sprite.tint.set(Color.WHITE);
        }
        sprite.draw(null);
        sprite.tint.set(Color.WHITE);
    }

    private void drawSidePanels() {
        float left = 60, right = OX + W * T + 40;
        titleFont.setColor(PINK);
        titleFont.draw(GameApp.getSpriteBatch(), "Shadow", left, 640);
        titleFont.draw(GameApp.getSpriteBatch(), "Garden", left, 595);

        textFont.setColor(INK);
        textFont.draw(GameApp.getSpriteBatch(), "Round " + (round + 1) + " / " + ROUNDS, left, 520);
        textFont.draw(GameApp.getSpriteBatch(), "Score " + score, left, 480);
        textFont.draw(GameApp.getSpriteBatch(), "Lives", left, 440);      // the hearts are drawn in drawHearts
        textFont.setColor(DIM);
        textFont.draw(GameApp.getSpriteBatch(), "Shoes " + shoesLeft + "   Pollen " + pollenLeft, left, 400);
        if (scared > 0 && state == PLAY) {
            textFont.setColor(STAR);
            textFont.draw(GameApp.getSpriteBatch(), "Scared " + (int) Math.ceil(scared) + "s", left, 360);
        }
        if (shoesDone && state == PLAY) {
            textFont.setColor(PINK);
            textFont.draw(GameApp.getSpriteBatch(), "[Enter] next round", left, 320);
        }

        smallFont.setColor(DIM);
        String[] help = {"Arrows / WASD", "  fly", "Shoe", "  find all to clear", "  scares the shadows", "Potion", "  +1 life", "Esc", "  back to Bluma"};
        for (int i = 0; i < help.length; i++) {
            smallFont.draw(GameApp.getSpriteBatch(), help[i], right, 640 - i * 28);
        }
        smallFont.setColor(INK);
        smallFont.draw(GameApp.getSpriteBatch(), "Shadows: " + SHADOWS[round], right, 370);
    }

    private void drawOverlay() {
        GameApp.enableTransparency();                 // SpriteBatch.end() turns blending off again
        GameApp.startShapeRenderingFilled();
        GameApp.getShapeRenderer().setColor(DARKEN);
        GameApp.getShapeRenderer().rect(0, 0, getWorldWidth(), getWorldHeight());
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        float cx = getWorldWidth() / 2;
        if (state == INTRO) {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "Shadow Garden", cx, 520);
            textFont.setColor(INK);
            drawCentered(textFont, "The shadows took the ghost girl's shoes into the garden.", cx, 440);
            drawCentered(textFont, "Find every shoe to clear a round. A shoe scares the shadows:", cx, 400);
            drawCentered(textFont, "then you can chase them away.", cx, 365);
            drawCentered(textFont, "Eat ALL the pollen in every round for a hidden memory.", cx, 325);
            drawCentered(textFont, "3 rounds, 3 lives in every round. A potion gives +1 life.", cx, 285);
            textFont.setColor(PINK);
            drawCentered(textFont, "Press [Y] to start", cx, 230);
        } else if (state == CHOICE) {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "All shoes found!", cx, 470);
            textFont.setColor(INK);
            drawCentered(textFont, pollenLeft + " pollen left in the garden.", cx, 410);
            drawCentered(textFont, "Eat it all in every round for a hidden memory.", cx, 375);
            textFont.setColor(PINK);
            drawCentered(textFont, "[C] keep collecting      [Enter] next round", cx, 300);
        } else if (state == WIN) {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "You Win", cx, 460);
            textFont.setColor(PINK);
            if (gotHiddenItem()) {
                drawCentered(textFont, "Every shoe found, every flower clean: the little red shoes are yours.", cx, 405);
            } else {
                drawCentered(textFont, "You found all her shoes. Some pollen was left behind...", cx, 405);
            }
            textFont.setColor(INK);
            drawCentered(textFont, "Score " + score, cx, 370);
            drawCentered(textFont, "Press [Enter] to go back", cx, 300);
        } else {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "Game Over", cx, 440);
            textFont.setColor(INK);
            drawCentered(textFont, "Round " + (round + 1) + "  -  Score " + score, cx, 370);
            drawCentered(textFont, "Press [Y] to try this round again   [Esc] back", cx, 300);
        }
        GameApp.endSpriteRendering();
    }

    private void drawCentered(BitmapFont font, String text, float cx, float y) {
        layout.setText(font, text);
        font.draw(GameApp.getSpriteBatch(), text, cx - layout.width / 2, y);
    }
}
