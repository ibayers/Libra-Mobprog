package com.example.libra.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import com.example.libra.R;
import com.example.libra.logic.AuthValidator;
import com.example.libra.ui.common.LibraActivity;
import com.google.android.material.textfield.TextInputLayout;

/** Register dengan validasi form via AuthValidator (SDD §11). */
public class RegisterActivity extends LibraActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        TextInputLayout fieldName = findViewById(R.id.field_name);
        TextInputLayout fieldEmail = findViewById(R.id.field_email);
        TextInputLayout fieldPassword = findViewById(R.id.field_password);
        TextInputLayout fieldConfirm = findViewById(R.id.field_confirm);
        EditText inputName = findViewById(R.id.input_name);
        EditText inputEmail = findViewById(R.id.input_email);
        EditText inputPassword = findViewById(R.id.input_password);
        EditText inputConfirm = findViewById(R.id.input_confirm);
        CheckBox checkTerms = findViewById(R.id.check_terms);
        TextView textTermsError = findViewById(R.id.text_terms_error);

        AuthErrors.clearErrorOnType(inputName, fieldName);
        AuthErrors.clearErrorOnType(inputEmail, fieldEmail);
        AuthErrors.clearErrorOnType(inputPassword, fieldPassword);
        AuthErrors.clearErrorOnType(inputConfirm, fieldConfirm);
        AuthErrors.wirePasswordToggle(inputPassword, findViewById(R.id.btn_toggle_password));
        AuthErrors.wirePasswordToggle(inputConfirm, findViewById(R.id.btn_toggle_confirm));

        checkTerms.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                textTermsError.setVisibility(View.GONE);
            }
        });

        findViewById(R.id.btn_create).setOnClickListener(v -> {
            String name = AuthErrors.textOf(inputName);
            String email = AuthErrors.textOf(inputEmail);
            String password = AuthErrors.textOf(inputPassword);
            String confirm = AuthErrors.textOf(inputConfirm);
            boolean accepted = checkTerms.isChecked();

            AuthValidator.Error nameErr = AuthValidator.name(name);
            AuthValidator.Error emailErr = AuthValidator.email(email);
            AuthValidator.Error passErr = AuthValidator.password(password);
            AuthValidator.Error confirmErr = !password.equals(confirm)
                    ? AuthValidator.Error.MISMATCH : AuthValidator.Error.NONE;

            fieldName.setError(AuthErrors.message(this, nameErr));
            fieldEmail.setError(AuthErrors.message(this, emailErr));
            fieldPassword.setError(AuthErrors.message(this, passErr));
            fieldConfirm.setError(AuthErrors.message(this, confirmErr));

            if (!accepted) {
                textTermsError.setText(AuthErrors.message(this, AuthValidator.Error.TERMS));
                textTermsError.setVisibility(View.VISIBLE);
            } else {
                textTermsError.setVisibility(View.GONE);
            }

            if (AuthValidator.registration(name, email, password, confirm, accepted) == AuthValidator.Error.NONE) {
                AuthErrors.openHome(this);
            }
        });

        findViewById(R.id.btn_to_login).setOnClickListener(v -> finish());
    }
}
