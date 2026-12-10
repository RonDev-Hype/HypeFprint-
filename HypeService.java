package com.hypefprint.app;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * Draws the fingerprint button on the lock screen. While locked it checks for the PIN / pattern /
 * password screen so the button can hide there. Nothing is stored or sent.
 */
public class HypeService extends AccessibilityService {
    private WindowManager wm;
    private KeyguardManager km;
    private PowerManager pm;
    private FpView btn, fx;
    private boolean visible, unlocking;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            h.removeCallbacks(this);
            if (btn == null || unlocking || !pm.isInteractive()) return;
            if (!km.isKeyguardLocked()) {
                if (visible) unlocked(); else hide();
                return;
            }
            setVisible(!credentialScreen());
            h.postDelayed(this, 250);
        }
    };

    private final BroadcastReceiver rc = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                hide();
                prepare(); // build now, so it is ready the moment the screen wakes
            } else if (Intent.ACTION_SCREEN_ON.equals(a)) {
                wake();
            } else if (visible) {
                unlocked();
            } else {
                hide();
            }
        }
    };

    private final DisplayManager.DisplayListener dl = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) { }
        @Override public void onDisplayRemoved(int id) { }
        @Override public void onDisplayChanged(int id) {
            Display dp = wm.getDefaultDisplay();
            if (id == Display.DEFAULT_DISPLAY && dp.getState() == Display.STATE_ON && !visible) wake();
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
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        registerReceiver(rc, f, Context.RECEIVER_NOT_EXPORTED);
        ((DisplayManager) getSystemService(Context.DISPLAY_SERVICE)).registerDisplayListener(dl, h);
        Sfx.load(this);
        if (pm.isInteractive()) wake(); else prepare();
    }

    private void wake() {
        if (!Prefs.sp(this).getBoolean(Prefs.K_ENABLED, false) || !km.isKeyguardLocked()) {
            hide();
            return;
        }
        if (btn == null || unlocking) {
            hide();
            prepare();
        }
        setVisible(true);
        h.post(poll);
    }

    private void setVisible(boolean v) {
        if (btn == null || v == visible) return;
        visible = v;
        int vis = v ? View.VISIBLE : View.INVISIBLE;
        btn.setVisibility(vis);
        if (fx != null) fx.setVisibility(vis);
        if (v) btn.appear(Prefs.sp(this).getInt(Prefs.K_SHOW, 0));
    }

    private void unlocked() {
        if (btn == null || unlocking) return;
        unlocking = true;
        h.removeCallbacks(poll);
        final FpView b = btn;
        if (fx != null) fx.setVisibility(View.INVISIBLE);
        b.result(1);
        b.animate().alpha(0f).setStartDelay(650).setDuration(450).withEndAction(new Runnable() {
            @Override public void run() { if (btn == b) hide(); }
        }).start();
    }

    private boolean credentialScreen() {
        try {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return false;
            ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
            q.add(root);
            HashSet<String> digits = new HashSet<>();
            for (int n = 0; n < 400 && !q.isEmpty(); n++) {
                AccessibilityNodeInfo x = q.poll();
                if (x.isVisibleToUser()) {
                    if (x.isPassword()) return true;
                    String id = String.valueOf(x.getViewIdResourceName()).toLowerCase(Locale.US);
                    if (id.matches(".*(keyguard_(pin|password|pattern)_view|lockpattern|pinentry|passwordentry|num_?pad).*")) return true;
                    CharSequence cs = x.getText() != null ? x.getText() : x.getContentDescription();
                    if (cs != null) {
                        String s = cs.toString().trim();
                        if (s.length() > 0 && Character.isDigit(s.charAt(0))
                                && (s.length() == 1 || s.charAt(1) == ' ' || s.charAt(1) == ',')) digits.add(s.substring(0, 1));
                    }
                }
                for (int i = 0; i < x.getChildCount(); i++) {
                    AccessibilityNodeInfo ch = x.getChild(i);
                    if (ch != null) q.add(ch);
                }
            }
            return digits.size() >= 9;
        } catch (Throwable t) {
            return false;
        }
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
    private void prepare() {
        if (btn != null || wm == null || !Prefs.sp(this).getBoolean(Prefs.K_ENABLED, false)) return;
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
            boolean pass = !sp.getBoolean(Prefs.K_HOLDFX, false);
            boolean idle = sp.getBoolean(Prefs.K_IDLE, false);
            boolean hap = sp.getBoolean(Prefs.K_HAPTIC, true);
            int cx = dm.widthPixels / 2;
            int cy = Math.round(dm.heightPixels * sp.getInt(Prefs.K_Y, 820) / 1000f);

            btn = new FpView(this);
            btn.configure(FpView.BUTTON, style, spec, acc, diam, op, idle, hap);
            if (pass) btn.setInteractive(false);
            wm.addView(btn, params(diam, diam, cx - diam / 2, cy - diam / 2, pass));
            btn.setVisibility(View.INVISIBLE);

            if (!pass) {
                fx = new FpView(this);
                fx.configure(FpView.FX, style, spec, acc, diam, 1f, false, false);
                final FpView fxRef = fx;
                btn.setListener(new FpView.Listener() {
                    @Override public void onHold(boolean down) { fxRef.setHolding(down, false); }
                });
                fx.setVisibility(View.INVISIBLE);
                wm.addView(fx, params(box, box, cx - box / 2, cy - box / 2, true));
            }
        } catch (Throwable t) {
            hide();
        }
    }

    private void hide() {
        h.removeCallbacks(poll);
        if (wm != null) {
            try { if (fx != null) wm.removeViewImmediate(fx); } catch (Throwable ignored) { }
            try { if (btn != null) wm.removeViewImmediate(btn); } catch (Throwable ignored) { }
        }
        fx = null;
        btn = null;
        visible = false;
        unlocking = false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (btn != null && !unlocking) {
            h.removeCallbacks(poll);
            h.post(poll);
        }
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        hide();
        try { unregisterReceiver(rc); } catch (Throwable ignored) { }
        try { ((DisplayManager) getSystemService(Context.DISPLAY_SERVICE)).unregisterDisplayListener(dl); } catch (Throwable ignored) { }
        super.onDestroy();
    }
}
