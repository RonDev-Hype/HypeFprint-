package com.hypefprint.app;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * Draws the fingerprint button on the lock screen. It listens to screen on/off only,
 * never reads the screen content, and does nothing while the phone is unlocked.
 */
public class HypeService extends AccessibilityService {
    private WindowManager wm;
    private KeyguardManager km;
    private PowerManager pm;
    private FpView btn, fx;
    private boolean shown;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable evalR = new Runnable() {
        @Override public void run() { evaluate(); }
    };

    private final BroadcastReceiver rc = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_ON.equals(a)) {
                h.removeCallbacks(evalR);
                h.postDelayed(evalR, 150);
            } else {
                hide();
            }
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(rc, f, Context.RECEIVER_NOT_EXPORTED);
        evaluate();
    }

    private void evaluate() {
        SharedPreferences sp = Prefs.sp(this);
        boolean want = sp.getBoolean(Prefs.K_ENABLED, false)
                && pm != null && pm.isInteractive()
                && km != null && km.isKeyguardLocked();
        if (want) show(); else hide();
    }

    private WindowManager.LayoutParams params(int w, int hh, int x, int y, boolean notTouchable) {
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (notTouchable) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, hh,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = x;
        lp.y = y;
        lp.setTitle("HypeFprint");
        return lp;
    }

    @SuppressWarnings("deprecation")
    private void show() {
        if (shown || wm == null) return;
        try {
            SharedPreferences sp = Prefs.sp(this);
            DisplayMetrics dm = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            int diam = Math.round(sp.getInt(Prefs.K_SIZE, 64) * dm.density);
            int box = Math.round(diam * FpView.BOX);
            int style = sp.getInt(Prefs.K_STYLE, 0);
            FpAnims.Spec spec = FpAnims.get(this, sp.getInt(Prefs.K_ANIM, 0));
            int acc = sp.getInt(Prefs.K_ACCENT, Ui.ACC);
            float op = sp.getInt(Prefs.K_OPACITY, 100) / 100f;
            boolean pass = sp.getBoolean(Prefs.K_PASS, false);
            boolean idle = sp.getBoolean(Prefs.K_IDLE, false);
            boolean hap = sp.getBoolean(Prefs.K_HAPTIC, true);
            int cx = dm.widthPixels / 2;
            int cy = Math.round(dm.heightPixels * sp.getInt(Prefs.K_Y, 820) / 1000f);

            btn = new FpView(this);
            btn.configure(FpView.BUTTON, style, spec, acc, diam, op, idle, hap);
            if (pass) btn.setInteractive(false);
            wm.addView(btn, params(diam, diam, cx - diam / 2, cy - diam / 2, pass));
            shown = true;

            if (!pass) {
                fx = new FpView(this);
                fx.configure(FpView.FX, style, spec, acc, diam, 1f, false, false);
                final FpView fxRef = fx;
                btn.setListener(new FpView.Listener() {
                    @Override public void onHold(boolean down) { fxRef.setHolding(down, false); }
                });
                wm.addView(fx, params(box, box, cx - box / 2, cy - box / 2, true));
            }
        } catch (Throwable t) {
            hide();
        }
    }

    private void hide() {
        h.removeCallbacks(evalR);
        if (wm != null) {
            try { if (fx != null) wm.removeViewImmediate(fx); } catch (Throwable ignored) { }
            try { if (btn != null) wm.removeViewImmediate(btn); } catch (Throwable ignored) { }
        }
        fx = null;
        btn = null;
        shown = false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        hide();
        try { unregisterReceiver(rc); } catch (Throwable ignored) { }
        super.onDestroy();
    }
}
