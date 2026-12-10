package com.hypefprint.app;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;

/** 10 fingerprint button styles (+ index 10 = imported photo). */
final class FpStyles {
    static final String[] NAMES = {
            "Neon Ring", "Glass Orb", "Minimal", "Cyber Hex", "Gradient",
            "Radar", "Double Ring", "Carbon", "Aurora Ring", "Crystal"
    };

    private FpStyles() {}

    static void draw(Canvas cv, Paint p, int style, float cx, float cy, float r,
                     int acc, float t, float h, float d, Bitmap custom) {
        G.glow(cv, p, cx, cy, r * 1.6f, acc, 0.35f * h);
        final int DARK = 0xFF0B0A14;
        switch (style) {
            case 0: // Neon ring
                G.fill(cv, p, cx, cy, r, DARK, 0.85f);
                G.glowRing(cv, p, cx, cy, r * 0.96f, d * 2.5f, acc, 0.95f);
                G.print(cv, p, cx, cy, r * 0.58f, acc, d * 2f, 0.95f);
                break;
            case 1: { // Glass orb
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.35f, r * 1.4f,
                        new int[]{0x77FFFFFF, 0x26FFFFFF, 0x40000000}, new float[]{0f, 0.6f, 1f},
                        Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, r, p);
                p.setShader(null);
                G.ring(cv, p, cx, cy, r * 0.97f, d * 1.5f, 0xFFFFFFFF, 0.5f);
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x38FFFFFF);
                G.RF.set(cx - r * 0.6f, cy - r * 0.92f, cx + r * 0.6f, cy - r * 0.25f);
                cv.drawOval(G.RF, p);
                G.print(cv, p, cx, cy, r * 0.56f, 0xFFFFFFFF, d * 1.9f, 0.92f);
                break;
            }
            case 2: // Minimal
                G.ring(cv, p, cx, cy, r * 0.95f, d * 1.2f, 0xFFFFFFFF, 0.35f);
                G.print(cv, p, cx, cy, r * 0.6f, 0xFFFFFFFF, d * 1.7f, 0.95f);
                break;
            case 3: { // Cyber hex
                Path hx = G.poly(cx, cy, r * 0.98f, 6, -90f);
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(G.rgba(DARK, 0.85f));
                cv.drawPath(hx, p);
                G.strokePath(cv, p, hx, d * 2.5f, acc, 1f);
                G.strokePath(cv, p, G.poly(cx, cy, r * 0.8f, 6, -90f), d * 1f, acc, 0.4f);
                G.print(cv, p, cx, cy, r * 0.52f, acc, d * 1.9f, 0.95f);
                break;
            }
            case 4: { // Gradient disc
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                        acc, 0xFFFF4DDA, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, r, p);
                p.setShader(null);
                G.print(cv, p, cx, cy, r * 0.58f, 0xFFFFFFFF, d * 2f, 0.95f);
                break;
            }
            case 5: { // Radar
                G.fill(cv, p, cx, cy, r, DARK, 0.85f);
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d * 2f);
                p.setColor(G.rgba(acc, 0.95f));
                p.setPathEffect(new DashPathEffect(new float[]{d * 5f, d * 4f}, t * 24f));
                cv.drawCircle(cx, cy, r * 0.95f, p);
                p.setPathEffect(null);
                G.ring(cv, p, cx, cy, r * 0.74f, d, acc, 0.4f);
                G.line(cv, p, cx, cy - r, cx, cy - r * 0.82f, d * 2f, acc, 0.9f);
                G.line(cv, p, cx, cy + r, cx, cy + r * 0.82f, d * 2f, acc, 0.9f);
                G.line(cv, p, cx - r, cy, cx - r * 0.82f, cy, d * 2f, acc, 0.9f);
                G.line(cv, p, cx + r, cy, cx + r * 0.82f, cy, d * 2f, acc, 0.9f);
                G.print(cv, p, cx, cy, r * 0.46f, acc, d * 1.8f, 0.95f);
                break;
            }
            case 6: // Double ring
                G.ring(cv, p, cx, cy, r * 0.97f, d * 1.5f, acc, 0.6f);
                G.fill(cv, p, cx, cy, r * 0.82f, DARK, 0.9f);
                G.ring(cv, p, cx, cy, r * 0.82f, d * 3.5f, acc, 0.95f);
                G.print(cv, p, cx, cy, r * 0.5f, 0xFFFFFFFF, d * 1.8f, 0.95f);
                break;
            case 7: { // Carbon
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cx, cy - r, cx, cy + r,
                        0xFF2E2E36, 0xFF0E0E12, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, r, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d * 3f);
                p.setShader(new SweepGradient(cx, cy,
                        new int[]{0xFFEEEEEE, 0xFF666670, 0xFFEEEEEE, 0xFF444450, 0xFFEEEEEE}, null));
                cv.drawCircle(cx, cy, r * 0.95f, p);
                p.setShader(null);
                G.print(cv, p, cx, cy, r * 0.56f, 0xFFD0D0D8, d * 1.9f, 0.95f);
                break;
            }
            case 8: { // Aurora ring
                G.fill(cv, p, cx, cy, r, DARK, 0.8f);
                cv.save();
                cv.rotate(t * 50f, cx, cy);
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d * 3.5f);
                p.setShader(new SweepGradient(cx, cy,
                        new int[]{acc, 0xFF40E0FF, 0xFFFF4DDA, acc}, null));
                cv.drawCircle(cx, cy, r * 0.95f, p);
                p.setShader(null);
                cv.restore();
                G.print(cv, p, cx, cy, r * 0.56f, 0xFFFFFFFF, d * 1.9f, 0.95f);
                break;
            }
            case 9: { // Crystal
                Path oc = G.poly(cx, cy, r * 0.97f, 8, -22.5f);
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                        new int[]{0x88FFFFFF, 0x33AEC8FF, 0x77FFFFFF}, null, Shader.TileMode.CLAMP));
                cv.drawPath(oc, p);
                p.setShader(null);
                G.strokePath(cv, p, oc, d * 1.6f, 0xFFFFFFFF, 0.75f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(-22.5 + 45.0 * i);
                    G.line(cv, p, cx + (float) Math.cos(a) * r * 0.62f, cy + (float) Math.sin(a) * r * 0.62f,
                            cx + (float) Math.cos(a) * r * 0.95f, cy + (float) Math.sin(a) * r * 0.95f,
                            d, 0xFFFFFFFF, 0.3f);
                }
                G.print(cv, p, cx, cy, r * 0.5f, 0xFFFFFFFF, d * 1.8f, 0.95f);
                break;
            }
            default: { // 10 = imported photo
                if (custom == null) {
                    draw(cv, p, 0, cx, cy, r, acc, t, 0f, d, null);
                    break;
                }
                BitmapShader sh = new BitmapShader(custom, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                Matrix m = new Matrix();
                float s = (2f * r) / custom.getWidth();
                m.setScale(s, s);
                m.postTranslate(cx - r, cy - r);
                sh.setLocalMatrix(m);
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(sh);
                cv.drawCircle(cx, cy, r * 0.94f, p);
                p.setShader(null);
                G.ring(cv, p, cx, cy, r * 0.97f, d * 2f, acc, 0.9f);
                break;
            }
        }
    }
}
