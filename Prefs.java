package com.hypefprint.app;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String K_ENABLED = "enabled";
    static final String K_Y = "y";               // 0..1000 (permille of screen height)
    static final String K_STYLE = "style";       // 0..9 built-in, 10 = imported photo
    static final String K_ANIM = "anim";         // index in FpAnims.all()
    static final String K_SIZE = "size";         // dp
    static final String K_OPACITY = "opacity";   // 30..100
    static final String K_HAPTIC = "haptic";
    static final String K_IDLE = "idle";
    static final String K_PASS = "pass";
    static final String K_ACCENT = "accent";
    static final String K_CUSTOM = "custom_anims";
    static final String K_OVERRIDE = "override_hyperos";

    static final String K_SHOW = "show_anim";
    static final String K_SFX = "sfx";           // -1 off, 0..9 built-in, 10 imported
    static final String K_HOLDFX = "hold_fx";    // true = button takes touches (blocks the real sensor)

    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("hype_prefs", Context.MODE_PRIVATE);
    }
}
