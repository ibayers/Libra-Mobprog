package com.example.libra.ui.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.libra.R;
import com.example.libra.data.model.Categories;
import com.example.libra.logic.AuthValidator;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Lembar sunting profil: mengubah nama dan minat baca user. Hasil lewat fragment result RESULT_PROFILE. */
public class EditProfileSheet extends BottomSheetDialogFragment {
    public static final String RESULT_PROFILE = "profile_edit";
    public static final String KEY_NAME = "name";
    public static final String KEY_INTERESTS = "interests";
    private static final String ARG_NAME = "arg_name";
    private static final String ARG_INTERESTS = "arg_interests";

    public static EditProfileSheet create(String name, List<String> interests) {
        EditProfileSheet sheet = new EditProfileSheet();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, name == null ? "" : name);
        args.putStringArrayList(ARG_INTERESTS, new ArrayList<>(interests));
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        String currentName = args.getString(ARG_NAME, "");
        ArrayList<String> currentInterests = args.getStringArrayList(ARG_INTERESTS);
        if (currentInterests == null) {
            currentInterests = new ArrayList<>();
        }

        TextInputLayout fieldName = root.findViewById(R.id.field_name);
        TextInputEditText inputName = root.findViewById(R.id.input_name);
        TextView textCount = root.findViewById(R.id.text_interests_count);
        ChipGroup chipGroup = root.findViewById(R.id.chip_group_interests);

        inputName.setText(currentName);
        inputName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                fieldName.setError(null);
            }
        });

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String interest : Categories.INTERESTS) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chipGroup, false);
            chip.setText(interest);
            chip.setCheckable(true);
            chip.setChecked(currentInterests.contains(interest));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> updateCount(chipGroup, textCount));
            chipGroup.addView(chip);
        }
        updateCount(chipGroup, textCount);

        root.findViewById(R.id.btn_save).setOnClickListener(v -> {
            String name = inputName.getText() == null ? "" : inputName.getText().toString().trim();
            if (AuthValidator.name(name) != AuthValidator.Error.NONE) {
                fieldName.setError(getString(R.string.error_field_required));
                return;
            }
            ArrayList<String> selected = new ArrayList<>();
            for (int i = 0; i < chipGroup.getChildCount(); i++) {
                Chip chip = (Chip) chipGroup.getChildAt(i);
                if (chip.isChecked()) {
                    selected.add(chip.getText().toString());
                }
            }
            Bundle result = new Bundle();
            result.putString(KEY_NAME, name);
            result.putStringArrayList(KEY_INTERESTS, selected);
            getParentFragmentManager().setFragmentResult(RESULT_PROFILE, result);
            dismiss();
        });
    }

    private void updateCount(ChipGroup group, TextView label) {
        int count = 0;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (((Chip) group.getChildAt(i)).isChecked()) {
                count++;
            }
        }
        label.setText(getString(R.string.profile_interests_count, count, Categories.INTERESTS.size()));
    }
}
