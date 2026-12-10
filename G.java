package com.hypefprint.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Tiny drawing helpers shared by button styles and animations. */
final class G {
    static final RectF RF = new RectF();

    private G() {}

    static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    static int rgba(int c, float a) {
        return (c & 0x00FFFFFF) | (Math.round(clamp(a) * 255f) << 24);
    }

    static float frac(float v) { return v - (float) Math.floor(v); }

    static void reset(Paint p) {
        p.setShader(null);
        p.setPathEffect(null);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    static void ring(Canvas cv, Paint p, float cx, float cy, float r, float w, int col, float a) {
        if (a <= 0.003f) return;
        reset(p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(rgba(col, a));
        cv.drawCircle(cx, cy, r, p);
    }

    static void fill(Canvas cv, Paint p, float cx, float cy, float r, int col, float a) {
        if (a <= 0.003f) return;
        reset(p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(rgba(col, a));
        cv.drawCircle(cx, cy, r, p);
    }

    static void glow(Canvas cv, Paint p, float cx, float cy, float r, int col, float a) {
        if (a <= 0.003f) return;
        reset(p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, Math.max(r, 1f),
                new int[]{rgba(col, a), rgba(col, 0f)}, null, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, r, p);
        p.setShader(null);
    }

    static void glowRing(Canvas cv, Paint p, float cx, float cy, float r, float w, int col, float a) {
        for (int i = 3; i >= 1; i--) ring(cv, p, cx, cy, r, w + i * w * 1.2f, col, a * 0.12f);
        ring(cv, p, cx, cy, r, w, col, a);
    }

    static void line(Canvas cv, Paint p, float x1, float y1, float x2, float y2, float w, int col, float a) {
        if (a <= 0.003f) return;
        reset(p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        p.setColor(rgba(col, a));
        cv.drawLine(x1, y1, x2, y2, p);
    }

    static Path poly(float cx, float cy, float r, int n, float rotDeg) {
        Path pa = new Path();
        for (int i = 0; i < n; i++) {
            double ang = Math.toRadians(rotDeg + 360.0 * i / n);
            float x = cx + (float) Math.cos(ang) * r;
            float y = cy + (float) Math.sin(ang) * r;
            if (i == 0) pa.moveTo(x, y); else pa.lineTo(x, y);
        }
        pa.close();
        return pa;
    }

    static void strokePath(Canvas cv, Paint p, Path pa, float w, int col, float a) {
        if (a <= 0.003f) return;
        reset(p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(rgba(col, a));
        cv.drawPath(pa, p);
    }

    /** Fingerprint glyph made of ridge arcs. rr = outer radius. */
    static void print(Canvas cv, Paint p, float cx, float cy, float rr, int col, float w, float a) {
        float[] rad = {0.30f, 0.46f, 0.62f, 0.78f, 0.94f};
        for (int i = 0; i < rad.length; i++) {
            float r2 = rr * rad[i];
            float s1 = 195f + (i * 7) % 20;
            float sw1 = 150f - (i % 3) * 12f;
            float s2 = 15f + (i * 11) % 25;
            float sw2 = 100f + (i % 2) * 30f;
            reset(p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(w);
            p.setColor(rgba(col, a));
            RF.set(cx - r2, cy - r2, cx + r2, cy + r2);
            cv.drawArc(RF, s1, sw1, false, p);
            cv.drawArc(RF, s2, sw2, false, p);
        }
        fill(cv, p, cx, cy, w * 0.9f, col, a);
    }
}
