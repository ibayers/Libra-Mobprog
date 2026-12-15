package com.example.libra.ui.research;

import android.content.Intent;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Html;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.Note;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.Reference;
import com.example.libra.logic.Citation;
import com.example.libra.ui.common.ListBinder;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.common.Segmented;
import com.example.libra.ui.common.UiState;
import com.example.libra.ui.main.MainActivity;
import com.example.libra.util.StatusChip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

/** Project Detail (SDD §11): header project, segmented References/Notes, aksi lewat menu ⋮. */
public class ProjectDetailActivity extends LibraActivity {
    public static final String EXTRA_PROJECT_ID = "project_id";

    private ProjectDetailViewModel viewModel;
    private UiState uiState;
    private Segmented segmented;
    private final ActivityResultLauncher<Intent> noteLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    notify(R.string.note_saved);
                    viewModel.reload();
                }
            });
    private LinearLayout listReferences;
    private LinearLayout listNotes;
    private View blockNotes;
    private TextView textNotesLabel;
    private Typeface serif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_project_detail);
        viewModel = new ViewModelProvider(this).get(ProjectDetailViewModel.class);

        String id = getIntent().getStringExtra(EXTRA_PROJECT_ID);
        if (id == null || id.isEmpty()) {
            finish();
            return;
        }

        uiState = UiState.bind(findViewById(android.R.id.content));
        listReferences = findViewById(R.id.list_references);
        listNotes = findViewById(R.id.list_notes);
        blockNotes = findViewById(R.id.block_notes);
        textNotesLabel = findViewById(R.id.text_notes_label);
        serif = ResourcesCompat.getFont(this, R.font.lora_bold);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_more).setOnClickListener(this::showMoreMenu);
        findViewById(R.id.btn_add_reference)
                .setOnClickListener(v -> startActivity(MainActivity.intent(this, MainActivity.TAB_DISCOVER)));
        findViewById(R.id.btn_write_note)
                .setOnClickListener(v -> noteLauncher.launch(new Intent(this, NoteEditorActivity.class)
                        .putExtra(NoteEditorActivity.EXTRA_PROJECT_ID, id)));

        View segmentedView = findViewById(R.id.segmented);
        ((TextView) segmentedView.findViewById(R.id.seg_first)).setText(R.string.project_tab_references);
        ((TextView) segmentedView.findViewById(R.id.seg_second)).setText(R.string.project_tab_notes);
        segmented = Segmented.bind((ViewGroup) segmentedView,
                v -> viewModel.setTab(segmented.selected()));

        getSupportFragmentManager().setFragmentResultListener(ProjectPickerSheet.RESULT_PROJECTS, this,
                (key, bundle) -> viewModel.reload());

        getSupportFragmentManager().setFragmentResultListener(ProjectFormDialog.RESULT_PROJECT, this,
                (key, bundle) -> {
                    notify(R.string.project_saved);
                    viewModel.reload();
                });

        viewModel.getUi().observe(this, this::render);
        viewModel.load(id);
    }

    private void render(ProjectDetailViewModel.ProjectUi ui) {
        switch (ui.state) {
            case LOADING:
                uiState.loading();
                return;
            case MISSING:
                finish();
                return;
            case ERROR:
                uiState.error(getString(R.string.error_generic), v -> viewModel.reload());
                return;
            default:
                uiState.content();
        }

        renderHeader(ui);
        segmented.select(ui.tab);
        // State kosong ditampilkan inline di bawah daftar, supaya header dan segmented tetap terlihat.
        View empty = findViewById(R.id.state_empty);
        empty.setVisibility(View.GONE);
        if (ui.tab == 0) {
            listReferences.setVisibility(View.VISIBLE);
            blockNotes.setVisibility(View.GONE);
            if (ui.references.isEmpty()) {
                showEmpty(R.string.project_empty_references_title,
                        R.string.project_empty_references_body, null, null);
            } else {
                ListBinder.bind(listReferences, ui.references, R.layout.item_list_row, 0, this::bindReference);
            }
        } else {
            listReferences.setVisibility(View.GONE);
            blockNotes.setVisibility(View.VISIBLE);
            textNotesLabel.setText(getString(R.string.project_notes_label, ui.notes.size()));
            if (ui.notes.isEmpty()) {
                showEmpty(R.string.project_empty_notes_title, R.string.project_empty_notes_body, null, null);
            } else {
                ListBinder.bind(listNotes, ui.notes, R.layout.item_list_row, 0, this::bindNote);
            }
        }
    }

    private void renderHeader(ProjectDetailViewModel.ProjectUi ui) {
        Project project = ui.project;
        TextView chip = findViewById(R.id.chip_status);
        boolean active = Project.ACTIVE.equals(project.status);
        chip.setText(active ? R.string.project_active : R.string.project_done);
        StatusChip.project(chip, active);
        ((TextView) findViewById(R.id.text_subject)).setText(project.subject);
        ((TextView) findViewById(R.id.text_title)).setText(project.title);
        TextView description = findViewById(R.id.text_description);
        description.setText(project.description);
        description.setVisibility(project.description.isEmpty() ? View.GONE : View.VISIBLE);

        boolean hasReferences = !ui.references.isEmpty();
        findViewById(R.id.project_progress).setVisibility(hasReferences ? View.VISIBLE : View.GONE);
        findViewById(R.id.text_progress).setVisibility(hasReferences ? View.VISIBLE : View.GONE);
        if (hasReferences) {
            ((LinearProgressIndicator) findViewById(R.id.project_progress))
                    .setProgressCompat(ui.percent, false);
            ((TextView) findViewById(R.id.text_progress)).setText(ui.notesThisWeek == 0
                    ? getString(R.string.project_progress_no_notes, ui.percent, ui.readCount,
                            ui.references.size())
                    : getString(R.string.project_progress, ui.percent, ui.readCount, ui.references.size(),
                            ui.notesThisWeek));
        }
    }

    private void showEmpty(int title, int body, Integer ctaText, View.OnClickListener onCta) {
        View empty = findViewById(R.id.state_empty);
        empty.findViewById(R.id.state_empty_illustration).setVisibility(View.GONE);
        ((TextView) empty.findViewById(R.id.state_empty_title)).setText(title);
        ((TextView) empty.findViewById(R.id.state_empty_body)).setText(body);
        TextView cta = empty.findViewById(R.id.state_empty_cta);
        cta.setVisibility(ctaText == null ? View.GONE : View.VISIBLE);
        if (ctaText != null) {
            cta.setText(ctaText);
            cta.setOnClickListener(onCta);
        }
        empty.setVisibility(View.VISIBLE);
    }

    /** Baris reference: "Vaswani et al. · NeurIPS 2017 · PDF". */
    private void bindReference(View view, Reference reference) {
        TextView title = view.findViewById(R.id.text_title);
        title.setTypeface(serif);
        title.setText(reference.title);
        ((TextView) view.findViewById(R.id.text_meta)).setText(referenceMeta(reference));
        tintCircle(view);
        view.setOnClickListener(v -> startActivity(new Intent(this, ReferenceDetailActivity.class)
                .putExtra(ReferenceDetailActivity.EXTRA_REFERENCE, reference)));
    }

    /** Baris note: judul + "isi awal · Edited 2 hours ago". */
    private void bindNote(View view, Note note) {
        ((ImageView) view.findViewById(R.id.row_icon)).setImageResource(R.drawable.ic_pen_line);
        ((TextView) view.findViewById(R.id.text_title)).setText(note.title);
        ((TextView) view.findViewById(R.id.text_meta)).setText(excerpt(note.bodyHtml) + " · "
                + getString(R.string.project_meta_edited,
                DateUtils.getRelativeTimeSpanString(note.updatedAt)));
        view.findViewById(R.id.row_chevron).setVisibility(View.GONE);
        tintCircle(view);
        view.setOnClickListener(v -> noteLauncher.launch(new Intent(this, NoteEditorActivity.class)
                .putExtra(NoteEditorActivity.EXTRA_PROJECT_ID, projectId())
                .putExtra(NoteEditorActivity.EXTRA_NOTE, note)));
        view.setOnLongClickListener(v -> {
            confirmDeleteNote(note);
            return true;
        });
    }

    /** Lingkaran ikon burgundy untuk baris reference dan note. */
    private void tintCircle(View row) {
        ViewCompat.setBackgroundTintList(row.findViewById(R.id.icon_circle),
                ContextCompat.getColorStateList(this, R.color.libra_burgundy));
    }

    private String referenceMeta(Reference r) {
        String who = r.authors.isEmpty() ? ""
                : lastName(r.authors.get(0)) + (r.authors.size() > 1 ? " et al." : "");
        String venue = r.publisher.isEmpty() ? "" : r.publisher + (r.year == null ? "" : " " + r.year);
        String kind = r.openAccess || !r.pdfUrl.isEmpty() ? "PDF" : "DOI";
        StringBuilder meta = new StringBuilder();
        if (!who.isEmpty()) {
            meta.append(who).append(" · ");
        }
        if (!venue.isEmpty()) {
            meta.append(venue).append(" · ");
        }
        return meta + kind;
    }

    /** Beberapa kata pertama isi note sebagai ringkasan baris. */
    static String excerpt(String bodyHtml) {
        String text = bodyHtml == null ? ""
                : Html.fromHtml(bodyHtml, Html.FROM_HTML_MODE_LEGACY).toString().trim();
        if (text.isEmpty()) {
            return "";
        }
        String[] words = text.split("\\s+");
        return String.join(" ", java.util.Arrays.asList(words).subList(0, Math.min(2, words.length)));
    }

    private static String lastName(String author) {
        String trimmed = author.trim();
        int comma = trimmed.indexOf(',');
        return comma < 0 ? trimmed : trimmed.substring(0, comma);
    }

    private void confirmDeleteNote(Note note) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_note_delete_title)
                .setMessage(note.title)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.project_action_delete,
                        (dialog, which) -> viewModel.deleteNote(note))
                .show();
    }

    private String projectId() {
        return getIntent().getStringExtra(EXTRA_PROJECT_ID);
    }

    private void showMoreMenu(View anchor) {
        ProjectDetailViewModel.ProjectUi ui = viewModel.getUi().getValue();
        if (ui == null || ui.project == null) {
            return;
        }
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 0, 0, R.string.project_action_edit);
        menu.getMenu().add(0, 1, 1, Project.ACTIVE.equals(ui.project.status)
                ? R.string.project_action_mark_done : R.string.project_action_reopen);
        menu.getMenu().add(0, 2, 2, R.string.project_action_export);
        menu.getMenu().add(0, 3, 3, R.string.project_action_delete);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 0:
                    ProjectFormDialog.create(ui.project).show(getSupportFragmentManager(), "form");
                    return true;
                case 1:
                    viewModel.toggleDone();
                    return true;
                case 2:
                    export(ui);
                    return true;
                default:
                    confirmDelete(ui.project);
                    return true;
            }
        });
        menu.show();
    }

    private void confirmDelete(Project project) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_delete_title)
                .setMessage(getString(R.string.project_delete_body, project.title))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.project_action_delete, (dialog, which) -> {
                    viewModel.delete();
                    finish();
                })
                .show();
    }

    /** Bagi bibliografi sebagai teks: satu baris per reference. */
    private void export(ProjectDetailViewModel.ProjectUi ui) {
        StringBuilder text = new StringBuilder();
        for (Reference r : ui.references) {
            text.append(Citation.apa(r)).append("\n\n");
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, ui.project.title);
        intent.putExtra(Intent.EXTRA_TEXT, text.toString().trim());
        startActivity(Intent.createChooser(intent, getString(R.string.project_action_export)));
    }

    private void notify(int resId) {
        Snackbar.make(findViewById(android.R.id.content), resId, Snackbar.LENGTH_SHORT).show();
    }
}
