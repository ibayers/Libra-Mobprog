package com.example.libra.ui.mybooks;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.libra.R;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.logic.Progress;
import com.example.libra.ui.common.Covers;
import com.example.libra.ui.common.ListBinder;
import com.example.libra.ui.common.UiState;
import com.example.libra.ui.discover.BookDetailActivity;
import com.example.libra.ui.discover.StatusSheet;
import com.example.libra.ui.main.MainActivity;
import com.example.libra.util.StatusChip;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/** My Books (SDD §11): rak pribadi dengan filter, cari, sort, dan ubah status. */
public class MyBooksFragment extends Fragment {
    private MyBooksViewModel viewModel;
    private UiState uiState;
    private LinearLayout listShelf;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_books, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(MyBooksViewModel.class);
        uiState = UiState.bind(root);
        listShelf = root.findViewById(R.id.list_shelf);

        bindStatusChips((ChipGroup) root.findViewById(R.id.chip_group_status));
        root.findViewById(R.id.btn_sort).setOnClickListener(this::showSortMenu);
        TextView search = root.findViewById(R.id.search_input);
        search.setHint(R.string.my_books_search_hint);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setQuery(s.toString());
            }
        });

        getParentFragmentManager().setFragmentResultListener(StatusSheet.RESULT_STATUS,
                getViewLifecycleOwner(), (key, bundle) -> {
                    Object tag = listShelf.getTag();
                    if (!(tag instanceof ShelfEntry)) {
                        return;
                    }
                    ShelfEntry entry = (ShelfEntry) tag;
                    String status = bundle.getString(StatusSheet.RESULT_STATUS);
                    if (StatusSheet.STATUS_REMOVE.equals(status)) {
                        viewModel.remove(entry.book);
                    } else {
                        viewModel.setStatus(entry.book, ReadingStatus.valueOf(status));
                    }
                });

        viewModel.getUi().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void render(MyBooksViewModel.ShelfUi ui) {
        if (ui.state == MyBooksViewModel.State.LOADING) {
            uiState.loading();
            return;
        }
        if (ui.state == MyBooksViewModel.State.ERROR) {
            uiState.error(getString(R.string.error_generic), v -> viewModel.load());
            return;
        }
        if (ui.entries.isEmpty()) {
            uiState.empty(getString(R.string.my_books_empty_title), getString(R.string.my_books_empty_body),
                    getString(R.string.my_books_empty_cta), v -> openTab(MainActivity.TAB_DISCOVER));
            return;
        }
        uiState.content();
        int gap = Math.round(12 * getResources().getDisplayMetrics().density);
        ListBinder.bind(listShelf, ui.entries, R.layout.item_shelf_card, gap, this::bindEntry);
    }

    private void bindEntry(View view, ShelfEntry entry) {
        Covers.text((ViewGroup) view.findViewById(R.id.cover), entry.book.title, entry.book.authorText());
        ((TextView) view.findViewById(R.id.text_title)).setText(entry.book.title);
        ((TextView) view.findViewById(R.id.text_author)).setText(entry.book.authorText());
        StatusChip.bind(view.findViewById(R.id.chip_status), entry.status);
        LinearProgressIndicator progress = view.findViewById(R.id.row_progress);
        progress.setProgressCompat(Progress.percent(entry.currentPage, entry.totalPages), false);
        ((TextView) view.findViewById(R.id.text_progress)).setText(
                entry.status == ReadingStatus.WANT_TO_READ ? getString(R.string.shelf_added, relative(entry.addedAt))
                        : entry.status == ReadingStatus.FINISHED ? getString(R.string.shelf_finished, relative(entry.finishedAt))
                        : getString(R.string.shelf_progress, entry.currentPage, entry.totalPages));
        view.setOnClickListener(v -> startActivity(new Intent(requireContext(), BookDetailActivity.class)
                .putExtra(BookDetailActivity.EXTRA_BOOK, entry.book)));
        view.setOnLongClickListener(v -> {
            listShelf.setTag(entry);
            StatusSheet.create(entry.status.name(), true)
                    .show(getParentFragmentManager(), "status");
            return true;
        });
    }

    private void bindStatusChips(ChipGroup group) {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int[][] items = {
                {R.string.filter_all, 0},
                {R.string.status_want_to_read, 1},
                {R.string.status_reading, 2},
                {R.string.status_finished, 3}};
        for (int[] item : items) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, group, false);
            chip.setText(item[0]);
            if (item[1] == 0) {
                chip.setChecked(true);
            }
            chip.setOnCheckedChangeListener((view, checked) -> {
                if (!checked) {
                    return;
                }
                viewModel.setFilter(item[1] == 0 ? null
                        : item[1] == 1 ? ReadingStatus.WANT_TO_READ
                        : item[1] == 2 ? ReadingStatus.READING : ReadingStatus.FINISHED);
            });
            group.addView(chip);
        }
    }

    private void showSortMenu(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 0, 0, R.string.sort_recently_added);
        menu.getMenu().add(0, 1, 1, R.string.sort_title);
        menu.getMenu().add(0, 2, 2, R.string.sort_author);
        menu.getMenu().add(0, 3, 3, R.string.sort_progress);
        menu.setOnMenuItemClickListener(item -> {
            viewModel.setSort(item.getItemId() == 1 ? "title" : item.getItemId() == 2 ? "author"
                    : item.getItemId() == 3 ? "progress" : "added");
            ((MaterialButton) anchor).setText(item.getTitle());
            return true;
        });
        menu.show();
    }

    private String relative(long when) {
        return String.valueOf(android.text.format.DateUtils.getRelativeTimeSpanString(when));
    }

    private void openTab(int tab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).select(tab, true);
        }
    }
}
