package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.app.Dialog;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.liskovsoft.sharedutils.helpers.Helpers;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class AmosGithubUpdater {
    private static final String API = "https://api.github.com/repos/AmosZamba/AmosTube/releases?per_page=100";
    private static final String BASE = "https://github.com/AmosZamba/AmosTube/releases/download/";
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private AmosGithubUpdater() {}

    private static InputStream open(String url) throws IOException {
        for (int i = 0; i < 6; i++) {
            URL target = new URL(url);
            String host = target.getHost();
            if (!"https".equals(target.getProtocol()) || target.getUserInfo() != null
                    || (target.getPort() != -1 && target.getPort() != 443)
                    || !("api.github.com".equals(host) || "github.com".equals(host)
                    || "release-assets.githubusercontent.com".equals(host)
                    || "objects.githubusercontent.com".equals(host))) throw new IOException("Untrusted URL");
            HttpURLConnection c = (HttpURLConnection) target.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "AmosTube-Beta");
            c.setRequestProperty("Cache-Control", "no-cache");
            int status = c.getResponseCode();
            if (status >= 300 && status < 400) {
                String location = c.getHeaderField("Location");
                c.disconnect();
                if (location == null) throw new IOException("Missing redirect");
                url = new URL(target, location).toString();
                continue;
            }
            if (status != 200) { c.disconnect(); throw new IOException("HTTP " + status); }
            return new FilterInputStream(c.getInputStream()) {
                @Override public void close() throws IOException {
                    try { super.close(); } finally { c.disconnect(); }
                }
            };
        }
        throw new IOException("Too many redirects");
    }

    public static void check(Activity activity) {
        if (!BUSY.compareAndSet(false, true)) { notifyUser(activity, "AmosTube: kontrola již probíhá"); return; }
        notifyUser(activity, "AmosTube: kontroluji aktualizace…");
        new Thread(() -> {
            boolean handedOff = false;
            File apk = null;
            try {
                int current = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionCode;
                JSONArray releases;
                try (InputStream in = open(API); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    copy(in, out, 8000000);
                    releases = new JSONArray(out.toString("UTF-8"));
                }
                int best = current;
                long size = 0;
                String url = null, hash = null, tag = null, notes = "";
                for (int i = 0; i < releases.length(); i++) {
                    JSONObject r = releases.getJSONObject(i);
                    String t = r.optString("tag_name");
                    boolean beta = "eu.haamos.amostube.beta".equals(activity.getPackageName());
                    if (r.optBoolean("draft") || r.optBoolean("prerelease") != beta) continue;
                    int candidate;
                    if (beta) {
                        if (!t.matches("v1\\.1\\.0-beta\\.[0-9]{1,5}")) continue;
                        int n = Integer.parseInt(t.substring(t.lastIndexOf('.') + 1));
                        if (n < 4) continue;
                        candidate = 2485 + n;
                    } else {
                        if (!t.matches("v1\\.1\\.[0-9]{1,3}")) continue;
                        candidate = 2494 + Integer.parseInt(t.substring(t.lastIndexOf('.') + 1));
                    }
                    if (candidate <= best) continue;
                    String name = "AmosTube-" + t.substring(1) + "-arm64-v8a.apk";
                    JSONArray assets = r.getJSONArray("assets");
                    for (int j = 0; j < assets.length(); j++) {
                        JSONObject a = assets.getJSONObject(j);
                        String d = a.optString("digest");
                        String expected = BASE + t + "/" + name;
                        if (name.equals(a.optString("name")) && expected.equals(a.optString("browser_download_url"))
                                && d.matches("sha256:[0-9a-f]{64}")) {
                            best = candidate; url = expected; hash = d.substring(7); tag = t; notes = r.optString("body"); size = a.optLong("size");
                        }
                    }
                }
                if (url == null) {
                    notifyUser(activity, "AmosTube: žádná novější verze");
                    return;
                }
                final boolean cs = "cs".equals(java.util.Locale.getDefault().getLanguage());
                final String offer = tag + "\n\n" + (notes.length() > 2000 ? notes.substring(0, 2000) : notes);
                if (!confirm(activity, cs ? "Nová aktualizace" : "New update", offer,
                        cs ? "Stáhnout" : "Download", cs)) return;
                File[] stale = activity.getCacheDir().listFiles((dir, name) ->
                        name.startsWith("amostube-update-") && name.endsWith(".apk"));
                if (stale != null) {
                    for (File file : stale) {
                        if (System.currentTimeMillis() - file.lastModified() > 86400000L) file.delete();
                    }
                }
                notifyUser(activity, "AmosTube: stahuji aktualizaci…");
                apk = File.createTempFile("amostube-update-", ".apk", activity.getCacheDir());
                try (InputStream in = open(url); FileOutputStream out = new FileOutputStream(apk)) {
                    byte[] buffer = new byte[65536];
                    long total = 0;
                    int n, last = -10;
                    while ((n = in.read(buffer)) != -1) {
                        if (!usable(activity)) throw new IOException("Update cancelled");
                        total += n;
                        if (total > 100000000) throw new IOException("Size limit");
                        out.write(buffer, 0, n);
                        if (size > 0) {
                            int percent = (int) Math.min(100, total * 100 / size);
                            if (percent >= last + 1) {
                                last = percent;
                                activity.runOnUiThread(() -> {
                                    if (activity instanceof AmosUpdateActivity) ((AmosUpdateActivity) activity).showStatus("AmosTube: " + percent + "%", percent);
                                });
                            }
                        }
                    }
                }
                if (!AmosUpdateVerifier.verify(activity, apk, best, hash)) throw new IOException("APK verification failed");
                final File verified = apk;
                final int version = best;
                final String digest = hash;
                final String title = tag;
                final String changes = notes.length() > 2000 ? notes.substring(0, 2000) : notes;
                final String installedName = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
                if (!confirm(activity, "AmosTube " + title,
                        (cs ? "Nainstalováno: " : "Installed: ") + installedName
                        + (cs ? "\nNová verze: " : "\nNew: ") + title + "\n\n" + changes
                        + (cs ? "\n\nPodpis a SHA-256 ověřeny" : "\n\nSHA-256 / signature OK"),
                        cs ? "Nainstalovat" : "Install", cs)) return;
                if (!AmosUpdateVerifier.verify(activity, verified, version, digest))
                    throw new IOException("APK verification failed");
                CountDownLatch launched = new CountDownLatch(1);
                AtomicBoolean installed = new AtomicBoolean();
                activity.runOnUiThread(() -> {
                    synchronized (installed) {
                        if (launched.getCount() == 0) return;
                        try {
                            if (usable(activity)) {
                                Helpers.installPackage(activity, verified.getAbsolutePath());
                                installed.set(true);
                            }
                        } catch (RuntimeException e) {
                            notifyUser(activity, "APK installation failed");
                        } finally { launched.countDown(); }
                    }
                });
                try { launched.await(15, TimeUnit.SECONDS); }
                finally {
                    synchronized (installed) {
                        launched.countDown();
                        handedOff = installed.get();
                        if (!handedOff) notifyUser(activity, "AmosTube: instalace nebyla spuštěna, zkuste kontrolu znovu");
                    }
                }
            } catch (Exception e) {
                android.util.Log.w("AmosUpdater", "Update failed", e);
                if (apk != null) apk.delete();
                notifyUser(activity, "AmosTube: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            } finally { if (!handedOff && apk != null) apk.delete(); BUSY.set(false); }
        }).start();
    }

    private static boolean usable(Activity a) {
        return !a.isFinishing() && (android.os.Build.VERSION.SDK_INT < 17 || !a.isDestroyed());
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }

    private static boolean confirm(Activity a, String title, String message, String positive, boolean cs)
            throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean accepted = new AtomicBoolean();
        AtomicBoolean expired = new AtomicBoolean();
        Handler main = new Handler(Looper.getMainLooper());
        final Dialog[] active = new Dialog[1];
        Runnable close = () -> {
            expired.set(true);
            if (active[0] != null) active[0].dismiss();
            done.countDown();
        };
        main.post(() -> {
            if (expired.get() || !usable(a)) {
                notifyUser(a, "AmosTube: otevřete aplikaci a zopakujte kontrolu");
                done.countDown(); return;
            }
            try {
                Dialog dialog = new Dialog(a, android.R.style.Theme_Holo_Dialog_NoActionBar);
                active[0] = dialog;
                dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
                LinearLayout panel = new LinearLayout(a);
                panel.setOrientation(LinearLayout.VERTICAL);
                panel.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
                panel.setBackgroundColor(0xff202124);
                TextView heading = new TextView(a);
                heading.setText(title);
                heading.setTextColor(0xffffffff);
                heading.setTextSize(20);
                panel.addView(heading);
                ScrollView scroll = new ScrollView(a);
                TextView body = new TextView(a);
                body.setText(message);
                body.setTextColor(0xffeeeeee);
                body.setTextSize(16);
                body.setPadding(0, dp(a, 8), 0, dp(a, 8));
                scroll.addView(body);
                panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
                LinearLayout buttons = new LinearLayout(a);
                Button cancel = new Button(a);
                cancel.setText(cs ? "Zrušit" : "Cancel");
                Button ok = new Button(a);
                ok.setText(positive);
                buttons.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1));
                buttons.addView(ok, new LinearLayout.LayoutParams(0, -2, 1));
                panel.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
                Application.ActivityLifecycleCallbacks lifecycle = new Application.ActivityLifecycleCallbacks() {
                    public void onActivityCreated(Activity x, Bundle b) {}
                    public void onActivityStarted(Activity x) {}
                    public void onActivityResumed(Activity x) {}
                    public void onActivityPaused(Activity x) { if (x == a) close.run(); }
                    public void onActivityStopped(Activity x) { if (x == a) close.run(); }
                    public void onActivitySaveInstanceState(Activity x, Bundle b) {}
                    public void onActivityDestroyed(Activity x) { if (x == a) close.run(); }
                };
                dialog.setOnDismissListener(d -> {
                    a.getApplication().unregisterActivityLifecycleCallbacks(lifecycle);
                    active[0] = null;
                    done.countDown();
                });
                a.getApplication().registerActivityLifecycleCallbacks(lifecycle);
                cancel.setOnClickListener(v -> dialog.dismiss());
                ok.setOnClickListener(v -> {
                    if (!expired.get()) accepted.set(true);
                    dialog.dismiss();
                });
                dialog.setContentView(panel);
                dialog.setCanceledOnTouchOutside(false);
                dialog.show();
                Window window = dialog.getWindow();
                if (window != null) {
                    window.setGravity(Gravity.CENTER);
                    Runnable resize = () -> {
                        android.graphics.Rect bounds = new android.graphics.Rect();
                        a.getWindow().getDecorView().getWindowVisibleDisplayFrame(bounds);
                        window.setLayout(Math.min(dp(a, 560), Math.max(dp(a, 200), bounds.width() - dp(a, 24))),
                                Math.min(dp(a, 440), Math.max(dp(a, 120), bounds.height() - dp(a, 24))));
                    };
                    resize.run();
                    panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
                        if (dialog.isShowing() && (r-l != or-ol || b-t != ob-ot)) resize.run();
                    });
                }
                ok.requestFocus();
            } catch (RuntimeException e) {
                android.util.Log.w("AmosUpdater", "Update dialog failed", e);
                notifyUser(a, "AmosTube: nelze zobrazit aktualizaci");
                close.run();
            }
        });
        try {
            if (!done.await(2, TimeUnit.MINUTES)) { notifyUser(a, "AmosTube: čas pro potvrzení vypršel"); return false; }
            return accepted.get() && !expired.get();
        } finally {
            expired.set(true);
            main.post(close);
        }
    }

    private static void notifyUser(Activity a, String message) {
        a.runOnUiThread(() -> {
            if (a instanceof AmosUpdateActivity) ((AmosUpdateActivity) a).showStatus(message, -1);
            else Toast.makeText(a, message, Toast.LENGTH_LONG).show();
        });
    }

    private static void copy(InputStream in, OutputStream out, long limit) throws IOException {
        byte[] b = new byte[65536]; long total = 0; int n;
        while ((n = in.read(b)) != -1) {
            total += n;
            if (total > limit) throw new IOException("Size limit");
            out.write(b, 0, n);
        }
    }
}
