package com.example.libra.data;

import java.util.function.Consumer;

/**
 * Menjalankan beberapa pemuatan bersamaan dan memanggil satu Runnable setelah semuanya selesai.
 * Callback-nya tiba di thread utama.
 */
public final class Batch {
    private final Runnable onDone;
    private int remaining;
    private boolean failed;

    public Batch(int count, Runnable onDone) {
        this.remaining = count;
        this.onDone = onDone;
    }

    /** Callback untuk satu pemuatan: hasilnya diserahkan ke sink, kegagalan hanya dicatat. */
    public <T> Callback<T> then(Consumer<T> sink) {
        return (value, error) -> {
            if (error != null) {
                failed = true;
            } else {
                sink.accept(value);
            }
            if (--remaining == 0) {
                onDone.run();
            }
        };
    }

    public boolean isFailed() {
        return failed;
    }
}
