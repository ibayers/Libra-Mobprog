package com.example.libra.data;

/** Hasil operasi asinkron: tepat satu dari value / error yang bernilai null. */
public interface Callback<T> {
    void onResult(T value, Exception error);
}
