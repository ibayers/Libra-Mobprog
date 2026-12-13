# Libra — Plan 2: Sumber Data — Open Library & OpenAlex

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Discover menampilkan buku dan artikel nyata lengkap dengan state loading/empty/error, dan Book Detail menampilkan deskripsi serta cover asli. Data user (rak baca, project, catatan) masih dummy.
**Architecture:** `data/api` (DTO + interface Retrofit), `data/repo` (`OpenLibraryRepository`, `OpenAlexRepository`), `logic` (query builder + mapper, ditulis dengan TDD). Kontrak endpoint ada di SDD §10.
**Tech Stack:** Retrofit 3.0.0 + Gson, Glide 5.0.10, JUnit 4.
**Desain:** Dark · Mindful OLED (SDD §8). **Prasyarat:** Plan 1a dan 1b selesai (`2026-12-13-libra-1a-fondasi-logika.md`, `2026-12-13-libra-1b-layar.md`). **Lanjutan:** `2026-12-12-libra-3-data-user-dan-polish.md`.

---

## Daftar task

| Task | Isi |
| --- | --- |
| 1 | Dependensi jaringan (Retrofit, Glide) |
| 2 | Kerangka API: `Page`, `Keys`, `Apis`, `Http`, `ApiException`, interface Retrofit, DTO |
| 3 | `BookQuery` (TDD) |
| 4 | `BookMapper` (TDD) |
| 5 | `PaperQuery` (TDD) |
| 6 | `PaperMapper` (TDD) |
| 7 | `OpenLibraryRepository`, `OpenAlexRepository` |
| 8 | Discover nyata |
| 9 | Book Detail nyata |

## Cara kerja plan ini

Aturan kerja, perintah verifikasi, dan acuan desain sama dengan plan 1a: **jangan mengandalkan pen.dev**; acuannya `docs/design/frames-dark/` dan token SDD §8. Ringkasnya: satu commit per task, `./gradlew testDebugUnitTest` untuk TDD, `./gradlew assembleDebug` untuk build.

**Prinsip:** setiap field respons API bisa hilang atau `null`. Semua penanganan nilai kosong hidup di `logic/` dan diuji; ViewModel dan repository tidak menulis `if (x == null)` sendiri.

**Estimasi kasar:** Task 1–2 1–2 jam · Task 3–6 (TDD) 4–5 jam · Task 7–9 4–6 jam.

## Task 1: Dependensi jaringan

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

- [ ] **Step 1: `libs.versions.toml`**:

```toml
[versions]
retrofit = "3.0.0"
glide = "5.0.10"

[libraries]
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
glide = { group = "com.github.bumptech.glide", name = "glide", version.ref = "glide" }
```

- [ ] **Step 2: `app/build.gradle.kts`**:

```kotlin
implementation(libs.retrofit)
implementation(libs.retrofit.converter.gson)
implementation(libs.glide)
```

- [ ] **Step 3: Manifest** — `<uses-permission android:name="android.permission.INTERNET" />`.
- [ ] **Step 4: Verifikasi** — `./gradlew assembleDebug` → `BUILD SUCCESSFUL`. Commit: `chore: add networking and image loading dependencies`.

## Task 2: Kerangka API

**Files:**
- Create: `app/src/main/java/com/example/libra/data/Page.java`, `Keys.java` (`Callback.java` sudah dibuat di plan 1b)
- Create: `app/src/main/java/com/example/libra/data/api/Apis.java`, `Http.java`, `ApiException.java`, `OpenLibraryApi.java`, `OpenAlexApi.java`
- Create: `app/src/main/java/com/example/libra/data/api/dto/OlSearch.java`, `OlDoc.java`, `OlWork.java`, `OaWorks.java`, `OaMeta.java`, `OaWork.java`, `Authorship.java`, `Author.java`, `PrimaryLocation.java`, `Source.java`, `OpenAccess.java`, `Biblio.java`

- [ ] **Step 1: Tipe hasil bersama** — `Callback<T>` sudah ada dari plan 1b; tambah dua tipe ini:

```java
package com.example.libra.data;

import java.util.List;

/** Satu halaman hasil: item + jumlah total dari sumber. */
public final class Page<T> {
    public final List<T> items;
    public final long total;

    public Page(List<T> items, long total) {
        this.items = items;
        this.total = total;
    }
}
```

```java
package com.example.libra.data;

public final class Keys {
    private Keys() {}

    /** ID dokumen Firestore dari beberapa bagian; aman karena hanya berisi huruf, angka, dan "_". */
    public static String of(String... parts) {
        return String.join("_", parts).replaceAll("[^A-Za-z0-9]+", "_");
    }
}
```

- [ ] **Step 2: Panggilan HTTP** — tiga file di `data/api/`:

```java
package com.example.libra.data.api;

/** Respons HTTP tidak sukses (4xx / 5xx). */
public final class ApiException extends Exception {
    public final int code;

    public ApiException(int code) {
        super("HTTP " + code);
        this.code = code;
    }

    /** Kuota habis atau akses ditolak — bukan kesalahan pengguna. */
    public boolean isQuota() { return code == 403 || code == 429; }
}
```

```java
package com.example.libra.data.api;

import com.example.libra.data.Callback;
import java.io.IOException;
import retrofit2.Response;

/** Satu jalur untuk semua panggilan Retrofit: respons sukses → Callback, selain itu → Exception. */
public final class Http {
    private Http() {}

    public static <T> void call(retrofit2.Call<T> call, final Callback<T> callback) {
        call.enqueue(new retrofit2.Callback<T>() {
            @Override public void onResponse(retrofit2.Call<T> c, Response<T> response) {
                if (response.isSuccessful() && response.body() != null) callback.onResult(response.body(), null);
                else callback.onResult(null, new ApiException(response.code()));
            }

            @Override public void onFailure(retrofit2.Call<T> c, Throwable t) {
                callback.onResult(null, t instanceof Exception ? (Exception) t : new IOException(t));
            }
        });
    }
}
```

```java
package com.example.libra.data.api;

import android.os.SystemClock;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Instance Retrofit dibuat sekali per sumber. */
public final class Apis {
    private static OpenLibraryApi openLibrary;
    private static OpenAlexApi openAlex;

    private Apis() {}

    public static synchronized OpenLibraryApi openLibrary() {
        if (openLibrary == null) openLibrary = build("https://openlibrary.org/", true).create(OpenLibraryApi.class);
        return openLibrary;
    }

    public static synchronized OpenAlexApi openAlex() {
        if (openAlex == null) openAlex = build("https://api.openalex.org/", false).create(OpenAlexApi.class);
        return openAlex;
    }

    /**
     * Antrean Open Library: satu permintaan berjalan dan jarak antarpermintaan >= 1 detik —
     * batas laju resmi untuk klien tanpa email kontak. Interceptor berjalan di thread OkHttp, bukan thread utama.
     */
    private static final class Throttle implements Interceptor {
        private long lastRequestAt;

        @Override public Response intercept(Chain chain) throws IOException {
            synchronized (this) {
                long wait = 1000 - (SystemClock.elapsedRealtime() - lastRequestAt);
                if (wait > 0) SystemClock.sleep(wait);
                lastRequestAt = SystemClock.elapsedRealtime();
            }
            return chain.proceed(chain.request());
        }
    }

    private static Retrofit build(String baseUrl, boolean throttled) {
        // Open Library meminta klien menyebutkan dirinya di User-Agent. Tanpa data pribadi.
        OkHttpClient.Builder client = new OkHttpClient.Builder()
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("User-Agent", "Libra/1.0 (Android; personal reading tracker)").build()));
        if (throttled) client.addInterceptor(new Throttle());
        return new Retrofit.Builder().baseUrl(baseUrl).client(client.build())
                .addConverterFactory(GsonConverterFactory.create()).build();
    }
}
```

- [ ] **Step 3: Interface Retrofit**

```java
package com.example.libra.data.api;

import com.example.libra.data.api.dto.OlSearch;
import com.example.libra.data.api.dto.OlWork;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

public interface OpenLibraryApi {
    @GET("search.json")
    Call<OlSearch> search(@QueryMap Map<String, String> params);

    /** GET works/OL17618370W.json — dua segmen agar "/" tidak di-encode. */
    @GET("{type}/{id}.json")
    Call<OlWork> work(@Path("type") String type, @Path("id") String id);
}
```

```java
package com.example.libra.data.api;

import com.example.libra.data.api.dto.OaWorks;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.QueryMap;

public interface OpenAlexApi {
    @GET("works")
    Call<OaWorks> works(@QueryMap Map<String, String> params);
}
```

- [ ] **Step 4: DTO Open Library** — `OlSearch`, `OlDoc`, `OlWork`; nama field mengikuti JSON lewat `@SerializedName`:

```java
package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class OlSearch {
    public int numFound;
    public List<OlDoc> docs;
}
```

```java
package com.example.libra.data.api.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** Satu dokumen dari search.json. Semua field boleh null. */
public class OlDoc {
    public String key;
    public String title;
    @SerializedName("author_name") public List<String> authorName;
    @SerializedName("first_publish_year") public Integer firstPublishYear;
    public List<String> publisher;
    public List<String> isbn;
    @SerializedName("cover_i") public Long coverI;
    @SerializedName("number_of_pages_median") public Integer numberOfPagesMedian;
    public List<String> subject;
}
```

```java
package com.example.libra.data.api.dto;

/** description berupa String atau {type, value}. */
public class OlWork {
    public String title;
    public Object description;
}
```

- [ ] **Step 5: DTO OpenAlex** — satu class per file, semua di package `com.example.libra.data.api.dto`:

```java
public class OaWorks { public OaMeta meta; public List<OaWork> results; }
public class OaMeta { public long count; }

public class OaWork {
    public String id;
    public String doi;
    public String title;
    @SerializedName("display_name") public String displayName;
    @SerializedName("publication_year") public Integer publicationYear;
    public String type;
    public List<Authorship> authorships;
    @SerializedName("primary_location") public PrimaryLocation primaryLocation;
    @SerializedName("open_access") public OpenAccess openAccess;
    public Biblio biblio;
    @SerializedName("cited_by_count") public Long citedBy;
    @SerializedName("abstract_inverted_index") public Map<String, List<Integer>> abstractInvertedIndex;
}

public class Authorship { public Author author; }
public class Author { @SerializedName("display_name") public String displayName; }

public class PrimaryLocation {
    @SerializedName("landing_page_url") public String landingPageUrl;
    @SerializedName("pdf_url") public String pdfUrl;
    public Source source;
}

public class Source { @SerializedName("display_name") public String displayName; }

public class OpenAccess {
    @SerializedName("is_oa") public Boolean isOa;
    @SerializedName("oa_url") public String oaUrl;
}

public class Biblio {
    public String volume;
    public String issue;
    @SerializedName("first_page") public String firstPage;
    @SerializedName("last_page") public String lastPage;
}
```

- [ ] **Step 6: Verifikasi** — `./gradlew assembleDebug`. Commit: `feat: add API client skeleton`.

## Task 3: `BookQuery`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/BookQuery.java`
- Test: `app/src/test/java/com/example/libra/logic/BookQueryTest.java`

- [ ] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Map;
import org.junit.Test;

public class BookQueryTest {
    @Test public void emptyFiltersAreOmittedAndPageStartsAtOne() {
        Map<String, String> p = BookQuery.build("", null, "  ", null, "", 0);

        assertEquals("20", p.get("limit"));
        assertEquals("1", p.get("page"));
        assertFalse(p.containsKey("q"));
        assertFalse(p.containsKey("author"));
        assertTrue(p.containsKey("fields"));
    }

    @Test public void filledFiltersAreTrimmed() {
        Map<String, String> p = BookQuery.build(" clean code ", "technology", "martin", "eng", "9780132350884", 3);

        assertEquals("clean code", p.get("q"));
        assertEquals("technology", p.get("subject"));
        assertEquals("martin", p.get("author"));
        assertEquals("eng", p.get("language"));
        assertEquals("9780132350884", p.get("isbn"));
        assertEquals("3", p.get("page"));
    }
}
```

- [ ] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.BookQueryTest"`. Expected: FAIL — `cannot find symbol: class BookQuery`.
- [ ] **Step 3: Implementasi minimal**

```java
package com.example.libra.logic;

import java.util.LinkedHashMap;
import java.util.Map;

/** Parameter search.json Open Library. Nilai kosong atau null dilewati. */
public final class BookQuery {
    private static final String FIELDS =
            "key,title,author_name,first_publish_year,publisher,isbn,cover_i,number_of_pages_median,subject";

    private BookQuery() {}

    public static Map<String, String> build(String q, String subject, String author, String language,
                                            String isbn, int page) {
        Map<String, String> p = new LinkedHashMap<>();
        put(p, "q", q);
        put(p, "subject", subject);
        put(p, "author", author);
        put(p, "language", language);
        put(p, "isbn", isbn);
        p.put("limit", "20");
        p.put("page", String.valueOf(Math.max(1, page)));
        p.put("fields", FIELDS);
        return p;
    }

    private static void put(Map<String, String> p, String name, String value) {
        if (value != null && !value.trim().isEmpty()) p.put(name, value.trim());
    }
}
```

- [ ] **Step 4: Jalankan** — Expected: PASS (2 test).
- [ ] **Step 5: Commit** — `git commit -am "feat: add Open Library query builder"`.

## Task 4: `BookMapper`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/BookMapper.java`
- Test: `app/src/test/java/com/example/libra/logic/BookMapperTest.java`

- [ ] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.model.Book;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class BookMapperTest {
    @Test public void mapsEveryFieldAndPicksFirstPublisherAndIsbn13() {
        OlDoc d = doc("/works/OL1W", "Clean Code");
        d.authorName = Arrays.asList("Robert C. Martin");
        d.firstPublishYear = 2008;
        d.publisher = Arrays.asList("Pearson", "Prentice Hall");
        d.isbn = Arrays.asList("0132350882", "9780132350884");
        d.coverI = 8065615L;
        d.numberOfPagesMedian = 464;
        d.subject = Arrays.asList("Computer software", "Reliability");

        Book b = BookMapper.fromDoc(d);

        assertEquals("openlibrary", b.source);
        assertEquals("/works/OL1W", b.sourceId);
        assertEquals("Clean Code", b.title);
        assertEquals("Robert C. Martin", b.authors.get(0));
        assertEquals(Integer.valueOf(2008), b.year);
        assertEquals("Pearson", b.publisher);
        assertEquals("9780132350884", b.isbn13);
        assertEquals(464, b.pageCount);
        assertEquals(Arrays.asList("Computer software", "Reliability"), b.categories);
        assertEquals("https://covers.openlibrary.org/b/id/8065615-M.jpg", BookMapper.coverUrl(b.coverId, 'M'));
        assertEquals("https://openlibrary.org/works/OL1W", BookMapper.sourceUrl(b));
    }

    @Test public void toleratesMissingFields() {
        Book b = BookMapper.fromDoc(doc("/works/OL2W", "Sparse"));

        assertTrue(b.authors.isEmpty());
        assertEquals("", b.publisher);
        assertEquals("", b.isbn13);
        assertEquals(0, b.pageCount);
        assertNull(b.coverId);
        assertNull(BookMapper.coverUrl(null, 'M'));
    }

    @Test public void dedupeKeepsFirstOfSameTitleAndAuthorAndDropsUntitled() {
        Book a = BookMapper.fromDoc(doc("/works/OLA", "Clean Code"));
        a.authors = Arrays.asList("Robert C. Martin");
        Book again = BookMapper.fromDoc(doc("/works/OLB", "clean code"));
        again.authors = Arrays.asList("robert c. martin");
        Book untitled = BookMapper.fromDoc(doc("/works/OLC", null));
        Book other = BookMapper.fromDoc(doc("/works/OLD", "Clean Architecture"));

        List<Book> out = BookMapper.dedupe(Arrays.asList(a, again, untitled, other));

        assertEquals(Arrays.asList("/works/OLA", "/works/OLD"), sourceIds(out));
    }

    @Test public void keyIsSafeAsFirestoreDocumentId() {
        Book b = BookMapper.fromDoc(doc("/works/OL17618370W", "x"));

        assertEquals("openlibrary_works_OL17618370W", BookMapper.key(b));
    }

    @Test public void descriptionAcceptsStringObjectOrNull() {
        Map<String, Object> wrapped = new HashMap<>();
        wrapped.put("type", "/type/text");
        wrapped.put("value", "A handbook of agile software craftsmanship.");

        assertEquals("Plain", BookMapper.descriptionText("Plain"));
        assertEquals("A handbook of agile software craftsmanship.", BookMapper.descriptionText(wrapped));
        assertEquals("", BookMapper.descriptionText(null));
    }

    private static OlDoc doc(String key, String title) {
        OlDoc d = new OlDoc();
        d.key = key;
        d.title = title;
        return d;
    }

    private static List<String> sourceIds(List<Book> books) {
        List<String> out = new ArrayList<>();
        for (Book b : books) out.add(b.sourceId);
        return out;
    }
}
```

- [ ] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.BookMapperTest"`. Expected: FAIL — `cannot find symbol`.
- [ ] **Step 3: Implementasi minimal**

```java
package com.example.libra.logic;

import com.example.libra.data.Keys;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.model.Book;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Open Library → Book. Setiap field respons dianggap bisa hilang. */
public final class BookMapper {
    public static final String SOURCE = "openlibrary";

    private BookMapper() {}

    public static Book fromDoc(OlDoc d) {
        Book b = new Book();
        b.source = SOURCE;
        b.sourceId = text(d.key);
        b.title = text(d.title).trim();
        b.authors = d.authorName == null ? new ArrayList<String>() : new ArrayList<>(d.authorName);
        b.year = d.firstPublishYear;
        b.publisher = first(d.publisher);
        b.isbn13 = firstIsbn13(d.isbn);
        b.pageCount = d.numberOfPagesMedian == null ? 0 : Math.max(0, d.numberOfPagesMedian);
        b.coverId = d.coverI;
        b.categories = new ArrayList<>();
        if (d.subject != null) {
            for (int i = 0; i < Math.min(3, d.subject.size()); i++) {
                if (d.subject.get(i) != null) b.categories.add(d.subject.get(i));
            }
        }
        return b;
    }

    /** Membuang judul kosong dan menggabungkan hasil dengan judul + penulis pertama yang sama. */
    public static List<Book> dedupe(List<Book> books) {
        List<Book> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Book b : books) {
            String author = b.authors.isEmpty() || b.authors.get(0) == null ? "" : b.authors.get(0);
            if (b.title.isEmpty() || !seen.add(norm(b.title) + "|" + norm(author))) continue;
            out.add(b);
        }
        return out;
    }

    /** Kunci dokumen Firestore; aman karena tanpa "/". */
    public static String key(Book b) { return Keys.of(b.source, b.sourceId); }

    public static String sourceUrl(Book b) { return "https://openlibrary.org" + b.sourceId; }

    /** Ukuran 'M' untuk daftar, 'L' untuk detail. Null bila tidak ada cover. */
    public static String coverUrl(Long coverId, char size) {
        return coverId == null ? null : "https://covers.openlibrary.org/b/id/" + coverId + "-" + size + ".jpg";
    }

    /** description di works/{id}.json bisa String, {type, value}, atau tidak ada. */
    public static String descriptionText(Object description) {
        if (description instanceof String) return (String) description;
        if (description instanceof Map) {
            Object value = ((Map<?, ?>) description).get("value");
            return value == null ? "" : value.toString();
        }
        return "";
    }

    private static String firstIsbn13(List<String> isbns) {
        if (isbns != null) {
            for (String isbn : isbns) {
                if (isbn != null && isbn.length() == 13) return isbn;
            }
        }
        return "";
    }

    private static String first(List<String> values) {
        return values == null || values.isEmpty() || values.get(0) == null ? "" : values.get(0);
    }

    private static String text(String s) { return s == null ? "" : s; }

    private static String norm(String s) { return s.trim().toLowerCase(Locale.ROOT); }
}
```

- [ ] **Step 4: Jalankan** — Expected: PASS (5 test).
- [ ] **Step 5: Commit** — `git commit -am "feat: add Open Library book mapper"`.

## Task 5: `PaperQuery`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/PaperQuery.java`, `PaperMapper.java`
- Test: `app/src/test/java/com/example/libra/logic/PaperQueryTest.java`

- [ ] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import java.util.Map;
import org.junit.Test;

public class PaperQueryTest {
    @Test public void emptyInputHasNoFilterAndPageStartsAtOne() {
        Map<String, String> p = PaperQuery.build("  ", null, 0, 0, "", false, "", 0);

        assertFalse(p.containsKey("filter"));
        assertEquals("20", p.get("per-page"));
        assertEquals("1", p.get("page"));
    }

    @Test public void everyFilterIsJoinedWithComma() {
        Map<String, String> p = PaperQuery.build("attention", "jasper fforde", 2015, 2020,
                "https://doi.org/10.1/abc", true, "primary_topic.field.id:17", 3);

        assertEquals("title_and_abstract.search:attention,raw_author_name.search:\"jasper fforde\","
                + "from_publication_date:2015-01-01,to_publication_date:2020-12-31,doi:10.1/abc,"
                + "is_oa:true,primary_topic.field.id:17", p.get("filter"));
        assertEquals("3", p.get("page"));
    }

    @Test public void commasInTheQueryCannotSplitFilters() {
        Map<String, String> p = PaperQuery.build("vision, transformers", "", 0, 0, "", false, "", 1);

        assertEquals("title_and_abstract.search:vision  transformers", p.get("filter"));
    }

    @Test public void trendingIsOpenAccessSortedByCitations() {
        Map<String, String> p = PaperQuery.trending(2026, 1);

        assertEquals("is_oa:true,from_publication_date:2026-01-01", p.get("filter"));
        assertEquals("cited_by_count:desc", p.get("sort"));
    }
}
```

- [ ] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.PaperQueryTest"`. Expected: FAIL — `cannot find symbol`.
- [ ] **Step 3: Tulis `PaperMapper.doiPlain` dulu** (dipakai `PaperQuery`; sisanya di Task 6)

```java
package com.example.libra.logic;

public final class PaperMapper {
    public static final String SOURCE = "openalex";

    private PaperMapper() {}

    /** "https://doi.org/10.48550/arXiv.1706.03762" → "10.48550/arXiv.1706.03762". */
    static String doiPlain(String doiUrl) {
        if (doiUrl == null) return "";
        return doiUrl.trim().replaceFirst("^(?i)https?://(dx\\.)?doi\\.org/", "");
    }
}
```

- [ ] **Step 4: Implementasi minimal `PaperQuery`**

```java
package com.example.libra.logic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parameter /works OpenAlex. Nilai kosong dilewati; filter digabung dengan koma (AND). */
public final class PaperQuery {
    private static final String SELECT = "id,doi,title,display_name,publication_year,type,authorships,"
            + "primary_location,open_access,biblio,cited_by_count,abstract_inverted_index";

    private PaperQuery() {}

    /** @param topicFilter filter siap pakai dari Categories.ACADEMIC_FILTERS, mis. "primary_topic.field.id:17". */
    public static Map<String, String> build(String q, String author, int yearFrom, int yearTo, String doi,
                                            boolean oaOnly, String topicFilter, int page) {
        List<String> filters = new ArrayList<>();
        if (notBlank(q)) filters.add("title_and_abstract.search:" + q.trim().replace(',', ' '));
        if (notBlank(author)) filters.add("raw_author_name.search:\"" + author.trim().replace('"', ' ') + "\"");
        if (yearFrom > 0) filters.add("from_publication_date:" + yearFrom + "-01-01");
        if (yearTo > 0) filters.add("to_publication_date:" + yearTo + "-12-31");
        if (notBlank(doi)) filters.add("doi:" + PaperMapper.doiPlain(doi));
        if (oaOnly) filters.add("is_oa:true");
        if (notBlank(topicFilter)) filters.add(topicFilter);

        Map<String, String> p = new LinkedHashMap<>();
        if (!filters.isEmpty()) p.put("filter", String.join(",", filters));
        p.put("per-page", "20");
        p.put("page", String.valueOf(Math.max(1, page)));
        p.put("select", SELECT);
        return p;
    }

    /** Daftar awal tab Academic Works: artikel open access tahun ini, paling banyak dikutip. */
    public static Map<String, String> trending(int year, int page) {
        Map<String, String> p = build("", "", 0, 0, "", true, "from_publication_date:" + year + "-01-01", page);
        p.put("sort", "cited_by_count:desc");
        return p;
    }

    private static boolean notBlank(String s) { return s != null && !s.trim().isEmpty(); }
}
```

- [ ] **Step 5: Jalankan** — Expected: PASS (4 test).
- [ ] **Step 6: Commit** — `git commit -am "feat: add OpenAlex query builder"`.

## Task 6: `PaperMapper`

**Files:**
- Modify: `app/src/main/java/com/example/libra/logic/PaperMapper.java`
- Test: `app/src/test/java/com/example/libra/logic/PaperMapperTest.java`

- [ ] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.example.libra.data.api.dto.Author;
import com.example.libra.data.api.dto.Authorship;
import com.example.libra.data.api.dto.OaWork;
import com.example.libra.data.api.dto.OpenAccess;
import com.example.libra.data.model.Reference;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class PaperMapperTest {
    @Test public void rebuildsAbstractFromInvertedIndex() {
        Map<String, List<Integer>> inverted = new HashMap<>();
        inverted.put("Neural", Arrays.asList(4, 0));
        inverted.put("networks", Arrays.asList(1));
        inverted.put("rock", Arrays.asList(2, 3));

        assertEquals("Neural networks rock rock Neural", PaperMapper.abstractText(inverted));
        assertEquals("", PaperMapper.abstractText(null));
    }

    @Test public void stripsDoiPrefix() {
        assertEquals("10.48550/arXiv.1706.03762", PaperMapper.doiPlain("https://doi.org/10.48550/arXiv.1706.03762"));
        assertEquals("10.1/abc", PaperMapper.doiPlain("https://dx.doi.org/10.1/abc"));
        assertEquals("", PaperMapper.doiPlain(null));
    }

    @Test public void mapsWorkAndFallsBackToTitleWhenDisplayNameIsNull() {
        OaWork w = new OaWork();
        w.id = "https://openalex.org/W2754993879";
        w.displayName = null;
        w.title = "Attention Is All You Need";
        w.publicationYear = 2017;
        w.citedBy = 94212L;
        Authorship a = new Authorship();
        a.author = new Author();
        a.author.displayName = "Ashish Vaswani";
        w.authorships = Arrays.asList(a, a, a, a);
        w.openAccess = new OpenAccess();
        w.openAccess.isOa = true;

        Reference r = PaperMapper.fromWork(w);

        assertEquals("W2754993879", r.sourceId);
        assertEquals("Attention Is All You Need", r.title);
        assertEquals(Integer.valueOf(2017), r.year);
        assertTrue(r.openAccess);
        assertEquals(94212L, r.citedBy);
        assertEquals("Ashish Vaswani, Ashish Vaswani, Ashish Vaswani, et al.", PaperMapper.authorsText(r.authors));
    }

    @Test public void emptyWorkMapsToSafeDefaults() {
        Reference r = PaperMapper.fromWork(new OaWork());

        assertEquals("", r.title);
        assertEquals("", r.publisher);
        assertTrue(r.authors.isEmpty());
        assertFalse(r.openAccess);
    }
}
```

- [ ] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.PaperMapperTest"`. Expected: FAIL — `cannot find symbol: method abstractText`.
- [ ] **Step 3: Lengkapi `PaperMapper`** — ganti isi file:

```java
package com.example.libra.logic;

import com.example.libra.data.api.dto.Authorship;
import com.example.libra.data.api.dto.OaWork;
import com.example.libra.data.model.Reference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/** OpenAlex → Reference. Judul bisa null di OpenAlex; works tanpa judul dibuang repository. */
public final class PaperMapper {
    public static final String SOURCE = "openalex";

    private PaperMapper() {}

    public static Reference fromWork(OaWork w) {
        Reference r = new Reference();
        r.type = "PAPER";
        r.source = SOURCE;
        r.sourceId = w.id == null ? "" : w.id.substring(w.id.lastIndexOf('/') + 1);
        r.title = w.displayName != null ? w.displayName : orEmpty(w.title);
        r.authors = authorNames(w.authorships);
        r.year = w.publicationYear;
        r.publisher = w.primaryLocation == null || w.primaryLocation.source == null
                ? "" : orEmpty(w.primaryLocation.source.displayName);
        r.doi = doiPlain(w.doi);
        r.url = w.primaryLocation == null ? "" : orEmpty(w.primaryLocation.landingPageUrl);
        r.pdfUrl = w.primaryLocation == null ? "" : orEmpty(w.primaryLocation.pdfUrl);
        r.openAccess = w.openAccess != null && Boolean.TRUE.equals(w.openAccess.isOa);
        r.abstractText = abstractText(w.abstractInvertedIndex);
        r.citedBy = w.citedBy == null ? 0 : w.citedBy;
        r.projectIds = new ArrayList<>();
        return r;
    }

    /** OpenAlex menyimpan abstrak sebagai peta kata → posisi. Susun ulang menjadi kalimat. */
    static String abstractText(Map<String, List<Integer>> inverted) {
        if (inverted == null || inverted.isEmpty()) return "";
        TreeMap<Integer, String> ordered = new TreeMap<>();
        for (Map.Entry<String, List<Integer>> e : inverted.entrySet()) {
            if (e.getValue() == null) continue;
            for (Integer position : e.getValue()) {
                if (position != null) ordered.put(position, e.getKey());
            }
        }
        return String.join(" ", ordered.values());
    }

    /** "https://doi.org/10.48550/arXiv.1706.03762" → "10.48550/arXiv.1706.03762". */
    static String doiPlain(String doiUrl) {
        if (doiUrl == null) return "";
        return doiUrl.trim().replaceFirst("^(?i)https?://(dx\\.)?doi\\.org/", "");
    }

    /** "Vaswani, A., Shazeer, N., Parmar, N., et al." — maksimal tiga nama. */
    public static String authorsText(List<String> names) {
        if (names == null || names.isEmpty()) return "Unknown author";
        StringJoiner joiner = new StringJoiner(", ");
        for (int i = 0; i < Math.min(3, names.size()); i++) joiner.add(names.get(i));
        return names.size() > 3 ? joiner + ", et al." : joiner.toString();
    }

    private static List<String> authorNames(List<Authorship> authorships) {
        List<String> names = new ArrayList<>();
        if (authorships != null) {
            for (Authorship a : authorships) {
                if (a != null && a.author != null && a.author.displayName != null) names.add(a.author.displayName);
            }
        }
        return names;
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }
}
```

- [ ] **Step 4: Jalankan** — Expected: PASS (4 test).
- [ ] **Step 5: Commit** — `git commit -am "feat: add OpenAlex paper mapper"`.

## Task 7: Repository sumber

**Files:**
- Create: `app/src/main/java/com/example/libra/data/repo/OpenLibraryRepository.java`, `OpenAlexRepository.java`

- [ ] **Step 1: `OpenLibraryRepository`**

```java
package com.example.libra.data.repo;

import com.example.libra.data.Callback;
import com.example.libra.data.Page;
import com.example.libra.data.api.Apis;
import com.example.libra.data.api.Http;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.api.dto.OlSearch;
import com.example.libra.data.api.dto.OlWork;
import com.example.libra.data.model.Book;
import com.example.libra.logic.BookMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OpenLibraryRepository {
    public void search(Map<String, String> params, final Callback<Page<Book>> callback) {
        Http.call(Apis.openLibrary().search(params), new Callback<OlSearch>() {
            @Override public void onResult(OlSearch body, Exception error) {
                if (error != null) { callback.onResult(null, error); return; }
                List<Book> books = new ArrayList<>();
                if (body.docs != null) {
                    for (OlDoc d : body.docs) {
                        if (d != null) books.add(BookMapper.fromDoc(d));
                    }
                }
                callback.onResult(new Page<>(BookMapper.dedupe(books), body.numFound), null);
            }
        });
    }

    /** Deskripsi buku; string kosong bila tidak tersedia atau gagal (deskripsi bukan data penting). */
    public void description(Book book, final Callback<String> callback) {
        String id = book.sourceId.substring(book.sourceId.lastIndexOf('/') + 1);  // "/works/OL1W" → "OL1W"
        Http.call(Apis.openLibrary().work("works", id), new Callback<OlWork>() {
            @Override public void onResult(OlWork body, Exception error) {
                callback.onResult(error != null ? "" : BookMapper.descriptionText(body.description), null);
            }
        });
    }
}
```

- [ ] **Step 2: `OpenAlexRepository`**

```java
package com.example.libra.data.repo;

import com.example.libra.data.Callback;
import com.example.libra.data.Page;
import com.example.libra.data.api.Apis;
import com.example.libra.data.api.Http;
import com.example.libra.data.api.dto.OaWorks;
import com.example.libra.data.api.dto.OaWork;
import com.example.libra.data.model.Reference;
import com.example.libra.logic.PaperMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OpenAlexRepository {
    public void search(Map<String, String> params, final Callback<Page<Reference>> callback) {
        Http.call(Apis.openAlex().works(params), new Callback<OaWorks>() {
            @Override public void onResult(OaWorks body, Exception error) {
                if (error != null) { callback.onResult(null, error); return; }
                List<Reference> papers = new ArrayList<>();
                if (body.results != null) {
                    for (OaWork w : body.results) {
                        if (w == null) continue;
                        Reference r = PaperMapper.fromWork(w);
                        if (!r.title.isEmpty()) papers.add(r);
                    }
                }
                callback.onResult(new Page<>(papers, body.meta == null ? papers.size() : body.meta.count), null);
            }
        });
    }
}
```

- [ ] **Step 3: Verifikasi** — `./gradlew assembleDebug`. Commit: `feat: add Open Library and OpenAlex repositories`.

## Task 8: Discover nyata

**Frame:** `docs/design/frames-dark/05-discover-books.png`, `05-discover-academic.png`.

**Files:**
- Modify: `ui/discover/DiscoverViewModel.java`, `DiscoverFragment.java`, `ui/common/DiscoverAdapter.java`, layout `fragment_discover.xml`
- Create: `ui/common/Covers.java`, `util/SourceErrors.java`

- [ ] **Step 1: `Covers.bind`** — tambah method dan import ini ke `Covers` dari plan 1a (cover asli lewat Glide bila ada `coverId`; selain itu `Covers.text`):

```java
import android.widget.ImageView;
import com.bumptech.glide.Glide;

    /** Cover ukuran 'M' untuk daftar. */
    public static void bind(Fragment fragment, ViewGroup cover, String title, String author, Long coverId) {
        bind(fragment, cover, title, author, coverId, 'M');
    }

    /** Cover asli lewat Glide bila ada coverId; selain itu cover teks dari Covers.text. */
    public static void bind(Fragment fragment, ViewGroup cover, String title, String author, Long coverId, char size) {
        String url = BookMapper.coverUrl(coverId, size);
        boolean isText = url == null;
        cover.findViewById(R.id.cover_image).setVisibility(isText ? View.GONE : View.VISIBLE);
        cover.findViewById(R.id.cover_title).setVisibility(isText ? View.VISIBLE : View.GONE);
        cover.findViewById(R.id.cover_author).setVisibility(isText ? View.VISIBLE : View.GONE);
        if (isText) {
            text(cover, title, author);
            return;
        }
        ViewCompat.setBackgroundTintList(cover, null);
        cover.setContentDescription(author.isEmpty() ? title : title + " — " + author);
        Glide.with(fragment).load(url).centerCrop().into((ImageView) cover.findViewById(R.id.cover_image));
    }
}
```
- [ ] **Step 2: `SourceErrors`** — pesan error yang menjelaskan sebab:

```java
package com.example.libra.util;

import android.content.Context;
import com.example.libra.R;
import com.example.libra.data.api.ApiException;
import java.io.IOException;

public final class SourceErrors {
    private SourceErrors() {}

    /** @param sourceName mis. "Open Library" atau "OpenAlex" */
    public static String message(Context context, Exception error, String sourceName) {
        if (error instanceof ApiException && ((ApiException) error).isQuota()) {
            return context.getString(R.string.error_source_quota);
        }
        if (error instanceof IOException) {
            return context.getString(R.string.error_source_unreachable, sourceName);
        }
        return context.getString(R.string.error_generic);
    }
}
```

  String: `error_source_unreachable` = "Couldn't reach %1$s. Check your connection and try again." · `error_source_quota` = "The search service is busy right now. Please try again in a minute." · `error_generic` = "Something went wrong. Please try again."
- [ ] **Step 3: `DiscoverViewModel`** — ganti sumber `DummyData` dengan repository.
  - State: `tab`, `query` (kotak pencarian atau pil topik), `subject` (kategori dari Catalog Sheet atau pil kategori), `author`, `language`, `year` (buku: satu tahun), `yearFrom`, `yearTo` (artikel), `isbn`, `doi`, `oaOnly`, `results` (`List<Object>`), `total`, `page`, `endReached`, `loadingFirst`, `loadingMore`, `error`.
  - Pencarian **hanya dijalankan saat dikirim** (Enter atau tombol kirim — sudah dari plan 1b), sesuai batas laju Open Library 1 permintaan/detik. Hasil tiap tab disimpan di ViewModel, jadi pindah tab tidak memicu request ulang.
  - `refresh()`: `page = 1`, `loadingFirst = true`. `loadMore()`: abaikan bila `loadingMore` atau `endReached`; `page++`.
  - Books: `BookQuery.build(query, subject, author, language, isbn, page)`; bila `year` terisi, tambahkan parameter `first_publish_year` ke map hasilnya (Open Library tidak mendukung rentang — SDD §5). Tanpa query dan tanpa kategori → `subject` = minat pertama user, atau `"science"` (label "TRENDING BOOKS"). `endReached` bila halaman mengembalikan kurang dari 20 item.
  - Academic: `PaperQuery.build(query, author, yearFrom, yearTo, doi, oaOnly, "", page)`; tanpa kriteria → `PaperQuery.trending(tahunIni, page)`. `total` dari `Page.total` untuk label "OPEN ACCESS · N RESULTS".
  - Error pada halaman pertama → `error`; pada load more → `Snackbar` dengan Retry.
- [ ] **Step 4: `DiscoverFragment`** — layout manager `GridLayoutManager(2)` untuk buku dan `LinearLayoutManager` untuk artikel, diganti saat pindah tab. Panggil `Covers.bind` di `DiscoverAdapter`; `UiState.empty("No results", "Try a different keyword or clear the filters.", null, null)` bila kosong; indikator kecil di baris terakhir saat `loadingMore`.
- [ ] **Step 5: Verifikasi** — jalankan di emulator dengan internet: tab Books menampilkan buku nyata dengan cover (label TRENDING BOOKS); kirim "clean code" → hasil berubah; tab Academic menampilkan daftar awal dan "OPEN ACCESS · N RESULTS"; buka katalog dan filter → hasil mengikuti; aktifkan mode pesawat → pesan "Couldn't reach …" + Retry memulihkan. Dua permintaan Open Library tidak pernah berjarak kur dari 1 detik (periksa dengan mencetak waktu di `Throttle`). Commit: `feat: connect discover to Open Library and OpenAlex`.

## Task 9: Book Detail nyata

**Frame:** `docs/design/frames-dark/06-book-detail.png`.

**Files:**
- Modify: `ui/discover/BookDetailViewModel.java`, `BookDetailActivity.java`, `res/values/strings.xml`

- [ ] **Step 1: Deskripsi** — `BookDetailViewModel` memanggil `OpenLibraryRepository.description(book)`; HTML di deskripsi dibersihkan dengan `Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim()`. Kosong → sembunyikan `text_section_about`, `text_description`, `btn_read_more`.
- [ ] **Step 2: Cover dan sumber** — cover ukuran `L` lewat `Covers.bind(..., 'L')`; `text_source` = "Source: Open Library".
- [ ] **Step 3: String** — `home_empty_body` menjadi "Search Open Library and open-access papers to add your first title" (SDD §5).
- [ ] **Step 4: Verifikasi** — buka "Clean Code" dari Discover: deskripsi tampil, Read more melipat, Open Source membuka openlibrary.org di browser. Commit: `feat: load real book details`.

## Pemeriksaan akhir plan 2

- [ ] `./gradlew testDebugUnitTest` → 30 test lulus (15 dari plan 1a + 15 di plan ini).
- [ ] `./gradlew assembleDebug lintDebug` → lulus tanpa error.
- [ ] Discover tetap menampilkan UI yang rapi saat: offline, kuota habis (simulasi: ubah sementara `ApiException.isQuota()` selalu true), hasil kosong.
- [ ] Lanjutkan dengan plan 3: `docs/superpowers/plans/2026-12-12-libra-3-data-user-dan-polish.md`.
