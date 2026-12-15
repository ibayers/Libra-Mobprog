package com.example.libra.ui.discover;

import android.text.Html;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.DummyData;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.data.repo.OpenLibraryRepository;

/** State Book Detail: buku yang dibuka, deskripsi aslinya, dan entri raknya (null bila belum ada di rak). */
public class BookDetailViewModel extends ViewModel {
    private final MutableLiveData<Book> book = new MutableLiveData<>();
    private final MutableLiveData<String> description = new MutableLiveData<>("");
    private final MutableLiveData<ShelfEntry> entry = new MutableLiveData<>();
    private final OpenLibraryRepository source = new OpenLibraryRepository();

    public LiveData<Book> getBook() {
        return book;
    }

    /** Deskripsi tanpa HTML; string kosong bila tidak tersedia atau gagal dimuat. */
    public LiveData<String> getDescription() {
        return description;
    }

    public LiveData<ShelfEntry> getEntry() {
        return entry;
    }

    public void load(Book value) {
        book.setValue(value);
        entry.setValue(DummyData.findEntry(value.key()));
        description.setValue("");
        source.description(value, (raw, error) -> description.setValue(plain(raw)));
    }

    public void setStatus(Book value, ReadingStatus status) {
        DummyData.setStatus(value, status);
        entry.setValue(DummyData.findEntry(value.key()));
    }

    public void remove(Book value) {
        DummyData.remove(value.key());
        entry.setValue(null);
    }

    private static String plain(String html) {
        return html.isEmpty() ? "" : Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString().trim();
    }
}
