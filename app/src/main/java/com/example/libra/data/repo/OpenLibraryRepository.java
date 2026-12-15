package com.example.libra.data.repo;

import com.example.libra.data.Callback;
import com.example.libra.data.Page;
import com.example.libra.data.api.Apis;
import com.example.libra.data.api.Http;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.api.dto.OlEditions;
import com.example.libra.data.api.dto.OlSearch;
import com.example.libra.data.api.dto.OlWork;
import com.example.libra.data.model.Book;
import com.example.libra.logic.BookMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OpenLibraryRepository {
    public void search(Map<String, String> params, final Callback<Page<Book>> callback) {
        Http.call(Apis.openLibrary().search(params), new Callback<OlSearch>() {
            @Override public void onResult(OlSearch body, Exception error) {
                if (error != null) { callback.onResult(null, error); return; }
                List<Book> books = new ArrayList<>();
                if (body.docs != null) {
                    for (OlDoc d : body.docs) {
                        if (d != null) books.add(BookMapper.fromDoc(d));
                    }
                }
                callback.onResult(new Page<>(BookMapper.dedupe(books), body.numFound), null);
            }
        });
    }

    /**
     * Deskripsi buku tanpa pemrosesan; string kosong bila tidak tersedia atau gagal (deskripsi bukan data penting).
     * Bila works/{id}.json tidak mempunyai deskripsi, dicari di daftar edisinya dengan satu permintaan tambahan.
     */
    public void description(Book book, final Callback<String> callback) {
        final String id = book.sourceId.substring(book.sourceId.lastIndexOf('/') + 1);  // "/works/OL1W" → "OL1W"
        Http.call(Apis.openLibrary().work("works", id), new Callback<OlWork>() {
            @Override public void onResult(OlWork body, Exception error) {
                if (error != null) {
                    callback.onResult("", null);
                    return;
                }
                String text = BookMapper.descriptionText(body.description);
                if (!text.isEmpty()) {
                    callback.onResult(text, null);
                    return;
                }
                Http.call(Apis.openLibrary().editions(id, 25), new Callback<OlEditions>() {
                    @Override public void onResult(OlEditions list, Exception error) {
                        callback.onResult(error != null ? "" : BookMapper.firstEditionDescription(list.entries), null);
                    }
                });
            }
        });
    }
}
