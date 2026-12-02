package nl.saxion.game.eclosion.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.GameFont;
import nl.saxion.gameapp.GameApp;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The journal on screen: an old open book (textures/ui/journal_book.png), written in by hand
 * (Waiting for the Sunrise). Left page: the autosave and the 7 pages (place, day, play time), on ruled lines.
 * Right page: a photo of the chosen save (the screen at the moment it was saved), a little crooked, with all
 * its details under it.
 *
 *  - SAVE (the journal on Ageha's desk): choose a page; a page with a save on it asks first
 *    ("Write over page 3?", "No" chosen first). The autosave can't be written on here.
 *  - LOAD (Continue on the title screen): choose a save; empty pages can't be chosen.
 *
 * Keys: Up/Down or W/S, Enter/Space/E to choose, Esc = back. The mouse works too.
 *
 * <pre>{@code
 * SaveMenu journal = new SaveMenu();
 * journal.openToSave(page -> saveGame(page), mouseX, mouseY);   // saveGame returns false if it failed
 * // every frame while journal.isOpen():
 * SaveMenu.Result result = journal.update(mouseX, mouseY, worldW, worldH);
 * journal.render(worldW, worldH);
 * }</pre>
 */
public class SaveMenu {
    public enum Result { NOTHING, CLOSED, LOAD }

    private enum Mode { SAVE, LOAD }

    private enum Page { LIST, CONFIRM, SAVED, FAILED }

    private static final String TITLE_FONT = "save_menu_title";
    private static final String BIG_FONT = "save_menu_big";
    private static final String SMALL_FONT = "save_menu_small";
    private static final String HANDWRITING = "fonts/WaitingfortheSunrise.ttf";

    // the book: the picture and where its pages are in it (picture pixels, from the top left)
    private static final String BOOK_PICTURE = "textures/ui/journal_book.png";
    private static final float BOOK_IMG_W = 507, BOOK_IMG_H = 336;
    private static final float LEFT_PAGE_X0 = 40, LEFT_PAGE_X1 = 255, RIGHT_PAGE_X0 = 262, RIGHT_PAGE_X1 = 487;
    private static final float PAGE_TOP = 10, PAGE_BOTTOM = 322;
    private static final float BOOK_H = 690;                 // drawn this high on the 1280 x 720 screen

    // ink on old paper
    private static final Color DARKEN = new Color(0, 0, 0, 0.72f);
    private static final Color INK = new Color(52 / 255f, 36 / 255f, 30 / 255f, 1f);
    private static final Color INK_SOFT = new Color(104 / 255f, 84 / 255f, 68 / 255f, 1f);
    private static final Color INK_FAINT = new Color(150 / 255f, 130 / 255f, 108 / 255f, 1f);
    private static final Color RED_INK = new Color(128 / 255f, 30 / 255f, 42 / 255f, 1f);
    private static final Color RULE = new Color(120 / 255f, 92 / 255f, 70 / 255f, 0.28f);   // the ruled lines
    private static final Color ROW_SELECTED = new Color(128 / 255f, 30 / 255f, 42 / 255f, 0.10f);
    private static final Color PHOTO_PAPER = new Color(246 / 255f, 240 / 255f, 228 / 255f, 1f);
    private static final Color PHOTO_SHADOW = new Color(60 / 255f, 40 / 255f, 30 / 255f, 0.25f);
    private static final Color EMPTY_PICTURE = new Color(120 / 255f, 92 / 255f, 70 / 255f, 0.10f);
    private static final Color NOTE_PAPER = new Color(238 / 255f, 224 / 255f, 198 / 255f, 1f);   // the "Write over?" note
    private static final Color NOTE_LINE = new Color(120 / 255f, 90 / 255f, 62 / 255f, 1f);
    private static final Color NIGHT_TINT = new Color(0.42f, 0.42f, 0.58f, 1f);   // a room picture of a night save

    // layout on the pages (world units)
    private static final float PAGE_MARGIN = 30, TITLE_SPACE = 92;
    private static final float ROW_H = 56, ROW_GAP = 4;
    private static final float PICTURE_W = 400, PICTURE_H = 225, PHOTO_BORDER = 10, PHOTO_TILT = -1.5f;

    // timing
    private static final float APPEAR_TIME = 0.25f;          // the journal fades in (and rises a little)
    private static final float PREVIEW_FADE = 0.15f;         // the photo fades in when another page is chosen
    private static final float SAVED_TIME = 1.2f;            // "Saved." stays this long, then the journal closes
    private static final float HIGHLIGHT_SPEED = 18f;        // how fast the highlight glides to the chosen page

    private final GlyphLayout layout = new GlyphLayout();
    private final Map<String, Texture> roomPictures = new HashMap<>();   // kept while open
    private final Texture[] screenshots = new Texture[SaveSystem.PAGES + 1];
    private Texture book;
    private final SaveSystem.Info[] infos = new SaveSystem.Info[SaveSystem.PAGES + 1];
    private boolean open = false;
    private Mode mode;
    private Page page;
    private int selected;
    private boolean confirmYes;                              // on the "Write over?" question
    private float timer;                                     // SAVED / FAILED: time left
    private float appear;                                    // 0 -> 1 while it opens
    private float previewAlpha;
    private float highlightY;                                // where the highlight is drawn (glides)
    private IntPredicate writer;
    private float lastMouseX = Float.NaN, lastMouseY = Float.NaN;

    public boolean isOpen() {
        return open;
    }

    /** Opens the journal to write in: writer saves the game on the chosen page (1 ... 7), false = it failed. */
    public void openToSave(IntPredicate writer, float mouseX, float mouseY) {
        this.writer = writer;
        open(Mode.SAVE, mouseX, mouseY);
    }

    /** Opens the list of saves to load one (update() then returns LOAD, see chosen()). */
    public void openToLoad(float mouseX, float mouseY) {
        open(Mode.LOAD, mouseX, mouseY);
    }

    /** The save that was chosen to load (0 = the autosave). */
    public int chosen() {
        return selected;
    }

    private void open(Mode mode, float mouseX, float mouseY) {
        this.mode = mode;
        open = true;
        page = Page.LIST;
        appear = 0;
        previewAlpha = 0;
        GameApp.addFont(TITLE_FONT, GameFont.make(HANDWRITING, 50, false));
        GameApp.addFont(BIG_FONT, GameFont.make(HANDWRITING, 31, false));
        GameApp.addFont(SMALL_FONT, GameFont.make(HANDWRITING, 24, false));
        book = new Texture(Gdx.files.internal(BOOK_PICTURE), true);
        book.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        readPages();
        // SAVE: the page written on last; LOAD: the newest save
        selected = mode == Mode.LOAD ? Math.max(0, SaveSystem.newest()) : SaveSystem.lastPage();
        highlightY = Float.NaN;                              // jumps to the chosen page the first time it is drawn
        lastMouseX = mouseX;                                 // the mouse only picks a page after it moves
        lastMouseY = mouseY;
        Bgm.setDimmed(true);
    }

    private void close() {
        open = false;
        Bgm.setDimmed(false);
        GameApp.disposeFont(TITLE_FONT);
        GameApp.disposeFont(BIG_FONT);
        GameApp.disposeFont(SMALL_FONT);
        if (book != null) {
            book.dispose();
            book = null;
        }
        if (whitePixelTexture != null) {
            whitePixelTexture.dispose();
            whitePixelTexture = null;
        }
        disposeScreenshots();
        for (Texture texture : roomPictures.values()) {
            texture.dispose();
        }
        roomPictures.clear();
    }

    /** Reads what is on every page and loads its pictures (again after saving: the picture is new). */
    private void readPages() {
        disposeScreenshots();
        for (int i = 0; i <= SaveSystem.PAGES; i++) {
            infos[i] = SaveSystem.info(i);
            SaveSystem.Info info = infos[i];
            if (info == null) {
                continue;
            }
            if (info.screenshot() != null) {
                try {
                    screenshots[i] = new Texture(info.screenshot());
                    screenshots[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                } catch (Exception e) {
                    screenshots[i] = null;           // a broken picture: the room picture is shown instead
                }
            }
            String room = info.roomPicture();
            if (screenshots[i] == null && room != null && !roomPictures.containsKey(room) && Gdx.files.internal(room).exists()) {
                Texture texture = new Texture(Gdx.files.internal(room), true);    // smooth when made small
                texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
                roomPictures.put(room, texture);
            }
        }
    }

    private void disposeScreenshots() {
        for (int i = 0; i < screenshots.length; i++) {
            if (screenshots[i] != null) {
                screenshots[i].dispose();
                screenshots[i] = null;
            }
        }
    }

    /** Can this page be chosen now? */
    private boolean canChoose(int i) {
        return mode == Mode.SAVE ? i != SaveSystem.AUTOSAVE : infos[i] != null;
    }

    // ---------- input ----------

    /** Keys and mouse. Call every frame while open. */
    public Result update(float mouseX, float mouseY, float worldW, float worldH) {
        if (!open) {
            return Result.NOTHING;
        }
        float delta = Math.min(Gdx.graphics.getDeltaTime(), 1 / 30f);
        appear = Math.min(1, appear + delta / APPEAR_TIME);
        previewAlpha = Math.min(1, previewAlpha + delta / PREVIEW_FADE);

        if (page == Page.SAVED || page == Page.FAILED) {
            timer -= delta;
            boolean skip = page == Page.FAILED && anyKeyOrClick();
            if (timer <= 0 || skip) {
                if (page == Page.SAVED) {
                    close();
                    return Result.CLOSED;
                }
                page = Page.LIST;                            // failed: back to the pages
            }
            return Result.NOTHING;
        }
        boolean choose = GameApp.isKeyJustPressed(Input.Keys.ENTER) || GameApp.isKeyJustPressed(Input.Keys.SPACE)
                || GameApp.isKeyJustPressed(Input.Keys.E);
        boolean click = GameApp.isButtonJustPressed(Input.Buttons.LEFT);
        boolean mouseMoved = mouseX != lastMouseX || mouseY != lastMouseY;
        lastMouseX = mouseX;
        lastMouseY = mouseY;

        if (page == Page.CONFIRM) {
            confirmInput(choose, click, mouseMoved, mouseX, mouseY, worldW, worldH);
            return Result.NOTHING;
        }
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) || GameApp.isButtonJustPressed(Input.Buttons.RIGHT)) {
            Sfx.play(Sfx.CONFIRM);
            close();
            return Result.CLOSED;
        }
        int before = selected;
        if (GameApp.isKeyJustPressed(Input.Keys.UP) || GameApp.isKeyJustPressed(Input.Keys.W)) {
            selected = next(-1);
        }
        if (GameApp.isKeyJustPressed(Input.Keys.DOWN) || GameApp.isKeyJustPressed(Input.Keys.S)) {
            selected = next(+1);
        }
        int hovered = rowAt(mouseX, mouseY, worldW, worldH);
        if (mouseMoved && hovered >= 0) {
            selected = hovered;                              // the mouse may also point at a page it can't choose (to look at it)
        }
        if (selected != before) {
            Sfx.play(Sfx.MOVE);
            previewAlpha = 0;
        }
        boolean clickedRow = click && hovered >= 0 && hovered == selected;
        if (choose || clickedRow) {
            if (!canChoose(selected)) {
                Sfx.play(Sfx.KEY_WRONG);                     // the autosave (saving) or an empty page (loading)
                return Result.NOTHING;
            }
            Sfx.play(Sfx.CONFIRM);
            if (mode == Mode.LOAD) {
                close();
                return Result.LOAD;
            }
            if (infos[selected] != null) {
                page = Page.CONFIRM;                         // there is a save on it: ask first
                confirmYes = false;                          // "No" first, to be safe
            } else {
                write();
            }
        }
        return Result.NOTHING;
    }

    private void confirmInput(boolean choose, boolean click, boolean mouseMoved, float mx, float my, float worldW, float worldH) {
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) || GameApp.isButtonJustPressed(Input.Buttons.RIGHT)) {
            Sfx.play(Sfx.CONFIRM);
            page = Page.LIST;
            return;
        }
        boolean before = confirmYes;
        if (GameApp.isKeyJustPressed(Input.Keys.LEFT) || GameApp.isKeyJustPressed(Input.Keys.A)) confirmYes = true;
        if (GameApp.isKeyJustPressed(Input.Keys.RIGHT) || GameApp.isKeyJustPressed(Input.Keys.D)) confirmYes = false;
        if (GameApp.isKeyJustPressed(Input.Keys.UP) || GameApp.isKeyJustPressed(Input.Keys.DOWN)
                || GameApp.isKeyJustPressed(Input.Keys.W) || GameApp.isKeyJustPressed(Input.Keys.S)) {
            confirmYes = !confirmYes;
        }
        Rectangle yes = confirmButton(true, worldW, worldH), no = confirmButton(false, worldW, worldH);
        if (mouseMoved && yes.contains(mx, my)) confirmYes = true;
        if (mouseMoved && no.contains(mx, my)) confirmYes = false;
        if (confirmYes != before) {
            Sfx.play(Sfx.MOVE);
        }
        boolean clicked = click && (yes.contains(mx, my) || no.contains(mx, my));
        if (choose || clicked) {
            Sfx.play(Sfx.CONFIRM);
            if (confirmYes) {
                write();
            } else {
                page = Page.LIST;
            }
        }
    }

    /** Saves on the chosen page: the pen scratches, the page shows the new save, "Saved.", then it closes. */
    private void write() {
        if (!writer.test(selected)) {
            Sfx.play(Sfx.KEY_WRONG);
            page = Page.FAILED;
            timer = 3f;
            return;
        }
        Sfx.play(Sfx.SAVE);
        readPages();
        previewAlpha = 0;                                    // the new picture fades in
        page = Page.SAVED;
        timer = SAVED_TIME;
    }

    private boolean anyKeyOrClick() {
        return GameApp.isKeyJustPressed(Input.Keys.ENTER) || GameApp.isKeyJustPressed(Input.Keys.SPACE)
                || GameApp.isKeyJustPressed(Input.Keys.E) || GameApp.isKeyJustPressed(Input.Keys.ESCAPE)
                || GameApp.isButtonJustPressed(Input.Buttons.LEFT);
    }

    /** The next page up (-1) or down (+1) that can be chosen. */
    private int next(int direction) {
        int i = selected;
        for (int tries = 0; tries <= SaveSystem.PAGES; tries++) {
            i = (i + direction + SaveSystem.PAGES + 1) % (SaveSystem.PAGES + 1);
            if (canChoose(i)) {
                return i;
            }
        }
        return selected;
    }

    // ---------- layout ----------

    private float bookScale() {
        return BOOK_H / BOOK_IMG_H;
    }

    private float bookX(float worldW) {
        return worldW / 2 - BOOK_IMG_W * bookScale() / 2;
    }

    /** The bottom of the book; it rises a little while the journal appears. */
    private float bookY(float worldH) {
        float rise = 14 * (1 - eased(appear));
        return worldH / 2 - BOOK_H / 2 - rise;
    }

    /** A page of the book in world units (left or right). */
    private Rectangle pageRect(boolean left, float worldW, float worldH) {
        float k = bookScale(), x0 = bookX(worldW), y0 = bookY(worldH);
        float px0 = left ? LEFT_PAGE_X0 : RIGHT_PAGE_X0, px1 = left ? LEFT_PAGE_X1 : RIGHT_PAGE_X1;
        return new Rectangle(x0 + px0 * k, y0 + (BOOK_IMG_H - PAGE_BOTTOM) * k, (px1 - px0) * k, (PAGE_BOTTOM - PAGE_TOP) * k);
    }

    private Rectangle row(int i, float worldW, float worldH) {
        Rectangle page = pageRect(true, worldW, worldH);
        float top = page.y + page.height - TITLE_SPACE;
        float extra = i == 0 ? 0 : 10;                       // a bit of space under the autosave
        return new Rectangle(page.x + PAGE_MARGIN, top - (i + 1) * ROW_H - i * ROW_GAP - extra,
                page.width - PAGE_MARGIN * 2, ROW_H);
    }

    private int rowAt(float mx, float my, float worldW, float worldH) {
        for (int i = 0; i <= SaveSystem.PAGES; i++) {
            if (row(i, worldW, worldH).contains(mx, my)) return i;
        }
        return -1;
    }

    private Rectangle picture(float worldW, float worldH) {
        Rectangle page = pageRect(false, worldW, worldH);
        float x = page.x + page.width / 2 - PICTURE_W / 2;
        float top = page.y + page.height - 58;
        return new Rectangle(x, top - PICTURE_H, PICTURE_W, PICTURE_H);
    }

    private Rectangle confirmBox(float worldW, float worldH) {
        return new Rectangle(worldW / 2 - 220, worldH / 2 - 90, 440, 180);
    }

    private Rectangle confirmButton(boolean yes, float worldW, float worldH) {
        Rectangle box = confirmBox(worldW, worldH);
        float x = yes ? box.x + 80 : box.x + box.width - 80 - 100;
        return new Rectangle(x, box.y + 24, 100, 40);
    }

    private static float eased(float t) {
        return t * t * (3 - 2 * t);
    }

    // ---------- drawing ----------

    public void render(float worldW, float worldH) {
        if (!open) {
            return;
        }
        float a = eased(appear);                             // everything fades in together
        Rectangle left = pageRect(true, worldW, worldH);
        Rectangle chosenRow = row(selected, worldW, worldH);
        if (Float.isNaN(highlightY)) {
            highlightY = chosenRow.y;
        }
        highlightY += (chosenRow.y - highlightY) * Math.min(1, HIGHLIGHT_SPEED * Gdx.graphics.getDeltaTime());
        Rectangle pic = picture(worldW, worldH);

        // ----- the dark room around it, the book -----
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(-10, -10, worldW + 20, worldH + 20, fade(DARKEN, a));
        GameApp.endShapeRendering();
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        GameApp.getSpriteBatch().setColor(1, 1, 1, a);
        GameApp.getSpriteBatch().draw(book, bookX(worldW), bookY(worldH), BOOK_IMG_W * bookScale(), BOOK_H);
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        GameApp.endSpriteRendering();

        // ----- on the left page: the ruled lines and the chosen line -----
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        if (page != Page.CONFIRM) {
            GameApp.drawRect(chosenRow.x - 6, highlightY, chosenRow.width + 12, ROW_H, fade(ROW_SELECTED, a));
        }
        for (int i = 0; i <= SaveSystem.PAGES; i++) {
            Rectangle r = row(i, worldW, worldH);
            GameApp.drawRect(r.x, r.y, r.width, 1.5f, fade(RULE, a));
        }
        float titleLine = left.y + left.height - TITLE_SPACE + 8;
        GameApp.drawRect(left.x + PAGE_MARGIN, titleLine, left.width - PAGE_MARGIN * 2, 2, fade(RULE, a));
        GameApp.endShapeRendering();

        // ----- the photo on the right page, a little crooked, on white photo paper with a soft shadow -----
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        drawPhoto(pic, a);
        GameApp.endSpriteRendering();

        // ----- the writing -----
        BitmapFont title = GameApp.getFont(TITLE_FONT), big = GameApp.getFont(BIG_FONT), small = GameApp.getFont(SMALL_FONT);
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        float titleY = left.y + left.height - 44;
        drawText(title, mode == Mode.SAVE ? "Journal" : "Continue", left.x + PAGE_MARGIN, titleY, fade(INK, a), -1);
        drawText(small, mode == Mode.SAVE ? "Choose a page to write on." : "Choose a save to go on from.",
                left.x + left.width - PAGE_MARGIN, titleY - 6, fade(INK_SOFT, a), 1);
        for (int i = 0; i <= SaveSystem.PAGES; i++) {
            drawRow(i, row(i, worldW, worldH), big, small, a);
        }
        drawPreview(pic, big, small, a);
        Rectangle right = pageRect(false, worldW, worldH);
        drawText(small, footer(), right.x + right.width / 2, right.y + 34, fade(footerColor(), a), 0);
        GameApp.endSpriteRendering();

        // ----- the red ink mark in front of the chosen page, the "Saved" flash, the question -----
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        if (page != Page.CONFIRM) {
            float mx = chosenRow.x - 18, my = highlightY + ROW_H / 2;
            GameApp.setColor(fade(RED_INK, a));
            GameApp.getShapeRenderer().triangle(mx, my + 7, mx, my - 7, mx + 10, my);
        }
        if (page == Page.SAVED) {
            float flash = Math.max(0, timer - (SAVED_TIME - 0.45f)) / 0.45f;   // a white flash over the new photo
            GameApp.drawRect(pic.x, pic.y, pic.width, pic.height, new Color(1, 1, 1, 0.3f * flash));
        }
        GameApp.endShapeRendering();
        if (page == Page.CONFIRM) {
            renderConfirm(worldW, worldH, big);
        }
        GameApp.disableTransparency();
    }

    /** The photo of the chosen save: white photo paper, a soft shadow, a little crooked. Empty: a faint pencil box. */
    private void drawPhoto(Rectangle pic, float a) {
        SaveSystem.Info info = infos[selected];
        float p = a * eased(previewAlpha);
        Texture white = whitePixel();
        float cx = pic.x + pic.width / 2, cy = pic.y + pic.height / 2;
        if (info == null) {
            GameApp.getSpriteBatch().setColor(EMPTY_PICTURE.r, EMPTY_PICTURE.g, EMPTY_PICTURE.b, EMPTY_PICTURE.a * a);
            GameApp.getSpriteBatch().draw(white, pic.x, pic.y, pic.width, pic.height);
            GameApp.getSpriteBatch().setColor(Color.WHITE);
            return;
        }
        float bw = pic.width + PHOTO_BORDER * 2, bh = pic.height + PHOTO_BORDER * 2;
        GameApp.getSpriteBatch().setColor(PHOTO_SHADOW.r, PHOTO_SHADOW.g, PHOTO_SHADOW.b, PHOTO_SHADOW.a * p);
        GameApp.getSpriteBatch().draw(white, cx - bw / 2 + 5, cy - bh / 2 - 6, bw / 2, bh / 2, bw, bh, 1, 1, PHOTO_TILT,
                0, 0, 1, 1, false, false);
        GameApp.getSpriteBatch().setColor(PHOTO_PAPER.r, PHOTO_PAPER.g, PHOTO_PAPER.b, p);
        GameApp.getSpriteBatch().draw(white, cx - bw / 2, cy - bh / 2, bw / 2, bh / 2, bw, bh, 1, 1, PHOTO_TILT,
                0, 0, 1, 1, false, false);
        Texture shot = screenshots[selected];
        Texture picture = shot;
        int srcX = 0, srcY = 0, srcW = 0, srcH = 0;
        Color tint = Color.WHITE;
        if (shot != null) {
            srcW = shot.getWidth();
            srcH = shot.getHeight();
        } else {
            // an older save without a picture: the room picture, cut to the same shape, dark blue at night
            picture = info.roomPicture() == null ? null : roomPictures.get(info.roomPicture());
            if (picture != null) {
                tint = info.night() ? NIGHT_TINT : Color.WHITE;
                float cropH = picture.getWidth() * PICTURE_H / PICTURE_W;
                srcY = (int) Math.max(0, (picture.getHeight() - cropH) / 2);
                srcW = picture.getWidth();
                srcH = (int) Math.min(cropH, picture.getHeight());
            }
        }
        if (picture != null) {
            GameApp.getSpriteBatch().setColor(tint.r, tint.g, tint.b, p);
            GameApp.getSpriteBatch().draw(picture, pic.x, pic.y, pic.width / 2, pic.height / 2, pic.width, pic.height,
                    1, 1, PHOTO_TILT, srcX, srcY, srcW, srcH, false, false);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
    }

    private Texture whitePixelTexture;

    /** A 1 x 1 white picture, to draw coloured, turned rectangles with the sprite batch. */
    private Texture whitePixel() {
        if (whitePixelTexture == null) {
            com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(1, 1, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
            pixmap.setColor(Color.WHITE);
            pixmap.fill();
            whitePixelTexture = new Texture(pixmap);
            pixmap.dispose();
        }
        return whitePixelTexture;
    }

    private String footer() {
        return switch (page) {
            case SAVED -> "Saved.";
            case FAILED -> "The game could not be saved.";
            default -> mode == Mode.SAVE && selected == SaveSystem.AUTOSAVE
                    ? "The autosave is written after every minigame."
                    : "Enter: choose      Esc: back";
        };
    }

    private Color footerColor() {
        return switch (page) {
            case SAVED -> INK;
            case FAILED -> RED_INK;
            default -> INK_FAINT;
        };
    }

    /** A page in the list: its number, the place, the day and the play time, written in ink. */
    private void drawRow(int i, Rectangle r, BitmapFont big, BitmapFont small, float a) {
        SaveSystem.Info info = infos[i];
        boolean on = i == selected && page != Page.CONFIRM;
        boolean can = canChoose(i);
        Color main = !can ? INK_FAINT : (on ? INK : INK_SOFT);
        Color side = !can ? INK_FAINT : INK_SOFT;
        float midY = r.y + r.height / 2;

        String number = i == SaveSystem.AUTOSAVE ? "Auto" : String.valueOf(i);
        drawText(i == SaveSystem.AUTOSAVE ? small : big, number, r.x + 24, midY, fade(on ? RED_INK : side, a), 0);
        float textX = r.x + 62;
        if (info == null) {
            drawText(small, i == SaveSystem.AUTOSAVE ? "No autosave yet" : "Empty page", textX, midY, fade(INK_FAINT, a), -1);
            return;
        }
        drawText(big, info.place(), textX, midY + 11, fade(main, a), -1);
        drawText(small, info.dayText(), textX, midY - 18, fade(side, a), -1);
        drawText(small, info.playTimeText(), r.x + r.width - 6, midY - 18, fade(side, a), 1);
    }

    /** Under the photo: which page, when, where, the day and the play time. */
    private void drawPreview(Rectangle pic, BitmapFont big, BitmapFont small, float a) {
        SaveSystem.Info info = infos[selected];
        float p = a * eased(previewAlpha);
        float textY = pic.y - 40;
        if (info == null) {
            drawText(big, selected == SaveSystem.AUTOSAVE ? "No autosave yet" : "Empty page",
                    pic.x + pic.width / 2, pic.y + pic.height / 2 + 14, fade(INK_SOFT, p), 0);
            String hint = mode == Mode.LOAD ? "Nothing is saved here."
                    : selected == SaveSystem.AUTOSAVE ? "It is written after every minigame." : "Write here to save the game.";
            drawText(small, hint, pic.x + pic.width / 2, pic.y + pic.height / 2 - 20, fade(INK_FAINT, p), 0);
            return;
        }
        String name = selected == SaveSystem.AUTOSAVE ? "Autosave" : "Page " + selected;
        drawText(small, name, pic.x, textY, fade(RED_INK, p), -1);
        drawText(small, info.dateText(), pic.x + pic.width, textY, fade(INK_SOFT, p), 1);
        drawText(big, info.place(), pic.x, textY - 40, fade(INK, p), -1);
        drawText(small, info.dayText(), pic.x, textY - 80, fade(INK_SOFT, p), -1);
        drawText(small, "Play time  " + info.playTimeText(), pic.x + pic.width, textY - 80, fade(INK_SOFT, p), 1);
    }

    private void renderConfirm(float worldW, float worldH, BitmapFont font) {
        Rectangle box = confirmBox(worldW, worldH);
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(-10, -10, worldW + 20, worldH + 20, new Color(0, 0, 0, 0.4f));
        GameApp.drawRect(box.x + 5, box.y - 6, box.width, box.height, PHOTO_SHADOW);
        GameApp.drawRect(box.x, box.y, box.width, box.height, NOTE_PAPER);
        GameApp.endShapeRendering();
        GameApp.setLineWidth(2f);
        GameApp.startShapeRenderingOutlined();
        GameApp.drawRect(box.x + 6, box.y + 6, box.width - 12, box.height - 12, NOTE_LINE);
        GameApp.endShapeRendering();
        GameApp.setLineWidth(1f);

        GameApp.startSpriteRendering();
        drawText(font, "Write over page " + selected + "?", worldW / 2, box.y + box.height - 46, INK, 0);
        drawText(GameApp.getFont(SMALL_FONT), "The save on it will be gone.", worldW / 2, box.y + box.height - 82, INK_SOFT, 0);
        for (boolean yes : new boolean[]{true, false}) {
            Rectangle b = confirmButton(yes, worldW, worldH);
            drawText(font, yes ? "Yes" : "No", b.x + b.width / 2, b.y + b.height / 2, yes == confirmYes ? RED_INK : INK_SOFT, 0);
        }
        GameApp.endSpriteRendering();

        Rectangle b = confirmButton(confirmYes, worldW, worldH);
        layout.setText(font, confirmYes ? "Yes" : "No");
        float mx = b.x + b.width / 2 - layout.width / 2 - 22, my = b.y + b.height / 2;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.setColor(RED_INK);
        GameApp.getShapeRenderer().triangle(mx, my + 7, mx, my - 7, mx + 10, my);
        GameApp.endShapeRendering();
    }

    private static Color fade(Color color, float alpha) {
        return new Color(color.r, color.g, color.b, color.a * alpha);
    }

    /** align: -1 = left edge at x, 0 = centred on x, 1 = right edge at x. y = middle of the text. */
    private void drawText(BitmapFont font, String text, float x, float y, Color color, int align) {
        font.setColor(color);
        layout.setText(font, text);
        float left = align < 0 ? x : (align == 0 ? x - layout.width / 2 : x - layout.width);
        font.draw(GameApp.getSpriteBatch(), layout, Math.round(left), Math.round(y + layout.height / 2));
    }
}
