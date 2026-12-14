package com.example.libra.ui.discover;

import android.os.Bundle;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.Batch;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Option;
import com.example.libra.data.model.Reference;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * State Discover. Dicakupkan ke Activity supaya Home bisa mengatur query/filter lalu memindah tab (SDD §11).
 * Pencarian dijalankan saat dikirim, bukan tiap ketikan.
 */
public class DiscoverViewModel extends ViewModel {
    public static final String RESULT_FILTERS = "filters";
    public static final String RESULT_CATALOG = "catalog";

    private static final String STATE_FILTERS = "state_filters";

    public enum Tab { BOOKS, PAPERS }

    public enum State { LOADING, CONTENT, EMPTY, ERROR }

    /** Pilihan di FilterSheet. Nilai kosong atau 0 berarti tidak dipakai. */
    public static final class Filters implements Serializable {
        public String author = "";
        public String language = "";
        public int year;
        public int yearFrom;
        public int yearTo;
        public String doiOrIsbn = "";
        public boolean openAccessOnly;

        public boolean isEmpty() {
            return author.isEmpty() && language.isEmpty() && year == 0 && yearFrom == 0 && yearTo == 0
                    && doiOrIsbn.isEmpty() && !openAccessOnly;
        }

        void writeTo(Bundle bundle) {
            bundle.putSerializable(STATE_FILTERS, this);
        }

        static Filters from(Bundle bundle) {
            Filters saved = (Filters) bundle.getSerializable(STATE_FILTERS);
            return saved != null ? saved : new Filters();
        }
    }

    /** Satu baris state Discover yang lengkap; Fragment hanya merender isinya. */
    public static final class DiscoverUi {
        public final State state;
        public final Tab tab;
        public final List<Object> results;
        public final int total;
        public final boolean openAccessOnly;
        /** true bila ada query, topik, kategori, atau filter yang aktif. */
        public final boolean filtered;
        /** Topik terpilih atau null. */
        public final Option topic;

        DiscoverUi(State state, Tab tab, List<Object> results, int total, boolean openAccessOnly,
                   boolean filtered, Option topic) {
            this.state = state;
            this.tab = tab;
            this.results = results;
            this.total = total;
            this.openAccessOnly = openAccessOnly;
            this.filtered = filtered;
            this.topic = topic;
        }
    }

    private final MutableLiveData<DiscoverUi> ui =
            new MutableLiveData<>(new DiscoverUi(State.LOADING, Tab.BOOKS, Collections.emptyList(), 0,
                    false, false, null));
    private Batch pending;
    private List<Book> books = Collections.emptyList();
    private List<Reference> references = Collections.emptyList();
    private Filters filters = new Filters();
    private Tab tab = Tab.BOOKS;
    private Option topic;
    private String query = "";
    /** Kategori dari Catalog Sheet (subject), atau null. */
    private String subject;

    public LiveData<DiscoverUi> getUi() {
        return ui;
    }

    public Tab getTab() {
        return tab;
    }

    public Filters getFilters() {
        return filters;
    }

    /** Topik yang sedang dipilih atau null. */
    public Option getTopic() {
        return topic;
    }

    /** Memuat kedua sumber bersamaan; spinner hanya tampil bila belum ada data. */
    public void load() {
        if (pending != null) {
            return;
        }
        boolean hasData = !books.isEmpty() && !references.isEmpty();
        if (!hasData) {
            ui.setValue(new DiscoverUi(State.LOADING, tab, Collections.emptyList(), 0, false, false, topic));
        }
        pending = new Batch(2, () -> {
            Batch batch = pending;
            pending = null;
            ui.setValue(batch.isFailed()
                    ? new DiscoverUi(State.ERROR, tab, Collections.emptyList(), 0, false, false, topic)
                    : build());
        });
        DummyData.books(pending.then(value -> books = value));
        DummyData.references(pending.then(value -> references = value));
    }

    /** Tiap tab punya daftar topik sendiri, jadi topik direset saat pindah tab. */
    public void setTab(Tab newTab) {
        if (newTab == tab) {
            return;
        }
        tab = newTab;
        topic = null;
        republish();
    }

    public void submit(String text) {
        query = text == null ? "" : text.trim();
        republish();
    }

    public void setTopic(Option option) {
        if (option == Categories.CROSS_TAB && tab == Tab.BOOKS) {
            tab = Tab.PAPERS;
        }
        topic = option;
        republish();
    }

    public void setSubject(String value) {
        subject = value;
        republish();
    }

    public void applyFilters(Filters newFilters) {
        filters = newFilters;
        republish();
    }

    private void republish() {
        if (books.isEmpty() && references.isEmpty()) {
            load();
            return;
        }
        ui.setValue(build());
    }

    private DiscoverUi build() {
        String needle = query.toLowerCase(Locale.ROOT);
        boolean oaOnly = filters.openAccessOnly || topic == Categories.CROSS_TAB;
        List<Object> out = new ArrayList<>();
        if (tab == Tab.BOOKS) {
            for (Book b : books) {
                if (matchesBook(b, needle)) {
                    out.add(b);
                }
            }
        } else {
            for (Reference r : references) {
                if (matchesPaper(r, needle, oaOnly)) {
                    out.add(r);
                }
            }
        }
        boolean filtered = !needle.isEmpty() || topic != null || subject != null || !filters.isEmpty();
        State state = out.isEmpty() ? State.EMPTY : State.CONTENT;
        return new DiscoverUi(state, tab, Collections.unmodifiableList(out), out.size(),
                tab == Tab.PAPERS && oaOnly, filtered, topic);
    }

    private boolean matchesBook(Book b, String needle) {
        if (topic != null && !mentions(b.title, b.categories, topic.value)) {
            return false;
        }
        if (subject != null && !mentions(b.title, b.categories, subject)) {
            return false;
        }
        if (!needle.isEmpty() && !mentions(b.title + " " + b.authorText(), b.categories, needle)) {
            return false;
        }
        if (!filters.author.isEmpty() && !b.authorText().toLowerCase(Locale.ROOT)
                .contains(filters.author.toLowerCase(Locale.ROOT))) {
            return false;
        }
        if (filters.year > 0 && (b.year == null || b.year != filters.year)) {
            return false;
        }
        if (!filters.doiOrIsbn.isEmpty() && !b.isbn13.contains(filters.doiOrIsbn)) {
            return false;
        }
        return true;
    }

    private boolean matchesPaper(Reference r, String needle, boolean oaOnly) {
        if (oaOnly && !r.openAccess) {
            return false;
        }
        if (topic != null && !mentions(r.title, Collections.emptyList(), topic.value)) {
            return false;
        }
        if (!needle.isEmpty() && !(r.title + " " + r.authorText()).toLowerCase(Locale.ROOT).contains(needle)) {
            return false;
        }
        if (!filters.author.isEmpty() && !r.authorText().toLowerCase(Locale.ROOT)
                .contains(filters.author.toLowerCase(Locale.ROOT))) {
            return false;
        }
        if (r.year == null) {
            if (filters.yearFrom > 0 || filters.yearTo > 0) {
                return false;
            }
        } else {
            if (filters.yearFrom > 0 && r.year < filters.yearFrom) {
                return false;
            }
            if (filters.yearTo > 0 && r.year > filters.yearTo) {
                return false;
            }
        }
        if (!filters.doiOrIsbn.isEmpty()
                && !(r.doi + " " + r.isbn13).toLowerCase(Locale.ROOT).contains(filters.doiOrIsbn.toLowerCase(Locale.ROOT))) {
            return false;
        }
        return true;
    }

    /** Semua kata value harus muncul di judul atau kategori. */
    private static boolean mentions(String text, List<String> categories, String value) {
        String haystack = (text + " " + String.join(" ", categories)).toLowerCase(Locale.ROOT);
        for (String token : value.toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!token.isEmpty() && !haystack.contains(token)) {
                return false;
            }
        }
        return true;
    }
}
