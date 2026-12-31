package dev.local.jarvis;

/** Normalize mono microphone buffers for the 16 kHz recognizer. */
final class Pcm {
    private int sum, remainder;
    private final int group;
    Pcm(int rate) {
        if (rate != 16000 && rate != 48000) throw new IllegalArgumentException("Unsupported microphone rate");
        group = rate / 16000;
    }
    int convert(short[] in, int len, short[] out) {
        if (group == 1) {
            System.arraycopy(in,0,out,0,len);
            return len;
        }
        int written = 0;
        for (int i=0; i<len; i++) {
            sum += in[i];
            if (++remainder == group) {
                out[written++] = (short)(sum/group);
                sum = remainder = 0;
            }
        }
        return written;
    }
    static float level(short[] frame, int len) {
        long energy = 0;
        for (int i=0; i<len; i++) energy += frame[i] * frame[i];
        return (float)Math.min(1, Math.sqrt(energy / (double)Math.max(1,len)) / 1800);
    }
}
