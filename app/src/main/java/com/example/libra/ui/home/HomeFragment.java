package com.example.libra.ui.home;

import android.app.Activity;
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
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libra.R;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.data.model.UserProfile;
import com.example.libra.ui.common.Covers;
import com.example.libra.ui.common.ListBinder;
import com.example.libra.ui.common.UiState;
import com.example.libra.ui.discover.BookDetailActivity;
import com.example.libra.ui.main.MainActivity;
import com.example.libra.ui.mybooks.ReadingProgressActivity;
import com.example.libra.ui.research.ActivitySheet;
import com.example.libra.ui.research.ProjectDetailActivity;
import com.example.libra.ui.research.ProjectFormDialog;
import com.example.libra.util.StatusChip;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Locale;

/** Home (SDD §11). Tiap section dirender mandiri: punya data, kosong, atau disembunyikan. */
public class HomeFragment extends Fragment {
    private HomeViewModel viewModel;
    private UiState uiState;
    private final ForYouAdapter forYouAdapter = new ForYouAdapter();
    private final ActivityResultLauncher<Intent> progressLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && getView() != null) {
                    Snackbar.make(getView(), R.string.progress_saved, Snackbar.LENGTH_SHORT).show();
                }
            });

    private View hero;
    private View heroEmpty;
    private View sectionResearch;
    private View sectionForYou;
    private View sectionActivity;
    private View listProjects;
    private View ctaFirstProject;
    private View recyclerForYou;
    private View ctaShowForYou;
    private View actionHide;
    private ViewGroup heroCover;
    private TextView textAvatar;
    private TextView heroTitle;
    private TextView heroAuthor;
    private TextView heroProgressText;
    private LinearProgressIndicator heroProgress;
    private TextView statFinished;
    private TextView statStreak;
    private TextView statHours;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        findViews(root);
        uiState = UiState.bind(root);

        recyclerForYou = root.findViewById(R.id.recycler_for_you);
        RecyclerView carousel = (RecyclerView) recyclerForYou;
        carousel.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        new LinearSnapHelper().attachToRecyclerView(carousel);
        carousel.setAdapter(forYouAdapter);

        // Header tiap section adalah layout yang sama, jadi judul dan aksinya dicari di dalam include-nya.
        headerTitle(root, R.id.header_continue, R.string.home_section_continue);
        headerTitle(root, R.id.header_research, R.string.home_section_research);
        headerTitle(root, R.id.header_for_you, R.string.home_section_for_you);
        headerTitle(root, R.id.header_activity, R.string.home_section_activity);
        headerAction(root, R.id.header_continue, R.string.action_see_all, v -> openTab(MainActivity.TAB_MY_BOOKS));
        View.OnClickListener openNewProject = v -> ProjectFormDialog.create(null)
                .show(getParentFragmentManager(), "form");
        headerAction(root, R.id.header_research, R.string.home_action_new, openNewProject);
        ctaFirstProject.setOnClickListener(openNewProject);
        getParentFragmentManager().setFragmentResultListener(ProjectFormDialog.RESULT_PROJECT,
                getViewLifecycleOwner(), (key, bundle) -> {
                    viewModel.load();
                    if (getView() != null) {
                        Snackbar.make(getView(), R.string.project_saved, Snackbar.LENGTH_SHORT).show();
                    }
                });
        headerAction(root, R.id.header_for_you, R.string.home_action_hide, v -> viewModel.hideForYou());
        View refresh = root.findViewById(R.id.header_for_you).findViewById(R.id.section_action_icon);
        refresh.setVisibility(View.VISIBLE);
        refresh.setOnClickListener(v -> viewModel.refreshForYou());

        root.findViewById(R.id.btn_notifications)
                .setOnClickListener(v -> new ActivitySheet().show(getParentFragmentManager(), "activity"));
        textAvatar = root.findViewById(R.id.btn_avatar);
        textAvatar.setOnClickListener(v -> openTab(MainActivity.TAB_PROFILE));
        hero.findViewById(R.id.hero_continue).setOnClickListener(v -> {
            ShelfEntry entry = viewModel.getUi().getValue() == null ? null
                    : viewModel.getUi().getValue().readingEntry;
            if (entry != null) {
                progressLauncher.launch(new Intent(requireContext(), ReadingProgressActivity.class)
                        .putExtra(ReadingProgressActivity.EXTRA_ENTRY, entry));
            }
        });
        ctaShowForYou.setOnClickListener(v -> viewModel.showForYou());
        ((MaterialButton) heroEmpty.findViewById(R.id.state_empty_cta))
                .setOnClickListener(v -> openTab(MainActivity.TAB_DISCOVER));

        viewModel.getUi().observe(getViewLifecycleOwner(), ui -> render(ui));
    }

    /** Data bisa berubah dari layar lain (mis. status buku), jadi dimuat ulang setiap kali Home tampil. */
    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void findViews(View root) {
        hero = root.findViewById(R.id.hero);
        heroEmpty = root.findViewById(R.id.state_empty);
        sectionResearch = root.findViewById(R.id.section_research);
        sectionForYou = root.findViewById(R.id.section_for_you);
        sectionActivity = root.findViewById(R.id.section_activity);
        listProjects = root.findViewById(R.id.list_projects);
        ctaFirstProject = root.findViewById(R.id.cta_first_project);
        ctaShowForYou = root.findViewById(R.id.cta_show_for_you);
        actionHide = root.findViewById(R.id.header_for_you).findViewById(R.id.section_action);
        heroCover = root.findViewById(R.id.cover);
        heroTitle = root.findViewById(R.id.hero_title);
        heroAuthor = root.findViewById(R.id.hero_author);
        heroProgressText = root.findViewById(R.id.hero_progress_text);
        heroProgress = root.findViewById(R.id.hero_progress);
        statFinished = root.findViewById(R.id.stat_finished);
        statStreak = root.findViewById(R.id.stat_streak);
        statHours = root.findViewById(R.id.stat_hours);
    }

    private void render(HomeViewModel.HomeUi ui) {
        if (ui.state == HomeViewModel.State.LOADING) {
            uiState.loading();
            return;
        }
        if (ui.state == HomeViewModel.State.ERROR) {
            uiState.error(getString(R.string.error_generic), v -> viewModel.load());
            return;
        }
        uiState.content();
        textAvatar.setText(initials(ui.userName));
        renderHero(ui);
        renderProjects(ui.projects);
        renderForYou(ui);
        renderStats(ui);
    }

    private void renderHero(HomeViewModel.HomeUi ui) {
        ShelfEntry entry = ui.readingEntry;
        boolean empty = entry == null;
        hero.setVisibility(empty ? View.GONE : View.VISIBLE);
        heroEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            ((TextView) heroEmpty.findViewById(R.id.state_empty_title)).setText(R.string.home_empty_title);
            ((TextView) heroEmpty.findViewById(R.id.state_empty_body)).setText(R.string.home_empty_body);
            ((MaterialButton) heroEmpty.findViewById(R.id.state_empty_cta)).setText(R.string.home_empty_cta);
            return;
        }
        Covers.text(heroCover, entry.book.title, entry.book.authorText());
        heroTitle.setText(entry.book.title);
        heroAuthor.setText(entry.book.authorText());
        heroProgressText.setText(ui.timeLeft.isEmpty()
                ? getString(R.string.home_progress_pages_left, ui.percent, ui.pagesLeft)
                : getString(R.string.home_progress_time_left, ui.percent, ui.timeLeft));
        heroProgress.setProgressCompat(ui.percent, false);
    }

    private void renderProjects(List<Project> projects) {
        boolean empty = projects.isEmpty();
        listProjects.setVisibility(empty ? View.GONE : View.VISIBLE);
        ctaFirstProject.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            return;
        }
        int gap = Math.round(12 * getResources().getDisplayMetrics().density);
        LinearLayout list = (LinearLayout) listProjects;
        ListBinder.bind(list, projects, R.layout.item_project, gap, this::bindProject);
        // Garis aksen rose dan wine bergantian.
        for (int i = 0; i < list.getChildCount(); i++) {
            list.getChildAt(i).findViewById(R.id.accent_bar).setBackgroundResource(
                    i % 2 == 0 ? R.drawable.bg_accent_bar_rose : R.drawable.bg_accent_bar_wine);
        }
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

    private void renderForYou(HomeViewModel.HomeUi ui) {
        boolean hidden = ui.forYouHidden || ui.forYou.isEmpty();
        recyclerForYou.setVisibility(hidden ? View.GONE : View.VISIBLE);
        actionHide.setVisibility(ui.forYou.isEmpty() ? View.GONE : View.VISIBLE);
        ctaShowForYou.setVisibility(ui.forYouHidden ? View.VISIBLE : View.GONE);
        sectionForYou.setVisibility(ui.forYou.isEmpty() ? View.GONE : View.VISIBLE);
        forYouAdapter.submit(ui.forYou);
    }

    private void renderStats(HomeViewModel.HomeUi ui) {
        boolean hasStats = ui.finished > 0 || ui.streak > 0 || ui.minutesThisMonth > 0;
        sectionActivity.setVisibility(hasStats ? View.VISIBLE : View.GONE);
        statFinished.setText(getString(R.string.home_stat_padded, ui.finished));
        statStreak.setText(getString(R.string.home_stat_streak_value, ui.streak));
        statHours.setText(ui.minutesThisMonth < 60
                ? getString(R.string.home_stat_minutes, ui.minutesThisMonth)
                : getString(R.string.home_stat_hours, Math.round(ui.minutesThisMonth / 60.0)));
    }

    private void headerTitle(View root, int headerId, int textRes) {
        ((TextView) root.findViewById(headerId).findViewById(R.id.section_title)).setText(textRes);
    }

    /** Mengatur teks aksi sebuah header section; null berarti belum ada aksi. */
    private void headerAction(View root, int headerId, int textRes, @Nullable View.OnClickListener listener) {
        View action = root.findViewById(headerId).findViewById(R.id.section_action);
        ((TextView) action).setText(textRes);
        if (listener != null) {
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(listener);
        }
    }

    private void openTab(int tab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).select(tab, true);
        }
    }

    /** "Alex Morgan" → "AM"; nama kosong → "?". */
    static String initials(String name) {
        return UserProfile.initials(name);
    }

    /** Carousel horizontal "For You". */
    static final class ForYouAdapter extends RecyclerView.Adapter<ForYouAdapter.Holder> {
        private final List<Book> books = new java.util.ArrayList<>();

        void submit(List<Book> items) {
            books.clear();
            books.addAll(items);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_book_carousel, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            View view = holder.itemView;
            Book book = books.get(position);
            Covers.text((ViewGroup) view.findViewById(R.id.cover), book.title, book.authorText());
            ((TextView) view.findViewById(R.id.text_title)).setText(book.title);
            ((TextView) view.findViewById(R.id.text_meta)).setText(book.authorText());
            view.setOnClickListener(v -> v.getContext().startActivity(
                    new Intent(v.getContext(), BookDetailActivity.class)
                            .putExtra(BookDetailActivity.EXTRA_BOOK, book)));
        }

        @Override
        public int getItemCount() {
            return books.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            Holder(@NonNull View itemView) {
                super(itemView);
            }
        }
    }
}
