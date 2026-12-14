package com.example.libra.ui.discover;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.libra.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Lembar filter Discover: penulis, bahasa, tahun, ISBN/DOI, open access. Hasil lewat fragment result. */
public class FilterSheet extends BottomSheetDialogFragment {
    private static final String ARG_TAB = "tab";
    private static final String ARG_FILTERS = "filters";
    private static final String KEY_TAB = "tab";

    public static FilterSheet create(DiscoverViewModel.Tab tab, DiscoverViewModel.Filters current) {
        FilterSheet sheet = new FilterSheet();
        Bundle args = new Bundle();
        args.putString(ARG_TAB, tab.name());
        args.putSerializable(ARG_FILTERS, current);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_discover_filter, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        boolean books = DiscoverViewModel.Tab.valueOf(args.getString(ARG_TAB, "BOOKS")) == DiscoverViewModel.Tab.BOOKS;
        DiscoverViewModel.Filters current = args.getSerializable(ARG_FILTERS) instanceof DiscoverViewModel.Filters
                ? (DiscoverViewModel.Filters) args.getSerializable(ARG_FILTERS) : new DiscoverViewModel.Filters();
        root.findViewById(R.id.block_language).setVisibility(books ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.block_book).setVisibility(books ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.block_paper).setVisibility(books ? View.GONE : View.VISIBLE);

        EditText author = root.findViewById(R.id.input_author);
        EditText year = root.findViewById(R.id.input_year);
        EditText isbn = root.findViewById(R.id.input_isbn);
        EditText yearFrom = root.findViewById(R.id.input_year_from);
        EditText yearTo = root.findViewById(R.id.input_year_to);
        EditText doi = root.findViewById(R.id.input_doi);
        AutoCompleteTextView language = root.findViewById(R.id.input_language);
        String[] languages = {getString(R.string.filter_any), getString(R.string.filter_language_english),
                getString(R.string.filter_language_indonesian)};
        language.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, languages));
        language.setOnItemClickListener((parent, view, position, id) -> language.setText(languages[position], false));

        author.setText(current.author);
        year.setText(current.year > 0 ? String.valueOf(current.year) : "");
        isbn.setText("");
        yearFrom.setText(current.yearFrom > 0 ? String.valueOf(current.yearFrom) : "");
        yearTo.setText(current.yearTo > 0 ? String.valueOf(current.yearTo) : "");
        doi.setText("");
        language.setText("ind".equals(current.language) ? languages[2]
                : "eng".equals(current.language) ? languages[1] : languages[0], false);
        MaterialSwitch switchOa = root.findViewById(R.id.switch_open_access);
        switchOa.setChecked(current.openAccessOnly);

        root.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            author.setText("");
            year.setText("");
            isbn.setText("");
            yearFrom.setText("");
            yearTo.setText("");
            doi.setText("");
            language.setText(languages[0], false);
            switchOa.setChecked(false);
        });
        root.findViewById(R.id.btn_apply).setOnClickListener(v -> {
            DiscoverViewModel.Filters filters = new DiscoverViewModel.Filters();
            filters.author = author.getText().toString().trim();
            filters.language = language.getText().toString().equals(languages[1]) ? "eng"
                    : language.getText().toString().equals(languages[2]) ? "ind" : "";
            filters.year = number(year);
            filters.doiOrIsbn = books ? isbn.getText().toString().trim() : doi.getText().toString().trim();
            filters.yearFrom = books ? 0 : number(yearFrom);
            filters.yearTo = books ? 0 : number(yearTo);
            filters.openAccessOnly = !books && switchOa.isChecked();
            Bundle result = new Bundle();
            filters.writeTo(result);
            getParentFragmentManager().setFragmentResult(DiscoverViewModel.RESULT_FILTERS, result);
            dismiss();
        });
    }

    private static int number(EditText input) {
        try {
            return Integer.parseInt(input.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
