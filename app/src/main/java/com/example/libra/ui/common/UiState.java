package com.example.libra.ui.common;

import android.view.View;
import android.widget.TextView;
import com.example.libra.R;

/** Mengatur state view bersama. Layout boleh menghilangkan state yang tidak relevan. */
public final class UiState {
    private final View content, loading, empty, error;
    private final TextView emptyTitle, emptyBody, emptyCta, errorMessage;
    private final View retry;

    private UiState(View root) {
        content = root.findViewById(R.id.state_content);
        loading = root.findViewById(R.id.state_loading);
        empty = root.findViewById(R.id.state_empty);
        error = root.findViewById(R.id.state_error);
        emptyTitle = empty == null ? null : empty.findViewById(R.id.state_empty_title);
        emptyBody = empty == null ? null : empty.findViewById(R.id.state_empty_body);
        emptyCta = empty == null ? null : empty.findViewById(R.id.state_empty_cta);
        errorMessage = error == null ? null : error.findViewById(R.id.state_error_message);
        retry = error == null ? null : error.findViewById(R.id.state_error_retry);
    }

    public static UiState bind(View root) {
        return new UiState(root);
    }

    public void loading() {
        show(loading);
    }

    public void content() {
        show(content);
    }

    public void empty(String title, String body, String ctaText, View.OnClickListener onCta) {
        if (empty == null) {
            content();
            return;
        }
        emptyTitle.setText(title);
        emptyBody.setText(body);
        emptyCta.setVisibility(ctaText == null ? View.GONE : View.VISIBLE);
        if (ctaText != null) {
            emptyCta.setText(ctaText);
            emptyCta.setOnClickListener(onCta);
        }
        show(empty);
    }

    public void error(String message, View.OnClickListener onRetry) {
        if (error == null) {
            content();
            return;
        }
        errorMessage.setText(message);
        retry.setOnClickListener(onRetry);
        show(error);
    }

    private void show(View visible) {
        for (View v : new View[]{content, loading, empty, error}) {
            if (v != null) {
                v.setVisibility(v == visible ? View.VISIBLE : View.GONE);
            }
        }
    }
}
