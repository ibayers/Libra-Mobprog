package com.example.libra.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.libra.BuildConfig;
import com.example.libra.R;
import com.example.libra.data.model.UserProfile;
import com.example.libra.ui.auth.LoginActivity;
import com.example.libra.ui.common.UiState;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Profile & Settings (SDD §11). Frame: 11-profile.png. */
public class ProfileFragment extends Fragment {
    private ProfileViewModel viewModel;
    private UiState uiState;
    private TextView textAvatar;
    private TextView textName;
    private TextView textEmail;
    private ChipGroup chipInterests;
    private TextView statBooks;
    private TextView statProjects;
    private TextView statNotes;
    private UserProfile currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        uiState = UiState.bind(root);

        textAvatar = root.findViewById(R.id.btn_avatar);
        textName = root.findViewById(R.id.text_name);
        textEmail = root.findViewById(R.id.text_email);
        chipInterests = root.findViewById(R.id.chip_group_interests);
        statBooks = root.findViewById(R.id.stat_books);
        statProjects = root.findViewById(R.id.stat_projects);
        statNotes = root.findViewById(R.id.stat_notes);

        root.findViewById(R.id.btn_edit_profile).setOnClickListener(v -> {
            if (currentUser != null) {
                EditProfileSheet.create(currentUser.name, currentUser.interests)
                        .show(getParentFragmentManager(), "edit_profile");
            }
        });

        getParentFragmentManager().setFragmentResultListener(EditProfileSheet.RESULT_PROFILE,
                getViewLifecycleOwner(), (key, bundle) -> {
                    String name = bundle.getString(EditProfileSheet.KEY_NAME, "");
                    List<String> interests = bundle.getStringArrayList(EditProfileSheet.KEY_INTERESTS);
                    viewModel.updateProfile(name, interests == null ? new ArrayList<>() : interests);
                    if (getView() != null) {
                        Snackbar.make(getView(), R.string.profile_saved, Snackbar.LENGTH_SHORT).show();
                    }
                });

        setupSettings(root);
        viewModel.getUi().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.load();
    }

    private void render(ProfileViewModel.ProfileUi ui) {
        if (ui.state == ProfileViewModel.State.LOADING) {
            uiState.loading();
            return;
        }
        if (ui.state == ProfileViewModel.State.ERROR) {
            uiState.error(getString(R.string.error_generic), v -> viewModel.load());
            return;
        }
        uiState.content();
        currentUser = ui.user;
        textAvatar.setText(UserProfile.initials(ui.user.name));
        textName.setText(ui.user.name);
        textEmail.setText(ui.user.email);

        chipInterests.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (String interest : ui.user.interests) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, chipInterests, false);
            chip.setText(interest);
            chip.setCheckable(false);
            chip.setClickable(false);
            chipInterests.addView(chip);
        }

        statBooks.setText(String.format(Locale.US, "%02d", ui.booksRead));
        statProjects.setText(String.format(Locale.US, "%02d", ui.projectCount));
        statNotes.setText(String.format(Locale.US, "%02d", ui.noteCount));
    }

    private void setupSettings(View root) {
        View rowNotifications = bindRow(root, R.id.row_notifications, R.drawable.ic_bell,
                R.string.profile_row_notifications, null, true, false);
        rowNotifications.setOnClickListener(v ->
                Snackbar.make(root, R.string.profile_notifications_placeholder, Snackbar.LENGTH_SHORT).show());

        View rowReminders = bindRow(root, R.id.row_reminders, R.drawable.ic_bell_ring,
                R.string.profile_row_reminders, null, false, true);
        MaterialSwitch switchReminders = rowReminders.findViewById(R.id.switch_reminders);
        rowReminders.setOnClickListener(v -> switchReminders.toggle());
        switchReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                Snackbar.make(root, R.string.profile_reminders_placeholder, Snackbar.LENGTH_SHORT).show();
            }
        });

        View rowTheme = bindRow(root, R.id.row_theme, R.drawable.ic_sun,
                R.string.profile_row_theme, getString(R.string.profile_theme_value), false, false);
        rowTheme.setClickable(false);
        rowTheme.setBackground(null);

        View rowPrivacy = bindRow(root, R.id.row_privacy, R.drawable.ic_shield,
                R.string.profile_row_privacy, null, true, false);
        rowPrivacy.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_privacy_title)
                .setMessage(R.string.profile_privacy_body)
                .setPositiveButton(android.R.string.ok, null)
                .show());

        String version = "v" + BuildConfig.VERSION_NAME;
        View rowAbout = bindRow(root, R.id.row_about, R.drawable.ic_info,
                R.string.profile_row_about, version, true, false);
        rowAbout.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_about_title)
                .setMessage(getString(R.string.profile_about_body, BuildConfig.VERSION_NAME))
                .setPositiveButton(android.R.string.ok, null)
                .show());

        View rowSignOut = bindRow(root, R.id.row_sign_out, R.drawable.ic_log_out,
                R.string.profile_row_sign_out, null, false, false);
        int errorColor = ContextCompat.getColor(requireContext(), R.color.libra_error);
        ((ImageView) rowSignOut.findViewById(R.id.row_icon)).setColorFilter(errorColor);
        ((TextView) rowSignOut.findViewById(R.id.text_title)).setTextColor(errorColor);
        rowSignOut.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_sign_out_title)
                .setMessage(R.string.profile_sign_out_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.profile_row_sign_out, (dialog, which) -> startActivity(
                        new Intent(requireContext(), LoginActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)))
                .show());
    }

    private View bindRow(View root, int rowId, @DrawableRes int iconRes, @StringRes int titleRes,
                         @Nullable String value, boolean showChevron, boolean showSwitch) {
        View row = root.findViewById(rowId);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.text_title)).setText(titleRes);

        TextView valueView = row.findViewById(R.id.row_value);
        if (value != null) {
            valueView.setVisibility(View.VISIBLE);
            valueView.setText(value);
        } else {
            valueView.setVisibility(View.GONE);
        }

        row.findViewById(R.id.row_chevron).setVisibility(showChevron ? View.VISIBLE : View.GONE);
        row.findViewById(R.id.switch_reminders).setVisibility(showSwitch ? View.VISIBLE : View.GONE);
        return row;
    }
}
