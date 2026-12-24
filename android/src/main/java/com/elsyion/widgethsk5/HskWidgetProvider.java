package com.elsyion.widgethsk5;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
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
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions);
        updateOneWidget(context, manager, appWidgetId);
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
        VocabStore.StyleConfig style = VocabStore.getStyleConfig(context);
        GlassRenderer.Palette pal = GlassRenderer.paletteFor(style.theme);

        // Read portrait widget dimensions from launcher for sharp, undistorted corners
        Bundle opts = manager.getAppWidgetOptions(widgetId);
        int wDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320) : 320;
        int hDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 240) : 240;
        if (wDp < 180) wDp = 320;
        if (hDp < 120) hDp = 240;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_hsk);

        // Dynamic frosted glass card background bitmap synced with app theme/opacity/radius
        Bitmap bg = GlassRenderer.renderCardBg(
            style.theme, style.opacityPct, style.radiusDp, style.wallpaper, wDp, hDp
        );
        views.setImageViewBitmap(R.id.widget_bg, bg);

        // Clock format synced with app settings (24h vs 12h)
        if (style.use24h) {
            views.setCharSequence(R.id.widget_clock, "setFormat12Hour", "HH:mm");
            views.setCharSequence(R.id.widget_clock, "setFormat24Hour", "HH:mm");
        } else {
            views.setCharSequence(R.id.widget_clock, "setFormat12Hour", "h:mm a");
            views.setCharSequence(R.id.widget_clock, "setFormat24Hour", "h:mm a");
        }

        // Content
        views.setTextViewText(R.id.widget_date, VocabStore.formatIndonesianDate());
        views.setTextViewText(R.id.widget_counter, (idx + 1) + " / " + list.size());
        views.setTextViewText(R.id.widget_pos, word.pos);
        views.setTextViewText(R.id.widget_hanzi, word.hanzi);
        views.setTextViewText(R.id.widget_pinyin, word.pinyin);
        views.setTextViewText(R.id.widget_arti, word.arti);

        // Theme colors synced with app
        views.setTextColor(R.id.widget_clock, pal.textMain);
        views.setTextColor(R.id.widget_date, pal.textSoft);
        views.setTextColor(R.id.widget_badge, pal.accent);
        views.setTextColor(R.id.widget_counter, pal.textMuted);
        views.setTextColor(R.id.widget_pos, pal.textSoft);
        views.setTextColor(R.id.widget_hanzi, pal.textMain);
        views.setTextColor(R.id.widget_pinyin, pal.accent);
        views.setTextColor(R.id.widget_arti, pal.textMain);
        views.setTextColor(R.id.widget_hint, pal.textMuted);
        views.setTextColor(R.id.btn_prev, pal.textMain);
        views.setTextColor(R.id.btn_random, pal.textMain);
        views.setTextColor(R.id.btn_next, pal.textMain);
        views.setTextColor(R.id.btn_speak, pal.accent);

        if (pal.isLight) {
            views.setInt(R.id.widget_divider, "setImageResource", R.drawable.bg_divider_light);
            views.setInt(R.id.widget_badge, "setBackgroundResource", R.drawable.bg_badge_hsk_light);
            views.setInt(R.id.widget_pos, "setBackgroundResource", R.drawable.bg_tag_pos_light);
            views.setInt(R.id.btn_prev, "setBackgroundResource", R.drawable.bg_glass_pill_light);
            views.setInt(R.id.btn_random, "setBackgroundResource", R.drawable.bg_glass_pill_light);
            views.setInt(R.id.btn_next, "setBackgroundResource", R.drawable.bg_glass_pill_light);
            views.setInt(R.id.btn_speak, "setBackgroundResource", R.drawable.bg_glass_pill_accent_light);
        } else {
            views.setInt(R.id.widget_divider, "setImageResource", R.drawable.bg_divider);
            views.setInt(R.id.widget_badge, "setBackgroundResource", R.drawable.bg_badge_hsk);
            views.setInt(R.id.widget_pos, "setBackgroundResource", R.drawable.bg_tag_pos);
            views.setInt(R.id.btn_prev, "setBackgroundResource", R.drawable.bg_glass_pill);
            views.setInt(R.id.btn_random, "setBackgroundResource", R.drawable.bg_glass_pill);
            views.setInt(R.id.btn_next, "setBackgroundResource", R.drawable.bg_glass_pill);
            if ("emerald".equals(style.theme)) {
                views.setInt(R.id.btn_speak, "setBackgroundResource", R.drawable.bg_glass_pill_accent_emerald);
            } else if ("sunset".equals(style.theme)) {
                views.setInt(R.id.btn_speak, "setBackgroundResource", R.drawable.bg_glass_pill_accent_sunset);
            } else {
                views.setInt(R.id.btn_speak, "setBackgroundResource", R.drawable.bg_glass_pill_accent);
            }
        }

        // Framed rounded illustration bitmap with subtle glass border
        Bitmap rawArt = VocabStore.loadIconBitmap(context, word.id);
        if (rawArt != null) {
            Bitmap framed = GlassRenderer.renderFramedArt(rawArt, pal.isLight);
            views.setImageViewBitmap(R.id.widget_art, framed != null ? framed : rawArt);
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
