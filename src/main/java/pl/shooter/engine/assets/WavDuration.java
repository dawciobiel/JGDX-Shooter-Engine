package pl.shooter.engine.assets;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Reads how long a WAV file plays for, from its header alone.
 * <p>
 * This exists because libGDX's {@code Sound} offers <b>neither a completion callback nor a duration
 * getter</b>, so the engine cannot otherwise know how many instances of a sound are still audible —
 * which is what a concurrency limit needs. The length is not a mystery, though: a WAV header states
 * the byte rate and the size of the audio data, and the quotient is the duration.
 * <p>
 * Deliberately free of libGDX types so it can be tested against synthetic headers rather than real
 * recordings. Only audio bodies are skipped, never read, so calling this is cheap even for a long file.
 * <p>
 * WAV only. That covers everything a concurrency limit applies to — entity sounds are all {@code .wav}
 * in this repository, and the MP3s are music, which is not subject to instance limits.
 */
public final class WavDuration {

    /** Returned when the stream is not a WAV, or is one this parser cannot make sense of. */
    public static final float UNKNOWN = -1f;

    /**
     * Chunk headers are 8 bytes and a malformed file could otherwise send the walk on forever; no real
     * WAV needs anything like this many chunks before {@code data}.
     */
    private static final int MAX_CHUNKS = 64;

    private WavDuration() {}

    /**
     * @return the duration in seconds, or {@link #UNKNOWN} when it cannot be determined — callers must
     *         treat that as "no limit can be enforced" rather than as zero, which would read as
     *         "already finished"
     */
    public static float seconds(InputStream stream) {
        try (DataInputStream in = new DataInputStream(stream)) {
            if (readTag(in) != 0x52494646) return UNKNOWN;  // "RIFF"
            readIntLE(in);                                  // overall size, not needed
            if (readTag(in) != 0x57415645) return UNKNOWN;  // "WAVE"

            int byteRate = 0;
            // Walk the chunks rather than assuming offsets: a WAV may carry LIST, fact or padding
            // chunks between fmt and data, and fixed offsets would silently misread those files.
            for (int i = 0; i < MAX_CHUNKS; i++) {
                int tag = readTag(in);
                int size = readIntLE(in);
                if (size < 0) return UNKNOWN;

                if (tag == 0x666d7420) {                    // "fmt "
                    readShortLE(in);                        // format code
                    readShortLE(in);                        // channels
                    readIntLE(in);                          // sample rate
                    byteRate = readIntLE(in);               // bytes per second — all we need
                    skip(in, size - 12);
                } else if (tag == 0x64617461) {             // "data"
                    if (byteRate <= 0) return UNKNOWN;      // data before fmt: nothing to divide by
                    return (float) size / byteRate;
                } else {
                    skip(in, size + (size & 1));            // chunks are word-aligned
                }
            }
            return UNKNOWN;
        } catch (IOException | RuntimeException malformed) {
            // A file we cannot measure must not stop a sound from playing, so this is not an error.
            return UNKNOWN;
        }
    }

    private static int readTag(DataInputStream in) throws IOException {
        return in.readInt();  // big-endian: chunk ids read naturally as four packed ASCII bytes
    }

    private static int readIntLE(DataInputStream in) throws IOException {
        return Integer.reverseBytes(in.readInt());
    }

    private static int readShortLE(DataInputStream in) throws IOException {
        return Short.toUnsignedInt(Short.reverseBytes(in.readShort()));
    }

    private static void skip(DataInputStream in, int bytes) throws IOException {
        for (int remaining = bytes; remaining > 0; ) {
            long skipped = in.skip(remaining);
            if (skipped <= 0) {
                in.readByte();  // skip() may return 0 legitimately; force progress or hit EOF
                remaining--;
            } else {
                remaining -= (int) skipped;
            }
        }
    }
}
