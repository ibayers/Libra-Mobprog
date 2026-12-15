package com.example.libra.data.api;

/** Respons HTTP tidak sukses (4xx / 5xx). */
public final class ApiException extends Exception {
    public final int code;

    public ApiException(int code) {
        super("HTTP " + code);
        this.code = code;
    }

    /** Kuota habis atau akses ditolak — bukan kesalahan pengguna. */
    public boolean isQuota() { return code == 403 || code == 429; }
}
