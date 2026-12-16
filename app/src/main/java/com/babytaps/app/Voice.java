package com.babytaps.app;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.SystemClock;

import java.io.File;

/** A short clip recorded by a parent (the baby's name, "bravo"...) that plays now and then during play. */
public final class Voice {
    private static File file;
    private static MediaRecorder recorder;
    private static MediaPlayer player;
    private static long lastPlay;
    private static int touches;
    public static boolean enabled = true;

    private Voice() { }

    public static void init(Context ctx) {
        file = new File(ctx.getFilesDir(), "parent_voice.m4a");
    }

    public static boolean exists() {
        return file != null && file.exists() && file.length() > 0;
    }

    public static boolean isRecording() {
        return recorder != null;
    }

    public static boolean startRecording() {
        stopPlaying();
        try {
            MediaRecorder r = new MediaRecorder();
            r.setAudioSource(MediaRecorder.AudioSource.MIC);
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            r.setAudioSamplingRate(44100);
            r.setAudioEncodingBitRate(96000);
            r.setOutputFile(file.getAbsolutePath());
            r.prepare();
            r.start();
            recorder = r;
            return true;
        } catch (Exception e) {
            recorder = null;
            return false;
        }
    }

    public static void stopRecording() {
        if (recorder == null) return;
        try {
            recorder.stop();
        } catch (Exception e) {
            file.delete(); // too short or failed
        }
        recorder.release();
        recorder = null;
    }

    public static void delete() {
        stopPlaying();
        if (file != null) file.delete();
    }

    /** Plays the clip right away (if there is one and nothing else is playing it). */
    public static void play() {
        if (!enabled || !exists() || recorder != null) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastPlay < 2500) return;
        lastPlay = now;
        stopPlaying();
        try {
            MediaPlayer p = new MediaPlayer();
            p.setDataSource(file.getAbsolutePath());
            p.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    mp.release();
                    if (player == mp) player = null;
                }
            });
            p.prepare();
            p.start();
            player = p;
        } catch (Exception ignored) {
        }
    }

    /** Called on every new touch: the clip plays every so often, not on every tap. */
    public static void onTouch() {
        touches++;
        if (touches >= 14 && SystemClock.uptimeMillis() - lastPlay > 12000) {
            touches = 0;
            play();
        }
    }

    private static void stopPlaying() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }
}
