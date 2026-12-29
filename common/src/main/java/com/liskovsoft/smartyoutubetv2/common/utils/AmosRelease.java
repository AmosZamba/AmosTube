package com.liskovsoft.smartyoutubetv2.common.utils;

final class AmosRelease {
    static boolean newer(String version, String current, boolean beta) {
        String pattern = "[0-9]{1,9}([.][0-9]{1,9}){2}" + (beta ? "-beta[.][0-9]{1,9}" : "");
        if (current == null || !version.matches(pattern) || !current.matches(pattern)) return false;
        String[] a = version.split("-beta[.]|[.]");
        String[] b = current.split("-beta[.]|[.]");
        for (int i = 0; i < a.length; i++) {
            int diff = Integer.parseInt(a[i]) - Integer.parseInt(b[i]);
            if (diff != 0) return diff > 0;
        }
        return false;
    }

    static int rank(String name, String version, String[] abis) {
        for (int i = 0; i < abis.length; i++) {
            if (("AmosTube-" + version + "-" + abis[i] + ".apk").equals(name)) return i;
        }
        return -1;
    }
    private static final String CERT = "81190d6bd62a31c6b0533e2427dbae060bd57368c4fe35ffd8c6148d25f4814a";

    static int code(String notes) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^versionCode: ([1-9][0-9]{0,8})$").matcher(notes);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    static boolean accept(String pkg, int current, String version, int code,
                          String actualPkg, String actualVersion, int actualCode, String cert) {
        return pkg.equals(actualPkg) && version.equals(actualVersion) && code == actualCode
                && code > current && CERT.equals(cert);
    }

    static boolean matches(java.io.File apk, String hash) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        try (java.io.FileInputStream in = new java.io.FileInputStream(apk)) {
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
        }
        return hash.equalsIgnoreCase(hex(digest.digest()));
    }

    static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            out.append(Character.forDigit((b & 255) >>> 4, 16));
            out.append(Character.forDigit(b & 15, 16));
        }
        return out.toString();
    }

    interface Active { boolean get(); }
    interface Progress { void show(int percent); }

    static void copyMetadata(java.io.InputStream in, java.io.OutputStream out, long limit,
                             Active active) throws java.io.IOException {
        byte[] buffer = new byte[65536];
        while (active.get()) {
            int n = in.read(buffer);
            if (!active.get()) break;
            if (n == -1) return;
            if (n > limit) throw new java.io.IOException("Size limit");
            out.write(buffer, 0, n);
            limit -= n;
        }
        throw new java.io.InterruptedIOException("Cancelled");
    }

    static void download(java.io.InputStream in, java.io.OutputStream out, long size,
                         Active active, Progress progress) throws java.io.IOException {
        if (size <= 0 || size > 100000000) throw new java.io.IOException("Invalid size");
        byte[] buffer = new byte[65536];
        long total = 0;
        int n, last = -1;
        while (active.get() && (n = in.read(buffer)) != -1) {
            total += n;
            if (!active.get() || total > size) throw new java.io.IOException();
            out.write(buffer, 0, n);
            int percent = (int) (total * 100 / size);
            if (percent > last) progress.show(last = percent);
        }
        if (!active.get() || total != size) throw new java.io.IOException("Incomplete");
    }
}
