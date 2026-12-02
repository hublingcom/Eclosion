package nl.saxion.game.eclosion.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.BufferUtils;

import java.nio.IntBuffer;

/**
 * A small picture of the game screen for a save (what the journal shows): taken from what is drawn
 * right now, made small, and kept until it is written next to the save.
 *
 * <pre>{@code
 * // in render(), after the room is drawn and BEFORE the text box / menus:
 * SaveScreenshot.take();
 * // later, when saving:
 * SaveScreenshot.write(file);
 * }</pre>
 */
public final class SaveScreenshot {
    public static final int WIDTH = 384, HEIGHT = 216;      // 16:9, sharp enough for the big preview in the journal

    private static Pixmap picture;

    private SaveScreenshot() {
    }

    /** Takes the picture now: the whole game area (without black bars in fullscreen), made small. */
    public static void take() {
        take(0, 0, 1, 1);
    }

    /**
     * Takes the picture of a part of the game area: the room picture, without the black around it.
     * The part is given in world units (x, y, w, h) of a world that is worldW x worldH big.
     */
    public static void take(Rectangle part, float worldW, float worldH) {
        take(part.x / worldW, part.y / worldH, part.width / worldW, part.height / worldH);
    }

    /** fx, fy, fw, fh: the part of the game area, 0 ... 1. */
    private static void take(float fx, float fy, float fw, float fh) {
        IntBuffer viewport = BufferUtils.newIntBuffer(16);
        Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, viewport);    // where the game is drawn on the window
        int vx = viewport.get(0), vy = viewport.get(1), vw = viewport.get(2), vh = viewport.get(3);
        int x = vx + Math.max(0, Math.round(fx * vw)), y = vy + Math.max(0, Math.round(fy * vh));
        int w = Math.min(Math.round(fw * vw), vx + vw - x), h = Math.min(Math.round(fh * vh), vy + vh - y);
        if (w <= 0 || h <= 0) {
            return;
        }
        Pixmap screen = Pixmap.createFromFrameBuffer(x, y, w, h);
        int[] cut = drawnPart(screen);                       // leave out the black around the room
        Pixmap small = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
        small.setFilter(Pixmap.Filter.BiLinear);
        small.drawPixmap(screen, cut[0], cut[1], cut[2], cut[3], 0, 0, WIDTH, HEIGHT);
        screen.dispose();
        // the screen is read from the bottom up: turn it the right way round, and make it fully opaque
        Pixmap upright = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
        upright.setBlending(Pixmap.Blending.None);
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                upright.drawPixel(col, HEIGHT - 1 - row, small.getPixel(col, row) | 0xFF);
            }
        }
        small.dispose();
        forget();
        picture = upright;
    }

    /**
     * The part of the screen where something is drawn (the room pictures have black around the room):
     * {x, y, w, h} around everything that is not black, a little bigger, made 16:9 like the picture.
     */
    private static int[] drawnPart(Pixmap screen) {
        int w = screen.getWidth(), h = screen.getHeight();
        int left = w, right = -1, bottom = h, top = -1;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                int c = screen.getPixel(x, y);
                int brightness = ((c >>> 24) & 0xFF) + ((c >>> 16) & 0xFF) + ((c >>> 8) & 0xFF);
                if (brightness > 3 * 14) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    bottom = Math.min(bottom, y);
                    top = Math.max(top, y);
                }
            }
        }
        if (right < 0) {
            return new int[]{0, 0, w, h};                    // all black: the whole screen
        }
        int margin = Math.round(w * 0.01f);
        float cw = right - left + 1 + 2 * margin, ch = top - bottom + 1 + 2 * margin;
        float cx = (left + right) / 2f, cy = (bottom + top) / 2f;
        // 16:9: make the short side longer (not cut anything off), but never more than the screen
        if (cw / ch < (float) WIDTH / HEIGHT) {
            cw = ch * WIDTH / HEIGHT;
        } else {
            ch = cw * HEIGHT / WIDTH;
        }
        cw = Math.min(cw, w);
        ch = Math.min(ch, h);
        int cutX = Math.round(Math.max(0, Math.min(w - cw, cx - cw / 2)));
        int cutY = Math.round(Math.max(0, Math.min(h - ch, cy - ch / 2)));
        return new int[]{cutX, cutY, Math.round(cw), Math.round(ch)};
    }

    /** True when a picture was taken and not written yet. */
    public static boolean has() {
        return picture != null;
    }

    /** Writes the picture as a PNG file (and forgets it). Without a picture the old file is deleted. */
    public static void write(FileHandle file) {
        if (picture == null) {
            if (file.exists()) {
                file.delete();                       // no picture for this save: the journal shows the room instead
            }
            return;
        }
        PixmapIO.writePNG(file, picture);
        forget();
    }

    public static void forget() {
        if (picture != null) {
            picture.dispose();
            picture = null;
        }
    }
}
