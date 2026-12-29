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

import static com.liskovsoft.smartyoutubetv2.common.utils.AmosUpdateActivity.CS;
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
            int status;
            InputStream stream;
            try {
                status = c.getResponseCode();
                stream = status == 200 ? c.getInputStream() : null;
            } catch (IOException | RuntimeException failure) {
                c.disconnect();
                throw failure;
            }
            if (status >= 300 && status < 400) {
                String location = c.getHeaderField("Location");
                c.disconnect();
                if (location == null) throw new IOException("Missing redirect");
                url = new URL(target, location).toString();
                continue;
            }
            if (status != 200) { c.disconnect(); throw new IOException("HTTP " + status); }
            return new FilterInputStream(stream) {
                @Override public void close() throws IOException {
                    try { super.close(); } finally { c.disconnect(); }
                }
            };
        }
        throw new IOException("Too many redirects");
    }

    private static volatile AmosUpdateActivity owner;

    static void cancel(AmosUpdateActivity activity) {
        if (owner == activity) owner = null;
    }

    static void check(AmosUpdateActivity activity) {
        if (!activity.active()) return;
        if (!BUSY.compareAndSet(false, true)) {
            activity.end(CS ? "Předchozí kontrola ještě běží" : "Previous check still running");
            return;
        }
        owner = activity;
        activity.showStatus(CS ? "Kontroluji aktualizace…" : "Checking for updates…", -1);
        new Thread(() -> {
            boolean handedOff = false;
            File apk = null;
            String result = CS ? "Aktualizace zrušena" : "Update cancelled";
            try {
                android.content.pm.PackageInfo installedInfo = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                String current = installedInfo.versionName;
                String[] abis = android.os.Build.VERSION.SDK_INT >= 21 ? android.os.Build.SUPPORTED_ABIS :
                        new String[]{android.os.Build.CPU_ABI, android.os.Build.CPU_ABI2};
                JSONArray releases;
                try (InputStream in = open(API); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    AmosRelease.copyMetadata(in, out, 8000000, () -> usable(activity));
                    releases = new JSONArray(out.toString("UTF-8"));
                }
                String best = current;
                long size = 0;
                String url = null, hash = null, tag = null, notes = "";
                for (int i = 0; i < releases.length(); i++) {
                    JSONObject r = releases.getJSONObject(i);
                    String t = r.optString("tag_name");
                    boolean beta = "eu.haamos.amostube.beta".equals(activity.getPackageName());
                    if (r.optBoolean("draft") || r.optBoolean("prerelease") != beta) continue;
                    if (!t.startsWith("v")) continue;
                    String candidate = t.substring(1);
                    if (!AmosRelease.newer(candidate, best, beta)) continue;
                    if (AmosRelease.code(r.optString("body")) <= installedInfo.versionCode) continue;
                    JSONArray assets = r.getJSONArray("assets");
                    int rank = Integer.MAX_VALUE;
                    for (int j = 0; j < assets.length(); j++) {
                        JSONObject a = assets.getJSONObject(j);
                        String name = a.optString("name");
                        int priority = AmosRelease.rank(name, candidate, abis);
                        if (priority < 0 || priority >= rank || a.optLong("size") <= 0 || a.optLong("size") > 100000000) continue;
                        String d = a.optString("digest");
                        String expected = BASE + t + "/" + name;
                        if (name.equals(a.optString("name")) && expected.equals(a.optString("browser_download_url"))
                                && d.matches("sha256:[0-9a-f]{64}")) {
                            rank = priority; best = candidate; url = expected; hash = d.substring(7); tag = t; notes = r.optString("body"); size = a.optLong("size");
                        }
                    }
                }
                if (url == null) {
                    result = CS ? "Žádná novější kompatibilní verze" : "No newer compatible version";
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
                if (!usable(activity)) return;
                if (activity.getCacheDir().getUsableSpace() < size + 1048576) {
                    result = CS ? "Nedostatek místa" : "Not enough space";
                    return;
                }
                notifyUser(activity, CS ? "Stahuji…" : "Downloading…");
                apk = File.createTempFile("amostube-update-", ".apk", activity.getCacheDir());
                try (InputStream in = open(url); FileOutputStream out = new FileOutputStream(apk)) {
                    AmosRelease.download(in, out, size, () -> usable(activity),
                            percent -> activity.runOnUiThread(() -> {
                                if (usable(activity)) activity.showStatus("AmosTube: " + percent + "%", percent);
                            }));
                }
                if (apk.length() != size || !usable(activity)) throw new IOException();
                notifyUser(activity, CS ? "Ověřuji APK…" : "Verifying APK…");
                if (!AmosUpdateVerifier.verify(activity, apk, best, AmosRelease.code(notes), hash)) throw new IOException("APK verification failed");
                final File verified = apk;
                final String version = best;
                final String digest = hash;
                final String title = tag;
                final String changes = notes.length() > 2000 ? notes.substring(0, 2000) : notes;
                final String installedName = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
                if (!confirm(activity, "AmosTube " + title,
                        (cs ? "Nainstalováno: " : "Installed: ") + installedName
                        + (cs ? "\nNová verze: " : "\nNew: ") + title + "\n\n" + changes
                        + (cs ? "\n\nPodpis a SHA-256 ověřeny" : "\n\nSHA-256 / signature OK"),
                        cs ? "Nainstalovat" : "Install", cs)) return;
                if (!AmosUpdateVerifier.verify(activity, verified, version, AmosRelease.code(notes), digest))
                    throw new IOException("APK verification failed");
                CountDownLatch launched = new CountDownLatch(1);
                AtomicBoolean installed = new AtomicBoolean();
                activity.runOnUiThread(() -> {
                    synchronized (installed) {
                        if (launched.getCount() == 0) return;
                        try {
                            if (usable(activity)) {
                                activity.launch(verified);
                                installed.set(true);
                            }
                        } catch (RuntimeException e) {
                            installed.set(false);
                        } finally { launched.countDown(); }
                    }
                });
                try { launched.await(15, TimeUnit.SECONDS); }
                finally {
                    synchronized (installed) {
                        launched.countDown();
                        handedOff = installed.get();
                        result = CS ? "Instalátor nelze otevřít" : "Cannot open installer";
                    }
                }
            } catch (Exception e) {
                if ("APK verification failed".equals(e.getMessage()))
                    result = CS ? "Ověření APK selhalo" : "APK verification failed";
                else if (String.valueOf(e.getMessage()).contains("ENOSPC"))
                    result = CS ? "Nedostatek místa" : "Not enough space";
                else result = CS ? "Aktualizace selhala. Zkontrolujte připojení." : "Update failed. Check your connection.";
            } finally {
                if (!handedOff && apk != null) apk.delete();
                final String message = result;
                final boolean finished = handedOff;
                activity.runOnUiThread(() -> {
                    if (!finished && usable(activity)) activity.end(message);
                    owner = null;
                    BUSY.set(false);
                });
            }
        }).start();
    }

    private static boolean usable(Activity a) {
        return owner == a && ((AmosUpdateActivity) a).active();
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
                notifyUser(a, CS ? "otevřete aplikaci a zopakujte kontrolu" : "reopen and retry");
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
                cancel.setOnClickListener(v -> dialog.dismiss());
                ok.setOnClickListener(v -> {
                    if (!expired.get()) accepted.set(true);
                    dialog.dismiss();
                });
                dialog.setContentView(panel);
                dialog.setCanceledOnTouchOutside(false);
                dialog.show();
                a.getApplication().registerActivityLifecycleCallbacks(lifecycle);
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
                notifyUser(a, CS ? "nelze zobrazit aktualizaci" : "cannot show update");
                close.run();
            }
        });
        try {
            if (!done.await(2, TimeUnit.MINUTES)) { notifyUser(a, CS ? "čas pro potvrzení vypršel" : "confirmation timed out"); return false; }
            return accepted.get() && !expired.get();
        } finally {
            expired.set(true);
            main.post(close);
        }
    }

    private static void notifyUser(Activity a, String message) {
        a.runOnUiThread(() -> {
            if (usable(a)) ((AmosUpdateActivity) a).showStatus(message, -1);

        });
    }

}
