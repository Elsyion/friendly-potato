package com.elsyion.widgethsk5;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.widget.RemoteViews;

import java.util.List;

public class HskWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_PREV = "com.elsyion.widgethsk5.ACTION_PREV";
    public static final String ACTION_NEXT = "com.elsyion.widgethsk5.ACTION_NEXT";
    public static final String ACTION_RANDOM = "com.elsyion.widgethsk5.ACTION_RANDOM";
    public static final String ACTION_REFRESH = "com.elsyion.widgethsk5.ACTION_REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            updateOneWidget(context, manager, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent != null ? intent.getAction() : null;
        if (action == null) return;

        if (ACTION_PREV.equals(action)) {
            VocabStore.step(context, -1);
            updateAllWidgets(context);
        } else if (ACTION_NEXT.equals(action)) {
            VocabStore.step(context, 1);
            updateAllWidgets(context);
        } else if (ACTION_RANDOM.equals(action)) {
            VocabStore.pickRandom(context);
            updateAllWidgets(context);
        } else if (ACTION_REFRESH.equals(action)) {
            updateAllWidgets(context);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, HskWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(cn);
        if (ids == null || ids.length == 0) return;
        for (int id : ids) {
            updateOneWidget(context, manager, id);
        }
    }

    private static PendingIntent broadcastIntent(Context context, String action, int requestCode) {
        Intent i = new Intent(context, HskWidgetProvider.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static void updateOneWidget(Context context, AppWidgetManager manager, int widgetId) {
        List<VocabStore.Word> list = VocabStore.loadAll(context);
        int idx = VocabStore.getCurrentIndex(context, list);
        VocabStore.Word word = list.get(idx);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_hsk);
        views.setTextViewText(R.id.widget_date, VocabStore.formatIndonesianDate());
        views.setTextViewText(R.id.widget_counter, (idx + 1) + " / " + list.size());
        views.setTextViewText(R.id.widget_pos, word.pos);
        views.setTextViewText(R.id.widget_hanzi, word.hanzi);
        views.setTextViewText(R.id.widget_pinyin, word.pinyin);
        views.setTextViewText(R.id.widget_arti, word.arti);

        Bitmap art = VocabStore.loadIconBitmap(context, word.id);
        if (art != null) {
            views.setImageViewBitmap(R.id.widget_art, art);
        } else {
            views.setImageViewResource(R.id.widget_art, R.mipmap.ic_launcher);
        }

        // Action buttons
        views.setOnClickPendingIntent(R.id.btn_prev, broadcastIntent(context, ACTION_PREV, 101));
        views.setOnClickPendingIntent(R.id.btn_random, broadcastIntent(context, ACTION_RANDOM, 102));
        views.setOnClickPendingIntent(R.id.btn_next, broadcastIntent(context, ACTION_NEXT, 103));

        // Speak button launches invisible no-recents SpeakActivity (safe on Android 8-15)
        Intent speakIntent = new Intent(context, SpeakActivity.class);
        speakIntent.putExtra(SpeakActivity.EXTRA_TEXT, word.hanzi);
        speakIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent speakPi = PendingIntent.getActivity(
            context,
            104,
            speakIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.btn_speak, speakPi);

        // Tapping header or vocab card opens full app on current word
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra("word_id", word.id);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
            context,
            105,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.header_area, openPi);
        views.setOnClickPendingIntent(R.id.vocab_area, openPi);

        manager.updateAppWidget(widgetId, views);
    }
}
