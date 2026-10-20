package com.moraes.mods;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class KeyCheck {
    static final String SECRET = "F6C656B69DD077EDD3CEE43A";
    public static final int INVALID = -1000;
    public static final int EXPIRED = -1;

    static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes("UTF-8"), "HmacSHA256"));
            byte[] h = mac.doFinal(data.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) sb.append(String.format("%02X", h[i]));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static LocalDate expiracao(String key) {
        if (key == null) return null;
        String[] p = key.trim().toUpperCase().split("-");
        if (p.length != 4 || !p[0].equals("MORAES")) return null;
        if (!sign(p[1] + "-" + p[2]).equals(p[3])) return null;
        try {
            return LocalDate.parse(p[1], DateTimeFormatter.ofPattern("yyMMdd"));
        } catch (Exception e) {
            return null;
        }
    }

    // Dias restantes (0 = vence hoje), EXPIRED se venceu, INVALID se a chave nao existe
    public static int diasRestantes(String key) {
        LocalDate exp = expiracao(key);
        if (exp == null) return INVALID;
        long d = ChronoUnit.DAYS.between(LocalDate.now(), exp);
        return d < 0 ? EXPIRED : (int) d;
    }

    public static String dataExpiracao(String key) {
        LocalDate exp = expiracao(key);
        return exp == null ? "-" : exp.toString();
    }
}
