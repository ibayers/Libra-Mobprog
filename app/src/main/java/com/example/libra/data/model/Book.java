package com.example.libra.data.model;

import com.example.libra.data.Keys;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Buku dari katalog. Metadata disalin agar rak tetap bisa ditampilkan tanpa jaringan. */
public class Book implements Serializable {
    public String source = "";
    public String sourceId = "";
    public String title = "";
    public List<String> authors = new ArrayList<>();
    /** null bila tahun terbit tidak diketahui. */
    public Integer year;
    public String publisher = "";
    public String isbn13 = "";
    /** 0 bila jumlah halaman tidak diketahui. */
    public int pageCount;
    public Long coverId;
    public List<String> categories = new ArrayList<>();

    public String authorText() {
        return String.join(", ", authors);
    }

    /** Kunci dokumen rak (satu buku = satu entri). */
    public String key() {
        return Keys.of(source, sourceId);
    }
}
