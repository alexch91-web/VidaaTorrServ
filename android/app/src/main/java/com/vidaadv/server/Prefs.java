package com.vidaadv.server;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

public final class Prefs {
    private static final String NAME = "vidaa_dv_prefs";

    public static SharedPreferences get(Context ctx) {
        return ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String getLang(Context ctx) {
        String saved = get(ctx).getString("lang", null);
        if (saved != null && Strings.isSupported(saved)) return saved;
        String sys = Locale.getDefault().getLanguage();
        if ("uk".equals(sys) || "be".equals(sys)) return "ru";
        return Strings.isSupported(sys) ? sys : "en";
    }

    public static void setLang(Context ctx, String lang) {
        get(ctx).edit().putString("lang", Strings.isSupported(lang) ? lang : "en").apply();
    }

    public static int getProxyPort(Context ctx) {
        return get(ctx).getInt("proxy_port", 8091);
    }

    public static int getTorrPort(Context ctx) {
        return get(ctx).getInt("torr_port", 8090);
    }

    public static String getFormat(Context ctx) {
        return get(ctx).getString("format", "mkv");
    }

    public static boolean isStripSubs(Context ctx) {
        return get(ctx).getBoolean("strip_subs", true);
    }

    public static boolean isAutoStart(Context ctx) {
        return get(ctx).getBoolean("auto_start", true);
    }

    public static void save(Context ctx, int proxyPort, int torrPort, String format, boolean stripSubs, boolean autoStart) {
        get(ctx).edit()
                .putInt("proxy_port", proxyPort)
                .putInt("torr_port", torrPort)
                .putString("format", format)
                .putBoolean("strip_subs", stripSubs)
                .putBoolean("auto_start", autoStart)
                .apply();
    }
}
