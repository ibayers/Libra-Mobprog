package com.example.libra.data;

public final class Keys {
    private Keys() {}

    /** ID dokumen Firestore dari beberapa bagian; aman karena hanya berisi huruf, angka, dan "_". */
    public static String of(String... parts) {
        return String.join("_", parts).replaceAll("[^A-Za-z0-9]+", "_");
    }
}
