package com.example.libra.ui.discover;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.example.libra.data.model.Book;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.ui.common.Covers;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.R;
import com.example.libra.util.Links;
import com.google.android.material.snackbar.Snackbar;

import java.io.Serializable;
import java.util.Locale;

/** Book Detail (SDD §11). Fase ini: menambah/mengubah status lewat lembar status, tanpa penyimpanan asli. */
public class BookDetailActivity extends LibraActivity {
    public static final String EXTRA_BOOK = "book";

    private BookDetailViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_detail);
        viewModel = new ViewModelProvider(this).get(BookDetailViewModel.class);

        Serializable extra = getIntent().getSerializableExtra(EXTRA_BOOK);
        if (!(extra instanceof Book)) {
            finish();
            return;
        }
        Book book = (Book) extra;
        viewModel.load(book);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_share).setOnClickListener(v -> share(book));
        findViewById(R.id.btn_open_source).setOnClickListener(v -> Links.open(this, "https://openlibrary.org/search?q="
                + book.title.replace(' ', '+')));
        View shelf = findViewById(R.id.btn_add_shelf);
        View bookmark = findViewById(R.id.btn_bookmark);
        View.OnClickListener openSheet = v -> openStatusSheet();
        shelf.setOnClickListener(openSheet);
        bookmark.setOnClickListener(openSheet);

        getSupportFragmentManager().setFragmentResultListener(StatusSheet.RESULT_STATUS, this,
                (key, bundle) -> applyStatus(book, bundle.getString(StatusSheet.RESULT_STATUS)));

        viewModel.getEntry().observe(this, entry -> render(book, entry));
    }

    private void openStatusSheet() {
        ShelfEntry entry = viewModel.getEntry().getValue();
        String current = entry == null ? null : entry.status.name();
        StatusSheet.create(current, entry != null).show(getSupportFragmentManager(), "status");
    }

    private void applyStatus(Book book, String status) {
        if (StatusSheet.STATUS_REMOVE.equals(status)) {
            viewModel.remove(book);
            notify(R.string.status_removed);
            return;
        }
        viewModel.setStatus(book, ReadingStatus.valueOf(status));
        String label = getResources().getString(status.equals(ReadingStatus.READING.name())
                ? R.string.status_reading : status.equals(ReadingStatus.FINISHED.name())
                ? R.string.status_finished : R.string.status_want_to_read);
        notify(getString(R.string.status_saved_as, label));
    }

    private void render(Book book, ShelfEntry entry) {
        Covers.text((ViewGroup) findViewById(R.id.cover), book.title, book.authorText());
        ((TextView) findViewById(R.id.text_title)).setText(book.title);
        ((TextView) findViewById(R.id.text_author)).setText(book.authorText());
        String meta = "";
        if (book.year != null) {
            meta = String.valueOf(book.year);
        }
        if (!book.publisher.isEmpty()) {
            meta = meta.isEmpty() ? book.publisher : meta + " · " + book.publisher;
        }
        if (!book.isbn13.isEmpty()) {
            meta = meta.isEmpty() ? "ISBN " + book.isbn13 : meta + " · ISBN " + book.isbn13;
        }
        ((TextView) findViewById(R.id.text_meta)).setText(meta);

        LinearLayout chips = findViewById(R.id.chip_group_categories);
        chips.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String category : book.categories) {
            TextView chip = (TextView) inflater.inflate(R.layout.view_chip, chips, false);
            chip.setText(category);
            chips.addView(chip);
        }

        ((TextView) findViewById(R.id.btn_add_shelf)).setText(entry == null
                ? R.string.detail_add_to_shelf : R.string.detail_update_shelf);
        ((TextView) findViewById(R.id.text_description)).setText(
                String.format(Locale.US, getString(R.string.detail_description_dummy), book.title));
    }

    private void share(Book book) {
        String text = book.title + " — " + book.authorText()
                + (book.year == null ? "" : " (" + book.year + ")")
                + "\nhttps://openlibrary.org/search?q=" + book.title.replace(' ', '+');
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, getString(R.string.action_share)));
    }

    private void notify(int resId) {
        Snackbar.make(findViewById(android.R.id.content), resId, Snackbar.LENGTH_SHORT).show();
    }

    private void notify(String text) {
        Snackbar.make(findViewById(android.R.id.content), text, Snackbar.LENGTH_SHORT).show();
    }
}
