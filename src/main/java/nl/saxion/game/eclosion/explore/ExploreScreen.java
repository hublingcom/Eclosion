package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.ClickEffect;
import nl.saxion.game.eclosion.ui.CollectionMenu;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.game.eclosion.ui.DialogueLine;
import nl.saxion.game.eclosion.ui.Hud;
import nl.saxion.game.eclosion.ui.PauseMenu;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for every place Ageha can walk around in (his room, the corridor, ...).
 *
 * Walk with the arrow keys / WASD, or left click somewhere to walk there.
 * Stand next to something and press E to look at it (only E; clicking only walks). The text appears
 * in the dialogue box as Ageha's inner voice (no name, no portrait). Space / Enter / E / click = next line.
 * Doors: press E at a door, the screen fades to black and the next place fades in.
 * Esc opens the pause menu (Resume / Settings / Title Screen / Quit Game).
 *
 * A place only has to say which picture it uses and fill in buildRoom() and placePlayer().
 * All positions there are IMAGE pixels of the picture (x, y from the top-left, like in Krita);
 * imageRect() converts them to the game world.
 *
 * This class only puts the mechanics together; each mechanic is its own class that also works in
 * a screen of your own (see "Using the mechanics in your own screen" in the README):
 * {@link RoomPicture}, {@link CollisionMap}, {@link AgehaWalker}, {@link ClickToWalk}, {@link RoomOutline},
 * {@link Interactions}, {@link ExitZones}, {@link ScreenTravel}, {@link Npc}, {@link WalkUpToTalk},
 * {@link Prop}, {@link DepthSorter}, {@link FootShadow}, {@link RoomLight}, {@link NightShade}.
 */
public abstract class ExploreScreen extends ScalableGameScreen {

    // ---------- picture ----------
    protected static final float WORLD_W = RoomPicture.WORLD_W, WORLD_H = RoomPicture.WORLD_H;
    protected final RoomPicture picture;
    protected final float imgW, imgH;
    protected final float scale;     // image pixels -> world units
    protected final float roomY;     // centres the picture vertically

    // ---------- Ageha ----------
    protected float agehaH = 110;                            // height on screen (a place can change it to fit its furniture)
    /** Ageha himself: position (ageha.x, ageha.y = bottom-left of the sprite), facing, walking. */
    protected final AgehaWalker ageha = new AgehaWalker(agehaH);
    /** True while Ageha is not drawn (e.g. he is asleep and drawn as part of the bed). */
    protected boolean agehaHidden = false;

    // ---------- light and night ----------
    protected RoomLight light;
    private NightShade night;

    // ---------- layout of the place (filled in by buildRoom) ----------
    private final CollisionMap map = new CollisionMap();
    protected Rectangle floor;                               // where Ageha's feet may go
    protected final List<Rectangle> extraFloor = map.extraFloor;   // more walkable floor (e.g. a hallway leading in)
    /**
     * Narrow places like stairs: here only the MIDDLE of his feet has to be inside, so he can
     * walk on the whole width of the steps (his feet box is almost as wide as the stairs).
     */
    protected final List<Rectangle> stepFloor = map.stepFloor;
    protected final List<Rectangle> solids = map.solids;     // furniture footprints, walls
    private final Interactions interactions = new Interactions();   // things to look at with E (and doors)
    private final List<Npc> npcs = new ArrayList<>();             // other characters standing in the place
    private final List<Prop> props = new ArrayList<>();           // furniture drawn over Ageha when he is behind it
    private final ExitZones exits = new ExitZones();              // open ways out (ends of hallways)
    private boolean built = false;                           // layout is made once, so "seen" etc. is remembered
    private final DepthSorter sorter = new DepthSorter();

    // ---------- text ----------
    protected final DialogueBox dialogue = new DialogueBox();
    /** Dialogue portraits this place needs (texture names in textures/portraits). Fill in the constructor. */
    protected final List<String> portraits = new ArrayList<>();

    // ---------- click to walk, the black around the room, walking up to someone ----------
    private ClickToWalk clicks;
    private RoomOutline outline;
    private final WalkUpToTalk walkUp = new WalkUpToTalk();

    // ---------- doors and fading to another place ----------
    private final ScreenTravel travel = new ScreenTravel();

    // ---------- music and the pause menu ----------
    private static final float MUSIC_VOLUME = 0.3f;          // floor theme volume
    private final PauseMenu pauseMenu = new PauseMenu();
    private final CollectionMenu collection = new CollectionMenu();   // I / Tab: the memory items (Dawon)

    // ---------- setting up ----------
    protected ExploreScreen(String textureName, String imagePath, float imgW, float imgH) {
        super(1280, 720);
        this.picture = new RoomPicture(textureName, imagePath, imgW, imgH);
        this.imgW = imgW;
        this.imgH = imgH;
        this.scale = picture.scale;
        this.roomY = picture.roomY;
    }

    /** Floor, furniture and items. Called once. */
    protected abstract void buildRoom();

    /** Put Ageha where he enters (look at arrivedFrom() to see which door he came through). */
    protected abstract void placePlayer();

    @Override
    public void show() {
        ageha.height = agehaH;
        picture.load();
        light = new RoomLight(picture.imagePath, scale, roomY);
        ageha.loadSprites();
        for (String portrait : portraits) {
            GameApp.addTexture(portrait, "textures/portraits/" + portrait + ".png");
        }
        DialogueBox.loadAssets();
        Hud.loadAssets();              // day + "[I] Collection" (Dawon)
        Sfx.load();
        if (music() != null) {
            Bgm.play(music(), MUSIC_VOLUME);   // the same music keeps going from room to room
        } else {
            Bgm.fadeOutAndStop();              // a quiet place: the music fades away
        }
        travel.arrive();                       // the door closes behind him (if he came through one), fade in
        dialogue.setPortraits(null, null);     // inner voice: no portraits
        if (!built) {
            buildRoom();
            map.floor = floor;
            outline = new RoomOutline(picture.imagePath);          // where clicks are ignored (the black around the room)
            clicks = new ClickToWalk(map, ageha.width(), picture);  // for finding a way around furniture when clicking
            built = true;
        }
        for (Npc npc : npcs) {
            npc.loadSprites();
        }
        for (Prop prop : props) {
            prop.load();
        }
        addLights();
        night = new NightShade(light);
        placePlayer();
        stopWalking();
        ageha.tint = light.newTint();
        for (Npc npc : npcs) {
            npc.startLight(light);            // start with the right light, no fade-in
        }
    }

    /** Lamps etc. (light.addLight). Called every time the screen is shown. */
    protected void addLights() {
    }

    // ---------- hooks a place can override ----------
    protected boolean overlayOpen() { return false; }
    protected void updateOverlay(float delta) { }
    protected void renderOverlay() { }
    /** Called once when a text in the dialogue box has finished. */
    protected void onTextFinished() { }
    /** Every frame (not while paused): for characters that move on their own while the player walks. */
    protected void updateRoom(float delta) { }

    // ---------- making the room: things to look at, doors, ways out, furniture ----------
    /** Looking at things is Ageha's inner voice: no name, no portrait. */
    protected DialogueLine[] lines(String... texts) {
        return Interactions.lines(texts);
    }

    /** Something to look at with E: one text the first time, another one after that. */
    protected Interactable addItem(String name, Rectangle area, DialogueLine[] firstTime, DialogueLine[] again) {
        return interactions.addItem(name, area, firstTime, again);
    }

    /** Something that does its own thing when Ageha presses E at it (a keypad, a cutscene, ...). */
    protected Interactable addSpecial(String name, Rectangle area, Runnable action) {
        return interactions.addSpecial(name, area, action);
    }

    /** A door: E fades to black and goes to the other screen. */
    protected void addDoor(String name, Rectangle area, String targetScreen) {
        addSpecial(name, area, () -> goThroughDoor(targetScreen));
    }

    /** Walking into this area (world units) fades to black and goes to the other screen. */
    protected void addExit(Rectangle zone, String targetScreen) {
        exits.add(zone, targetScreen);
    }

    /**
     * A way out to a place that is not made yet (PLACEHOLDER): walking into it shows this
     * line and Ageha steps back. Later: replace it with addExit(zone, "TheNewScreen").
     */
    protected void addExitNotMadeYet(Rectangle zone, String notYet) {
        exits.addNotMadeYet(zone, notYet);
    }

    /**
     * Furniture that can cover Ageha. (ix, iy, iw, ih) = where the cut-out picture sits in the room
     * picture, baseIy = image y of the furniture's front edge on the floor.
     */
    protected void addProp(String texture, float ix, float iy, float iw, float ih, float baseIy) {
        props.add(new Prop(texture, imageRect(ix, iy, iw, ih), imageRect(0, baseIy, 0, 0).y));
    }

    /** Shows or hides a prop made with addProp (by its texture name). */
    protected void setPropVisible(String texture, boolean visible) {
        for (Prop prop : props) {
            if (prop.texture().equals(texture)) {
                prop.visible = visible;
            }
        }
    }

    /** The music of this place. Floor 1 (the corridor, the main hall) has one theme, and a darker one at night. */
    protected String music() {
        return TimeOfDay.isNight() ? Bgm.FLOOR1_NIGHT : Bgm.FLOOR1;
    }

    // ---------- going to another place ----------
    /** Opens a door and goes through it (door sound now, closing sound in the next place). */
    protected void goThroughDoor(String targetScreen) {
        stopWalking();
        travel.goThroughDoor(targetScreen);
    }

    /** Fades to black and switches to that screen (with a door or transition sound). */
    protected void goTo(String screenName) {
        stopWalking();
        travel.goTo(screenName);
    }

    /** Name of the screen Ageha just came from (set when he goes through a door or a hallway). */
    protected static String arrivedFrom() {
        return ScreenTravel.arrivedFrom();
    }

    /** For screens that are not rooms (minigames, the title screen): say where Ageha comes back from. */
    public static void comeBackFrom(String screenName) {
        ScreenTravel.comeBackFrom(screenName);
    }

    // ---------- placing Ageha ----------
    /** Puts Ageha so that the middle of his feet is at this image pixel. */
    protected void placeFeetAtImage(float ix, float iy, String facingDirection) {
        Rectangle spot = imageRect(ix, iy, 0, 0);
        ageha.placeFeetAt(spot.x, spot.y, facingDirection);
    }

    /** For cutscenes that move Ageha themselves: show his walk frames for this distance walked so far. */
    protected void showAgehaWalking(float distanceSoFar) {
        ageha.showWalking(distanceSoFar);
    }

    // ---------- other characters ----------
    /** Niri, the guide: his walk sprites and his height compared to Ageha (a bit shorter). */
    protected static final String NIRI_SPRITES = "niri_walk";
    protected static final float NIRI_HEIGHT = 0.90f;

    /**
     * Puts another character in the room with the middle of their feet at this image pixel.
     * frameW/frameH = size of their sprite frames, figureH = how tall the character is inside a frame.
     * Ageha can't walk through them.
     */
    protected Npc addNpc(String spritePrefix, float frameW, float frameH, float figureH,
                         float ix, float iy, String facingDirection) {
        Npc npc = new Npc(spritePrefix, frameW, frameH, figureH, 1f, agehaH);
        Rectangle spot = imageRect(ix, iy, 0, 0);
        npc.placeFeetAt(spot.x, spot.y, facingDirection);
        npcs.add(npc);
        blockNpc(npc);
        return npc;
    }

    /**
     * A character that comes and goes: starts hidden (show it with showNpcAtImage), doesn't block
     * Ageha, walks with moveNpcToward. relativeHeight: 1 = as tall as Ageha.
     */
    protected Npc addMovingNpc(String spritePrefix, float frameW, float frameH, float figureH, float relativeHeight) {
        Npc npc = new Npc(spritePrefix, frameW, frameH, figureH, relativeHeight, agehaH);
        npc.facing = "down";
        npc.hide();
        npcs.add(npc);
        return npc;
    }

    /** Adds Niri as a moving character (see addMovingNpc). */
    protected Npc addNiri() {
        return addMovingNpc(NIRI_SPRITES, 322, 408, 392, NIRI_HEIGHT);
    }

    /** Shows a character with the middle of its feet at this image pixel. */
    protected void showNpcAtImage(Npc npc, float ix, float iy, String facingDirection) {
        Rectangle spot = imageRect(ix, iy, 0, 0);
        npc.showAt(spot.x, spot.y, facingDirection);
    }

    protected void hideNpc(Npc npc) {
        npc.hide();
    }

    /**
     * Ageha can't walk through this character: their feet AND the lower part of their body block,
     * so he can't stand right "on" them either. (For one that stands still in the room.)
     */
    protected void blockNpc(Npc npc) {
        if (npc.block != null) {
            return;
        }
        npc.block = npc.blockArea();
        solids.add(npc.block);
        walkGridChanged();
    }

    /** Ageha can walk through this character again (for one that has left). */
    protected void unblockNpc(Npc npc) {
        if (npc.block == null) {
            return;
        }
        solids.remove(npc.block);
        npc.block = null;
        walkGridChanged();
    }

    /** Something that blocks the way came or went: the walk grid has to be made again. */
    private void walkGridChanged() {
        if (clicks != null) {
            clicks.rebuild();
        }
    }

    /** The character slowly appears (from invisible). */
    protected void fadeNpcIn(Npc npc) {
        npc.fadeIn();
    }

    /** The character slowly disappears (call hideNpc when it is gone). */
    protected void fadeNpcOut(Npc npc) {
        npc.fadeOut();
    }

    /** True once a character that is fading out can't be seen any more. */
    protected boolean npcFadedOut(Npc npc) {
        return npc.isFadedOut();
    }

    /**
     * Moves a character a bit toward this image pixel (middle of its feet), speed in world units
     * per second. Call it every frame; returns true once it is there.
     */
    protected boolean moveNpcToward(Npc npc, float ix, float iy, float speed, float delta) {
        Rectangle spot = imageRect(ix, iy, 0, 0);
        return npc.moveToward(spot.x, spot.y, speed, delta);
    }

    /** Like moveNpcToward, but the spot (middle of the feet) is in world units. */
    protected boolean moveNpcTowardWorld(Npc npc, float wx, float wy, float speed, float delta) {
        return npc.moveToward(wx, wy, speed, delta);
    }

    /**
     * Ageha walks up to this character (to the side he is on), then they turn to each other
     * and the conversation starts. If someone else already stands at that side, he walks to
     * the front of the character instead. Arrow keys / a click on the way cancel it.
     */
    protected void walkUpTo(Npc npc, Runnable conversation) {
        walkUp.start(npc, conversation, ageha, clicks, npcs);
    }

    // ---------- every frame ----------
    @Override
    public void render(float delta) {
        super.render(delta);
        travel.update(delta);
        Bgm.update(delta);
        if (!pauseMenu.isOpen()) {
            updateRoom(delta);              // things that move by themselves (the player can still walk)
        }

        if (travel.busy()) {
            stopWalking();                  // no walking or looking while the screen fades
        } else if (pauseMenu.isOpen()) {
            stopWalking();                  // the game stands still while the Esc menu is open
            PauseMenu.Result result = pauseMenu.update(getMouseX(), getMouseY(), getWorldWidth(), getWorldHeight());
            if (result == PauseMenu.Result.TO_TITLE) {
                goTo("TitleScreen");
            } else if (result == PauseMenu.Result.QUIT) {
                GameApp.quit();
            }
        } else if (collection.isOpen()) {
            stopWalking();                  // the game stands still while the collection is open
            collection.update(getMouseX(), getMouseY());
        } else if (overlayOpen()) {
            stopWalking();
            updateOverlay(delta);
        } else if (dialogue.isActive()) {
            dialogue.update(delta, getMouseX(), getMouseY());   // Ageha can't walk while the text is shown
            stopWalking();
            if (!dialogue.isActive()) {
                onTextFinished();
            }
        } else if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            stopWalking();
            pauseMenu.open(getMouseX(), getMouseY());   // Esc while walking around: the pause menu
        } else if (CollectionMenu.toggleKey()) {
            stopWalking();
            collection.open(getMouseX(), getMouseY());  // I / Tab while walking around: the collection
        } else {
            walkAround(delta);
        }

        GameApp.clearScreen("black");
        picture.render();
        if (!agehaHidden) {
            FootShadow.draw(ageha.feetX(), ageha.y, ageha.width(), light.shadowAlpha(ageha.tint));
        }
        for (Npc npc : npcs) {
            if (npc.showsShadow()) {                    // no shadow while fading in or out
                FootShadow.draw(npc.feetX(), npc.y, npc.width(), light.shadowAlpha(npc.tint()));
            }
        }
        // Characters and furniture further back (higher up on screen) are drawn first,
        // so whatever stands in front covers them.
        if (!agehaHidden) {
            sorter.add(ageha.y, () -> ageha.draw(light));
        }
        for (Npc npc : npcs) {
            if (npc.isVisible()) {
                sorter.add(npc.y, () -> npc.draw(light));
            }
        }
        for (Prop prop : props) {
            if (prop.visible) {
                sorter.add(prop.baseY(), prop::draw);
            }
        }
        sorter.drawAll();
        night.render(getWorldWidth(), getWorldHeight());

        // No "E" hint on screen: the player has to think of pressing E themselves.
        // When Ageha really stands behind the box, his inner voice is shown at the top instead.
        dialogue.keepClearOf(ageha.x, ageha.y, ageha.width(), getWorldWidth());
        // the day (top left) and "[I] Collection" (bottom right), hidden while anything else is on screen (Dawon)
        boolean hudVisible = !dialogue.isActive() && !overlayOpen() && !collection.isOpen()
                && !pauseMenu.isOpen() && !agehaHidden && !travel.busy();
        Hud.render(delta, getWorldWidth(), getWorldHeight(), hudVisible);
        dialogue.render(getWorldWidth(), getWorldHeight());
        renderOverlay();
        collection.render(getWorldWidth(), getWorldHeight());
        pauseMenu.render(getWorldWidth(), getWorldHeight());
        travel.render(getWorldWidth(), getWorldHeight());
        ClickEffect.updateAndDraw(getMouseX(), getMouseY());   // little white circle where you click

        // Switch screens only at the very end of the frame, after everything is drawn.
        travel.switchWhenBlack(getClass().getSimpleName());
    }

    /** Free walking: click-to-walk, the keyboard, ways out, walking up to someone, E at things. */
    private void walkAround(float delta) {
        // a click on the black around the room (outside the pink outline) does nothing at all
        if (GameApp.isButtonJustPressed(Input.Buttons.LEFT) && !isOutsideRoom(getMouseX(), getMouseY())) {
            walkUp.cancel();                // a click means the player wants to go somewhere else
            clicks.walkToClick(getMouseX(), getMouseY(), ageha.feetX(), ageha.feetY());
        }
        float oldX = ageha.x, oldY = ageha.y;
        ageha.update(delta, map, clicks);
        if (ageha.usedKeyboard()) {
            walkUp.cancel();                // the keyboard takes over from walking up to someone
        }
        if (!travel.isLeaving()) {
            ExitZones.Exit exit = exits.check(ageha.feetBox());
            if (exit != null && exit.leadsSomewhere()) {
                goTo(exit.targetScreen());   // walked out through an open way
            } else if (exit != null) {
                // a way that leads somewhere not made yet: step back and say so
                ageha.bounceBack(oldX, oldY, map);
                stopWalking();
                dialogue.start(DialogueLine.narration(exit.notYet()));
            }
        }
        if (walkUp.isWalkingUp()) {
            walkUp.update(ageha, clicks);   // arrived next to them: look at each other and talk
        } else {
            Interactable near = interactions.nearest(ageha);
            if (near != null && GameApp.isKeyJustPressed(Input.Keys.E)) {
                stopWalking();
                interactions.lookAt(near, dialogue);   // only E looks at things
            }
        }
    }

    protected void stopWalking() {
        if (clicks != null) {
            clicks.cancel();
        }
        ageha.stop();
    }

    // ---------- character sizes and facing ----------
    protected float npcH(Npc npc) {
        return npc.height();
    }

    protected float npcW(Npc npc) {
        return npc.width();
    }

    /** The area around a character's body, for talking to them with E. */
    protected Rectangle npcArea(Npc npc) {
        return npc.talkArea();
    }

    /** The character and Ageha turn to look at each other (for when he talks to them). */
    protected void turnToAgeha(Npc npc) {
        npc.faceEachOther(ageha);
    }

    // ---------- helpers ----------
    protected float agehaW() {
        return ageha.width();
    }

    /** True when this world point is on the black around the room (or off the picture). */
    protected boolean isOutsideRoom(float worldX, float worldY) {
        return outline.isOutsideWorld(worldX, worldY, picture);
    }

    /** Image pixels (x, y from the top) -> world rectangle (y going up). */
    protected Rectangle imageRect(float ix, float iy, float iw, float ih) {
        return picture.imageRect(ix, iy, iw, ih);
    }

    protected Rectangle grow(Rectangle r, float amount) {
        return new Rectangle(r.x - amount, r.y - amount, r.width + amount * 2, r.height + amount * 2);
    }

    @Override
    public void hide() {
        picture.dispose();
        ageha.disposeSprites();
        for (Npc npc : npcs) {
            npc.disposeSprites();
        }
        for (String portrait : portraits) {
            GameApp.disposeTexture(portrait);
        }
        for (Prop prop : props) {
            prop.dispose();
        }
        DialogueBox.disposeAssets();
        Hud.disposeAssets();
        light.dispose();
        night.dispose();
    }
}