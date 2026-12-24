package com.elsyion.widgethsk5;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.Locale;

public class SpeakActivity extends Activity implements TextToSpeech.OnInitListener {
    public static final String EXTRA_TEXT = "tts_text";
    private TextToSpeech tts;
    private String textToSpeak = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean finished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        );

        textToSpeak = getIntent() != null ? getIntent().getStringExtra(EXTRA_TEXT) : "";
        if (textToSpeak == null || textToSpeak.trim().isEmpty()) {
            safeFinish();
            return;
        }

        // Safety timeout so invisible activity never lingers
        handler.postDelayed(this::safeFinish, 7000);
        tts = new TextToSpeech(this, this);
    }

    @Override
    public void onInit(int status) {
        if (finished) return;
        if (status != TextToSpeech.SUCCESS || tts == null) {
            Toast.makeText(this, "Layanan suara (TTS) belum tersedia di HP ini.", Toast.LENGTH_SHORT).show();
            safeFinish();
            return;
        }

        int res = tts.setLanguage(Locale.SIMPLIFIED_CHINESE);
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            res = tts.setLanguage(Locale.CHINESE);
        }
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(this, "Data suara Mandarin (zh-CN) belum diunduh di Pengaturan TTS.", Toast.LENGTH_LONG).show();
            safeFinish();
            return;
        }

        tts.setSpeechRate(0.86f);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {}

            @Override
            public void onDone(String utteranceId) {
                handler.post(() -> safeFinish());
            }

            @Override
            public void onError(String utteranceId) {
                handler.post(() -> safeFinish());
            }
        });

        tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "hsk5_speak");
    }

    private void safeFinish() {
        if (finished) return;
        finished = true;
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {}
            tts = null;
        }
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {}
            tts = null;
        }
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
