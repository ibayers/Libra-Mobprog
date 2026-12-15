package com.example.libra.ui.mybooks;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.DummyData;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** State My Books: rak dalam memori dengan filter, cari, dan sort. */
public class MyBooksViewModel extends ViewModel {
    public enum State { LOADING, CONTENT, ERROR }

    public static final class ShelfUi {
        public final State state;
        public final List<ShelfEntry> entries;

        ShelfUi(State state, List<ShelfEntry> entries) {
            this.state = state;
            this.entries = entries;
        }
    }

    private final MutableLiveData<ShelfUi> ui = new MutableLiveData<>(new ShelfUi(State.LOADING,
            Collections.emptyList()));
    private List<ShelfEntry> shelf = Collections.emptyList();
    private ReadingStatus filter;
    private String query = "";
    private String sort = "added";

    public LiveData<ShelfUi> getUi() {
        return ui;
    }

    public void load() {
        ui.setValue(new ShelfUi(State.LOADING, Collections.emptyList()));
        DummyData.shelf((entries, error) -> {
            if (error != null) {
                ui.setValue(new ShelfUi(State.ERROR, Collections.emptyList()));
                return;
            }
            shelf = entries;
            publish();
        });
    }

    public void setFilter(ReadingStatus status) {
        filter = status;
        publish();
    }

    public void setQuery(String text) {
        query = text == null ? "" : text.trim();
        publish();
    }

    public void setSort(String key) {
        sort = key;
        publish();
    }

    public void setStatus(Book book, ReadingStatus status) {
        DummyData.setStatus(book, status);
        publish();
    }

    public void remove(Book book) {
        DummyData.remove(book.key());
        publish();
    }

    private void publish() {
        List<ShelfEntry> out = new ArrayList<>();
        String needle = query.toLowerCase(Locale.ROOT);
        for (ShelfEntry e : shelf) {
            if (filter != null && e.status != filter) {
                continue;
            }
            if (!needle.isEmpty() && !(e.book.title + " " + e.book.authorText()).toLowerCase(Locale.ROOT)
                    .contains(needle)) {
                continue;
            }
            out.add(e);
        }
        sort(out);
        ui.setValue(new ShelfUi(State.CONTENT, Collections.unmodifiableList(out)));
    }

    private void sort(List<ShelfEntry> out) {
        switch (sort) {
            case "title":
                out.sort((a, b) -> a.book.title.compareToIgnoreCase(b.book.title));
                break;
            case "author":
                out.sort((a, b) -> a.book.authorText().compareToIgnoreCase(b.book.authorText()));
                break;
            case "progress":
                out.sort((a, b) -> Integer.compare(percent(b), percent(a)));
                break;
            default:
                out.sort((a, b) -> Long.compare(b.addedAt, a.addedAt));
        }
    }

    private static int percent(ShelfEntry e) {
        return e.totalPages > 0 ? Math.round(e.currentPage * 100f / e.totalPages) : 0;
    }
}
