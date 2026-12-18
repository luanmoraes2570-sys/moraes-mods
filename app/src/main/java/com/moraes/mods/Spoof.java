package com.moraes.mods;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Gerador de identidade de aparelho (spoof) usado pelo painel do mod menu.
 * Gera perfil completo, salva, copia, detecta espaco virtual, limpa dados do jogo
 * e aplica no sistema quando existe root.
 */
public class Spoof {

    static final String PREF = "spoof";
    static final SecureRandom RND = new SecureRandom();

    // marca, device, modelo, nome comercial, android, sdk, buildId, incremental
    static final String[][] TABELA = {
            {"samsung", "a15xm", "SM-A155M", "Galaxy A15", "14", "34", "UP1A.231005.007", "A155MUBU2BWL1"},
            {"samsung", "a54x", "SM-A546E", "Galaxy A54 5G", "14", "34", "UP1A.231005.007", "A546EXXS6BXA1"},
            {"samsung", "a14xm", "SM-A145M", "Galaxy A14", "14", "34", "UP1A.231005.007", "A145MUBU4BXA2"},
            {"samsung", "dm3q", "SM-S918B", "Galaxy S23 Ultra", "14", "34", "UP1A.231005.007", "S918BXXS3BWL1"},
            {"motorola", "devon", "moto g84 5G", "moto g84 5G", "14", "34", "U1TCS34.28-22-2", "b3a7c"},
            {"motorola", "mumba", "moto g73 5G", "moto g73 5G", "13", "33", "T1TBS33.28-24-6", "9d1f2"},
            {"motorola", "hawaii", "moto g22", "moto g22", "12", "31", "S2RIS32.32-20-8", "4c8ae"},
            {"Xiaomi", "tapas", "23021RAAEG", "Redmi Note 12", "14", "34", "UKQ1.231003.002", "V816.0.4.0.UMGEUXM"},
            {"Xiaomi", "moonstone", "22111317PG", "Poco X5", "13", "33", "TKQ1.221114.001", "V14.0.5.0.TMPEUXM"},
            {"Xiaomi", "spes", "2201117TG", "Redmi Note 11", "13", "33", "TKQ1.221114.001", "V14.0.3.0.TGCMIXM"},
            {"realme", "RE58A2", "RMX3710", "realme C55", "13", "33", "TP1A.220905.001", "RMX3710_11.A.29"},
            {"realme", "RE548B", "RMX3393", "realme 9 Pro", "13", "33", "TP1A.220905.001", "RMX3393_11.C.16"},
            {"Infinix", "Infinix-X6831", "X6831", "Infinix Hot 40i", "13", "33", "TP1A.220905.001", "X6831-H6115ABCD"},
            {"google", "lynx", "GX7AS", "Pixel 7a", "14", "34", "UQ1A.240205.002", "11224158"},
            {"google", "oriole", "GQ4YC", "Pixel 6", "14", "34", "UQ1A.240205.002", "11224158"},
            {"OPPO", "CPH2477", "CPH2477", "OPPO A17", "13", "33", "TP1A.220905.001", "CPH2477_11.A.38"}
    };

    // pacotes de espaco virtual / clone conhecidos
    static final String[][] CLONES = {
            {"com.vphonegaga.ggp", "VPhoneGaGa"},
            {"com.vphonegaga.pro", "VPhoneGaGa Pro"},
            {"com.vphonegaga.gp", "VPhoneGaGa"},
            {"com.lbe.parallel.intl", "Parallel Space"},
            {"com.lbe.parallel", "Parallel Space"},
            {"com.excelliance.multiaccounts", "Dual Space"},
            {"com.dualspace.app", "Dual Space"},
            {"com.parallel.space.lite", "Parallel Space Lite"},
            {"com.island.app.sandbox", "Island"},
            {"com.oasisfeng.island", "Island"},
            {"com.vmos.pro", "VMOS Pro"},
            {"com.vmos.glb", "VMOS"},
            {"io.virtualapp", "VirtualApp"},
            {"com.f1player.vip", "F1 VM"},
            {"com.cloneapp.parallelspace", "Clone App"},
            {"com.multi.parallel.space", "Multi Parallel"}
    };

    public static class Perfil {
        public int numero = 1;
        public String marca = "";
        public String modelo = "";
        public String device = "";
        public String nome = "";
        public String android = "";
        public String sdk = "";
        public String buildId = "";
        public String incremental = "";
        public String fingerprint = "";
        public String androidId = "";
        public String serial = "";
        public String imei = "";
        public String mac = "";
        public String data = "";
    }

    // ---------------- geração ----------------

    static String hex(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(Integer.toHexString(RND.nextInt(16)));
        return sb.toString();
    }

    static String alnum(int n) {
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(abc.charAt(RND.nextInt(abc.length())));
        return sb.toString();
    }

    static String mac() {
        StringBuilder sb = new StringBuilder("02:00:00");
        for (int i = 0; i < 3; i++) sb.append(String.format(Locale.US, ":%02X", RND.nextInt(256)));
        return sb.toString();
    }

    static String imei() {
        int[] d = new int[15];
        for (int i = 0; i < 14; i++) d[i] = RND.nextInt(10);
        int soma = 0;
        for (int i = 0; i < 14; i++) {
            int v = d[i];
            if (i % 2 == 0) {
                v *= 2;
                if (v > 9) v -= 9;
            }
            soma += v;
        }
        d[14] = (10 - (soma % 10)) % 10;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 15; i++) sb.append(d[i]);
        return sb.toString();
    }

    public static Perfil gerar(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Perfil p = new Perfil();
        p.numero = sp.getInt("numero", 0) + 1;

        String[] t = TABELA[RND.nextInt(TABELA.length)];
        p.marca = t[0];
        p.device = t[1];
        p.modelo = t[2];
        p.nome = t[3];
        p.android = t[4];
        p.sdk = t[5];
        p.buildId = t[6];
        p.incremental = t[7];

        p.fingerprint = p.marca + "/" + p.device + "/" + p.device + ":" + p.android + "/"
                + p.buildId + "/" + p.incremental + ":user/release-keys";
        p.androidId = hex(16);
        p.serial = alnum(10);
        p.imei = imei();
        p.mac = mac();
        p.data = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date());

        SharedPreferences.Editor e = sp.edit();
        e.putInt("numero", p.numero);
        e.putString("marca", p.marca);
        e.putString("modelo", p.modelo);
        e.putString("device", p.device);
        e.putString("nome", p.nome);
        e.putString("android", p.android);
        e.putString("sdk", p.sdk);
        e.putString("buildId", p.buildId);
        e.putString("incremental", p.incremental);
        e.putString("fingerprint", p.fingerprint);
        e.putString("androidId", p.androidId);
        e.putString("serial", p.serial);
        e.putString("imei", p.imei);
        e.putString("mac", p.mac);
        e.putString("data", p.data);
        e.apply();
        return p;
    }

    public static Perfil atual(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Perfil p = new Perfil();
        p.numero = sp.getInt("numero", 0);
        p.marca = sp.getString("marca", "");
        p.modelo = sp.getString("modelo", "");
        p.device = sp.getString("device", "");
        p.nome = sp.getString("nome", "");
        p.android = sp.getString("android", "");
        p.sdk = sp.getString("sdk", "");
        p.buildId = sp.getString("buildId", "");
        p.incremental = sp.getString("incremental", "");
        p.fingerprint = sp.getString("fingerprint", "");
        p.androidId = sp.getString("androidId", "");
        p.serial = sp.getString("serial", "");
        p.imei = sp.getString("imei", "");
        p.mac = sp.getString("mac", "");
        p.data = sp.getString("data", "");
        return p;
    }

    public static String textoCompleto(Perfil p) {
        return "DISPOSITIVO #" + p.numero + "\n"
                + "Gerado em: " + p.data + "\n\n"
                + "Marca: " + p.marca + "\n"
                + "Modelo: " + p.modelo + " (" + p.nome + ")\n"
                + "Device: " + p.device + "\n"
                + "Android: " + p.android + " (SDK " + p.sdk + ")\n"
                + "Build ID: " + p.buildId + "\n"
                + "Incremental: " + p.incremental + "\n"
                + "Android ID: " + p.androidId + "\n"
                + "Serial: " + p.serial + "\n"
                + "IMEI: " + p.imei + "\n"
                + "MAC Wi-Fi: " + p.mac + "\n"
                + "Fingerprint: " + p.fingerprint + "\n";
    }

    public static String mascarado(String v) {
        if (v == null || v.length() < 8) return v == null ? "" : v;
        return v.substring(0, 4) + "\u2022\u2022\u2022\u2022\u2022\u2022" + v.substring(v.length() - 4);
    }

    // ---------------- root ----------------

    public static boolean temRoot() {
        String[] caminhos = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/data/adb/magisk", "/data/adb/ksu", "/system/app/Superuser.apk"};
        for (String c : caminhos) {
            if (new File(c).exists()) return true;
        }
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"sh", "-c", "which su"});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String linha = r.readLine();
            r.close();
            p.waitFor();
            return linha != null && linha.trim().length() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean aplicarRoot(Perfil p) {
        try {
            Process pr = Runtime.getRuntime().exec(new String[]{"su", "-c",
                    "settings put secure android_id " + p.androidId});
            int codigo = pr.waitFor();
            return codigo == 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------- jogo ----------------

    public static String pacoteJogo(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        SharedPreferences sp = ctx.getSharedPreferences("k", Context.MODE_PRIVATE);
        String salvo = sp.getString("pkg", null);
        if (salvo != null && existe(ctx, salvo)) return salvo;
        Intent q = new Intent(Intent.ACTION_MAIN);
        q.addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            String nome = r.loadLabel(pm).toString().toLowerCase(Locale.US).replace(" ", "");
            if (nome.contains("riorise")) return r.activityInfo.packageName;
        }
        return null;
    }

    static boolean existe(Context ctx, String pkg) {
        try {
            ctx.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void abrirDadosJogo(Context ctx) {
        String pkg = pacoteJogo(ctx);
        if (pkg == null) return;
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {
        }
    }

    public static boolean limparDadosRoot(Context ctx) {
        String pkg = pacoteJogo(ctx);
        if (pkg == null) return false;
        try {
            Process pr = Runtime.getRuntime().exec(new String[]{"su", "-c", "pm clear " + pkg});
            BufferedReader r = new BufferedReader(new InputStreamReader(pr.getInputStream()));
            String linha = r.readLine();
            r.close();
            pr.waitFor();
            return linha != null && linha.toLowerCase(Locale.US).contains("success");
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------- espaço virtual ----------------

    public static List<String[]> clonesInstalados(Context ctx) {
        List<String[]> achados = new ArrayList<>();
        for (String[] c : CLONES) {
            if (existe(ctx, c[0])) achados.add(c);
        }
        return achados;
    }

    public static void abrirPacote(Context ctx, String pkg) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            }
        } catch (Exception ignored) {
        }
    }

    public static void abrirPlayStore(Context ctx, String busca) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://search?q=" + Uri.encode(busca)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(busca)));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception ignored) {
            }
        }
    }
}
