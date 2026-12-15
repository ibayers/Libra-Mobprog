package com.example.libra.ui.common;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import com.bumptech.glide.Glide;
import com.example.libra.R;
import com.example.libra.logic.BookMapper;

/**
 * Cover buku: gambar asli lewat Glide bila ada coverId; selain itu warna solid dari judul dengan judul
 * dan penulis di atasnya, seperti di desain.
 */
public final class Covers {
    private static final int[] BACKGROUNDS = {R.color.libra_burgundy, R.color.libra_wine, R.color.libra_blush,
            R.color.libra_graphite, R.color.libra_white};
    private static final int[] TEXT_COLORS = {R.color.libra_white, R.color.libra_white, R.color.libra_canvas,
            R.color.libra_white, R.color.libra_canvas};

    private Covers() {}

    /** Cover ukuran 'M' untuk daftar. */
    public static void bind(ViewGroup cover, String title, String author, Long coverId) {
        bind(cover, title, author, coverId, 'M');
    }

    /** Cover asli bila ada coverId; selain itu cover teks. Ukuran 'M' untuk daftar, 'L' untuk detail. */
    public static void bind(ViewGroup cover, String title, String author, Long coverId, char size) {
        String url = BookMapper.coverUrl(coverId, size);
        boolean isText = url == null;
        cover.findViewById(R.id.cover_image).setVisibility(isText ? View.GONE : View.VISIBLE);
        cover.findViewById(R.id.cover_title).setVisibility(isText ? View.VISIBLE : View.GONE);
        cover.findViewById(R.id.cover_author).setVisibility(isText ? View.VISIBLE : View.GONE);
        if (isText) {
            text(cover, title, author);
            return;
        }
        // Siklus hidup permintaan mengikuti view; Glide membersihkannya saat view lepas.
        ViewCompat.setBackgroundTintList(cover, null);
        cover.setContentDescription(author.isEmpty() ? title : title + " — " + author);
        Glide.with(cover).load(url).centerCrop().into((ImageView) cover.findViewById(R.id.cover_image));
    }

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
