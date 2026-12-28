package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.File;
import java.security.MessageDigest;

public final class AmosUpdateVerifier {
    private static final String BETA = "eu.haamos.amostube.beta";
    private static final String STABLE = "eu.haamos.amostube";
    private AmosUpdateVerifier() {}

    public static boolean verify(Context context, File apk, String expectedVersion, int expectedCode, String expectedHash) {
        try {
            String pkg = context.getPackageName();
            if ((!BETA.equals(pkg) && !STABLE.equals(pkg)) || !apk.isFile()
                    || expectedHash == null || !expectedHash.matches("[0-9a-fA-F]{64}")) return false;
            PackageManager pm = context.getPackageManager();
            PackageInfo installed = pm.getPackageInfo(pkg, 0);
            PackageInfo candidate = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNATURES);
            if (candidate == null || candidate.signatures == null || candidate.signatures.length != 1) return false;
            return AmosRelease.accept(pkg, installed.versionCode, expectedVersion, expectedCode,
                    candidate.packageName, candidate.versionName, candidate.versionCode,
                    AmosRelease.hex(MessageDigest.getInstance("SHA-256").digest(candidate.signatures[0].toByteArray())))
                    && AmosRelease.matches(apk, expectedHash);
        } catch (Exception e) {
            return false;
        }
    }
}
