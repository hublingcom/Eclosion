package nl.saxion.game.eclosion.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import nl.saxion.game.eclosion.audio.Bgm;
import nl.saxion.game.eclosion.audio.Sfx;
import nl.saxion.game.eclosion.ui.DialogueBox;
import nl.saxion.gameapp.GameApp;

/**
 * The little puppet theatre between day and night: red curtains open, the sun (or the moon) on a stick
 * goes down, the sky changes colour and the moon (or the sun) comes up. It covers the whole screen.
 *
 * EVENING plays after every minigame (back in the main hall), MORNING when Ageha has slept (after the
 * sleeping cutscene / the dream). The videos are frames in textures/curtains/evening and .../morning
 * (15 s, 18 frames a second, 960 x 540), read one by one while it plays, so they don't fill the memory.
 *
 * The sounds start at the right moment of the video and stop with it:
 *   both: the two curtains sliding open, and while they open, the time it is now can be heard;
 *   evening: birds of the day, wolves howl as the evening comes, then insects and owls for the night;
 *   morning: insects and owls of the night, birds as the morning comes, and a rooster when the sun is up.
 * The music of the place goes quiet while it plays.
 *
 * <pre>{@code
 * curtain.start(DayNightCurtain.Kind.EVENING, true, this::autosave);   // true = the room fades in afterwards
 * // every frame: curtain.update(delta) and, over everything else, curtain.render(worldW, worldH)
 * }</pre>
 */
public class DayNightCurtain {

    private static final String DAY_SOUND = "audio/sfx_dawn_birds.ogg";
    private static final String NIGHT_SOUND = "audio/sfx_night_owls.ogg";

    /**
     * The two videos and their sounds; times are seconds into the video. While the curtains open, the time it is
     * now can be heard (birds by day, insects and owls at night); it fades away while the sky changes colour,
     * and the sound of the new time comes in.
     */
    public enum Kind {
        // day birds first; wolves right where the evening starts (the sky begins to turn blue at 8 s), then the night
        EVENING("evening", DAY_SOUND, 7.6f, 10.4f, NIGHT_SOUND, 8.6f, 11.4f, "audio/sfx_wolves_howl.ogg", 7.9f, 0.55f),
        // the night first; birds as the sky gets light (from 9 s), the rooster when the sun comes up (12 s)
        MORNING("morning", NIGHT_SOUND, 8.0f, 10.6f, DAY_SOUND, 9.0f, 11.8f, "audio/sfx_rooster.ogg", 11.9f, 0.5f);

        final String folder;
        final String before;           // the sound of the time it is now (from the start) ...
        final float beforeFadeFrom;    // ... fading away from here ...
        final float beforeGone;        // ... until here
        final String after;            // the sound of the new time
        final float afterFrom;         // it starts quietly here ...
        final float afterFull;         // ... and is fully there here
        final String call;             // the one animal sound (wolves / rooster)
        final float callAt;
        final float callVolume;

        Kind(String folder, String before, float beforeFadeFrom, float beforeGone, String after, float afterFrom,
             float afterFull, String call, float callAt, float callVolume) {
            this.folder = folder;
            this.before = before;
            this.beforeFadeFrom = beforeFadeFrom;
            this.beforeGone = beforeGone;
            this.after = after;
            this.afterFrom = afterFrom;
            this.afterFull = afterFull;
            this.call = call;
            this.callAt = callAt;
            this.callVolume = callVolume;
        }
    }

    // the two curtains sliding open, left and right (they start to move at 1.05 s); null = no sound
    private static final String CURTAIN_SOUND = "audio/sfx_curtain_open.ogg";
    private static final float CURTAIN_SOUND_AT = 0.95f;
    private static final float CURTAIN_VOLUME = 0.6f;
    private static final float BEFORE_IN = 1.2f;              // the sound of the time it is now comes in this fast

    private static final int FRAMES = 270;
    private static final float FPS = 18f;
    private static final float LENGTH = FRAMES / FPS;          // 15 s
    private static final int FRAME_W = 960, FRAME_H = 540;
    private static final float FADE_IN = 0.5f;                 // from black to the closed curtains
    private static final float TO_BLACK = 0.8f;                // at the end: the picture and the sounds fade away
    private static final float REVEAL = 0.7f;                  // then (if wanted) the place comes out of the black
    private static final float AMBIENCE_VOLUME = 0.55f;

    private enum Phase { BLACK_FIRST, FADE_IN, PLAY, TO_BLACK, REVEAL }

    private Kind kind;
    private Phase phase;
    private boolean playing = false;
    private boolean reveal;                // fade the place in afterwards (false: it stays black, the caller goes on)
    private Runnable whenDone;
    private float timer = 0;               // seconds in this phase
    private float videoTime = 0;           // seconds into the video
    private float sinceStart = 0;          // seconds since the curtains started to fade in
    private float blackFirst = 0;          // seconds of plain black before that
    private int frameShown = -1;
    private Texture frame;                 // one texture, the next frame is written into it
    private Music before;                  // the sound of the time it is now
    private Music after;                   // the sound of the new time
    private Music call;                    // wolves / rooster
    private Music curtainSound;
    private boolean callPlayed, curtainPlayed;

    // ---------- skipping (Dawon): hold Tab to jump to the end of the curtain, like in the bed cutscene ----------
    private static final int SKIP_KEY = Input.Keys.TAB;
    private static final float SKIP_HOLD = 0.7f;           // seconds to hold it (a short press does nothing)
    private float skipHeld = 0;
    private final GlyphLayout skipLayout = new GlyphLayout();

    /** Starts the curtain. reveal = afterwards the place fades in; whenDone runs at the very end (may be null). */
    public void start(Kind kind, boolean reveal, Runnable whenDone) {
        start(kind, reveal, whenDone, 0);
    }

    /** ... and first blackFirst seconds of plain black (quiet), before the curtains fade in. */
    public void start(Kind kind, boolean reveal, Runnable whenDone, float blackFirst) {
        stopSounds();
        this.kind = kind;
        this.reveal = reveal;
        this.whenDone = whenDone;
        this.blackFirst = blackFirst;
        phase = blackFirst > 0 ? Phase.BLACK_FIRST : Phase.FADE_IN;
        timer = 0;
        videoTime = 0;
        sinceStart = 0;
        frameShown = -1;
        callPlayed = false;
        curtainPlayed = false;
        skipHeld = 0;
        playing = true;
        if (frame == null) {
            frame = new Texture(FRAME_W, FRAME_H, Pixmap.Format.RGB888);
            frame.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        before = Gdx.audio.newMusic(Gdx.files.internal(kind.before));
        after = Gdx.audio.newMusic(Gdx.files.internal(kind.after));
        call = Gdx.audio.newMusic(Gdx.files.internal(kind.call));
        curtainSound = CURTAIN_SOUND != null ? Gdx.audio.newMusic(Gdx.files.internal(CURTAIN_SOUND)) : null;
        before.setVolume(0);
        after.setVolume(0);
        before.play();                     // the time it is now can be heard right away (it comes in softly)
        showFrame(0);
    }

    public boolean isPlaying() {
        return playing;
    }

    public void update(float delta) {
        if (!playing) {
            return;
        }
        timer += delta;
        sinceStart += delta;
        // hold Tab: straight to the end (the picture and the sounds fade to black, then it goes on as normal)
        boolean canSkip = phase == Phase.BLACK_FIRST || phase == Phase.FADE_IN || phase == Phase.PLAY;
        if (canSkip && Gdx.input.isKeyPressed(SKIP_KEY)) {
            skipHeld += delta;
            if (skipHeld >= SKIP_HOLD) {
                skipHeld = 0;
                next(Phase.TO_BLACK);
                return;
            }
        } else {
            skipHeld = 0;
        }
        switch (phase) {
            case BLACK_FIRST -> {
                Bgm.setQuiet(0);                                    // all quiet in the black
                if (timer >= blackFirst) {
                    next(Phase.FADE_IN);
                    sinceStart = 0;                                 // the time it is now comes in from here
                }
            }
            case FADE_IN -> {
                Bgm.setQuiet(1 - Math.min(1, timer / FADE_IN));    // the music of the place goes quiet
                setSoundVolumes(1);                                 // the time it is now comes in softly
                if (timer >= FADE_IN) {
                    next(Phase.PLAY);
                }
            }
            case PLAY -> {
                videoTime = Math.min(LENGTH, videoTime + delta);
                showFrame(Math.min(FRAMES - 1, (int) (videoTime * FPS)));
                playSounds();
                if (videoTime >= LENGTH) {
                    next(Phase.TO_BLACK);
                }
            }
            case TO_BLACK -> {
                float left = 1 - Math.min(1, timer / TO_BLACK);
                setSoundVolumes(left);                       // the sounds stop with the picture
                if (timer >= TO_BLACK) {
                    stopSounds();
                    if (reveal) {
                        next(Phase.REVEAL);
                    } else {
                        finish();
                    }
                }
            }
            case REVEAL -> {
                Bgm.setQuiet(Math.min(1, timer / REVEAL));        // the music comes back with the place
                if (timer >= REVEAL) {
                    finish();
                }
            }
        }
    }

    /** Draws the video over the whole screen (call it after everything else). */
    public void render(float worldW, float worldH) {
        if (!playing) {
            return;
        }
        if (phase != Phase.REVEAL) {
            GameApp.startSpriteRendering();
            GameApp.getSpriteBatch().setColor(Color.WHITE);
            GameApp.getSpriteBatch().draw(frame, 0, 0, worldW, worldH);
            GameApp.endSpriteRendering();
        }
        float black = switch (phase) {
            case BLACK_FIRST -> 1;
            case FADE_IN -> 1 - Math.min(1, timer / FADE_IN);
            case PLAY -> 0;
            case TO_BLACK -> Math.min(1, timer / TO_BLACK);
            case REVEAL -> 1 - Math.min(1, timer / REVEAL);
        };
        if (black > 0) {
            GameApp.enableTransparency();
            GameApp.startShapeRenderingFilled();
            GameApp.drawRect(-10, -10, worldW + 20, worldH + 20, new Color(0, 0, 0, black));
            GameApp.endShapeRendering();
            GameApp.disableTransparency();
        }
        if (phase == Phase.FADE_IN || phase == Phase.PLAY) {
            drawSkipHint(worldW);
        }
    }

    /** Bottom right: "Hold TAB to skip", with a small bar that fills while it is held (same as the bed cutscene). */
    private void drawSkipHint(float worldW) {
        float k = Math.min(1f, skipHeld / SKIP_HOLD);
        float x = worldW - 30, y = 32;
        GameApp.enableTransparency();
        GameApp.startSpriteRendering();
        BitmapFont font = GameApp.getFont(DialogueBox.TEXT_FONT);
        String text = "Hold TAB to skip";
        skipLayout.setText(font, text);
        font.setColor(0.85f, 0.83f, 0.8f, 0.55f + 0.45f * k);
        font.draw(GameApp.getSpriteBatch(), skipLayout, Math.round(x - skipLayout.width), Math.round(y + skipLayout.height / 2 + 6));
        font.setColor(Color.WHITE);
        GameApp.endSpriteRendering();
        if (k > 0) {
            GameApp.enableTransparency();
            GameApp.startShapeRenderingFilled();
            GameApp.drawRect(x - skipLayout.width, y - 12, skipLayout.width, 3, new Color(1, 1, 1, 0.2f));
            GameApp.drawRect(x - skipLayout.width, y - 12, skipLayout.width * k, 3, new Color(0.85f, 0.83f, 0.8f, 0.9f));
            GameApp.endShapeRendering();
        }
        GameApp.disableTransparency();
    }

    /** Frees the frame texture and stops the sounds (when the place is left). */
    public void dispose() {
        stopSounds();
        if (frame != null) {
            frame.dispose();
            frame = null;
        }
        if (playing) {
            playing = false;
            Bgm.setQuiet(1);
        }
    }

    // ---------- inside ----------
    private void next(Phase newPhase) {
        phase = newPhase;
        timer = 0;
    }

    private void finish() {
        playing = false;
        Bgm.setQuiet(1);
        if (frame != null) {
            frame.dispose();               // the next curtain makes a new one; no need to keep 2 MB around
            frame = null;
        }
        Runnable done = whenDone;
        whenDone = null;
        if (done != null) {
            done.run();
        }
    }

    /** Reads frame n from its file and puts it in the texture (only when it changed). */
    private void showFrame(int n) {
        if (n == frameShown || frame == null) {
            return;
        }
        Pixmap pixmap = new Pixmap(Gdx.files.internal(String.format("textures/curtains/%s/%03d.jpg", kind.folder, n)));
        if (pixmap.getFormat() == Pixmap.Format.RGB888) {
            frame.draw(pixmap, 0, 0);
        } else {
            // not the format of the texture: copy it into one that is
            Pixmap rgb = new Pixmap(FRAME_W, FRAME_H, Pixmap.Format.RGB888);
            rgb.drawPixmap(pixmap, 0, 0);
            frame.draw(rgb, 0, 0);
            rgb.dispose();
        }
        pixmap.dispose();
        frameShown = n;
    }

    /** Starts the sounds at their moments in the video. */
    private void playSounds() {
        if (!curtainPlayed && videoTime >= CURTAIN_SOUND_AT && curtainSound != null) {
            curtainPlayed = true;
            curtainSound.setVolume(CURTAIN_VOLUME * Sfx.volume);
            curtainSound.play();
        }
        if (!callPlayed && videoTime >= kind.callAt) {
            callPlayed = true;
            call.setVolume(kind.callVolume * Sfx.volume);
            call.play();
        }
        if (videoTime >= kind.afterFrom && !after.isPlaying()) {
            after.play();
        }
        setSoundVolumes(1);
    }

    /**
     * The sound of the time it is now: comes in softly at the start, fades away from beforeFadeFrom to beforeGone.
     * The sound of the new time: quiet at afterFrom, full at afterFull. Everything times `left` (1 .. 0) at the end.
     */
    private void setSoundVolumes(float left) {
        if (before != null) {
            float in = Math.min(1, sinceStart / BEFORE_IN);
            float out = 1 - (videoTime - kind.beforeFadeFrom) / (kind.beforeGone - kind.beforeFadeFrom);
            out = Math.max(0, Math.min(1, out));
            before.setVolume(AMBIENCE_VOLUME * Sfx.volume * in * out * left);
        }
        if (after != null) {
            float in = (videoTime - kind.afterFrom) / (kind.afterFull - kind.afterFrom);
            in = Math.max(0, Math.min(1, in));
            after.setVolume(AMBIENCE_VOLUME * Sfx.volume * in * left);
        }
        if (call != null && callPlayed) {
            call.setVolume(kind.callVolume * Sfx.volume * left);
        }
    }

    private void stopSounds() {
        before = stop(before);
        after = stop(after);
        call = stop(call);
        curtainSound = stop(curtainSound);
    }

    private static Music stop(Music music) {
        if (music != null) {
            music.stop();
            music.dispose();
        }
        return null;
    }
}
