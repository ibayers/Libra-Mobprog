package com.example.libra.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.viewpager2.widget.ViewPager2;

import com.example.libra.R;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.main.MainActivity;
import com.google.android.material.button.MaterialButton;

/** Onboarding 3 halaman (SDD §7, Frame: 02-onboarding-discover.png). */
public class OnboardingActivity extends LibraActivity {
    private ViewPager2 pager;
    private LinearLayout dots;
    private MaterialButton btnNext;
    private int pageCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        pager = findViewById(R.id.pager);
        dots = findViewById(R.id.dots);
        btnNext = findViewById(R.id.btn_next);

        OnboardingPagerAdapter adapter = new OnboardingPagerAdapter();
        pageCount = adapter.getItemCount();
        pager.setAdapter(adapter);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateControls(position);
            }
        });

        findViewById(R.id.btn_skip).setOnClickListener(v -> proceed());
        btnNext.setOnClickListener(v -> {
            int current = pager.getCurrentItem();
            if (current + 1 < pageCount) {
                pager.setCurrentItem(current + 1, true);
            } else {
                proceed();
            }
        });
        updateControls(0);
    }

    private void updateControls(int position) {
        float density = getResources().getDisplayMetrics().density;
        int activeWidth = Math.round(22 * density);
        int dotSize = Math.round(6 * density);
        for (int i = 0; i < dots.getChildCount(); i++) {
            View dot = dots.getChildAt(i);
            boolean active = i == position;
            dot.setBackgroundResource(active ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
            ViewGroup.LayoutParams lp = dot.getLayoutParams();
            lp.width = active ? activeWidth : dotSize;
            lp.height = dotSize;
            dot.setLayoutParams(lp);
        }
        btnNext.setText(position + 1 == pageCount ? R.string.onboarding_get_started : R.string.onboarding_next);
    }

    private void proceed() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
