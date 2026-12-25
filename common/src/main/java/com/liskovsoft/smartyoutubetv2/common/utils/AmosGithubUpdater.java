package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;
import com.liskovsoft.sharedutils.helpers.Helpers;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AmosGithubUpdater {
    private static final String API = "https://api.github.com/repos/AmosZamba/AmosTube/releases?per_page=100";
    private static final String BASE = "https://github.com/AmosZamba/AmosTube/releases/download/";
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private AmosGithubUpdater() {}

    private static InputStream open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "AmosTube-Beta");
        return c.getInputStream();
    }

    public static void check(Activity activity) {
        if (!BUSY.compareAndSet(false, true)) return;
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
                String url = null, hash = null, tag = null;
                for (int i = 0; i < releases.length(); i++) {
                    JSONObject r = releases.getJSONObject(i);
                    String t = r.optString("tag_name");
                    if (r.optBoolean("draft") || !r.optBoolean("prerelease") || !t.matches("v1\\.1\\.0-beta\\.[0-9]{1,5}")) continue;
                    int n = Integer.parseInt(t.substring(t.lastIndexOf('.') + 1));
                    if (n < 4 || 2485 + n <= best) continue;
                    String name = "AmosTube-" + t.substring(1) + "-arm64-v8a.apk";
                    JSONArray assets = r.getJSONArray("assets");
                    for (int j = 0; j < assets.length(); j++) {
                        JSONObject a = assets.getJSONObject(j);
                        String d = a.optString("digest");
                        String expected = BASE + t + "/" + name;
                        if (name.equals(a.optString("name")) && expected.equals(a.optString("browser_download_url"))
                                && d.matches("sha256:[0-9a-f]{64}")) {
                            best = 2485 + n; url = expected; hash = d.substring(7); tag = t;
                        }
                    }
                }
                if (url == null) {
                    notifyUser(activity, "AmosTube: žádná novější Beta");
                    return;
                }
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
                    copy(in, out, 100000000);
                }
                if (!AmosUpdateVerifier.verify(activity, apk, best, hash)) throw new IOException("APK verification failed");
                final File verified = apk;
                final int version = best;
                final String digest = hash;
                final String title = tag;
                handedOff = true;
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) { verified.delete(); BUSY.set(false); return; }
                    new AlertDialog.Builder(activity).setTitle("AmosTube " + title)
                            .setMessage("Ověřená aktualizace. Nainstalovat?")
                            .setNegativeButton(android.R.string.cancel, (d,w) -> { verified.delete(); BUSY.set(false); })
                            .setOnCancelListener(d -> { verified.delete(); BUSY.set(false); })
                            .setPositiveButton(android.R.string.ok, (d,w) -> {
                                new Thread(() -> {
                                    if (AmosUpdateVerifier.verify(activity, verified, version, digest)) {
                                        activity.runOnUiThread(() -> { try { Helpers.installPackage(activity, verified.getAbsolutePath()); } finally { BUSY.set(false); } });
                                    } else { verified.delete(); BUSY.set(false); notifyUser(activity, "APK verification failed"); }
                                }).start();
                            }).show();
                });
            } catch (Exception e) {
                if (apk != null) apk.delete();
                notifyUser(activity, "AmosTube: kontrola aktualizace selhala");
            } finally { if (!handedOff) BUSY.set(false); }
        }).start();
    }

    private static void notifyUser(Activity a, String message) {
        a.runOnUiThread(() -> Toast.makeText(a, message, Toast.LENGTH_LONG).show());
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
