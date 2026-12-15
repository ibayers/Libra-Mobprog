package com.example.libra.ui.discover;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libra.R;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Option;
import com.example.libra.data.model.Reference;
import com.example.libra.ui.common.DiscoverAdapter;
import com.example.libra.ui.common.Segmented;
import com.example.libra.ui.common.UiState;
import com.example.libra.util.SourceErrors;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Discover (SDD §11). ViewModel dicakupkan ke Activity karena Home juga mengaturnya. */
public class DiscoverFragment extends Fragment {
    private DiscoverViewModel viewModel;
    private UiState uiState;
    private Segmented segmented;
    private ChipGroup chipGroup;
    private RecyclerView recycler;
    private TextView resultsLabel;
    private DiscoverViewModel.Tab boundTab;
    private Option boundTopic;

    private final DiscoverAdapter adapter = new DiscoverAdapter(new DiscoverAdapter.Listener() {
        @Override
        public void onBookClick(Book book) {
            startActivity(new Intent(requireContext(), BookDetailActivity.class)
                    .putExtra(BookDetailActivity.EXTRA_BOOK, book));
        }

        @Override
        public void onPaperClick(Reference paper) {
        }

        @Override
        public void onSavePaper(Reference paper) {
        }
    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_discover, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(DiscoverViewModel.class);
        uiState = UiState.bind(root);
        chipGroup = root.findViewById(R.id.chip_group_topics);
        recycler = root.findViewById(R.id.recycler_results);
        resultsLabel = root.findViewById(R.id.text_results_label);
        recycler.setAdapter(adapter);

        // RecyclerView di dalam NestedScrollView meng-bind semua item sekaligus, jadi halaman berikutnya
        // diminta saat daftar digulir mendekati akhir, bukan saat item di-bind.
        // ponytail: semua item ditata sekaligus tan daur ulang; jadikan RecyclerView wadah gulir dengan
        // header sendiri bila daftar bisa mencapai ratusan item.
        ViewGroup scroller = root.findViewById(R.id.state_content);
        scroller.setOnScrollChangeListener((v, x, y, oldX, oldY) -> {
            if (y > oldY && y + scroller.getHeight() * 2 >= scroller.getChildAt(0).getHeight()) {
                viewModel.loadMore();
            }
        });

        View segmentedView = root.findViewById(R.id.segmented);
        ((TextView) segmentedView.findViewById(R.id.seg_first)).setText(R.string.discover_tab_books);
        ((TextView) segmentedView.findViewById(R.id.seg_second)).setText(R.string.discover_tab_academic);
        segmented = Segmented.bind((ViewGroup) segmentedView,
                v -> viewModel.setTab(segmented.selected() == 0 ? DiscoverViewModel.Tab.BOOKS
                        : DiscoverViewModel.Tab.PAPERS));

        root.findViewById(R.id.btn_catalog).setOnClickListener(
                v -> new CatalogSheet().show(getParentFragmentManager(), "catalog"));

        EditText input = root.findViewById(R.id.search_input);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            submit(input);
            return true;
        });
        View submit = root.findViewById(R.id.btn_search_submit);
        submit.setOnClickListener(v -> submit(input));
        View filter = root.findViewById(R.id.btn_filter);
        filter.setVisibility(View.VISIBLE);
        filter.setOnClickListener(v -> FilterSheet.create(viewModel.getTab(), viewModel.getFilters())
                .show(getParentFragmentManager(), "filter"));

        getParentFragmentManager().setFragmentResultListener(DiscoverViewModel.RESULT_FILTERS,
                getViewLifecycleOwner(), (key, bundle) -> viewModel.applyFilters(
                        DiscoverViewModel.Filters.from(bundle)));
        getParentFragmentManager().setFragmentResultListener(DiscoverViewModel.RESULT_CATALOG,
                getViewLifecycleOwner(), (key, bundle) -> viewModel.setSubject(bundle.getString("subject")));

        viewModel.getUi().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void submit(EditText input) {
        viewModel.submit(input.getText().toString());
        InputMethodManager keyboard =
                (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(input.getWindowToken(), 0);
        }
    }

    private void render(DiscoverViewModel.DiscoverUi ui) {
        if (ui.state == DiscoverViewModel.State.LOADING) {
            uiState.loading();
            return;
        }
        if (ui.state == DiscoverViewModel.State.ERROR) {
            uiState.error(SourceErrors.message(requireContext(), ui.error, sourceName(ui.tab)),
                    v -> viewModel.load());
            return;
        }
        // State kosong tetap menampilkan chip topik, jadi hanya pesannya yang ditampilkan.
        uiState.content();
        View empty = requireView().findViewById(R.id.state_empty);
        empty.setVisibility(ui.state == DiscoverViewModel.State.EMPTY ? View.VISIBLE : View.GONE);
        if (ui.state == DiscoverViewModel.State.EMPTY) {
            ((TextView) empty.findViewById(R.id.state_empty_title)).setText(R.string.discover_empty_title);
            ((TextView) empty.findViewById(R.id.state_empty_body)).setText(R.string.discover_empty_body);
            empty.findViewById(R.id.state_empty_cta).setVisibility(View.GONE);
        }
        requireView().findViewById(R.id.progress_more).setVisibility(ui.loadingMore ? View.VISIBLE : View.GONE);
        Exception moreError = viewModel.takeMoreError();
        if (moreError != null) {
            Snackbar.make(requireView(), SourceErrors.message(requireContext(), moreError, sourceName(ui.tab)),
                            Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_retry, v -> viewModel.loadMore())
                    .show();
        }
        segmented.select(ui.tab == DiscoverViewModel.Tab.BOOKS ? 0 : 1);
        if (ui.tab != boundTab || ui.topic != boundTopic) {
            bindTopics(ui.tab, ui.topic);
            boundTab = ui.tab;
            boundTopic = ui.topic;
        }
        if (ui.tab == DiscoverViewModel.Tab.BOOKS) {
            recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        } else {
            recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        }
        resultsLabel.setText(label(ui));
        adapter.submit(ui.results);
    }

    private int color(int resId) {
        return ContextCompat.getColor(requireContext(), resId);
    }

    private String sourceName(DiscoverViewModel.Tab tab) {
        return getString(tab == DiscoverViewModel.Tab.BOOKS ? R.string.reference_source_openlibrary
                : R.string.source_openalex);
    }

    private String label(DiscoverViewModel.DiscoverUi ui) {
        if (ui.tab == DiscoverViewModel.Tab.BOOKS) {
            return ui.filtered ? quantity(R.plurals.discover_results, ui.total)
                    : getString(R.string.discover_trending);
        }
        return quantity(ui.openAccessOnly
                ? R.plurals.discover_results_open_access : R.plurals.discover_results, ui.total);
    }

    private String quantity(int pluralsRes, long amount) {
        return getResources().getQuantityString(pluralsRes, (int) amount, amount);
    }

    private void bindTopics(DiscoverViewModel.Tab tab, Option selected) {
        chipGroup.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<Option> topics = tab == DiscoverViewModel.Tab.BOOKS
                ? Categories.BOOK_TOPICS : Categories.ACADEMIC_TOPICS;
        for (Option option : topics) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chipGroup, false);
            chip.setText(option.label);
            chip.setChecked(option == selected);
            if (option.featured) {
                // Pil unggulan: wine dengan teks putih saat biasa, putih saat dipilih.
                int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
                chip.setChipBackgroundColor(new ColorStateList(states,
                        new int[]{color(R.color.libra_white), color(R.color.libra_wine)}));
                chip.setTextColor(new ColorStateList(states,
                        new int[]{color(R.color.libra_canvas), color(R.color.libra_white)}));
            }
            chip.setOnCheckedChangeListener((view, checked) -> {
                if (checked) {
                    viewModel.setTopic(option);
                } else if (viewModel.getTopic() == option) {
                    viewModel.setTopic(null);
                }
            });
            chipGroup.addView(chip);
        }
    }
}
