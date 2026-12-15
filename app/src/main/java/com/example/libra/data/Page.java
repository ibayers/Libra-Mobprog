package com.example.libra.data;

import java.util.List;

/** Satu halaman hasil: item + jumlah total dari sumber. */
public final class Page<T> {
    public final List<T> items;
    public final long total;

    public Page(List<T> items, long total) {
        this.items = items;
        this.total = total;
    }
}
