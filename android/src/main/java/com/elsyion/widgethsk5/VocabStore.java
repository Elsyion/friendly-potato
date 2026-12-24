package com.elsyion.widgethsk5;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class VocabStore {
    private static final String PREFS = "hsk5_widget_prefs";
    private static final String KEY_CURRENT_ID = "current_id";
    private static final String KEY_CUSTOM_WORDS = "custom_words_json";
    private static final String KEY_ROTATE_MODE = "rotate_mode";
    private static final String KEY_LAST_DAY = "last_day_key";

    private VocabStore() {}

    public static final class Word {
        public final long id;
        public final String hanzi;
        public final String pinyin;
        public final String pos;
        public final String arti;
        public final boolean custom;

        public Word(long id, String hanzi, String pinyin, String pos, String arti, boolean custom) {
            this.id = id;
            this.hanzi = hanzi;
            this.pinyin = pinyin;
            this.pos = pos;
            this.arti = arti;
            this.custom = custom;
        }
    }

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Word> loadAll(Context ctx) {
        List<Word> out = new ArrayList<>();
        try {
            InputStream is = ctx.getAssets().open("vocab.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            is.close();
            JSONArray arr = new JSONArray(new String(bos.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Word(
                    o.optLong("id", i + 1),
                    o.optString("hanzi", "风景"),
                    o.optString("pinyin", ""),
                    o.optString("pos", "Kata"),
                    o.optString("arti", ""),
                    false
                ));
            }
        } catch (Exception ignored) {}

        String customRaw = prefs(ctx).getString(KEY_CUSTOM_WORDS, "");
        if (customRaw != null && !customRaw.isEmpty()) {
            try {
                JSONArray carr = new JSONArray(customRaw);
                for (int i = 0; i < carr.length(); i++) {
                    JSONObject o = carr.getJSONObject(i);
                    String hanzi = o.optString("hanzi", "").trim();
                    if (hanzi.isEmpty()) continue;
                    out.add(new Word(
                        o.optLong("id", 10000L + i),
                        hanzi,
                        o.optString("pinyin", ""),
                        o.optString("pos", "Kata"),
                        o.optString("arti", ""),
                        true
                    ));
                }
            } catch (Exception ignored) {}
        }

        if (out.isEmpty()) {
            out.add(new Word(1, "风景", "fēngjǐng", "Kata Benda", "Pemandangan", false));
        }
        return out;
    }

    public static int findIndexById(List<Word> list, long id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) return i;
        }
        return 0;
    }

    public static int getCurrentIndex(Context ctx, List<Word> list) {
        SharedPreferences p = prefs(ctx);
        String mode = p.getString(KEY_ROTATE_MODE, "manual");
        if ("daily".equals(mode)) {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            int daySeed = Math.abs(today.hashCode()) % list.size();
            String last = p.getString(KEY_LAST_DAY, "");
            if (!today.equals(last)) {
                p.edit()
                    .putString(KEY_LAST_DAY, today)
                    .putLong(KEY_CURRENT_ID, list.get(daySeed).id)
                    .apply();
                return daySeed;
            }
        }
        long id = p.getLong(KEY_CURRENT_ID, list.get(0).id);
        return findIndexById(list, id);
    }

    public static Word getCurrentWord(Context ctx) {
        List<Word> list = loadAll(ctx);
        int idx = getCurrentIndex(ctx, list);
        return list.get(idx);
    }

    public static void setCurrentId(Context ctx, long id) {
        prefs(ctx).edit().putLong(KEY_CURRENT_ID, id).apply();
    }

    public static void step(Context ctx, int delta) {
        List<Word> list = loadAll(ctx);
        int idx = getCurrentIndex(ctx, list);
        int next = (idx + delta) % list.size();
        if (next < 0) next += list.size();
        prefs(ctx).edit()
            .putString(KEY_ROTATE_MODE, "manual")
            .putLong(KEY_CURRENT_ID, list.get(next).id)
            .apply();
    }

    public static void pickRandom(Context ctx) {
        List<Word> list = loadAll(ctx);
        if (list.size() <= 1) return;
        int cur = getCurrentIndex(ctx, list);
        Random r = new Random();
        int pick = cur;
        for (int tries = 0; tries < 6 && pick == cur; tries++) {
            pick = r.nextInt(list.size());
        }
        prefs(ctx).edit()
            .putString(KEY_ROTATE_MODE, "manual")
            .putLong(KEY_CURRENT_ID, list.get(pick).id)
            .apply();
    }

    public static void syncFromWeb(Context ctx, long currentId, String rotateMode, String customWordsJson) {
        SharedPreferences.Editor ed = prefs(ctx).edit();
        if (currentId > 0) ed.putLong(KEY_CURRENT_ID, currentId);
        if (rotateMode != null && !rotateMode.isEmpty()) ed.putString(KEY_ROTATE_MODE, rotateMode);
        if (customWordsJson != null) ed.putString(KEY_CUSTOM_WORDS, customWordsJson);
        ed.apply();
    }

    public static Bitmap loadIconBitmap(Context ctx, long wordId) {
        try {
            InputStream is = ctx.getAssets().open("icons/w" + wordId + ".png");
            Bitmap bm = BitmapFactory.decodeStream(is);
            is.close();
            return bm;
        } catch (Exception e) {
            return null;
        }
    }

    public static String formatIndonesianDate() {
        String[] hari = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
        String[] bulan = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String dName = hari[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];
        int day = cal.get(java.util.Calendar.DAY_OF_MONTH);
        String mName = bulan[cal.get(java.util.Calendar.MONTH)];
        int year = cal.get(java.util.Calendar.YEAR);
        return dName + ", " + day + " " + mName + " " + year;
    }
}
