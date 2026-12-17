package com.babytaps.app;

import android.content.SharedPreferences;

import java.util.Locale;

/** The app's language (Arabic or English), chosen in the parent menu. Spoken names follow it too. */
public final class L {
    public static final int AR = 0, EN = 1;
    public static final String[] LABELS = {"العربية", "English"};
    public static int lang = AR;

    private L() { }

    public static void load(SharedPreferences prefs) {
        int def = "ar".equals(Locale.getDefault().getLanguage()) ? AR : EN;
        lang = prefs.getInt("lang", def);
        if (lang != AR && lang != EN) lang = AR;
    }

    public static void set(SharedPreferences prefs, int l) {
        lang = l;
        prefs.edit().putInt("lang", l).apply();
    }

    /** Picks the text for the current language. */
    public static String t(String ar, String en) {
        return lang == EN ? en : ar;
    }

    public static boolean rtl() {
        return lang == AR;
    }
}
