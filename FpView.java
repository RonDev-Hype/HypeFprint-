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
        this.custom = style == 10 ? loadCustom(getContext()) : null;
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
        return holding || hold > 0.001f || press > 0.01f || idle;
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
            cv.save();
            cv.scale(sc, sc, cx, cy);
            FpStyles.draw(cv, p, style, cx, cy, btnR, accent, t, hold, d, custom);
            cv.restore();
        }
        if (mode != BUTTON && spec != null && hold > 0.003f) {
            FpAnims.draw(cv, p, spec, cx, cy, btnR, t, hold, d);
        }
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
