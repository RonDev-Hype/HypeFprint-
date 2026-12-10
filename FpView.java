package com.hypefprint.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;

/** Draws the fingerprint button and/or its hold effects. Only ticks while something is moving. */
final class FpView extends View {
    static final int BOTH = 0, BUTTON = 1, FX = 2;
    static final float BOX = 3.4f;

    interface Listener { void onHold(boolean down); }

    private static Bitmap custBmp;
    private static long custTime;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private int mode = BOTH, style = 0, accent = 0xFF8A3FFC;
    private FpAnims.Spec spec;
    private float btnR = 100f;
    private boolean holding, idle, haptic, interactive = true, running, fullFired;
    private float hold, press, t;
    private long last;
    private Bitmap custom;
    private Listener listener;
    private float appear = 1f, resT;
    private int result; // 0 none, 1 unlocked, 2 wrong, 3 failed
    private int showAnim;

    /** {start scale, start rotation, start x, start y (in radii), flip: 0 none, 1 X, 2 Y} */
    static final String[] SHOW_NAMES = {"Pop", "Fade", "Zoom", "Spin", "Spin Back", "Rise", "Drop", "Left", "Right",
            "Flip", "Roll", "Twist", "Corner", "Swing", "Bloom", "Tumble", "Fold", "Bounce", "Elastic", "Whirl"};
    private static final float[][] SHOW = {
            {.5f,0,0,0,0}, {1,0,0,0,0}, {.1f,0,0,0,0}, {.3f,180,0,0,0}, {.3f,-180,0,0,0}, {1,0,0,1.5f,0},
            {1,0,0,-1.5f,0}, {1,0,-1.5f,0,0}, {1,0,1.5f,0,0}, {1,0,0,0,1}, {.8f,-270,-1.5f,0,0}, {.7f,90,0,0,0},
            {.4f,0,-1,1,0}, {1,45,0,0,0}, {0,60,0,0,0}, {.5f,360,0,-1,0}, {1,0,0,0,2}, {.8f,0,0,-1.2f,0},
            {.2f,0,0,0,0}, {0,720,0,0,0}};

    void appear(int anim) {
        showAnim = Math.max(0, Math.min(SHOW.length - 1, anim));
        appear = 0f;
        result = 0;
        startTick();
    }

    void result(int r) {
        result = r;
        resT = 0f;
        holding = false;
        buzz(r != 1);
        Sfx.play(getContext(), r == 1);
        startTick();
    }

    FpView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    static Bitmap loadCustom(Context c) {
        File f = new File(c.getFilesDir(), "custom_btn.png");
        if (!f.exists()) { custBmp = null; return null; }
        if (custBmp == null || f.lastModified() != custTime) {
            custBmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            custTime = f.lastModified();
        }
        return custBmp;
    }

    static boolean hasCustom(Context c) {
        return new File(c.getFilesDir(), "custom_btn.png").exists();
    }

    void configure(int mode, int style, FpAnims.Spec spec, int accent, float diamPx,
                   float opacity, boolean idle, boolean haptic) {
        this.mode = mode;
        this.style = style;
        this.spec = spec;
        this.accent = accent;
        this.btnR = diamPx / 2f;
        this.idle = idle;
        this.haptic = haptic;
        this.custom = style == FpStyles.CUSTOM ? loadCustom(getContext()) : null;
        setAlpha(mode == FX ? 1f : opacity);
        requestLayout();
        invalidate();
        if (idle) startTick();
    }

    void setSpec(FpAnims.Spec s) { spec = s; invalidate(); }
    void setListener(Listener l) { listener = l; }
    void setInteractive(boolean b) { interactive = b; }

    void setHolding(boolean b, boolean notify) {
        if (holding == b) return;
        holding = b;
        if (b) buzz(false);
        startTick();
        if (notify && listener != null) listener.onHold(b);
    }

    void pulse(long ms) {
        setHolding(true, false);
        postDelayed(new Runnable() {
            @Override public void run() { setHolding(false, false); }
        }, ms);
    }

    private void buzz(boolean strong) {
        if (!haptic) return;
        performHapticFeedback(strong ? HapticFeedbackConstants.LONG_PRESS : HapticFeedbackConstants.VIRTUAL_KEY,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
    }

    private boolean needsTick() {
        return getVisibility() == VISIBLE
                && (holding || hold > 0.001f || press > 0.01f || idle || appear < 1f || result != 0);
    }

    private void startTick() {
        if (running || !isAttachedToWindow()) { invalidate(); return; }
        running = true;
        last = System.nanoTime();
        postOnAnimation(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, (now - last) / 1e9f);
            last = now;
            t += dt;
            appear = Math.min(1f, appear + dt / (showAnim >= 17 ? 0.6f : 0.4f));
            if (result != 0) {
                resT += dt;
                if (resT > 1.8f && mode == BOTH) result = 0;
            }
            if (holding) hold = Math.min(1f, hold + dt / 0.9f);
            else hold = Math.max(0f, hold - dt / 0.35f);
            if (holding && hold >= 1f && !fullFired) { fullFired = true; buzz(true); }
            if (!holding) fullFired = false;
            press += ((holding ? 1f : 0f) - press) * Math.min(1f, dt * 14f);
            invalidate();
            if (needsTick()) postOnAnimation(this); else running = false;
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (needsTick()) startTick();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(tick);
        running = false;
    }

    @Override protected void onMeasure(int w, int h) {
        int side = Math.round(mode == BUTTON ? btnR * 2f : btnR * 2f * BOX);
        setMeasuredDimension(resolveSize(side, w), resolveSize(side, h));
    }

    @Override protected void onDraw(Canvas cv) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        if (mode != FX) {
            float sc = 1f - 0.08f * press + (idle ? 0.03f * (float) Math.sin(t * 2.2f) : 0f);
            float q = 1f - appear, e = 1f - q * q * q;
            if (showAnim == 17) e = appear < .7f ? appear * appear / .49f : 1f - .25f * (float) Math.sin((appear - .7f) / .3f * Math.PI);
            if (showAnim == 18 && appear < 1f) e = 1f - (float) (Math.pow(2, -8 * appear) * Math.cos(appear * 14));
            float[] a = SHOW[showAnim];
            float k = 1f - e;
            cv.save();
            cv.translate(a[2] * btnR * k, a[3] * btnR * k);
            cv.rotate(a[1] * k, cx, cy);
            float as = sc * (a[0] + (1f - a[0]) * e);
            cv.scale(a[4] == 1 ? as * e : as, a[4] == 2 ? as * e : as, cx, cy);
            if (result == 2 || result == 3) cv.translate((float) Math.sin(resT * 45f) * btnR * .12f * Math.max(0f, 1f - resT * 1.6f), 0);
            int la = appear < 1f ? cv.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(255 * G.clamp(appear * 1.6f))) : -1;
            FpStyles.draw(cv, p, style, cx, cy, btnR, accent, t, hold, d, custom);
            if (result != 0) drawResult(cv, cx, cy);
            if (la != -1) cv.restoreToCount(la);
            cv.restore();
        }
        if (mode != BUTTON && spec != null && hold > 0.003f) {
            FpAnims.draw(cv, p, spec, cx, cy, btnR, t, hold, d);
        }
    }

    private void drawResult(Canvas cv, float cx, float cy) {
        int col = result == 1 ? Ui.OK : Ui.BAD;
        float in = G.clamp(resT * 5f);
        G.fill(cv, p, cx, cy, btnR * .96f, 0xFF08060F, .9f * in);
        G.glowRing(cv, p, cx, cy, btnR * .9f, btnR * .06f, col, in);
        String s = result == 1 ? "UNLOCKED" : result == 2 ? "WRONG" : "FAILED";
        G.reset(p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(G.rgba(0xFFFFFFFF, in));
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(btnR * .4f);
        float max = btnR * 1.55f, tw = p.measureText(s);
        if (tw > max) p.setTextSize(btnR * .4f * max / tw);
        cv.drawText(s, cx, cy + p.getTextSize() * .35f, p);
        p.setFakeBoldText(false);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!interactive || mode == FX) return false;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (Math.hypot(e.getX() - cx, e.getY() - cy) > btnR * 1.3f) return false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                setHolding(true, true);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                setHolding(false, true);
                return true;
            default:
                return true;
        }
    }
}
