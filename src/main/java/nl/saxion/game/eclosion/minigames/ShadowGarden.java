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

import java.util.ArrayList;

/**
 * MINIGAME 5 - "Shadow Garden" (Dawon). A Pac-Man style maze in three gardens side by side.
 *
 * The gardens are joined left to right (1, 2, 3). Walking off the side of a garden through an open path takes Ageha
 * into the next one; some openings are fake and end in a hedge. Two shadows that look like Ageha's father and mother
 * hunt him and follow him from garden to garden.
 *
 *  - Pass  : eat ALL the pollen in all three gardens, then escape through the gate (E) on the right of garden 3.
 *  - Hidden: pick up the pistol (g) in garden 3 and shoot both shadows (father and mother) before escaping.
 *            Then the memory item (the little red shoes, needed for the true ending) is given.
 *  - Shoes (o): the shadows and zombies are scared for a few seconds; then Ageha can chase them away.
 *  - Scarecrows (z) in gardens 2 and 3 stand still. When a shadow or a zombie touches one, it turns into a zombie
 *    that hunts Ageha too (slower than the shadows). The pistol also kills zombies and scarecrows.
 *  - Potion (h, garden 3): +1 life. 3 lives for the whole garden; game over = start again.
 *
 * Controls: arrow keys / WASD, Space = shoot (after finding the pistol). Esc = back to Bluma (it stays day).
 * Enter after winning = back, the night comes.
 *
 * Everything is drawn with shapes + the normal Ageha walk sprites, so no new images are needed.
 */
public class ShadowGarden extends ScalableGameScreen {

    // ---------- the gardens ----------
    // # = hedge, . = pollen, o = shoe (scares), h = potion (+1 life), g = pistol, z = scarecrow, - = door of the
    // shadow house, P = Ageha's start, E = the exit gate (opens when all the pollen is eaten), space = empty.
    private static final String[][] GARDENS = {
            {   // garden 1 (left): the shadow house, Ageha starts here
                    "###################",
                    "#........#........#",
                    "#.##.###.#.###.##.#",
                    "#o................o",
                    "#.##.#.#####.#.##.#",
                    "#....#...#...#....#",
                    "####.###.#.###.####",
                    "####.#       #.####",
                    "####.# ##-## #.####",
                    "#   .  #   #  .    ",
                    "####.# ##### #.####",
                    "####.#       #.####",
                    "####.# ##### #.####",
                    "#........#.........",
                    "#.##.###.#.###.##.#",
                    "#o.#.....P.....#...",
                    "##.#.#.#####.#.#.##",
                    "#....#...#...#....#",
                    "#.######.#.######.#",
                    "#.................#",
                    "###################"
            },
            {   // garden 2 (middle): scarecrows (z)
                    "###################",
                    "#...#.....#.......#",
                    "#.#.#.###.#.#####.#",
                    ".......z#.....#....",
                    "#.#####.#.###.#.#.#",
                    "#...#...#.#...#.#.#",
                    "###.#.###.#.###.#.#",
                    "#...#.....#.....#..",
                    "#.#####.#####.###.#",
                    "......#.........#..",
                    "#.###.#.#####.#.#.#",
                    "#.#...#...#...#...#",
                    "#.#.#####.#.#####.#",
                    "#.#....z..#.......#",
                    "#.####.####.###.#.#",
                    "..o.#.......#...#o.",
                    "###.#.#####.#.###.#",
                    "....#...#...#..z..#",
                    "#.#####.#.#####.#.#",
                    "#.......#.........#",
                    "###################"
            },
            {   // garden 3 (right): the pistol (g), one potion (h), the exit gate (E)
                    "###################",
                    "#.......#.........#",
                    "#.#####.#.#####.#.#",
                    "#.....#...z.#...#.#",
                    "#.###.#.###.#.#.#.#",
                    "#...#.#...#...#...#",
                    "###.#.###.#.#####.#",
                    "#...#...#.#.#.....#",
                    "#.#.###.#.#.#.###.#",
                    "..#...#.z...#...#.E",
                    "#.###.#####.###.#.#",
                    "#...#.......#.....#",
                    "###.#.#####.#.###.#",
                    "#o..#.#.g.#.#.#..o#",
                    "#.###.#.#.#.#.#.###",
                    "..#...#...#...#...#",
                    "#.#.#####.#####.#.#",
                    "#.#...z.....h.#.#.#",
                    "#.###.#####.###.#.#",
                    "#.....#.........#..",
                    "###################"
            }
    };
    private static final int MW = 19, H = 21;                 // one garden
    private static final int GARDENS_N = 3, GW = MW * GARDENS_N;
    private static final float T = 32;                        // one tile in world units
    private static final float OX = (1280 - MW * T) / 2f;     // the garden Ageha is in, in the middle of the screen
    private static final float OY = (720 - H * T) / 2f;
    private static final int DOOR_X = 9, DOOR_Y = 8, HOUSE_Y = 9;

    // ---------- tuning ----------
    private static final float AGEHA_SPEED = 6.5f;            // tiles per second
    private static final float SHADOW_SPEED = 0.68f;          // compared to Ageha
    private static final float ZOMBIE_SPEED = 0.5f;
    private static final float SCARED_TIME = 7f;              // seconds after a shoe
    private static final float SCATTER_TIME = 8f;             // shadows go to their corner of Ageha's garden
    private static final float CHASE_TIME = 13f;              // shadows hunt Ageha
    private static final float MOTHER_WAIT = 5f;              // seconds before the mother leaves the house
    private static final float TURN_TIME = 0.8f;              // a scarecrow becoming a zombie
    private static final int START_LIVES = 3, MAX_LIVES = 5;
    private static final int PISTOL_AMMO = 8;
    private static final float BULLET_SPEED = 16f;            // tiles per second
    private static final float SHOT_GAP = 0.35f;

    // ---------- music and sounds (made for this minigame by Dawon, see audio/CREDITS_Dawon.txt) ----------
    private static final String THEME = "audio/music_minigame5_shadow_garden.ogg";
    private static final String SND_POLLEN = "sfx_sg_pollen", SND_STAR = "sfx_sg_star", SND_BURGER = "sfx_sg_burger",
            SND_CHASE = "sfx_sg_chase", SND_CAUGHT = "sfx_sg_caught", SND_CLEAR = "sfx_sg_clear",
            SND_WIN = "sfx_sg_win", SND_LOSE = "sfx_sg_lose", SND_READY = "sfx_sg_ready";
    private static final String[] SOUNDS = {SND_POLLEN, SND_STAR, SND_BURGER, SND_CHASE, SND_CAUGHT, SND_CLEAR,
            SND_WIN, SND_LOSE, SND_READY};
    private boolean highPollen = false;                  // the pollen blip goes up and down: tik-tok

    // L, R, U, D (grid rows go DOWN, so up = -1)
    private static final int[] DX = {-1, 1, 0, 0};
    private static final int[] DY = {0, 0, -1, 1};
    private static final int[] OPP = {1, 0, 3, 2};
    private static final int NONE = -1, L = 0, R = 1, U = 2, D = 3;

    // ---------- states ----------
    private static final int INTRO = 0, READY = 1, PLAY = 2, DYING = 3, WIN = 5, LOSE = 6;
    private int state = INTRO;
    private float stateTime = 0;

    // ---------- game ----------
    private final char[][] grid = new char[H][GW];
    private int pollenLeft;
    private int lives = START_LIVES;
    private int score = 0;
    private float scared = 0;            // > 0 = shadows and zombies are scared
    private int eatenInARow = 0;
    private float modeTime = 0;
    private boolean scatter = true;
    private float time = 0;
    private boolean hasPistol = false;
    private int ammo = 0;
    private float shotWait = 0;
    private int parentsStopped = 0;      // 2 = the hidden ending
    private boolean hidden = false;      // decided when Ageha escapes

    private final Mover ageha = new Mover();
    private int wanted = L;              // the direction the player pressed last
    private float flownDistance = 0;     // for the walk animation
    private final ArrayList<Shadow> monsters = new ArrayList<>();   // [0] father, [1] mother, then the scarecrows
    private final ArrayList<float[]> bullets = new ArrayList<>();   // {x, y, dir}

    private final AgehaWalker sprite = new AgehaWalker(46);
    private BitmapFont titleFont, textFont, smallFont;
    private final GlyphLayout layout = new GlyphLayout();
    private final ArrayList<float[]> popups = new ArrayList<>();   // {x, y, points, lifetime}

    // ---------- colours ----------
    private static final Color BG = new Color(0x0e0c1dff);
    private static final Color HEDGE = new Color(0x2b2140ff);
    private static final Color HEDGE_EDGE = new Color(0x7d62b0ff);
    private static final Color HEDGE_SHADOW = new Color(0x120e22ff);
    private static final Color LEAF = new Color(0x4a6a4a66);
    private static final Color PINK = new Color(0xf2a3c4ff);
    private static final Color POLLEN = new Color(0xf6c6daff);
    private static final Color MOON = new Color(0xfbe9f2ff);
    private static final Color INK = new Color(0xefe8f4ff);
    private static final Color DIM = new Color(0xa99cbcff);
    private static final Color SCARED = new Color(0x4a6fc4ff);
    private static final Color STAR = new Color(0xffe27aff);
    private static final Color HEART_RED = new Color(0xe0303fff);
    private static final Color PATTY = new Color(0x5a3222ff);
    private static final Color DARKEN = new Color(0, 0, 0, 0.6f);
    private static final Color FATHER = new Color(0x5a4e66ff);
    private static final Color MOTHER = new Color(0x6e3a66ff);
    private static final Color HAIR = new Color(0x2a1a2cff);
    private static final Color FATHER_GLOW = new Color(0xc0283cff);
    private static final Color MOTHER_GLOW = new Color(0xd04a8aff);
    private static final Color TIE_RED = new Color(0xc0283cff);
    private static final Color COLLAR = new Color(0xd8d0dcff);
    private static final Color EYE_GLOW = new Color(0xff4a5aff);
    private static final Color STRAW = new Color(0xc9a24aff);
    private static final Color SACK = new Color(0x9c8466ff);
    private static final Color POLE = new Color(0x5b4128ff);
    private static final Color ZOMBIE = new Color(0x5f7a4fff);
    private static final Color ZOMBIE_DARK = new Color(0x34452cff);
    private static final Color GUN = new Color(0x8c8c98ff);
    private static final Color GATE = new Color(0x9a8fb4ff);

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

        if ((state == INTRO || state == LOSE) && GameApp.isKeyJustPressed(Input.Keys.Y)) {
            newGame();
            setState(READY);
        } else if (state == PLAY && GameApp.isKeyJustPressed(Input.Keys.SPACE)) {
            shoot();
        }
    }

    // =====================================================================================
    // setting up
    // =====================================================================================
    private void newGame() {
        lives = START_LIVES;
        score = 0;
        hasPistol = false;
        ammo = 0;
        parentsStopped = 0;
        hidden = false;
        pollenLeft = 0;
        monsters.clear();
        Shadow father = new Shadow(), mother = new Shadow();
        father.type = Shadow.FATHER;
        mother.type = Shadow.MOTHER;
        monsters.add(father);
        monsters.add(mother);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < GW; x++) {
                char c = GARDENS[x / MW][y].charAt(x % MW);
                if (c == 'P') {
                    ageha.startX = x + 0.5f;
                    ageha.startY = y + 0.5f;
                    c = ' ';
                } else if (c == 'z') {                   // a scarecrow: stands still until a shadow touches it
                    Shadow z = new Shadow();
                    z.type = Shadow.ZOMBIE;
                    z.mode = Shadow.IDLE;
                    z.startX = x + 0.5f;
                    z.startY = y + 0.5f;
                    z.x = z.startX;
                    z.y = z.startY;
                    monsters.add(z);
                    c = ' ';
                }
                grid[y][x] = c;
                if (c == '.') pollenLeft++;
            }
        }
        placeActors();
    }

    /** Ageha and the monsters back to their start (at the beginning, or after losing a life). */
    private void placeActors() {
        ageha.x = ageha.startX;
        ageha.y = ageha.startY;
        ageha.dir = L;
        wanted = L;
        flownDistance = 0;
        sprite.stop();
        Shadow father = monsters.get(0), mother = monsters.get(1);
        if (father.mode != Shadow.DEAD) {               // the father starts outside, above the house
            father.x = 9.5f;
            father.y = 7.5f;
            father.dir = L;
            father.mode = Shadow.OUT;
        }
        if (mother.mode != Shadow.DEAD) {               // the mother waits in the house for a while
            mother.x = 8.5f;
            mother.y = HOUSE_Y + 0.5f;
            mother.dir = U;
            mother.mode = Shadow.HOME;
            mother.waitTime = MOTHER_WAIT;
        }
        for (int i = 2; i < monsters.size(); i++) {      // zombies go back to where their scarecrow stood
            Shadow z = monsters.get(i);
            if (z.mode == Shadow.DEAD || z.mode == Shadow.IDLE) continue;
            z.x = z.startX;
            z.y = z.startY;
            z.dir = NONE;
            z.mode = Shadow.OUT;
        }
        for (Shadow s : monsters) s.scared = false;
        bullets.clear();
        scared = 0;
        modeTime = 0;
        scatter = true;
        popups.clear();
    }

    private void setState(int s) {
        state = s;
        stateTime = 0;
        if (s == READY) {
            Bgm.play(THEME, 0.5f);                       // (keeps going if it is already playing)
            sound(SND_READY, 0.5f, 1f);
        } else if (s == DYING) {
            sound(SND_CAUGHT, 0.7f, 1f);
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
                if (lives <= 0) {
                    setState(LOSE);
                } else {
                    placeActors();
                    setState(READY);
                }
            }
            return;
        }
        if (state != PLAY) return;

        // scatter / chase switching (paused while the monsters are scared)
        if (scared > 0) {
            scared -= delta;
            if (scared <= 0) {
                for (Shadow s : monsters) s.scared = false;
            }
        } else {
            modeTime += delta;
            if (modeTime > (scatter ? SCATTER_TIME : CHASE_TIME)) {
                modeTime = 0;
                scatter = !scatter;
                for (int i = 0; i < 2; i++) {           // the shadows turn around when the mode changes
                    Shadow s = monsters.get(i);
                    if (s.mode == Shadow.OUT && s.dir != NONE) s.dir = OPP[s.dir];
                }
            }
        }
        if (shotWait > 0) shotWait -= delta;

        moveAgeha(delta);
        if (state != PLAY) return;                       // he escaped
        moveMonsters(delta);
        moveBullets(delta);
        infect();
        checkHits();
    }

    private void moveAgeha(float delta) {
        if (ageha.dir == NONE && canGo(ageha, wanted, false)) ageha.dir = wanted;
        if (ageha.dir != NONE && wanted == OPP[ageha.dir]) ageha.dir = wanted;   // turning around works at once
        float before = ageha.x + ageha.y;
        step(ageha, AGEHA_SPEED * delta, true, false);
        flownDistance += Math.abs(ageha.x + ageha.y - before) * T;
    }

    private void moveMonsters(float delta) {
        for (Shadow s : monsters) {
            if (s.mode == Shadow.DEAD || s.mode == Shadow.IDLE) continue;
            if (s.mode == Shadow.TURNING) {
                s.waitTime -= delta;
                if (s.waitTime <= 0) {
                    s.mode = Shadow.OUT;
                    s.dir = NONE;
                }
                continue;
            }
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
            float base = AGEHA_SPEED * (s.type == Shadow.ZOMBIE ? ZOMBIE_SPEED : SHADOW_SPEED);
            float speed = base;
            if (s.mode == Shadow.EYES) speed = AGEHA_SPEED * 2f;
            else if (s.scared) speed = base * 0.55f;
            step(s, speed * delta, false, s.mode != Shadow.OUT);
        }
    }

    /** A scarecrow that a shadow or a zombie touches turns into a zombie. */
    private void infect() {
        for (Shadow z : monsters) {
            if (z.mode != Shadow.IDLE) continue;
            for (Shadow s : monsters) {
                if (s == z || s.mode != Shadow.OUT) continue;
                float dx = s.x - z.x, dy = s.y - z.y;
                if (dx * dx + dy * dy < 0.8f * 0.8f) {
                    z.mode = Shadow.TURNING;
                    z.waitTime = TURN_TIME;
                    sound(SND_CHASE, 0.5f, 0.6f);
                    break;
                }
            }
        }
    }

    private void checkHits() {
        for (Shadow s : monsters) {
            if (s.mode != Shadow.OUT) continue;
            float dx = s.x - ageha.x, dy = s.y - ageha.y;
            if (dx * dx + dy * dy < 0.7f * 0.7f) {
                if (s.scared) {
                    s.scared = false;
                    if (s.type == Shadow.ZOMBIE) s.mode = Shadow.DEAD;   // a zombie falls apart
                    else s.mode = Shadow.EYES;           // only a shadow's eyes fly back home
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

    // ---------- the pistol ----------
    private void shoot() {
        if (!hasPistol || ammo <= 0 || shotWait > 0) return;
        int d = ageha.dir == NONE ? wanted : ageha.dir;
        bullets.add(new float[]{ageha.x, ageha.y, d});
        ammo--;
        shotWait = SHOT_GAP;
        sound(SND_CHASE, 0.7f, 1.8f);
    }

    private void moveBullets(float delta) {
        for (int i = bullets.size() - 1; i >= 0; i--) {
            float[] b = bullets.get(i);
            int d = (int) b[2];
            b[0] += DX[d] * BULLET_SPEED * delta;
            b[1] += DY[d] * BULLET_SPEED * delta;
            int tx = (int) Math.floor(b[0]), ty = (int) Math.floor(b[1]);
            if (wall(tx, ty, false, false)) {
                bullets.remove(i);
                continue;
            }
            for (Shadow s : monsters) {
                if (s.mode == Shadow.DEAD || s.mode == Shadow.EYES || s.mode == Shadow.HOME) continue;
                float dx = s.x - b[0], dy = s.y - b[1];
                if (dx * dx + dy * dy < 0.6f * 0.6f) {
                    s.mode = Shadow.DEAD;
                    s.scared = false;
                    bullets.remove(i);
                    sound(SND_CLEAR, 0.6f, 1.3f);
                    if (s.type == Shadow.ZOMBIE) {
                        score += 300;
                        popups.add(new float[]{s.x, s.y, 300, 1f});
                    } else {
                        parentsStopped++;
                        score += 1000;
                        popups.add(new float[]{s.x, s.y, 1000, 1.4f});
                    }
                    break;
                }
            }
        }
    }

    private void eat(Mover m) {
        int x = tileX(m), y = tileY(m);
        if (x < 0 || x >= GW || y < 0 || y >= H) return;
        char c = grid[y][x];
        if (c == '.') {
            grid[y][x] = ' ';
            highPollen = !highPollen;
            sound(SND_POLLEN, 0.22f, highPollen ? 1.12f : 1f);
            score += 10;
            pollenLeft--;
            if (pollenLeft == 0) sound(SND_CLEAR, 0.6f, 1f);      // the gate opens
        } else if (c == 'h') {                    // potion: one extra life
            grid[y][x] = ' ';
            if (lives < MAX_LIVES) lives++;
            sound(SND_BURGER, 0.6f, 1f);
            popups.add(new float[]{m.x, m.y, -1, 1.2f});
        } else if (c == 'g') {                    // the pistol: Space shoots
            grid[y][x] = ' ';
            hasPistol = true;
            ammo = PISTOL_AMMO;
            sound(SND_STAR, 0.6f, 0.8f);
            popups.add(new float[]{m.x, m.y, -2, 1.6f});
        } else if (c == 'o') {                    // a shoe: everything that hunts him is scared for a while
            grid[y][x] = ' ';
            score += 50;
            scared = SCARED_TIME;
            sound(SND_STAR, 0.6f, 1f);
            eatenInARow = 0;
            for (Shadow s : monsters) {
                if (s.mode == Shadow.OUT) {
                    s.scared = true;
                    if (s.dir != NONE) s.dir = OPP[s.dir];
                }
            }
        } else if (c == 'E' && pollenLeft <= 0) { // out through the gate: won
            hidden = parentsStopped >= 2;
            setState(WIN);
            TimeOfDay.minigamePlayed();           // won (passed): back in the hall the night comes
            if (hidden) Items.give(Items.RED_SHOES);   // both shadows stopped: the memory item
        }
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
        static final int FATHER = 0, MOTHER = 1, ZOMBIE = 2;
        static final int HOME = 0, LEAVING = 1, OUT = 2, EYES = 3, IDLE = 4, TURNING = 5, DEAD = 6;
        int type;
        int mode = OUT;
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

    /** Is this tile a wall? Outside the gardens is a wall. ghost = may pass the door; the gate only lets Ageha out. */
    private boolean wall(int x, int y, boolean ghost, boolean isAgeha) {
        if (y < 0 || y >= H || x < 0 || x >= GW) return true;
        char c = grid[y][x];
        if (c == 'E') return !(isAgeha && pollenLeft <= 0);
        return c == '#' || (c == '-' && !ghost);
    }

    private char tileAt(int x, int y) {
        if (y < 0 || y >= H || x < 0 || x >= GW) return '#';
        return grid[y][x];
    }

    private boolean canGo(Mover m, int dir, boolean ghost) {
        if (dir == NONE) return false;
        return !wall(tileX(m) + DX[dir], tileY(m) + DY[dir], ghost, m == ageha);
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
                if (state != PLAY) return;
                if (m.dir == NONE) return;
                if (!canGo(m, m.dir, ghostPass)) {
                    if (isAgeha) m.dir = NONE;       // Ageha stops at a wall
                    return;
                }
                float move = Math.min(dist, 1f);
                m.x += DX[m.dir] * move;
                m.y += DY[m.dir] * move;
                dist -= move;
                if (move < 1f) return;
                continue;
            }
            int dx = DX[m.dir], dy = DY[m.dir];
            float toMiddle = dx != 0 ? (dx > 0 ? mx - m.x : m.x - mx) : (dy > 0 ? my - m.y : m.y - my);
            if (toMiddle <= 0) toMiddle += 1;
            if (dist < toMiddle) {
                m.x += dx * dist;
                m.y += dy * dist;
                return;
            }
            m.x += dx * toMiddle;
            m.y += dy * toMiddle;
            dist -= toMiddle;
            m.x = middle(m.x);
            m.y = middle(m.y);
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
            s.dir = pathTo(s, DOOR_X, DOOR_Y - 1, true);
            return;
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

        int[] options = new int[4];
        int n = 0;
        for (int d : new int[]{U, L, D, R}) {          // this order breaks ties like the original game
            if (s.dir != NONE && d == OPP[s.dir]) continue;
            if (wall(tx + DX[d], ty + DY[d], false, false)) continue;
            if (tileAt(tx + DX[d], ty + DY[d]) == '-') continue;
            options[n++] = d;
        }
        if (n == 0) {                                // dead end: turn around
            s.dir = s.dir == NONE ? U : OPP[s.dir];
            return;
        }
        if (s.scared) {                              // scared: wander randomly
            s.dir = options[GameApp.randomInt(0, n)];
            return;
        }
        // zombies, and shadows in another garden than Ageha: follow him the real way through the hedges
        boolean otherGarden = tx / MW != tileX(ageha) / MW;
        if (s.type == Shadow.ZOMBIE || otherGarden) {
            int d = pathTo(s, tileX(ageha), tileY(ageha), false);
            if (d != NONE) {
                s.dir = d;
                return;
            }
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

    /** Where each shadow wants to go (straight line; used inside Ageha's garden). */
    private int[] target(Shadow s) {
        int garden = Math.min(GARDENS_N - 1, Math.max(0, tileX(ageha) / MW)) * MW;
        if (scatter) {                                // the father to the top right, the mother to the bottom left
            return s.type == Shadow.FATHER ? new int[]{garden + 17, -1} : new int[]{garden + 1, H};
        }
        int px = tileX(ageha), py = tileY(ageha);
        int ad = ageha.dir == NONE ? wanted : ageha.dir;
        if (s.type == Shadow.MOTHER) return new int[]{px + DX[ad] * 4, py + DY[ad] * 4};   // 4 tiles in front of him
        return new int[]{px, py};                                                    // straight at Ageha
    }

    /** First step of the shortest way to (gx, gy) through the hedges (breadth-first search), or NONE. */
    private int pathTo(Shadow s, int gx, int gy, boolean ghost) {
        int sx = tileX(s), sy = tileY(s);
        if (sx == gx && sy == gy) return NONE;
        int[] first = new int[GW * H];
        java.util.Arrays.fill(first, -2);
        int[] queue = new int[GW * H];
        int head = 0, tail = 0;
        first[sy * GW + sx] = -1;
        queue[tail++] = sy * GW + sx;
        while (head < tail) {
            int cur = queue[head++];
            int cx = cur % GW, cy = cur / GW;
            for (int d = 0; d < 4; d++) {
                int nx = cx + DX[d], ny = cy + DY[d];
                if (wall(nx, ny, ghost, false)) continue;
                int k = ny * GW + nx;
                if (first[k] != -2) continue;
                first[k] = first[cur] == -1 ? d : first[cur];
                if (nx == gx && ny == gy) return first[k];
                queue[tail++] = k;
            }
        }
        return NONE;
    }

    // =====================================================================================
    // drawing
    // =====================================================================================
    /** The garden Ageha is in (0, 1, 2): only this one is on the screen. */
    private int view() {
        return Math.min(GARDENS_N - 1, Math.max(0, tileX(ageha) / MW));
    }

    private boolean inView(float x) {
        int g = (int) Math.floor(x) / MW;
        return x >= 0 && g == view();
    }

    private float wx(float col) {
        return OX + (col - view() * MW) * T;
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
        for (Shadow s : monsters) {
            if (s.mode == Shadow.DEAD || !inView(s.x)) continue;
            if (s.type == Shadow.ZOMBIE) drawZombie(sr, s);
            else drawShadow(sr, s);
        }
        sr.setColor(STAR);
        for (float[] b : bullets) {
            if (inView(b[0])) sr.circle(wx(b[0]), wy(b[1]), 4, 10);
        }
        drawHearts(sr);
        drawGardenDots(sr);
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        drawAgeha();
        GameApp.endSpriteRendering();

        GameApp.startSpriteRendering();
        drawSidePanels();
        for (float[] p : popups) {
            if (!inView(p[0])) continue;
            smallFont.setColor(PINK.r, PINK.g, PINK.b, Math.min(1, p[3] * 2));
            String text = p[2] == -1 ? "+1 life" : p[2] == -2 ? "Pistol! [Space]" : String.valueOf((int) p[2]);
            drawCentered(smallFont, text, wx(p[0]), wy(p[1]) + 10 + (1 - p[3]) * 18);
        }
        if (state == READY) {
            textFont.setColor(PINK);
            drawCentered(textFont, "READY", wx(view() * MW + 9.5f), wy(11.3f));
        }
        GameApp.endSpriteRendering();

        if (state == INTRO || state == WIN || state == LOSE) drawOverlay();
        GameApp.disableTransparency();
    }

    private void drawMaze(ShapeRenderer sr) {
        int from = view() * MW;
        for (int y = 0; y < H; y++) {
            for (int x = from; x < from + MW; x++) {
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
                } else if (c == 'g') {
                    drawPistol(sr, px + T / 2, py + T / 2);
                } else if (c == 'E') {
                    drawGate(sr, px, py);
                }
            }
        }
    }

    private boolean isHedge(int x, int y) {
        if (y < 0 || y >= H || x < 0 || x >= GW) return true;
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

    /** The pistol lying on the path: grey, with a soft glow so it can be seen. */
    private void drawPistol(ShapeRenderer sr, float cx, float cy) {
        cy += (float) Math.sin(time * 3) * 1.5f;
        sr.setColor(STAR.r, STAR.g, STAR.b, 0.18f);
        sr.circle(cx, cy, 14, 20);
        sr.setColor(GUN);
        sr.rect(cx - 10, cy + 1, 18, 5);                              // barrel
        sr.rect(cx - 10, cy - 7, 6, 9);                               // grip
        sr.setColor(PATTY);
        sr.rect(cx - 9, cy - 6, 4, 6);                                // wooden grip
        sr.setColor(MOON);
        sr.rect(cx - 8, cy + 4, 12, 1.5f);                            // shine
    }

    /** The way out on the right of garden 3: bars while pollen is left, a glowing open arch when it is all eaten. */
    private void drawGate(ShapeRenderer sr, float px, float py) {
        boolean open = pollenLeft <= 0;
        if (open) {
            float pulse = 0.25f + 0.15f * (float) Math.sin(time * 4);
            sr.setColor(PINK.r, PINK.g, PINK.b, pulse);
            sr.circle(px + T / 2, py + T / 2, 20, 24);
            sr.setColor(MOON);
            sr.rect(px + 4, py + 2, T - 8, T - 4);
        } else {
            sr.setColor(HEDGE_SHADOW);
            sr.rect(px, py, T, T);
            sr.setColor(GATE);
            for (int i = 0; i < 4; i++) sr.rect(px + 3 + i * 8, py, 3, T);   // bars
            sr.rect(px, py + T - 5, T, 3);
            sr.setColor(STAR);
            sr.rect(px + T / 2 - 4, py + T / 2 - 5, 8, 7);                 // lock
        }
    }

    /** A scarecrow (still), a scarecrow turning (shaking), or a zombie (green, arms out). */
    private void drawZombie(ShapeRenderer sr, Shadow z) {
        float cx = wx(z.x), cy = wy(z.y);
        if (z.mode == Shadow.TURNING) cx += (float) Math.sin(time * 40) * 2;
        sr.setColor(0, 0, 0, 0.35f);
        sr.ellipse(cx - 10, cy - 17, 20, 5);
        if (z.mode == Shadow.IDLE || z.mode == Shadow.TURNING) {
            sr.setColor(POLE);
            sr.rect(cx - 1.5f, cy - 16, 3, 26);                       // pole
            sr.rect(cx - 13, cy + 3, 26, 3);                          // arms
            sr.setColor(STRAW);
            sr.triangle(cx - 15, cy + 2, cx - 11, cy + 7, cx - 11, cy + 2);
            sr.triangle(cx + 15, cy + 2, cx + 11, cy + 7, cx + 11, cy + 2);
            sr.setColor(z.mode == Shadow.TURNING ? ZOMBIE : SACK);
            sr.circle(cx, cy + 12, 6.5f, 14);                         // sack head
            sr.setColor(POLE);
            sr.triangle(cx - 9, cy + 16, cx + 9, cy + 16, cx, cy + 24);    // hat
            sr.setColor(z.mode == Shadow.TURNING ? EYE_GLOW : HEDGE_SHADOW);
            sr.rect(cx - 3.5f, cy + 12, 2, 2);
            sr.rect(cx + 1.5f, cy + 12, 2, 2);
            return;
        }
        boolean blink = z.scared && scared < 1.5f && ((int) (time * 6)) % 2 == 0;
        Color body = z.scared ? (blink ? INK : SCARED) : ZOMBIE;
        float bob = (float) Math.sin(time * 7 + z.startX) * 1.5f;
        sr.setColor(z.scared ? body : ZOMBIE_DARK);
        sr.rect(cx - 7, cy - 14, 5, 8);                               // legs
        sr.rect(cx + 2, cy - 14, 5, 8);
        sr.setColor(body);
        sr.rect(cx - 8, cy - 7, 16, 14);                              // body
        int dir = z.dir == NONE ? L : z.dir;
        float reach = DX[dir] * 6;
        sr.rect(cx - 4 + reach, cy + 2 + bob, 12, 3);                 // arms reaching out
        sr.circle(cx, cy + 12, 6.5f, 14);                             // head
        sr.setColor(z.scared ? MOON : EYE_GLOW);
        sr.rect(cx - 4 + DX[dir], cy + 12, 2.5f, 2);
        sr.rect(cx + 1.5f + DX[dir], cy + 12, 2.5f, 2);
    }

    /** Three dots at the top: which garden Ageha is in. */
    private void drawGardenDots(ShapeRenderer sr) {
        for (int i = 0; i < GARDENS_N; i++) {
            float x = 1280 / 2f - 30 + i * 30, y = 700;
            sr.setColor(i == view() ? PINK : HEDGE_EDGE);
            sr.circle(x, y, i == view() ? 7 : 5, 14);
        }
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
        float left = 60, right = OX + MW * T + 40;
        titleFont.setColor(PINK);
        titleFont.draw(GameApp.getSpriteBatch(), "Shadow", left, 640);
        titleFont.draw(GameApp.getSpriteBatch(), "Garden", left, 595);

        textFont.setColor(INK);
        textFont.draw(GameApp.getSpriteBatch(), "Garden " + (view() + 1) + " / " + GARDENS_N, left, 520);
        textFont.draw(GameApp.getSpriteBatch(), "Score " + score, left, 480);
        textFont.draw(GameApp.getSpriteBatch(), "Lives", left, 440);      // the hearts are drawn in drawHearts
        textFont.setColor(DIM);
        textFont.draw(GameApp.getSpriteBatch(), "Pollen " + pollenLeft, left, 400);
        textFont.setColor(pollenLeft <= 0 ? PINK : DIM);
        textFont.draw(GameApp.getSpriteBatch(), pollenLeft <= 0 ? "Exit: open! ->" : "Exit: locked", left, 365);
        if (hasPistol) {
            textFont.setColor(INK);
            textFont.draw(GameApp.getSpriteBatch(), "Pistol " + ammo, left, 330);
        }
        textFont.setColor(DIM);
        textFont.draw(GameApp.getSpriteBatch(), "Shadows " + (2 - parentsStopped), left, 295);
        if (scared > 0 && state == PLAY) {
            textFont.setColor(STAR);
            textFont.draw(GameApp.getSpriteBatch(), "Scared " + (int) Math.ceil(scared) + "s", left, 260);
        }

        smallFont.setColor(DIM);
        String[] help = {"Arrows / WASD", "  fly", "Side paths", "  next garden", "Shoe", "  scares them",
                "Potion", "  +1 life", "Space", "  shoot (pistol)", "Scarecrow", "  a shadow's touch", "  makes a zombie",
                "Esc", "  back to Bluma"};
        for (int i = 0; i < help.length; i++) {
            smallFont.draw(GameApp.getSpriteBatch(), help[i], right, 640 - i * 26);
        }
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
            drawCentered(titleFont, "Shadow Garden", cx, 540);
            textFont.setColor(INK);
            drawCentered(textFont, "Three gardens side by side. Take the side paths to go to the next one.", cx, 460);
            drawCentered(textFont, "Eat ALL the pollen in all three, then escape through the gate on the far right.", cx, 425);
            drawCentered(textFont, "The shadows follow you everywhere. A shoe scares them for a few seconds.", cx, 390);
            drawCentered(textFont, "Scarecrows turn into zombies when a shadow touches them.", cx, 355);
            drawCentered(textFont, "Hidden memory: find the pistol [Space] and stop both shadows before you escape.", cx, 320);
            drawCentered(textFont, "3 lives. A potion gives +1 life.", cx, 285);
            textFont.setColor(PINK);
            drawCentered(textFont, "Press [Y] to start", cx, 225);
        } else if (state == WIN) {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "You Escaped", cx, 460);
            textFont.setColor(PINK);
            if (hidden) {
                drawCentered(textFont, "The shadows are gone. In the grass: a pair of little red shoes.", cx, 405);
            } else {
                drawCentered(textFont, "You got out... but the shadows are still in the garden.", cx, 405);
            }
            textFont.setColor(INK);
            drawCentered(textFont, "Score " + score, cx, 370);
            drawCentered(textFont, "Press [Enter] to go back", cx, 300);
        } else {
            titleFont.setColor(PINK);
            drawCentered(titleFont, "Game Over", cx, 440);
            textFont.setColor(INK);
            drawCentered(textFont, "Score " + score + "   -   pollen left " + pollenLeft, cx, 370);
            drawCentered(textFont, "Press [Y] to try again   [Esc] back", cx, 300);
        }
        GameApp.endSpriteRendering();
    }

    private void drawCentered(BitmapFont font, String text, float cx, float y) {
        layout.setText(font, text);
        font.draw(GameApp.getSpriteBatch(), text, cx - layout.width / 2, y);
    }
}