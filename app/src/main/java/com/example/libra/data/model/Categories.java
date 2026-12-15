package com.example.libra.data.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Daftar pilihan tetap. Value adalah subject Open Library (buku) atau topik bebas (artikel). */
public final class Categories {
    /** Pil bergaya wine yang memindah ke tab Academic dengan filter open access. */
    public static final Option CROSS_TAB = new Option("Open Access Papers", "", true);

    public static final List<String> INTERESTS = Collections.unmodifiableList(Arrays.asList(
            "Technology", "Business", "Science", "Psychology",
            "Literature", "History", "Education", "Personal Development"));

    public static final List<Option> CATALOG = Collections.unmodifiableList(Arrays.asList(
            new Option("Technology", "technology"), new Option("Business", "business"),
            new Option("Science", "science"), new Option("Psychology", "psychology"),
            new Option("Literature", "literature"),
            // "history" saja dibalas 503 oleh Open Library; "world history" selalu berhasil.
            new Option("History", "world history"),
            new Option("Education", "education"), new Option("Personal Development", "self-help")));

    public static final List<Option> BOOK_TOPICS = Collections.unmodifiableList(Arrays.asList(
            new Option("Popular science books", "popular science"), new Option("Science", "science"),
            new Option("Machine Learning & AI", "machine learning", true),
            new Option("Psychology", "psychology"), new Option("Software Architecture", "software architecture"),
            CROSS_TAB));

    public static final List<Option> ACADEMIC_TOPICS = Collections.unmodifiableList(Arrays.asList(
            new Option("Machine Learning", "machine learning"),
            new Option("HCI", "human computer interaction"), CROSS_TAB,
            new Option("Databases", "databases"), new Option("Psychology", "psychology")));

    private Categories() {}
}
