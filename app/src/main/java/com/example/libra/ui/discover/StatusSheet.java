package com.example.libra.ui.discover;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.libra.R;
import com.example.libra.data.model.ReadingStatus;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Lembar "Add to shelf": memilih status baca atau menghapus buku dari rak.
 * Hasil lewat fragment result RESULT_STATUS: nama ReadingStatus atau "REMOVE".
 */
public class StatusSheet extends BottomSheetDialogFragment {
    public static final String RESULT_STATUS = "status";
    public static final String STATUS_REMOVE = "REMOVE";
    private static final String ARG_STATUS = "status";
    private static final String ARG_ON_SHELF = "on_shelf";

    /** @param currentStatus status saat ini (null bila buku belum ada di rak) */
    public static StatusSheet create(@Nullable String currentStatus, boolean onShelf) {
        StatusSheet sheet = new StatusSheet();
        Bundle args = new Bundle();
        args.putString(ARG_STATUS, currentStatus);
        args.putBoolean(ARG_ON_SHELF, onShelf);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_status, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        String current = args.getString(ARG_STATUS);
        boolean onShelf = args.getBoolean(ARG_ON_SHELF);

        if (onShelf) {
            root.findViewById(R.id.btn_remove).setVisibility(View.VISIBLE);
        }
        if (ReadingStatus.WANT_TO_READ.name().equals(current)) {
            ((android.widget.RadioButton) root.findViewById(R.id.option_want)).setChecked(true);
        } else if (ReadingStatus.READING.name().equals(current)) {
            ((android.widget.RadioButton) root.findViewById(R.id.option_reading)).setChecked(true);
        } else if (ReadingStatus.FINISHED.name().equals(current)) {
            ((android.widget.RadioButton) root.findViewById(R.id.option_finished)).setChecked(true);
        }

        android.widget.RadioGroup options = root.findViewById(R.id.options);
        options.setOnCheckedChangeListener((group, checkedId) -> root.findViewById(R.id.btn_remove)
                .setEnabled(true));
        root.findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            int checked = options.getCheckedRadioButtonId();
            if (checked == View.NO_ID) {
                return;
            }
            String status = checked == R.id.option_reading ? ReadingStatus.READING.name()
                    : checked == R.id.option_finished ? ReadingStatus.FINISHED.name()
                    : ReadingStatus.WANT_TO_READ.name();
            Bundle result = new Bundle();
            result.putString(RESULT_STATUS, status);
            getParentFragmentManager().setFragmentResult(RESULT_STATUS, result);
            dismiss();
        });
        root.findViewById(R.id.btn_remove).setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putString(RESULT_STATUS, STATUS_REMOVE);
            getParentFragmentManager().setFragmentResult(RESULT_STATUS, result);
            dismiss();
        });
    }
}
