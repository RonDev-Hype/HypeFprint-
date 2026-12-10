package com.hypefprint.app;

import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.InputStreamReader;

final class Sys {
    private static Boolean hyper;

    private Sys() {}

    static String prop(String key) {
        try {
            Process pr = Runtime.getRuntime().exec(new String[]{"getprop", key});
            BufferedReader br = new BufferedReader(new InputStreamReader(pr.getInputStream()));
            String s = br.readLine();
            br.close();
            return s == null ? "" : s.trim();
        } catch (Exception e) {
            return "";
        }
    }

    static boolean isHyperOS() {
        if (hyper == null) {
            hyper = !prop("ro.mi.os.version.name").isEmpty() || !prop("ro.mi.os.version.code").isEmpty();
        }
        return hyper;
    }

    static boolean accessOn(Context c) {
        try {
            String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (s == null || s.isEmpty()) return false;
            ComponentName me = new ComponentName(c, HypeService.class);
            for (String part : s.split(":")) {
                if (me.equals(ComponentName.unflattenFromString(part))) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** Needs WRITE_SECURE_SETTINGS (granted through Shizuku). */
    static void enableAccess(Context c) {
        String flat = new ComponentName(c, HypeService.class).flattenToString();
        String cur = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (cur == null || cur.isEmpty()) cur = flat;
        else if (!accessOn(c)) cur = cur + ":" + flat;
        Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, cur);
        Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
    }
}
