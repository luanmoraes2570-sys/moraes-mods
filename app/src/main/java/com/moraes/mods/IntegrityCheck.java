package com.moraes.mods;

import android.content.Context;
import org.json.JSONObject;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class IntegrityCheck {
    private static volatile boolean loaded = false;
    private static int cachedFileCount = 0;
    private static String cachedDexSha = "";
    private static String cachedLibSha = "";

    private IntegrityCheck() {}

    private static synchronized void ensureLoaded(Context ctx) {
        if (loaded || ctx == null) return;
        ZipFile zf = null;
        try {
            String apkPath = ctx.getPackageCodePath();
            if (apkPath == null || apkPath.isEmpty()) return;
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

    public static void attach(Context ctx, JSONObject corpo) {
        if (ctx == null || corpo == null) return;
        ensureLoaded(ctx);
        try {
            corpo.put("fileCount", cachedFileCount);
            corpo.put("dexSha", cachedDexSha);
            corpo.put("libSha", cachedLibSha);
        } catch (Exception ignored) {}
    }
}
