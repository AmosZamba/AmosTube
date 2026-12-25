package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;

public final class AmosUpdateVerifier {
    private static final String BETA = "eu.haamos.amostube.beta";
    private static final String STABLE = "eu.haamos.amostube";
    private static final String CERT = "81190d6bd62a31c6b0533e2427dbae060bd57368c4fe35ffd8c6148d25f4814a";
    private AmosUpdateVerifier() {}

    public static boolean verify(Context context, File apk, int expectedVersion, String expectedHash) {
        try {
            String pkg = context.getPackageName();
            if ((!BETA.equals(pkg) && !STABLE.equals(pkg)) || !apk.isFile()
                    || expectedHash == null || !expectedHash.matches("[0-9a-fA-F]{64}")) return false;
            PackageManager pm = context.getPackageManager();
            PackageInfo installed = pm.getPackageInfo(pkg, 0);
            PackageInfo candidate = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNATURES);
            if (candidate == null || !pkg.equals(candidate.packageName)
                    || candidate.versionCode != expectedVersion || candidate.versionCode <= installed.versionCode
                    || candidate.signatures == null || candidate.signatures.length != 1) return false;
            Signature signer = candidate.signatures[0];
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            if (!CERT.equals(hex(digest.digest(signer.toByteArray())))) return false;
            try (FileInputStream in = new FileInputStream(apk)) {
                byte[] buffer = new byte[65536];
                int n;
                while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
            }
            return expectedHash.equalsIgnoreCase(hex(digest.digest()));
        } catch (Exception e) {
            return false;
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            out.append(Character.forDigit((b & 255) >>> 4, 16));
            out.append(Character.forDigit(b & 15, 16));
        }
        return out.toString();
    }
}
