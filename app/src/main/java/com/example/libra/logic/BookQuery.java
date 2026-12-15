package com.example.libra.logic;

import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Option;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Parameter search.json Open Library. Nilai kosong atau null dilewati. */
public final class BookQuery {
    private static final String FIELDS =
            "key,title,author_name,first_publish_year,publisher,isbn,cover_i,number_of_pages_median,subject";

    private BookQuery() {}

    public static Map<String, String> build(String q, String subject, String author, String language,
                                            String isbn, int page) {
        Map<String, String> p = new LinkedHashMap<>();
        put(p, "q", q);
        put(p, "subject", subject);
        put(p, "author", author);
        put(p, "language", language);
        put(p, "isbn", isbn);
        p.put("limit", "20");
        p.put("page", String.valueOf(Math.max(1, page)));
        p.put("fields", FIELDS);
        return p;
    }

    /**
     * Subject daftar awal: kategori dari minat user, atau "science". Minat disimpan tanpa urutan,
     * jadi yang dipakai adalah minat pertama menurut urutan CATALOG.
     */
    public static String trendingSubject(Collection<String> interests) {
        for (Option option : Categories.CATALOG) {
            if (interests.contains(option.label)) return option.value;
        }
        return "science";
    }

    private static void put(Map<String, String> p, String name, String value) {
        if (value != null && !value.trim().isEmpty()) p.put(name, value.trim());
    }
}
