package com.example.libra.ui.discover;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.DummyData;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;

/** State Book Detail: buku yang dibuka dan entri raknya (null bila belum ada di rak). */
public class BookDetailViewModel extends ViewModel {
    private final MutableLiveData<Book> book = new MutableLiveData<>();
    private final MutableLiveData<ShelfEntry> entry = new MutableLiveData<>();

    public LiveData<Book> getBook() {
        return book;
    }

    public LiveData<ShelfEntry> getEntry() {
        return entry;
    }

    public void load(Book value) {
        book.setValue(value);
        entry.setValue(DummyData.findEntry(value.key()));
    }

    public void setStatus(Book value, ReadingStatus status) {
        DummyData.setStatus(value, status);
        entry.setValue(DummyData.findEntry(value.key()));
    }

    public void remove(Book value) {
        DummyData.remove(value.key());
        entry.setValue(null);
    }
}
