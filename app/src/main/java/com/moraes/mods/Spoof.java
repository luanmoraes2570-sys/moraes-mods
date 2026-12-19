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
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;

/**
 * MULTI-PROFILE SPOOFER — motor de identidade de dispositivo.
 *
 * Camadas trocadas de uma vez so (atômico):
 *   1. Build / build.prop  (brand, manufacturer, model, device, product, board, hardware,
 *                           fingerprint, id, display.id, incremental, release, sdk,
 *                           security_patch, date, date.utc, type, tags, description, abi...)
 *   2. Serial              (ro.serialno / ro.boot.serialno)
 *   3. Android ID          (settings_ssaid.xml do pacote do jogo)
 *   4. GAID                (Google Advertising ID — UUID v4)
 *   5. IMEI / MAC
 *
 * Dois modos de aplicacao:
 *   - MODO SISTEMA  : resetprop grava as propriedades no property service (global).
 *                     O jogo le o valor novo, mas precisa de reboot pro android_id.
 *   - MODO STEALTH  : grava o perfil num arquivo que o modulo (LSPosed/Zygisk) le
 *                     DENTRO do processo do jogo. Nao mexe no sistema, nao precisa
 *                     de reboot, e nada fora do jogo enxerga a mascara.
 *
 * O perfil tambem e lido pela lib nativa (libmoraesspoof.so), que intercepta
 * __system_property_get / __system_property_read_callback no processo do jogo.
 */
public class Spoof {

    static final String PREF = "spoof";
    static final SecureRandom RND = new SecureRandom();

    /** arquivo que o hook (Java + nativo) le dentro do processo do jogo */
    public static final String ARQ_HOOK = ".moraes_spoof";

    /* =====================================================================
     *  MODELOS REAIS — ficha tecnica copiada de aparelhos que existem
     *  ordem: brand, manufacturer, device, product, model, comercial,
     *         android, sdk, buildId, incremental, board, hardware,
     *         density, patch, unixBuild, tipoSerial
     * ===================================================================== */
    static final Modelo[] MODELOS = {
            new Modelo("samsung", "samsung", "a15xm", "a15xmdd", "SM-A155M", "Galaxy A15",
                    "14", "34", "UP1A.231005.007", "A155MUBU2BWL1", "a15xm", "mt6835",
                    "450", "2024-01-01", 1705400671L, "samsung"),
            new Modelo("samsung", "samsung", "a54x", "a54xdd", "SM-A546E", "Galaxy A54 5G",
                    "14", "34", "UP1A.231005.007", "A546EXXS6BXA1", "s5e8835", "s5e8835",
                    "450", "2024-01-01", 1705400671L, "samsung"),
            new Modelo("samsung", "samsung", "a14xm", "a14xmdd", "SM-A145M", "Galaxy A14",
                    "14", "34", "UP1A.231005.007", "A145MUBU4BXA2", "a14xm", "mt6768",
                    "450", "2024-01-01", 1705400671L, "samsung"),
            new Modelo("samsung", "samsung", "dm3q", "dm3qxxx", "SM-S918B", "Galaxy S23 Ultra",
                    "14", "34", "UP1A.231005.007", "S918BXXS3BWL1", "kalama", "qcom",
                    "515", "2024-01-01", 1705400671L, "samsung"),
            new Modelo("motorola", "motorola", "devon", "devon_g", "moto g84 5G", "moto g84 5G",
                    "14", "34", "U1TCS34.28-22-2", "b3a7c", "devon", "qcom",
                    "400", "2024-03-01", 1709251200L, "moto"),
            new Modelo("motorola", "motorola", "mumba", "mumba_g", "moto g73 5G", "moto g73 5G",
                    "13", "33", "T1TBS33.28-24-6", "9d1f2", "mumba", "mt6833",
                    "400", "2023-11-01", 1698796800L, "moto"),
            new Modelo("motorola", "motorola", "hawaii", "hawaii_g", "moto g22", "moto g22",
                    "12", "31", "S2RIS32.32-20-8", "4c8ae", "hawaii", "mt6765",
                    "400", "2023-06-01", 1685577600L, "moto"),
            new Modelo("Redmi", "Xiaomi", "tapas", "tapas_global", "23021RAAEG", "Redmi Note 12",
                    "14", "34", "UKQ1.231003.002", "V816.0.4.0.UMGEUXM", "tapas", "qcom",
                    "395", "2024-02-01", 1706745600L, "xiaomi"),
            new Modelo("POCO", "Xiaomi", "moonstone", "moonstone_global", "22111317PG", "Poco X5",
                    "13", "33", "TKQ1.221114.001", "V14.0.5.0.TMPEUXM", "moonstone", "qcom",
                    "395", "2023-10-01", 1696118400L, "xiaomi"),
            new Modelo("Redmi", "Xiaomi", "spes", "spes_global", "2201117TG", "Redmi Note 11",
                    "13", "33", "TKQ1.221114.001", "V14.0.3.0.TGCMIXM", "spes", "qcom",
                    "400", "2023-08-01", 1690848000L, "xiaomi"),
            new Modelo("realme", "realme", "RE58A2", "RE58A2", "RMX3710", "realme C55",
                    "13", "33", "TP1A.220905.001", "RMX3710_11.A.29", "RE58A2", "mt6769",
                    "390", "2023-09-01", 1693526400L, "realme"),
            new Modelo("realme", "realme", "RE548B", "RE548B", "RMX3393", "realme 9 Pro",
                    "13", "33", "TP1A.220905.001", "RMX3393_11.C.16", "RE548B", "qcom",
                    "400", "2023-07-01", 1688169600L, "realme"),
            new Modelo("Infinix", "Infinix", "Infinix-X6831", "Infinix-X6831", "X6831", "Infinix Hot 40i",
                    "13", "33", "TP1A.220905.001", "X6831-H6115ABCD", "Infinix-X6831", "mt6769",
                    "400", "2023-12-01", 1701388800L, "infinix"),
            new Modelo("google", "Google", "lynx", "lynx", "GX7AS", "Pixel 7a",
                    "14", "34", "UQ1A.240205.002", "11224158", "lynx", "lynx",
                    "420", "2024-02-05", 1707091200L, "pixel"),
            new Modelo("google", "Google", "oriole", "oriole", "GQ4YC", "Pixel 6",
                    "14", "34", "UQ1A.240205.002", "11224158", "oriole", "oriole",
                    "411", "2024-02-05", 1707091200L, "pixel"),
            new Modelo("OPPO", "OPPO", "CPH2477", "CPH2477", "CPH2477", "OPPO A17",
                    "13", "33", "TP1A.220905.001", "CPH2477_11.A.38", "CPH2477", "mt6765",
                    "400", "2023-10-01", 1696118400L, "oppo")
    };

    /* =====================================================================
     *  ESPACO VIRTUAL / CLONES conhecidos
     * ===================================================================== */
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

    /* =====================================================================
     *  PERFIL — uma mascara completa
     * ===================================================================== */
    public static class Perfil {
        public int numero = 1;
        public String marca = "";
        public String fabricante = "";
        public String modelo = "";
        public String device = "";
        public String produto = "";
        public String nome = "";
        public String android = "";
        public String sdk = "";
        public String buildId = "";
        public String incremental = "";
        public String board = "";
        public String hardware = "";
        public String density = "";
        public String patch = "";
        public String fingerprint = "";
        public String descricao = "";
        public String dataBuild = "";
        public long dataUtc = 0L;

        public String androidId = "";
        public String serial = "";
        public String imei = "";
        public String mac = "";
        public String gaid = "";
        public String data = "";

        /** build.prop completo, na ordem real */
        public LinkedHashMap<String, String> props = new LinkedHashMap<>();

        public String encode() {
            StringBuilder sb = new StringBuilder();
            sb.append("#numero=").append(numero).append('\n');
            sb.append("#data=").append(data).append('\n');
            sb.append("#imei=").append(imei).append('\n');
            sb.append("#mac=").append(mac).append('\n');
            sb.append("#gaid=").append(gaid).append('\n');
            sb.append("#android_id=").append(androidId).append('\n');
            for (Map.Entry<String, String> e : props.entrySet()) {
                sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            }
            return sb.toString();
        }

        public static Perfil decode(String s) {
            if (s == null || s.trim().isEmpty()) return null;
            Perfil p = new Perfil();
            for (String linha : s.split("\n")) {
                String l = linha.trim();
                if (l.isEmpty()) continue;
                if (l.startsWith("#")) {
                    int eq = l.indexOf('=');
                    if (eq < 0) continue;
                    String k = l.substring(1, eq);
                    String v = l.substring(eq + 1);
                    switch (k) {
                        case "numero": p.numero = inteiro(v, 1); break;
                        case "data": p.data = v; break;
                        case "imei": p.imei = v; break;
                        case "mac": p.mac = v; break;
                        case "gaid": p.gaid = v; break;
                        case "android_id": p.androidId = v; break;
                    }
                    continue;
                }
                int eq = l.indexOf('=');
                if (eq <= 0) continue;
                p.props.put(l.substring(0, eq), l.substring(eq + 1));
            }
            p.reidratar();
            return p.props.isEmpty() ? null : p;
        }

        /** preenche os campos "bonitos" a partir do props map */
        void reidratar() {
            marca = p("ro.product.brand");
            fabricante = p("ro.product.manufacturer");
            modelo = p("ro.product.model");
            device = p("ro.product.device");
            produto = p("ro.product.name");
            android = p("ro.build.version.release");
            sdk = p("ro.build.version.sdk");
            buildId = p("ro.build.id");
            incremental = p("ro.build.version.incremental");
            board = p("ro.product.board");
            hardware = p("ro.hardware");
            density = p("ro.sf.lcd_density");
            patch = p("ro.build.version.security_patch");
            fingerprint = p("ro.build.fingerprint");
            descricao = p("ro.build.description");
            dataBuild = p("ro.build.date");
            dataUtc = longo(p("ro.build.date.utc"), 0L);
            serial = p("ro.serialno");
            nome = comercial(modelo);
        }

        String p(String k) {
            String v = props.get(k);
            return v == null ? "" : v;
        }
    }

    /** hora pro log da tela */
    public static String hora2() {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
    }

    static int inteiro(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    static long longo(String s, long def) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return def; }
    }

    static String comercial(String modelo) {
        for (Modelo m : MODELOS) if (m.modelo.equals(modelo)) return m.nome;
        return modelo;
    }

    /* =====================================================================
     *  MODELO
     * ===================================================================== */
    static class Modelo {
        final String brand, manufacturer, device, produto, modelo, nome;
        final String android, sdk, buildId, incremental, board, hardware;
        final String density, patch, tipoSerial;
        final long dataUtc;

        Modelo(String brand, String manufacturer, String device, String produto,
               String modelo, String nome, String android, String sdk, String buildId,
               String incremental, String board, String hardware, String density,
               String patch, long dataUtc, String tipoSerial) {
            this.brand = brand;
            this.manufacturer = manufacturer;
            this.device = device;
            this.produto = produto;
            this.modelo = modelo;
            this.nome = nome;
            this.android = android;
            this.sdk = sdk;
            this.buildId = buildId;
            this.incremental = incremental;
            this.board = board;
            this.hardware = hardware;
            this.density = density;
            this.patch = patch;
            this.dataUtc = dataUtc;
            this.tipoSerial = tipoSerial;
        }

        String fingerprint() {
            return brand + "/" + produto + "/" + device + ":" + android + "/"
                    + buildId + "/" + incremental + ":user/release-keys";
        }

        String descricao() {
            return produto + "-user " + android + " " + buildId + " " + incremental
                    + " release-keys";
        }
    }

    /* =====================================================================
     *  GERACAO
     * ===================================================================== */

    static String hex(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(Integer.toHexString(RND.nextInt(16)));
        return sb.toString();
    }

    static String alnum(int n) {
        String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(abc.charAt(RND.nextInt(abc.length())));
        return sb.toString();
    }

    static String numeros(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append((char) ('0' + RND.nextInt(10)));
        return sb.toString();
    }

    static String mac() {
        return String.format(Locale.US, "02:00:00:%02X:%02X:%02X",
                RND.nextInt(256), RND.nextInt(256), RND.nextInt(256));
    }

    /** IMEI de 15 digitos com digito verificador Luhn valido */
    static String imei() {
        int[] d = new int[15];
        d[0] = 3;
        d[1] = 5;
        for (int i = 2; i < 14; i++) d[i] = RND.nextInt(10);
        int soma = 0;
        for (int i = 0; i < 14; i++) {
            int v = d[i];
            if (i % 2 != 0) {
                v *= 2;
                if (v > 9) v -= 9;
            }
            soma += v;
        }
        d[14] = (10 - (soma % 10)) % 10;
        StringBuilder sb = new StringBuilder();
        for (int v : d) sb.append(v);
        return sb.toString();
    }

    static String serial(String tipo) {
        switch (tipo) {
            case "samsung": return "R" + numeros(1) + alnum(2) + alnum(8);
            case "xiaomi":  return alnum(8).toLowerCase(Locale.US);
            case "pixel":   return alnum(14);
            case "realme":
            case "oppo":    return alnum(16);
            default:        return alnum(14);
        }
    }

    static String dataBuild(long utc) {
        SimpleDateFormat f = new SimpleDateFormat("EEE MMM dd HH:mm:ss 'UTC' yyyy", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date(utc * 1000L));
    }

    /** gera um perfil novo (aleatorio ou de um modelo especifico) */
    public static Perfil gerar(Context ctx) {
        return gerar(ctx, RND.nextInt(MODELOS.length));
    }

    public static Perfil gerar(Context ctx, int indiceModelo) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Modelo m = MODELOS[((indiceModelo % MODELOS.length) + MODELOS.length) % MODELOS.length];

        Perfil p = new Perfil();
        p.numero = sp.getInt("numero", 0) + 1;
        p.marca = m.brand;
        p.fabricante = m.manufacturer;
        p.device = m.device;
        p.produto = m.produto;
        p.modelo = m.modelo;
        p.nome = m.nome;
        p.android = m.android;
        p.sdk = m.sdk;
        p.buildId = m.buildId;
        p.incremental = m.incremental;
        p.board = m.board;
        p.hardware = m.hardware;
        p.density = m.density;
        p.patch = m.patch;
        p.dataUtc = m.dataUtc;
        p.dataBuild = dataBuild(m.dataUtc);
        p.fingerprint = m.fingerprint();
        p.descricao = m.descricao();

        p.androidId = hex(16);
        p.serial = serial(m.tipoSerial);
        p.imei = imei();
        p.mac = mac();
        p.gaid = UUID.randomUUID().toString().toLowerCase(Locale.US);
        p.data = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date());

        p.props.putAll(montarProps(p, m));
        salvar(ctx, p);
        return p;
    }

    /** build.prop completo do modelo */
    static LinkedHashMap<String, String> montarProps(Perfil p, Modelo m) {
        LinkedHashMap<String, String> h = new LinkedHashMap<>();
        h.put("ro.product.brand", m.brand);
        h.put("ro.product.manufacturer", m.manufacturer);
        h.put("ro.product.model", m.modelo);
        h.put("ro.product.device", m.device);
        h.put("ro.product.name", m.produto);
        h.put("ro.product.board", m.board);
        h.put("ro.product.product.name", m.produto);
        h.put("ro.product.system.name", m.produto);
        h.put("ro.product.vendor.name", m.produto);
        h.put("ro.product.odm.name", m.produto);
        h.put("ro.product.system.device", m.device);
        h.put("ro.product.vendor.device", m.device);
        h.put("ro.product.odm.device", m.device);
        h.put("ro.hardware", m.hardware);
        h.put("ro.board.platform", m.board);
        h.put("ro.build.fingerprint", m.fingerprint());
        h.put("ro.build.id", m.buildId);
        h.put("ro.build.display.id", m.buildId);
        h.put("ro.build.version.incremental", m.incremental);
        h.put("ro.build.version.release", m.android);
        h.put("ro.build.version.sdk", m.sdk);
        h.put("ro.build.version.security_patch", m.patch);
        h.put("ro.build.date", dataBuild(m.dataUtc));
        h.put("ro.build.date.utc", String.valueOf(m.dataUtc));
        h.put("ro.build.type", "user");
        h.put("ro.build.tags", "release-keys");
        h.put("ro.build.user", "android-build");
        h.put("ro.build.host", "abfarm" + numeros(3));
        h.put("ro.build.description", m.descricao());
        h.put("ro.build.product", m.device);
        h.put("ro.product.cpu.abi", "arm64-v8a");
        h.put("ro.product.cpu.abilist", "arm64-v8a,armeabi-v7a,armeabi");
        h.put("ro.product.cpu.abilist32", "armeabi-v7a,armeabi");
        h.put("ro.product.cpu.abilist64", "arm64-v8a");
        h.put("ro.sf.lcd_density", m.density);
        h.put("ro.product.locale", "pt-BR");
        h.put("ro.product.locale.language", "pt");
        h.put("ro.product.locale.region", "BR");
        h.put("ro.serialno", p.serial);
        h.put("ro.boot.serialno", p.serial);
        h.put("ro.bootloader", "unknown");
        h.put("ro.radio", "unknown");
        h.put("gsm.sim.operator.alpha", "Vivo");
        h.put("gsm.operator.alpha", "Vivo");
        return h;
    }

    /* =====================================================================
     *  PERSISTENCIA
     * ===================================================================== */

    public static void salvar(Context c, Perfil p) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putInt("numero", p.numero)
                .putString("perfil", p.encode())
                .apply();
    }

    public static Perfil atual(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Perfil p = Perfil.decode(sp.getString("perfil", null));
        if (p != null) return p;
        // compatibilidade com o formato antigo (campos soltos)
        p = new Perfil();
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
        p.fabricante = p.marca;
        p.props.putAll(montarProps(p, MODELOS[0]));
        p.props.put("ro.product.brand", p.marca);
        p.props.put("ro.product.model", p.modelo);
        p.props.put("ro.build.fingerprint", p.fingerprint);
        p.props.put("ro.serialno", p.serial);
        return p;
    }

    public static boolean temPerfil(Context ctx) {
        return atual(ctx).numero > 0;
    }

    public static String textoCompleto(Perfil p) {
        StringBuilder sb = new StringBuilder();
        sb.append("DISPOSITIVO #").append(p.numero).append('\n');
        sb.append("Gerado em: ").append(p.data).append("\n\n");
        sb.append("Marca: ").append(p.marca).append('\n');
        sb.append("Fabricante: ").append(p.fabricante).append('\n');
        sb.append("Modelo: ").append(p.modelo).append(" (").append(p.nome).append(")\n");
        sb.append("Device: ").append(p.device).append('\n');
        sb.append("Product: ").append(p.produto).append('\n');
        sb.append("Board: ").append(p.board).append('\n');
        sb.append("Hardware: ").append(p.hardware).append('\n');
        sb.append("Android: ").append(p.android).append(" (SDK ").append(p.sdk).append(")\n");
        sb.append("Build ID: ").append(p.buildId).append('\n');
        sb.append("Incremental: ").append(p.incremental).append('\n');
        sb.append("Security patch: ").append(p.patch).append('\n');
        sb.append("Android ID: ").append(p.androidId).append('\n');
        sb.append("Serial: ").append(p.serial).append('\n');
        sb.append("IMEI: ").append(p.imei).append('\n');
        sb.append("MAC Wi-Fi: ").append(p.mac).append('\n');
        sb.append("GAID: ").append(p.gaid).append('\n');
        sb.append("Fingerprint: ").append(p.fingerprint).append('\n');
        return sb.toString();
    }

    public static String mascarado(String v) {
        if (v == null || v.length() < 8) return v == null ? "" : v;
        return v.substring(0, 4) + "\u2022\u2022\u2022\u2022\u2022\u2022" + v.substring(v.length() - 4);
    }

    /* =====================================================================
     *  ROOT
     * ===================================================================== */

    public static boolean temRoot() {
        String[] caminhos = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                "/data/adb/magisk", "/data/adb/ksu", "/system/app/Superuser.apk"};
        for (String c : caminhos) if (new File(c).exists()) return true;
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"sh", "-c", "which su"});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String linha = r.readLine();
            r.close();
            p.waitFor();
            return linha != null && !linha.trim().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static String sh(String cmd) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            StringBuilder sb = new StringBuilder();
            BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()));
            BufferedReader err = new BufferedReader(new InputStreamReader(p.getErrorStream()));
            String l;
            while ((l = out.readLine()) != null) sb.append(l).append('\n');
            while ((l = err.readLine()) != null) sb.append(l).append('\n');
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }

    static String ferramentaProp() {
        String r = sh("which resetprop");
        if (r != null && r.contains("resetprop")) return "resetprop";
        return "setprop";
    }

    /* =====================================================================
     *  APLICAR  (modo sistema — resetprop em todas as camadas)
     * ===================================================================== */

    public interface Log { void linha(String s); }

    public static boolean aplicarSistema(Context c, Perfil p, Log log) {
        if (!temRoot()) {
            log.linha("SEM ROOT: nao da pra trocar o que o jogo le.");
            return false;
        }
        String prop = ferramentaProp();
        log.linha("motor de propriedades: " + prop);
        log.linha("camada 1/5  build.prop (" + p.props.size() + " chaves)");

        int ok = 0;
        for (Map.Entry<String, String> e : p.props.entrySet()) {
            String v = e.getValue().replace("'", "");
            sh(prop + " " + e.getKey() + " '" + v + "'");
            ok++;
        }
        log.linha("  " + ok + " propriedades gravadas");

        log.linha("camada 2/5  serial");
        log.linha("  " + p.serial);

        log.linha("camada 3/5  android_id");
        String pkg = pacoteJogo(c);
        if (pkg == null) {
            log.linha("  jogo nao encontrado, pulando");
        } else {
            log.linha("  " + pkg + ": " + trocarAndroidId(pkg, p.androidId));
        }

        log.linha("camada 4/5  GAID");
        log.linha("  " + p.gaid + "  (precisa do modulo pra o jogo enxergar)");

        log.linha("camada 5/5  IMEI / MAC");
        log.linha("  " + p.imei + "  /  " + p.mac);

        log.linha("fechando o jogo pra ele reler...");
        if (pkg != null) sh("am force-stop " + pkg);

        salvar(c, p);
        log.linha("aplicado. android_id so vale depois de reiniciar.");
        return true;
    }

    /**
     * Troca o android_id do pacote no settings_ssaid.xml (Android 8+).
     * Faz backup .moraesbak uma unica vez.
     */
    static String trocarAndroidId(String pkg, String novoId) {
        final String xml = "/data/system/users/0/settings_ssaid.xml";
        final String bak = xml + ".moraesbak";
        sh("[ -f " + bak + " ] || cp -f " + xml + " " + bak);

        String existe = sh("grep -c '" + pkg + "' " + xml);
        if (existe == null || existe.trim().equals("0")) {
            return "pacote nao esta no ssaid (o jogo nunca rodou)";
        }
        sh("sed -i '/" + pkg.replace(".", "\\.") + "/s/value=\"[0-9a-fA-F]*\"/value=\""
                + novoId + "\"/' " + xml);
        String conf = sh("grep '" + pkg + "' " + xml + " | grep -o 'value=\"[0-9a-fA-F]*\"' | head -1");
        return conf != null && conf.contains(novoId) ? "gravado" : "ATENCAO: nao confirmei";
    }

    /* =====================================================================
     *  MODO STEALTH — grava o perfil pro modulo ler dentro do jogo
     * ===================================================================== */

    public static boolean gravarParaHook(Context c, Perfil p, Log log) {
        String pkg = pacoteJogo(c);
        if (pkg == null) {
            if (log != null) log.linha("jogo nao encontrado");
            return false;
        }
        try {
            File tmp = new File(c.getCacheDir(), "mspoof.tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(p.encode().getBytes("UTF-8"));
            fos.flush();
            fos.close();

            String dir = "/data/data/" + pkg + "/files";
            String destino = dir + "/" + ARQ_HOOK;

            // o dono tem que ser o UID DO JOGO (senao o processo dele nao le o arquivo).
            // /data/data/<pkg> e sempre do uid do app.
            String uid = sh("stat -c %u /data/data/" + pkg);
            if (uid == null || uid.trim().isEmpty() || !uid.trim().matches("\\d+")) {
                if (log != null) log.linha("nao consegui o uid do jogo");
                return false;
            }
            String dono = uid.trim() + ":" + uid.trim();

            sh("mkdir -p " + dir);
            sh("chown " + dono + " " + dir);
            sh("cp -f " + tmp.getAbsolutePath() + " " + destino);
            sh("chown " + dono + " " + destino);
            sh("chmod 644 " + destino);
            String conf = sh("cat " + destino + " | wc -l");
            if (log != null) {
                log.linha("perfil gravado no processo do jogo");
                log.linha("  " + destino + " (" + (conf == null ? "?" : conf.trim()) + " linhas)");
                log.linha("  ative o modulo no LSPosed com escopo \u2192 " + pkg);
            }
            salvar(c, p);
            return true;
        } catch (Exception e) {
            if (log != null) log.linha("erro: " + e.getMessage());
            return false;
        }
    }

    /* =====================================================================
     *  RESTAURAR
     * ===================================================================== */

    public static boolean restaurar(Context c, Log log) {
        if (!temRoot()) {
            log.linha("SEM ROOT: nada a restaurar.");
            return false;
        }
        log.linha("voltando android_id original...");
        String xml = "/data/system/users/0/settings_ssaid.xml";
        String bak = xml + ".moraesbak";
        String r = sh("[ -f " + bak + " ] && cp -f " + bak + " " + xml + " && echo ok");
        log.linha("  ssaid: " + (r == null || r.isEmpty() ? "backup nao encontrado" : r));

        log.linha("voltando propriedades...");
        for (String[] par : new String[][]{
                {"ro.product.brand", android.os.Build.BRAND},
                {"ro.product.manufacturer", android.os.Build.MANUFACTURER},
                {"ro.product.model", android.os.Build.MODEL},
                {"ro.product.device", android.os.Build.DEVICE},
                {"ro.product.name", android.os.Build.PRODUCT},
                {"ro.product.board", android.os.Build.BOARD},
                {"ro.hardware", android.os.Build.HARDWARE},
                {"ro.build.fingerprint", android.os.Build.FINGERPRINT},
                {"ro.build.id", android.os.Build.ID},
                {"ro.build.display.id", android.os.Build.DISPLAY},
                {"ro.build.version.incremental", android.os.Build.VERSION.INCREMENTAL},
                {"ro.build.version.release", android.os.Build.VERSION.RELEASE},
                {"ro.build.version.sdk", String.valueOf(android.os.Build.VERSION.SDK_INT)},
                {"ro.build.type", android.os.Build.TYPE},
                {"ro.build.tags", android.os.Build.TAGS},
                {"ro.build.product", android.os.Build.PRODUCT},
                {"ro.serialno", android.os.Build.getSerial()},
                {"ro.boot.serialno", android.os.Build.getSerial()}
        }) {
            sh(ferramentaProp() + " " + par[0] + " '" + par[1].replace("'", "") + "'");
        }

        String pkg = pacoteJogo(c);
        if (pkg != null) sh("am force-stop " + pkg);
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("perfil").apply();
        log.linha("restaurado. Reinicie pra garantir.");
        return true;
    }

    /* =====================================================================
     *  ROTACAO AUTOMATICA
     * ===================================================================== */

    static final String K_ROT = "rot_min";
    static final String K_ROT_TS = "rot_ts";

    public static int rotacao(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(K_ROT, 0);
    }

    public static void definirRotacao(Context c, int minutos) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putInt(K_ROT, minutos)
                .putLong(K_ROT_TS, System.currentTimeMillis())
                .apply();
    }

    public static String textoRotacao(Context c) {
        int m = rotacao(c);
        return m <= 0 ? "OFF" : m + "min";
    }

    /** chamado pelo vigia: se venceu, gera perfil novo e grava pro hook */
    public static void checarRotacao(Context c) {
        final int m = rotacao(c);
        if (m <= 0) return;
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long ts = sp.getLong(K_ROT_TS, 0);
        if (System.currentTimeMillis() - ts < m * 60_000L) return;
        final Perfil novo = gerar(c);
        sp.edit().putLong(K_ROT_TS, System.currentTimeMillis()).apply();
        new Thread(() -> {
            gravarParaHook(c, novo, null);
            if (temRoot()) aplicarSistema(c, novo, s -> { });
        }).start();
    }

    /* =====================================================================
     *  JOGO
     * ===================================================================== */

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
        // fallback: nome do pacote
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            String pkg = r.activityInfo.packageName.toLowerCase(Locale.US);
            if (pkg.contains("riorise") || pkg.contains("rio.rise")) return r.activityInfo.packageName;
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
        } catch (Exception ignored) { }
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

    /* =====================================================================
     *  ESPACO VIRTUAL
     * ===================================================================== */

    public static List<String[]> clonesInstalados(Context ctx) {
        List<String[]> achados = new ArrayList<>();
        for (String[] c : CLONES) if (existe(ctx, c[0])) achados.add(c);
        return achados;
    }

    public static void abrirPacote(Context ctx, String pkg) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            }
        } catch (Exception ignored) { }
    }

    public static void abrirPlayStore(Context ctx, String busca) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(busca)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(busca)));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Exception ignored) { }
        }
    }
}
