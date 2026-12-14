package com.example.libra.util;

import android.content.Context;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.libra.R;
import com.example.libra.data.model.ReadingStatus;

/** Chip status baca: graphite (Want to Read), burgundy (Reading), putih (Finished). */
public final class StatusChip {
    private StatusChip() {}

    public static void bind(TextView view, ReadingStatus status) {
        int bg;
        int color;
        if (status == ReadingStatus.READING) {
            bg = R.drawable.bg_status_reading;
            color = R.color.libra_white;
        } else if (status == ReadingStatus.FINISHED) {
            bg = R.drawable.bg_status_finished;
            color = R.color.libra_canvas;
        } else {
            bg = R.drawable.bg_status_want;
            color = R.color.libra_ink_muted;
        }
        view.setBackgroundResource(bg);
        view.setTextColor(ContextCompat.getColor(view.getContext(), color));
        view.setText(label(view.getContext(), status));
    }

    public static String label(Context context, ReadingStatus status) {
        int res = status == ReadingStatus.READING ? R.string.status_reading
                : status == ReadingStatus.FINISHED ? R.string.status_finished : R.string.status_want_to_read;
        return context.getString(res);
    }

    /** Chip status project: aktif burgundy dengan teks putih, selesai graphite dengan teks muted. Teks diatur pemanggil. */
    public static void project(TextView view, boolean active) {
        view.setBackgroundResource(active ? R.drawable.bg_status_reading : R.drawable.bg_status_want);
        view.setTextColor(ContextCompat.getColor(view.getContext(),
                active ? R.color.libra_white : R.color.libra_ink_muted));
    }
}
