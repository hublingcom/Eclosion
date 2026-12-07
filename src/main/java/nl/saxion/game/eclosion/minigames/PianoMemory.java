package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Game;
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
import nl.saxion.game.eclosion.ui.GameFont;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * MINIGAME 3 - "Ghost Piano" (made by Giang, branch Giang).
 * Ageha walks into the music room; E at the ghost shows the rules, E at the piano starts. The ghost plays a song,
 * then the player plays it back on the keyboard (Z..M, Q..U, and the black keys S D G H J / 2 3 5 6 7).
 * 5 songs; a wrong note: try the song again. After all 5: Free Play at the piano.
 *
 * Added when it was merged into the game (the rest is Giang's): started from Bluma in the main hall and goes back
 * there - Esc goes back at any time (in Free Play Esc first leaves the piano); after winning, the night comes when
 * Ageha is back in the hall (the evening curtain); the play time counts here too; every time it opens Ageha
 * walks in again.
 */
public class PianoMemory extends ScalableGameScreen {
    AgehaWalker agehaComeIn = new AgehaWalker(98);
    AgehaWalker agehaPlaying = new AgehaWalker(98);
    String[] songNames = {
            "1. Twinkle Twinkle (7 notes)",
            "2. Jingle Bells (11 notes)",
            "3. Ode to Joy (15 notes)",
            "4. Canon in C (16 notes)",
            "5. Fur Elise (20 notes)"
    };

    int[][] songs = {
            // Level 1: Twinkle Twinkle - 7 nốt (1 quãng, phím trắng)
            {
                    0, 0, 4, 4, 5, 5, 4          // Z - Z - B - B - N - N - B
            },

            // Level 2: Jingle Bells - 11 nốt (1 quãng, trọn điệp khúc)
            {
                    2, 2, 2, 2, 2, 2,            // C - C - C - C - C - C
                    2, 4, 0, 1, 2                // C - B - Z - X - C
            },

            // Level 3: Ode to Joy - 15 nốt (1 quãng, trọn 2 câu)
            {
                    2, 2, 3, 4, 4, 3, 2, 1,      // C - C - V - B - B - V - C - X
                    0, 0, 1, 2, 2, 1, 1          // Z - Z - X - C - C - X - X
            },

            // Level 4: Canon in C - 16 nốt (2 quãng, chuyển quãng mượt)
            {
                    9, 8, 7, 6, 5, 4, 5, 6,      // E - W - Q - M - N - B - N - M
                    7, 6, 5, 4, 3, 2, 3, 4       // Q - M - N - B - V - C - V - B
            },

            // Level 5: Fur Elise - 20 nốt (2 quãng + phím đen 3, H)
            {
                    9, 20, 9, 20, 9, 6, 8, 7, 5, // E - 3 - E - 3 - E - M - W - Q - N
                    0, 2, 5, 6,                  // Z - C - N - M
                    2, 17, 6, 7,                 // C - H - M - Q
                    2, 9, 20                     // C - E - 3
            }
    };
    String[] soundFile = {
            "note0_C.wav", "note1_Csharp.wav",
            "note2_D.wav", "note3_Dsharp.wav",
            "note4_E.wav", "note5_F.wav",
            "note6_Fsharp.wav", "note7_G.wav",
            "note8_Gsharp.wav", "note9_A.wav",
            "note10_Asharp.wav", "note11_B.wav",

            "note12_C.wav", "note13_Csharp.wav",
            "note14_D.wav", "note15_Dsharp.wav",
            "note16_E.wav", "note17_F.wav",
            "note18_Fsharp.wav", "note19_G.wav",
            "note20_Gsharp.wav", "note21_A.wav",
            "note22_Asharp.wav", "note23_B.wav"
    };
    // 0..13: white key | 14..23: black key
    String[] noteName = {
            "C1", "D1", "E1", "F1", "G1", "A1", "B1",
            "C2", "D2", "E2", "F2", "G2", "A2", "B2",
            "C#1", "D#1", "F#1", "G#1", "A#1",
            "C#2", "D#2", "F#2", "G#2", "A#2"
    };
    int[] soundIndex = {
            0, 2, 4, 5, 7, 9, 11,       // white
            12, 14, 16, 17, 19, 21, 23, // white2
            1, 3, 6, 8, 10,             // black
            13, 15, 18, 20, 22          // black2
    };
    int[] keyCode = {
            Input.Keys.Z, Input.Keys.X, Input.Keys.C, Input.Keys.V, Input.Keys.B, Input.Keys.N, Input.Keys.M,
            Input.Keys.Q, Input.Keys.W, Input.Keys.E, Input.Keys.R, Input.Keys.T, Input.Keys.Y, Input.Keys.U,
            Input.Keys.S, Input.Keys.D, Input.Keys.G, Input.Keys.H, Input.Keys.J,
            Input.Keys.NUM_2, Input.Keys.NUM_3, Input.Keys.NUM_5, Input.Keys.NUM_6, Input.Keys.NUM_7
    };
    String[] keyLabel = {
            "Z", "X", "C", "V", "B", "N", "M",
            "Q", "W", "E", "R", "T", "Y", "U",
            "S", "D", "G", "H", "J",
            "2", "3", "5", "6", "7"
    };
    // the room (world units, the picture is drawn over the whole 1280 x 720 screen): where Ageha's feet may go.
    // Only what really stands on the floor blocks him (its feet), so he can walk everywhere around it.
    Rectangle floor = new Rectangle(258, 120, 767, 388);          // up to the back wall; not onto the door
    Rectangle[] obstacles = {
            new Rectangle(243, 91, 355, 29),     // bottom wall, left of the door
            new Rectangle(683, 91, 355, 29),     // bottom wall, right of the door
            new Rectangle(243, 91, 15, 551),     // left wall
            new Rectangle(1025, 91, 15, 551),    // right wall
            new Rectangle(378, 462, 150, 50),    // the drums
            new Rectangle(800, 465, 135, 45),    // the stands of the guitar and the violin
            new Rectangle(322, 296, 150, 95),    // left piano
            new Rectangle(370, 268, 56, 38),     // left piano's bench
            new Rectangle(820, 296, 150, 95),    // right piano
            new Rectangle(866, 268, 56, 38),     // right piano's bench
            new Rectangle(288, 132, 55, 70),     // the music stand (from its feet up to the book: he can't stand in it)
            new Rectangle(258, 465, 40, 45)      // the wisteria coming down in the corner
    };
    Rectangle ghostFeet = new Rectangle(772, 262, 42, 22);     // the ghost standing next to the right piano
    Rectangle ghostAtPiano = new Rectangle(850, 228, 96, 40);  // right in front of the ghost at the piano
    Rectangle ghostNPC = new Rectangle(742, 228, 102, 84);     // E near her: the rules
    Rectangle pianoPlayZone = new Rectangle(330, 208, 140, 62); // in front of the left piano's bench: E plays
    CollisionMap startMap = withSolid(new CollisionMap(floor, obstacles), ghostFeet);       // the ghost stands
    CollisionMap normalMap = withSolid(new CollisionMap(floor, obstacles), ghostAtPiano);   // she sits at the piano
    CollisionMap freeMap = new CollisionMap(floor);               // only to get out if he ever stands inside something

    int[] whiteX = {
            258, 314, 369, 424, 479, 535, 589,   // Z X C V B N M
            644, 700, 755, 810, 865, 920, 975    // Q W E R T Y U
    };
    int[] whiteW = {
            52, 51, 51, 51, 51, 50, 51,
            52, 50, 51, 51, 51, 51, 50
    };

    // 14..23: 10 phím đen (đáy y = 163, cao = 115)
    int[] blackX = {
            292, 348, 459, 514, 570,             // S D G H J
            682, 736, 849, 903, 959              // 2 3 5 6 7
    };
    int[] blackW = {
            34, 33, 34, 34, 33,
            33, 34, 32, 34, 34
    };
    int state = 0;
    int round = 0;
    int maxRound = 4;
    int ghostInput = -1;
    int playerInput = -1;
    int litKey = -1;
    float ghostTimer = 0;
    float litTimer = 0;
    boolean isCompleted = false;
    public PianoMemory() {
        super(1280, 720);
    }

    // The things standing in the room, cut out of the pictures (textures/Background/Instrument/front/):
    // drawn again OVER Ageha when he is behind them (his feet further back than the line they stand on).
    // Farthest first, so nearer things cover farther ones. {x0, y0, x1, y1, the line they stand on}
    private static final String[] FRONT_NAMES = {
            "wisteria", "strings", "drums", "left_piano", "right_piano", "ghost", "left_bench", "right_bench", "stand"};
    private static final float[][] FRONT_BOXES = {
            {258, 470, 400, 630, -1},     // the wisteria hanging in the corner: always over Ageha
            {800, 476, 936, 600, 486},    // the guitar and the violin
            {372, 472, 536, 560, 482},    // the drums
            {318, 286, 480, 448, 290},    // left piano
            {810, 286, 978, 448, 290},    // right piano
            {740, 250, 840, 400, 262},    // the ghost standing (only in the start picture)
            {366, 250, 432, 300, 258},    // left bench
            {862, 250, 928, 300, 258},    // right bench (in the waiting picture with the ghost sitting on it)
            {280, 120, 350, 260, 140}     // the music stand
    };

    private static boolean hasFront(String picture, int i) {
        return !(FRONT_NAMES[i].equals("ghost") && !picture.equals("start"));
    }

    /** The things Ageha is behind, drawn over him ("start" or "waiting": which picture of the room). */
    private void drawFront(String picture) {
        for (int i = 0; i < FRONT_NAMES.length; i++) {
            float[] b = FRONT_BOXES[i];
            if (hasFront(picture, i) && agehaComeIn.y > b[4]) {
                GameApp.drawTexture("front_" + picture + "_" + FRONT_NAMES[i], b[0], b[1], b[2] - b[0], b[3] - b[1]);
            }
        }
    }

    private static CollisionMap withSolid(CollisionMap map, Rectangle solid) {
        map.solids.add(solid);
        return map;
    }

    /** Walking with this map; if he stands inside something (e.g. the ghost sat down where he stood), he can walk out. */
    private void walk(float delta, CollisionMap map) {
        boolean stuck = !map.canStandAt(agehaComeIn.x, agehaComeIn.y, agehaComeIn.width());
        agehaComeIn.update(delta, stuck ? freeMap : map);
    }

    /** Back to the main hall, Ageha standing in front of Bluma. */
    private void backToHall() {
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen("MainHallScreen");
    }

    @Override
    public void show() {
        state = 0;                                    // every time: Ageha walks into the music room
        litKey = -1;
        agehaComeIn.stop();
        agehaPlaying.loadSprites();
        agehaComeIn.loadSprites();
        agehaComeIn.placeFeetAt(675, 135, "up");
        agehaPlaying.placeFeetAt(320, 135, "right");
        GameApp.addTexture("keyboard_24", "textures/Background/piano/keyboard_24.png");
        GameApp.addTexture("black_key_24", "textures/Background/piano/black_key_24.png");
        GameApp.addTexture("white_lit_24", "textures/Background/piano/white_lit_24.png");
        GameApp.addTexture("black_lit_24", "textures/Background/piano/black_lit_24.png");
        GameApp.addTexture("Instrument_start", "textures/Background/Instrument/Instrument_start.png");
        GameApp.addTexture("Instrument_intro", "textures/Background/Instrument/Instrument_intro.jpeg");
        GameApp.addTexture("Instrument_waiting", "textures/Background/Instrument/Instrument_waiting.png");
        GameApp.addTexture("Instrument_while_playing", "textures/Background/Instrument/Instrument_while_playing.png");
        for (String picture : new String[]{"start", "waiting"}) {
            for (int i = 0; i < FRONT_NAMES.length; i++) {
                if (hasFront(picture, i)) {
                    String name = picture + "_" + FRONT_NAMES[i];
                    GameApp.addTexture("front_" + name, "textures/Background/Instrument/front/" + name + ".png");
                }
            }
        }
        GameApp.addFont("text", GameFont.make("fonts/basic.ttf", 32, false));
        GameApp.addFont("small", GameFont.make("fonts/basic.ttf", 22, false));
        GameApp.addColor("black", Color.BLACK);
        GameApp.addColor("white", Color.WHITE);
        for (int i = 0; i < 24; i++) {
            GameApp.addSound(noteName[i], "audio/piano_24_notes/note" + soundIndex[i] + ".wav");
        }
        GameApp.addColor("black", Color.BLACK);
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen("black");
        SaveSystem.countPlayTime(delta);              // the play time in the journal counts minigames too
        if (state != 7 && GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();                             // back to Bluma (in Free Play, Esc first leaves the piano)
            return;
        }
        if (litTimer > 0) {
            litTimer -= delta;
            if (litTimer <= 0) {
                litKey = -1;
            }
        }
        //start
        if (state == 0) {
            walk(delta, startMap);
            GameApp.startSpriteRendering();
            GameApp.drawTexture("Instrument_start", 0, 0, getWorldWidth(), getWorldHeight());
            agehaComeIn.draw(null);
            drawFront("start");
            GameApp.endSpriteRendering();
            if (!isCompleted) {
                if (ghostNPC.overlaps(agehaComeIn.feetBox()) && GameApp.isKeyJustPressed(Input.Keys.E)) {
                    state = 1;
                }
            } else {
                if (pianoPlayZone.overlaps(agehaComeIn.feetBox()) && GameApp.isKeyJustPressed(Input.Keys.E)) {
                    litKey = -1;
                    state = 7;
                }
            }
            // introduction
        } else if (state == 1) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("Instrument_intro", 0, 0, getWorldWidth(), getWorldHeight());

            // the panel of the picture: x 406 - 884, y 177 - 544
            drawFitted("text", "GHOST PIANO", 480);
            drawFitted("small", "Press [Y] to close and walk to the piano.", 418);
            drawFitted("small", "Stand by the piano and press [E] to start.", 388);
            drawFitted("small", "Listen to the ghost, then repeat on keys.", 330);
            drawFitted("small", "Clear all 5 songs to unlock Free Play!", 295);
            drawFitted("small", "Press [Y] to continue", 235);
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) {
                state = 2;
            }

            // waiting
        } else if (state == 2) {
            walk(delta, normalMap);
            GameApp.startSpriteRendering();
            GameApp.drawTexture("Instrument_waiting", 0, 0, getWorldWidth(), getWorldHeight());
            agehaComeIn.draw(null);
            drawFront("waiting");
            GameApp.endSpriteRendering();
            if (!isCompleted && pianoPlayZone.overlaps(agehaComeIn.feetBox())) {
                if (GameApp.isKeyJustPressed(Input.Keys.E)) {
                    state = 3;
                    startRound();
                }
            }


            // ghost's turn
        } else if (state == 3) {
            ghostTimer += delta;
            if (ghostTimer > 0.7f) {
                ghostTimer = 0;
                if (ghostInput < songs[round].length) {
                    playNote(songs[round][ghostInput]);
                    ghostInput++;
                } else {
                    state = 4;
                    playerInput = 0;
                }
            }
            drawKeyboard();
            GameApp.startSpriteRendering();
            GameApp.drawTextCentered("text", "Listen...", 640, 600, "white");
            GameApp.endSpriteRendering();
        }// player's turn
        else if (state == 4) {
            int pressed = getPressedKey();
            if (pressed != -1) {
                playNote(pressed);
                if (pressed != songs[round][playerInput]) {
                    litKey = -1;
                    state = 6;
                } else {
                    playerInput++;
                    if (playerInput == songs[round].length) {
                        if (round == maxRound) {
                            state = 5;
                            isCompleted = true;
                            TimeOfDay.minigamePlayed();   // won: back in the hall the night comes (also with Esc)
                            Items.give(Items.SHEET_MUSIC);  // memory item: shown back in the main hall
                        } else {
                            round++;
                            startRound();
                        }
                    }
                }
            }
            drawKeyboard();
            GameApp.startSpriteRendering();
            GameApp.drawTextCentered("text", "Your turn!", 640, 600, "white");
            GameApp.endSpriteRendering();
            // victory
        } else if (state == 5) {
            drawKeyboard();
            GameApp.startSpriteRendering();
            GameApp.drawTextCentered("text", "You win!", 640, 600, "white");
            GameApp.drawTextCentered("text", "Press [SPACE] to exit", 640, 400, "white");
            GameApp.endSpriteRendering();
            if (GameApp.isKeyJustPressed(Input.Keys.SPACE)) {
                state = 0;                            // back in the room (Free Play at the piano from now on)
            }
            // Game over
        } else if (state == 6) {
            drawKeyboard();
            GameApp.startSpriteRendering();
            GameApp.drawTextCentered("text", "Wrong!", 640, 600, "white");
            GameApp.drawTextCentered("text", "Press [SPACE] to try again", 640, 400, "white");
            GameApp.endSpriteRendering();
            if (GameApp.isKeyJustPressed(Input.Keys.SPACE)) {
                startRound();
            }
            // free mode
        } else if (state == 7) {
            drawKeyboard();
            int pressed = getPressedKey();
            if (pressed != -1) {
                playNote(pressed);
            }
            GameApp.startSpriteRendering();
            GameApp.drawTextCentered("text", "Free Play", 640, 600, "white");
            GameApp.drawTextCentered("text", "Press [ESC] to exit", 640, 400, "white");
            GameApp.endSpriteRendering();
            if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
                litKey = -1;
                state = 0;
            }
        }


    }

    public int getPressedKey() {
        for (int i = 0; i < 24; i++) {
            if (GameApp.isKeyJustPressed(keyCode[i])) {
                return i;
            }
        }
        return -1;
    }

    public void drawKeyboard() {
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Instrument_while_playing", 0, 0, 1280, 720);

        if (litKey != -1 && litKey < 14) {
            GameApp.drawTexture("white_lit_24", whiteX[litKey], 108, whiteW[litKey], 171);
        }
        for (int j = 0; j < 10; j++) {
            int keyIndex = 14 + j;
            if (keyIndex == litKey) {
                GameApp.drawTexture("black_lit_24", blackX[j], 163, blackW[j], 115);
            } else {
                GameApp.drawTexture("black_key_24", blackX[j], 163, blackW[j], 115);
            }
        }
        
        for (int i = 0; i < 14; i++) {
            GameApp.drawTextCentered("small", keyLabel[i], whiteX[i] + whiteW[i] / 2f, 132, "black");
        }
        for (int j = 0; j < 10; j++) {
            GameApp.drawTextCentered("small", keyLabel[14 + j], blackX[j] + blackW[j] / 2f, 195, "white");
        }

        GameApp.endSpriteRendering();
    }
    public void playNote(int key) {
        GameApp.playSound(noteName[key]);
        litKey = key;
        litTimer = 0.45f;
    }
    public void startRound() {
        ghostInput = 0;
        playerInput = 0;
        ghostTimer = -0.8f;
        litKey = -1;
        state = 3;
    }

    /** A line of the rules, centred in the panel of the picture; made smaller if it would not fit in it. */
    private void drawFitted(String fontName, String text, float y) {
        com.badlogic.gdx.graphics.g2d.BitmapFont font = GameApp.getFont(fontName);
        com.badlogic.gdx.graphics.g2d.GlyphLayout layout = new com.badlogic.gdx.graphics.g2d.GlyphLayout(font, text);
        float maxWidth = 884 - 406 - 70;                  // the panel, minus its corners
        float scale = Math.min(1f, maxWidth / layout.width);
        font.getData().setScale(scale);
        GameApp.drawTextCentered(fontName, text, 645, y, "black");
        font.getData().setScale(1f);
    }

    @Override
    public void hide() {
        agehaPlaying.disposeSprites();
        agehaComeIn.disposeSprites();
        GameApp.disposeTexture("black_key_24");
        GameApp.disposeTexture("white_lit_24");
        GameApp.disposeTexture("keyboard_24");
        GameApp.disposeTexture("black_lit_24");
        GameApp.disposeTexture("Instrument_start");
        GameApp.disposeTexture("Instrument_intro");
        GameApp.disposeTexture("Instrument_waiting");
        GameApp.disposeTexture("Instrument_while_playing");
        for (String picture : new String[]{"start", "waiting"}) {
            for (int i = 0; i < FRONT_NAMES.length; i++) {
                if (hasFront(picture, i)) {
                    GameApp.disposeTexture("front_" + picture + "_" + FRONT_NAMES[i]);
                }
            }
        }
        GameApp.disposeFont("text");
        GameApp.disposeFont("small");
        for(int i =0; i < 24; i++){
            GameApp.disposeSound(noteName[i]);
        }



    }
}
