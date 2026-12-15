package com.example.libra.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;

import com.example.libra.R;
import com.example.libra.logic.AuthValidator;
import com.example.libra.ui.main.MainActivity;
import com.google.android.material.textfield.TextInputLayout;

/** Pemetaan error AuthValidator ke string dan helper form auth bersama. */
public final class AuthErrors {
    private AuthErrors() {}

    public static String message(Context context, AuthValidator.Error error) {
        switch (error) {
            case REQUIRED:
                return context.getString(R.string.error_field_required);
            case EMAIL:
                return context.getString(R.string.auth_error_email);
            case PASSWORD_SHORT:
                return context.getString(R.string.auth_error_password_short);
            case MISMATCH:
                return context.getString(R.string.auth_error_mismatch);
            case TERMS:
                return context.getString(R.string.auth_error_terms);
            default:
                return null;
        }
    }

    static void clearErrorOnType(EditText input, TextInputLayout field) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                field.setError(null);
            }
        });
    }

    static void wirePasswordToggle(EditText input, ImageButton toggle) {
        toggle.setOnClickListener(v -> {
            int variation = input.getInputType() & InputType.TYPE_MASK_VARIATION;
            boolean currentlyVisible = variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
            int selStart = input.getSelectionStart();
            int selEnd = input.getSelectionEnd();
            input.setInputType(InputType.TYPE_CLASS_TEXT | (currentlyVisible
                    ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
            if (selStart >= 0 && selEnd >= 0) {
                input.setSelection(selStart, selEnd);
            }
            toggle.setImageResource(currentlyVisible ? R.drawable.ic_eye : R.drawable.ic_eye_off);
        });
    }

    static String textOf(EditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    static void openHome(Context context) {
        context.startActivity(new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }
}
