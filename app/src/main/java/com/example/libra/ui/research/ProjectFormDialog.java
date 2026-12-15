package com.example.libra.ui.research;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

import com.example.libra.R;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Project;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Form project: membuat baru atau menyunting yang sudah ada. Hasil lewat fragment result RESULT_PROJECT. */
public class ProjectFormDialog extends DialogFragment {
    public static final String RESULT_PROJECT = "project_form";
    private static final String ARG_PROJECT = "project";
    private static final String KEY_ID = "id";

    /** @param project null untuk project baru. */
    public static ProjectFormDialog create(@Nullable Project project) {
        ProjectFormDialog dialog = new ProjectFormDialog();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PROJECT, project);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public AlertDialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Project project = (Project) (getArguments() == null ? null : getArguments().getSerializable(ARG_PROJECT));
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_project_form, null, false);

        TextInputLayout fieldTitle = view.findViewById(R.id.field_title);
        TextInputEditText inputTitle = view.findViewById(R.id.input_title);
        AutoCompleteTextView spinnerSubject = view.findViewById(R.id.spinner_subject);
        TextInputEditText inputDescription = view.findViewById(R.id.input_description);

        List<String> subjects = new ArrayList<>(Categories.INTERESTS);
        if (project != null && !project.subject.isEmpty() && !subjects.contains(project.subject)) {
            subjects.add(0, project.subject);
        }
        spinnerSubject.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, subjects));
        if (project != null) {
            inputTitle.setText(project.title);
            spinnerSubject.setText(project.subject, false);
            inputDescription.setText(project.description);
        }

        // Judul dikoreksi → error hilang.
        inputTitle.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                fieldTitle.setError(null);
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(project == null ? R.string.project_form_title_new : R.string.project_form_title_edit)
                .setView(view)
                .create();
        dialog.setOnShowListener(d -> {
            keepAboveKeyboard(dialog);
            // Save diatur manual supaya dialog tidak tertutup saat judul masih kosong.
            view.findViewById(R.id.btn_save).setOnClickListener(v -> {
                String title = inputTitle.getText() == null ? "" : inputTitle.getText().toString().trim();
                if (title.isEmpty()) {
                    fieldTitle.setError(getString(R.string.error_field_required));
                    return;
                }
                save(project, title, spinnerSubject.getText() == null ? ""
                        : spinnerSubject.getText().toString().trim(),
                        inputDescription.getText() == null ? "" : inputDescription.getText().toString().trim());
                Bundle result = new Bundle();
                result.putString(KEY_ID, project == null ? createdId : project.id);
                getParentFragmentManager().setFragmentResult(RESULT_PROJECT, result);
                dismiss();
            });
            view.findViewById(R.id.btn_cancel).setOnClickListener(v -> dismiss());
        });
        return dialog;
    }

    /**
     * Di Android 15+ (edge-to-edge) jendela dialog tidak menyusut sendiri saat keyboard muncul,
     * sehingga tombol Simpan tertutup keyboard. Sisakan ruang setinggi keyboard di bawah dialog;
     * isi form (ScrollView) yang menggulir.
     */
    private static void keepAboveKeyboard(AlertDialog dialog) {
        if (dialog.getWindow() == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(dialog.getWindow().getDecorView(), (v, insets) -> {
            v.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            return insets;
        });
        // Insets mungkin sudah aktif saat dialog muncul (keyboard terbuka lebih dulu).
        dialog.getWindow().getDecorView().requestApplyInsets();
    }

    private String createdId;

    /** Menyimpan ke penyimpanan di memori (fase ini DummyData; plan 3 menggantinya lewat repository). */
    private void save(@Nullable Project existing, String title, String subject, String description) {
        Project p = existing == null ? new Project() : existing;
        p.title = title;
        p.subject = subject;
        p.description = description;
        DummyData.saveProject(p);
        if (existing == null) {
            createdId = p.id;
        }
    }
}
