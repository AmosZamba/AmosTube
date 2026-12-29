package com.liskovsoft.smartyoutubetv2.common.utils;

import java.nio.file.Files;
import java.io.File;

public class AmosReleaseTest {
    public static void main(String[] args) throws Exception {
        assert AmosRelease.newer("1.1.0-beta.16", "1.1.0-beta.15", true);
        assert AmosRelease.newer("2.0.0-beta.1", "1.10.0-beta.99", true);
        assert AmosRelease.newer("1.10.0", "1.9.9", false);
        assert !AmosRelease.newer("1.1.0-beta.9", "1.1.0-beta.10", true);
        assert !AmosRelease.newer("1.1.2", "1.1.0-beta.15", true);
        assert !AmosRelease.newer("1.1.2-beta.1", "1.1.1", false);
        assert !AmosRelease.newer("1.1.1", "1.1.1", false);
        assert !AmosRelease.newer("../2.0.0", "1.1.1", false);
        String[] abis = {"x86_64", "x86"};
        assert AmosRelease.rank("AmosTube-2.0.0-x86_64.apk","2.0.0",abis) == 0;
        assert AmosRelease.rank("AmosTube-2.0.0-x86.apk","2.0.0",abis) == 1;
        assert AmosRelease.rank("AmosTube-2.0.0-arm64-v8a.apk","2.0.0",abis) == -1;
        assert AmosRelease.code("versionCode: 2501\r\nNotes") == 2501;
        assert AmosRelease.code("missing") == -1;
        String cert = "81190d6bd62a31c6b0533e2427dbae060bd57368c4fe35ffd8c6148d25f4814a";
        assert AmosRelease.accept("beta",1,"v",2,"beta","v",2,cert);
        assert !AmosRelease.accept("beta",1,"v",2,"stable","v",2,cert);
        assert !AmosRelease.accept("beta",1,"v",2,"beta","v",2,"wrong");
        assert !AmosRelease.accept("beta",3,"v",2,"beta","v",2,cert);
        assert !AmosRelease.accept("beta",1,"v",2,"beta","v",3,cert);
        assert !AmosRelease.accept("beta",1,"v",2,"beta","w",2,cert);
        File f = File.createTempFile("amos", ".apk");
        try {
            String hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
            Files.writeString(f.toPath(), "abc");
            assert AmosRelease.matches(f,hash);
            Files.writeString(f.toPath(), "abd");
            assert !AmosRelease.matches(f,hash);
        } finally { f.delete(); }
        java.util.List<Integer> progress = new java.util.ArrayList<>();
        AmosRelease.download(new java.io.ByteArrayInputStream(new byte[131072]),
                new java.io.ByteArrayOutputStream(),131072, () -> true, progress::add);
        assert progress.equals(java.util.Arrays.asList(50,100));
        for (int size : new int[]{0,1,2,3}) {
            try {
                AmosRelease.download(new java.io.ByteArrayInputStream(new byte[2]),
                        new java.io.ByteArrayOutputStream(),size, () -> size != 2, progress::add);
                throw new AssertionError("accepted incomplete, oversized or cancelled input");
            } catch (java.io.IOException expected) {}
        }
        java.io.ByteArrayOutputStream metadata = new java.io.ByteArrayOutputStream();
        AmosRelease.copyMetadata(new java.io.ByteArrayInputStream(new byte[8]), metadata, 8, () -> true);
        assert metadata.size() == 8;
        metadata.reset();
        try {
            AmosRelease.copyMetadata(new java.io.ByteArrayInputStream(new byte[9]), metadata, 8, () -> true);
            throw new AssertionError("oversized metadata");
        } catch (java.io.IOException expected) { assert metadata.size() == 0; }
        java.util.concurrent.atomic.AtomicBoolean active = new java.util.concurrent.atomic.AtomicBoolean(true);
        java.io.InputStream paused = new java.io.ByteArrayInputStream(new byte[8]) {
            @Override public int read(byte[] b, int off, int len) {
                active.set(false);
                return super.read(b, off, len);
            }
        };
        try {
            AmosRelease.copyMetadata(paused, metadata, 8, active::get);
            throw new AssertionError("metadata after pause");
        } catch (java.io.InterruptedIOException expected) { assert metadata.size() == 0; }
        System.out.println("Release policy PASS");
    }
}
