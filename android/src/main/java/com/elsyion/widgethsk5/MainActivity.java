package com.elsyion.widgethsk5;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final int FILE_CHOOSER_REQ = 4201;

    private WebView webView;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        tts = new TextToSpeech(this, this);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF0B1120);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            webView.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets sys = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() |
                    android.view.WindowInsets.Type.displayCutout()
                );
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
                return insets;
            });
        } else {
            webView.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom()
                );
                return insets;
            });
        }
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setTextZoom(100);

        webView.addJavascriptInterface(new TtsBridge(), "AndroidTTS");
        webView.addJavascriptInterface(new WidgetBridge(), "AndroidWidget");

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                }
                fileCallback = callback;
                try {
                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    pick.setType("image/*");
                    startActivityForResult(Intent.createChooser(pick, "Pilih Gambar"), FILE_CHOOSER_REQ);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    Toast.makeText(MainActivity.this, "Tidak bisa membuka galeri.", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });

        loadAppUrl(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        long wordId = intent.getLongExtra("word_id", -1);
        if (wordId > 0 && webView != null) {
            webView.evaluateJavascript("if (window.__selectWordFromAndroid) window.__selectWordFromAndroid(" + wordId + ");", null);
        }
    }

    private void loadAppUrl(Intent intent) {
        long wordId = intent != null ? intent.getLongExtra("word_id", -1) : -1;
        if (wordId > 0) {
            VocabStore.setCurrentId(this, wordId);
            webView.loadUrl("file:///android_asset/index.html?word=" + wordId);
        } else {
            VocabStore.Word w = VocabStore.getCurrentWord(this);
            webView.loadUrl("file:///android_asset/index.html?word=" + w.id);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQ && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int res = tts.setLanguage(Locale.SIMPLIFIED_CHINESE);
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                res = tts.setLanguage(Locale.CHINESE);
            }
            ttsReady = (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED);
            tts.setSpeechRate(0.86f);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript(
                "(function(){var m=document.querySelector('.modal-backdrop.open');if(m){m.classList.remove('open');return true;}return false;})()",
                value -> {
                    if (!"true".equals(value)) {
                        MainActivity.super.onBackPressed();
                    }
                }
            );
        } else {
            super.onBackPressed();
        }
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
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    public final class TtsBridge {
        @JavascriptInterface
        public void speak(final String text) {
            runOnUiThread(() -> {
                if (text == null || text.trim().isEmpty()) return;
                if (!ttsReady || tts == null) {
                    Toast.makeText(MainActivity.this, "Data suara Mandarin (zh-CN) belum aktif di Pengaturan TTS HP.", Toast.LENGTH_LONG).show();
                    return;
                }
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hsk5_app_" + System.currentTimeMillis());
            });
        }
    }

    public final class WidgetBridge {
        @JavascriptInterface
        public void syncState(long currentId, String rotateMode, String customWordsJson, String settingsJson) {
            VocabStore.syncFromWeb(MainActivity.this, currentId, rotateMode, customWordsJson, settingsJson);
            HskWidgetProvider.updateAllWidgets(MainActivity.this);
        }

        @JavascriptInterface
        public void syncState(long currentId, String rotateMode, String customWordsJson) {
            VocabStore.syncFromWeb(MainActivity.this, currentId, rotateMode, customWordsJson, null);
            HskWidgetProvider.updateAllWidgets(MainActivity.this);
        }

        @JavascriptInterface
        public void pinWidget() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    AppWidgetManager mgr = AppWidgetManager.getInstance(MainActivity.this);
                    ComponentName provider = new ComponentName(MainActivity.this, HskWidgetProvider.class);
                    if (mgr.isRequestPinAppWidgetSupported()) {
                        mgr.requestPinAppWidget(provider, null, null);
                        return;
                    }
                }
                Toast.makeText(
                    MainActivity.this,
                    "Tekan lama layar utama → Widget → pilih \"Glass HSK 5\"",
                    Toast.LENGTH_LONG
                ).show();
            });
        }
    }
}
