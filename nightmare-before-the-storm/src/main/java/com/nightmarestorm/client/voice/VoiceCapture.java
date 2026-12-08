package com.nightmarestorm.client.voice;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.network.VoiceFramePayload;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

/**
 * Reads the microphone on its own thread, 40 ms at a time, and sends each block that should be heard.
 * The line is opened only while voice chat is on and wanted: with push-to-talk, only while the key is held
 * (plus a short release tail); with voice activation, for as long as voice chat is on. Audio is held only
 * for the 40 ms it takes to encode and send it — it is never written anywhere or kept.
 *
 * Developers can feed a WAV file in place of the microphone with
 * {@code -Dnightmarestorm.voice.testInput=/path/to.wav}; it loops, paced to real time.
 */
final class VoiceCapture implements Runnable {
    static final float RATE = 16000f;
    static final int BLOCK = 640;                       // 40 ms
    static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final int RELEASE_TAIL_MS = 240, HANGOVER_BLOCKS = 8;

    /** Written by the client thread each tick. */
    volatile boolean wanted, keyHeld, pushToTalk;
    volatile double thresholdDb, gain;
    /** Read by the HUD. */
    volatile float level;
    volatile boolean transmitting, failed;

    private volatile boolean running = true;
    private Input input;
    private long releasedAt;
    private int hangover, seq;

    void stop() { running = false; }

    @Override
    public void run() {
        byte[] raw = new byte[BLOCK * 2];
        short[] pcm = new short[BLOCK];
        long retryAt = 0;
        while (running) {
            long now = System.currentTimeMillis();
            boolean open = wanted && (!pushToTalk || keyHeld || now - releasedAt < RELEASE_TAIL_MS);
            if (keyHeld) releasedAt = now;
            if (!open) {
                close();
                transmitting = false; level = 0;
                sleep(20);
                continue;
            }
            if (input == null) {
                if (now < retryAt) { sleep(50); continue; }
                try {
                    input = Input.open();
                    failed = false;
                } catch (Exception e) {
                    if (!failed) NightmareStorm.LOG.warn("Proximity voice: no microphone available ({})", e.toString());
                    failed = true;
                    retryAt = now + 5000;
                    continue;
                }
            }
            int got;
            try { got = input.read(raw); } catch (IOException e) { close(); failed = true; retryAt = now + 5000; continue; }
            if (got < raw.length) { sleep(10); continue; }
            double sum = 0, g = gain;
            for (int i = 0; i < BLOCK; i++) {
                int s = (int) (((raw[2 * i] & 0xff) | (raw[2 * i + 1] << 8)) * g);
                s = Math.max(-32768, Math.min(32767, s));
                pcm[i] = (short) s;
                sum += (double) s * s;
            }
            double rms = Math.sqrt(sum / BLOCK) / 32768.0;
            double db = 20 * Math.log10(Math.max(rms, 1e-6));
            level = (float) Math.max(0, Math.min(1, (db + 60) / 60));
            boolean send;
            if (pushToTalk) send = true;
            else {
                if (db >= thresholdDb) hangover = HANGOVER_BLOCKS;
                send = hangover-- > 0;
            }
            transmitting = send;
            if (send) {
                try { PacketDistributor.sendToServer(new VoiceFramePayload(seq++, AdpcmCodec.encode(pcm))); }
                catch (RuntimeException e) { transmitting = false; }   // not connected yet / channel not negotiated
            }
        }
        close();
    }

    private void close() {
        if (input != null) { input.close(); input = null; }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /** The microphone, or the developer test file. */
    private interface Input {
        int read(byte[] b) throws IOException;
        void close();

        static Input open() throws Exception {
            String test = System.getProperty("nightmarestorm.voice.testInput");
            if (test != null && !test.isBlank()) return new FileInput(new File(test));
            TargetDataLine line = AudioSystem.getTargetDataLine(FORMAT);
            line.open(FORMAT, BLOCK * 2 * 4);
            line.start();
            return new Input() {
                public int read(byte[] b) { return line.read(b, 0, b.length); }
                public void close() { line.stop(); line.close(); }
            };
        }
    }

    private static final class FileInput implements Input {
        private final File file;
        private AudioInputStream in;
        private long next = System.nanoTime();

        FileInput(File file) throws Exception { this.file = file; reopen(); }

        private void reopen() throws Exception {
            if (in != null) in.close();
            in = AudioSystem.getAudioInputStream(FORMAT, AudioSystem.getAudioInputStream(file));
        }

        public int read(byte[] b) throws IOException {
            long wait = next - System.nanoTime();
            if (wait > 0) sleep(wait / 1_000_000);
            next = Math.max(next, System.nanoTime() - 200_000_000L) + 40_000_000L;
            int off = 0;
            while (off < b.length) {
                int n = in.read(b, off, b.length - off);
                if (n < 0) { try { reopen(); } catch (Exception e) { throw new IOException(e); } continue; }
                off += n;
            }
            return off;
        }

        public void close() { try { in.close(); } catch (IOException ignored) {} }
    }
}
