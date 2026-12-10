package com.nightmarestorm.client.voice;

/**
 * IMA ADPCM, 4 bits a sample. Every block carries its own starting sample and step index, so a lost or
 * reordered packet costs only its own 40 ms and never corrupts the blocks after it.
 * Layout: [sample lo][sample hi][step index][N-1 samples packed two to a byte, low nibble first].
 */
public final class AdpcmCodec {
    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143,
            157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552,
            1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487,
            12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};

    public static int encodedSize(int samples) { return 3 + samples / 2; }

    public static byte[] encode(short[] pcm) {
        byte[] out = new byte[encodedSize(pcm.length)];
        int pred = pcm[0], index = initialIndex(pcm);
        out[0] = (byte) pred; out[1] = (byte) (pred >> 8); out[2] = (byte) index;
        for (int i = 1; i < pcm.length; i++) {
            int step = STEP[index], diff = pcm[i] - pred, code = 0;
            if (diff < 0) { code = 8; diff = -diff; }
            int delta = step >> 3;
            if (diff >= step) { code |= 4; diff -= step; delta += step; }
            step >>= 1;
            if (diff >= step) { code |= 2; diff -= step; delta += step; }
            step >>= 1;
            if (diff >= step) { code |= 1; delta += step; }
            pred = clamp((code & 8) != 0 ? pred - delta : pred + delta);
            index = Math.max(0, Math.min(88, index + INDEX[code]));
            int at = 3 + (i - 1) / 2;
            out[at] |= (byte) (((i - 1) & 1) == 0 ? code : code << 4);
        }
        return out;
    }

    /** Decodes into {@code samples} samples; a malformed (short) block decodes as silence past its end. */
    public static short[] decode(byte[] in, int samples) {
        short[] pcm = new short[samples];
        if (in.length < 3) return pcm;
        int pred = (short) ((in[0] & 0xff) | (in[1] << 8)), index = Math.max(0, Math.min(88, in[2] & 0xff));
        pcm[0] = (short) pred;
        for (int i = 1; i < samples; i++) {
            int at = 3 + (i - 1) / 2;
            if (at >= in.length) break;
            int code = ((i - 1) & 1) == 0 ? in[at] & 0x0f : (in[at] >> 4) & 0x0f;
            int step = STEP[index], delta = step >> 3;
            if ((code & 4) != 0) delta += step;
            if ((code & 2) != 0) delta += step >> 1;
            if ((code & 1) != 0) delta += step >> 2;
            pred = clamp((code & 8) != 0 ? pred - delta : pred + delta);
            index = Math.max(0, Math.min(88, index + INDEX[code]));
            pcm[i] = (short) pred;
        }
        return pcm;
    }

    /** Starts the step size near the block's first jump so loud onsets don't smear. */
    private static int initialIndex(short[] pcm) {
        int jump = pcm.length > 1 ? Math.abs(pcm[1] - pcm[0]) : 0, i = 0;
        while (i < 88 && STEP[i] < jump) i++;
        return i;
    }

    private static int clamp(int v) { return Math.max(-32768, Math.min(32767, v)); }

    private AdpcmCodec() {}
}
