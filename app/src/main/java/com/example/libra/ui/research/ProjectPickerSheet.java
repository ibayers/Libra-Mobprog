package com.example.libra.ui.research;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.libra.R;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Project;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Lembar pilih project: menautkan sebuah reference ke project.
 * Setiap centang/lepas centang mengirim daftar ID yang dicentang lewat fragment result RESULT_PROJECTS.
 */
public class ProjectPickerSheet extends BottomSheetDialogFragment {
    public static final String RESULT_PROJECTS = "projects";
    private static final String KEY_IDS = "ids";

    private List<Project> projects = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_project_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        LinearLayout list = root.findViewById(R.id.list_projects);
        root.findViewById(R.id.btn_new_project).setOnClickListener(v ->
                ProjectFormDialog.create(null).show(getParentFragmentManager(), "form"));

        // Project baru dari form langsung muncul di daftar; centangan yang ada dipertahankan.
        getParentFragmentManager().setFragmentResultListener(ProjectFormDialog.RESULT_PROJECT, this,
                (key, bundle) -> DummyData.projects((projects, error) -> {
                    if (error != null || getView() == null) {
                        return;
                    }
                    List<String> checked = checked(list);
                    fill(list, projects);
                    for (int i = 0; i < list.getChildCount(); i++) {
                        if (checked.contains(projects.get(i).id)) {
                            ((MaterialCheckBox) list.getChildAt(i)).setChecked(true);
                        }
                    }
                }));

        DummyData.projects((projects, error) -> {
            if (error != null || getView() == null) {
                return;
            }
            fill(list, projects);
        });
    }

    private void fill(LinearLayout list, List<Project> value) {
        projects = value;
        list.removeAllViews();
        int padding = getResources().getDimensionPixelSize(R.dimen.space_md);
        for (Project project : projects) {
            MaterialCheckBox check = new MaterialCheckBox(requireContext());
            check.setText(project.title);
            check.setTextColor(ContextCompat.getColor(requireContext(), R.color.libra_ink));
            check.setTextSize(14);
            check.setMinHeight(getResources().getDimensionPixelSize(R.dimen.touch_min));
            check.setPaddingRelative(padding, 0, 0, 0);
            check.setOnCheckedChangeListener((button, isChecked) -> emit(list));
            list.addView(check);
        }
    }

    private void emit(LinearLayout list) {
        Bundle result = new Bundle();
        result.putStringArrayList(KEY_IDS, new ArrayList<>(checked(list)));
        getParentFragmentManager().setFragmentResult(RESULT_PROJECTS, result);
    }

    /** ID project yang dicentang, seurut barisnya. */
    private List<String> checked(LinearLayout list) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) {
            if (((MaterialCheckBox) list.getChildAt(i)).isChecked()) {
                ids.add(projects.get(i).id);
            }
        }
        return ids;
    }
}
