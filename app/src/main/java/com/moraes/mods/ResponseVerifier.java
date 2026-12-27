package com.moraes.mods;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

public final class ResponseVerifier {
    private static final String PUBLIC_KEY_B64 = "echo
MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEk70PzsUK2slOtu4XZSbCWUcgXzuhECpzkny1eeV1JOEutq4HcNDj56iAZao8ok8SbgmiiqvJAv2FKw0+4OJdvQ==";

    private ResponseVerifier() {}

    public static boolean verify(String rawBody, String signatureB64) {
        if (rawBody == null || signatureB64 == null || signatureB64.isEmpty()) {
            return false;
        }
        try {
            byte[] keyBytes = Base64.decode(PUBLIC_KEY_B64, Base64.NO_WRAP);
            PublicKey pub = KeyFactory.getInstance("EC")
                    .generatePublic(new X509EncodedKeySpec(keyBytes));

            byte[] rawSig = Base64.decode(signatureB64, Base64.NO_WRAP);
            byte[] derSig = rawSig.length == 64 ? p1363ToDer(rawSig) : rawSig;

            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(pub);
            verifier.update(rawBody.getBytes(StandardCharsets.UTF_8));
            return verifier.verify(derSig);
        } catch (Exception e) {
            return false;
        }
    }

    // Converte assinatura raw (r||s, 64 bytes) do Cloudflare Worker para DER (Android)
    private static byte[] p1363ToDer(byte[] raw) {
        byte[] r = trimAndPadPositive(Arrays.copyOfRange(raw, 0, 32));
        byte[] s = trimAndPadPositive(Arrays.copyOfRange(raw, 32, 64));
        int len = 2 + r.length + 2 + s.length;
        byte[] der = new byte[2 + len];
        int i = 0;
        der[i++] = 0x30;
        der[i++] = (byte) len;
        der[i++] = 0x02;
        der[i++] = (byte) r.length;
        System.arraycopy(r, 0, der, i, r.length);
        i += r.length;
        der[i++] = 0x02;
        der[i++] = (byte) s.length;
        System.arraycopy(s, 0, der, i, s.length);
        return der;
    }

    private static byte[] trimAndPadPositive(byte[] v) {
        int start = 0;
        while (start < v.length - 1 && v[start] == 0) start++;
        byte[] trimmed = Arrays.copyOfRange(v, start, v.length);
        if ((trimmed[0] & 0x80) != 0) {
            byte[] out = new byte[trimmed.length + 1];
            System.arraycopy(trimmed, 0, out, 1, trimmed.length);
            return out;
        }
        return trimmed;
    }
}
