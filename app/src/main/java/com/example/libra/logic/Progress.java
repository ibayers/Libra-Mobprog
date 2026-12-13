package com.example.libra.logic;

import java.util.Locale;

/** Progres membaca. Total halaman tidak diketahui (<= 0) selalu berarti 0%. */
public final class Progress {
    private Progress() {}

    /** 0..100, dibulatkan. */
    public static int percent(int current, int total) {
        return total <= 0 ? 0 : (int) Math.round(clamp(current, total) * 100.0 / total);
    }

    /** "37.5%" atau "26%"; string kosong bila total tidak diketahui. */
    public static String percentText(int current, int total) {
        if (total <= 0) {
            return "";
        }
        double p = clamp(current, total) * 100.0 / total;
        return p == Math.rint(p) ? Math.round(p) + "%" : String.format(Locale.US, "%.1f%%", p);
    }

    /** Halaman tersisa, tidak pernah negatif. */
    public static int remaining(int current, int total) {
        return Math.max(0, total - Math.max(0, current));
    }

    public static boolean isFinished(int current, int total) {
        return total > 0 && current >= total;
    }

    private static int clamp(int current, int total) {
        return Math.max(0, Math.min(current, total));
    }
}
