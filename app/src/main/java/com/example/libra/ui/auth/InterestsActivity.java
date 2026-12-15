package com.example.libra.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.libra.R;
import com.example.libra.data.model.Categories;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.main.MainActivity;
import com.example.libra.util.Prefs;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;

/** Pemilihan minat baca saat onboarding (SDD §7, §11). */
public class InterestsActivity extends LibraActivity {
    private static final String STATE_SELECTED = "selected";

    private ChipGroup chipGroup;
    private TextView textCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_interests);

        chipGroup = findViewById(R.id.chip_group_interests);
        textCount = findViewById(R.id.text_count);

        ArrayList<String> restored = savedInstanceState == null ? null
                : savedInstanceState.getStringArrayList(STATE_SELECTED);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String interest : Categories.INTERESTS) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chipGroup, false);
            chip.setText(interest);
            chip.setCheckable(true);
            if (restored != null && restored.contains(interest)) {
                chip.setChecked(true);
            }
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> updateCount());
            chipGroup.addView(chip);
        }
        updateCount();

        findViewById(R.id.btn_skip).setOnClickListener(v -> finishOnboarding(Collections.emptyList()));
        findViewById(R.id.btn_continue).setOnClickListener(v -> {
            ArrayList<String> selected = selectedInterests();
            if (selected.isEmpty()) {
                Snackbar.make(v, R.string.interests_error_empty, Snackbar.LENGTH_SHORT).show();
                return;
            }
            finishOnboarding(selected);
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_SELECTED, selectedInterests());
    }

    private ArrayList<String> selectedInterests() {
        ArrayList<String> selected = new ArrayList<>();
        for (int i = 0; i < chipGroup.getChildCount(); i++) {
            Chip chip = (Chip) chipGroup.getChildAt(i);
            if (chip.isChecked()) {
                selected.add(chip.getText().toString());
            }
        }
        return selected;
    }

    private void updateCount() {
        int count = selectedInterests().size();
        textCount.setText(getString(R.string.profile_interests_count, count, Categories.INTERESTS.size()));
    }

    private void finishOnboarding(java.util.List<String> interests) {
        Prefs prefs = Prefs.get(this);
        prefs.setPendingInterests(interests);
        prefs.setOnboardingDone();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
