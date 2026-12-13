package com.example.libra.logic;

/** Validasi form auth. Validasi di klien hanya untuk UX; Firebase memvalidasi ulang di server. */
public final class AuthValidator {
    public static final int MIN_PASSWORD = 8;

    public enum Error { NONE, REQUIRED, EMAIL, PASSWORD_SHORT, MISMATCH, TERMS }

    private AuthValidator() {}

    public static Error name(String name) {
        return isBlank(name) ? Error.REQUIRED : Error.NONE;
    }

    public static Error email(String email) {
        if (isBlank(email)) {
            return Error.REQUIRED;
        }
        String e = email.trim();
        int at = e.indexOf('@');
        boolean ok = at > 0 && at == e.lastIndexOf('@') && at < e.length() - 1
                && e.indexOf(' ') < 0 && e.indexOf('.', at + 1) > at + 1;
        return ok ? Error.NONE : Error.EMAIL;
    }

    public static Error password(String password) {
        if (isBlank(password)) {
            return Error.REQUIRED;
        }
        return password.length() >= MIN_PASSWORD ? Error.NONE : Error.PASSWORD_SHORT;
    }

    /** Validasi register; error pertama sesuai urutan field di form dikembalikan. */
    public static Error registration(String name, String email, String password, String confirm, boolean termsAccepted) {
        Error e = name(name);
        if (e == Error.NONE) {
            e = email(email);
        }
        if (e == Error.NONE) {
            e = password(password);
        }
        if (e == Error.NONE && !password.equals(confirm)) {
            e = Error.MISMATCH;
        }
        if (e == Error.NONE && !termsAccepted) {
            e = Error.TERMS;
        }
        return e;
    }

    public static Error login(String email, String password) {
        Error e = email(email);
        return e == Error.NONE ? password(password) : e;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
