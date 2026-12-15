package com.example.libra.ui.research;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.Batch;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Note;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.Reference;
import com.example.libra.logic.Progress;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** State Project Detail: project, referensi, dan note miliknya. */
public class ProjectDetailViewModel extends ViewModel {
    public enum State { LOADING, CONTENT, ERROR, MISSING }

    public static final class ProjectUi {
        public final State state;
        public final Project project;
        public final List<Reference> references;
        public final List<Note> notes;
        /** 0 = tab References, 1 = tab Notes. */
        public final int tab;
        /** Persen reference yang sudah dibaca. */
        public final int percent;
        public final int readCount;
        /** Note yang diperbarui tujuh hari terakhir. */
        public final int notesThisWeek;

        ProjectUi(State state) {
            this(state, null, Collections.emptyList(), Collections.emptyList(), 0, 0, 0, 0);
        }

        ProjectUi(State state, Project project, List<Reference> references, List<Note> notes, int tab,
                  int percent, int readCount, int notesThisWeek) {
            this.state = state;
            this.project = project;
            this.references = references;
            this.notes = notes;
            this.tab = tab;
            this.percent = percent;
            this.readCount = readCount;
            this.notesThisWeek = notesThisWeek;
        }
    }

    /** Jendela "this week" untuk hitungan note (7 hari terakhir). */
    private static final long WEEK_MS = 7 * 24 * 60 * 60 * 1000L;

    private final MutableLiveData<ProjectUi> ui = new MutableLiveData<>(new ProjectUi(State.LOADING));
    private Batch pending;
    private String projectId;
    private int tab;
    private Clock clock = Clock.systemUTC();

    /** Dipakai test untuk waktu deterministik. */
    void setClock(Clock value) {
        clock = value;
    }

    public LiveData<ProjectUi> getUi() {
        return ui;
    }

    public void load(String id) {
        projectId = id;
        reload();
    }

    /** Data bisa berubah dari layar lain (form project, note, reference). */
    public void reload() {
        if (pending != null || projectId == null) {
            return;
        }
        if (ui.getValue().state != State.CONTENT) {
            ui.setValue(new ProjectUi(State.LOADING));
        }
        pending = new Batch(3, () -> {
            Batch batch = pending;
            pending = null;
            ui.setValue(batch.isFailed() ? new ProjectUi(State.ERROR) : build());
        });
        DummyData.projects(pending.then(value -> {
            for (Project p : value) {
                if (p.id.equals(projectId)) {
                    project = p;
                }
            }
        }));
        DummyData.references(pending.then(value -> {
            references = new ArrayList<>();
            for (Reference r : value) {
                if (r.projectIds.contains(projectId)) {
                    references.add(r);
                }
            }
        }));
        DummyData.notes(pending.then(value -> {
            notes = new ArrayList<>();
            for (Note n : value) {
                if (projectId.equals(n.projectId)) {
                    notes.add(n);
                }
            }
        }));
    }

    private Project project;
    private List<Reference> references = Collections.emptyList();
    private List<Note> notes = Collections.emptyList();

    public void setTab(int value) {
        tab = value;
        republish();
    }

    public void save(Project edited) {
        DummyData.saveProject(edited);
        reload();
    }

    /** Mark done / Reopen. */
    public void toggleDone() {
        if (project == null) {
            return;
        }
        project.status = Project.ACTIVE.equals(project.status) ? Project.DONE : Project.ACTIVE;
        DummyData.saveProject(project);
        reload();
    }

    public void delete() {
        if (project != null) {
            DummyData.deleteProject(project);
        }
    }

    public void deleteNote(Note note) {
        DummyData.deleteNote(note);
        reload();
    }

    private void republish() {
        if (ui.getValue().state == State.CONTENT) {
            ui.setValue(build());
        }
    }

    private ProjectUi build() {
        if (project == null) {
            return new ProjectUi(State.MISSING);
        }
        int read = 0;
        for (Reference r : references) {
            if (r.read) {
                read++;
            }
        }
        long weekAgo = clock.millis() - WEEK_MS;
        int recentNotes = 0;
        for (Note n : notes) {
            if (n.updatedAt >= weekAgo) {
                recentNotes++;
            }
        }
        return new ProjectUi(State.CONTENT, project, references, notes, tab,
                Progress.percent(read, references.size()), read, recentNotes);
    }
}
