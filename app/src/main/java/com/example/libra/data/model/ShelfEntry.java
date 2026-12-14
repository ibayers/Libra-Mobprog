package com.example.libra.data.model;

import java.io.Serializable;

/** Satu buku di rak user. Waktu dalam epoch millis, 0 = tidak ada. */
public class ShelfEntry implements Serializable {
    public String id;
    public Book book;
    public ReadingStatus status = ReadingStatus.WANT_TO_READ;
    public int currentPage;
    public int totalPages;
    public long addedAt;
    public long updatedAt;
    public long finishedAt;

    public static ShelfEntry of(Book book) {
        ShelfEntry e = new ShelfEntry();
        e.id = book.key();
        e.book = book;
        e.totalPages = book.pageCount;
        e.addedAt = System.currentTimeMillis();
        e.updatedAt = e.addedAt;
        return e;
    }
}
