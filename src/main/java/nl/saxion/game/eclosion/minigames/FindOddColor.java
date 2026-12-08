package nl.saxion.game.eclosion.minigames;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.audio.Bgm;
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

public class FindOddColor extends ScalableGameScreen {

    // ================= 1. CÀI ĐẶT THÔNG SỐ GAME =================
    private static final int TARGET_SCORE = 1600;      // Đạt 1600 điểm là thắng (~9 vòng -> mở đủ 9 ký ức)
    private static final int MAX_LIVES = 3;            // 3 mạng
    private static final float ROUND_TIME = 11f;       // 11 giây mỗi vòng
    private static final float CHOOSE_TIME = 0.8f;     // Đứng yên 0.8s để chọn ô
    private static final float LIGHT_RADIUS = 38f;     // Vòng sáng gọn, chỉ soi rõ 1 ô dưới chân Ageha

    private static final String MUSIC_LIBRARY = "audio/minigame2/find_odd_library.ogg";
    private static final String MUSIC_RULE    = "audio/minigame2/find_odd_rule.ogg";
    private static final String MUSIC_PLAY    = "audio/minigame2/find_odd_play.ogg";

    // ================= 2. CỐT TRUYỆN & KÝ ỨC =================
    private static final String[] MEMORIES = {
            "A door closing softly...",
            "Candlelight trembling on the wall...",
            "Father's voice. He sounded afraid.",
            "Someone was standing behind him...",
            "A glass fell and shattered.",
            "Footsteps. Moving away fast.",
            "Father was calling my name...",
            "I saw it. I saw everything.",
            "I forgot... because I wanted to."
    };

    private static final String[] ENDING = {
            "The ghost has no eyes.",
            "So it showed you lies.",
            "But you looked closer...",
            "...and you remembered.",
            "That night, someone stood behind Father.",
            "The glass fell. The door closed.",
            "Father did not die by accident.",
            "He was murdered."
    };
    private static final float ENDING_LINE_TIME = 2.6f;

    // ================= 3. NHÂN VẬT & VA CHẠM =================
    AgehaWalker agehaComeIn = new AgehaWalker(98);
    AgehaWalker agehaPlaying = new AgehaWalker(98);

    Rectangle[] obstacles = {
            new Rectangle(243, 495, 793, 141),
            new Rectangle(243, 85, 11, 551),
            new Rectangle(1025, 85, 11, 551),
            new Rectangle(243, 85, 428, 10),
            new Rectangle(763, 85, 273, 10),
            new Rectangle(481, 362, 332, 130),
            new Rectangle(276, 376, 52, 100),
            new Rectangle(876, 360, 44, 124),
            new Rectangle(398, 426, 36, 108),
            new Rectangle(940, 426, 36, 108)
    };
    Rectangle floor = new Rectangle(254, 95, 771, 400);
    Rectangle[] playingObstacles = {
            obstacles[0], obstacles[1], obstacles[2], obstacles[3], obstacles[4],
            obstacles[5], obstacles[6], obstacles[7], obstacles[8], obstacles[9],
            new Rectangle(816, 160, 189, 180) // Bảng điểm
    };

    CollisionMap normalMap = buildMap(floor, obstacles);
    CollisionMap playingMap = buildMap(floor, playingObstacles);

    // ================= 4. BIẾN TRẠNG THÁI GAME =================
    Rectangle item = new Rectangle(560, 320, 170, 60);
    int[] circleX = {562, 640, 718, 562, 640, 718, 562, 640, 718};
    int[] circleY = {296, 296, 296, 219, 219, 219, 142, 142, 142};
    int radius = 32;

    int state = 4;               // 0: Luật | 1: Chơi | 2: Ending cốt truyện | 3: Thua | 4: Thư viện
    int score = 0;
    int lives = MAX_LIVES;
    int memoryIndex = 0;

    int oddCircle;
    int r, g, b;
    int diff = 50;               // Độ lệch màu ban đầu (khó dần xuống 14)
    float countdown;
    float previewTimer;
    float illusionTimer = 0;
    float endingTimer = 0;
    int standingOn = -1;
    float standTime = 0;
    boolean isCompleted = false;
    boolean[] disabled = new boolean[9];

    String message = "";
    float messageTimer = 0;

    public FindOddColor() {
        super(1280, 720);
    }

    private static CollisionMap buildMap(Rectangle floor, Rectangle[] solids) {
        CollisionMap map = new CollisionMap(floor);
        for (Rectangle solid : solids) map.solids.add(solid);
        return map;
    }

    private void backToHall() {
        Bgm.stop();
        ExploreScreen.comeBackFrom(MainHallScreen.FROM_MINIGAME);
        GameApp.switchScreen("MainHallScreen");
    }

    @Override
    public void show() {
        state = 4;
        Bgm.play(MUSIC_LIBRARY, 0.5f);

        agehaComeIn.stop();
        agehaComeIn.loadSprites();
        agehaComeIn.placeFeetAt(675, 135, "up");
        agehaPlaying.placeFeetAt(320, 135, "right");

        GameApp.addTexture("library_intro", "textures/Background/Library/library_intro.png");
        GameApp.addTexture("library_game", "textures/Background/Library/library.png");
        GameApp.addTexture("library_while_playing", "textures/Background/Library/library_while_playing.jpeg");

        GameApp.addFont("hud", PixelFont.make(18));
        GameApp.addFont("rule_small", PixelFont.make(15));
        GameApp.addFont("rule", PixelFont.make(22));
        GameApp.addFont("score", PixelFont.make(25));
        GameApp.addFont("title", PixelFont.make(40));

        GameApp.addColor("black", Color.BLACK);
        GameApp.addColor("gold", Color.GOLD);
        GameApp.addColor("white", Color.WHITE);
        GameApp.addColor("red", Color.RED);
        GameApp.addColor("tile_disabled", new Color(0.1f, 0.1f, 0.1f, 0.85f));
        GameApp.addColor("light_glow", new Color(1f, 0.95f, 0.7f, 0.22f));
        GameApp.addColor("banner_bg", new Color(0f, 0f, 0f, 0.72f));
        GameApp.addColor("room_shade", new Color(0f, 0f, 0f, 0.15f));
    }

    private void drawCenteredText(String font, String text, float y, String color) {
        float x = (getWorldWidth() - GameApp.getTextWidth(font, text)) / 2f;
        GameApp.drawText(font, text, x, y, color);
    }

    private void showMessage(String text) {
        message = text;
        messageTimer = 3.0f;
    }

    private void startRun() {
        state = 1;
        score = 0;
        lives = MAX_LIVES;
        memoryIndex = 0;
        diff = 50;
        messageTimer = 0;
        agehaPlaying.placeFeetAt(320, 135, "right");
        agehaPlaying.stop();
        newRound();
    }

    /** Đổi màu ảo ảnh biên độ rộng cho các ô nằm ngoài vòng sáng */
    private void updateIllusion(float delta) {
        illusionTimer -= delta;
        if (illusionTimer > 0) return;
        illusionTimer = 0.25f;

        for (int i = 0; i < 9; i++) {
            int fr = (int) GameApp.clamp(r + GameApp.randomInt(-80, 81), 0, 255);
            int fg = (int) GameApp.clamp(g + GameApp.randomInt(-80, 81), 0, 255);
            int fb = (int) GameApp.clamp(b + GameApp.randomInt(-80, 81), 0, 255);
            GameApp.addColor("fake_" + i, fr, fg, fb);
        }
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen("black");
        SaveSystem.countPlayTime(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            backToHall();
            return;
        }

        if (state == 1) Bgm.play(MUSIC_PLAY, 0.5f);
        else if (state == 4) Bgm.play(MUSIC_LIBRARY, 0.5f);
        else Bgm.play(MUSIC_RULE, 0.5f);

        // --- STATE 0: MÀN HÌNH LUẬT CHƠI ---
        if (state == 0) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            drawCenteredText("title", "Rule", 515, "black");

            GameApp.drawText("rule_small", "1. GOAL: Reach " + TARGET_SCORE + " pts to break the ghost's lie.", 415, 450, "black");
            GameApp.drawText("rule_small", "2. ILLUSION: Distant tiles flicker with fake colors.", 415, 415, "black");
            GameApp.drawText("rule_small", "   Walk close to reveal their true colors!", 415, 385, "black");
            GameApp.drawText("rule_small", "3. SELECT: Stand still 0.8s on the odd-colored tile.", 415, 350, "black");
            GameApp.drawText("rule_small", "4. LIVES: You have 3 lives (-2s if you pick wrong).", 415, 315, "black");

            drawCenteredText("rule", "Press [Y] to start", 240, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) startRun();

            // --- STATE 1: ĐANG CHƠI ---
        } else if (state == 1) {
            agehaPlaying.update(delta, playingMap);
            if (messageTimer > 0) messageTimer -= delta;
            updateIllusion(delta);

            // 1. Vẽ nền & Bảng điểm
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_while_playing", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.drawText("score", score + "/" + TARGET_SCORE, 845, 305, "black");
            GameApp.drawText("hud", "Lives: " + lives + "/" + MAX_LIVES, 845, 265, "black");
            GameApp.drawText("hud", "Time: " + Math.max(0, (int) Math.ceil(countdown)) + "s", 845, 225, "black");
            GameApp.endSpriteRendering();

            // 2. Vẽ bóng tối nhẹ, vòng sáng & 9 ô tròn
            GameApp.enableTransparency();
            GameApp.startShapeRenderingFilled();

            GameApp.drawRect(0, 0, getWorldWidth(), getWorldHeight(), "room_shade");

            if (previewTimer <= 0) {
                GameApp.drawCircle(agehaPlaying.feetX(), agehaPlaying.feetY(), LIGHT_RADIUS, "light_glow");
            }

            if (standingOn >= 0 && standTime > 0 && !disabled[standingOn]) {
                float degrees = 360f * GameApp.clamp(standTime / CHOOSE_TIME, 0f, 1f);
                GameApp.getShapeRenderer().setColor(1f, 1f, 1f, 0.9f);
                GameApp.getShapeRenderer().arc(circleX[standingOn], circleY[standingOn],
                        radius + 6, 270 - degrees, degrees, 48);
            }

            for (int i = 0; i < 9; i++) {
                if (previewTimer > 0) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "white");
                } else if (disabled[i]) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "tile_disabled");
                } else if (!isLit(i)) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "fake_" + i);
                } else if (i == oddCircle) {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "odd");
                } else {
                    GameApp.drawCircle(circleX[i], circleY[i], radius, "normal");
                }
            }

            if (messageTimer > 0) {
                GameApp.drawRect(260, 630, 760, 48, "banner_bg");
            }
            GameApp.endShapeRendering();
            GameApp.disableTransparency();

            // 3. Vẽ Ageha & mảnh ký ức vừa mở khóa
            GameApp.startSpriteRendering();
            agehaPlaying.draw(null);
            if (messageTimer > 0) {
                drawCenteredText("rule", message, 662, "gold");
            }
            GameApp.endSpriteRendering();

            // 4. Đếm ngược & kiểm tra đứng chọn ô
            if (previewTimer > 0) {
                previewTimer -= delta;
            } else {
                countdown -= delta;
                if (countdown <= 0) {
                    state = 3;
                    return;
                }
                chooseByStanding(delta);
            }

            // --- STATE 2: THẮNG GAME & HIỆN TỪNG DÒNG ENDING CỐT TRUYỆN ---
        } else if (state == 2) {
            endingTimer += delta;
            int shown = Math.min(ENDING.length, (int) (endingTimer / ENDING_LINE_TIME) + 1);
            boolean allShown = shown >= ENDING.length && endingTimer >= ENDING.length * ENDING_LINE_TIME;

            GameApp.startSpriteRendering();
            for (int i = 0; i < shown; i++) {
                drawCenteredText("rule", ENDING[i], 530 - i * 45, "white");
            }
            if (allShown) {
                drawCenteredText("rule", "Press [Enter] to go back", 110, "gold");
            }
            GameApp.endSpriteRendering();

            if (allShown && GameApp.isKeyJustPressed(Input.Keys.ENTER)) backToHall();

            // --- STATE 3: THUA GAME ---
        } else if (state == 3) {
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_intro", 0, 0, getWorldWidth(), getWorldHeight());
            drawCenteredText("title", "Game Over", 420, "black");
            drawCenteredText("rule", "Final Score: " + score + " / " + TARGET_SCORE, 365, "black");
            drawCenteredText("rule", "The ghost fooled you... look closer.", 320, "black");
            drawCenteredText("rule", "Press [Y] to restart", 250, "black");
            GameApp.endSpriteRendering();

            if (GameApp.isKeyJustPressed(Input.Keys.Y)) startRun();

            // --- STATE 4: ĐI DẠO TRONG THƯ VIỆN ---
        } else if (state == 4) {
            agehaComeIn.update(delta, normalMap);
            GameApp.startSpriteRendering();
            GameApp.drawTexture("library_game", 0, 0, getWorldWidth(), getWorldHeight());
            GameApp.endSpriteRendering();

            if (!isCompleted) {
                GameApp.startShapeRenderingFilled();
                GameApp.drawCircle(645, 475, 10, "gold");
                GameApp.endShapeRendering();
            }

            GameApp.startSpriteRendering();
            agehaComeIn.draw(null);
            GameApp.endSpriteRendering();

            if (!isCompleted && item.overlaps(agehaComeIn.feetBox())) {
                if (GameApp.isKeyJustPressed(Input.Keys.E)) state = 0;
            }
        }
    }

    private boolean isLit(int i) {
        return GameApp.distance(agehaPlaying.feetX(), agehaPlaying.feetY(), circleX[i], circleY[i])
                <= LIGHT_RADIUS + radius * 0.5f;
    }

    public int circleUnderFeet() {
        for (int i = 0; i < 9; i++) {
            if (!disabled[i] && GameApp.pointInCircle(agehaPlaying.feetX(), agehaPlaying.feetY(),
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
            int gained = 100 + Math.max(0, (int) countdown) * 6;
            score += gained;
            diff = Math.max(14, diff - 5);

            // Chỉ hiện mảnh ký ức vừa mở khóa
            String memory = (memoryIndex < MEMORIES.length) ? MEMORIES[memoryIndex++] : "The truth is clear.";
            showMessage(memory);

            if (score >= TARGET_SCORE) {
                isCompleted = true;
                state = 2;
                endingTimer = 0;
                TimeOfDay.minigamePlayed();
                Items.give(Items.BOOKMARK);
            } else {
                newRound();
            }
        } else {
            lives--;
            disabled[circle] = true;
            countdown = Math.max(0f, countdown - 2f);
            showMessage("Wrong! -1 Life & -2s");

            if (lives <= 0 || countdown <= 0) {
                state = 3;
            }
        }
    }

    public void newRound() {
        previewTimer = 0.8f;
        countdown = ROUND_TIME;
        standingOn = -1;
        standTime = 0;

        for (int i = 0; i < 9; i++) disabled[i] = false;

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
        GameApp.disposeFont("hud");
        GameApp.disposeFont("rule_small");
        GameApp.disposeFont("score");
        GameApp.disposeFont("rule");
        GameApp.disposeFont("title");
        GameApp.disposeTexture("library_game");
        GameApp.disposeTexture("library_intro");
        GameApp.disposeTexture("library_while_playing");
    }
}