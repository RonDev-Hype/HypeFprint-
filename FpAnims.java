package com.hypefprint.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 10 built-in hold animations + user made ones from the Studio. */
final class FpAnims {
    static final class Spec {
        String name = "";
        int base = 0;
        int color = 0xFF8A3FFC;
        float speed = 1f;
        float intensity = 1f;
        boolean custom = false;

        Spec copy() {
            Spec s = new Spec();
            s.name = name; s.base = base; s.color = color;
            s.speed = speed; s.intensity = intensity; s.custom = custom;
            return s;
        }
    }

    static final String[] NAMES = {
            "Ripple", "Scanner", "Particles", "Charge Ring", "Glow Pulse",
            "Lightning", "Orbit", "Hex Wave", "Aurora Spin", "Starburst"
    };
    static final int[] COLORS = {
            0xFF8A3FFC, 0xFF40E0FF, 0xFFFF4DDA, 0xFF3DDC97, 0xFFFFB020,
            0xFFFFF176, 0xFF4D9DFF, 0xFF00E5C3, 0xFFC04BFF, 0xFFFF6A3D
    };

    private FpAnims() {}

    static List<Spec> builtIn() {
        List<Spec> l = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            Spec s = new Spec();
            s.name = NAMES[i];
            s.base = i;
            s.color = COLORS[i];
            l.add(s);
        }
        return l;
    }

    static List<Spec> custom(Context c) {
        List<Spec> l = new ArrayList<>();
        try {
            String js = Prefs.sp(c).getString(Prefs.K_CUSTOM, "[]");
            JSONArray a = new JSONArray(js);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Spec s = new Spec();
                s.name = o.optString("name", "Custom");
                s.base = o.optInt("base", 0);
                s.color = o.optInt("color", 0xFF8A3FFC);
                s.speed = (float) o.optDouble("speed", 1.0);
                s.intensity = (float) o.optDouble("intensity", 1.0);
                s.custom = true;
                l.add(s);
            }
        } catch (Exception ignored) { }
        return l;
    }

    static void saveCustom(Context c, List<Spec> l) {
        try {
            JSONArray a = new JSONArray();
            for (Spec s : l) {
                JSONObject o = new JSONObject();
                o.put("name", s.name);
                o.put("base", s.base);
                o.put("color", s.color);
                o.put("speed", s.speed);
                o.put("intensity", s.intensity);
                a.put(o);
            }
            Prefs.sp(c).edit().putString(Prefs.K_CUSTOM, a.toString()).apply();
        } catch (Exception ignored) { }
    }

    static List<Spec> all(Context c) {
        List<Spec> l = builtIn();
        l.addAll(custom(c));
        return l;
    }

    static Spec get(Context c, int idx) {
        List<Spec> l = all(c);
        if (idx < 0 || idx >= l.size()) idx = 0;
        return l.get(idx);
    }

    /** h = hold level 0..1, t = running time (s), r = button radius, d = density. */
    static void draw(Canvas cv, Paint p, Spec s, float cx, float cy, float r, float t, float h, float d) {
        float e = h * h * (3f - 2f * h);
        float tt = t * s.speed;
        float k = s.intensity;
        int c = s.color;
        switch (s.base) {
            case 0: { // Ripple
                for (int i = 0; i < 3; i++) {
                    float f = G.frac(tt * 0.7f + i / 3f);
                    G.ring(cv, p, cx, cy, r * (1f + f * (1.1f + 0.5f * k)), d * (4f - 3f * f), c, (1f - f) * e);
                }
                G.glow(cv, p, cx, cy, r * 1.7f, c, 0.35f * e);
                break;
            }
            case 1: { // Scanner
                Path clip = new Path();
                clip.addCircle(cx, cy, r * 1.1f, Path.Direction.CW);
                cv.save();
                cv.clipPath(clip);
                float y = cy + (float) Math.sin(tt * 3.2f) * r * 0.95f;
                G.reset(p);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(cx, y - r * 0.4f, cx, y + r * 0.4f,
                        new int[]{G.rgba(c, 0f), G.rgba(c, 0.6f * e), G.rgba(c, 0f)}, null, Shader.TileMode.CLAMP));
                cv.drawRect(cx - r * 1.2f, y - r * 0.4f, cx + r * 1.2f, y + r * 0.4f, p);
                p.setShader(null);
                G.line(cv, p, cx - r, y, cx + r, y, d * 2.2f, c, e);
                cv.restore();
                G.glowRing(cv, p, cx, cy, r * 1.12f, d * 2f, c, 0.85f * e);
                break;
            }
            case 2: { // Particles
                int n = (int) (12 + 8 * k);
                for (int i = 0; i < n; i++) {
                    float a = i * 2.399963f;
                    float f = G.frac(tt * 0.9f + i * 0.618f);
                    float dist = r * (0.95f + f * (1.6f + 0.6f * k));
                    float x = cx + (float) Math.cos(a) * dist;
                    float y = cy + (float) Math.sin(a) * dist;
                    G.fill(cv, p, x, y, d * (2f + 2.5f * (1f - f)), c, (1f - f) * e);
                }
                G.glow(cv, p, cx, cy, r * 1.5f, c, 0.28f * e);
                break;
            }
            case 3: { // Charge ring
                G.ring(cv, p, cx, cy, r * 1.28f, d * 3f, c, 0.2f * e);
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(d * 4.5f);
                p.setColor(G.rgba(c, 1f));
                float rr = r * 1.28f;
                G.RF.set(cx - rr, cy - rr, cx + rr, cy + rr);
                cv.drawArc(G.RF, -90f, 360f * h, false, p);
                if (h >= 0.99f) {
                    float fl = 0.5f + 0.5f * (float) Math.sin(tt * 10f);
                    G.glow(cv, p, cx, cy, r * 2.1f, c, 0.55f * fl);
                    G.glowRing(cv, p, cx, cy, rr, d * 2f, c, 0.9f);
                }
                break;
            }
            case 4: { // Glow pulse
                float pr = r * (1.7f + 0.35f * k * (float) Math.sin(tt * 4f));
                G.glow(cv, p, cx, cy, pr * 1.3f, c, 0.75f * e);
                G.ring(cv, p, cx, cy, r * (1.15f + 0.05f * (float) Math.sin(tt * 6f)), d * 2f, c, 0.85f * e);
                break;
            }
            case 5: { // Lightning
                int bolts = (int) (5 + 3 * k);
                long seed = (long) (tt * 14f);
                for (int i = 0; i < bolts; i++) {
                    Random rnd = new Random(seed * 131L + i * 7919L);
                    float a = (float) (i * 2 * Math.PI / bolts) + rnd.nextFloat() * 0.4f;
                    float len = r * (0.5f + 0.6f * rnd.nextFloat()) * (0.6f + 0.4f * k);
                    float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                    float pa2 = a + (float) (Math.PI / 2);
                    float cp = (float) Math.cos(pa2), sp = (float) Math.sin(pa2);
                    Path pa = new Path();
                    pa.moveTo(cx + ca * r * 1.08f, cy + sa * r * 1.08f);
                    for (int j = 1; j <= 4; j++) {
                        float dist = r * 1.08f + len * j / 4f;
                        float off = (rnd.nextFloat() - 0.5f) * r * 0.35f;
                        pa.lineTo(cx + ca * dist + cp * off, cy + sa * dist + sp * off);
                    }
                    G.strokePath(cv, p, pa, d * 6f, c, 0.25f * e);
                    G.strokePath(cv, p, pa, d * 2f, 0xFFFFFFFF, e);
                }
                G.ring(cv, p, cx, cy, r * 1.08f, d * 2f, c, 0.7f * e);
                break;
            }
            case 6: { // Orbit
                int n = (int) (2 + k);
                G.ring(cv, p, cx, cy, r * 1.35f, d, c, 0.22f * e);
                for (int i = 0; i < n; i++) {
                    float base = tt * 3.2f + i * (float) (2 * Math.PI / n);
                    for (int tr = 0; tr < 8; tr++) {
                        float a = base - tr * 0.13f;
                        float x = cx + (float) Math.cos(a) * r * 1.35f;
                        float y = cy + (float) Math.sin(a) * r * 1.35f;
                        G.fill(cv, p, x, y, d * (5f - tr * 0.45f), c, (1f - tr / 8f) * e);
                    }
                }
                break;
            }
            case 7: { // Hex wave
                for (int i = 0; i < 2; i++) {
                    float f = G.frac(tt * 0.6f + i * 0.5f);
                    float rad = r * (1.05f + f * (1.2f + 0.6f * k));
                    Path hx = G.poly(cx, cy, rad, 6, tt * 30f + i * 30f);
                    G.strokePath(cv, p, hx, d * (4f - 3f * f), c, (1f - f) * e);
                }
                G.glow(cv, p, cx, cy, r * 1.5f, c, 0.25f * e);
                break;
            }
            case 8: { // Aurora spin
                cv.save();
                cv.rotate(tt * 70f, cx, cy);
                int[] cols = {G.rgba(c, 0.95f * e), G.rgba(0xFF40E0FF, 0.95f * e),
                        G.rgba(0xFFFF4DDA, 0.95f * e), G.rgba(c, 0.95f * e)};
                G.reset(p);
                p.setStyle(Paint.Style.STROKE);
                p.setShader(new SweepGradient(cx, cy, cols, null));
                p.setStrokeWidth(d * 12f);
                p.setAlpha(90);
                cv.drawCircle(cx, cy, r * 1.22f, p);
                p.setStrokeWidth(d * 4.5f);
                p.setAlpha(255);
                cv.drawCircle(cx, cy, r * 1.22f, p);
                p.setShader(null);
                cv.restore();
                G.glow(cv, p, cx, cy, r * 1.9f, c, 0.3f * e);
                break;
            }
            default: { // Starburst
                int rays = (int) (10 + 6 * k);
                cv.save();
                cv.rotate(tt * 40f, cx, cy);
                for (int i = 0; i < rays; i++) {
                    float a = (float) (i * 2 * Math.PI / rays);
                    float len = r * (0.3f + 0.45f * k * (0.5f + 0.5f * (float) Math.sin(tt * 5f + i)));
                    float x1 = cx + (float) Math.cos(a) * r * 1.15f;
                    float y1 = cy + (float) Math.sin(a) * r * 1.15f;
                    float x2 = cx + (float) Math.cos(a) * (r * 1.15f + len);
                    float y2 = cy + (float) Math.sin(a) * (r * 1.15f + len);
                    G.line(cv, p, x1, y1, x2, y2, d * 2.6f, c, e);
                }
                cv.restore();
                G.ring(cv, p, cx, cy, r * 1.1f, d * 2f, c, 0.8f * e);
                break;
            }
        }
    }
}
