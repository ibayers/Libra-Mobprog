package com.example.libra.ui.discover;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.libra.R;
import com.example.libra.data.model.Categories;
import com.example.libra.data.model.Option;
import com.example.libra.ui.common.ListBinder;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Lembar kategori: memilih satu kategori memfilter hasil Discover (subject). */
public class CatalogSheet extends BottomSheetDialogFragment {
    private static final String KEY_SUBJECT = "subject";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_catalog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        ListBinder.bind((LinearLayout) root.findViewById(R.id.list_catalog), Categories.CATALOG,
                R.layout.item_list_row, 0, this::bindOption);
    }

    private void bindOption(View view, Option option) {
        view.findViewById(R.id.icon_circle).setVisibility(View.GONE);
        view.findViewById(R.id.text_meta).setVisibility(View.GONE);
        ((TextView) view.findViewById(R.id.text_title)).setText(option.label);
        view.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putString(KEY_SUBJECT, option.value);
            getParentFragmentManager().setFragmentResult(DiscoverViewModel.RESULT_CATALOG, result);
            dismiss();
        });
    }
}
