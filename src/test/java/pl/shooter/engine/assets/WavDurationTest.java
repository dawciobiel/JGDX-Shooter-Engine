package pl.shooter.engine.assets;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Covers reading a WAV's length out of its header, on synthetic bytes rather than recordings — the
 * awkward cases (a chunk before {@code data}, an odd chunk size, a truncated file) are easier to
 * construct than to find.
 * <p>
 * Worth pinning down because a wrong answer here is quiet: too short releases a concurrency slot while
 * the sound is still audible, too long holds it after the sound has stopped, and {@code UNKNOWN}
 * disables the limit altogether.
 */
class WavDurationTest {

    /** 44.1 kHz, mono, 16-bit — the format of every entity sound in the repository. */
    private static final int BYTE_RATE = 44100 * 2;

    private static byte[] le(int value) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array();
    }

    private static byte[] leShort(int value) {
        return ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort((short) value).array();
    }

    /** A well-formed WAV header followed by {@code dataBytes} of silence. */
    private static byte[] wav(int dataBytes, byte[]... chunksBeforeData) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("RIFF".getBytes());
        out.write(le(0));  // overall size: never read
        out.write("WAVE".getBytes());

        out.write("fmt ".getBytes());
        out.write(le(16));
        out.write(leShort(1));            // PCM
        out.write(leShort(1));            // mono
        out.write(le(44100));             // sample rate
        out.write(le(BYTE_RATE));         // byte rate
        out.write(leShort(2));            // block align
        out.write(leShort(16));           // bits per sample

        for (byte[] chunk : chunksBeforeData) {
            out.write(chunk);
        }

        out.write("data".getBytes());
        out.write(le(dataBytes));
        out.write(new byte[dataBytes]);
        return out.toByteArray();
    }

    private static byte[] chunk(String id, int size) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(id.getBytes());
        out.write(le(size));
        out.write(new byte[size + (size & 1)]);  // word-aligned, as in a real file
        return out.toByteArray();
    }

    private static float seconds(byte[] bytes) {
        return WavDuration.seconds(new ByteArrayInputStream(bytes));
    }

    @Test
    void readsTheLengthOfAPlainFile() throws IOException {
        assertEquals(1.0f, seconds(wav(BYTE_RATE)), 0.0001f);
        assertEquals(0.5f, seconds(wav(BYTE_RATE / 2)), 0.0001f);
    }

    @Test
    void skipsChunksSittingBetweenFmtAndData() throws IOException {
        // Real files carry LIST or fact chunks here; assuming a fixed offset would misread them.
        assertEquals(2.0f, seconds(wav(BYTE_RATE * 2, chunk("LIST", 26))), 0.0001f);
    }

    @Test
    void handlesAnOddSizedChunkBeforeData() throws IOException {
        // An odd chunk body is followed by a pad byte. Forgetting it desynchronises the whole walk,
        // and the parser then reads audio bytes as a chunk header.
        assertEquals(1.0f, seconds(wav(BYTE_RATE, chunk("LIST", 13))), 0.0001f);
    }

    @Test
    void anEmptyDataChunkIsZeroSecondsNotUnknown() throws IOException {
        assertEquals(0f, seconds(wav(0)), 0.0001f);
    }

    @Test
    void rejectsSomethingThatIsNotAWav() {
        assertEquals(WavDuration.UNKNOWN, seconds("this is not audio at all".getBytes()));
    }

    @Test
    void rejectsAnMp3RatherThanGuessing() {
        // MP3s are music here, and music is not concurrency-limited — but the parser must say so
        // rather than return a number, because a wrong duration is worse than no duration.
        byte[] mp3 = {(byte) 0xFF, (byte) 0xFB, (byte) 0x90, 0x44, 0, 0, 0, 0, 0, 0, 0, 0};
        assertEquals(WavDuration.UNKNOWN, seconds(mp3));
    }

    @Test
    void rejectsATruncatedHeader() throws IOException {
        byte[] full = wav(BYTE_RATE);
        byte[] cut = new byte[20];
        System.arraycopy(full, 0, cut, 0, cut.length);

        assertEquals(WavDuration.UNKNOWN, seconds(cut));
    }

    @Test
    void rejectsAFileWhoseDataComesBeforeFmt() throws IOException {
        // Nothing to divide by. Returning zero here would read as "already finished".
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("RIFF".getBytes());
        out.write(le(0));
        out.write("WAVE".getBytes());
        out.write("data".getBytes());
        out.write(le(BYTE_RATE));
        out.write(new byte[BYTE_RATE]);

        assertEquals(WavDuration.UNKNOWN, seconds(out.toByteArray()));
    }

    @Test
    void doesNotLoopForeverOnAFileWithNoDataChunk() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("RIFF".getBytes());
        out.write(le(0));
        out.write("WAVE".getBytes());
        for (int i = 0; i < 200; i++) {
            out.write(chunk("junk", 4));
        }

        assertEquals(WavDuration.UNKNOWN, seconds(out.toByteArray()));
    }

    @Test
    void agreesWithSoxOnARealRecording() {
        // Guards the synthetic tests above against testing a fiction: attack.wav is 0.336689 s by soxi.
        java.io.File file = new java.io.File("assets/audio/entities/enemies/zombie/attack.wav");
        if (!file.exists()) return;  // running from a different working directory

        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
            assertEquals(0.3367f, WavDuration.seconds(in), 0.001f);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
