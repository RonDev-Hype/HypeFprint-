package com.hypefprint.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** 10 synthesised sounds plus one imported file. */
final class Sfx {
    static final int CUSTOM = 10;
    static final String[] NAMES = {"Chime", "Blip", "Laser", "Coin", "Bubble", "Power Up", "Crystal", "Click", "Warp", "Bell"};
    private static SoundPool pool;
    private static int okId, failId, loaded = -2;
    private static long stamp;

    private Sfx() {}

    static File custom(Context c) { return new File(c.getFilesDir(), "custom_sfx"); }

    /** Loads the chosen sound ahead of time so playback is instant. */
    static synchronized void load(Context c) {
        int i = Prefs.sp(c).getInt(Prefs.K_SFX, 0);
        long m = i == CUSTOM ? custom(c).lastModified() : 0;
        if (pool != null && i == loaded && m == stamp) return;
        try {
            if (pool != null) pool.release();
            pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build()).build();
            loaded = i;
            stamp = m;
            okId = 0;
            if (i == CUSTOM && custom(c).exists()) okId = pool.load(custom(c).getPath(), 1);
            else if (i >= 0) okId = pool.load(wav(c, Math.min(i, 9)).getPath(), 1);
            failId = pool.load(wav(c, 10).getPath(), 1);
        } catch (Throwable ignored) { }
    }

    static void play(Context c, boolean ok) {
        if (Prefs.sp(c).getInt(Prefs.K_SFX, 0) < 0) return;
        load(c);
        if (pool != null) pool.play(ok ? okId : failId, 1f, 1f, 1, 0, 1f);
    }

    /** Plays the selected sound once it has finished loading. */
    static void preview(final Context c) {
        load(c);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() { play(c, true); }
        }, 200);
    }

    private static File wav(Context c, int i) throws Exception {
        File f = new File(c.getCacheDir(), "sfx" + i + ".wav");
        if (f.exists()) return f;
        // {start Hz, end Hz, milliseconds, note steps}
        int[][] k = {{880, 880, 350, 3}, {1200, 1200, 90, 1}, {1800, 300, 220, 1}, {990, 1320, 260, 2},
                {300, 900, 160, 1}, {400, 1600, 380, 6}, {2100, 2800, 400, 3}, {600, 200, 45, 1},
                {150, 1400, 420, 1}, {660, 660, 600, 1}, {220, 130, 280, 2}};
        int rate = 22050, n = rate * k[i][2] / 1000;
        ByteBuffer b = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(n * 2);
        double ph = 0;
        for (int s = 0; s < n; s++) {
            double x = s / (double) n;
            int steps = k[i][3];
            double q = steps > 1 ? Math.floor(x * steps) / (steps - 1) : x;
            double hz = k[i][0] + (k[i][1] - k[i][0]) * q;
            if (i == 0) hz = k[i][0] * Math.pow(1.26, Math.floor(x * 3));
            ph += 2 * Math.PI * hz / rate;
            double v = Math.sin(ph) + (i == 9 || i == 6 ? 0.4 * Math.sin(ph * 2.76) : 0);
            double env = Math.min(1, s / 200.0) * Math.pow(1 - x, 1.5);
            b.putShort((short) (v * env * 11000));
        }
        FileOutputStream o = new FileOutputStream(f);
        o.write(b.array());
        o.close();
        return f;
    }
}
