# Libra — Plan 1b: Layar dengan Data Dummy

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Libra bisa dijalankan dari welcome sampai semua layar terbuka dengan tampilan sesuai desain **Dark · Mindful OLED**, form tervalidasi — memakai data dummy, tanpa Firebase dan tanpa API.
**Architecture:** View → ViewModel → `DummyData` lewat `Callback`. Logika di `logic/` (plan 1a). Kontrak: SDD `docs/superpowers/specs/2026-12-12-libra-sdd.md` ("SDD §n").
**Tech Stack:** Java 17, XML views, Material 1.14.0, ViewModel + LiveData 2.11.1, RecyclerView 1.4.0, ViewPager2 1.1.0.
**Prasyarat:** Plan 1a selesai. **Lanjutan:** `2026-12-12-libra-2-sumber-data.md`.

---

## Daftar task

| Milestone | Task |
| --- | --- |
| M2 Kerangka & Home | 2.1 Model & `DummyData` · 2.2 `MainActivity` · 2.3 Home |
| M3 Discover & rak | 3.1 Discover · 3.2 Book Detail · 3.3 My Books · 3.4 Reading Progress |
| M4 Research & profile | 4.1 Research · 4.2 Project Detail · 4.3 Reference Detail · 4.4 Notes Editor · 4.5 Profile · 4.6 Navigasi |
| M5 Alur mulai | 5.1 Welcome · 5.2 Onboarding · 5.3 Interests · 5.4 Login & Register |

## Cara kerja plan ini

Aturan kerja, perintah verifikasi, dan acuan desain sama dengan plan 1a: **jangan mengandalkan pen.dev**; bandingkan tampilan dengan `docs/design/frames-dark/` dan token SDD §8. Definition of Done layar:

1. Teks dari `strings.xml`; warna dan ukuran dari token; ID view sama dengan task.
2. Touch target ≥ 48 dp; ikon dan cover punya `contentDescription`; setiap input punya label; root layout `android:fitsSystemWindows="true"`.
3. State yang relevan tersedia: loading, empty, error, alert offline (SDD §12).
4. `./gradlew assembleDebug` lulus dan tampilan dibandingkan dengan screenshot.
5. Satu commit per task.

**Estimasi kasar:** M2 5–6 jam · M3 10–12 jam · M4 12–14 jam · M5 6–8 jam.

**Konvensi dari plan 1a** (fondasi yang sudah ada dan terbukti di emulator)

- Semua Activity mewarisi `com.example.libra.ui.common.LibraActivity`, bukan `AppCompatActivity` (ikon system bar dipaksa terang).
- Nama style yang ada: `Widget.Libra.Button.Primary`, `.Accent`, `.Ghost`, `.Compact`, `.Compact.Accent`; tombol ikon memakai `Widget.Libra.IconButton` pada `ImageButton` (varian putih 36 dp: `android:background="@drawable/bg_icon_button_36"`, `android:backgroundTint="@color/libra_white"`, tint `libra_canvas`). "Circle", "Compact Primary", dan "Compact Accent" di teks bawah artinya style tersebut.
- Input form: label berupa `TextView` di atas kotak (`TextAppearance.Libra.Label`, warna `libra_ink_muted`), lalu `TextInputLayout` berstyle `Widget.Libra.TextInput` **tanpa `android:hint`**; error lewat `setError` muncul sebagai teks merah tanpa ikon.
- `UiState`: pasang ID lewat `<include android:id="@+id/state_content" …>` (juga `state_loading`, `state_empty`, `state_error`). Keempat ID sudah dideklarasikan di `res/values/ids.xml`.
- Baris daftar (reference, note, aktivitas, katalog) memakai `item_list_row.xml`: aktivitas men-tint `icon_circle` dengan `libra_burgundy`, katalog menyembunyikan `icon_circle`.
- `cover_image` di semua item adalah `ShapeableImageView` yang sudah terpotong sudutnya.
- Setelah memindah atau menghapus file resource dari luar Gradle, bila AAPT2 melaporkan resource tidak ditemukan jalankan `./gradlew :app:mergeDebugResources --rerun`.

## Milestone 2 — Kerangka dan Home

### Task 2.1: Model, `Callback`, `Categories`, `DummyData`

**Files:**
- Create: `app/src/main/java/com/example/libra/data/Callback.java`, `data/DummyData.java`
- Create: `app/src/main/java/com/example/libra/data/model/Book.java`, `ShelfEntry.java`, `Project.java`, `Reference.java`, `Note.java`, `ActivityEvent.java`, `Option.java`, `Categories.java`

- [ ] **Step 1: POJO** — field persis dari SDD §9.1, termasuk `public String id`. Semua `implements Serializable`; waktu bertipe `long`; list diinisiasi kosong. `Reference` punya `public static Reference fromBook(Book b)` yang menyalin `source`, `sourceId`, `title`, `authors`, `year`, `publisher`, `isbn13`, `coverId`, dan mengisi `type = "BOOK"`, `url = BookMapper.sourceUrl(b)`. (`BookMapper` ada di plan 2 — untuk sementara isi `url` dengan `"https://openlibrary.org" + b.sourceId`.)
- [ ] **Step 2: `Callback` dan `Option`**

```java
package com.example.libra.data;

/** Hasil operasi asinkron: tepat satu dari value / error yang bernilai null. */
public interface Callback<T> {
    void onResult(T value, Exception error);
}
```

```java
package com.example.libra.data.model;

import java.io.Serializable;

/** Pilihan bertanda: label untuk tampilan, value untuk query, featured untuk pil bergaya wine. */
public class Option implements Serializable {
    public final String label, value;
    public final boolean featured;

    public Option(String label, String value, boolean featured) {
        this.label = label;
        this.value = value;
        this.featured = featured;
    }

    public Option(String label, String value) { this(label, value, false); }
}
```

- [ ] **Step 3: `Categories`**

```java
package com.example.libra.data.model;

import java.util.Arrays;
import java.util.List;

/** Daftar pilihan tetap. Value adalah subject Open Library (buku) atau topik bebas (artikel). */
public final class Categories {
    /** Pil bergaya wine yang memindah ke tab Academic dengan filter open access. */
    public static final Option CROSS_TAB = new Option("Open Access Papers", "", true);

    public static final List<String> INTERESTS = Arrays.asList("Technology", "Business", "Science", "Psychology",
            "Literature", "History", "Education", "Personal Development");

    public static final List<Option> CATALOG = Arrays.asList(
            new Option("Technology", "technology"), new Option("Business", "business"),
            new Option("Science", "science"), new Option("Psychology", "psychology"),
            new Option("Literature", "literature"), new Option("History", "history"),
            new Option("Education", "education"), new Option("Personal Development", "self-help"));

    public static final List<Option> BOOK_TOPICS = Arrays.asList(
            new Option("Popular science books", "popular science"), new Option("Science", "science"),
            new Option("Machine Learning & AI", "machine learning", true),
            new Option("Psychology", "psychology"), new Option("Software Architecture", "software architecture"),
            CROSS_TAB);

    public static final List<Option> ACADEMIC_TOPICS = Arrays.asList(
            new Option("Machine Learning", "machine learning"),
            new Option("HCI", "human computer interaction"), CROSS_TAB,
            new Option("Databases", "databases"), new Option("Psychology", "psychology"));

    private Categories() {}
}
```

- [ ] **Step 4: `DummyData`** — menjawab lewat `Callback<T>` setelah jeda 300 ms (`Handler(Looper.getMainLooper()).postDelayed`), sama seperti repository di plan 3. Method `books`, `shelf`, `projects`, `references`, `notes`, `activity`, `sessions` — masing-masing menerima `Callback<List<T>>`. `DummyData.failNext = true` membuat panggilan berikutnya gagal. Isi sama dengan desain:

| Daftar | Isi |
| --- | --- |
| `BOOKS` | Clean Code (Robert C. Martin, 2008, 464 hlm) · Atomic Habits (James Clear, 2018, 320) · The Pragmatic Programmer (Andrew Hunt, David Thomas, 1999) · Thinking, Fast and Slow (Daniel Kahneman, 2012, 499) · Deep Work (Cal Newport, 2016) |
| `SHELF` | Clean Code READING 120/464 · Atomic Habits READING 120/320 · Thinking, Fast and Slow READING 48/499 · The Pragmatic Programmer WANT_TO_READ · Deep Work FINISHED |
| `PROJECTS` | Artificial Intelligence Research (COMPUTER SCIENCE, 4 ref, 2 note) · Database Systems Architecture (SOFTWARE ENGINEERING, 6, 5) · Human-Computer Interaction (FINAL PROJECT, 9, 8) |
| `REFERENCES` | Attention Is All You Need (NeurIPS 2017, doi 10.48550/arXiv.1706.03762) · Language Models are Few-Shot Learners (NeurIPS 2020, doi 10.1038/s41586-020-2649-2) · Retrieval-Augmented Generation (NeurIPS 2020, doi 10.48550/arXiv.2005.11401) |
| `NOTES` | Attention mechanisms · Evaluation gaps (project HCI) · Functions should do one thing (sumber Clean Code, hal. 120) |
| `ACTIVITY` | Note added to AI Research · Reference saved to Databases · HCI project updated |
| `SESSIONS` | Sesi 30–60 menit **dengan `pagesRead` 40–81** pada 12–16 Nov dan 7–11 Des 2026 (streak 5 hari), total 715 menit di Desember |

  `coverId = null` untuk semua buku, sehingga tampil sebagai cover teks (`Covers.text`).
- [ ] **Step 5: Verifikasi** — `./gradlew assembleDebug`. Commit: `feat: add data models and dummy data`.

### Task 2.2: `MainActivity`

**Files:**
- Create: `app/src/main/java/com/example/libra/ui/main/MainActivity.java`
- Create: `app/src/main/res/layout/activity_main.xml`, `app/src/main/res/menu/bottom_navigation.xml`
- Create (sementara, diisi di task berikutnya): `ui/home/HomeFragment.java`, `ui/discover/DiscoverFragment.java`, `ui/mybooks/MyBooksFragment.java`, `ui/research/ResearchFragment.java`, `ui/profile/ProfileFragment.java` dan layout `fragment_home.xml`, `fragment_discover.xml`, `fragment_my_books.xml`, `fragment_research.xml`, `fragment_profile.xml` yang masing-masing hanya berisi judul.

- [ ] **Step 1: `activity_main.xml`** — `LinearLayout` vertikal (`fitsSystemWindows`, latar `?attr/colorBackground`, sesuai `04-home.png`): `FragmentContainerView` `fragment_container` (`layout_weight=1`); `View` tinggi 1 dp berlatar `@color/libra_graphite` (garis tipis di atas navigasi); `BottomNavigationView` `dock` (style `Widget.Libra.BottomNavigationView`, `app:menu="@menu/bottom_navigation"`).
- [ ] **Step 2: `bottom_navigation.xml`**:

```xml
<menu xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto">
    <item android:id="@+id/nav_home" android:icon="@drawable/ic_house" android:title="@string/nav_home" app:showAsAction="ifRoom" />
    <item android:id="@+id/nav_discover" android:icon="@drawable/ic_compass" android:title="@string/nav_discover" app:showAsAction="ifRoom" />
    <item android:id="@+id/nav_mybooks" android:icon="@drawable/ic_library" android:title="@string/nav_mybooks" app:showAsAction="ifRoom" />
    <item android:id="@+id/nav_research" android:icon="@drawable/ic_folder" android:title="@string/nav_research" app:showAsAction="ifRoom" />
    <item android:id="@+id/nav_profile" android:icon="@drawable/ic_user_round" android:title="@string/nav_profile" app:showAsAction="ifRoom" />
</menu>
```

- [ ] **Step 3: `MainActivity`**

```java
package com.example.libra.ui.main;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;
import com.example.libra.R;
import com.example.libra.ui.common.LibraActivity;
import com.example.libra.ui.discover.DiscoverFragment;
import com.example.libra.ui.home.HomeFragment;
import com.example.libra.ui.mybooks.MyBooksFragment;
import com.example.libra.ui.profile.ProfileFragment;
import com.example.libra.ui.research.ResearchFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayDeque;
import java.util.Deque;

/** Host 5 tab. Semua Fragment di-add sekali lalu di-show/hide agar scroll dan state tiap tab dipertahankan. */
public class MainActivity extends LibraActivity {
    public static final String EXTRA_TAB = "tab";
    public static final int TAB_HOME = 0, TAB_DISCOVER = 1, TAB_MY_BOOKS = 2, TAB_RESEARCH = 3, TAB_PROFILE = 4;
    private static final String STATE_TAB = "tab", STATE_HISTORY = "history";
    private static final String[] TAGS = {"home", "discover", "mybooks", "research", "profile"};

    private final Fragment[] tabs = new Fragment[TAGS.length];
    private final Deque<Integer> history = new ArrayDeque<>();   // tab yang ditinggalkan, untuk tombol back
    private BottomNavigationView dock;
    private int current = TAB_HOME;

    /** Membuka tab tertentu dari Activity lain. MainActivity yang sudah berjalan dipakai ulang. */
    public static Intent intent(Context context, int tab) {
        return new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_TAB, tab);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        dock = findViewById(R.id.dock);

        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction t = fm.beginTransaction();
        for (int i = 0; i < TAGS.length; i++) {
            Fragment f = fm.findFragmentByTag(TAGS[i]);
            if (f == null) {
                f = createTab(i);
                t.add(R.id.fragment_container, f, TAGS[i]);
            }
            tabs[i] = f;
        }
        t.commitNow();

        dock.setOnItemSelectedListener(item -> {
            select(item.getOrder(), true);
            return true;
        });
        // Spec §4.1: back mengikuti riwayat tab, bukan selalu ke Home.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (!history.isEmpty()) {
                    select(history.pollLast(), false);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
        if (savedInstanceState != null) {
            for (int tab : savedInstanceState.getIntArray(STATE_HISTORY, new int[0])) history.add(tab);
        }
        select(savedInstanceState == null ? getIntent().getIntExtra(EXTRA_TAB, TAB_HOME)
                : savedInstanceState.getInt(STATE_TAB), false);
    }

    private Fragment createTab(int index) {
        switch (index) {
            case TAB_DISCOVER: return new DiscoverFragment();
            case TAB_MY_BOOKS: return new MyBooksFragment();
            case TAB_RESEARCH: return new ResearchFragment();
            case TAB_PROFILE: return new ProfileFragment();
            default: return new HomeFragment();
        }
    }

    /**
     * Dipakai juga oleh Fragment di dalam Activity ini untuk pindah tab.
     * @param remember true bila perpindahan berasal dari pengguna — tab yang ditinggalkan masuk riwayat back
     */
    public void select(int index, boolean remember) {
        if (remember && index != current) history.add(current);
        current = index;
        dock.getMenu().getItem(index).setChecked(true);
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction t = fm.beginTransaction();
        for (int i = 0; i < tabs.length; i++) {
            if (i == index) {
                t.show(tabs[i]).setMaxLifecycle(tabs[i], Lifecycle.State.RESUMED);
            } else {
                t.hide(tabs[i]).setMaxLifecycle(tabs[i], Lifecycle.State.STARTED);
            }
        }
        t.commit();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        select(intent.getIntExtra(EXTRA_TAB, TAB_HOME), false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, current);
        outState.putIntArray(STATE_HISTORY, history.stream().mapToInt(Integer::intValue).toArray());
    }
}
```

- [ ] **Step 4: Verifikasi** — bandingkan dengan `04-home.png`: bar navigasi penuh dengan garis tipis, item aktif putih tanpa pil. Ketuk 5 tab; Home → Discover → Research lalu back dua kali (Discover, Home) dan sekali lagi (keluar); putar layar; scroll Home lalu pindah tab dan kembali (posisi tetap). Commit: `feat: add main navigation shell`.

### Task 2.3: Home

**Frame:** `04-home.png`, `04-home-empty.png`, `04-home-offline.png`.

**Files:**
- Create: `ui/home/HomeFragment.java`, `HomeViewModel.java`
- Create: `res/layout/fragment_home.xml`, `view_home_hero.xml`, `view_stat_strip.xml`

- [ ] **Step 1: Layout** — `fragment_home.xml`: `ScrollView` `state_content` berisi `LinearLayout` vertikal (margin horizontal `margin_screen`): baris header `text_brand` (Headline), `btn_notifications` (lingkaran putih 36 dp, `ic_bell`), `btn_avatar` (`TextView` lingkaran `libra_wine`, inisial, Label putih). Lalu `section_continue` (`view_section_header` "Continue Reading" + aksi `action_see_all`; wadah `hero_container`), `section_research` (header + `action_new_project`; `list_projects`; `cta_first_project`), `section_for_you` (header "For You" + `section_action_icon` refresh + `section_action` "Hide"; `recycler_for_you` horizontal; `cta_show_for_you`), `section_activity` (header "Reading Activity"; include `view_stat_strip`). Di luar ScrollView: `banner_offline` (include `view_offline_alert`, GONE), `state_loading` (include `view_home_skeleton`), `state_error`.
  `view_home_hero.xml` (dari frame): `hero_cover` (FrameLayout 120×180, ID cover standar), `hero_title` (H3, `textAllCaps`), `hero_author` (BodySmall muted), `hero_progress_text` (Label, `libra_ink`), `hero_progress` (`LinearProgressIndicator` 4 dp, track `libra_graphite`, progres `libra_rose`), `hero_continue` (`Widget.Libra.Button.Compact.Accent`).
  `view_stat_strip.xml`: kartu `bg_card` tinggi 69 dp, tiga sel sama lebar dipisah garis 1 dp `libra_line`: `stat_finished`, `stat_streak`, `stat_hours` (Headline putih) dan label Caption muted (`stat_finished_label` dkk., `textAllCaps`).
- [ ] **Step 2: `HomeViewModel`** — `LiveData<HomeUi>`. `HomeUi` berisi `readingEntry`, `projects`, `forYou`, `finished`, `streak`, `hours`, `pagesLeft`, `timeLeft`, `state` (`LOADING` / `CONTENT` / `ERROR`), `offline`. Data dari `DummyData` lewat callback; `timeLeft = ReadingStats.timeLeftText(Progress.remaining(current, total), ReadingStats.pagesPerMinute(sessions))`. `hideForYou()` dan `refreshForYou()` mengubah `forYou` (di fase ini menggeser urutan daftar).
- [ ] **Step 3: `HomeFragment`** — tiap section dirender mandiri (SDD §11): tanpa buku READING → `hero_container` menampilkan `view_empty_state` (`ill_empty`, "Your shelf is waiting", CTA "Discover books"); tanpa project → `cta_first_project`; For You GONE bila `recommendations` tersembunyi; `section_activity` GONE bila `streak == 0 && hours == 0 && finished == 0`. Teks progres: `timeLeft` kosong → "26% · 344 pages left", kalau tidak "26% · 4h 15m left". Carousel: `LinearLayoutManager` horizontal + `LinearSnapHelper`, item `item_book_carousel`.
- [ ] **Step 4: Verifikasi** — bandingkan dengan tiga screenshot; set `DummyData.failNext = true` sekali untuk melihat state error. Commit: `feat: add home screen with dummy data`.

## Milestone 3 — Discover, Book Detail, My Books, Reading Progress

### Task 3.1: Discover, Filter, dan Catalog

**Frame:** `05-discover-books.png`, `05-discover-academic.png`.

**Files:**
- Create: `ui/discover/DiscoverFragment.java`, `DiscoverViewModel.java`, `FilterSheet.java`, `CatalogSheet.java`
- Create: `ui/common/DiscoverAdapter.java`
- Create: `res/layout/fragment_discover.xml`, `sheet_discover_filter.xml`, `sheet_catalog.xml`

- [ ] **Step 1: Layout** — `fragment_discover.xml`: `LinearLayout` vertikal. Bar atas: `btn_catalog` (Ghost, "View catalog →") dan `segmented` (include `view_segmented`; "Books" / "Academic"). `FrameLayout` berisi `state_content` (`ScrollView` → `LinearLayout`: `text_heading` Display, `text_topics_label` Caption, `chip_group_topics` (`ChipGroup` membungkus), `text_results_label` Caption), `state_loading`, `state_empty`, `state_error`. Paling bawah: include `view_search_bar` (`btn_filter` tampak).
- [ ] **Step 2: `DiscoverAdapter`** — `RecyclerView.Adapter` dua view type: `Book` → `item_book_cover`, `Reference` → `item_paper`. Di `onBindViewHolder`, bila `position >= getItemCount() - 3` panggil `listener.onLoadMore()`. Listener: `onBookClick`, `onPaperClick`, `onSavePaper`.
- [ ] **Step 3: `DiscoverViewModel`** — cakupan Activity (`new ViewModelProvider(requireActivity()).get(...)`) karena Home juga mengaturnya (Task 4.6). State: `tab`, `query`, `topic` (`Option` terpilih), `filters`, `results`, `total`, `loading`, `error`. `submit(String query)` mencari (fase ini: `DummyData` dengan `contains`); `setTab`, `setTopic`, `applyFilters` mencari ulang. Layout manager: Books → `GridLayoutManager(2)`, Academic → `LinearLayoutManager`.
- [ ] **Step 4: Topik** — chip dibuat dari `Categories.BOOK_TOPICS` / `ACADEMIC_TOPICS`. Chip `featured` mendapat latar `libra_wine` dan teks putih (`chip.setChipBackgroundColor(...)`, `setChipTextColor(...)` saat dibuat). Memilih chip biasa menetapkan `topic`; chip `CROSS_TAB` memindah ke tab Academic dengan filter open access.
- [ ] **Step 5: `FilterSheet`** — `BottomSheetDialogFragment` meniru frame Light `Z7htG` dengan token Dark: judul "Filter" (Headline) + `btn_reset`. Tab Books: `input_author`, `spinner_language` (Any / English → `eng` / Indonesian → `ind`), `spinner_year` (**satu tahun**), `input_isbn`. Tab Academic: `input_author`, `input_year_from`, `input_year_to`, `input_doi`, `switch_open_access`. Tombol `btn_apply` (Primary, "Apply filters"). Hasil lewat `setFragmentResult("filters", bundle)`.
- [ ] **Step 6: `CatalogSheet`** — `BottomSheetDialogFragment` dengan judul "Browse catalog" dan `RecyclerView` dari `item_list_row` (lingkaran ikon disembunyikan) berisi `Categories.CATALOG`. Hasil lewat `setFragmentResult("catalog", bundle)` → `DiscoverViewModel.setSubject(...)`.
- [ ] **Step 7: Perilaku** — search bar: Enter atau `btn_search_submit` → `submit(query)`; `btn_filter` → `FilterSheet`; `btn_catalog` → `CatalogSheet`. Label hasil: "TRENDING BOOKS" (Books) atau "OPEN ACCESS · N RESULTS" (Academic).
- [ ] **Step 8: Verifikasi** — bandingkan dengan dua screenshot; submit "clean" → hasil dummy; "zzz" → empty state; pilih topik; buka filter dan katalog. Commit: `feat: add discover screen with dummy data`.

### Task 3.2: Book Detail dan StatusSheet

**Frame:** `06-book-detail.png`, `06-book-detail-status-sheet.png`.

**Files:**
- Create: `ui/discover/BookDetailActivity.java`, `BookDetailViewModel.java`, `StatusSheet.java`
- Create: `res/layout/activity_book_detail.xml`, `sheet_status.xml`

- [ ] **Step 1: Layout** — `FrameLayout` root. `ScrollView`: baris toolbar (`btn_back`, `btn_bookmark`, `btn_share` — `Widget.Libra.IconButton`); `FrameLayout` hero: `hero_glow` (View 360 dp, `bg_hero_glow`, tengah) + `book_cover` (144×216, ID cover standar); `text_title` (24 sp, `lora_bold`), `text_author` (Body, muted), `text_meta` (Caption), `chip_group_categories` (pill `bg_circle`), `text_section_about` (Title), `text_description` (Body), `text_source` (Caption). Baris bawah menempel: `btn_add_shelf` (Primary, weight 1) + `btn_open_source` (Circle 48 dp); lalu `btn_add_research` (Accent).
- [ ] **Step 2: `sheet_status.xml`** — latar `libra_charcoal`, sudut atas 24 dp: `sheet_title` "Add to shelf" (Headline), `sheet_subtitle` (Caption), `RadioGroup` tiga pilihan (`option_want`, `option_reading`, `option_finished`; masing-masing dua baris: judul Body 600 + keterangan Caption, dalam kotak `bg_tile`, `buttonTint` `libra_rose`), `btn_remove` (teks `libra_error`, GONE), `btn_confirm` (Primary). Hasil lewat `setFragmentResult("status", bundle)`.
- [ ] **Step 3: Perilaku** — membaca `EXTRA_BOOK`. Share memakai `Intent.ACTION_SEND`. Open Source memakai `Links.open`. Add to My Books dan bookmark membuka `StatusSheet`; Snackbar setelah Confirm (fase ini belum menyimpan).
- [ ] **Step 4: Verifikasi** — bandingkan dengan dua screenshot. Commit: `feat: add book detail screen`.

### Task 3.3: My Books

**Frame:** `07-my-books.png`.

**Files:**
- Create: `ui/mybooks/MyBooksFragment.java`, `MyBooksViewModel.java`
- Create: `res/layout/fragment_my_books.xml`

- [ ] **Step 1: Layout** — baris `text_title` (H1) + `btn_sort` (Ghost, `ic_chevron_down` + label); include `view_search_bar` (`btn_filter` GONE); `chip_group_status` (horizontal, satu pilihan: All / Want to Read / Reading / Finished); `FrameLayout` berisi `state_content` (`ScrollView` → `list_shelf`), `state_loading`, `state_empty`, `state_error`.
- [ ] **Step 2: `MyBooksViewModel`** — menyimpan `ShelfEntry` di memori: `filter(status)`, `search(query)`, `sort(option)`, `setStatus(id, status)`, `remove(id)`.
- [ ] **Step 3: `MyBooksFragment`** — daftar lewat `ListBinder` + `item_shelf_card`. Search menyaring saat mengetik. `btn_sort` → `PopupMenu` (`arrays.xml sort_options`). Tap kartu → `BookDetailActivity`; long-press → `StatusSheet`. Kosong → "Nothing here yet" + CTA "Add your first book".
- [ ] **Step 4: Verifikasi** — bandingkan dengan screenshot; ganti chip, cari, sort, ubah status. Commit: `feat: add my books screen`.

### Task 3.4: Reading Progress

**Frame:** `08-reading-progress.png`.

**Files:**
- Create: `ui/mybooks/ReadingProgressActivity.java`, `ReadingProgressViewModel.java`
- Create: `res/layout/activity_reading_progress.xml`

- [ ] **Step 1: Layout** — toolbar (`btn_back`, `text_toolbar_title` "Reading Progress"). Kartu banner `bg_card`: `banner_cover` (56×84), `chip_status`, `text_title` (17 sp bold), `text_author` (Caption muted), `text_percent` (Label 600, `libra_rose_text`). `progress_ring` (`CircularProgressIndicator` 180 dp, track `libra_graphite`, progres `libra_rose`, `indicatorSize`) dengan dua teks di tengah: `text_pages` ("120 / 320", Headline 26 sp) dan `text_pages_label` ("37.5% · 200 pages left", Caption). `field_current` + `input_current`, `field_total` + `input_total` (berdampingan). `text_session_label`, `chip_group_duration` (`duration_15`, `duration_30`, `duration_45`, `duration_60`). `text_reflection_label`, `field_reflection` + `input_reflection`. `btn_save` (Accent, "Save Progress").
- [ ] **Step 2: Perilaku** — membaca `EXTRA_ENTRY`. Persen, sisa halaman, dan ring dari `Progress`. Simpan menolak `total < 1` dan `current > total` dengan `TextInputLayout.setError`. Sukses → Snackbar "Progress saved" + `finish()`.
- [ ] **Step 3: Verifikasi** — isi 400 dari 320 → error; putar layar saat mengisi (nilai tetap). Commit: `feat: add reading progress screen`.

## Milestone 4 — Research, Reference, Notes, Profile

### Task 4.1: Research Workspace

**Frame:** `09-research-workspace.png`.

**Files:**
- Create: `ui/research/ResearchFragment.java`, `ResearchViewModel.java`
- Create: `res/layout/fragment_research.xml`, `sheet_activity.xml`

- [ ] **Step 1: Layout** — baris `text_title` (H1 "Research") + `btn_new_project` (`Widget.Libra.Button.Compact`, `ic_plus` + "+ New Project"); `text_summary` (Caption muted); `list_projects`; `cta_first_project`; header "Recent Activity" + `action_see_all`; `list_activity`; `state_loading`, `state_error`.
- [ ] **Step 2: Perilaku** — `ListBinder` untuk kartu project (garis aksen rose dan wine bergantian) dan aktivitas. `text_summary` dijumlahkan dari `refCount`/`noteCount`. Ketuk kartu → `ProjectDetailActivity`. "+ New Project" → `ProjectFormDialog` (Task 4.2). "See all" → `sheet_activity.xml` (daftar `item_list_row`, lingkaran ikon di-tint `libra_burgundy`).
- [ ] **Step 3: Verifikasi** — bandingkan dengan screenshot. Commit: `feat: add research workspace screen`.

### Task 4.2: Project Detail, form project, pilih project

**Frame:** `09-project-detail.png`.

**Files:**
- Create: `ui/research/ProjectDetailActivity.java`, `ProjectDetailViewModel.java`, `ProjectFormDialog.java`, `ProjectPickerSheet.java`
- Create: `res/layout/activity_project_detail.xml`, `dialog_project_form.xml`, `sheet_project_picker.xml`

- [ ] **Step 1: Layout** — toolbar (`btn_back`, `text_toolbar_title` "Project" di tengah, `btn_more` (`Widget.Libra.IconButton`, `ic_ellipsis`)). Kartu header `bg_tile` radius 16: `text_subject` (pill), `chip_status`, `text_title` (Headline), `text_description` (BodySmall muted), `project_progress` (`LinearProgressIndicator` rose), `text_progress` (Caption). `segmented` ("References" / "Notes"). Baris tombol: `btn_add_reference` (Ghost, `ic_plus`) dan `btn_write_note` (Compact Accent, `ic_pen_line`). `list_references` dan `text_notes_label` + `list_notes` di dalam `state_content`; `state_empty`.
- [ ] **Step 2: `ProjectFormDialog`** — `MaterialAlertDialogBuilder` dengan `dialog_project_form.xml`: `input_title`, `spinner_subject`, `input_description`. Judul kosong → error.
- [ ] **Step 3: `ProjectPickerSheet`** — daftar project dengan `CheckBox` + "New project…"; hasil `ArrayList<String>` ID lewat `setFragmentResult("projects", bundle)`.
- [ ] **Step 4: Perilaku** — `text_progress` = "62% · 8 of 13 papers · 2 notes this week" (reference `read` ÷ semua; note yang `updatedAt` tujuh hari terakhir). `btn_more` → `PopupMenu`: Edit, Mark done, Export bibliography, Delete (konfirmasi). `btn_add_reference` → `MainActivity.intent(TAB_DISCOVER)`; `btn_write_note` → `NoteEditorActivity`. Tap reference → `ReferenceDetailActivity`; tap note → `NoteEditorActivity`; long-press note → konfirmasi hapus.
- [ ] **Step 5: Verifikasi** — bandingkan dengan screenshot; buat project lewat form. Commit: `feat: add project detail screen`.

### Task 4.3: Reference Detail

**Frame:** tanpa screenshot — ikuti token SDD §8 dan urutan teks di bawah.

**Files:**
- Create: `ui/research/ReferenceDetailActivity.java`, `ReferenceDetailViewModel.java`
- Create: `res/layout/activity_reference_detail.xml`

- [ ] **Step 1: Layout** — toolbar (`btn_back`, judul "Reference" di tengah, `btn_share`). Kartu `bg_card`: `chip_open_access` (pill `libra_rose`, teks putih) dan `chip_pdf` (pill `bg_circle`); `text_title` (HeadlineSerif); `text_authors` (Caption muted); `text_published`, `text_publisher` (label Caption muted + nilai Label `libra_ink`); `text_doi` (pill `bg_circle`) + `btn_copy_doi` (`ic_copy`); "LINKED PROJECTS" + `chip_group_projects` + `btn_manage_projects` (Label "Manage"); "ABSTRACT" + `text_abstract` (BodySmall); `switch_read` (MaterialSwitch "Mark as read"). Tombol: `btn_open_source` (Ghost, `ic_external_link`, "Open source") dan `btn_copy_citation` (Primary). `text_footer` (Caption muted).
- [ ] **Step 2: Perilaku** — Copy DOI memakai `ClipboardManager` + Snackbar. Open Source membuka `pdfUrl`, jatuh ke `url`. `chip_group_projects` dari `projectIds`. `btn_manage_projects` → `ProjectPickerSheet`.
- [ ] **Step 3: Verifikasi** — semua tombol berfungsi. Commit: `feat: add reference detail screen`.

### Task 4.4: Notes Editor

**Frame:** tanpa screenshot — ikuti token SDD §8.

**Files:**
- Create: `ui/research/NoteEditorActivity.java`, `NoteEditorViewModel.java`
- Create: `ui/common/NoteFormatter.java`, `res/layout/activity_note_editor.xml`

- [ ] **Step 1: Layout** — baris atas: `btn_source` (pill `bg_circle`, `ic_book_open` rose, teks "Clean Code · p. 120") dan `btn_save` (`Widget.Libra.Button.Compact`). `input_title` (H2) + `btn_edit_title` (`ic_pencil_line`, `libra_slate`). Baris alat: `btn_bold`, `btn_italic`, `btn_list`, `btn_quote` (`ImageButton` 32 dp lingkaran `libra_charcoal` + garis; `btn_bold` berwarna rose) dan `text_word_count` (Caption muted). `input_body` (BodyLarge, `gravity` top). Kutipan: teks `libra_blush` dengan `lora_regular`.
- [ ] **Step 2: `NoteFormatter`**

```java
package com.example.libra.ui.common;

import android.content.Context;
import android.os.Build;
import android.text.Editable;
import android.text.Html;
import android.text.Spannable;
import android.text.Spanned;
import android.text.style.BulletSpan;
import android.text.style.QuoteSpan;
import android.text.style.StyleSpan;
import android.widget.EditText;
import androidx.core.content.ContextCompat;
import com.example.libra.R;
import java.util.function.Supplier;

/** Catatan disimpan sebagai HTML; gaya kaya memakai Span bawaan Android. Tidak ada tautan: tautan tidak bisa dibuka dari editor. */
public final class NoteFormatter {
    private NoteFormatter() {}

    public static String toHtml(Editable text) {
        return Html.toHtml(text, Html.TO_HTML_PARAGRAPH_LINES_CONCURRENT);
    }

    /** Html.fromHtml membuat QuoteSpan bawaan; ganti dengan garis rose ala Libra. */
    public static Spanned fromHtml(String html, Context context) {
        Spannable span = (Spannable) Html.fromHtml(html == null ? "" : html, Html.FROM_HTML_MODE_LEGACY);
        QuoteSpan styled = quoteSpan(context);
        for (QuoteSpan old : span.getSpans(0, span.length(), QuoteSpan.class)) {
            int start = span.getSpanStart(old), end = span.getSpanEnd(old);
            span.removeSpan(old);
            span.setSpan(styled, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return span;
    }

    /** Garis vertikal rose di kiri kutipan. */
    public static QuoteSpan quoteSpan(Context context) {
        int color = ContextCompat.getColor(context, R.color.libra_rose);
        float density = context.getResources().getDisplayMetrics().density;
        return Build.VERSION.SDK_INT >= 28
                ? new QuoteSpan(color, Math.round(3 * density), Math.round(12 * density))
                : new QuoteSpan(color);
    }

    public static int wordCount(CharSequence text) {
        String t = text == null ? "" : text.toString().trim();
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    /** Menyalakan/mematikan gaya pada teks yang dipilih. */
    public static void toggleStyle(Editable text, int typeface) {
        int start = Math.max(0, text.getSelectionStart()), end = Math.max(0, text.getSelectionEnd());
        if (start == end) return;
        for (StyleSpan span : text.getSpans(start, end, StyleSpan.class)) {
            if (span.getStyle() == typeface) {
                text.removeSpan(span);
                return;
            }
        }
        text.setSpan(new StyleSpan(typeface), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE);
    }

    /** Daftar butir, diterapkan per baris pada paragraf yang disentuh seleksi. */
    public static void toggleBullet(EditText body) {
        toggleParagraph(body, BulletSpan.class, BulletSpan::new);
    }

    /** Kutipan, diterapkan pada paragraf yang disentuh seleksi. */
    public static void toggleQuote(EditText body, Context context) {
        toggleParagraph(body, QuoteSpan.class, () -> quoteSpan(context));
    }

    private static <T> void toggleParagraph(EditText body, Class<T> type, Supplier<T> factory) {
        Editable text = body.getEditableText();
        int a = Math.max(0, Math.min(text.getSelectionStart(), text.getSelectionEnd()));
        int b = Math.max(0, Math.max(text.getSelectionStart(), text.getSelectionEnd()));
        while (a > 0 && text.charAt(a - 1) != '\n') a--;
        while (b < text.length() && text.charAt(b) != '\n') b++;
        T[] existing = text.getSpans(a, b, type);
        if (existing.length > 0) {
            for (T span : existing) text.removeSpan(span);
            return;
        }
        int offset = a;
        for (String line : text.subSequence(a, b).toString().split("\n", -1)) {
            if (!line.trim().isEmpty()) {
                text.setSpan(factory.get(), offset, offset + line.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            offset += line.length() + 1;
        }
    }
}
```

- [ ] **Step 3: Perilaku** — `btn_source` membuka dialog berisi reference project dan buku di rak, lalu nomor halaman opsional. Word count diperbarui lewat `TextWatcher`. Judul dan isi sama-sama kosong → tidak bisa simpan.
- [ ] **Step 4: Verifikasi** — buat note dengan tebal, daftar, kutipan; simpan; buka kembali (format tetap). Commit: `feat: add notes editor`.

### Task 4.5: Profile dan Settings

**Frame:** `11-profile.png`.

**Files:**
- Create: `ui/profile/ProfileFragment.java`, `ProfileViewModel.java`
- Create: `res/layout/fragment_profile.xml`, `sheet_edit_profile.xml`

- [ ] **Step 1: Layout** — `btn_avatar` (lingkaran 72 dp, cincin 2 dp `libra_rose`, latar `libra_wine`, inisial 24 sp bold); `text_name` (H2), `text_email` (Caption muted), `chip_group_interests`; `btn_edit_profile` (Circle `ic_pencil`). Tiga tile `bg_bento`: `stat_books`, `stat_projects`, `stat_notes` (24 sp bold) + label Caption muted **dua baris**. Kartu `bg_card_large` berisi baris (`item_list_row` dengan tinggi 52 dp): `row_notifications`, `row_reminders` (+ `switch_reminders`), `row_theme` (nilai "Mindful Dark", tanpa chevron), `row_privacy`, `row_about` (nilai versi), `row_sign_out` (ikon dan teks `libra_error`). **Baris Language tidak dibuat.**
- [ ] **Step 2: Perilaku** — statistik dari `DummyData`. `btn_edit_profile` → `sheet_edit_profile.xml` (`input_name`, `chip_group_interests`). Privacy Policy dan About → dialog teks statis (tentang: versi `BuildConfig.VERSION_NAME`, kredit font OFL, ikon Lucide ISC, data Open Library dan OpenAlex). Notifikasi dan pengingat belum berfungsi di plan ini (diisi di plan 3). Sign Out → konfirmasi → `LoginActivity`.
- [ ] **Step 3: Verifikasi** — bandingkan dengan screenshot. Commit: `feat: add profile and settings screen`.

### Task 4.6: Penyambungan navigasi

- [ ] **Step 1: Home** — `btn_avatar` → `select(TAB_PROFILE, true)`; `btn_notifications` → sheet aktivitas; `action_see_all` → tab My Books; `hero_continue` → `ReadingProgressActivity`; kartu project → `ProjectDetailActivity`; `action_new_project` dan `cta_first_project` → `ProjectFormDialog`; kartu For You → `BookDetailActivity`; CTA "Discover books" → tab Discover.
- [ ] **Step 2: Verifikasi menyeluruh** — dari Home semua layar terjangkau; back kembali ke layar sebelumnya; rotasi di setiap layar tidak menutup layar. `./gradlew assembleDebug && ./gradlew lintDebug`. Commit: `feat: wire navigation between screens`.

## Milestone 5 — Alur mulai

### Task 5.1: Welcome dan router

**Frame:** `01-splash.png`.

**Files:**
- Create: `ui/splash/SplashActivity.java`, `util/Prefs.java`, `res/layout/activity_splash.xml`
- Modify: `AndroidManifest.xml`

- [ ] **Step 1: Layout** — `text_brand` (34 sp bold), `text_tagline` ("An app for mindful reading & research", Body muted), `img_art` (`ill_splash`, 340 dp), `text_art_caption` ("Read, track, organize.", Label 600, rata kanan di bawah ilustrasi), `btn_start` (Primary "Start reading", di bawah).
- [ ] **Step 2: `Prefs`** — satu-satunya tempat yang menyentuh `SharedPreferences`:

```java
package com.example.libra.util;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class Prefs {
    private static final String ONBOARDING_DONE = "onboarding_done";
    private static final String PENDING_INTERESTS = "pending_interests";

    private final SharedPreferences sp;

    private Prefs(Context context) {
        sp = context.getApplicationContext().getSharedPreferences("libra_prefs", Context.MODE_PRIVATE);
    }

    public static Prefs get(Context context) { return new Prefs(context); }

    public boolean onboardingDone() { return sp.getBoolean(ONBOARDING_DONE, false); }

    public void setOnboardingDone() { sp.edit().putBoolean(ONBOARDING_DONE, true).apply(); }

    public List<String> pendingInterests() {
        return new ArrayList<>(sp.getStringSet(PENDING_INTERESTS, new HashSet<String>()));
    }

    public void setPendingInterests(List<String> interests) {
        sp.edit().putStringSet(PENDING_INTERESTS, new HashSet<>(interests)).apply();
    }
}
```

- [ ] **Step 3: Router** — `SplashActivity` memakai `Theme.Libra.Splash` dan `SplashScreen.installSplashActivity(this)`. Bila `Prefs.get(this).onboardingDone()` → langsung `MainActivity` dan `finish()`; kalau tidak → tampilkan Welcome. `btn_start` → `OnboardingActivity`, `finish()`. Pemeriksaan login ditambahkan di plan 3 (Task 2).
- [ ] **Step 4: Manifest** — `SplashActivity` menjadi `MAIN`/`LAUNCHER` dengan `android:exported="true"` dan `android:theme="@style/Theme.Libra.Splash"`; Activity lain tanpa `<intent-filter>`.
- [ ] **Step 5: Verifikasi** — bandingkan dengan screenshot; pembukaan pertama menampilkan Welcome, pembukaan berikutnya langsung ke Home; back di Home tidak kembali ke Welcome. Commit: `feat: add welcome screen and launch routing`.

### Task 5.2: Onboarding

**Frame:** `02-onboarding-discover.png` (halaman 2 dan 3 tanpa screenshot).

**Files:**
- Create: `ui/auth/OnboardingActivity.java`, `OnboardingPagerAdapter.java`
- Create: `res/layout/activity_onboarding.xml`, `item_onboarding_page.xml`

- [ ] **Step 1: Layout** — `activity_onboarding`: `pager` (ViewPager2) di bawah lapisan bar atas (`text_top_brand` "Libra", `btn_skip`) dan baris bawah (`dots` tiga `View` 6 dp) + `btn_next`. `item_onboarding_page`: `img_art` (`ill_onboarding_1` / `_2` / `_3`, 298 dp), `text_headline` (H1), `text_body` (Body muted).
- [ ] **Step 2: Perilaku** — tiga halaman sesuai spec §5.2: Discover More / Organize Better / Read With Purpose. Label `btn_next`: "Next" (halaman 1–2), "Get started" (halaman 3). `btn_next` dan `btn_skip` → `InterestsActivity`; `finish()`. Titik aktif berwarna rose.
- [ ] **Step 3: Verifikasi** — halaman 1 dibandingkan dengan screenshot; geser antar halaman. Commit: `feat: add onboarding`.

### Task 5.3: Interests

**Frame:** tanpa screenshot.

**Files:**
- Create: `ui/auth/InterestsActivity.java`, `res/layout/activity_interests.xml`

- [ ] **Step 1: Layout** — `text_top_brand`, `btn_skip`; `text_headline` "What do you like to read?", `text_body` "Pick a few topics and we'll tailor your recommendations."; `chip_group_interests` (8 chip dari `Categories.INTERESTS`; dipilih = putih); `text_count` "3 of 8 selected" (Caption muted); `btn_continue` (Primary).
- [ ] **Step 2: Perilaku** — minimal 1 minat untuk melanjutkan (tanpa pilihan → Snackbar). Continue → `Prefs.get(this).setPendingInterests(selected)` dan `setOnboardingDone()`, lalu `LoginActivity`; `finish()`.
- [ ] **Step 3: Verifikasi** — pilih 3 chip → hitungan mengikuti. Commit: `feat: add interests selection`.

### Task 5.4: Login dan Register

**Frame:** tanpa screenshot.

**Files:**
- Create: `ui/auth/LoginActivity.java`, `RegisterActivity.java`, `AuthErrors.java`
- Create: `res/layout/activity_login.xml`, `activity_register.xml`

- [ ] **Step 1: Layout Login** — `text_brand` (18 sp bold), `text_heading` (H1 "Welcome back"), `text_subheading` (Body muted); `field_email` + `input_email`, `field_password` + `input_password` + `btn_toggle_password` (`ic_eye` / `ic_eye_off`), `btn_forgot` (Label muted "Forgot password?"), `btn_sign_in` (Primary), `btn_to_register` (Body "New to Libra?" + Label putih "Create an account").
- [ ] **Step 2: Layout Register** — `field_name`, `field_email`, `field_password`, `field_confirm` (masing-masing dengan input; sandi dengan tombol mata), `check_terms`, `btn_create` (Primary), `btn_to_login`.
- [ ] **Step 3: `AuthErrors`** — memetakan `AuthValidator.Error` ke string: `REQUIRED` → "This field is required"; `EMAIL` → "Enter a valid email address"; `PASSWORD_SHORT` → "At least 8 characters"; `MISMATCH` → "Passwords do not match"; `TERMS` → "Please accept the terms to continue".
- [ ] **Step 4: Perilaku** — error per field ditampilkan dengan `TextInputLayout.setError`. Ikon mata mengubah `inputType`. Valid → (sementara) langsung `MainActivity` dengan `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`; plan 3 Task 2 menggantinya dengan panggilan `AuthRepository`.
- [ ] **Step 5: Verifikasi** — email "alex.morganlibra.app" → error di bawah field; sandi 7 karakter → error; tanpa centang → error. Commit: `feat: add login and register screens`.

## Pemeriksaan akhir plan 1b

- [ ] `./gradlew assembleDebug lintDebug` lulus tanpa error.
- [ ] Setiap frame yang punya screenshot di `docs/design/frames-dark/` dibandingkan dengan hasil implementasi.
- [ ] Alur lengkap: Welcome → Onboarding → Interests → Login → Home → setiap layar.
- [ ] Lanjutkan dengan plan 2: `docs/superpowers/plans/2026-12-12-libra-2-sumber-data.md`.
