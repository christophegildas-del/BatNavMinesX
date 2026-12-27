package com.example.batnavminesx.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.media.ToneGenerator;

import com.example.batnavminesx.R;

public class SoundManager {

    private SoundPool soundPool;
    private int soundBoumId = 0;
    private int soundPloufId = 0;
    private int soundGlouglouId = 0;
    private int soundFinId = 0;

    private boolean loadedBoum = false;
    private boolean loadedPlouf = false;
    private boolean loadedGlouglou = false;
    private boolean loadedFin = false;

    private boolean muted = false;

    public SoundManager(Context context) {
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build();

        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (status == 0) {
                if (sampleId == soundBoumId) loadedBoum = true;
                if (sampleId == soundPloufId) loadedPlouf = true;
                if (sampleId == soundGlouglouId) loadedGlouglou = true;
                if (sampleId == soundFinId) loadedFin = true;
            }
        });

        try {
            soundBoumId = soundPool.load(context, R.raw.boom, 1);
            soundPloufId = soundPool.load(context, R.raw.plouf, 1);
            soundGlouglouId = soundPool.load(context, R.raw.glouglou, 1);
            soundFinId = soundPool.load(context, R.raw.fin, 1);
        } catch (Exception ignored) {
        }
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public void playBuzzer() {
        if (!muted) {
            try {
                ToneGenerator toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 90);
                toneGen.startTone(ToneGenerator.TONE_SUP_ERROR, 350);
            } catch (Exception ignored) {
            }
        }
    }

    public void playBeepBeepBeep() {
        if (!muted) {
            new Thread(() -> {
                try {
                    ToneGenerator toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 90);
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 80);
                    Thread.sleep(120);
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 80);
                    Thread.sleep(120);
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 80);
                } catch (Exception ignored) {
                }
            }).start();
        }
    }

    public void playBoum() {
        if (!muted && soundPool != null && soundBoumId != 0 && loadedBoum) {
            soundPool.play(soundBoumId, 1.0f, 1.0f, 1, 0, 1.0f);
        }
    }

    public void playPlouf() {
        if (!muted && soundPool != null && soundPloufId != 0 && loadedPlouf) {
            soundPool.play(soundPloufId, 1.0f, 1.0f, 1, 0, 1.0f);
        }
    }

    public void playGlouglou() {
        if (!muted && soundPool != null && soundGlouglouId != 0 && loadedGlouglou) {
            soundPool.play(soundGlouglouId, 1.0f, 1.0f, 1, 0, 1.0f);
        }
    }

    public void playFin() {
        if (!muted && soundPool != null && soundFinId != 0 && loadedFin) {
            soundPool.play(soundFinId, 1.0f, 1.0f, 1, 0, 1.0f);
        }
    }

    public void release() {
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}