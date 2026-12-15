package com.example.libra.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Satu-satunya tempat yang menyentuh SharedPreferences. */
public final class Prefs {
    private static final String ONBOARDING_DONE = "onboarding_done";
    private static final String PENDING_INTERESTS = "pending_interests";

    private final SharedPreferences sp;

    private Prefs(Context context) {
        sp = context.getApplicationContext().getSharedPreferences("libra_prefs", Context.MODE_PRIVATE);
    }

    public static Prefs get(Context context) {
        return new Prefs(context);
    }

    public boolean onboardingDone() {
        return sp.getBoolean(ONBOARDING_DONE, false);
    }

    public void setOnboardingDone() {
        sp.edit().putBoolean(ONBOARDING_DONE, true).apply();
    }

    public List<String> pendingInterests() {
        return new ArrayList<>(sp.getStringSet(PENDING_INTERESTS, new HashSet<>()));
    }

    public void setPendingInterests(List<String> interests) {
        sp.edit().putStringSet(PENDING_INTERESTS, new HashSet<>(interests)).apply();
    }
}
