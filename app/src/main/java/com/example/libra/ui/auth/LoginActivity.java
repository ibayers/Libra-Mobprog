package com.example.libra.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

import com.example.libra.R;
import com.example.libra.logic.AuthValidator;
import com.example.libra.ui.common.LibraActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

/** Login dengan validasi form via AuthValidator (SDD §11). */
public class LoginActivity extends LibraActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        TextInputLayout fieldEmail = findViewById(R.id.field_email);
        TextInputLayout fieldPassword = findViewById(R.id.field_password);
        EditText inputEmail = findViewById(R.id.input_email);
        EditText inputPassword = findViewById(R.id.input_password);

        AuthErrors.clearErrorOnType(inputEmail, fieldEmail);
        AuthErrors.clearErrorOnType(inputPassword, fieldPassword);
        AuthErrors.wirePasswordToggle(inputPassword, findViewById(R.id.btn_toggle_password));

        findViewById(R.id.btn_forgot).setOnClickListener(v ->
                Snackbar.make(v, R.string.auth_forgot_placeholder, Snackbar.LENGTH_SHORT).show());

        findViewById(R.id.btn_sign_in).setOnClickListener(v -> {
            String email = AuthErrors.textOf(inputEmail);
            String password = AuthErrors.textOf(inputPassword);
            AuthValidator.Error emailErr = AuthValidator.email(email);
            AuthValidator.Error passErr = AuthValidator.password(password);
            fieldEmail.setError(AuthErrors.message(this, emailErr));
            fieldPassword.setError(AuthErrors.message(this, passErr));
            if (AuthValidator.login(email, password) == AuthValidator.Error.NONE) {
                AuthErrors.openHome(this);
            }
        });

        findViewById(R.id.btn_to_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }
}
