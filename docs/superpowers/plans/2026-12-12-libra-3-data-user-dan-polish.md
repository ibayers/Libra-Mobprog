# Libra — Plan 3: Data User, Pengaturan, dan Polish

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Libra berfungsi penuh dengan data user sendiri di Firebase (Auth + Firestore) — rak baca, progres, project, reference, catatan, statistik, pengaturan, pengingat baca — lalu lulus gerbang mutu: lint, aksesibilitas, E2E, coverage, review.
**Architecture:** `data/repo` (`AuthRepository`, `BookshelfRepository`, `ResearchRepository`) adalah satu-satunya tempat yang menyentuh Firebase. Skema dan aturan ada di SDD §9. `DummyData` dihapus di Task 8.
**Tech Stack:** Firebase BoM 35.3.0 (Auth 25.0.0, Firestore), WorkManager 2.12.0, Espresso 3.7.0, coverage JaCoCo bawaan AGP.
**Desain:** Dark · Mindful OLED (SDD §8). **Prasyarat:** Plan 1a, 1b, dan 2 selesai. **Akun Google** untuk membuat project Firebase.

---

## Daftar task

| Task | Isi |
| --- | --- |
| 1 | Setup Firebase |
| 2 | Auth nyata |
| 3 | `ResearchRepository` |
| 4 | `BookshelfRepository` |
| 5 | Rak baca dan progres nyata |
| 6 | Research nyata |
| 7 | `Citation` (TDD), salin sitasi, ekspor daftar pustaka |
| 8 | Home nyata; hapus `DummyData` |
| 9 | Profile nyata |
| 10 | Pengingat baca harian |
| 11 | Status offline |
| 12 | Pull to refresh dan aksi cepat |
| 13 | Aksesibilitas dan lint |
| 14 | E2E dan coverage |
| 15 | Review akhir |

## Cara kerja plan ini

Aturan kerja dan perintah verifikasi sama dengan plan 1a (acuan desain: `docs/design/frames-dark/` dan token SDD §8). Tambahan:

- **Firebase belum ter-set-up = build gagal.** Task 1 harus selesai sebelum task lain.
- **Waktu di POJO bertipe `long`** (epoch millis, 0 = tidak ada). Konversi `Timestamp` hanya terjadi di repository — sekarang ini pun tidak diperlukan karena semua waktu ditulis sebagai `long`.
- **Query Firestore memakai satu klausa.** Sort dan filter tambahan selalu di client (SDD §9.2).
- **Setiap method repository memeriksa login lebih dulu.** `uid() == null` → callback menerima `IllegalStateException`, tanpa menyentuh Firestore (`document(null)` akan melempar exception).

**Estimasi kasar:** Task 1–2 2–3 jam · Task 3–6 8–10 jam · Task 7–8 5–6 jam · Task 9–12 6–8 jam · Task 13–15 5–7 jam. Task 12, 14, dan 15 adalah garis potong terakhir bila waktu habis.

## Task 1: Setup Firebase

**Files:**
- Create (manual, tidak di-commit): `app/google-services.json`
- Create: `firestore.rules`
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`

- [ ] **Step 1: Firebase console** — buat project → *Add app* → Android dengan package `com.example.libra` → unduh `google-services.json` ke `app/`. Build → Authentication → Sign-in method → aktifkan **Email/Password**. Build → Firestore Database → Create database (Production mode, region terdekat).
- [ ] **Step 2: Aturan** — Firestore → Rules: tempel isi SDD §9.2 → Publish. Simpan isi yang sama sebagai `firestore.rules` di root project.
- [ ] **Step 3: Gradle** — `libs.versions.toml`:

```toml
[versions]
firebaseBom = "35.3.0"
googleServices = "4.6.0"
work = "2.12.0"

[libraries]
firebase-bom = { group = "com.google.firebase", name = "firebase-bom", version.ref = "firebaseBom" }
firebase-auth = { group = "com.google.firebase", name = "firebase-auth" }
firebase-firestore = { group = "com.google.firebase", name = "firebase-firestore" }
androidx-work-runtime = { group = "androidx.work", name = "work-runtime", version.ref = "work" }

[plugins]
google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }
```

  Root `build.gradle.kts`: `alias(libs.plugins.google.services) apply false` di blok `plugins {}`. `app/build.gradle.kts`: `alias(libs.plugins.google.services)` di `plugins {}`, lalu di `dependencies {}`:

```kotlin
implementation(platform(libs.firebase.bom))
implementation(libs.firebase.auth)
implementation(libs.firebase.firestore)
implementation(libs.androidx.work.runtime)
```

- [ ] **Step 4: Verifikasi** — `./gradlew assembleDebug` lulus; `git status` tidak menampilkan `google-services.json`. Commit: `chore: add Firebase and WorkManager`.

## Task 2: Auth nyata

**Files:**
- Create: `app/src/main/java/com/example/libra/data/repo/AuthRepository.java`
- Modify: `ui/auth/LoginActivity.java`, `RegisterActivity.java`, `AuthErrors.java`, `ui/splash/SplashActivity.java`, `ui/profile/ProfileFragment.java`, `res/values/strings.xml`

- [ ] **Step 1: `AuthRepository`**

```java
package com.example.libra.data.repo;

import com.example.libra.data.Callback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuthRepository {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** Null bila belum login. */
    public String uid() { return auth.getCurrentUser() == null ? null : auth.getCurrentUser().getUid(); }

    public void register(final String name, final String email, String password, final List<String> interests,
                         final Callback<Void> callback) {
        auth.createUserWithEmailAndPassword(email, password).addOnSuccessListener(result -> {
            Map<String, Object> user = new HashMap<>();
            user.put("name", name);
            user.put("email", email);
            user.put("interests", interests);
            user.put("createdAt", FieldValue.serverTimestamp());
            db.collection("users").document(result.getUser().getUid()).set(user)
                    .addOnSuccessListener(v -> callback.onResult(null, null))
                    .addOnFailureListener(e -> callback.onResult(null, e));
        }).addOnFailureListener(e -> callback.onResult(null, e));
    }

    public void login(String email, String password, final Callback<Void> callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    public void sendReset(String email, final Callback<Void> callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(r -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    public void signOut() { auth.signOut(); }
}
```

- [ ] **Step 2: Profil user** — tambah ke `AuthRepository`, plus POJO `data/model/UserProfile.java` (`name`, `email`, `interests`):

```java
    public ListenerRegistration observeUser(final Callback<UserProfile> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, new IllegalStateException("Not signed in")); return null; }
        return db.collection("users").document(uid).addSnapshotListener((snap, error) -> {
            if (error != null) { callback.onResult(null, error); return; }
            UserProfile p = new UserProfile();
            if (snap != null && snap.exists()) {
                p.name = text(snap.getString("name"));
                p.email = text(snap.getString("email"));
                Object raw = snap.get("interests");
                if (raw instanceof List) {
                    for (Object o : (List<?>) raw) if (o != null) p.interests.add(o.toString());
                }
            }
            callback.onResult(p, null);
        });
    }

    public void updateProfile(String name, List<String> interests, final Callback<Void> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, new IllegalStateException("Not signed in")); return; }
        Map<String, Object> update = new HashMap<>();
        update.put("name", name);
        update.put("interests", interests);
        db.collection("users").document(uid).set(update, SetOptions.merge())
                .addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    private static String text(String s) { return s == null ? "" : s; }
```

  Import tambahan: `com.google.firebase.firestore.SetOptions` dan `com.example.libra.data.model.UserProfile`.
- [ ] **Step 3: Pesan error Firebase** — tambah ke `AuthErrors`:

```java
    /** Sandi salah dan email tidak terdaftar sengaja diberi pesan yang sama (menghambat enumerasi akun). */
    public static String message(Context context, Exception e) {
        if (e instanceof FirebaseAuthException) {
            switch (((FirebaseAuthException) e).getErrorCode()) {
                case FirebaseAuthException.ERROR_INVALID_CREDENTIAL:
                case FirebaseAuthException.ERROR_WRONG_PASSWORD:
                case FirebaseAuthException.ERROR_USER_NOT_FOUND:
                    return context.getString(R.string.auth_error_credentials);
                case FirebaseAuthException.ERROR_EMAIL_ALREADY_IN_USE:
                    return context.getString(R.string.auth_error_email_used);
                case FirebaseAuthException.ERROR_WEAK_PASSWORD:
                    return context.getString(R.string.auth_error_weak_password);
                default:
                    break;
            }
        }
        if (e instanceof FirebaseNetworkException || e instanceof IOException) {
            return context.getString(R.string.error_source_unreachable, "Firebase");
        }
        return context.getString(R.string.error_generic);
    }
```

  String: `auth_error_credentials` = "Wrong email or password." · `auth_error_email_used` = "An account with this email already exists." · `auth_error_weak_password` = "Password is too weak."
- [ ] **Step 4: Sambungkan layar**
  - `LoginActivity`: setelah `AuthValidator.login` lulus → `repo.login`. Tombol dinonaktifkan selama menunggu. Error kredensial → `field_password.setError`; error lain → Snackbar. Sukses → `MainActivity` dengan `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`.
  - `btn_forgot` → dialog input email → `AuthValidator.email` → `repo.sendReset` → Snackbar "Check your inbox".
  - `RegisterActivity`: `repo.register(name, email, password, Prefs.get(this).pendingInterests(), …)`; setelah sukses `Prefs.get(this).setPendingInterests(Collections.emptyList())`.
  - `SplashActivity`: router menambahkan satu langkah setelah Welcome — bila onboarding sudah selesai dan `new AuthRepository().uid() == null` → `LoginActivity`.
  - `ProfileFragment`: Sign Out → konfirmasi → `repo.signOut()` → `LoginActivity` dengan flag yang membersihkan back stack.
- [ ] **Step 5: Verifikasi** — daftar akun baru di emulator (perlu internet) → Home menyapa dengan nama; console Firestore menampilkan `users/{uid}` berisi `name` dan `interests`; Sign Out → Login; login ulang → Home; sandi salah → "Wrong email or password."; di console Firestore → Rules Playground, autentikasi sebagai uid A membaca `users/B/books/x` → **denied**. Commit: `feat: add Firebase authentication`.

## Task 3: `ResearchRepository`

**Files:**
- Create: `app/src/main/java/com/example/libra/data/repo/ResearchRepository.java`
- Modify: `data/model/Reference.java`

- [ ] **Step 1: `Reference.fromBook`** — di POJO `Reference`, method statis yang menyalin buku menjadi reference bertipe buku: `type = "BOOK"`, `source`, `sourceId`, `title`, `authors`, `year`, `publisher`, `isbn13`, `coverId`, `url = BookMapper.sourceUrl(book)`, sisanya kosong, `projectIds` kosong.
- [ ] **Step 2: `ResearchRepository`**

```java
package com.example.libra.data.repo;

public class ResearchRepository {
    private static final String TAG = "ResearchRepository";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private String uid() { FirebaseUser u = auth.getCurrentUser(); return u == null ? null : u.getUid(); }

    private static Exception noUser() { return new IllegalStateException("Not signed in"); }

    private CollectionReference col(String uid, String name) {
        return db.collection("users").document(uid).collection(name);
    }

    private DocumentReference project(String uid, String id) { return col(uid, "projects").document(id); }

    /** Listener koleksi milik user. Field `id` POJO diisi dari ID dokumen. Null bila belum login. */
    public <T> ListenerRegistration observe(String collection, Class<T> type, Callback<List<T>> callback) {
        String uid = uid();
        return uid == null ? failed(callback) : listen(col(uid, collection), type, callback);
    }

    /** 30 aktivitas terbaru. */
    public ListenerRegistration observeActivity(Callback<List<ActivityEvent>> callback) {
        String uid = uid();
        return uid == null ? failed(callback)
                : listen(col(uid, "activity").orderBy("createdAt", Query.Direction.DESCENDING).limit(30),
                        ActivityEvent.class, callback);
    }

    private <T> ListenerRegistration failed(Callback<List<T>> callback) {
        callback.onResult(null, noUser());
        return null;
    }

    private <T> ListenerRegistration listen(Query query, final Class<T> type, final Callback<List<T>> callback) {
        return query.addSnapshotListener((snap, error) -> {
            if (error != null) { callback.onResult(null, error); return; }
            List<T> out = new ArrayList<>();
            if (snap != null) {
                for (DocumentSnapshot d : snap.getDocuments()) {
                    T item = d.toObject(type);
                    if (item == null) continue;
                    try {
                        type.getField("id").set(item, d.getId());
                    } catch (ReflectiveOperationException e) {
                        Log.w(TAG, "POJO tanpa field publik id: " + type.getName(), e);
                    }
                    out.add(item);
                }
            }
            callback.onResult(out, null);
        });
    }

    /** Dokumen aktivitas; bisa ditulis di batch atau transaction mana pun. */
    public static Map<String, Object> event(String type, String message, String detail, String projectId) {
        Map<String, Object> e = new HashMap<>();
        e.put("type", type);
        e.put("message", message);
        e.put("detail", detail == null ? "" : detail);
        e.put("projectId", projectId == null ? "" : projectId);
        e.put("createdAt", System.currentTimeMillis());
        return e;
    }

    public void saveProject(final Project p, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        final long now = System.currentTimeMillis();
        final boolean isNew = p.id == null || p.id.isEmpty();
        if (isNew) {
            p.id = col(uid, "projects").document().getId();
            p.refCount = 0;
            p.noteCount = 0;
            p.createdAt = now;
            p.status = "ACTIVE";
        }
        p.updatedAt = now;
        WriteBatch batch = db.batch();
        batch.set(project(uid, p.id), p);
        if (isNew) batch.set(col(uid, "activity").document(), event("PROJECT_CREATED", p.title, p.subject, p.id));
        batch.commit().addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    /** Menghapus project, melepas semua reference-nya, dan menghapus note miliknya dalam satu batch. */
    public void deleteProject(final String projectId, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        col(uid, "notes").whereEqualTo("projectId", projectId).get().addOnSuccessListener(notes ->
                col(uid, "references").whereArrayContains("projectIds", projectId).get().addOnSuccessListener(refs -> {
                    WriteBatch batch = db.batch();
                    batch.delete(project(uid, projectId));
                    for (DocumentSnapshot n : notes.getDocuments()) batch.delete(n.getReference());
                    for (DocumentSnapshot r : refs.getDocuments()) {
                        batch.update(r.getReference(), "projectIds", FieldValue.arrayRemove(projectId));
                    }
                    batch.commit().addOnSuccessListener(v -> callback.onResult(null, null))
                            .addOnFailureListener(e -> callback.onResult(null, e));
                }).addOnFailureListener(e -> callback.onResult(null, e))
        ).addOnFailureListener(e -> callback.onResult(null, e));
    }

    /** DOI dulu, lalu ISBN, lalu ID sumber — artikel yang sama dari jalur berapa pun menjadi satu dokumen. */
    public static String refKey(Reference r) {
        String id = !r.doi.isEmpty() ? r.doi : !r.isbn13.isEmpty() ? r.isbn13 : r.sourceId;
        return Keys.of(r.source, id);
    }

    /** Menyimpan reference dan mengaitkannya ke project terpilih; counter project ikut dalam transaksi yang sama. */
    public void saveReference(final Reference ref, final List<String> projectIds, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        final DocumentReference refDoc = col(uid, "references").document(refKey(ref));
        db.runTransaction(transaction -> {
            DocumentSnapshot snap = transaction.get(refDoc);            // offline: dibaca dari cache
            List<String> before = snap.exists() ? strings(snap.get("projectIds")) : new ArrayList<String>();
            if (snap.exists()) {
                ref.read = Boolean.TRUE.equals(snap.getBoolean("read"));
                ref.addedAt = snap.contains("addedAt") ? snap.getLong("addedAt") : 0L;
            } else {
                ref.addedAt = System.currentTimeMillis();
            }
            ref.projectIds = new ArrayList<>(projectIds);
            transaction.set(refDoc, ref);
            for (String pid : projectIds) {
                if (before.contains(pid)) continue;
                transaction.update(project(uid, pid), "refCount", FieldValue.increment(1));
                transaction.set(col(uid, "activity").document(), event("REFERENCE_SAVED", ref.title, "", pid));
            }
            for (String pid : before) {
                if (!projectIds.contains(pid)) transaction.update(project(uid, pid), "refCount", FieldValue.increment(-1));
            }
            return null;
        }).addOnSuccessListener(v -> callback.onResult(null, null))
          .addOnFailureListener(e -> callback.onResult(null, e));
    }

    private static List<String> strings(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof List) {
            for (Object o : (List<?>) value) if (o != null) out.add(o.toString());
        }
        return out;
    }
}
```

- [ ] **Step 3: Method sisanya** — tulis dengan pola yang sama (periksa `uid()`, lalu operasi):
  - `setProjects(Reference ref, List<String> projectIds, Callback<Void>)` — transaksi `saveReference` tanpa mengubah isi: baca `Reference` lama dari `snap.toObject(Reference.class)`, panggil `saveReference(old, projectIds, callback)`.
  - `setRead(String refId, boolean read, Callback<Void>)` — `col(uid, "references").document(refId).update("read", read)`.
  - `saveNote(Note note, Callback<Void>)`:

```java
    public void saveNote(final Note note, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        final long now = System.currentTimeMillis();
        final boolean isNew = note.id == null || note.id.isEmpty();
        if (isNew) {
            note.id = col(uid, "notes").document().getId();
            note.createdAt = now;
        }
        note.updatedAt = now;
        WriteBatch batch = db.batch();
        batch.set(col(uid, "notes").document(note.id), note);
        if (isNew) {
            batch.update(project(uid, note.projectId), "noteCount", FieldValue.increment(1));
            batch.set(col(uid, "activity").document(), event("NOTE_ADDED", note.title, "", note.projectId));
        }
        batch.commit().addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    public void deleteNote(Note note, final Callback<Void> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        db.batch()
                .delete(col(uid, "notes").document(note.id))
                .update(project(uid, note.projectId), "noteCount", FieldValue.increment(-1))
                .commit().addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }
```

- [ ] **Step 4: Verifikasi** — `./gradlew assembleDebug`. Commit: `feat: add research repository`.

## Task 4: `BookshelfRepository`

**Files:**
- Create: `app/src/main/java/com/example/libra/data/repo/BookshelfRepository.java`

- [ ] **Step 1: Repository**

```java
package com.example.libra.data.repo;

public class BookshelfRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private String uid() { FirebaseUser u = auth.getCurrentUser(); return u == null ? null : u.getUid(); }

    private CollectionReference col(String uid, String name) {
        return db.collection("users").document(uid).collection(name);
    }

    private static Exception noUser() { return new IllegalStateException("Not signed in"); }

    /** Null bila belum login. */
    public ListenerRegistration observeBooks(final Callback<List<ShelfEntry>> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return null; }
        return col(uid, "books").addSnapshotListener((snap, error) -> {
            if (error != null) { callback.onResult(null, error); return; }
            List<ShelfEntry> out = new ArrayList<>();
            if (snap != null) {
                for (DocumentSnapshot d : snap.getDocuments()) {
                    ShelfEntry e = d.toObject(ShelfEntry.class);
                    if (e == null || e.book == null) continue;       // dokumen rusuk tidak meruntuhkan daftar
                    e.id = d.getId();
                    out.add(e);
                }
            }
            callback.onResult(out, null);
        });
    }

    /** 400 sesi terakhir — bahan statistik streak dan jam. */
    public ListenerRegistration observeSessions(final Callback<List<ReadingSession>> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return null; }
        return col(uid, "sessions").orderBy("date", Query.Direction.DESCENDING).limit(400)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) { callback.onResult(null, error); return; }
                    List<ReadingSession> out = new ArrayList<>();
                    if (snap != null) for (DocumentSnapshot d : snap.getDocuments()) out.add(d.toObject(ReadingSession.class));
                    callback.onResult(out, null);
                });
    }

    /** Menambah buku ke rak atau mengubah statusnya. Transaksi menjaga addedAt dan total halaman yang sudah ada. */
    public void setStatus(final Book book, final ReadingStatus status, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        db.runTransaction(transaction -> {
            DocumentReference ref = col(uid, "books").document(BookMapper.key(book));
            DocumentSnapshot snap = transaction.get(ref);              // offline: dibaca dari cache
            Map<String, Object> update = new HashMap<>();
            update.put("book", book);
            update.put("status", status.name());
            update.put("updatedAt", System.currentTimeMillis());
            update.put("finishedAt", status == ReadingStatus.FINISHED ? System.currentTimeMillis() : 0L);
            update.put("addedAt", snap.exists() ? snap.get("addedAt") : System.currentTimeMillis());
            update.put("totalPages", snap.exists() ? snap.get("totalPages") : book.pageCount);
            update.put("currentPage", snap.exists() ? snap.get("currentPage") : 0);
            transaction.set(ref, update);
            return null;
        }).addOnSuccessListener(v -> callback.onResult(null, null))
          .addOnFailureListener(e -> callback.onResult(null, e));
    }

    /** Menyimpan progres; mencatat sesi dan aktivitas "buku selesai" di batch yang sama. */
    public void saveProgress(final ShelfEntry entry, final int current, final int total, final int minutes,
                             final String reflection, final Callback<Void> callback) {
        final String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        final long now = System.currentTimeMillis();
        WriteBatch batch = db.batch();
        Map<String, Object> update = new HashMap<>();
        update.put("currentPage", current);
        update.put("totalPages", total);
        update.put("updatedAt", now);
        if (total > 0) {                                      // status mengikuti posisi halaman (SDD §11)
            boolean finished = Progress.isFinished(current, total);
            update.put("status", (finished ? ReadingStatus.FINISHED : ReadingStatus.READING).name());
            update.put("finishedAt", finished ? now : 0L);
            if (finished && entry.status != ReadingStatus.FINISHED) {
                batch.set(col(uid, "activity").document(),
                        ResearchRepository.event("BOOK_FINISHED", entry.book.title, "", null));
            }
        }
        batch.update(col(uid, "books").document(entry.id), update);
        if (minutes > 0 || current > entry.currentPage) {
            ReadingSession s = new ReadingSession();
            s.bookKey = entry.id;
            s.date = LocalDate.now().toString();
            s.minutes = minutes;
            s.pagesRead = Math.max(0, current - entry.currentPage);
            s.reflection = reflection == null ? "" : reflection.trim();
            s.createdAt = now;
            batch.set(col(uid, "sessions").document(), s);
        }
        batch.commit().addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }

    public void remove(String bookKey, final Callback<Void> callback) {
        String uid = uid();
        if (uid == null) { callback.onResult(null, noUser()); return; }
        col(uid, "books").document(bookKey).delete()
                .addOnSuccessListener(v -> callback.onResult(null, null))
                .addOnFailureListener(e -> callback.onResult(null, e));
    }
}
```

- [ ] **Step 2: Verifikasi** — `./gradlew assembleDebug`. Commit: `feat: add bookshelf repository`.

## Task 5: Rak baca dan progres nyata

**Frame:** `docs/design/frames-dark/07-my-books.png`, `08-reading-progress.png`, `06-book-detail.png`, `06-book-detail-status-sheet.png`.

**Files:**
- Modify: `ui/mybooks/MyBooksFragment.java`, `MyBooksViewModel.java`, `ReadingProgressActivity.java`, `ReadingProgressViewModel.java`
- Modify: `ui/discover/BookDetailActivity.java`, `BookDetailViewModel.java`, `StatusSheet.java`

- [ ] **Step 1: `MyBooksViewModel`** — `observeBooks` menggantikan `DummyData.SHELF`; listener dilepas di `onCleared()`. Filter, cari, dan sort tetap di client. `setStatus` dan `remove` memanggil repository; error → Snackbar.
- [ ] **Step 2: `BookDetailViewModel`** — mengamati rak untuk mengetahui status buku ini. Bila sudah ada: `btn_add_shelf` bertuliskan "Update shelf", sheet membuka status saat ini, dan sheet menyediakan "Remove from shelf" (konfirmasi). Buku selesai di sini dan di `MyBooksFragment` memakai method `BookshelfRepository` yang sama.
- [ ] **Step 3: `ReadingProgressViewModel`** — `saveProgress(...)` dari repository; error → Snackbar tanpa menutup layar (tidak ada data yang hilang).
- [ ] **Step 4: Verifikasi** — tambah buku dari Discover → muncul di My Books dengan status Want to Read; ubah ke Reading; isi 50/320 → sesi tercatat di console Firestore; isi 320/320 → status Finished dan satu dokumen aktivitas; isi kembali 120/320 → status Reading; hapus → hilang. Commit: `feat: connect bookshelf and reading progress to Firestore`.

## Task 6: Research nyata

**Frame:** `docs/design/frames-dark/09-research-workspace.png`, `09-project-detail.png` (Reference Detail dan Notes Editor tanpa screenshot — token SDD §8).

**Files:**
- Modify: `ui/research/ResearchFragment.java`, `ResearchViewModel.java`, `ProjectDetailActivity.java`, `ProjectDetailViewModel.java`, `ProjectPickerSheet.java`, `ReferenceDetailActivity.java`, `ReferenceDetailViewModel.java`, `NoteEditorActivity.java`, `NoteEditorViewModel.java`
- Modify: `ui/discover/DiscoverFragment.java` (ikon simpan artikel), `ui/discover/BookDetailActivity.java` (Add to Research)

- [ ] **Step 1: `ResearchViewModel`** — `observe("projects", …)` dan `observeActivity(…)`; ringkasan dan aktivitas dihitung dari keduanya.
- [ ] **Step 2: `ProjectDetailViewModel`** — membaca project dan menyaring `references` (`projectIds` berisi ID project) serta `notes` (`projectId`) di client. Tulisan "Progress 62% · 8 of 13 papers" dari jumlah `read`.
- [ ] **Step 3: `ProjectPickerSheet`** — memuat daftar project nyata; Save → `saveReference(reference, selectedIds, …)`; "New project…" → `ProjectFormDialog` lalu ikut terpilih.
- [ ] **Step 4: Ikon simpan di Discover dan Add to Research di Book Detail** — membuka `ProjectPickerSheet` (buku diubah dulu dengan `Reference.fromBook`). Sukses → Snackbar "Saved to {project}".
- [ ] **Step 5: `ReferenceDetailViewModel`** — Copy DOI, Copy citation (`Citation.apa`, Task 7), `setRead`, `setProjects` lewat `btn_manage_projects`.
- [ ] **Step 6: `NoteEditorViewModel`** — `saveNote`; error → tetap di layar dengan Snackbar.
- [ ] **Step 7: Verifikasi** — buat project; simpan artikel dari Discover ke project itu → `refCount` bertambah; tambah note → `noteCount` bertambah dan Aktivitas terbaru menampilkan entri baru; tandai reference "read" → persentase progress berubah; hapus project → reference melepas project tersebut dan note-nya terhapus. Commit: `feat: connect research workspace to Firestore`.

## Task 7: `Citation`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/Citation.java`
- Test: `app/src/test/java/com/example/libra/logic/CitationTest.java`
- Modify: `ui/research/ReferenceDetailActivity.java`, `ProjectDetailActivity.java`

- [ ] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import com.example.libra.data.model.Reference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class CitationTest {
    @Test public void paperCitationEndsWithDoi() {
        Reference r = reference("Attention Is All You Need", Arrays.asList("Vaswani, A.", "Shazeer, N."), 2017, "NeurIPS");
        r.doi = "10.48550/arXiv.1706.03762";

        assertEquals("Vaswani, A., Shazeer, N. (2017). Attention Is All You Need. NeurIPS."
                + " https://doi.org/10.48550/arXiv.1706.03762", Citation.apa(r));
    }

    @Test public void bookWithoutYearOrAuthorStillReadsWell() {
        Reference r = reference("Clean Code.", new ArrayList<String>(), null, "Prentice Hall");
        r.url = "https://openlibrary.org/works/OL1W";

        assertEquals("(n.d.). Clean Code. Prentice Hall. https://openlibrary.org/works/OL1W", Citation.apa(r));
    }

    @Test public void bibliographySortsByFirstAuthorAndSeparatesParagraphs() {
        Reference b = reference("Zeta", Arrays.asList("Brown, B."), 2020, "");
        Reference a = reference("Alpha", Arrays.asList("Adams, A."), 2021, "");

        assertEquals(Citation.apa(a) + "\n\n" + Citation.apa(b), Citation.bibliography(Arrays.asList(b, a)));
    }

    private static Reference reference(String title, List<String> authors, Integer year, String publisher) {
        Reference r = new Reference();
        r.title = title;
        r.authors = authors;
        r.year = year;
        r.publisher = publisher;
        return r;
    }
}
```

- [ ] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.CitationTest"`. Expected: FAIL — `cannot find symbol: class Citation`.
- [ ] **Step 3: Implementasi minimal**

```java
package com.example.libra.logic;

import com.example.libra.data.model.Reference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

/** Sitasi gaya APA sederhana: nama apa adanya, tahun, judul, penerbit, DOI atau URL. */
public final class Citation {
    private Citation() {}

    public static String apa(Reference r) {
        StringJoiner s = new StringJoiner(" ");
        if (!r.authors.isEmpty()) s.add(String.join(", ", r.authors));
        s.add("(" + (r.year == null ? "n.d." : r.year) + ").");
        s.add(trimDot(r.title) + ".");
        if (!isBlank(r.publisher)) s.add(trimDot(r.publisher) + ".");
        String link = !isBlank(r.doi) ? "https://doi.org/" + r.doi : orEmpty(r.url);
        if (!link.isEmpty()) s.add(link);
        return s.toString();
    }

    /** Daftar pustaka: satu referensi per paragraf, urut penulis pertama lalu judul. */
    public static String bibliography(List<Reference> references) {
        List<Reference> sorted = new ArrayList<>(references);
        Collections.sort(sorted, Comparator.comparing((Reference r) -> firstAuthor(r)).thenComparing(r -> orEmpty(r.title)));
        StringJoiner out = new StringJoiner("\n\n");
        for (Reference r : sorted) out.add(apa(r));
        return out.toString();
    }

    private static String firstAuthor(Reference r) {
        return r.authors.isEmpty() ? orEmpty(r.title) : orEmpty(r.authors.get(0));
    }

    private static String trimDot(String s) { return orEmpty(s).replaceAll("[.\\s]+$", ""); }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    private static String orEmpty(String s) { return s == null ? "" : s; }
}
```

- [ ] **Step 4: Jalankan** — Expected: PASS (3 test).
- [ ] **Step 5: Sambungkan** — "Copy citation" → `Citation.apa(reference)`; "Export bibliography" → `Intent.ACTION_SEND` dengan `Citation.bibliography(references)`.
- [ ] **Step 6: Verifikasi** — salin sitasi dari Reference Detail dan tempel di catatan; ekspor daftar pustaka ke aplikasi lain. Commit: `git commit -am "feat: add citations and bibliography export"`.

## Task 8: Home nyata

**Frame:** `docs/design/frames-dark/04-home.png`, `04-home-empty.png`, `04-home-offline.png`.

**Files:**
- Modify: `ui/home/HomeFragment.java`, `HomeViewModel.java`, `ui/profile/ProfileFragment.java`, `ui/research/ResearchFragment.java`
- Delete: `app/src/main/java/com/example/libra/data/DummyData.java`

- [ ] **Step 1: `HomeViewModel`** — empat listener: `observeBooks`, `observeSessions`, `observe("projects", …)`, dan `AuthRepository.observeUser` (nama dan minat). `state = CONTENT` setelah snapshot pertama. Statistik dari `ReadingStats` dan `Progress` (SDD §11). Teks hero: `ReadingStats.timeLeftText(Progress.remaining(...), ReadingStats.pagesPerMinute(sessions))`; kosong → "26% · 344 pages left", kalau tidak "26% · 4h 15m left".
- [ ] **Step 2: Rekomendasi** — `OpenLibraryRepository.search(BookQuery.build("", minatPertama, null, "eng", "", halamanAcak), …)`; buang buku yang sudah ada di rak. `section_action_icon` (refresh) → minat berikutnya / halaman berikutnya; hasil tampil di carousel `recycler_for_you`. `action_hide_recommendations` → tambahkan `recommendationsHidden` ke `Prefs` dan set `true`; section berganti tautan "Show recommendations". Tanpa minat → section disembunyikan.
- [ ] **Step 3: Hapus `DummyData`** — ganti semua rujukan yang tersisa di `ResearchFragment` dan `ProfileFragment` dengan listener repository. Hapus file. `./gradlew assembleDebug` tanpa peringatan "unused".
- [ ] **Step 4: Verifikasi** — akun baru: Home menampilkan empty state dan CTA project pertama; setelah menambah buku Reading dan menyimpan sesi: kartu hero, statistik streak/jam, dan rekomendasi muncul. Commit: `feat: connect home to user data and remove dummy data`.

## Task 9: Profile nyata

**Frame:** `docs/design/frames-dark/11-profile.png`.

**Files:**
- Modify: `ui/profile/ProfileFragment.java`, `ProfileViewModel.java`, `util/Prefs.java`, `res/values/strings.xml`
- Create: `res/layout/sheet_edit_profile.xml`

- [ ] **Step 1: `Prefs`** — tambah `notificationsEnabled` (default true) beserta getter/setter-nya.
- [ ] **Step 2: `ProfileViewModel`** — nama, email, dan minat dari `AuthRepository.observeUser`; statistik: buku selesai dari rak, project dari jumlah project, note dari jumlah `noteCount`.
- [ ] **Step 3: Perilaku** — `btn_edit_profile` membuka `sheet_edit_profile.xml` (`input_name`, `chip_group_interests`) → `AuthRepository.updateProfile`. `row_notifications` → dialog dengan satu sakelar (`Prefs.notificationsEnabled`); mati → `ReminderScheduler.cancel`. Privacy Policy dan About tetap dialog statis. `row_theme` menampilkan "Mindful Dark" tanpa aksi.
- [ ] **Step 4: Verifikasi** — ubah nama → sapaan Home ikut berubah; matikan sakelar di `row_reminders` → pengingat berhenti terjadwal. Commit: `feat: connect profile to user data`.

## Task 10: Pengingat baca harian

**Files:**
- Create: `app/src/main/java/com/example/libra/LibraApp.java`, `util/reminder/ReminderScheduler.java`, `ReminderWorker.java`
- Modify: `AndroidManifest.xml`, `ui/profile/ProfileFragment.java`, `util/Prefs.java`

- [ ] **Step 1: Manifest** — `android:name=".LibraApp"` di `<application>`; `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`.
- [ ] **Step 2: `LibraApp`** — membuat channel sekali:

```java
package com.example.libra;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;

public class LibraApp extends Application {
    public static final String CHANNEL_REMINDER = "reading_reminder";

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(CHANNEL_REMINDER,
                getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_DEFAULT);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
}
```

- [ ] **Step 3: `ReminderScheduler` dan `ReminderWorker`**

```java
package com.example.libra.util.reminder;

/** Menjadwalkan satu pekerjaan pada HH:mm berikutnya; pekerjaan menjadwalkan ulang dirinya setelah selesai. */
// ponytail: OneTimeWorkRequest yang menjadwalkan ulang dirinya sendiri; ganti PeriodicWorkRequest bila presisi menit tidak penting.
public final class ReminderScheduler {
    private static final String NAME = "reading_reminder";

    public static void schedule(Context context, int hour, int minute) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = now.toLocalDate().atTime(hour, minute);
        if (!next.isAfter(now)) next = next.plusDays(1);
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(Duration.between(now, next))
                .addTag(NAME)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME);
    }

    private ReminderScheduler() {}
}
```

```java
package com.example.libra.util.reminder;

public class ReminderWorker extends Worker {
    private static final int NOTIFICATION_ID = 1001;

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        Prefs prefs = Prefs.get(context);
        if (prefs.reminderEnabled() && prefs.notificationsEnabled()) notify(context);
        ReminderScheduler.schedule(context, prefs.reminderHour(), prefs.reminderMinute());
        return Result.success();
    }

    private void notify(Context context) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        PendingIntent open = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(context, LibraApp.CHANNEL_REMINDER)
                .setSmallIcon(R.drawable.ic_book_open)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(context.getString(R.string.reminder_body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification);
    }
}
```

- [ ] **Step 4: `Prefs` dan layar** — `reminderEnabled`, `reminderHour`, `reminderMinute`. `switch_reminders` di baris `row_reminders` mengaktifkan atau mematikan pengingat; mengaktifkan meminta `POST_NOTIFICATIONS` lewat `ActivityCompat.requestPermissions` (Android 13+). Mengetuk baris atau menyalakan sakelar yang sudah aktif membuka `TimePickerDialog` untuk memilih jam.
- [ ] **Step 5: Verifikasi** — set pengingat dua menit ke depan → notifikasi tampil tepat waktu; matikan → `adb shell dumpsys jobscheduler | grep libra` tidak menampilkan pekerjaan `reading_reminder`. Commit: `feat: add daily reading reminder`.

## Task 11: Status offline

**Frame:** `docs/design/frames-dark/04-home-offline.png`.

**Files:**
- Create: `app/src/main/java/com/example/libra/util/Connectivity.java`
- Modify: `AndroidManifest.xml`, `HomeFragment.java`, `DiscoverFragment.java`, `MyBooksFragment.java`, `ResearchFragment.java`

- [ ] **Step 1: Manifest** — `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />`.
- [ ] **Step 2: `Connectivity`**

```java
package com.example.libra.util;

/** LiveData true bila ada jaringan. Callback terdaftar hanya selama ada pengamat. */
public class Connectivity extends LiveData<Boolean> {
    private final ConnectivityManager cm;
    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network network) { postValue(true); }

        @Override public void onLost(Network network) { postValue(false); }
    };

    private Connectivity(Context context) {
        cm = (ConnectivityManager) context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public static Connectivity get(Context context) { return new Connectivity(context); }

    @Override
    protected void onActive() {
        Network network = cm.getActiveNetwork();
        NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
        postValue(caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        cm.registerDefaultNetworkCallback(callback);
    }

    @Override
    protected void onInactive() { cm.unregisterNetworkCallback(callback); }
}
```

- [ ] **Step 3: Pakai di layar data** — `Connectivity.get(this).observe(this, online -> …)` menampilkan atau menyembunyikan `banner_offline`. Saat offline: data cache Firestore tetap dirender; Discover menampilkan `error_source_unreachable` + Retry (Retry menjalankan `refresh()`).
- [ ] **Step 4: Umpan balik simpan** — semua Snackbar sukses memakai satu aturan (SDD §12): online → "Saved"; offline → "Saved offline — will sync when you're back".
- [ ] **Step 5: Verifikasi** — aktifkan mode pesawat: Home menampilkan banner + data tersimpan; tambah buku? (tidak bisa — Discover gagal dengan pesan jelas); ubah status buku di My Books → tersimpan, lalu muncul di console setelah online kembali. Commit: `feat: add offline banner and connectivity state`.

## Task 12: Interaksi tambahan

**Spec:** §7 (Pull to Refresh, long press).

**Files:**
- Modify: `fragment_my_books.xml`, `fragment_research.xml`, `fragment_discover.xml`, dan Fragment terkait

- [ ] **Step 1: Pull to refresh** — bungkus daftar My Books, Research, dan Discover dalam `SwipeRefreshLayout`; `setOnRefreshListener` menjalankan pemuatan ulang dan `setRefreshing(false)` setelah selesai.
- [ ] **Step 2: Long-press buku** — di Discover dan My Books, long-press item buku membuka `StatusSheet` (aksi cepat sesuai spec §7).
- [ ] **Step 3: Verifikasi** — tarik ke bawah di tiap layar memuat ulang; long-press membuka sheet. Commit: `feat: add pull to refresh and long press quick actions`.

## Task 13: Aksesibilitas dan lint

**Spec:** §9. **SDD:** §14.

- [ ] **Step 1: Lint** — `./gradlew lintDebug`; perbaiki semua error. Kategori `Accessibility` tidak boleh ada peringatan: contentDescription, labelFor, touch target, kontras.
- [ ] **Step 2: Pemeriksaan manual** — aktifkan TalkBack: dock, cover buku, ikon lonceng, dan tombol mata terbaca; ukuran font 1,5× dan 2,0× di Settings → Display: tidak ada teks terpotong di Home, My Books, Reading Progress.
- [ ] **Step 3: Kontras token** — pastikan `libra_nav_off` = `#7E7E87`, teks rose memakai `libra_rose_text`, `libra_slate` hanya untuk ikon, dan tidak ada teks di bawah 11 sp.
- [ ] **Step 4: Verifikasi** — `./gradlew lintDebug` → 0 error, 0 peringatan Accessibility. Commit: `fix: accessibility and lint findings`.

## Task 14: E2E dan coverage

**Files:**
- Create: `app/src/androidTest/java/com/example/libra/NavigationSmokeTest.java`
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Coverage** — di `android.buildTypes.debug`: `enableUnitTestCoverage = true`. Run: `./gradlew tasks --all | grep -i coverage` untuk mendapatkan nama task laporan (AGP 9: `createDebugUnitTestCoverageReport`), jalankan task itu, buka `app/build/reports/coverage-report/debug/html/index.html`. Expected: paket `com.example.libra.logic` ≥ 80 %.
- [ ] **Step 2: Test E2E** — butuh emulator Firebase di mesin host. Sekali saja: `npm install -g firebase-tools`, `firebase init emulators` (pilih Auth dan Firestore), pastikan `firebase.json` memakai `firestore.rules`. Lalu `firebase emulators:start --only auth,firestore`.

```java
package com.example.libra;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.libra.ui.main.MainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import java.util.Collections;
import java.util.concurrent.ExecutionException;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Alur kritis: semua tab utama terbuka untuk user yang sudah login, dan aturan Firestore menolak tulisan ke data user lain. */
@RunWith(AndroidJUnit4.class)
public class NavigationSmokeTest {
    @Rule
    public ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    @BeforeClass
    public static void signInOnEmulator() throws Exception {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.useEmulator("10.0.2.2", 9099);
        FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080);
        auth.signInAnonymously().getResult();   // dilempar IOException bila emulator tidak berjalan
    }

    @Test
    public void allFiveTabsOpen() {
        int[] tabs = {R.id.nav_home, R.id.nav_discover, R.id.nav_mybooks, R.id.nav_research, R.id.nav_profile};

        for (int tab : tabs) {
            onView(withId(tab)).perform(click());
            onView(withId(tab)).check(matches(isChecked()));
        }
    }

    @Test
    public void rulesRejectWritingAnotherUsersData() throws Exception {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        try {
            db.collection("users").document("someone-else").collection("books").document("x")
                    .set(Collections.singletonMap("title", "x")).getResult();
            fail("Aturan Firestore seharusnya menolak tulisan ini");
        } catch (ExecutionException e) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED,
                    ((FirebaseFirestoreException) e.getCause()).getCode());
        }
    }
}
```

- [ ] **Step 3: Jalankan** — dengan emulator Android berjalan: `./gradlew connectedDebugAndroidTest`. Expected: 2 test lulus.
- [ ] **Step 4: Verifikasi checklist integrasi** (manual, catat hasilnya di `docs/test-log.md`): daftar akun, login, lupa password, tambah/ubah/hapus buku, simpan progres, buka/tutup project, simpan artikel, buat/hapus note, salin sitasi, aturan Firestore menolak user lain. Commit: `test: add navigation smoke test and coverage report`.

## Task 15: Review akhir

- [ ] **Step 1: Review kode** — jalankan review dengan agent `code-reviewer`; bila agent bermasalah, pakai skill `code-review`. Perbaiki semua temuan CRITICAL dan HIGH.
- [ ] **Step 2: Review keamanan** — agent `security-reviewer` (atau skill `security-review`), cakupan: aturan Firestore, repository, `Links.open`, `NoteFormatter`, `AuthErrors`.
- [ ] **Step 3: Pemeriksaan akhir**

| Periksa | Hasil |
| --- | --- |
| `./gradlew testDebugUnitTest` | 33 test lulus (15 + 15 + 3) |
| `./gradlew lintDebug` | 0 error |
| `./gradlew connectedDebugAndroidTest` | 2 test lulus |
| Coverage paket `logic` | ≥ 80 % |
| Setiap frame pen.dev | Dibandingkan dengan `docs/design/frames/` |

- [ ] **Step 4: Selesai** — tandai SDD sebagai "Implemented", perbarui §16/§17 bila ada keputusan yang berubah selama implementasi. Commit: `docs: mark Libra SDD as implemented`.
