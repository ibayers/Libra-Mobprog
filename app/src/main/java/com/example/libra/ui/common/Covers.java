package com.example.libra.ui.common;

import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import com.example.libra.R;

/** Cover buku tanpa gambar: warna solid dari judul dengan judul dan penulis di atasnya, seperti di desain. */
public final class Covers {
    private static final int[] BACKGROUNDS = {R.color.libra_burgundy, R.color.libra_wine, R.color.libra_blush,
            R.color.libra_graphite, R.color.libra_white};
    private static final int[] TEXT_COLORS = {R.color.libra_white, R.color.libra_white, R.color.libra_canvas,
            R.color.libra_white, R.color.libra_canvas};

    private Covers() {}

    public static void text(ViewGroup cover, String title, String author) {
        int variant = Math.abs(title.hashCode()) % BACKGROUNDS.length;
        int textColor = ContextCompat.getColor(cover.getContext(), TEXT_COLORS[variant]);
        ViewCompat.setBackgroundTintList(cover, ContextCompat.getColorStateList(cover.getContext(), BACKGROUNDS[variant]));
        TextView t = cover.findViewById(R.id.cover_title);
        TextView a = cover.findViewById(R.id.cover_author);
        t.setText(title);
        t.setTextColor(textColor);
        a.setText(author);
        a.setTextColor(textColor);
        cover.setContentDescription(author.isEmpty() ? title : title + " — " + author);
    }
}
