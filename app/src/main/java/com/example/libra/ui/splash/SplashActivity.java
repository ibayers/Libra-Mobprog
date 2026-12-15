package com.example.libra.ui.splash;

import android.content.Intent;
import android.os.Bundle;

import androidx.core.splashscreen.SplashScreen;

import com.example.libra.R;
import com.example.libra.ui.auth.OnboardingActivity;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.main.MainActivity;
import com.example.libra.util.Prefs;

/** Welcome & router peluncuran pertama (SDD §7, Frame: 01-splash.png). */
public class SplashActivity extends LibraActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        if (Prefs.get(this).onboardingDone()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_splash);
        findViewById(R.id.btn_start).setOnClickListener(v -> {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
        });
    }
}
