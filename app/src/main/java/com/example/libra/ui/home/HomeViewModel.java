package com.example.libra.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.Batch;
import com.example.libra.data.DummyData;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.ReadingSession;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.logic.Progress;
import com.example.libra.logic.ReadingStats;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** State Home. Tiap section dirender mandiri dari satu HomeUi (SDD §11). */
public class HomeViewModel extends ViewModel {
    /** Jumlah project yang ditampilkan di Home; sisanya ada di tab Research. */
    private static final int MAX_PROJECTS = 3;

    public enum State { LOADING, CONTENT, ERROR }

    /** Baru dibuat lewat of()/constructor lengkap; field null artinya "tidak ada". */
    public static final class HomeUi {
        public final State state;
        public final String userName;
        /** Buku READING yang terakhir diperbarui; null bila tidak ada. */
        public final ShelfEntry readingEntry;
        public final int percent;
        public final int pagesLeft;
        /** Perkiraan waktu sisa ("4h 15m"); kosong bila laju baca belum diketahui. */
        public final String timeLeft;
        public final List<Project> projects;
        public final List<Book> forYou;
        public final boolean forYouHidden;
        public final int finished;
        public final int streak;
        public final int minutesThisMonth;

        private HomeUi(State state) {
            this(state, "", null, 0, 0, "", Collections.emptyList(), Collections.emptyList(), false, 0, 0, 0);
        }

        private HomeUi(State state, String userName, ShelfEntry readingEntry, int percent, int pagesLeft,
                       String timeLeft, List<Project> projects, List<Book> forYou, boolean forYouHidden,
                       int finished, int streak, int minutesThisMonth) {
            this.state = state;
            this.userName = userName;
            this.readingEntry = readingEntry;
            this.percent = percent;
            this.pagesLeft = pagesLeft;
            this.timeLeft = timeLeft;
            this.projects = projects;
            this.forYou = forYou;
            this.forYouHidden = forYouHidden;
            this.finished = finished;
            this.streak = streak;
            this.minutesThisMonth = minutesThisMonth;
        }

        static HomeUi of(State state) {
            return new HomeUi(state);
        }
    }

    private final MutableLiveData<HomeUi> ui = new MutableLiveData<>(HomeUi.of(State.LOADING));
    private Batch pending;
    private List<ShelfEntry> shelf = Collections.emptyList();
    private List<ReadingSession> sessions = Collections.emptyList();
    private List<Project> projects = Collections.emptyList();
    private List<Book> books = Collections.emptyList();
    private String userName = "";
    private int forYouOffset;
    private boolean forYouHidden;

    public LiveData<HomeUi> getUi() {
        return ui;
    }

    /** Memuat semua data bersamaan. Skeleton hanya tampil bila belum ada data yang bisa ditampilkan. */
    public void load() {
        if (pending != null) {
            return;
        }
        if (ui.getValue().state != State.CONTENT) {
            ui.setValue(HomeUi.of(State.LOADING));
        }
        pending = new Batch(5, () -> {
            Batch batch = pending;
            pending = null;
            ui.setValue(batch.isFailed() ? HomeUi.of(State.ERROR) : build());
        });
        DummyData.shelf(pending.then(value -> shelf = value));
        DummyData.sessions(pending.then(value -> sessions = value));
        DummyData.projects(pending.then(value -> projects = value));
        DummyData.books(pending.then(value -> books = value));
        DummyData.user(pending.then(value -> userName = value.name));
    }

    /** Rekomendasi berikutnya. */
    public void refreshForYou() {
        forYouOffset++;
        republish();
    }

    public void hideForYou() {
        forYouHidden = true;
        republish();
    }

    public void showForYou() {
        forYouHidden = false;
        republish();
    }

    private void republish() {
        if (ui.getValue().state == State.CONTENT) {
            ui.setValue(build());
        }
    }

    private HomeUi build() {
        ShelfEntry reading = null;
        int finished = 0;
        for (ShelfEntry e : shelf) {
            if (e.status == ReadingStatus.FINISHED) {
                finished++;
            }
            if (e.status == ReadingStatus.READING && (reading == null || e.updatedAt > reading.updatedAt)) {
                reading = e;
            }
        }
        List<Project> active = new ArrayList<>();
        for (Project p : projects) {
            if (!Project.DONE.equals(p.status)) {
                active.add(p);
            }
        }
        Collections.sort(active, (a, b) -> Long.compare(b.updatedAt, a.updatedAt));
        if (active.size() > MAX_PROJECTS) {
            active = active.subList(0, MAX_PROJECTS);
        }

        List<String> dates = new ArrayList<>();
        for (ReadingSession s : sessions) {
            dates.add(s.date);
        }
        List<Book> forYou = new ArrayList<>(books);
        Collections.rotate(forYou, forYouOffset);
        LocalDate today = LocalDate.now();

        int pagesLeft = reading == null ? 0 : Progress.remaining(reading.currentPage, reading.totalPages);
        return new HomeUi(State.CONTENT, userName, reading,
                reading == null ? 0 : Progress.percent(reading.currentPage, reading.totalPages),
                pagesLeft,
                ReadingStats.timeLeftText(pagesLeft, ReadingStats.pagesPerMinute(sessions)),
                active, forYou, forYouHidden, finished,
                ReadingStats.streak(dates, today),
                ReadingStats.minutesSince(sessions, today.withDayOfMonth(1)));
    }
}
