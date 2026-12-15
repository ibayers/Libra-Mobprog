package com.example.libra.ui.mybooks;

import androidx.lifecycle.ViewModel;

import com.example.libra.data.model.ShelfEntry;

/** State Reading Progress: entri rak yang sedang dibuka dan hasil validasi simpan. */
public class ReadingProgressViewModel extends ViewModel {
    public enum SaveResult { OK, INVALID_TOTAL, CURRENT_ABOVE_TOTAL }

    private ShelfEntry entry;

    public void load(ShelfEntry value) {
        entry = value;
    }

    public ShelfEntry entry() {
        return entry;
    }

    /** Total harus >= 1 dan halaman sekarang tidak boleh melebihi total (SDD §11). */
    public SaveResult validate(int current, int total) {
        if (total < 1) {
            return SaveResult.INVALID_TOTAL;
        }
        return current > total ? SaveResult.CURRENT_ABOVE_TOTAL : SaveResult.OK;
    }
}
