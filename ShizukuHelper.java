package com.hypefprint.app;

import android.content.Context;
import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

final class ShizukuHelper {
    static final int REQ = 4242;

    private ShizukuHelper() {}

    static boolean installed(Context c) {
        try {
            c.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean running() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    static boolean granted() {
        try { return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable t) { return false; }
    }

    static void request() {
        try { Shizuku.requestPermission(REQ); } catch (Throwable ignored) { }
    }

    /** Runs a shell command with Shizuku (shell uid, no root). */
    static String sh(String cmd) {
        try {
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process pr = (Process) m.invoke(null, new Object[]{new String[]{"sh", "-c", cmd + " 2>&1"}, null, null});
            BufferedReader br = new BufferedReader(new InputStreamReader(pr.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            pr.waitFor();
            return sb.toString().trim();
        } catch (Throwable t) {
            return "ERR " + t;
        }
    }

    /** One-tap setup: grant secure-settings permission, keep alive, enable the lock screen service. */
    static String setup(Context c) {
        String pkg = c.getPackageName();
        String r = sh("pm grant " + pkg + " android.permission.WRITE_SECURE_SETTINGS");
        sh("dumpsys deviceidle whitelist +" + pkg);
        sh("cmd appops set " + pkg + " RUN_IN_BACKGROUND allow");
        sh("cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow");
        try {
            Sys.enableAccess(c);
            return "Done. HypeFprint is ready.";
        } catch (SecurityException e) {
            return "Permission grant failed: " + r;
        } catch (Throwable t) {
            return "Setup error: " + t.getMessage();
        }
    }
}
