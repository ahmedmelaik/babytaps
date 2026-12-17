package com.babytaps.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;

/** Soft sound effects, synthesised at start-up so the app ships with no audio files. */
public final class Sfx {
    public static final int CHIME = 0, TWINKLE = 1, BLOOP = 2, POP = 3, BOING = 4, SAND = 5, XYLO = 6, PIANO = 7,
            DRUM = 8, HORN = 9, WHOOSH = 10, CRACKLE = 11, DRIP = 12, SHAKER = 13;
    private static final int COUNT = 14;
    private static final int SR = 22050;
    private static final float[] PENTA = {1f, 1.125f, 1.25f, 1.5f, 1.6667f, 2f};

    private static SoundPool pool;
    private static final int[] ids = new int[COUNT];
    private static final long[] last = new long[COUNT];
    public static boolean enabled = true;
    /** Real animal sounds and spoken Arabic names/colours (res/raw), when present. */
    public static boolean talk = true;
    private static final String[] ANIMALS = {"cat", "dog", "bear", "chick", "frog", "sheep"};
    private static final String[] COLOR_NAMES = {"red", "yellow", "pink", "blue", "green", "purple", "orange"};
    private static final int[] animalIds = new int[6];
    /** Spoken names per language: [L.AR or L.EN][index]. */
    private static final int[][] animalNameIds = new int[2][6], colorIds = new int[2][7];
    private static final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private static long lastSpeech;

    private Sfx() { }

    public static void init(Context ctx) {
        if (pool != null) return;
        pool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        File dir = ctx.getCacheDir();
        ids[CHIME] = load(dir, "chime", chime());
        ids[TWINKLE] = load(dir, "twinkle", twinkle());
        ids[BLOOP] = load(dir, "bloop", bloop());
        ids[POP] = load(dir, "pop", pop());
        ids[BOING] = load(dir, "boing", boing());
        ids[SAND] = load(dir, "sand", sand());
        ids[XYLO] = load(dir, "xylo", xylo());
        ids[PIANO] = load(dir, "piano", piano());
        ids[DRUM] = load(dir, "drum", drum());
        ids[HORN] = load(dir, "horn", horn());
        ids[WHOOSH] = load(dir, "whoosh", whoosh());
        ids[CRACKLE] = load(dir, "crackle", crackle());
        ids[DRIP] = load(dir, "drip", drip());
        ids[SHAKER] = load(dir, "shaker", shaker());
        for (int i = 0; i < ANIMALS.length; i++) {
            animalIds[i] = loadRaw(ctx, "animal_" + ANIMALS[i]);
            animalNameIds[L.AR][i] = loadRaw(ctx, "name_" + ANIMALS[i]);
            animalNameIds[L.EN][i] = loadRaw(ctx, "en_name_" + ANIMALS[i]);
        }
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            colorIds[L.AR][i] = loadRaw(ctx, "color_" + COLOR_NAMES[i]);
            colorIds[L.EN][i] = loadRaw(ctx, "en_color_" + COLOR_NAMES[i]);
        }
    }

    private static int loadRaw(Context ctx, String name) {
        int res = ctx.getResources().getIdentifier(name, "raw", ctx.getPackageName());
        return res == 0 ? 0 : pool.load(ctx, res, 1);
    }

    /** Animal sound, then its Arabic name a moment later. Returns false if the clips are missing. */
    public static boolean playAnimal(int i) {
        if (!enabled || pool == null || i < 0 || i >= 6 || animalIds[i] == 0) return false;
        pool.play(animalIds[i], 1f, 1f, 2, 0, 1f);
        if (talk && animalNameIds[L.lang][i] != 0) {
            final int id = animalNameIds[L.lang][i];
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (enabled) pool.play(id, 1f, 1f, 2, 0, 1f);
                }
            }, 1300);
        }
        return true;
    }

    /** Says a colour name in the app language (red, yellow, pink, blue, green, purple, orange), not too often. */
    public static void sayColor(int i) {
        if (!enabled || !talk || pool == null || i < 0 || i >= 7 || colorIds[L.lang][i] == 0) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastSpeech < 1500) return;
        lastSpeech = now;
        pool.play(colorIds[L.lang][i], 1f, 1f, 2, 0, 1f);
    }

    /** Pick a random note from a pentatonic scale, so random taps always sound nice together. */
    public static float note(Random r, float base) {
        return base * PENTA[r.nextInt(PENTA.length)];
    }

    public static void play(int sound, float rate, float vol, int minGapMs) {
        if (!enabled || pool == null || ids[sound] == 0) return;
        long now = SystemClock.uptimeMillis();
        if (now - last[sound] < minGapMs) return;
        last[sound] = now;
        float r = rate < 0.5f ? 0.5f : (rate > 2f ? 2f : rate);
        pool.play(ids[sound], vol, vol, 1, 0, r);
    }

    private static int load(File dir, String name, float[] pcm) {
        File f = new File(dir, "sfx_" + name + "_v1.wav");
        try {
            writeWav(f, pcm);
            return pool.load(f.getAbsolutePath(), 1);
        } catch (IOException e) {
            return 0;
        }
    }

    private static float[] buf(float seconds) {
        return new float[(int) (SR * seconds)];
    }

    private static float attack(float t, float a) {
        return t < a ? t / a : 1f;
    }

    private static float[] chime() {
        float[] s = buf(1.3f);
        float f = 660f;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            double w = 2 * Math.PI * f * t;
            float v = (float) (Math.sin(w) + 0.35 * Math.sin(2 * w) * Math.exp(-t * 2) + 0.12 * Math.sin(3.01 * w) * Math.exp(-t * 4));
            s[n] = 0.32f * v * attack(t, 0.004f) * (float) Math.exp(-t * 3.2);
        }
        return s;
    }

    private static float[] twinkle() {
        float[] s = buf(0.35f);
        float f = 1320f;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            double w = 2 * Math.PI * f * t;
            s[n] = 0.25f * (float) (Math.sin(w) + 0.3 * Math.sin(2.76 * w)) * attack(t, 0.003f) * (float) Math.exp(-t * 12);
        }
        return s;
    }

    private static float[] bloop() {
        float dur = 0.22f;
        float[] s = buf(dur);
        double ph = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 260f + 520f * (float) Math.pow(t / dur, 0.7);
            ph += 2 * Math.PI * f / SR;
            float env = (float) Math.pow(Math.sin(Math.PI * t / dur), 1.5);
            s[n] = 0.5f * (float) Math.sin(ph) * env;
        }
        return s;
    }

    private static float[] pop() {
        float[] s = buf(0.1f);
        Random r = new Random(7);
        double ph = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 1000f * (float) Math.exp(-t * 25) + 180f;
            ph += 2 * Math.PI * f / SR;
            float noise = (r.nextFloat() * 2 - 1) * 0.15f * (float) Math.exp(-t * 80);
            s[n] = (0.6f * (float) Math.sin(ph) + noise) * attack(t, 0.001f) * (float) Math.exp(-t * 40);
        }
        return s;
    }

    private static float[] boing() {
        float[] s = buf(0.5f);
        double ph = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 200f + 110f * (float) (Math.exp(-t * 5) * Math.sin(2 * Math.PI * 9 * t));
            ph += 2 * Math.PI * f / SR;
            s[n] = 0.5f * (float) Math.sin(ph) * attack(t, 0.003f) * (float) Math.exp(-t * 5);
        }
        return s;
    }

    private static float[] xylo() {
        float[] s = buf(1.1f);
        float f = 523.25f;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            double w = 2 * Math.PI * f * t;
            float v = (float) (Math.sin(w) * Math.exp(-t * 5) + 0.3 * Math.sin(4 * w) * Math.exp(-t * 18) + 0.12 * Math.sin(9.9 * w) * Math.exp(-t * 45));
            s[n] = 0.45f * v * attack(t, 0.002f);
        }
        return s;
    }

    private static float[] piano() {
        float[] s = buf(1.6f);
        float f = 261.63f; // middle C; SoundPool rate 1..2 covers one octave up
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            double w = 2 * Math.PI * f * t;
            double v = Math.sin(w) + 0.55 * Math.sin(2 * w) * Math.exp(-t * 1.5) + 0.3 * Math.sin(3 * w) * Math.exp(-t * 3)
                    + 0.15 * Math.sin(4 * w) * Math.exp(-t * 5) + 0.08 * Math.sin(5.02 * w) * Math.exp(-t * 8);
            s[n] = 0.3f * (float) v * attack(t, 0.004f) * (float) (0.6 * Math.exp(-t * 4) + 0.4 * Math.exp(-t * 1.2));
        }
        return s;
    }

    /** A soft, round tom drum: a falling sine with a little skin noise. */
    private static float[] drum() {
        float[] s = buf(0.6f);
        Random r = new Random(11);
        double ph = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 110f + 90f * (float) Math.exp(-t * 18);
            ph += 2 * Math.PI * f / SR;
            float noise = (r.nextFloat() * 2 - 1) * 0.12f * (float) Math.exp(-t * 60);
            s[n] = (0.75f * (float) Math.sin(ph) + noise) * attack(t, 0.002f) * (float) Math.exp(-t * 6);
        }
        return s;
    }

    /** A friendly two-tone "beep beep" toy-car horn. */
    private static float[] horn() {
        float[] s = buf(0.5f);
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            boolean first = t < 0.2f;
            float lt = first ? t : t - 0.26f;
            if (!first && lt < 0) continue;
            float dur = 0.2f;
            if (lt > dur) continue;
            float f = first ? 440f : 554f;
            double w = 2 * Math.PI * f * lt;
            float env = (float) Math.sin(Math.PI * lt / dur);
            s[n] = 0.28f * (float) (Math.sin(w) + 0.4 * Math.sin(2 * w) + 0.15 * Math.sin(3 * w)) * env;
        }
        return s;
    }

    /** A rising soft whistle, like a tiny rocket going up. */
    private static float[] whoosh() {
        float dur = 0.7f;
        float[] s = buf(dur);
        Random r = new Random(5);
        double ph = 0;
        float y = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 500f + 900f * (t / dur);
            ph += 2 * Math.PI * f / SR;
            float x = r.nextFloat() * 2 - 1;
            y += 0.2f * (x - y);
            float env = (float) Math.sin(Math.PI * t / dur);
            s[n] = (0.18f * (float) Math.sin(ph) + 0.25f * y) * env;
        }
        return s;
    }

    /** A gentle sparkly crackle (no loud bang) for fireworks. */
    private static float[] crackle() {
        float[] s = buf(0.9f);
        Random r = new Random(9);
        for (int k = 0; k < 40; k++) {
            int start = (int) (r.nextFloat() * 0.7f * SR);
            float f = 1500f + r.nextFloat() * 2500f;
            float amp = 0.1f + r.nextFloat() * 0.12f;
            for (int n = 0; n < SR * 0.05f && start + n < s.length; n++) {
                float t = n / (float) SR;
                s[start + n] += amp * (float) Math.sin(2 * Math.PI * f * t) * (float) Math.exp(-t * 90);
            }
        }
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            s[n] += 0.25f * (float) Math.sin(2 * Math.PI * 90 * t) * attack(t, 0.003f) * (float) Math.exp(-t * 14);
        }
        return s;
    }

    /** A water drop "plip". */
    private static float[] drip() {
        float dur = 0.16f;
        float[] s = buf(dur);
        double ph = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float f = 900f + 1400f * (t / dur);
            ph += 2 * Math.PI * f / SR;
            s[n] = 0.35f * (float) Math.sin(ph) * attack(t, 0.002f) * (float) Math.exp(-t * 28);
        }
        return s;
    }

    /** A short soft shaker / rattle. */
    private static float[] shaker() {
        float dur = 0.18f;
        float[] s = buf(dur);
        Random r = new Random(13);
        float prev = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float x = r.nextFloat() * 2 - 1;
            float hp = x - prev; // bright noise
            prev = x;
            s[n] = 0.22f * hp * attack(t, 0.01f) * (float) Math.exp(-t * 22);
        }
        return s;
    }

    private static float[] sand() {
        float dur = 0.22f;
        float[] s = buf(dur);
        Random r = new Random(3);
        float y = 0;
        for (int n = 0; n < s.length; n++) {
            float t = n / (float) SR;
            float x = r.nextFloat() * 2 - 1;
            y += 0.45f * (x - y);
            s[n] = 0.4f * y * (float) Math.sin(Math.PI * t / dur);
        }
        return s;
    }

    private static void writeWav(File f, float[] pcm) throws IOException {
        int dataLen = pcm.length * 2;
        byte[] b = new byte[44 + dataLen];
        putStr(b, 0, "RIFF");
        putInt(b, 4, 36 + dataLen);
        putStr(b, 8, "WAVE");
        putStr(b, 12, "fmt ");
        putInt(b, 16, 16);
        putShort(b, 20, 1);
        putShort(b, 22, 1);
        putInt(b, 24, SR);
        putInt(b, 28, SR * 2);
        putShort(b, 32, 2);
        putShort(b, 34, 16);
        putStr(b, 36, "data");
        putInt(b, 40, dataLen);
        for (int i = 0; i < pcm.length; i++) {
            float v = pcm[i];
            if (v > 1f) v = 1f;
            if (v < -1f) v = -1f;
            putShort(b, 44 + i * 2, (int) (v * 32000));
        }
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(b);
        } finally {
            out.close();
        }
    }

    private static void putStr(byte[] b, int o, String s) {
        for (int i = 0; i < 4; i++) b[o + i] = (byte) s.charAt(i);
    }

    private static void putInt(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
        b[o + 2] = (byte) (v >> 16);
        b[o + 3] = (byte) (v >> 24);
    }

    private static void putShort(byte[] b, int o, int v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
    }
}
