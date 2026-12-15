package com.example.libra.ui.research;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.libra.R;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.ActivityEvent;
import com.example.libra.ui.common.ListBinder;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Lembar "Recent Activity": seluruh aktivitas terbaru. */
public class ActivitySheet extends BottomSheetDialogFragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_activity, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        LinearLayout list = root.findViewById(R.id.list_activity);
        DummyData.activity((events, error) -> {
            if (error != null || getView() == null) {
                return;
            }
            ListBinder.bind(list, events, R.layout.item_list_row, 0, ActivitySheet::bindEvent);
        });
    }

    /** Satu baris aktivitas: ikon jenis, pesan, "detail · waktu relatif". Dipakai juga kartu di Research. */
    public static void bindEvent(View view, ActivityEvent event) {
        ((ImageView) view.findViewById(R.id.row_icon)).setImageResource(iconFor(event.type));
        ((TextView) view.findViewById(R.id.text_title)).setText(event.message);
        CharSequence when = DateUtils.getRelativeTimeSpanString(event.createdAt);
        ((TextView) view.findViewById(R.id.text_meta)).setText(
                event.detail == null || event.detail.isEmpty() ? when : event.detail + " · " + when);
        view.findViewById(R.id.row_chevron).setVisibility(View.GONE);
    }

    private static int iconFor(String type) {
        switch (type == null ? "" : type) {
            case ActivityEvent.NOTE_ADDED:
                return R.drawable.ic_pen_line;
            case ActivityEvent.REFERENCE_SAVED:
                return R.drawable.ic_bookmark;
            case ActivityEvent.BOOK_FINISHED:
                return R.drawable.ic_circle_check;
            default:
                return R.drawable.ic_folder;
        }
    }
}
