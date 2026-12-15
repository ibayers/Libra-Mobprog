package com.example.libra.ui.research;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.Note;
import com.example.libra.data.model.Reference;
import com.example.libra.ui.common.Dialogs;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.common.NoteFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Notes Editor (SDD §11): sumber, judul, alat format (tebal/miring/daftar/kutipan), isi HTML. */
public class NoteEditorActivity extends LibraActivity {
    public static final String EXTRA_PROJECT_ID = "project_id";
    public static final String EXTRA_NOTE = "note";
    public static final String EXTRA_REFERENCE = "reference";

    private NoteEditorViewModel viewModel;
    private EditText inputTitle;
    private EditText inputBody;
    private TextView textSource;
    private TextView textWordCount;
    private View btnSave;
    private Typeface serif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);
        viewModel = new ViewModelProvider(this).get(NoteEditorViewModel.class);

        String projectId = getIntent().getStringExtra(EXTRA_PROJECT_ID);
        Serializable noteExtra = getIntent().getSerializableExtra(EXTRA_NOTE);
        Serializable refExtra = getIntent().getSerializableExtra(EXTRA_REFERENCE);
        if (projectId == null || projectId.isEmpty()) {
            finish();
            return;
        }
        Note existing = noteExtra instanceof Note ? (Note) noteExtra : null;
        Reference preselected = refExtra instanceof Reference ? (Reference) refExtra : null;
        viewModel.start(projectId, existing, preselected);

        inputTitle = findViewById(R.id.input_title);
        inputBody = findViewById(R.id.input_body);
        textSource = findViewById(R.id.text_source);
        textWordCount = findViewById(R.id.text_word_count);
        btnSave = findViewById(R.id.btn_save);

        if (savedInstanceState == null) {
            inputTitle.setText(viewModel.note().title);
            inputBody.setText(NoteFormatter.fromHtml(viewModel.note().bodyHtml, this));
        }

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderCounters();
            }
        };
        inputTitle.addTextChangedListener(watcher);
        inputBody.addTextChangedListener(watcher);
        renderCounters();

        findViewById(R.id.btn_source).setOnClickListener(v -> chooseSource());
        findViewById(R.id.btn_edit_title).setOnClickListener(v -> {
            inputTitle.requestFocus();
            inputTitle.setSelection(inputTitle.length());
        });
        findViewById(R.id.btn_bold).setOnClickListener(v -> style(Typeface.BOLD));
        findViewById(R.id.btn_italic).setOnClickListener(v -> style(Typeface.ITALIC));
        findViewById(R.id.btn_list).setOnClickListener(v -> NoteFormatter.toggleBullet(inputBody));
        findViewById(R.id.btn_quote).setOnClickListener(v -> NoteFormatter.toggleQuote(inputBody, this));
        btnSave.setOnClickListener(v -> save());

        viewModel.getSources().observe(this, sources -> renderSource());
    }

    /** Tebal/miring butuh seleksi teks; daftar dan kutipan bekerja pada paragraf kursor. */
    private void style(int typeface) {
        if (inputBody.getSelectionStart() == inputBody.getSelectionEnd()) {
            Snackbar.make(findViewById(android.R.id.content), R.string.note_select_text, Snackbar.LENGTH_SHORT)
                    .show();
            return;
        }
        NoteFormatter.toggleStyle(inputBody.getEditableText(), typeface);
    }

    private void renderCounters() {
        textWordCount.setText(getResources()
                .getQuantityString(R.plurals.note_word_count, NoteFormatter.wordCount(inputBody.getText()),
                        NoteFormatter.wordCount(inputBody.getText())));
        // Warna tombol dari style bukan ColorStateList, jadi state nonaktif diberi alpha manual.
        boolean canSave = !inputTitle.getText().toString().trim().isEmpty()
                || !inputBody.getText().toString().trim().isEmpty();
        btnSave.setEnabled(canSave);
        btnSave.setAlpha(canSave ? 1f : 0.38f);
    }

    private void renderSource() {
        String name = viewModel.sourceName();
        if (name == null) {
            textSource.setText(R.string.note_source_none);
            return;
        }
        String page = viewModel.note().sourcePage;
        textSource.setText(page == null ? name : getString(R.string.note_source_page, name, page));
    }

    /** Dialog dua langkah: pilih sumber (reference project / buku di rak), lalu nomor halaman opsional. */
    private void chooseSource() {
        List<NoteEditorViewModel.Source> sources = viewModel.getSources().getValue();
        if (sources == null || sources.isEmpty()) {
            return;
        }
        List<String> labels = new ArrayList<>();
        for (NoteEditorViewModel.Source s : sources) {
            labels.add(s.label);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.note_source_choose)
                .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                    viewModel.setSource(sources.get(which));
                    renderSource();
                    askPage();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void askPage() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_note_page, null, false);
        TextInputEditText input = view.findViewById(R.id.input_page);
        String current = viewModel.note().sourcePage;
        if (current != null) {
            input.setText(current);
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.note_source_page_title)
                .setView(view)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, which) -> {
                    Editable text = input.getText();
                    viewModel.setPage(text == null ? null : text.toString().trim());
                    renderSource();
                })
                .create();
        dialog.show();
    }

    private void save() {
        viewModel.save(inputTitle.getText().toString(),
                NoteFormatter.toHtml(inputBody.getEditableText()));
        setResult(RESULT_OK);
        finish();
    }

}
