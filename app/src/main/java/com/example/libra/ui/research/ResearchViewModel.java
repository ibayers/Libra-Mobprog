package com.example.libra.ui.research;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.Batch;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.ActivityEvent;
import com.example.libra.data.model.Project;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** State Research: daftar project dan aktivitas terbaru. */
public class ResearchViewModel extends ViewModel {
    /** Jumlah baris aktivitas yang ditampilkan di kartu Recent Activity. */
    private static final int MAX_RECENT = 3;

    public enum State { LOADING, CONTENT, ERROR }

    public static final class ResearchUi {
        public final State state;
        public final List<Project> projects;
        /** Beberapa aktivitas terbaru di kartu; seluruhnya ada di lembar aktivitas. */
        public final List<ActivityEvent> recentActivity;
        public final int refTotal;
        public final int noteTotal;

        ResearchUi(State state) {
            this(state, Collections.emptyList(), Collections.emptyList(), 0, 0);
        }

        ResearchUi(State state, List<Project> projects, List<ActivityEvent> recentActivity,
                   int refTotal, int noteTotal) {
            this.state = state;
            this.projects = projects;
            this.recentActivity = recentActivity;
            this.refTotal = refTotal;
            this.noteTotal = noteTotal;
        }
    }

    private final MutableLiveData<ResearchUi> ui = new MutableLiveData<>(new ResearchUi(State.LOADING));
    private Batch pending;
    private List<Project> projects = Collections.emptyList();
    private List<ActivityEvent> activity = Collections.emptyList();

    public LiveData<ResearchUi> getUi() {
        return ui;
    }

    /** Data bisa berubah dari layar lain, jadi dimuat ulang setiap kali tab tampil. */
    public void load() {
        if (pending != null) {
            return;
        }
        if (ui.getValue().state != State.CONTENT) {
            ui.setValue(new ResearchUi(State.LOADING));
        }
        pending = new Batch(2, () -> {
            Batch batch = pending;
            pending = null;
            ui.setValue(batch.isFailed() ? new ResearchUi(State.ERROR) : build());
        });
        DummyData.projects(pending.then(value -> projects = value));
        DummyData.activity(pending.then(value -> activity = value));
    }

    private ResearchUi build() {
        int refs = 0;
        int notes = 0;
        for (Project p : projects) {
            refs += p.refCount;
            notes += p.noteCount;
        }
        List<ActivityEvent> recent = new ArrayList<>(activity);
        if (recent.size() > MAX_RECENT) {
            recent = recent.subList(0, MAX_RECENT);
        }
        return new ResearchUi(State.CONTENT, projects, recent, refs, notes);
    }
}
