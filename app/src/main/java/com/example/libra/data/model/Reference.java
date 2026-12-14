package com.example.libra.data.model;

import com.example.libra.data.Keys;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Artikel atau buku yang dipakai sebagai sumber di sebuah project. */
public class Reference implements Serializable {
    public static final String BOOK = "BOOK";
    public static final String PAPER = "PAPER";

    public String id;
    public String type = PAPER;
    public String source = "";
    public String sourceId = "";
    public String title = "";
    public List<String> authors = new ArrayList<>();
    public Integer year;
    /** Jurnal atau penerbit. */
    public String publisher = "";
    public String doi = "";
    public String isbn13 = "";
    public String url = "";
    public String pdfUrl = "";
    public boolean openAccess;
    public String abstractText = "";
    public long citedBy;
    public Long coverId;
    public boolean read;
    public List<String> projectIds = new ArrayList<>();
    public long addedAt;

    public String authorText() {
        return String.join(", ", authors);
    }

    /** Tiga nama pertama + "et al." bila lebih: "Vaswani, A., Shazeer, N., Parmar, N., et al." */
    public String shortAuthors() {
        int shown = Math.min(3, authors.size());
        String text = String.join(", ", authors.subList(0, shown));
        return authors.size() > shown ? text + ", et al." : text;
    }

    /** "NeurIPS · 2017" — venue atau tahun yang tidak ada dilewati. */
    public String venueAndYear() {
        if (publisher.isEmpty()) return year == null ? "" : String.valueOf(year);
        return year == null ? publisher : publisher + " · " + year;
    }

    /** Kunci dokumen: DOI dulu, lalu ISBN, lalu ID sumber — supaya sumber yang sama tidak dobel. */
    public String key() {
        String id = !doi.isEmpty() ? doi : !isbn13.isEmpty() ? isbn13 : sourceId;
        return Keys.of(source, id);
    }

    public static Reference fromBook(Book b) {
        Reference r = new Reference();
        r.type = BOOK;
        r.source = b.source;
        r.sourceId = b.sourceId;
        r.title = b.title;
        r.authors = new ArrayList<>(b.authors);
        r.year = b.year;
        r.publisher = b.publisher;
        r.isbn13 = b.isbn13;
        r.coverId = b.coverId;
        r.url = "https://openlibrary.org/search?q=" + b.title.replace(' ', '+');
        return r;
    }
}
