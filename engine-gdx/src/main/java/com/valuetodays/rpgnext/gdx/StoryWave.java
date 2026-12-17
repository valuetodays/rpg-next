package com.valuetodays.rpgnext.gdx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;

/** Original short motifs and sound synthesis. Pure deterministic PCM, no external samples. */
final class StoryWave {
    static final int RATE = 22050;
    private static final double TAU = 2 * Math.PI;
    private StoryWave() {}

    static byte[] music(Track track) {
        int[] melody = switch (track) {
            case TITLE -> new int[]{62, 64, 67, 69, 67, 64, 62, -1, 64, 67, 71, 69, 67, 64, 62, -1};
            case VILLAGE -> new int[]{60, 64, 67, 64, 62, 64, 67, -1, 69, 67, 64, 62, 64, 62, 60, -1};
            case TRAIL -> new int[]{67, 69, 72, 69, 67, 64, 62, -1, 64, 67, 69, 76, 72, 69, 67, -1};
            case TEMPLE -> new int[]{50, -1, 57, 55, 52, -1, 50, -1, 55, 57, 62, -1, 57, 52, 50, -1};
            case BATTLE -> new int[]{62, 62, 67, 69, 62, 67, 71, 69, 62, 64, 67, 74, 71, 69, 67, 64};
            case ENDING -> new int[]{64, 67, 69, 72, 69, 67, 64, -1, 62, 64, 67, 69, 67, 64, 60, -1};
        };
        double beat = switch (track) {
            case BATTLE -> .36;
            case TEMPLE -> .76;
            default -> .60;
        };
        int beatSamples = (int) Math.round(beat * RATE);
        int samples = beatSamples * melody.length;
        double[] signal = new double[samples];
        int root = switch (track) {
            case TITLE, BATTLE, TEMPLE -> 38;
            case VILLAGE, ENDING -> 36;
            case TRAIL -> 43;
        };
        for (int i = 0; i < melody.length; i++) {
            if (melody[i] >= 0) {
                note(signal, i * beatSamples, beatSamples, melody[i], .23, track == Track.BATTLE);
            }
            if (i % 2 == 0) {
                note(signal, i * beatSamples, beatSamples * 2, root + (i % 8 == 4 ? 7 : 0), .12, false);
            }
            if (track == Track.BATTLE && i % 2 == 0) {
                pulse(signal, i * beatSamples, .13, 86, .12);
            }
        }
        // Both sides of the loop meet silence, so there is no sample discontinuity.
        int fade = RATE / 50;
        for (int i = 0; i < fade; i++) {
            double gain = (double) i / fade;
            signal[i] *= gain;
            signal[signal.length - 1 - i] *= gain;
        }
        return wav(signal);
    }

    /** Original deterministic rain bed. Crossfade the circular noise boundary. */
    static byte[] rain() {
        int count = RATE * 6;
        int overlap = RATE / 20;
        var random = new java.util.Random(0x5241494EL);
        double[] raw = new double[count + overlap];
        double low = 0;
        for (int i = 0; i < raw.length; i++) {
            double white = random.nextDouble() * 2 - 1;
            low += .08 * (white - low);
            raw[i] = .22 * white + .55 * low;
        }
        double[] signal = new double[count];
        for (int i = 0; i < count; i++) {
            signal[i] = raw[i + overlap];
        }
        for (int i = 0; i < overlap; i++) {
            double mix = (double) i / (overlap - 1);
            signal[count - overlap + i] = raw[count + i] * (1 - mix) + raw[i] * mix;
        }
        return wav(signal);
    }

    static byte[] effect(Cue cue) {
        int count = (int) (RATE * switch (cue) {
            case VICTORY, DEFEAT -> .84;
            case HEAL, SKILL -> .38;
            case THUNDER -> 1.20;
            default -> .20;
        });
        double[] signal = new double[count];
        switch (cue) {
            case SELECT -> note(signal, 0, count, 76, .30, true);
            case CONFIRM -> {
                note(signal, 0, count / 2, 67, .24, true);
                note(signal, count / 2, count / 2, 72, .24, true);
            }
            case TRANSFER -> sweep(signal, 240, 660, .28, false);
            case HIT -> sweep(signal, 340, 85, .38, true);
            case SKILL -> sweep(signal, 180, 1150, .30, true);
            case HEAL -> arpeggio(signal, new int[]{67, 71, 74, 79});
            case ITEM -> arpeggio(signal, new int[]{72, 76});
            case GUARD -> pulse(signal, 0, .18, 120, .32);
            case POISON -> sweep(signal, 190, 135, .26, true);
            case THUNDER -> thunder(signal);
            case VICTORY -> arpeggio(signal, new int[]{62, 67, 69, 74});
            case DEFEAT -> arpeggio(signal, new int[]{64, 62, 57, 50});
        }
        return wav(signal);
    }

    /** Deterministic low-frequency rumble with a short crack and a long natural decay. */
    private static void thunder(double[] signal) {
        double low = 0;
        double phase = 0;
        long state = 0x5448554e444552L;
        for (int i = 0; i < signal.length; i++) {
            double ratio = (double) i / (signal.length - 1);
            state = (state * 1664525 + 1013904223) & 0xffffffffL;
            double white = (double) state / 0xffffffffL * 2 - 1;
            low += .035 * (white - low);
            phase += TAU * (58 - 28 * ratio) / RATE;
            double envelope = Math.pow(Math.sin(Math.PI * ratio), .45) * Math.exp(-1.65 * ratio);
            double crack = white * Math.exp(-ratio * 26) * .24;
            signal[i] = (low * .72 + Math.sin(phase) * .28 + crack) * envelope * .78;
        }
    }

    private static void arpeggio(double[] signal, int[] notes) {
        int part = signal.length / notes.length;
        for (int i = 0; i < notes.length; i++) {
            note(signal, i * part, part, notes[i], .30, false);
        }
    }

    private static void note(double[] signal, int start, int duration, int midi, double volume, boolean bright) {
        double f = 440 * Math.pow(2, (midi - 69) / 12.0);
        for (int i = 0; i < duration && start + i < signal.length; i++) {
            double t = (double) i / RATE;
            double envelope = Math.min(1, i / (RATE * .012))
                * Math.min(1, (duration - 1 - i) / (RATE * .04)) * Math.exp(-t * (bright ? 4 : 2.2));
            double phase = TAU * f * t;
            double tone = Math.sin(phase) + .24 * Math.sin(2 * phase) + (bright ? .16 : .06) * Math.sin(3 * phase);
            signal[start + i] += tone * envelope * volume;
        }
    }

    private static void pulse(double[] signal, int start, double seconds, double hz, double volume) {
        int duration = (int) (seconds * RATE);
        for (int i = 0; i < duration && start + i < signal.length; i++) {
            double t = (double) i / RATE;
            signal[start + i] += Math.sin(TAU * hz * t) * Math.exp(-t * 35)
                * Math.min(1, i / (RATE * .004)) * Math.min(1, (duration - 1 - i) / (RATE * .01)) * volume;
        }
    }

    private static void sweep(double[] signal, double from, double to, double volume, boolean rough) {
        double phase = 0;
        long noise = 1234567L;
        for (int i = 0; i < signal.length; i++) {
            double ratio = (double) i / (signal.length - 1);
            phase += TAU * (from + (to - from) * ratio) / RATE;
            noise = (noise * 1664525 + 1013904223) & 0xffffffffL;
            double grain = rough ? ((double) noise / 0xffffffffL * 2 - 1) * .26 : 0;
            double envelope = Math.sin(Math.PI * ratio) * Math.exp(-2 * ratio);
            signal[i] = (Math.sin(phase) + grain) * envelope * volume;
        }
    }

    private static byte[] wav(double[] signal) {
        int length = signal.length * 2;
        var out = ByteBuffer.allocate(44 + length).order(ByteOrder.LITTLE_ENDIAN);
        out.put(new byte[]{'R','I','F','F'}).putInt(36 + length);
        out.put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16);
        out.putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2);
        out.putShort((short) 2).putShort((short) 16);
        out.put(new byte[]{'d','a','t','a'}).putInt(length);
        for (double value : signal) {
            out.putShort((short) Math.round(Math.max(-1, Math.min(1, value)) * 32767));
        }
        return out.array();
    }
}
