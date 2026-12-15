package com.example.libra.ui.discover;

import android.app.Application;
import android.os.Bundle;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.libra.data.Callback;
import com.example.libra.data.Page;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Option;
import com.example.libra.data.model.Reference;
import com.example.libra.data.repo.OpenAlexRepository;
import com.example.libra.data.repo.OpenLibraryRepository;
import com.example.libra.logic.BookQuery;
import com.example.libra.logic.PaperQuery;
import com.example.libra.util.Prefs;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * State Discover. Dicakupkan ke Activity supaya Home bisa mengatur query/filter lalu memindah tab (SDD §11).
 * Pencarian baru hanya dijalankan saat kriteria dikirim (Enter, pil topik, katalog, filter), bukan tiap ketikan,
 * sesuai batas laju Open Library satu permintaan per detik.
 */
public class DiscoverViewModel extends AndroidViewModel {
    public static final String RESULT_FILTERS = "filters";
    public static final String RESULT_CATALOG = "catalog";

    private static final String STATE_FILTERS = "state_filters";
    private static final int PAGE_SIZE = 20;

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
        /** Jumlah total dari sumber, bukan jumlah yang sudah dimuat. */
        public final long total;
        public final boolean openAccessOnly;
        /** true bila ada query, topik, kategori, atau filter yang aktif. */
        public final boolean filtered;
        /** Topik terpilih atau null. */
        public final Option topic;
        /** Halaman berikutnya sedang dimuat; daftar sudah tampil. */
        public final boolean loadingMore;
        /** Sebab kegagalan bila state ERROR; null selain itu. */
        public final Exception error;

        DiscoverUi(State state, Tab tab, List<Object> results, long total, boolean openAccessOnly,
                   boolean filtered, Option topic, boolean loadingMore, Exception error) {
            this.state = state;
            this.tab = tab;
            this.results = results;
            this.total = total;
            this.openAccessOnly = openAccessOnly;
            this.filtered = filtered;
            this.topic = topic;
            this.loadingMore = loadingMore;
            this.error = error;
        }
    }

    /** Hasil dan status halaman satu tab. Pindah tab tidak memicu permintaan ulang. */
    private static final class Source {
        final List<Object> results = new ArrayList<>();
        Option topic;
        long total;
        /** Naik tiap pencarian baru; respons dari pencarian sebelumnya dibuang. */
        int request;
        /** Versi kriteria saat terakhir dimuat; berbeda dari criteriaVersion berarti hasilnya sudah usang. */
        int criteria;
        int page;
        boolean loaded;
        boolean loadingFirst;
        boolean loadingMore;
        boolean endReached;
        Exception error;
    }

    private final OpenLibraryRepository books = new OpenLibraryRepository();
    private final OpenAlexRepository papers = new OpenAlexRepository();
    private final Map<Tab, Source> sources = new EnumMap<>(Tab.class);
    private final MutableLiveData<DiscoverUi> ui = new MutableLiveData<>(
            new DiscoverUi(State.LOADING, Tab.BOOKS, Collections.emptyList(), 0, false, false, null, false, null));
    private final String defaultSubject;
    private Filters filters = new Filters();
    private Tab tab = Tab.BOOKS;
    private String query = "";
    /** Kategori dari Catalog Sheet (subject), atau null. */
    private String subject;
    /** Naik tiap query, kategori, atau filter berubah; tab lain memuat ulang dengan kriteria baru saat dibuka. */
    private int criteriaVersion;
    /** Kegagalan halaman berikutnya yang belum ditampilkan sebagai Snackbar. */
    private Exception moreError;

    public DiscoverViewModel(Application application) {
        super(application);
        defaultSubject = BookQuery.trendingSubject(Prefs.get(application).pendingInterests());
    }

    public LiveData<DiscoverUi> getUi() {
        return ui;
    }

    public Tab getTab() {
        return tab;
    }

    public Filters getFilters() {
        return filters;
    }

    /** Topik yang sedang dipilih di tab aktif, atau null. */
    public Option getTopic() {
        return source().topic;
    }

    /** Memuat tab aktif bila belum punya hasil atau kriterianya sudah berubah; dipanggil Retry setelah kegagalan. */
    public void load() {
        Source s = source();
        if (needsRefresh(s)) {
            refresh();
        } else {
            publish();
        }
    }

    private boolean needsRefresh(Source s) {
        return !s.loadingFirst && (s.error != null || !s.loaded || s.criteria != criteriaVersion);
    }

    /** Tiap tab menyimpan topik dan hasilnya sendiri. */
    public void setTab(Tab newTab) {
        if (newTab == tab) {
            return;
        }
        tab = newTab;
        load();
    }

    public void submit(String text) {
        query = text == null ? "" : text.trim();
        criteriaVersion++;
        refresh();
    }

    /** Pil topik. "Open Access Papers" di tab Books pindah ke tab Academic. */
    public void setTopic(Option option) {
        if (option == Categories.CROSS_TAB && tab == Tab.BOOKS) {
            tab = Tab.PAPERS;
        }
        source().topic = option;
        refresh();
    }

    /** Kategori dari Catalog Sheet; null atau kosong berarti tanpa kategori. */
    public void setSubject(String value) {
        subject = value == null || value.trim().isEmpty() ? null : value.trim();
        criteriaVersion++;
        refresh();
    }

    public void applyFilters(Filters newFilters) {
        filters = newFilters;
        criteriaVersion++;
        refresh();
    }

    /** Halaman berikutnya dari tab aktif; diabaikan bila sedang memuat atau hasil sudah habis. */
    public void loadMore() {
        Source s = source();
        if (!s.loaded || s.loadingFirst || s.loadingMore || s.endReached || s.error != null
                || s.criteria != criteriaVersion) {
            return;
        }
        s.loadingMore = true;
        fetch(s, s.page + 1);
        publish();
    }

    /** Kegagalan halaman berikutnya yang belum ditampilkan; null bila tidak ada. */
    public Exception takeMoreError() {
        Exception error = moreError;
        moreError = null;
        return error;
    }

    private void refresh() {
        Source s = source();
        s.results.clear();
        s.page = 0;
        s.loaded = false;
        s.endReached = false;
        s.loadingMore = false;
        s.loadingFirst = true;
        s.error = null;
        s.criteria = criteriaVersion;
        fetch(s, 1);
        publish();
    }

    private void fetch(final Source s, final int page) {
        final int id = ++s.request;
        final Tab target = tab;
        if (target == Tab.BOOKS) {
            books.search(bookParams(s, page), new Callback<Page<Book>>() {
                @Override public void onResult(Page<Book> result, Exception error) {
                    deliver(target, s, id, page, result, error);
                }
            });
        } else {
            papers.search(paperParams(s, page), new Callback<Page<Reference>>() {
                @Override public void onResult(Page<Reference> result, Exception error) {
                    deliver(target, s, id, page, result, error);
                }
            });
        }
    }

    private void deliver(Tab target, Source s, int id, int page, Page<?> result, Exception error) {
        if (id != s.request) {
            return;  // kriteria sudah berubah sejak permintaan ini dikirim
        }
        boolean first = page == 1;
        if (first) {
            s.loadingFirst = false;
            s.loaded = true;
        } else {
            s.loadingMore = false;
        }
        if (error != null) {
            if (first) s.error = error;
            else moreError = error;
        } else {
            if (first) s.total = result.total;
            s.results.addAll(result.items);
            s.page = page;
            s.endReached = result.items.size() < PAGE_SIZE;
        }
        if (target == tab) {
            publish();
        }
    }

    /** Tanpa query dan tanpa kategori, daftar awal memakai kategori dari minat user. */
    private Map<String, String> bookParams(Source s, int page) {
        // ponytail: pil topik menang atas kategori katalog; kirim dua parameter subject bila keduanya perlu digabung.
        String category = s.topic != null ? s.topic.value
                : subject != null ? subject : query.isEmpty() ? defaultSubject : null;
        Map<String, String> p = BookQuery.build(query, category, filters.author, filters.language,
                filters.doiOrIsbn, page);
        if (filters.year > 0) {
            p.put("first_publish_year", String.valueOf(filters.year));
        }
        return p;
    }

    /** Tanpa kriteria apa pun, daftar awal adalah artikel open access tahun ini yang paling banyak dikutip. */
    private Map<String, String> paperParams(Source s, int page) {
        if (trending(s)) {
            return PaperQuery.trending(LocalDate.now().getYear(), page);
        }
        boolean topicSearch = s.topic != null && s.topic != Categories.CROSS_TAB;
        String topicFilter = topicSearch ? s.topic.value : subject;
        boolean oaOnly = filters.openAccessOnly || s.topic == Categories.CROSS_TAB;
        return PaperQuery.build(query, filters.author, filters.yearFrom, filters.yearTo, filters.doiOrIsbn,
                oaOnly, topicFilter == null ? "" : "title_and_abstract.search:" + topicFilter, page);
    }

    /** True bila tab Academic tidak punya kriteria apa pun, sehingga daftar awalnya seluruhnya open access. */
    private boolean trending(Source s) {
        boolean topicSearch = s.topic != null && s.topic != Categories.CROSS_TAB;
        return query.isEmpty() && !topicSearch && subject == null && filters.author.isEmpty()
                && filters.yearFrom == 0 && filters.yearTo == 0 && filters.doiOrIsbn.isEmpty();
    }

    private void publish() {
        Source s = source();
        State state;
        if (s.loadingFirst || !s.loaded) {
            state = State.LOADING;
        } else if (s.error != null) {
            state = State.ERROR;
        } else {
            state = s.results.isEmpty() ? State.EMPTY : State.CONTENT;
        }
        boolean oaOnly = filters.openAccessOnly || s.topic == Categories.CROSS_TAB || trending(s);
        boolean filtered = !query.isEmpty() || s.topic != null || subject != null || !filters.isEmpty();
        ui.setValue(new DiscoverUi(state, tab, Collections.unmodifiableList(new ArrayList<>(s.results)),
                s.total, tab == Tab.PAPERS && oaOnly, filtered, s.topic, s.loadingMore, s.error));
    }

    private Source source() {
        Source s = sources.get(tab);
        if (s == null) {
            s = new Source();
            sources.put(tab, s);
        }
        return s;
    }
}
