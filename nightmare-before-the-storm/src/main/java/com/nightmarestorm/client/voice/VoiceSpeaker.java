package com.nightmarestorm.client.voice;

import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * One other player's incoming voice: a small jitter buffer of decoded blocks, read by the sound engine's
 * streaming channel. Decoded audio lives only in this queue until it is played (well under a second).
 */
final class VoiceSpeaker {
    /** Blocks buffered before playback starts, and the most allowed to pile up before old ones are dropped. */
    static final int PREBUFFER = 2, MAX_QUEUED = 6;
    private static final short[] SILENCE = new short[VoiceCapture.BLOCK];
    private static final AudioFormat OUT = new AudioFormat(VoiceCapture.RATE, 16, 1, true, ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN);

    final int entityId;
    final ConcurrentLinkedDeque<short[]> queue = new ConcurrentLinkedDeque<>();
    volatile long lastPacketMs;
    /** 1 = clear line of sight, 0 = fully behind walls. Drives a low-pass and a volume cut. */
    volatile float clarity = 1f;
    float clarityTarget = 1f;
    /** Extra gain above 1 (the sound engine clamps volume to 1). */
    volatile float boost = 1f;
    volatile boolean ended, streamDone;
    long playedAt;
    float level;
    int lastSeq = -1;
    VoiceSoundInstance sound;
    private float filter;

    VoiceSpeaker(int entityId) { this.entityId = entityId; }

    void push(int seq, short[] pcm, long now) {
        // A restarted client counts from 0 again; anything else older than what we've played is a straggler.
        if (seq <= lastSeq && lastSeq - seq < 1000) return;
        lastSeq = seq;
        lastPacketMs = now;
        double sum = 0;
        for (short s : pcm) sum += (double) s * s;
        level = (float) Math.min(1, Math.sqrt(sum / pcm.length) / 6000.0);
        queue.add(pcm);
        while (queue.size() > MAX_QUEUED) queue.poll();
    }

    boolean speaking(long now) { return now - lastPacketMs < 250; }

    AudioStream stream() {
        return new AudioStream() {
            @Override public AudioFormat getFormat() { return OUT; }

            @Override
            public ByteBuffer read(int size) {
                short[] f = queue.poll();
                if (f == null) {
                    if (ended || System.currentTimeMillis() - lastPacketMs > 1500) { streamDone = true; return null; }
                    f = SILENCE;
                }
                float a = 0.18f + 0.82f * clarity, g = boost;
                ByteBuffer out = BufferUtils.createByteBuffer(f.length * 2);
                for (short s : f) {
                    filter += a * (s - filter);
                    out.putShort((short) Math.max(-32768, Math.min(32767, Math.round(filter * g))));
                }
                out.flip();
                return out;
            }

            @Override public void close() {}
        };
    }
}
