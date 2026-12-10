package com.hypefprint.app;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** 20 button styles, each with its own frame and centre art (+ CUSTOM = imported photo). */
final class FpStyles {
    static final int CUSTOM = 100;
    static final String[] NAMES = {
            "Classic", "Circuit", "Dot Matrix", "Barcode", "Hive", "Radar", "Vortex", "Padlock", "Hype H", "Bolt",
            "Flame", "Orbit", "Equalizer", "Diamond", "Nova", "Reticle", "Wave", "Pixel", "Iris", "Atom"
    };

    private FpStyles() {}

    private static void path(Canvas cv, Paint p, int col, float w, float cx, float cy, float s, float... v) {
        Path a = new Path();
        a.moveTo(cx + v[0] * s, cy + v[1] * s);
        for (int i = 2; i < v.length; i += 2) a.lineTo(cx + v[i] * s, cy + v[i + 1] * s);
        if (w <= 0f) {
            a.close();
            G.reset(p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            cv.drawPath(a, p);
        } else G.strokePath(cv, p, a, w, col, 1f);
    }

    private static void arc(Canvas cv, Paint p, float cx, float cy, float r, float from, float sweep, float w, int col) {
        G.reset(p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(w);
        p.setColor(col);
        G.RF.set(cx - r, cy - r, cx + r, cy + r);
        cv.drawArc(G.RF, from, sweep, false, p);
    }

    static void draw(Canvas cv, Paint p, int style, float cx, float cy, float r,
                     int acc, float t, float h, float d, Bitmap custom) {
        G.glow(cv, p, cx, cy, r * 1.4f, acc, 0.30f + 0.35f * h);
        G.fill(cv, p, cx, cy, r * 0.96f, 0xFF0B0814, 0.88f);
        final int W = 0xFFFFFFFF;
        final float s = r, w = Math.max(1f, r * 0.055f);
        switch (style) {
            case 0:
                G.glowRing(cv, p, cx, cy, r * 0.93f, w, acc, 1f);
                G.print(cv, p, cx, cy, r * 0.62f, W, w, 1f);
                break;
            case 1:
                path(cv, p, acc, w, cx, cy, s, -.65f,-.65f, .65f,-.65f, .65f,.65f, -.65f,.65f, -.65f,-.65f);
                for (int i = 0; i < 4; i++) {
                    cv.save();
                    cv.rotate(90 * i, cx, cy);
                    path(cv, p, W, w, cx, cy, s, 0f,-.12f, 0f,-.35f, .35f,-.35f, .35f,-.5f);
                    G.fill(cv, p, cx + .35f * s, cy - .5f * s, w * 1.3f, acc, 1f);
                    cv.restore();
                }
                G.fill(cv, p, cx, cy, r * .11f, acc, 1f);
                break;
            case 2:
                for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
                    double k = Math.hypot(x, y);
                    if (k > 3.4) continue;
                    float a = .45f + .55f * (float) Math.abs(Math.sin(k * 1.3 - t * 3));
                    G.fill(cv, p, cx + x * r * .2f, cy + y * r * .2f, r * .065f, k < 1.5 ? W : acc, a);
                }
                break;
            case 3: {
                float[] hs = {.3f,.5f,.62f,.45f,.62f,.55f,.62f,.4f,.28f};
                for (int i = 0; i < 9; i++) {
                    float x = cx + (i - 4) * r * .14f;
                    G.line(cv, p, x, cy - hs[i] * r, x, cy + hs[i] * r, i % 3 == 0 ? w * 1.8f : w, W, 1f);
                }
                float y = cy + (float) Math.sin(t * 2.5f) * r * .5f;
                G.line(cv, p, cx - r * .75f, y, cx + r * .75f, y, w * 1.5f, acc, 1f);
                break;
            }
            case 4:
                G.strokePath(cv, p, G.poly(cx, cy, r * .95f, 6, -90f), w, acc, 1f);
                G.strokePath(cv, p, G.poly(cx, cy, r * .26f, 6, -90f), w, W, 1f);
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(60 * i);
                    G.strokePath(cv, p, G.poly(cx + (float) Math.cos(a) * r * .46f,
                            cy + (float) Math.sin(a) * r * .46f, r * .22f, 6, -90f), w * .8f, acc, 1f);
                }
                break;
            case 5:
                for (int i = 1; i <= 3; i++) G.ring(cv, p, cx, cy, r * .3f * i, w * .6f, acc, .7f);
                for (int i = 0; i < 24; i++) {
                    double a = t * 2.4 - i * .07;
                    G.line(cv, p, cx, cy, cx + (float) Math.cos(a) * r * .9f, cy + (float) Math.sin(a) * r * .9f,
                            w * 1.4f, acc, 1f - i / 24f);
                }
                G.fill(cv, p, cx + r * .35f, cy - r * .3f, w * 1.4f, W, 1f);
                break;
            case 6: {
                Path v = new Path();
                for (int i = 0; i <= 120; i++) {
                    double a = i * .16 + t, q = r * .8 * i / 120;
                    float x = cx + (float) (Math.cos(a) * q), y = cy + (float) (Math.sin(a) * q);
                    if (i == 0) v.moveTo(x, y); else v.lineTo(x, y);
                }
                G.strokePath(cv, p, v, w * 1.2f, W, 1f);
                G.ring(cv, p, cx, cy, r * .93f, w, acc, 1f);
                break;
            }
            case 7:
                arc(cv, p, cx, cy - r * .12f, r * .27f, 180f, 180f, w * 2f, W);
                G.line(cv, p, cx - r * .27f, cy - r * .12f, cx - r * .27f, cy, w * 2f, W, 1f);
                G.line(cv, p, cx + r * .27f, cy - r * .12f, cx + r * .27f, cy, w * 2f, W, 1f);
                path(cv, p, acc, 0f, cx, cy, s, -.45f,-.02f, .45f,-.02f, .45f,.55f, -.45f,.55f);
                G.fill(cv, p, cx, cy + r * .22f, r * .09f, W, 1f);
                G.line(cv, p, cx, cy + r * .22f, cx, cy + r * .4f, w * 1.4f, W, 1f);
                break;
            case 8:
                path(cv, p, W, 0f, cx, cy, s, -.33f,-.55f, -.08f,-.55f, -.18f,-.12f, .2f,-.12f, .3f,-.55f,
                        .55f,-.55f, .3f,.55f, .05f,.55f, .15f,.1f, -.23f,.1f, -.33f,.55f, -.58f,.55f);
                cv.save();
                cv.rotate(-22f, cx, cy);
                G.RF.set(cx - r * .9f, cy - r * .3f, cx + r * .9f, cy + r * .3f);
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 1.5f);
                p.setColor(acc);
                cv.drawArc(G.RF, -20f, 220f, false, p);
                cv.restore();
                break;
            case 9:
                G.strokePath(cv, p, G.poly(cx, cy, r * .94f, 4, -90f), w, acc, 1f);
                path(cv, p, W, 0f, cx, cy, s, .12f,-.65f, -.32f,.08f, -.02f,.08f, -.14f,.65f, .34f,-.12f, .04f,-.12f);
                break;
            case 10:
                path(cv, p, acc, 0f, cx, cy, s, 0f,-.72f, .18f,-.35f, .38f,-.42f, .5f,.12f, .3f,.5f, 0f,.62f,
                        -.3f,.5f, -.48f,.15f, -.35f,-.22f, -.16f,-.05f);
                path(cv, p, W, 0f, cx, cy, s, .02f,-.1f, .22f,.25f, .14f,.46f, 0f,.52f, -.18f,.4f, -.2f,.2f);
                break;
            case 11:
                G.fill(cv, p, cx, cy, r * .3f, acc, 1f);
                G.fill(cv, p, cx - r * .09f, cy - r * .09f, r * .1f, W, .8f);
                cv.save();
                cv.rotate(-25f, cx, cy);
                G.RF.set(cx - r * .8f, cy - r * .22f, cx + r * .8f, cy + r * .22f);
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w);
                p.setColor(W);
                cv.drawOval(G.RF, p);
                G.fill(cv, p, cx + (float) Math.cos(t * 2) * r * .8f, cy + (float) Math.sin(t * 2) * r * .22f,
                        w * 1.6f, W, 1f);
                cv.restore();
                break;
            case 12:
                for (int i = -3; i <= 3; i++) {
                    float hh = r * (.12f + .45f * (float) Math.abs(Math.sin(t * 3 + i * 1.7)));
                    G.line(cv, p, cx + i * r * .19f, cy - hh, cx + i * r * .19f, cy + hh, w * 2f,
                            i % 2 == 0 ? W : acc, 1f);
                }
                break;
            case 13:
                path(cv, p, acc, 0f, cx, cy, s, -.35f,-.45f, .35f,-.45f, .65f,-.12f, 0f,.62f, -.65f,-.12f);
                path(cv, p, W, w * .8f, cx, cy, s, -.65f,-.12f, .65f,-.12f, 0f,.62f, -.65f,-.12f, -.35f,-.45f,
                        -.2f,-.12f, 0f,-.45f, .2f,-.12f, .35f,-.45f);
                path(cv, p, W, w * .8f, cx, cy, s, -.2f,-.12f, 0f,.62f, .2f,-.12f);
                break;
            case 14:
                for (int i = 0; i < 12; i++) {
                    double a = Math.toRadians(30 * i + t * 25);
                    float q = i % 2 == 0 ? .86f : .65f;
                    G.line(cv, p, cx + (float) Math.cos(a) * r * .42f, cy + (float) Math.sin(a) * r * .42f,
                            cx + (float) Math.cos(a) * r * q, cy + (float) Math.sin(a) * r * q, w, acc, 1f);
                }
                path(cv, p, W, 0f, cx, cy, s, 0f,-.4f, .1f,-.1f, .4f,0f, .1f,.1f, 0f,.4f, -.1f,.1f, -.4f,0f, -.1f,-.1f);
                break;
            case 15:
                for (int i = 0; i < 4; i++) {
                    cv.save();
                    cv.rotate(90 * i, cx, cy);
                    path(cv, p, W, w * 1.4f, cx, cy, s, -.65f,-.3f, -.65f,-.65f, -.3f,-.65f);
                    G.line(cv, p, cx, cy - r * .5f, cx, cy - r * .2f, w, acc, 1f);
                    cv.restore();
                }
                G.fill(cv, p, cx, cy, r * .09f, acc, 1f);
                break;
            case 16:
                for (int k = -2; k <= 2; k++) {
                    Path v = new Path();
                    float half = r * (.75f - Math.abs(k) * .1f);
                    for (int i = 0; i <= 30; i++) {
                        float x = -half + 2 * half * i / 30f;
                        float y = k * r * .22f + (float) Math.sin(x / r * 6 + t * 3 + k) * r * .08f;
                        if (i == 0) v.moveTo(cx + x, cy + y); else v.lineTo(cx + x, cy + y);
                    }
                    G.strokePath(cv, p, v, w, k % 2 == 0 ? W : acc, 1f);
                }
                break;
            case 17: {
                String[] px = {"0111110", "1000001", "1011101", "1010101", "1010101", "0010100", "1010101"};
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                float c = r * .18f;
                for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) {
                    if (px[y].charAt(x) != '1') continue;
                    p.setColor(y < 3 ? W : acc);
                    float l = cx + (x - 3.5f) * c, tp = cy + (y - 3.5f) * c;
                    cv.drawRect(l, tp, l + c * .85f, tp + c * .85f, p);
                }
                break;
            }
            case 18:
                arc(cv, p, cx, cy + r * .55f, r * .93f, 220f, 100f, w, W);
                arc(cv, p, cx, cy - r * .55f, r * .93f, 40f, 100f, w, W);
                G.fill(cv, p, cx, cy, r * .3f, acc, 1f);
                G.fill(cv, p, cx, cy, r * .13f, 0xFF000000, 1f);
                G.fill(cv, p, cx + r * .1f, cy - r * .1f, r * .06f, W, 1f);
                break;
            case 19:
                for (int i = 0; i < 3; i++) {
                    cv.save();
                    cv.rotate(60 * i + t * 20, cx, cy);
                    G.RF.set(cx - r * .82f, cy - r * .28f, cx + r * .82f, cy + r * .28f);
                    G.reset(p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(w * .8f);
                    p.setColor(acc);
                    cv.drawOval(G.RF, p);
                    cv.restore();
                }
                G.fill(cv, p, cx, cy, r * .15f, W, 1f);
                break;
            default: {
                if (custom == null) {
                    draw(cv, p, 0, cx, cy, r, acc, t, h, d, null);
                    break;
                }
                BitmapShader sh = new BitmapShader(custom, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                Matrix m = new Matrix();
                float k = (2f * r) / custom.getWidth();
                m.setScale(k, k);
                m.postTranslate(cx - r, cy - r);
                sh.setLocalMatrix(m);
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(sh);
                cv.drawCircle(cx, cy, r * 0.94f, p);
                p.setShader(null);
                G.ring(cv, p, cx, cy, r * 0.97f, d * 2f, acc, 0.9f);
            }
        }
    }
}
