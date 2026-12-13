package com.example.libra.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.LayoutRes;
import java.util.List;

public final class ListBinder {
    private ListBinder() {}

    /** Mengisi LinearLayout dengan satu view per item. Untuk daftar pendek (± maksimal 30 baris). */
    public static <T> void bind(LinearLayout parent, List<T> items, @LayoutRes int itemLayout, Bind<T> bind) {
        parent.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        for (T item : items) {
            View view = inflater.inflate(itemLayout, parent, false);
            bind.bind(view, item);
            parent.addView(view);
        }
    }

    public interface Bind<T> {
        void bind(View view, T item);
    }
}
