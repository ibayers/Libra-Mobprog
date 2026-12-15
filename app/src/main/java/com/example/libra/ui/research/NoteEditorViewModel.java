package com.example.libra.ui.research;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.Batch;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Note;
import com.example.libra.data.model.Reference;
import com.example.libra.data.model.ShelfEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** State Notes Editor: note yang sedang ditulis dan daftar sumber yang bisa dipilih. */
public class NoteEditorViewModel extends ViewModel {
    /** Satu pilihan di dialog sumber: reference project atau buku di rak. */
    public static final class Source {
        public final String kind;
        public final String id;
        public final String label;

        Source(String kind, String id, String label) {
            this.kind = kind;
            this.id = id;
            this.label = label;
        }
    }

    private final MutableLiveData<List<Source>> sources = new MutableLiveData<>(Collections.emptyList());
    private final Map<String, String> names = new HashMap<>();
    private Note note = new Note();
    private String projectId;
    private Batch pending;

    public LiveData<List<Source>> getSources() {
        return sources;
    }

    /** @param existing null untuk note baru. @param preselected reference yang membuka editor ini. */
    public void start(String value, @Nullable Note existing, @Nullable Reference preselected) {
        projectId = value;
        note = existing != null ? existing : new Note();
        note.projectId = projectId;
        if (existing == null && preselected != null) {
            note.sourceKind = Note.SOURCE_REFERENCE;
            note.sourceId = preselected.id;
        }
        loadSources();
    }

    public Note note() {
        return note;
    }

    /** Nama sumber terpilih, atau null bila belum ada sumber. */
    public String sourceName() {
        return note.sourceKind == null ? null : names.get(key(note.sourceKind, note.sourceId));
    }

    public void setSource(Source source) {
        note.sourceKind = source.kind;
        note.sourceId = source.id;
        note.sourcePage = null;
    }

    public void setPage(@Nullable String page) {
        note.sourcePage = page == null || page.isEmpty() ? null : page;
    }

    /** Menyimpan ke penyimpanan di memori (fase ini DummyData; plan 3 menggantinya lewat repository). */
    public void save(String title, String bodyHtml) {
        note.title = title.trim();
        note.bodyHtml = bodyHtml;
        DummyData.saveNote(note);
    }

    private void loadSources() {
        if (pending != null) {
            return;
        }
        pending = new Batch(2, () -> {
            pending = null;
            publish();
        });
        DummyData.references(pending.then(value -> {
            references.clear();
            for (Reference r : value) {
                if (r.projectIds.contains(projectId)) {
                    references.add(r);
                }
            }
        }));
        DummyData.shelf(pending.then(value -> {
            shelf.clear();
            shelf.addAll(value);
        }));
    }

    private final List<Reference> references = new ArrayList<>();
    private final List<ShelfEntry> shelf = new ArrayList<>();

    private void publish() {
        names.clear();
        List<Source> list = new ArrayList<>();
        for (Reference r : references) {
            names.put(key(Note.SOURCE_REFERENCE, r.id), r.title);
            list.add(new Source(Note.SOURCE_REFERENCE, r.id, r.title));
        }
        for (ShelfEntry e : shelf) {
            names.put(key(Note.SOURCE_BOOK, e.id), e.book.title);
            list.add(new Source(Note.SOURCE_BOOK, e.id, e.book.title));
        }
        sources.setValue(Collections.unmodifiableList(list));
    }

    private static String key(String kind, String id) {
        return kind + ":" + id;
    }
}
