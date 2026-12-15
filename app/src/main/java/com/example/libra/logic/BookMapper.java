package com.example.libra.logic;

import com.example.libra.data.Keys;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.api.dto.OlLanguage;
import com.example.libra.data.api.dto.OlWork;
import com.example.libra.data.model.Book;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Open Library → Book. Setiap field respons dianggap bisa hilang. */
public final class BookMapper {
    public static final String SOURCE = "openlibrary";

    private BookMapper() {}

    public static Book fromDoc(OlDoc d) {
        Book b = new Book();
        b.source = SOURCE;
        b.sourceId = text(d.key);
        b.title = text(d.title).trim();
        b.authors = d.authorName == null ? new ArrayList<String>() : new ArrayList<>(d.authorName);
        b.year = d.firstPublishYear;
        b.publisher = first(d.publisher);
        b.isbn13 = firstIsbn13(d.isbn);
        b.pageCount = d.numberOfPagesMedian == null ? 0 : Math.max(0, d.numberOfPagesMedian);
        b.coverId = d.coverI;
        b.categories = new ArrayList<>();
        if (d.subject != null) {
            for (int i = 0; i < Math.min(3, d.subject.size()); i++) {
                if (d.subject.get(i) != null) b.categories.add(d.subject.get(i));
            }
        }
        return b;
    }

    /** Membuang judul kosong dan menggabungkan hasil dengan judul + penulis pertama yang sama. */
    public static List<Book> dedupe(List<Book> books) {
        List<Book> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Book b : books) {
            String author = b.authors.isEmpty() || b.authors.get(0) == null ? "" : b.authors.get(0);
            if (b.title.isEmpty() || !seen.add(norm(b.title) + "|" + norm(author))) continue;
            out.add(b);
        }
        return out;
    }

    /** Kunci dokumen Firestore; aman karena tanpa "/". */
    public static String key(Book b) { return Keys.of(b.source, b.sourceId); }

    public static String sourceUrl(Book b) { return "https://openlibrary.org" + b.sourceId; }

    /** Ukuran 'M' untuk daftar, 'L' untuk detail. Null bila tidak ada cover. */
    public static String coverUrl(Long coverId, char size) {
        return coverId == null ? null : "https://covers.openlibrary.org/b/id/" + coverId + "-" + size + ".jpg";
    }

    /** description di works/{id}.json bisa String, {type, value}, atau tidak ada. */
    public static String descriptionText(Object description) {
        if (description instanceof String) return (String) description;
        if (description instanceof Map) {
            Object value = ((Map<?, ?>) description).get("value");
            return value == null ? "" : value.toString();
        }
        return "";
    }

    /**
     * Deskripsi dari edisi berbahasa Inggris bila ada — antarmuka aplikasi berbahasa Inggris —
     * lalu dari edisi mana pun; "" bila tidak ada.
     */
    public static String firstEditionDescription(List<OlWork> editions) {
        String any = "";
        if (editions != null) {
            for (OlWork edition : editions) {
                String text = edition == null ? "" : descriptionText(edition.description);
                if (text.isEmpty()) {
                    continue;
                }
                if (isEnglish(edition)) return text;
                if (any.isEmpty()) any = text;
            }
        }
        return any;
    }

    private static boolean isEnglish(OlWork edition) {
        if (edition.languages != null) {
            for (OlLanguage language : edition.languages) {
                if (language != null && "/languages/eng".equals(language.key)) return true;
            }
        }
        return false;
    }

    private static String firstIsbn13(List<String> isbns) {
        if (isbns != null) {
            for (String isbn : isbns) {
                if (isbn != null && isbn.length() == 13) return isbn;
            }
        }
        return "";
    }

    private static String first(List<String> values) {
        return values == null || values.isEmpty() || values.get(0) == null ? "" : values.get(0);
    }

    private static String text(String s) { return s == null ? "" : s; }

    private static String norm(String s) { return s.trim().toLowerCase(Locale.ROOT); }
}
