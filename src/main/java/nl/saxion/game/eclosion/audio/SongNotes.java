package nl.saxion.game.eclosion.audio;

import com.badlogic.gdx.Gdx;

import java.util.ArrayList;

/**
 * Which notes sound in a piece of music at a moment, read from a small text file next to the music
 * (one line every STEP seconds, the notes as numbers 0 = C ... 11 = B, strongest first).
 * With it a sound effect can play a note that fits the music right now, even when the music changes key.
 *
 *   SongNotes notes = new SongNotes("audio/music_minigame1_notes.txt");
 *   int[] now = notes.at(Bgm.position());     // e.g. {0, 3, 7} = C, E flat, G
 */
public class SongNotes {
    public static final float STEP = 0.25f;       // seconds per line in the file

    private final int[][] lines;

    public SongNotes(String file) {
        ArrayList<int[]> list = new ArrayList<>();
        for (String line : Gdx.files.internal(file).readString().split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(" ");
            int[] notes = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                notes[i] = Integer.parseInt(parts[i]);
            }
            list.add(notes);
        }
        lines = list.toArray(new int[0][]);
    }

    /** The notes sounding at this many seconds into the music (it loops, so later times start over). */
    public int[] at(float seconds) {
        int i = (int) (seconds / STEP) % lines.length;
        return lines[Math.max(0, i)];
    }

    /** How high to play a sound to get this many semitones above its own note (12 = one octave higher). */
    public static float pitch(int semitones) {
        return (float) Math.pow(2, semitones / 12.0);
    }
}
