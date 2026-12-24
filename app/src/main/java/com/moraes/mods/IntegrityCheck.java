package com.moraes.mods;

import android.content.Context;
import android.os.Build;
import org.json.JSONObject;
import java.io.File;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Enumeration;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class IntegrityCheck {
    private static volatile boolean loaded = false;
    private static int cachedFileCount = 0;
    private static String cachedDexSha = "";
    private static String cachedLibSha = "";
    private static boolean cachedRoot = false;
    private static boolean cachedEmu = false;
    private static long cachedApkSize = 0L;
    private static String cachedPkgName = "";
    private static boolean cachedPkgOk = false;
    private static final SecureRandom RNG = new SecureRandom();

    private IntegrityCheck() {}

    private static synchronized void ensureLoaded(Context ctx) {
        if (loaded || ctx == null) return;
        ZipFile zf = null;
        try {
            cachedPkgName = ctx.getPackageName() == null ? "" : ctx.getPackageName();
            cachedPkgOk = "com.moraes.mods".equals(cachedPkgName);
            String apkPath = ctx.getPackageCodePath();
            if (apkPath == null || apkPath.isEmpty()) return;
            try { cachedApkSize = new File(apkPath).length(); } catch (Exception ignored) { cachedApkSize = 0L; }
            zf = new ZipFile(apkPath);
            int count = 0;
            Enumeration<? extends ZipEntry> entries = zf.entries();
            while (entries.hasMoreElements()) {
                entries.nextElement();
                count++;
            }
            cachedFileCount = count;
            cachedDexSha = sha256Entry(zf, "classes.dex");
            cachedLibSha = sha256Entry(zf, "lib/arm64-v8a/libmoraessec.so");
            cachedRoot = detectRoot();
            cachedEmu = detectEmulator();
            loaded = true;
        } catch (Exception ignored) {
            cachedFileCount = 0;
            cachedDexSha = "";
            cachedLibSha = "";
        } finally {
            if (zf != null) {
                try { zf.close(); } catch (Exception ignored) {}
            }
        }
    }

    private static boolean detectRoot() {
        String tags = Build.TAGS;
        if (tags != null && tags.contains("test-keys")) return true;
        String[] paths = {
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su",
            "/system/app/Superuser.apk",
            "/data/adb/magisk"
        };
        for (String p : paths) {
            try {
                if (new File(p).exists()) return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    private static boolean detectEmulator() {
        String fp = safeLower(Build.FINGERPRINT);
        String model = safeLower(Build.MODEL);
        String hw = safeLower(Build.HARDWARE);
        String prod = safeLower(Build.PRODUCT);
        String brand = safeLower(Build.BRAND);
        String dev = safeLower(Build.DEVICE);
        return fp.startsWith("generic")
            || fp.startsWith("unknown")
            || fp.contains("emulator")
            || model.contains("google_sdk")
            || model.contains("emulator")
            || model.contains("android sdk built for")
            || hw.contains("goldfish")
            || hw.contains("ranchu")
            || prod.contains("sdk")
            || prod.contains("vbox86p")
            || prod.contains("emulator")
            || (brand.startsWith("generic") && dev.startsWith("generic"));
    }

    private static String safeLower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.US);
    }

    private static String sha256Entry(ZipFile zf, String name) {
        InputStream in = null;
        try {
            ZipEntry entry = zf.getEntry(name);
            if (entry == null) return "";
            in = zf.getInputStream(entry);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02X", b & 0xFF));
            }
            return sb.toString();
        } catch (Exception ignored) {
            return "";
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
        }
    }

    private static String randomNonce() {
        byte[] b = new byte[8];
        RNG.nextBytes(b);
        StringBuilder sb = new StringBuilder(16);
        for (byte x : b) {
            sb.append(String.format("%02x", x & 0xFF));
        }
        return sb.toString();
    }

    public static void attach(Context ctx, JSONObject corpo) {
        if (ctx == null || corpo == null) return;
        ensureLoaded(ctx);
        boolean nativeSigOk = false;
        boolean nativeDbg = false;
        try {
            nativeSigOk = NativeSec.verifySignature(ctx);
            nativeDbg = NativeSec.isBeingDebugged();
        } catch (Throwable ignored) {
            nativeSigOk = false;
        }
        try {
            corpo.put("fileCount", cachedFileCount);
            corpo.put("dexSha", cachedDexSha);
            corpo.put("libSha", cachedLibSha);
            corpo.put("isRoot", cachedRoot);
            corpo.put("isEmu", cachedEmu);
            corpo.put("nativeSigOk", nativeSigOk);
            corpo.put("nativeDbg", nativeDbg);
            corpo.put("reqTs", System.currentTimeMillis());
            corpo.put("pkgName", cachedPkgName);
            corpo.put("pkgOk", cachedPkgOk);
            corpo.put("apkSize", cachedApkSize);
            corpo.put("reqNonce", randomNonce());
        } catch (Exception ignored) {}
    }
}