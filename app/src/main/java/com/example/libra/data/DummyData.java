package com.example.libra.data;

import android.os.Handler;
import android.os.Looper;

import com.example.libra.data.model.ActivityEvent;
import com.example.libra.data.model.Book;
import com.example.libra.data.model.Note;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.ReadingSession;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.Reference;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.data.model.UserProfile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Data contoh untuk fase UI. Meniru bentuk asinkron repository supaya ViewModel tidak berubah
 * saat data nyata masuk. Semua list di bawah adalah penyimpanan di memori dan boleh diubah langsung.
 * Dihapus di plan 3.
 */
public final class DummyData {
    /** true → panggilan muat berikutnya gagal (untuk memeriksa state error). */
    public static boolean failNext;

    public static final List<ShelfEntry> SHELF = new ArrayList<>();
    public static final List<Project> PROJECTS = new ArrayList<>();
    public static final List<Reference> REFERENCES = new ArrayList<>();
    public static final List<Note> NOTES = new ArrayList<>();
    public static final List<ActivityEvent> ACTIVITY = new ArrayList<>();
    public static final List<ReadingSession> SESSIONS = new ArrayList<>();
    public static final UserProfile USER = new UserProfile();

    private static final long DELAY_MS = 300;
    private static final long MINUTE = TimeUnit.MINUTES.toMillis(1);
    private static final long HOUR = TimeUnit.HOURS.toMillis(1);
    private static final long DAY = TimeUnit.DAYS.toMillis(1);
    private static final long NOW = System.currentTimeMillis();
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private static final String SOURCE = "openlibrary";
    private static final List<Book> BOOKS = Arrays.asList(
            book("Clean Code", Arrays.asList("Robert C. Martin"), 2008, "Prentice Hall",
                    "9780132350884", 464, "Software", "Programming"),
            book("Atomic Habits", Arrays.asList("James Clear"), 2018, "Avery",
                    "9780735211292", 320, "Habits", "Self-Help"),
            book("Thinking, Fast and Slow", Arrays.asList("Daniel Kahneman"), 2012, "Farrar, Straus and Giroux",
                    "9780374533557", 499, "Psychology"),
            book("The Pragmatic Programmer", Arrays.asList("Andrew Hunt", "David Thomas"), 1999, "Addison-Wesley",
                    "9780135957059", 352, "Technology", "Programming"),
            book("Deep Work", Arrays.asList("Cal Newport"), 2016, "Grand Central Publishing",
                    "9781455586691", 296, "Focus", "Productivity"));

    static {
        // Urutan daftar rak: Clean Code adalah buku READING yang terakhir diperbarui (hero Home).
        shelf(0, ReadingStatus.READING, 120, NOW - 40 * DAY, NOW - 3 * HOUR);
        shelf(1, ReadingStatus.READING, 120, NOW - 75 * DAY, NOW - 26 * HOUR);
        shelf(2, ReadingStatus.READING, 48, NOW - 60 * DAY, NOW - 4 * DAY);
        shelf(3, ReadingStatus.WANT_TO_READ, 0, NOW - 72 * DAY, NOW - 72 * DAY);
        shelf(4, ReadingStatus.FINISHED, 296, NOW - 95 * DAY, NOW - 25 * DAY);

        project("p-ai", "Artificial Intelligence Research", "Computer Science",
                "Survey of transformer architectures, alignment methods and evaluation benchmarks for the "
                        + "thesis chapter on retrieval-augmented reasoning.", NOW - DAY);
        project("p-db", "Database Systems Architecture", "Software Engineering",
                "Indexing strategies, query planning and consistency models for distributed relational databases.",
                NOW - 3 * DAY);
        project("p-hci", "Human-Computer Interaction", "Final Project",
                "Interaction patterns for mobile reading tools: navigation, progress feedback and note-taking "
                        + "flows.", NOW - 51 * DAY);

        paper("Attention Is All You Need", 2017, "NeurIPS", "10.48550/arXiv.1706.03762", 94212, "p-ai",
                "The dominant sequence transduction models are based on complex recurrent or convolutional "
                        + "neural networks that include an encoder and a decoder.",
                "Vaswani, A.", "Shazeer, N.", "Parmar, N.", "Uszkoreit, J.", "Jones, L.", "Gomez, A. N.",
                "Kaiser, L.", "Polosukhin, I.").read = true;
        paper("Language Models are Few-Shot Learners", 2020, "NeurIPS", "10.1038/s41586-020-2649-2", 24811, "p-ai",
                "We demonstrate that language models can perform a wide range of tasks without any gradient updates.",
                "Brown, T.", "Mann, B.", "Ryder, N.", "Subbiah, M.", "Kaplan, J.", "Agarwal, S.");
        paper("Deep Residual Learning for Image Recognition", 2016, "CVPR", "10.1109/CVPR.2016.90", 182437, "p-ai",
                "Deeper neural networks are more difficult to train. We present a residual learning framework "
                        + "to ease the training of networks that are substantially deeper.",
                "He, K.", "Zhang, X.", "Ren, S.", "Sun, J.").read = true;
        paper("A Survey of Large Language Models", 2023, "arXiv", "10.48550/arXiv.2303.18223", 5124, "p-ai",
                "This paper presents a comprehensive review of large language models, covering their "
                        + "architecture, training and capabilities.",
                "Zhao, W. X.", "Zhou, K.", "Li, J.", "Tang, T.", "Wen, J.");

        paper("C-Store: A Column-oriented DBMS", 2005, "VLDB", "10.0000/demo-cstore", 2216, "p-db",
                "C-Store is a distributed DBMS that is optimized for read-mostly decision support workloads.",
                "Stonebraker, M.", "Abadi, D. J.", "Batkin, A.", "Chen, X.", "Ferreira, M.").read = true;
        paper("MapReduce: Simplified Data Processing on Large Clusters", 2004, "OSDI", "10.0000/demo-mapreduce",
                19870, "p-db",
                "MapReduce is a programming model and an associated implementation for processing large data sets.",
                "Dean, J.", "Ghemawat, S.").read = true;
        paper("The Google File System", 2003, "SOSP", "10.0000/demo-gfs", 15420, "p-db",
                "We describe the Google File System, a scalable distributed file system for large distributed "
                        + "data-intensive applications.",
                "Ghemawat, S.", "Gobioff, H.", "Leung, S.-T.");
        paper("Spanner: Google's Globally-Distributed Database", 2012, "OSDI", "10.0000/demo-spanner", 8120, "p-db",
                "Spanner is a globally distributed database that shards data across hundreds of datacenters.",
                "Corbett, J. C.", "Bender, M.", "Epstein, S.", "Fikes, A.", "Ghosh, R.");
        paper("ARC: A Self-Tuning, Low Overhead Replacement for LRU", 2003, "FAST", "10.0000/demo-arc", 1425, "p-db",
                "We present a replacement policy that is self-tuning and has a low overhead.",
                "Megiddo, N.", "Modha, D. S.");
        paper("The Five-Minute Rule Ten Years Later", 1997, "ACM TODS", "10.0000/demo-five-minute", 1180, "p-db",
                "The five-minute rule states that a page should be kept in memory if its reuse interval is "
                        + "five minutes or less.",
                "Gray, J.", "Graefe, G.").read = true;

        paper("Design Principles for Human-Computer Interfaces", 1983, "CHI", "10.0000/demo-hci-principles", 3120,
                "p-hci", "A set of design principles for creating interfaces that are easy to learn and use.",
                "Norman, D. A.").read = true;
        paper("Direct Manipulation: A Step Beyond Programming Languages", 1983, "IEEE Computer",
                "10.0000/demo-direct-manipulation", 4460, "p-hci",
                "Direct manipulation allows users to act on objects of interest directly and see results immediately.",
                "Shneiderman, B.").read = true;
        paper("The Eyes Have It: A Task by Data Type Taxonomy for Information Visualizations", 1996,
                "IEEE Visualization", "10.0000/demo-eyes", 2680, "p-hci",
                "A task by data type taxonomy with seven data types and seven tasks.",
                "Shneiderman, B.");
        paper("Tangible Bits: Towards Seamless Interfaces between People, Bits and Atoms", 1997, "CHI",
                "10.0000/demo-tangible", 7210, "p-hci",
                "Tangible user interfaces couple digital information with physical objects and architectural surfaces.",
                "Ishii, H.", "Ullmer, B.").read = true;
        bookReference(3, "p-hci").read = true;   // The Pragmatic Programmer
        bookReference(1, "p-hci");                // Atomic Habits
        bookReference(0, "p-hci");                // Clean Code
        bookReference(2, "p-hci");                // Thinking, Fast and Slow
        bookReference(4, "p-hci");                // Deep Work

        note("p-ai", "Attention mechanisms",
                "<p>Self-attention relates tokens at different positions in a sequence and can be computed in "
                        + "parallel, which is what makes the transformer practical to train.</p>"
                        + "<ul><li>Multi-head attention projects queries, keys and values several times</li>"
                        + "<li>Positional encodings supply order information</li></ul>",
                NOW - 2 * HOUR, null, null, null);
        note("p-ai", "Evaluation gaps",
                "<p>Benchmarks rarely cover retrieval-augmented settings with stale sources.</p>", NOW - 51 * DAY,
                null, null, null);
        note("p-ai", "Functions should do one thing",
                "<p>A function should do one thing, do it well, and do it only. Splitting out extractParams made "
                        + "the compile step readable in one pass &mdash; the test now reads like the table of "
                        + "contents.</p>"
                        + "<ul><li>Check for side effects before returning a value</li>"
                        + "<li>Prefer exceptions over returning error codes</li>"
                        + "<li>Flag arguments mean the function does more than one thing</li></ul>"
                        + "<blockquote>&ldquo;Functions should hardly ever be 20 lines long.&rdquo; &mdash; Ch. 3, p. 104</blockquote>",
                NOW - 9 * HOUR, Note.SOURCE_BOOK, BOOKS.get(0).key(), "120");
        note("p-db", "Indexing trade-offs",
                "<p>B-tree indexes favor point lookups; column stores favor scans over few columns.</p>", NOW - 2 * DAY,
                null, null, null);
        note("p-db", "Query planning notes",
                "<p>Cost-based planning depends on statistics that go stale after bulk loads.</p>", NOW - 6 * DAY,
                null, null, null);
        note("p-db", "Consistency models",
                "<ul><li>Linearizability: one order, latest value</li><li>Session causality: per-client order</li>"
                        + "</ul>", NOW - 9 * DAY, null, null, null);
        note("p-db", "Isolation levels",
                "<p>Snapshot isolation prevents dirty reads and non-repeatable reads but allows write skew.</p>",
                NOW - 12 * DAY, null, null, null);
        note("p-db", "Replication lag",
                "<p>Read-your-writes breaks when a read replica lags behind the leader.</p>", NOW - 15 * DAY,
                null, null, null);
        note("p-hci", "Interview findings",
                "<p>Five of six participants missed the progress indicator on the first attempt.</p>", NOW - 30 * DAY,
                null, null, null);
        note("p-hci", "Navigation patterns",
                "<p>Bottom navigation worked best with five items or fewer.</p>", NOW - 34 * DAY, null, null, null);
        note("p-hci", "Progress feedback",
                "<p>A visible streak encouraged participants to open the app on consecutive days.</p>", NOW - 37 * DAY,
                null, null, null);
        note("p-hci", "Note-taking flows",
                "<p>Linking a note to a page number made notes easier to find later.</p>", NOW - 40 * DAY,
                null, null, null);
        note("p-hci", "Reading streaks",
                "<p>Streaks felt discouraging once broken; offer a freeze mechanic.</p>", NOW - 43 * DAY,
                null, null, null);
        note("p-hci", "Onboarding observations",
                "<p>Participants skipped onboarding text but stopped at topic selection.</p>", NOW - 46 * DAY,
                null, null, null);
        note("p-hci", "Prototype feedback",
                "<p>The dark theme read as calmer; contrast of captions was criticized.</p>", NOW - 49 * DAY,
                null, null, null);
        note("p-hci", "Open questions",
                "<p>How should reminders behave across multiple devices?</p>", NOW - 51 * DAY, null, null, null);

        // (hari lalu, menit, halaman): 13 sesi, 715 menit, rata-rata 1,35 halaman per menit.
        int[][] sessions = {{0, 45, 61}, {1, 60, 81}, {2, 30, 40}, {3, 60, 81}, {4, 45, 61}, {9, 60, 81},
                {12, 45, 61}, {15, 60, 81}, {18, 30, 40}, {21, 60, 81}, {24, 60, 81}, {27, 60, 81}, {29, 100, 135}};
        for (int i = 0; i < sessions.length; i++) {
            session(SHELF.get(i % 3).id, sessions[i][0], sessions[i][1], sessions[i][2]);
        }

        event(ActivityEvent.NOTE_ADDED, "Note added to AI Research", "Attention mechanisms", "p-ai", NOW - 2 * HOUR);
        event(ActivityEvent.REFERENCE_SAVED, "Reference saved to Databases", "Megiddo et al. · FAST 2003", "p-db",
                NOW - DAY);
        event(ActivityEvent.PROJECT_UPDATED, "HCI project updated", "3 references linked", "p-hci", NOW - 51 * DAY);

        USER.name = "Alex Morgan";
        USER.email = "alex.morgan@libra.app";
        USER.interests.addAll(Arrays.asList("Technology", "Science", "Psychology"));

        updateCounts();
    }

    private DummyData() {}

    // ---------------------------------------------------------------- pemuatan asinkron (meniru repository)

    public static void books(Callback<List<Book>> callback) {
        reply(BOOKS, callback);
    }

    public static void shelf(Callback<List<ShelfEntry>> callback) {
        reply(SHELF, callback);
    }

    public static void projects(Callback<List<Project>> callback) {
        reply(PROJECTS, callback);
    }

    public static void references(Callback<List<Reference>> callback) {
        reply(REFERENCES, callback);
    }

    public static void notes(Callback<List<Note>> callback) {
        reply(NOTES, callback);
    }

    public static void activity(Callback<List<ActivityEvent>> callback) {
        reply(ACTIVITY, callback);
    }

    public static void sessions(Callback<List<ReadingSession>> callback) {
        reply(SESSIONS, callback);
    }

    public static void user(Callback<UserProfile> callback) {
        boolean fail = failNext;
        failNext = false;
        HANDLER.postDelayed(() -> callback.onResult(fail ? null : USER, fail ? failure() : null), DELAY_MS);
    }

    // ---------------------------------------------------------------- perubahan data

    /** Entri rak berdasarkan kunci buku, atau null bila belum ada. */
    public static ShelfEntry findEntry(String bookKey) {
        for (ShelfEntry e : SHELF) if (e.id.equals(bookKey)) return e;
        return null;
    }

    /** Menambah buku ke rak atau mengubah statusnya. */
    public static ShelfEntry setStatus(Book book, ReadingStatus status) {
        ShelfEntry entry = findEntry(book.key());
        if (entry == null) {
            entry = ShelfEntry.of(book);
            SHELF.add(0, entry);
        }
        entry.status = status;
        entry.updatedAt = System.currentTimeMillis();
        entry.finishedAt = status == ReadingStatus.FINISHED ? entry.updatedAt : 0;
        if (status == ReadingStatus.FINISHED) {
            logFinished(entry);
        }
        return entry;
    }

    /** Menghapus buku dari rak; true bila memang ada. */
    public static boolean remove(String bookKey) {
        ShelfEntry entry = findEntry(bookKey);
        return entry != null && SHELF.remove(entry);
    }

    /** Menyimpan note: menambah bila baru, memperbarui bila sudah ada. */
    public static Note saveNote(Note note) {
        if (note.id == null || note.id.isEmpty()) {
            note.id = "n-" + (NOTES.size() + 1);
            note.createdAt = System.currentTimeMillis();
            NOTES.add(note);
            event(ActivityEvent.NOTE_ADDED, "Note added to " + projectTitle(note.projectId), note.title,
                    note.projectId, note.createdAt);
        }
        note.updatedAt = System.currentTimeMillis();
        updateCounts();
        return note;
    }

    public static void deleteNote(Note note) {
        NOTES.remove(note);
        updateCounts();
    }

    /** Menyimpan project: menambah bila baru, memperbarui bila sudah ada. */
    public static Project saveProject(Project project) {
        if (project.id == null || project.id.isEmpty()) {
            project.id = "p-" + (PROJECTS.size() + 1);
            project.createdAt = System.currentTimeMillis();
            PROJECTS.add(project);
            event(ActivityEvent.PROJECT_CREATED, "Project created", project.title, project.id, project.createdAt);
        }
        project.updatedAt = System.currentTimeMillis();
        return project;
    }

    public static void deleteProject(Project project) {
        PROJECTS.remove(project);
        for (Reference r : REFERENCES) r.projectIds.remove(project.id);
        for (Note n : new ArrayList<>(NOTES)) if (project.id.equals(n.projectId)) NOTES.remove(n);
        updateCounts();
    }

    /** Reference dipakai ulang bila sumber yang sama sudah tersimpan. */
    public static Reference findOrAdd(Reference reference) {
        String key = reference.key();
        for (Reference existing : REFERENCES) {
            if (existing.key().equals(key)) return existing;
        }
        reference.id = key;
        reference.addedAt = System.currentTimeMillis();
        REFERENCES.add(reference);
        return reference;
    }

    /** Menghubungkan reference ke daftar project dan mencatat aktivitas untuk kaitan baru. */
    public static void link(Reference reference, List<String> projectIds) {
        for (String pid : projectIds) {
            if (!reference.projectIds.contains(pid)) {
                reference.projectIds.add(pid);
                event(ActivityEvent.REFERENCE_SAVED, "Reference saved to " + projectTitle(pid),
                        reference.title, pid, System.currentTimeMillis());
            }
        }
        updateCounts();
    }

    public static void logFinished(ShelfEntry entry) {
        event(ActivityEvent.BOOK_FINISHED, "Book finished", entry.book.title, null, System.currentTimeMillis());
    }

    /** Menghitung ulang refCount dan noteCount tiap project dari isi list. */
    public static void updateCounts() {
        for (Project p : PROJECTS) {
            p.refCount = 0;
            p.noteCount = 0;
        }
        for (Reference r : REFERENCES) {
            for (Project p : PROJECTS) if (r.projectIds.contains(p.id)) p.refCount++;
        }
        for (Note n : NOTES) {
            for (Project p : PROJECTS) if (p.id.equals(n.projectId)) p.noteCount++;
        }
    }

    public static String projectTitle(String projectId) {
        for (Project p : PROJECTS) if (p.id.equals(projectId)) return p.title;
        return "project";
    }

    // ---------------------------------------------------------------- pembuat data

    private static void shelf(int bookIndex, ReadingStatus status, int current, long addedAt, long updatedAt) {
        ShelfEntry e = ShelfEntry.of(BOOKS.get(bookIndex));
        e.status = status;
        e.currentPage = current;
        e.addedAt = addedAt;
        e.updatedAt = updatedAt;
        e.finishedAt = status == ReadingStatus.FINISHED ? updatedAt : 0;
        SHELF.add(e);
    }

    private static void project(String id, String title, String subject, String description, long updatedAt) {
        Project p = new Project();
        p.id = id;
        p.title = title;
        p.subject = subject;
        p.description = description;
        p.createdAt = updatedAt - 20 * DAY;
        p.updatedAt = updatedAt;
        PROJECTS.add(p);
    }

    private static Reference paper(String title, int year, String venue, String doi, long citedBy, String projectId,
                                   String abstractText, String... authors) {
        Reference r = new Reference();
        r.source = "openalex";
        r.sourceId = "W" + (REFERENCES.size() + 100) + (int) (Math.abs(title.hashCode()) % 900);
        r.title = title;
        r.authors = new ArrayList<>(Arrays.asList(authors));
        r.year = year;
        r.publisher = venue;
        r.doi = doi;
        r.url = "https://doi.org/" + doi;
        r.openAccess = true;
        r.abstractText = abstractText;
        r.citedBy = citedBy;
        r.projectIds.add(projectId);
        r.addedAt = NOW - (REFERENCES.size() * 2 + 1) * DAY;
        r.id = r.key();
        REFERENCES.add(r);
        return r;
    }

    private static Reference bookReference(int bookIndex, String projectId) {
        Reference r = Reference.fromBook(BOOKS.get(bookIndex));
        r.projectIds.add(projectId);
        r.addedAt = NOW - (REFERENCES.size() * 2 + 1) * DAY;
        r.id = r.key();
        REFERENCES.add(r);
        return r;
    }

    private static void note(String projectId, String title, String bodyHtml, long updatedAt, String sourceKind,
                             String sourceId, String sourcePage) {
        Note n = new Note();
        n.id = "n-" + (NOTES.size() + 1);
        n.projectId = projectId;
        n.title = title;
        n.bodyHtml = bodyHtml;
        n.sourceKind = sourceKind;
        n.sourceId = sourceId;
        n.sourcePage = sourcePage;
        n.createdAt = updatedAt;
        n.updatedAt = updatedAt;
        NOTES.add(n);
    }

    private static void session(String bookKey, int daysAgo, int minutes, int pages) {
        ReadingSession s = new ReadingSession();
        s.id = "s-" + (SESSIONS.size() + 1);
        s.bookKey = bookKey;
        s.date = LocalDate.now().minusDays(daysAgo).toString();
        s.minutes = minutes;
        s.pagesRead = pages;
        s.createdAt = NOW - daysAgo * DAY;
        SESSIONS.add(s);
    }

    private static void event(String type, String message, String detail, String projectId, long when) {
        ActivityEvent e = new ActivityEvent();
        e.id = "a-" + (ACTIVITY.size() + 1);
        e.type = type;
        e.message = message;
        e.detail = detail;
        e.projectId = projectId;
        e.createdAt = when;
        ACTIVITY.add(e);
    }

    private static Book book(String title, List<String> authors, int year, String publisher, String isbn13,
                             int pages, String... categories) {
        Book b = new Book();
        b.source = SOURCE;
        b.sourceId = String.format("/works/OL%010dW", Math.abs(title.hashCode()) % 1000000000);
        b.title = title;
        b.authors = new ArrayList<>(authors);
        b.year = year;
        b.publisher = publisher;
        b.isbn13 = isbn13;
        b.pageCount = pages;
        b.categories = new ArrayList<>(Arrays.asList(categories));
        return b;
    }

    private static <T> void reply(final List<T> items, final Callback<List<T>> callback) {
        final boolean fail = failNext;
        failNext = false;
        HANDLER.postDelayed(() -> callback.onResult(fail ? null : new ArrayList<>(items), fail ? failure() : null),
                DELAY_MS);
    }

    private static IOException failure() {
        return new IOException("DummyData: diminta gagal (failNext)");
    }
}
