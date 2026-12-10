package com.hypefprint.app;

import android.animation.ArgbEvaluator;
import android.animation.LayoutTransition;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQ_IMG = 77, REQ_SFX = 78;
    private LinearLayout showRow, sfxRow;

    private SharedPreferences sp;
    private LinearLayout col, setupCard, styleRow, animRow;
    private SwitchView master;
    private TextView heroStatus, stHyper, stShizuku, stAccess, stBio, yVal, fpStatus;
    private GradientDrawable heroBg;
    private int[] heroColors = {Ui.CARD2, Ui.CARD};
    private final ArgbEvaluator ev = new ArgbEvaluator();
    private FrameLayout previewHolder;
    private FpView preview;

    private final Shizuku.OnRequestPermissionResultListener permL = new Shizuku.OnRequestPermissionResultListener() {
        @Override public void onRequestPermissionResult(int requestCode, final int grantResult) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    refresh();
                    if (grantResult == PackageManager.PERMISSION_GRANTED) runSetup();
                }
            });
        }
    };
    private final Shizuku.OnBinderReceivedListener binderL = new Shizuku.OnBinderReceivedListener() {
        @Override public void onBinderReceived() { runOnUiThread(new Runnable() { @Override public void run() { refresh(); } }); }
    };
    private final Shizuku.OnBinderDeadListener deadL = new Shizuku.OnBinderDeadListener() {
        @Override public void onBinderDead() { runOnUiThread(new Runnable() { @Override public void run() { refresh(); } }); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = Prefs.sp(this);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);

        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF1C0B3A, Ui.BG, Ui.BG}));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pd = Ui.dp(this, 16);
        col.setPadding(pd, Ui.dp(this, 10), pd, Ui.dp(this, 28));
        LayoutTransition lt = new LayoutTransition();
        lt.enableTransitionType(LayoutTransition.CHANGING);
        col.setLayoutTransition(lt);
        sv.addView(col, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        setContentView(root);

        header();
        if (!Sys.isHyperOS() && !sp.getBoolean(Prefs.K_OVERRIDE, false)) {
            gate();
            intro();
            return;
        }
        hero();
        setupCard();
        previewCard();
        positionCard();
        stylesCard();
        animsCard();
        showCard();
        sfxCard();
        fingerCard();
        moreCard();
        privacyCard();
        intro();
        try {
            Shizuku.addBinderReceivedListener(binderL);
            Shizuku.addBinderDeadListener(deadL);
            Shizuku.addRequestPermissionResultListener(permL);
        } catch (Throwable ignored) { }
    }

    @Override protected void onDestroy() {
        try {
            Shizuku.removeBinderReceivedListener(binderL);
            Shizuku.removeBinderDeadListener(deadL);
            Shizuku.removeRequestPermissionResultListener(permL);
        } catch (Throwable ignored) { }
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        if (stHyper == null) return;
        refresh();
        fillAnims();
        updatePreview();
    }

    private int accent() { return sp.getInt(Prefs.K_ACCENT, Ui.ACC); }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    // ---------------------------------------------------------------- sections

    private void header() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 18));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setBackground(Ui.box(this, Ui.CARD, 16));
        logo.setClipToOutline(true);
        int s = Ui.dp(this, 64);
        row.addView(logo, new LinearLayout.LayoutParams(s, s));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(Ui.dp(this, 14), 0, 0, 0);
        t.addView(Ui.tv(this, "HypeFprint", 26, Ui.TXT, true));
        t.addView(Ui.tv(this, "Hype fingerprint for HyperOS", 13, Ui.SUB, false));
        row.addView(t);
        col.addView(row);
    }

    private void gate() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Made for HyperOS"));
        c.addView(Ui.sub(this, "HypeFprint only works on Xiaomi, Redmi and POCO phones running HyperOS. "
                + "This phone does not look like one."));
        TextView go = Ui.pill(this, "I am on HyperOS, continue", true);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sp.edit().putBoolean(Prefs.K_OVERRIDE, true).apply();
                recreate();
            }
        });
        c.addView(go);
        col.addView(c);
    }

    private void hero() {
        LinearLayout c = Ui.card(this);
        heroBg = Ui.box(this, Ui.CARD2, 28);
        heroBg.setOrientation(GradientDrawable.Orientation.TL_BR);
        heroBg.setColors(heroColors);
        c.setBackground(heroBg);
        int pp = Ui.dp(this, 22);
        c.setPadding(pp, pp, pp, pp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Ui.tv(this, "Hype Fingerprint", 21, Ui.TXT, true));
        heroStatus = Ui.tv(this, "", 13, 0xCCFFFFFF, false);
        heroStatus.setPadding(0, Ui.dp(this, 4), 0, 0);
        tx.addView(heroStatus);
        row.addView(tx, new LinearLayout.LayoutParams(0, Ui.WRAP, 1f));
        master = new SwitchView(this);
        master.setChecked(sp.getBoolean(Prefs.K_ENABLED, false), false);
        master.setOnChange(new SwitchView.OnChange() {
            @Override public void on(boolean v) {
                sp.edit().putBoolean(Prefs.K_ENABLED, v).apply();
                heroApply(v, true);
                if (v && !Sys.accessOn(MainActivity.this)) toast("Finish the setup below to show it on the lock screen.");
            }
        });
        row.addView(master);
        c.addView(row);
        col.addView(c);
        heroApply(master.isChecked(), false);
    }

    private void heroApply(boolean on, boolean anim) {
        heroStatus.setText(on ? "Active. Shows on your lock screen." : "Turned off");
        final int[] to = on ? new int[]{0xFF7B2FF7, 0xFFC04BFF} : new int[]{Ui.CARD2, Ui.CARD};
        if (!anim) { heroColors = to; heroBg.setColors(to); return; }
        final int[] from = heroColors;
        heroColors = to;
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(450);
        va.setInterpolator(new DecelerateInterpolator());
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                float f = (float) a.getAnimatedValue();
                heroBg.setColors(new int[]{(Integer) ev.evaluate(f, from[0], to[0]),
                        (Integer) ev.evaluate(f, from[1], to[1])});
            }
        });
        va.start();
    }

    private TextView statusRow(LinearLayout parent, String label) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        r.addView(Ui.tv(this, label, 15, Ui.TXT, false), new LinearLayout.LayoutParams(0, Ui.WRAP, 1f));
        TextView v = Ui.tv(this, "", 14, Ui.SUB, true);
        r.addView(v);
        parent.addView(r);
        return v;
    }

    private void setupCard() {
        setupCard = Ui.card(this);
        setupCard.addView(Ui.h(this, "Setup"));
        setupCard.addView(Ui.sub(this, "Shizuku lets HypeFprint switch itself on. No root needed."));
        stHyper = statusRow(setupCard, "HyperOS");
        stShizuku = statusRow(setupCard, "Shizuku");
        stAccess = statusRow(setupCard, "Lock screen service");
        stBio = statusRow(setupCard, "Fingerprint");

        TextView one = Ui.pill(this, "One-tap setup", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        lp.topMargin = Ui.dp(this, 12);
        one.setLayoutParams(lp);
        one.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doSetup(); }
        });
        setupCard.addView(one);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP);
        rl.topMargin = Ui.dp(this, 8);
        row.setLayoutParams(rl);
        TextView shz = Ui.pill(this, "Open Shizuku", false);
        shz.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openShizuku(); }
        });
        TextView acc = Ui.pill(this, "Accessibility", false);
        acc.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        row.addView(shz, Ui.weight(Ui.dp(this, 0)));
        row.addView(acc, Ui.weight(Ui.dp(this, 0)));
        ((LinearLayout.LayoutParams) acc.getLayoutParams()).leftMargin = Ui.dp(this, 8);
        setupCard.addView(row);
        col.addView(setupCard);
    }

    private void previewCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Preview"));
        c.addView(Ui.sub(this, "Press and hold the button to see your animation."));
        previewHolder = new FrameLayout(this);
        preview = new FpView(this);
        previewHolder.addView(preview, new FrameLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 200), Gravity.CENTER));
        c.addView(previewHolder, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        col.addView(c);
        updatePreview();
    }

    private void updatePreview() {
        if (preview == null) return;
        float den = getResources().getDisplayMetrics().density;
        int diam = Math.round(sp.getInt(Prefs.K_SIZE, 64) * den);
        int box = Math.round(diam * FpView.BOX);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(box, box, Gravity.CENTER);
        preview.setLayoutParams(lp);
        preview.configure(FpView.BOTH, sp.getInt(Prefs.K_STYLE, 0),
                FpAnims.get(this, sp.getInt(Prefs.K_ANIM, 0)), accent(), diam,
                sp.getInt(Prefs.K_OPACITY, 100) / 100f, false, sp.getBoolean(Prefs.K_HAPTIC, true));
    }

    private void positionCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Button height (Y)"));
        c.addView(Ui.sub(this, "Move the button up or down to match your in-display sensor."));
        yVal = Ui.tv(this, "", 15, Ui.ACC2, true);
        c.addView(yVal);
        yVal.setText(yText(sp.getInt(Prefs.K_Y, 820)));
        c.addView(Ui.slider(this, 0, 1000, sp.getInt(Prefs.K_Y, 820), new Ui.IntCb() {
            @Override public void on(int v) {
                sp.edit().putInt(Prefs.K_Y, v).apply();
                yVal.setText(yText(v));
            }
        }));
        col.addView(c);
    }

    private String yText(int v) { return String.format(java.util.Locale.US, "%.1f%% from top", v / 10f); }

    private void stylesCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Button style"));
        c.addView(Ui.sub(this, "20 styles, or import your own photo."));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(styleRow);
        c.addView(hs);
        col.addView(c);
        fillStyles();
    }

    private void fillStyles() {
        styleRow.removeAllViews();
        for (int i = 0; i < FpStyles.NAMES.length; i++) styleRow.addView(styleTile(i));
        if (FpView.hasCustom(this)) styleRow.addView(styleTile(FpStyles.CUSTOM));
        int s = Ui.dp(this, 78);
        TextView add = Ui.tv(this, "+\nPhoto", 13, Ui.ACC2, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.box(this, 0x22C04BFF, 18));
        add.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        Ui.pressFx(add);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                startActivityForResult(i, REQ_IMG);
            }
        });
        styleRow.addView(add);
    }

    private View styleTile(final int idx) {
        int s = Ui.dp(this, 78);
        FrameLayout f = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.rightMargin = Ui.dp(this, 10);
        f.setLayoutParams(lp);
        GradientDrawable g = Ui.box(this, Ui.CARD2, 18);
        if (sp.getInt(Prefs.K_STYLE, 0) == idx) g.setStroke(Ui.dp(this, 2), Ui.ACC2);
        f.setBackground(g);
        FpView v = new FpView(this);
        v.setInteractive(false);
        v.configure(FpView.BUTTON, idx, null, accent(), Ui.dp(this, 52), 1f, false, false);
        f.addView(v, new FrameLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52), Gravity.CENTER));
        Ui.pressFx(f);
        f.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                sp.edit().putInt(Prefs.K_STYLE, idx).apply();
                fillStyles();
                updatePreview();
            }
        });
        return f;
    }

    private void animsCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Hold animation"));
        c.addView(Ui.sub(this, "Plays when you hold the button. Make your own in the Studio."));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        animRow = new LinearLayout(this);
        animRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(animRow);
        c.addView(hs);
        col.addView(c);
        fillAnims();
    }

    private void fillAnims() {
        if (animRow == null) return;
        animRow.removeAllViews();
        List<FpAnims.Spec> all = FpAnims.all(this);
        int sel = sp.getInt(Prefs.K_ANIM, 0);
        if (sel >= all.size()) { sel = 0; sp.edit().putInt(Prefs.K_ANIM, 0).apply(); }
        for (int i = 0; i < all.size(); i++) {
            final int idx = i;
            FpAnims.Spec s = all.get(i);
            TextView t = Ui.tv(this, s.name, 14, Ui.TXT, true);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
            GradientDrawable bg = Ui.box(this, Ui.CARD2, 16);
            if (i == sel) bg.setStroke(Ui.dp(this, 2), Ui.ACC2);
            t.setBackground(bg);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(s.color);
            dot.setSize(Ui.dp(this, 12), Ui.dp(this, 12));
            t.setCompoundDrawablesWithIntrinsicBounds(dot, null, null, null);
            t.setCompoundDrawablePadding(Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.rightMargin = Ui.dp(this, 10);
            t.setLayoutParams(lp);
            Ui.pressFx(t);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putInt(Prefs.K_ANIM, idx).apply();
                    fillAnims();
                    updatePreview();
                    preview.pulse(1100);
                }
            });
            animRow.addView(t);
        }
        TextView add = Ui.tv(this, "+ Create", 14, Ui.ACC2, true);
        add.setGravity(Gravity.CENTER);
        add.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        add.setBackground(Ui.box(this, 0x22C04BFF, 16));
        Ui.pressFx(add);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, StudioActivity.class)); }
        });
        animRow.addView(add);
    }

    private void showCard() {
        showRow = chipCard("Show animation", "How the button appears. Tap to preview.");
        fillShow();
    }

    private void sfxCard() {
        sfxRow = chipCard("Sound effects", "Plays on unlock. 10 built in, or import your own short sound.");
        fillSfx();
    }

    private LinearLayout chipCard(String title, String desc) {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, title));
        c.addView(Ui.sub(this, desc));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        hs.addView(row);
        c.addView(hs);
        col.addView(c);
        return row;
    }

    private void chip(LinearLayout row, String name, boolean sel, View.OnClickListener l) {
        TextView t = Ui.pill(this, name, sel);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        lp.rightMargin = Ui.dp(this, 8);
        t.setOnClickListener(l);
        row.addView(t, lp);
    }

    private void fillShow() {
        showRow.removeAllViews();
        for (int i = 0; i < FpView.SHOW_NAMES.length; i++) {
            final int idx = i;
            chip(showRow, FpView.SHOW_NAMES[i], sp.getInt(Prefs.K_SHOW, 0) == i, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putInt(Prefs.K_SHOW, idx).apply();
                    fillShow();
                    preview.appear(idx);
                }
            });
        }
    }

    private void fillSfx() {
        sfxRow.removeAllViews();
        int sel = sp.getInt(Prefs.K_SFX, 0);
        for (int i = -1; i <= Sfx.CUSTOM; i++) {
            final int idx = i;
            if (i == Sfx.CUSTOM && !Sfx.custom(this).exists()) continue;
            String name = i < 0 ? "Off" : i == Sfx.CUSTOM ? "My sound" : Sfx.NAMES[i];
            chip(sfxRow, name, sel == i, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putInt(Prefs.K_SFX, idx).apply();
                    fillSfx();
                    Sfx.preview(MainActivity.this);
                }
            });
        }
        chip(sfxRow, "+ Import", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("audio/*");
                startActivityForResult(i, REQ_SFX);
            }
        });
    }

    private void fingerCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Fingerprint"));
        fpStatus = Ui.sub(this, "");
        c.addView(fpStatus);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView scan = Ui.pill(this, "Test scanner", true);
        scan.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startScan(); }
        });
        TextView st = Ui.pill(this, "System settings", false);
        st.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)); }
                catch (Exception e) { toast("Could not open settings"); }
            }
        });
        row.addView(scan, Ui.weight(0));
        row.addView(st, Ui.weight(0));
        ((LinearLayout.LayoutParams) st.getLayoutParams()).leftMargin = Ui.dp(this, 8);
        c.addView(row);
        col.addView(c);
    }

    private int bioStatus() {
        try {
            BiometricManager bm = getSystemService(BiometricManager.class);
            return bm == null ? -1 : bm.canAuthenticate();
        } catch (Throwable t) {
            return -1;
        }
    }

    @SuppressWarnings("deprecation")
    private void startScan() {
        ((ScrollView) col.getParent()).smoothScrollTo(0, ((View) previewHolder.getParent()).getTop());
        if (bioStatus() != BiometricManager.BIOMETRIC_SUCCESS) {
            toast("Add a fingerprint in the system settings first.");
            return;
        }
        try {
            CancellationSignal cs = new CancellationSignal();
            BiometricPrompt bp = new BiometricPrompt.Builder(this)
                    .setTitle("Hold your thumb to the screen")
                    .setSubtitle("The system checks your finger. HypeFprint never sees it.")
                    .setNegativeButton("Cancel", getMainExecutor(), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) { }
                    })
                    .build();
            bp.authenticate(cs, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                    preview.result(1);
                }
                @Override public void onAuthenticationFailed() { preview.result(2); }
                @Override public void onAuthenticationError(int code, CharSequence msg) {
                    if (code != 10 && code != 5) {
                        preview.result(3);
                        toast(String.valueOf(msg));
                    }
                }
            });
        } catch (Throwable t) {
            toast("Fingerprint scan not available here");
        }
    }

    private void moreCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "More settings"));
        c.addView(Ui.sub(this, "Button size"));
        c.addView(Ui.slider(this, 40, 96, sp.getInt(Prefs.K_SIZE, 64), new Ui.IntCb() {
            @Override public void on(int v) { sp.edit().putInt(Prefs.K_SIZE, v).apply(); updatePreview(); }
        }));
        c.addView(Ui.sub(this, "Button opacity"));
        c.addView(Ui.slider(this, 30, 100, sp.getInt(Prefs.K_OPACITY, 100), new Ui.IntCb() {
            @Override public void on(int v) { sp.edit().putInt(Prefs.K_OPACITY, v).apply(); updatePreview(); }
        }));
        c.addView(Ui.sub(this, "Accent colour"));
        LinearLayout sw = new LinearLayout(this);
        sw.setOrientation(LinearLayout.HORIZONTAL);
        int[] cols = {0xFF8A3FFC, 0xFFC04BFF, 0xFFFF4DDA, 0xFF40E0FF, 0xFF3DDC97, 0xFFFFB020, 0xFFFF5C7A};
        for (final int col1 : cols) {
            View v = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(col1);
            if (accent() == col1) g.setStroke(Ui.dp(this, 3), 0xFFFFFFFF);
            v.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34));
            lp.rightMargin = Ui.dp(this, 10);
            v.setLayoutParams(lp);
            Ui.pressFx(v);
            v.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    sp.edit().putInt(Prefs.K_ACCENT, col1).apply();
                    recreate();
                }
            });
            sw.addView(v);
        }
        c.addView(sw);
        c.addView(switchRow("Haptic feedback", "Small buzz when you hold the button.", Prefs.K_HAPTIC, true));
        c.addView(switchRow("Idle breathing", "Button gently pulses. Uses a little more battery.", Prefs.K_IDLE, false));
        c.addView(switchRow("Hold effect mode", "Plays your hold animation, but the button blocks the real sensor. Keep OFF to unlock with your finger.", Prefs.K_HOLDFX, false));
        col.addView(c);
    }

    private View switchRow(String title, String desc, final String key, boolean def) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 14), 0, 0);
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(Ui.tv(this, title, 15, Ui.TXT, true));
        t.addView(Ui.tv(this, desc, 12, Ui.SUB, false));
        r.addView(t, new LinearLayout.LayoutParams(0, Ui.WRAP, 1f));
        SwitchView s = new SwitchView(this);
        s.setChecked(sp.getBoolean(key, def), false);
        s.setOnChange(new SwitchView.OnChange() {
            @Override public void on(boolean v) { sp.edit().putBoolean(key, v).apply(); updatePreview(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        lp.leftMargin = Ui.dp(this, 12);
        r.addView(s, lp);
        return r;
    }

    private void privacyCard() {
        LinearLayout c = Ui.card(this);
        c.addView(Ui.h(this, "Privacy"));
        c.addView(Ui.sub(this, "HypeFprint does not steal or collect your info. The app has no internet permission, "
                + "so nothing can leave your phone. Your real fingerprint is checked only by the system. "
                + "While locked, the service checks for the PIN, pattern or password screen to hide the button. Nothing is stored."));
        c.addView(Ui.tv(this, "HypeFprint 2.0", 12, Ui.SUB, false));
        col.addView(c);
    }

    // ---------------------------------------------------------------- status / actions

    private void setStatus(TextView t, String s, boolean ok) {
        t.setText(s);
        t.setTextColor(ok ? Ui.OK : Ui.BAD);
    }

    private void refresh() {
        if (stHyper == null) return;
        setStatus(stHyper, Sys.isHyperOS() ? "Detected" : "Not detected", Sys.isHyperOS());
        boolean inst = ShizukuHelper.installed(this), run = ShizukuHelper.running();
        boolean gr = run && ShizukuHelper.granted();
        setStatus(stShizuku, !inst ? "Not installed" : !run ? "Not running" : !gr ? "Tap One-tap setup" : "Ready", gr);
        boolean acc = Sys.accessOn(this);
        setStatus(stAccess, acc ? "On" : "Off", acc);
        int bs = bioStatus();
        boolean bio = bs == BiometricManager.BIOMETRIC_SUCCESS;
        setStatus(stBio, bio ? "Enrolled" : "Not set up", bio);
        fpStatus.setText(bio ? "Your system fingerprint is set up and ready."
                : "No fingerprint found. Add one in the system settings.");
        setupCard.setVisibility(acc ? View.GONE : View.VISIBLE);
    }

    private void openShizuku() {
        Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        try {
            if (i == null) i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"));
            startActivity(i);
        } catch (Exception e) {
            toast("Install Shizuku first");
        }
    }

    private void doSetup() {
        if (!ShizukuHelper.installed(this)) { toast("Install Shizuku first."); openShizuku(); return; }
        if (!ShizukuHelper.running()) { toast("Start Shizuku first, then tap again."); openShizuku(); return; }
        if (!ShizukuHelper.granted()) { ShizukuHelper.request(); return; }
        runSetup();
    }

    private void runSetup() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = ShizukuHelper.setup(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override public void run() { toast(res); refresh(); }
                });
            }
        }).start();
    }

    private void intro() {
        for (int i = 0; i < col.getChildCount(); i++) {
            View v = col.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(Ui.dp(this, 26));
            v.animate().alpha(1f).translationY(0f).setStartDelay(i * 55L).setDuration(420)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    // ---------------------------------------------------------------- photo import

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_SFX && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) {
                    bytes.write(buf, 0, n);
                    if (bytes.size() > 2000000) { in.close(); toast("Pick a sound under 2 MB"); return; }
                }
                in.close();
                FileOutputStream fo = new FileOutputStream(Sfx.custom(this));
                bytes.writeTo(fo);
                fo.close();
                sp.edit().putInt(Prefs.K_SFX, Sfx.CUSTOM).apply();
                fillSfx();
                Sfx.preview(this);
            } catch (Throwable t) {
                toast("Could not import that sound");
            }
            return;
        }
        if (req != REQ_IMG || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri uri = data.getData();
            InputStream in = getContentResolver().openInputStream(uri);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int ss = 1;
            while (o.outWidth / ss > 1024 || o.outHeight / ss > 1024) ss *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = ss;
            in = getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            int s = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - s) / 2, (b.getHeight() - s) / 2, s, s);
            Bitmap out = Bitmap.createScaledBitmap(sq, 320, 320, true);
            FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "custom_btn.png"));
            out.compress(Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            sp.edit().putInt(Prefs.K_STYLE, FpStyles.CUSTOM).apply();
            fillStyles();
            updatePreview();
            toast("Photo imported as your button");
        } catch (Throwable t) {
            toast("Could not import that photo");
        }
    }
}
