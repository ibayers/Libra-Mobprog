package com.example.libra.ui.research;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.Reference;
import com.example.libra.logic.Citation;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.util.Links;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.io.Serializable;

/** Reference Detail (SDD §11): metadata, linked projects, abstrak, salin DOI/kutipan, buka sumber. */
public class ReferenceDetailActivity extends LibraActivity {
    public static final String EXTRA_REFERENCE = "reference";

    private ReferenceDetailViewModel viewModel;
    private Reference reference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reference_detail);
        viewModel = new ViewModelProvider(this).get(ReferenceDetailViewModel.class);

        Serializable extra = getIntent().getSerializableExtra(EXTRA_REFERENCE);
        if (!(extra instanceof Reference)) {
            finish();
            return;
        }
        reference = (Reference) extra;

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_share).setOnClickListener(v -> share());
        findViewById(R.id.btn_copy_citation).setOnClickListener(v -> copy(Citation.apa(reference)));
        findViewById(R.id.btn_open_source).setOnClickListener(v ->
                Links.open(this, reference.pdfUrl.isEmpty() ? reference.url : reference.pdfUrl));
        findViewById(R.id.btn_manage_projects).setOnClickListener(v ->
                new ProjectPickerSheet().show(getSupportFragmentManager(), "picker"));
        ((MaterialSwitch) findViewById(R.id.switch_read))
                .setOnCheckedChangeListener((button, checked) -> viewModel.setRead(checked));

        getSupportFragmentManager().setFragmentResultListener(ProjectPickerSheet.RESULT_PROJECTS, this,
                (key, bundle) -> viewModel.link(bundle.getStringArrayList(ProjectPickerSheet.KEY_IDS)));

        bindStatic();
        viewModel.load(reference);
        viewModel.getUi().observe(this, this::render);
    }

    /** Bagian yang tidak berubah dari reference (bukan projectIds / read). */
    private void bindStatic() {
        boolean paper = Reference.PAPER.equals(reference.type);
        findViewById(R.id.chip_open_access).setVisibility(paper && reference.openAccess ? View.VISIBLE : View.GONE);
        findViewById(R.id.chip_pdf)
                .setVisibility(paper && (reference.openAccess || !reference.pdfUrl.isEmpty())
                        ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.text_title)).setText(reference.title);
        ((TextView) findViewById(R.id.text_authors)).setText(reference.authorText());
        ((TextView) findViewById(R.id.text_published))
                .setText(reference.year == null ? getString(R.string.reference_unknown)
                        : String.valueOf(reference.year));
        ((TextView) findViewById(R.id.text_publisher))
                .setText(reference.publisher.isEmpty() ? getString(R.string.reference_unknown)
                        : reference.publisher);

        boolean hasDoi = !reference.doi.isEmpty();
        ((TextView) findViewById(R.id.text_doi)).setText(reference.doi);
        findViewById(R.id.text_doi).setVisibility(hasDoi ? View.VISIBLE : View.GONE);
        View copyDoi = findViewById(R.id.btn_copy_doi);
        copyDoi.setVisibility(hasDoi ? View.VISIBLE : View.GONE);
        copyDoi.setOnClickListener(v -> copy(reference.doi));

        TextView abstractText = findViewById(R.id.text_abstract);
        abstractText.setText(reference.abstractText.isEmpty() ? getString(R.string.reference_no_abstract)
                : reference.abstractText);

        String source = "openlibrary".equals(reference.source)
                ? getString(R.string.reference_source_openlibrary) : getString(R.string.reference_source_openalex);
        ((TextView) findViewById(R.id.text_footer)).setText(getString(R.string.reference_footer,
                reference.addedAt > 0 ? DateUtils.getRelativeTimeSpanString(reference.addedAt) : "", source));
    }

    private void render(ReferenceDetailViewModel.RefUi ui) {
        ChipGroup group = findViewById(R.id.chip_group_projects);
        group.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String title : ui.projectTitles) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, group, false);
            chip.setText(title);
            chip.setCheckable(false);
            chip.setClickable(false);
            group.addView(chip);
        }
        group.setVisibility(ui.projectTitles.isEmpty() ? View.GONE : View.VISIBLE);
        ((MaterialSwitch) findViewById(R.id.switch_read)).setChecked(ui.read);
    }

    private void copy(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
        Snackbar.make(findViewById(android.R.id.content), R.string.reference_copied, Snackbar.LENGTH_SHORT).show();
    }

    private void share() {
        String text = reference.title + "\n" + Citation.apa(reference);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, getString(R.string.action_share)));
    }
}
