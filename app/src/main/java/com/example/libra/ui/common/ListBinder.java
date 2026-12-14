package com.example.libra.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.LayoutRes;
import java.util.List;

public final class ListBinder {
    private ListBinder() {}

    /** Mengisi LinearLayout dengan satu view per item, tanpa jarak. Untuk daftar pendek (± maksimal 30 baris). */
    public static <T> void bind(LinearLayout parent, List<T> items, @LayoutRes int itemLayout, Bind<T> bind) {
        bind(parent, items, itemLayout, 0, bind);
    }

    /** @param gapPx jarak vertikal antar item dalam piksel; 0 untuk item yang sudah punya margin sendiri */
    public static <T> void bind(LinearLayout parent, List<T> items, @LayoutRes int itemLayout, int gapPx,
                               Bind<T> bind) {
        parent.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        for (int i = 0; i < items.size(); i++) {
            View view = inflater.inflate(itemLayout, parent, false);
            if (gapPx > 0 && i > 0 && view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
                lp.topMargin = gapPx;
                view.setLayoutParams(lp);
            }
            bind.bind(view, items.get(i));
            parent.addView(view);
        }
    }

    public interface Bind<T> {
        void bind(View view, T item);
    }
}
