package com.example.libra.ui.common;

import android.view.View;
import android.view.ViewGroup;
import com.example.libra.R;

/** Segmented toggle dua tab (view_segmented.xml). */
public final class Segmented {
    private final View first;
    private final View second;

    private Segmented(ViewGroup container) {
        first = container.findViewById(R.id.seg_first);
        second = container.findViewById(R.id.seg_second);
    }

    /** @param onSelect dipanggil setelah pilihan berubah; baca tab lewat selected() */
    public static Segmented bind(ViewGroup container, View.OnClickListener onSelect) {
        Segmented s = new Segmented(container);
        s.first.setOnClickListener(v -> {
            s.select(0);
            onSelect.onClick(v);
        });
        s.second.setOnClickListener(v -> {
            s.select(1);
            onSelect.onClick(v);
        });
        return s;
    }

    public void select(int index) {
        first.setSelected(index == 0);
        second.setSelected(index == 1);
    }

    public int selected() {
        return second.isSelected() ? 1 : 0;
    }
}
