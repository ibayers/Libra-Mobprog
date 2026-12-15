package com.example.libra.ui.research;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.Project;
import com.example.libra.ui.common.ListBinder;
import com.example.libra.ui.common.UiState;
import com.example.libra.util.StatusChip;

/** Research Workspace (SDD §11): kartu project dengan garis aksen dan aktivitas terbaru. */
public class ResearchFragment extends Fragment {
    private ResearchViewModel viewModel;
    private UiState uiState;
    private TextView textSummary;
    private LinearLayout listProjects;
    private LinearLayout listActivity;
    private View ctaFirstProject;
    private View headerActivity;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_research, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ResearchViewModel.class);
        uiState = UiState.bind(root);
        textSummary = root.findViewById(R.id.text_summary);
        listProjects = root.findViewById(R.id.list_projects);
        listActivity = root.findViewById(R.id.list_activity);
        ctaFirstProject = root.findViewById(R.id.cta_first_project);
        headerActivity = root.findViewById(R.id.header_activity);

        // Header section adalah layout bersama, jadi judul dan aksinya dicari di dalam include-nya.
        ((TextView) headerActivity.findViewById(R.id.section_title)).setText(R.string.research_activity_title);
        TextView seeAll = headerActivity.findViewById(R.id.section_action);
        seeAll.setText(R.string.action_see_all);
        seeAll.setVisibility(View.VISIBLE);
        seeAll.setOnClickListener(v -> new ActivitySheet().show(getParentFragmentManager(), "activity"));
        root.findViewById(R.id.btn_new_project)
                .setOnClickListener(v -> ProjectFormDialog.create(null).show(getParentFragmentManager(), "form"));
        ctaFirstProject.setOnClickListener(v ->
                ProjectFormDialog.create(null).show(getParentFragmentManager(), "form"));
        getParentFragmentManager().setFragmentResultListener(ProjectFormDialog.RESULT_PROJECT,
                getViewLifecycleOwner(), (key, bundle) -> viewModel.load());

        viewModel.getUi().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void render(ResearchViewModel.ResearchUi ui) {
        if (ui.state == ResearchViewModel.State.LOADING) {
            uiState.loading();
            return;
        }
        if (ui.state == ResearchViewModel.State.ERROR) {
            uiState.error(getString(R.string.error_generic), v -> viewModel.load());
            return;
        }
        uiState.content();
        textSummary.setText(summary(ui));

        boolean noProjects = ui.projects.isEmpty();
        listProjects.setVisibility(noProjects ? View.GONE : View.VISIBLE);
        ctaFirstProject.setVisibility(noProjects ? View.VISIBLE : View.GONE);
        if (!noProjects) {
            int gap = Math.round(12 * getResources().getDisplayMetrics().density);
            ListBinder.bind(listProjects, ui.projects, R.layout.item_project, gap, this::bindProject);
            // Garis aksen rose dan wine bergantian.
            for (int i = 0; i < listProjects.getChildCount(); i++) {
                listProjects.getChildAt(i).findViewById(R.id.accent_bar).setBackgroundResource(
                        i % 2 == 0 ? R.drawable.bg_accent_bar_rose : R.drawable.bg_accent_bar_wine);
            }
        }

        boolean noActivity = ui.recentActivity.isEmpty();
        headerActivity.setVisibility(noActivity ? View.GONE : View.VISIBLE);
        listActivity.setVisibility(noActivity ? View.GONE : View.VISIBLE);
        if (!noActivity) {
            ListBinder.bind(listActivity, ui.recentActivity, R.layout.item_list_row, 0,
                    ActivitySheet::bindEvent);
        }
    }

    /** "3 projects · 19 references · 15 notes" */
    private String summary(ResearchViewModel.ResearchUi ui) {
        return getQuantityText(R.plurals.research_count_projects, ui.projects.size())
                + " · " + getQuantityText(R.plurals.research_count_references, ui.refTotal)
                + " · " + getQuantityText(R.plurals.research_count_notes, ui.noteTotal);
    }

    private String getQuantityText(int pluralRes, int quantity) {
        return getResources().getQuantityString(pluralRes, quantity, quantity);
    }

    private void bindProject(View view, Project project) {
        TextView chip = view.findViewById(R.id.chip_status);
        boolean active = Project.ACTIVE.equals(project.status);
        chip.setText(active ? R.string.project_active : R.string.project_done);
        StatusChip.project(chip, active);

        CharSequence updated = DateUtils.getRelativeTimeSpanString(project.updatedAt);
        ((TextView) view.findViewById(R.id.text_subject)).setText(project.subject);
        ((TextView) view.findViewById(R.id.text_title)).setText(project.title);
        ((TextView) view.findViewById(R.id.text_meta))
                .setText(getString(R.string.project_meta, project.refCount, project.noteCount, updated));
        view.setOnClickListener(v -> startActivity(new Intent(requireContext(), ProjectDetailActivity.class)
                .putExtra(ProjectDetailActivity.EXTRA_PROJECT_ID, project.id)));
    }
}
