package com.elsyion.widgethsk5;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

public final class GlassRenderer {
    private GlassRenderer() {}

    public static final class Palette {
        public final int baseRgb;
        public final int borderColor;
        public final int textMain;
        public final int textSoft;
        public final int textMuted;
        public final int accent;
        public final int accentPillBg;
        public final int accentPillBorder;
        public final int pillBg;
        public final int pillBorder;
        public final int dividerColor;
        public final boolean isLight;
        public final int sheenTopAlpha;
        public final int sheenMidAlpha;

        public Palette(int baseRgb, int borderColor, int textMain, int textSoft, int textMuted,
                       int accent, int accentPillBg, int accentPillBorder,
                       int pillBg, int pillBorder, int dividerColor, boolean isLight,
                       int sheenTopAlpha, int sheenMidAlpha) {
            this.baseRgb = baseRgb;
            this.borderColor = borderColor;
            this.textMain = textMain;
            this.textSoft = textSoft;
            this.textMuted = textMuted;
            this.accent = accent;
            this.accentPillBg = accentPillBg;
            this.accentPillBorder = accentPillBorder;
            this.pillBg = pillBg;
            this.pillBorder = pillBorder;
            this.dividerColor = dividerColor;
            this.isLight = isLight;
            this.sheenTopAlpha = sheenTopAlpha;
            this.sheenMidAlpha = sheenMidAlpha;
        }
    }

    public static Palette paletteFor(String theme) {
        if ("light".equals(theme)) {
            return new Palette(
                Color.rgb(255, 255, 255),
                Color.argb(205, 255, 255, 255),
                Color.parseColor("#0F172A"),
                Color.argb(196, 15, 23, 42),
                Color.argb(140, 15, 23, 42),
                Color.parseColor("#0369A1"),
                Color.argb(46, 3, 105, 161),
                Color.argb(115, 3, 105, 161),
                Color.argb(22, 15, 23, 42),
                Color.argb(44, 15, 23, 42),
                Color.argb(72, 15, 23, 42),
                true,
                110, 26
            );
        }
        if ("emerald".equals(theme)) {
            return new Palette(
                Color.rgb(16, 185, 129),
                Color.argb(132, 167, 243, 208),
                Color.parseColor("#ECFDF5"),
                Color.argb(212, 236, 253, 245),
                Color.argb(156, 236, 253, 245),
                Color.parseColor("#6EE7B7"),
                Color.argb(60, 110, 231, 183),
                Color.argb(120, 167, 243, 208),
                Color.argb(42, 255, 255, 255),
                Color.argb(82, 167, 243, 208),
                Color.argb(102, 167, 243, 208),
                false,
                84, 14
            );
        }
        if ("ocean".equals(theme)) {
            return new Palette(
                Color.rgb(14, 165, 233),
                Color.argb(132, 186, 230, 253),
                Color.parseColor("#F0F9FF"),
                Color.argb(212, 240, 249, 255),
                Color.argb(156, 240, 249, 255),
                Color.parseColor("#BAE6FD"),
                Color.argb(62, 186, 230, 253),
                Color.argb(125, 186, 230, 253),
                Color.argb(42, 255, 255, 255),
                Color.argb(82, 186, 230, 253),
                Color.argb(102, 186, 230, 253),
                false,
                88, 16
            );
        }
        if ("sunset".equals(theme)) {
            return new Palette(
                Color.rgb(249, 115, 22),
                Color.argb(138, 254, 215, 170),
                Color.parseColor("#FFF7ED"),
                Color.argb(216, 255, 247, 237),
                Color.argb(158, 255, 247, 237),
                Color.parseColor("#FDE68A"),
                Color.argb(60, 253, 230, 138),
                Color.argb(125, 254, 215, 170),
                Color.argb(42, 255, 255, 255),
                Color.argb(86, 254, 215, 170),
                Color.argb(104, 254, 215, 170),
                false,
                86, 14
            );
        }
        // Default "dark" (frosted white glass matching index.html)
        return new Palette(
            Color.rgb(255, 255, 255),
            Color.argb(128, 255, 255, 255),
            Color.parseColor("#FFFFFF"),
            Color.argb(218, 248, 250, 252),
            Color.argb(164, 248, 250, 252),
            Color.parseColor("#7DD3FC"),
            Color.argb(62, 125, 211, 252),
            Color.argb(132, 186, 230, 253),
            Color.argb(44, 255, 255, 255),
            Color.argb(78, 255, 255, 255),
            Color.argb(98, 255, 255, 255),
            false,
            92, 16
        );
    }

    /**
     * Renders a crisp frosted-glass rounded card bitmap sized cleanly to stay well under Binder 1MB limit.
     */
    public static Bitmap renderCardBg(String theme, int opacityPct, int radiusDp, String wallpaper, int widthDp, int heightDp) {
        int safeWdp = Math.max(220, Math.min(460, widthDp));
        int safeHdp = Math.max(150, Math.min(360, heightDp));

        // Target ~400px width (<= ~460KB ARGB_8888) so IPC stays super fast & crisp
        float scale = 400f / safeWdp;
        int w = Math.max(260, Math.min(420, Math.round(safeWdp * scale)));
        int h = Math.max(180, Math.min(320, Math.round(safeHdp * scale)));
        float radius = Math.max(10f, Math.min(40f, radiusDp)) * (w / (float) safeWdp);

        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        float inset = 1.6f;
        RectF rect = new RectF(inset, inset, w - inset, h - inset);
        Path clip = new Path();
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW);

        Palette pal = paletteFor(theme);
        int clampedOp = Math.max(8, Math.min(75, opacityPct));

        c.save();
        c.clipPath(clip);

        // If user explicitly picked AMOLED wallpaper, make card dark solid backing with subtle sheen
        if ("amoled".equals(wallpaper) && !pal.isLight) {
            p.setShader(new LinearGradient(
                0, 0, w, h,
                Color.argb(235, 6, 10, 20),
                Color.argb(242, 0, 0, 0),
                Shader.TileMode.CLAMP
            ));
            c.drawRect(rect, p);
            p.setShader(null);
        } else {
            // Subtle readability backing for dark-text vs light-text themes over busy wallpapers
            if (!pal.isLight) {
                int scrimA = "dark".equals(theme) ? 84 : 74;
                p.setColor(Color.argb(scrimA, 15, 23, 42));
                c.drawRect(rect, p);

                // Subtle frosted aurora ambient glow in corners matching web version
                if ("dark".equals(theme)) {
                    p.setShader(new RadialGradient(
                        w * 0.14f, h * 0.16f, w * 0.65f,
                        Color.argb(46, 56, 189, 248),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    ));
                    c.drawRect(rect, p);
                    p.setShader(new RadialGradient(
                        w * 0.88f, h * 0.85f, w * 0.62f,
                        Color.argb(38, 168, 85, 247),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    ));
                    c.drawRect(rect, p);
                    p.setShader(null);
                }
            }

            // Main theme frosted tint (synced from rangeOpacity slider)
            int tintAlpha;
            if (pal.isLight) {
                tintAlpha = Math.round(Math.max(0.55f, Math.min(0.88f, clampedOp / 100f + 0.42f)) * 255f);
            } else if ("dark".equals(theme)) {
                // Bright white glass tint matching rgba(255,255,255, opacity)
                tintAlpha = Math.round((clampedOp / 100f) * 255f * 0.92f);
            } else {
                // Colored glass tint (emerald / ocean / sunset)
                tintAlpha = Math.round(Math.min(0.72f, clampedOp / 100f + 0.14f) * 255f);
            }
            p.setColor(Color.argb(tintAlpha, Color.red(pal.baseRgb), Color.green(pal.baseRgb), Color.blue(pal.baseRgb)));
            c.drawRect(rect, p);
        }

        // Authentic diagonal glass specular sheen matching .glass-widget::before in index.html
        p.setShader(new LinearGradient(
            0, 0, w * 0.92f, h * 0.92f,
            new int[]{
                Color.argb(pal.sheenTopAlpha, 255, 255, 255),
                Color.argb(pal.sheenMidAlpha, 255, 255, 255),
                Color.argb(0, 255, 255, 255)
            },
            new float[]{0f, 0.44f, 1f},
            Shader.TileMode.CLAMP
        ));
        c.drawRect(rect, p);
        p.setShader(null);

        // Top-edge inner specular highlight (gives thick acrylic glass look)
        Paint topLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        topLine.setStyle(Paint.Style.STROKE);
        topLine.setStrokeWidth(2.2f);
        topLine.setShader(new LinearGradient(
            radius * 0.5f, 0, w - radius * 0.5f, 0,
            new int[]{
                Color.argb(20, 255, 255, 255),
                Color.argb(pal.isLight ? 235 : 155, 255, 255, 255),
                Color.argb(20, 255, 255, 255)
            },
            null,
            Shader.TileMode.CLAMP
        ));
        c.drawLine(radius * 0.6f, inset + 1.4f, w - radius * 0.6f, inset + 1.4f, topLine);

        c.restore();

        // Crisp translucent outer glass rim border
        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(2.0f);
        border.setColor(pal.borderColor);
        c.drawRoundRect(rect, radius, radius, border);

        return bm;
    }

    /**
     * Wraps a word illustration PNG inside a clean glass frame with rounded corners & rim border.
     */
    public static Bitmap renderFramedArt(Bitmap src, boolean isLight) {
        if (src == null) return null;
        int size = 160;
        float radius = 32f;
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        RectF inner = new RectF(2f, 2f, size - 2f, size - 2f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        // Rounded mask
        c.drawRoundRect(inner, radius, radius, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        c.drawBitmap(src, null, inner, p);
        p.setXfermode(null);

        // Subtle glass rim border matching .art-frame
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(3.2f);
        stroke.setColor(isLight ? Color.argb(180, 255, 255, 255) : Color.argb(115, 255, 255, 255));
        c.drawRoundRect(inner, radius, radius, stroke);

        return out;
    }
}
