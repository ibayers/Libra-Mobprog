package com.example.libra.ui.common;

import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Pembantu untuk dialog berisi input. */
public final class Dialogs {
    private Dialogs() {}

    /**
     * Di Android 15+ (edge-to-edge) jendela dialog tidak menyusut sendiri saat keyboard muncul,
     * sehingga tombol di bawah tertutup keyboard. Jendela dibuat setinggi layar lalu diberi ruang
     * kosong setinggi keyboard di bawahnya, sehingga dialog terpusat di area di atas keyboard.
     * Panggil dari setOnShowListener.
     */
    public static void keepAboveKeyboard(AlertDialog dialog) {
        if (dialog.getWindow() == null) {
            return;
        }
        // Jendela wrap_content tidak cukup tinggi untuk menampung padding; jadikan setinggi layar (latarnya transparan).
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        View decor = dialog.getWindow().getDecorView();
        ViewCompat.setOnApplyWindowInsetsListener(decor, (v, insets) -> {
            v.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            return insets;
        });
        // Insets mungkin sudah aktif saat dialog muncul (keyboard terbuka lebih dulu).
        ViewCompat.requestApplyInsets(decor);
    }
}
