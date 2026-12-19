package com.moraes.mods;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Ponte para a lib nativa (libmoraesspoof.so).
 *
 * Ela roda DENTRO do processo do jogo e intercepta __system_property_get /
 * __system_property_read_callback — as leituras feitas em C++ (engine do jogo,
 * Flutter/Dart, anti-root, anti-VM).
 *
 * A lib nao vem instalada junto do jogo: ela vive no APK do modulo. Entao a
 * gente extrai pro cache do proprio processo e carrega via System.load().
 */
public final class Nativo {

    private static boolean carregada = false;
    private static String ultimoErro = "";

    private Nativo() { }

    public static native void nativoInit();

    public static native void nativoSetProfile(String perfil);

    public static native void nativoAtivar(boolean ativo);

    public static native String nativoStatus();

    public static native int nativoInterceptados();

    private static String abi() {
        if (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) {
            return Build.SUPPORTED_ABIS[0];
        }
        return "arm64-v8a";
    }

    /** caminho do APK do proprio modulo. Primeiro tenta o code source da classe. */
    public static String caminhoApkSemContexto() {
        try {
            java.security.CodeSource cs = Nativo.class.getProtectionDomain().getCodeSource();
            if (cs != null && cs.getLocation() != null) {
                String p = cs.getLocation().getPath();
                if (p != null && p.endsWith(".apk")) {
                    return URLDecoder.decode(p, "UTF-8");
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    public static String caminhoApk(Context ctx) {
        String p = caminhoApkSemContexto();
        if (p != null) return p;
        try {
            ApplicationInfo ai = ctx.getPackageManager()
                    .getApplicationInfo("com.moraes.mods", 0);
            return ai.sourceDir;
        } catch (Throwable t) {
            ultimoErro = "apk: " + t;
            return null;
        }
    }

    private static synchronized boolean carregar(String apk, File cache) {
        if (carregada) return true;
        if (apk == null) {
            ultimoErro = "apk nao encontrado";
            return false;
        }
        String entrada = "lib/" + abi() + "/libmoraesspoof.so";
        try {
            if (cache != null && !cache.exists()) cache.mkdirs();
            File so = new File(cache, "libmoraesspoof.so");
            if (!so.exists() || so.length() == 0) {
                ZipFile zf = new ZipFile(apk);
                ZipEntry ze = zf.getEntry(entrada);
                if (ze == null) {
                    zf.close();
                    ultimoErro = "abi " + abi() + " nao esta no apk";
                    return false;
                }
                InputStream in = zf.getInputStream(ze);
                OutputStream out = new FileOutputStream(so);
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.flush();
                out.close();
                in.close();
                zf.close();
                // lib carregada precisa de leitura+execucao pro dono
                so.setReadable(true, false);
                so.setExecutable(true, false);
            }
            System.load(so.getAbsolutePath());
            carregada = true;
            return true;
        } catch (Throwable t) {
            ultimoErro = String.valueOf(t);
            return false;
        }
    }

    /** usado fora do processo do jogo (dentro do proprio app) */
    public static boolean carregar(Context ctx) {
        return carregar(caminhoApk(ctx), ctx.getCodeCacheDir());
    }

    /** usado DENTRO do processo do jogo (modulo Xposed) — sem Context */
    public static boolean carregarSemContexto(String pkg) {
        return carregar(caminhoApkSemContexto(),
                new File("/data/data/" + pkg + "/code_cache"));
    }

    public static String erro() {
        return ultimoErro;
    }

    public static boolean estaCarregada() {
        return carregada;
    }

    /** aplica o perfil no processo atual (chamado de dentro do jogo) */
    public static void aplicar(String perfilTexto) {
        try {
            nativoInit();
            nativoSetProfile(perfilTexto);
            nativoAtivar(true);
        } catch (Throwable ignored) { }
    }
}
