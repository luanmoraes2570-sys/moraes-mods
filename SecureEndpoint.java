package com.moraes.mods;

import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class SecureEndpoint {
    private static final String ALLOWED_HOST = "moraes-keys.luanmoraes2570.workers.dev";
    private static final Set<String> ALLOWED_PATHS = new HashSet<>(Arrays.asList(
            "/api/login",
            "/api/check",
            "/api/heartbeat",
            "/api/integrity"
    ));

    private SecureEndpoint() {}

    public static URL validate(String rawUrl) {
        try {
            URI uri = URI.create(rawUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new SecurityException("Protocolo não permitido");
            }
            if (!ALLOWED_HOST.equalsIgnoreCase(uri.getHost())) {
                throw new SecurityException("Host não autorizado");
            }
            int port = uri.getPort();
            if (port != -1 && port != 443) {
                throw new SecurityException("Porta não permitida");
            }
            if (uri.getUserInfo() != null) {
                throw new SecurityException("UserInfo não permitido");
            }
            String path = uri.getPath();
            if (path == null || !ALLOWED_PATHS.contains(path)) {
                throw new SecurityException("Path não autorizado: " + path);
            }
            return uri.toURL();
        } catch (Exception e) {
            throw new SecurityException("URL bloqueada pela allowlist", e);
        }
    }
}
