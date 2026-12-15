package com.example.libra.ui.mybooks;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.logic.Progress;
import com.example.libra.ui.common.Covers;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.util.StatusChip;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.Serializable;

/** Reading Progress (SDD §11): halaman, ring, durasi sesi, refleksi. Frame: 08-reading-progress.png. */
public class ReadingProgressActivity extends LibraActivity {
    public static final String EXTRA_ENTRY = "entry";

    private ReadingProgressViewModel viewModel;
    private TextInputLayout fieldCurrent;
    private TextInputLayout fieldTotal;
    private TextInputEditText inputCurrent;
    private TextInputEditText inputTotal;
    private CircularProgressIndicator ring;
    private TextView textPages;
    private TextView textPagesLabel;
    private TextView textPercent;
    private TextView chipStatus;
    private TextView textAuthor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reading_progress);
        viewModel = new ViewModelProvider(this).get(ReadingProgressViewModel.class);

        Serializable extra = getIntent().getSerializableExtra(EXTRA_ENTRY);
        if (!(extra instanceof ShelfEntry)) {
            finish();
            return;
        }
        ShelfEntry entry = (ShelfEntry) extra;
        viewModel.load(entry);

        fieldCurrent = findViewById(R.id.field_current);
        fieldTotal = findViewById(R.id.field_total);
        inputCurrent = findViewById(R.id.input_current);
        inputTotal = findViewById(R.id.input_total);
        ring = findViewById(R.id.progress_ring);
        textPages = findViewById(R.id.text_pages);
        textPagesLabel = findViewById(R.id.text_pages_label);
        textPercent = findViewById(R.id.text_percent);
        chipStatus = findViewById(R.id.chip_status);
        textAuthor = findViewById(R.id.text_author);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        bindDurationChips();
        watchErrors();
        render(entry);

        findViewById(R.id.btn_save).setOnClickListener(v -> save());
    }

    /** "120 / 320" di ring, persen banner, dan teks sisa halaman — semuanya dari Progress. */
    private void render(ShelfEntry entry) {
        Covers.text(findViewById(R.id.banner_cover), entry.book.title, "");
        StatusChip.bind(chipStatus, entry.status);
        if (entry.status == ReadingStatus.READING) {
            chipStatus.setText(R.string.status_currently_reading);
        }
        ((TextView) findViewById(R.id.text_title)).setText(entry.book.title);
        textAuthor.setText(getString(R.string.progress_pages_with_author, entry.book.authorText(),
                entry.totalPages));

        int percent = Progress.percent(entry.currentPage, entry.totalPages);
        ring.setProgressCompat(percent, false);
        textPages.setText(getString(R.string.progress_pages, entry.currentPage, entry.totalPages));
        textPagesLabel.setText(pagesLeftText(entry));
        textPercent.setText(getString(R.string.progress_percent_completed,
                Progress.percentText(entry.currentPage, entry.totalPages)));

        if (inputCurrent.getText() == null || inputCurrent.getText().length() == 0) {
            inputCurrent.setText(String.valueOf(Math.max(0, entry.currentPage)));
        }
        if (inputTotal.getText() == null || inputTotal.getText().length() == 0) {
            inputTotal.setText(entry.totalPages > 0 ? String.valueOf(entry.totalPages) : "");
        }
    }

    /** "37.5% · 200 pages left"; kosong bila total tidak diketahui. */
    private String pagesLeftText(ShelfEntry entry) {
        String percent = Progress.percentText(entry.currentPage, entry.totalPages);
        if (percent.isEmpty()) {
            return "";
        }
        return getString(R.string.progress_pages_left, percent,
                Progress.remaining(entry.currentPage, entry.totalPages));
    }

    /** Empat chip 15 / 30 / 45 / 60 menit; pilihan disimpan untuk dipakai saat simpan (plan 3). */
    private void bindDurationChips() {
        ChipGroup group = findViewById(R.id.chip_group_duration);
        int[][] items = {
                {R.string.duration_15m, R.id.duration_15},
                {R.string.duration_30m, R.id.duration_30},
                {R.string.duration_45m, R.id.duration_45},
                {R.string.duration_60m, R.id.duration_60}};
        for (int[] item : items) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_chip, group, false);
            chip.setId(item[1]);
            chip.setText(item[0]);
            chip.setMinHeight(Math.round(40 * getResources().getDisplayMetrics().density));
            chip.setMinWidth(Math.round(64 * getResources().getDisplayMetrics().density));
            chip.setChecked(item[1] == R.id.duration_30);
            group.addView(chip);
        }
    }

    /** Kosongkan error saat fieldnya dikoreksi. */
    private void watchErrors() {
        inputCurrent.addTextChangedListener(clearOnEdit(fieldCurrent));
        inputTotal.addTextChangedListener(clearOnEdit(fieldTotal));
    }

    private TextWatcher clearOnEdit(final TextInputLayout field) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                field.setError(null);
            }
        };
    }

    /** Simpan: total >= 1 dan current <= total; fase ini belum menyimpan ke data (plan 3). */
    private void save() {
        int current = parseInt(inputCurrent.getText());
        int total = parseInt(inputTotal.getText());
        switch (viewModel.validate(current, total)) {
            case INVALID_TOTAL:
                fieldTotal.setError(getString(R.string.progress_error_total));
                return;
            case CURRENT_ABOVE_TOTAL:
                fieldCurrent.setError(getString(R.string.progress_error_current));
                return;
            default:
                notifySaved();
        }
    }

    /** Snackbar "Progress saved" ditampilkan layar pemanggil lewat hasil activity (fase ini belum menyimpan). */
    private void notifySaved() {
        setResult(RESULT_OK);
        finish();
    }

    private static int parseInt(CharSequence text) {
        try {
            return Integer.parseInt(text == null ? "" : text.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
