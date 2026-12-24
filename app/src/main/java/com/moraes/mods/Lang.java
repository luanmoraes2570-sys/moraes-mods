package com.moraes.mods;

import android.content.Context;
import android.content.SharedPreferences;

public final class Lang {
    private static final String PREF = "moraes_lang";
    private static final String KEY = "code";

    private Lang() {}

    public static String get(Context ctx) {
        if (ctx == null) return "pt";
        SharedPreferences p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String c = p.getString(KEY, "pt");
        return c == null ? "pt" : c;
    }

    public static void set(Context ctx, String code) {
        if (ctx == null || code == null) return;
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, code)
                .apply();
    }

    public static String t(Context ctx, String pt, String en, String es, String fr, String id) {
        String c = get(ctx);
        if ("en".equals(c)) return en;
        if ("es".equals(c)) return es;
        if ("fr".equals(c)) return fr;
        if ("id".equals(c)) return id;
        return pt;
    }
}