# Libra — Plan 1a: Fondasi dan Logika

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplikasi kosong ter-build dengan tema Mindful Dark lengkap (token, font, ikon, ilustrasi, layout bersama), dan tiga class logika murni lulus unit test.
**Architecture:** Satu module. Resource mengikuti token SDD §8. Logika di `logic/` (tanpa dependensi Android) ditulis dengan TDD. Desain yang dipakai: **Dark · Mindful OLED**.
**Tech Stack:** Java 17, XML views, Material 1.14.0, JUnit 4.
**Spec:** `docs/superpowers/specs/2026-12-12-libra-sdd.md` — tulisan "SDD §n" merujuk bagian dokumen itu.
**Prasyarat:** project sudah dibuat di Android Studio di `/home/bryancarlos/Libra` (selesai 13 Des 2026). **Lanjutan:** `2026-12-13-libra-1b-layar.md`.

---

## Daftar task

| Milestone | Task |
| --- | --- |
| M0 Fondasi | 0.1 Persiapan project · 0.2 Dependensi · 0.3 Font · 0.4 Ikon · 0.5 Token · 0.6 Ilustrasi dan ikon aplikasi · 0.7 Layout bersama dan helper |
| M1 Logika (TDD) | 1.1 `Progress` · 1.2 `ReadingStats` · 1.3 `AuthValidator` |

## Cara kerja plan ini

**Folder project:** `/home/bryancarlos/Libra` (project yang sudah dibuat lewat Android Studio). Semua path relatif ke folder itu. Package `com.example.libra`.

**`JAVA_HOME` di shell mesin ini menunjuk folder JDK yang tidak ada**, sehingga `./gradlew`, `avdmanager`, dan `sdkmanager` langsung gagal. Di mesin ini jalankan semuanya dengan JDK 17:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

Di harness agent variabel lingkungan tidak bertahan antarperintah — awali setiap perintah dengan `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 `. Semua `./gradlew` di plan ini menganggap hal itu sudah dilakukan.

**Verifikasi**

| Perintah | Hasil yang diharapkan |
| --- | --- |
| `./gradlew assembleDebug` | `BUILD SUCCESSFUL` |
| `./gradlew testDebugUnitTest` | Semua test lulus |
| `adb install -r app/build/outputs/apk/debug/app-debug.apk` | `Success` |

Jika Gradle menolak JDK 17, pakai JDK bawaan Android Studio: `JAVA_HOME=/home/bryancarlos/Downloads/android-studio-quail3-patch1-linux/android-studio/jbr ./gradlew …`

**Acuan desain.** pen.dev tidak bisa dibaca saat eksekusi (kuota paket habis), jadi **jangan mengandalkan MCP `pencil`**. Acuannya:

- Screenshot 14 frame Dark: `docs/design/frames-dark/` (nama file = nomor dan nama layar; 360 px lebar, jadi 1 px = 1 dp).
- Untuk 8 frame tanpa screenshot (Onboarding 2 & 3, Interests, Login, Register, Home Loading, Reference Detail, Notes Editor): ukuran, warna, dan teks mengikuti token SDD §8 dan deskripsi di task.
- Ilustrasi: `docs/design/vectors/`.

**Definition of Done tiap komponen**

1. Semua teks dari `res/values/strings.xml`; semua warna dan ukuran dari resource token (SDD §8). Tidak ada hex di layout.
2. Touch target ≥ `@dimen/touch_min`; ikon punya `contentDescription`.
3. ID view sama dengan yang disebut di task.
4. `./gradlew assembleDebug` lulus dan tampilan dibandingkan dengan screenshot frame.
5. Satu commit per task: `git commit -m "feat: …"`.

**Konvensi ID view:** `text_*` TextView, `input_*` EditText, `btn_*` elemen yang bisa diketuk, `chip_group_*`, `recycler_*`, `list_*` (LinearLayout berisi daftar), `state_*` view state bersama, `banner_offline`.

**Estimasi kasar:** M0 6–8 jam · M1 2–3 jam.

## Milestone 0 — Fondasi

### Task 0.1: Persiapan project

Project sudah dibuat (13 Des 2026) di `/home/bryancarlos/Libra` dengan template Empty Views Activity: Java, package `com.example.libra`, AGP 9.3.3, Gradle 9.5.0. Template apa adanya sudah ter-build dari baris perintah dan tampil di emulator. Task ini membawanya ke kondisi awal plan.

**Files:**
- Move: `docs/` dan `tools/` dari folder kerja lama ke root project
- Modify: `.gitignore`
- Create oleh `git init`: `.git/`

- [x] **Step 1: Pindahkan dokumen ke dalam project** — Run:

```bash
mv "/home/bryancarlos/Documents/VsCode/project android/Libra Mobprog lec/docs" "/home/bryancarlos/Documents/VsCode/project android/Libra Mobprog lec/tools" /home/bryancarlos/Libra/
```

  Expected: `/home/bryancarlos/Libra/docs/superpowers/specs/2026-12-12-libra-sdd.md` dan `/home/bryancarlos/Libra/tools/lucide2vd.py` ada. Setelah ini folder kerja lama tidak dipakai lagi.
- [x] **Step 2: Ganti `.gitignore`** dengan:

```gitignore
*.iml
.gradle/
.idea/
local.properties
google-services.json
build/
app/build/
captures/
.externalNativeBuild/
.cxx/
*.apk
*.aab
*.keystore
!debug.keystore
.DS_Store
```

- [x] **Step 3: Git** — `git init`, lalu `git add -A && git commit -m "chore: scaffold Libra Android project with design docs"`. Expected: `git status` bersih dan `local.properties` tidak terlacak.
- [x] **Step 4: Emulator** — AVD `Pixel_9` sudah ada (API 35, 1080×2424, 420 dpi). Jalankan lewat Device Manager Android Studio, atau tanpa jendela:

```bash
"$ANDROID_HOME/emulator/emulator" -avd Pixel_9 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader &
adb wait-for-device
adb shell 'until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done'
```

  Expected: `adb devices` menampilkan `emulator-5554` dengan status `device`. Layar emulator ini 411 dp lebar. Untuk membandingkan tampilan dengan frame desain (360 dp), set sementara `adb shell wm density 480` dan kembalikan dengan `adb shell wm density reset`. (Perintah `wm density` belum diuji di mesin ini; bila tidak berpengaruh, bandingkan pada lebar 411 dp.)
- [x] **Step 5: Verifikasi** — `./gradlew assembleDebug` → `BUILD SUCCESSFUL`; aplikasi template terpasang dan tampil. Sudah terbukti 13 Des 2026: build 59 detik, "Hello World!" tampil di `Pixel_9`.

### Task 0.2: Dependensi

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

- [x] **Step 1: `libs.versions.toml`** (bagian yang belum ada):

```toml
[versions]
splashscreen = "1.2.0"
viewpager2 = "1.1.0"
swiperefreshlayout = "1.2.0"
lifecycle = "2.11.1"
recyclerview = "1.4.0"

[libraries]
androidx-core-splashscreen = { group = "androidx.core", name = "core-splashscreen", version.ref = "splashscreen" }
androidx-viewpager2 = { group = "androidx.viewpager2", name = "viewpager2", version.ref = "viewpager2" }
androidx-swiperefreshlayout = { group = "androidx.swiperefreshlayout", name = "swiperefreshlayout", version.ref = "swiperefreshlayout" }
androidx-lifecycle-viewmodel = { group = "androidx.lifecycle", name = "lifecycle-viewmodel", version.ref = "lifecycle" }
androidx-recyclerview = { group = "androidx.recyclerview", name = "recyclerview", version.ref = "recyclerview" }
```

- [x] **Step 2: `app/build.gradle.kts`** — ganti `minSdk = 23` menjadi `minSdk = 26` (Firebase Auth 25 dan WorkManager 2.12 mensyaratkan ≥ 24; `java.time` tanpa desugaring mensyaratkan 26), lalu tambah dependensi (lewati yang sudah ada dari template):

```kotlin
implementation(libs.androidx.core.splashscreen)
implementation(libs.androidx.viewpager2)
implementation(libs.androidx.swiperefreshlayout)
implementation(libs.androidx.lifecycle.viewmodel)
implementation(libs.androidx.recyclerview)
```

- [x] **Step 3: Manifest** — di `<application>` ganti `android:allowBackup="true"` menjadi `android:allowBackup="false"` dan biarkan atribut `android:dataExtractionRules="@xml/data_extraction_rules"` serta `android:fullBackupContent="@xml/backup_rules"`. Isi `app/src/main/res/xml/data_extraction_rules.xml` (`<data-extraction-rules>` dengan `<cloud-backup>` dan `<device-transfer>`) dan `backup_rules.xml` (`<full-backup-content>`) dengan `<exclude domain="…" path="." />` untuk kelima domain: `root`, `file`, `database`, `sharedpref`, `external`. `allowBackup="false"` saja tidak selalu mematikan pemindahan antar-perangkat di Android 12+. `android:label` milik template sudah benar.
- [x] **Step 4: Verifikasi** — `./gradlew assembleDebug` → `BUILD SUCCESSFUL`. Commit: `chore: add UI dependencies`.

### Task 0.3: Font

**Files:**
- Create: `app/src/main/res/font/dm_sans_regular.ttf`, `dm_sans_medium.ttf`, `dm_sans_semibold.ttf`, `dm_sans_bold.ttf`, `lora_regular.ttf`, `lora_bold.ttf`

- [x] **Step 1: Unduh font variabel dan buat instance statik** (`fonttools` sudah terpasang):

```bash
W=/tmp/libra-fonts && mkdir -p "$W" && cd "$W"
curl -sL -o "Lora[wght].ttf" "https://raw.githubusercontent.com/google/fonts/main/ofl/lora/Lora%5Bwght%5D.ttf"
curl -sL -o "DMSans[opsz,wght].ttf" "https://raw.githubusercontent.com/google/fonts/main/ofl/dmsans/DMSans%5Bopsz%2Cwght%5D.ttf"
F="/home/bryancarlos/Libra/app/src/main/res/font" && mkdir -p "$F"
python3 -m fontTools.varLib.instancer "Lora[wght].ttf" wght=400 -o "$F/lora_regular.ttf"
python3 -m fontTools.varLib.instancer "Lora[wght].ttf" wght=700 -o "$F/lora_bold.ttf"
python3 -m fontTools.varLib.instancer "DMSans[opsz,wght].ttf" wght=400 opsz=14 -o "$F/dm_sans_regular.ttf"
python3 -m fontTools.varLib.instancer "DMSans[opsz,wght].ttf" wght=500 opsz=14 -o "$F/dm_sans_medium.ttf"
python3 -m fontTools.varLib.instancer "DMSans[opsz,wght].ttf" wght=600 opsz=14 -o "$F/dm_sans_semibold.ttf"
python3 -m fontTools.varLib.instancer "DMSans[opsz,wght].ttf" wght=700 opsz=14 -o "$F/dm_sans_bold.ttf"
```

- [x] **Step 2: Verifikasi** — `ls app/src/main/res/font` menampilkan 6 file. Commit: `chore: add DM Sans and Lora fonts`.

### Task 0.4: Ikon Lucide

**Files:**
- Create: `app/src/main/res/drawable/ic_*.xml` (47 ikon)

- [x] **Step 1: Jalankan skrip** yang sudah ada di `tools/lucide2vd.py` — Run: `python3 -I tools/lucide2vd.py app/src/main/res/drawable`. Expected: `ok: 47 icons -> app/src/main/res/drawable`. Skrip ini memeriksa dirinya sendiri lebih dulu (enam `assert`: lima geometri dan satu untuk aturan satu `<path>` per elemen SVG). Periksa hasilnya secara visual: ubah tiap vector menjadi SVG dan rangkai jadi satu lembar kontak (dilakukan 13 Des 2026 untuk 47 ikon).
- [x] **Step 2: Verifikasi** — `grep -L 'pathData="[^"]' app/src/main/res/drawable/ic_*.xml` tidak menampilkan apa pun; `./gradlew assembleDebug` lulus. Commit: `chore: add Lucide icons as vector drawables`.

### Task 0.5: Token desain

**Files:**
- Create: `app/src/main/res/values/colors.xml`, `dimens.xml`, `text_styles.xml`, `styles.xml`, `themes.xml`, `strings.xml`, `arrays.xml`
- Create: `app/src/main/res/color/nav_item.xml`, `chip_bg.xml`, `chip_text.xml`, `segment_text.xml`, `text_input_stroke.xml`, `switch_track.xml`, `switch_thumb.xml`
- Create: `app/src/main/res/drawable/bg_card.xml`, `bg_card_large.xml`, `bg_tile.xml`, `bg_bento.xml`, `bg_circle.xml`, `bg_status_want.xml`, `bg_status_reading.xml`, `bg_status_finished.xml`, `bg_accent_bar.xml`, `bg_search_bar.xml`, `bg_segment.xml`, `bg_segment_item.xml`, `bg_alert_offline.xml`, `bg_cover.xml`
- Modify: `app/src/main/AndroidManifest.xml`

- [x] **Step 1: `colors.xml`, `themes.xml`, `text_styles.xml`, `styles.xml`** — salin persis dari SDD §8.1, §8.2, §8.3 (tabel), dan §8.6 (blok `styles.xml`). `values/colors.xml` dan `values/themes.xml` bawaan template diganti seluruhnya (tema template `Base.Theme.Libra` dihapus), dan folder `res/values-night/` dihapus. SDD §8.2 dan §8.6 memuat isi file final hasil build — termasuk `parent=""` pada setiap style text appearance dan pada `ShapeAppearance.Libra.Sheet`.
- [x] **Step 2: `dimens.xml`** — dari tabel SDD §8.4.
- [x] **Step 3: Drawable bentuk dan ColorStateList** — dari dua tabel di SDD §8.6 (kecuali `bg_hero_glow.xml` — ikut ilustrasi di Task 0.6), ditambah `bg_cover.xml` (rounded rect, fill `libra_white`, radius 10 dp; warnanya di-tint saat dipakai). `bg_accent_bar.xml` dibuat dua kali: `bg_accent_bar_rose.xml` dan `bg_accent_bar_wine.xml` (hanya sudut kiri yang membulat 16 dp).
- [x] **Step 4: `strings.xml`** — `app_name` = Libra; label navigasi (`nav_home` … `nav_profile`); teks umum:

| Nama | Teks |
| --- | --- |
| `action_retry`, `action_see_all`, `action_cancel`, `action_save`, `action_apply_filters`, `action_reset` | Retry · See all · Cancel · Save · Apply filters · Reset |
| `status_want_to_read`, `status_reading`, `status_finished` | Want to Read · Reading · Finished |
| `state_offline_title`, `state_offline_body` | You're offline · Showing content saved on this device. |
| `error_generic`, `error_source_unreachable`, `error_source_quota` | Something went wrong. Please try again. · Couldn't reach %1$s. Check your connection and try again. · The search service is busy right now. Please try again in a minute. |
| `no_browser` | No browser available to open this link. |
| `discover_search_hint` | Search books, authors, or DOI… |

  Teks per layar ditambah di plan 1b.
- [x] **Step 5: `arrays.xml`** — `sort_options` (Recently added, Title, Author, Progress).
- [x] **Step 6: Manifest** — pastikan `android:theme="@style/Theme.Libra"` (template sudah memakai nama ini), `android:icon="@mipmap/ic_launcher"`, `android:roundIcon="@mipmap/ic_launcher_round"`.
- [x] **Step 7: Verifikasi** — `./gradlew assembleDebug`; aplikasi terbuka dengan latar hitam (#0B0B0D). Commit: `feat: add Libra Mindful Dark design tokens`.

### Task 0.6: Ilustrasi dan ikon aplikasi

**Files:**
- Create (disalin): `app/src/main/res/drawable/ill_splash.xml`, `ill_onboarding_1.xml`, `ill_onboarding_2.xml`, `ill_onboarding_3.xml`, `ill_empty.xml`, `bg_hero_glow.xml`, `ic_launcher_foreground.xml`
- Delete: `app/src/main/res/drawable-v24/`, `app/src/main/res/drawable/ic_launcher_background.xml`, `app/src/main/res/mipmap-*/ic_launcher*.webp`
- Create: `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `ic_launcher_round.xml`

- [x] **Step 1: Hapus ikon bawaan template** — folder `app/src/main/res/drawable-v24/` (di dalamnya ada `ic_launcher_foreground.xml` milik template, yang akan menimpa file bernama sama di `drawable/`), `app/src/main/res/drawable/ic_launcher_background.xml`, dan semua `app/src/main/res/mipmap-*/ic_launcher*.webp`.
- [x] **Step 2: Salin vektor** — Run: `cp docs/design/vectors/*.xml app/src/main/res/drawable/`. Expected: 7 file.
- [x] **Step 3: Ikon adaptif** — ganti nama folder `mipmap-anydpi-v26` menjadi `mipmap-anydpi` (minSdk 26, jadi kualifikasi `-v26` tidak perlu), lalu timpa `ic_launcher.xml` dan `ic_launcher_round.xml` di dalamnya dengan isi yang sama:

```xml
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/libra_burgundy" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

  Bila AAPT2 melaporkan `drawable/ic_launcher_foreground` tidak ditemukan padahal filenya ada: merger resource incremental tertinggal setelah pemindahan folder. Jalankan `./gradlew :app:mergeDebugResources --rerun`, lalu build ulang.
- [x] **Step 4: Verifikasi** — `./gradlew assembleDebug`; ikon aplikasi di launcher berwarna burgundy dengan bentuk blush. Commit: `chore: add illustrations and launcher icon`.

### Task 0.7: Layout bersama dan helper

**Files:**
- Create: `app/src/main/res/values/ids.xml` (`state_content`, `state_loading`, `state_empty`, `state_error`)
- Create: `app/src/main/res/layout/view_section_header.xml`, `view_empty_state.xml`, `view_error_state.xml`, `view_loading.xml`, `view_offline_alert.xml`, `view_search_bar.xml`, `view_segmented.xml`, `view_home_skeleton.xml`
- Create: `app/src/main/res/layout/item_book_cover.xml`, `item_book_carousel.xml`, `item_paper.xml`, `item_shelf_card.xml`, `item_project.xml`, `item_list_row.xml`
- Create: `app/src/main/java/com/example/libra/ui/common/UiState.java`, `ListBinder.java`, `Segmented.java`, `Covers.java`, `LibraActivity.java`
- Create: `app/src/main/java/com/example/libra/util/StatusChip.java`, `Links.java`
- Create: `app/src/main/java/com/example/libra/data/model/ReadingStatus.java`

- [x] **Step 1: Layout bersama** (ukuran dari SDD §8.4):

| Layout | Isi dan ID |
| --- | --- |
| `view_section_header` | `LinearLayout` horizontal: `section_title` (Section), `section_action_icon` (`ImageButton` 20 dp, transparan, awalnya GONE), `section_action` (Label, warna `libra_ink_muted`, awalnya GONE) |
| `view_empty_state` | vertikal, tengah: `state_empty_illustration` (`ImageView` 160 dp), `state_empty_title` (H2), `state_empty_body` (Body, `libra_ink_muted`, tengah), `state_empty_cta` (Primary) |
| `view_error_state` | vertikal, tengah: `state_error_message` (Body), `state_error_retry` (Ghost) |
| `view_loading` | `CircularProgressIndicator` di tengah, warna `libra_rose` |
| `view_offline_alert` | `bg_alert_offline`, radius 14: `offline_icon` (`ic_wifi_off`, `libra_error`), kolom `offline_title` (Body, 600), `offline_body` (Caption, muted), `offline_retry` (teks `libra_error`, Label) |
| `view_search_bar` | `bg_search_bar`, 52 dp: `search_icon` (`ic_search`, muted), `search_input` (`EditText` tanpa background, Body, putih, `singleLine`, `imeOptions=actionSearch`), `btn_filter` (`ImageButton` `ic_sliders_horizontal`, GONE), `btn_search_submit` (lingkaran putih 36 dp, `ic_arrow_right` canvas) |
| `view_segmented` | `bg_segment`, 40 dp, padding 4: `seg_first`, `seg_second` (`TextView` weight 1, gravitasi tengah, background `bg_segment_item`, teks `segment_text`, Button) |
| `view_home_skeleton` | Judul section (Section) + blok `libra_graphite` radius 14 sebagai pengganti kartu, tiga kelompok |

- [x] **Step 2: Item layout**

| Layout | Isi dan ID |
| --- | --- |
| `item_book_cover` (154 dp) | cover `FrameLayout` 120×180 (`cover_title` Lora bold, `cover_author` Caption, `cover_image` `ImageView` GONE) + `text_title` (TitleBold, putih) + `text_meta` (Caption, muted) |
| `item_book_carousel` (160 dp) | cover 120×180 (ID sama) + `text_title` (15 sp, bold) + `text_meta` (Caption) |
| `item_paper` | kartu `bg_card`: `badge_oa` (pill berlatar `libra_rose`, teks Label putih), `btn_save` (`ic_bookmark_plus` putih), `text_title` (TitleSerif), `text_authors` (BodySmall, muted), `text_venue_year` (Caption), `text_doi` (pill `bg_circle`, Caption) |
| `item_shelf_card` | kartu `bg_card`: cover 96×144 + `text_title` (TitleBold), `text_author` (Caption, muted), `chip_status` (TextView Label, `bg_status_*`), `row_progress` (`LinearProgressIndicator` 4 dp) + `text_progress` (Caption) |
| `item_project` | kartu `bg_card_large`: `accent_bar` (4 dp), `text_subject` (pill `bg_circle`, Caption, muted, huruf besar), `chip_status`, `text_title` (Title), `text_meta` (Caption), `btn_open` (lingkaran 32 dp `bg_circle`, `ic_arrow_up_right`) |
| `item_list_row` | `icon_circle` (32 dp `bg_circle`) + `row_icon` + `text_title` (13 sp, 500, `libra_ink`) + `text_meta` (Caption) + `ic_chevron_right` (`libra_slate`) |
| (baris aktivitas) | `item_list_row` dengan `icon_circle` di-tint `libra_burgundy` |
| (baris katalog) | `item_list_row` dengan `icon_circle` disembunyikan |

  Setiap wadah cover memakai ID `cover_title`, `cover_author`, `cover_image` — dipakai `Covers`.
- [x] **Step 3: `ReadingStatus`** — enum `WANT_TO_READ`, `READING`, `FINISHED`.
- [x] **Step 4: `UiState`** — empat state eksklusif; view yang tidak ada di layout diabaikan:

```java
package com.example.libra.ui.common;

import android.view.View;
import android.widget.TextView;
import com.example.libra.R;

/** Mengatur state view bersama. Layout boleh menghilangkan state yang tidak relevan. */
public final class UiState {
    private final View content, loading, empty, error;
    private final TextView emptyTitle, emptyBody, emptyCta, errorMessage;
    private final View retry;

    private UiState(View root) {
        content = root.findViewById(R.id.state_content);
        loading = root.findViewById(R.id.state_loading);
        empty = root.findViewById(R.id.state_empty);
        error = root.findViewById(R.id.state_error);
        emptyTitle = empty == null ? null : empty.findViewById(R.id.state_empty_title);
        emptyBody = empty == null ? null : empty.findViewById(R.id.state_empty_body);
        emptyCta = empty == null ? null : empty.findViewById(R.id.state_empty_cta);
        errorMessage = error == null ? null : error.findViewById(R.id.state_error_message);
        retry = error == null ? null : error.findViewById(R.id.state_error_retry);
    }

    public static UiState bind(View root) { return new UiState(root); }

    public void loading() { show(loading); }

    public void content() { show(content); }

    public void empty(String title, String body, String ctaText, View.OnClickListener onCta) {
        if (empty == null) { content(); return; }
        emptyTitle.setText(title);
        emptyBody.setText(body);
        emptyCta.setVisibility(ctaText == null ? View.GONE : View.VISIBLE);
        if (ctaText != null) {
            emptyCta.setText(ctaText);
            emptyCta.setOnClickListener(onCta);
        }
        show(empty);
    }

    public void error(String message, View.OnClickListener onRetry) {
        if (error == null) { content(); return; }
        errorMessage.setText(message);
        retry.setOnClickListener(onRetry);
        show(error);
    }

    private void show(View visible) {
        for (View v : new View[]{content, loading, empty, error}) {
            if (v != null) v.setVisibility(v == visible ? View.VISIBLE : View.GONE);
        }
    }
}
```

- [x] **Step 5: `ListBinder`, `Segmented`, `Covers`**

```java
package com.example.libra.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.LayoutRes;
import java.util.List;

public final class ListBinder {
    private ListBinder() {}

    /** Mengisi LinearLayout dengan satu view per item. Untuk daftar pendek (± maksimal 30 baris). */
    public static <T> void bind(LinearLayout parent, List<T> items, @LayoutRes int itemLayout, Bind<T> bind) {
        parent.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        for (T item : items) {
            View view = inflater.inflate(itemLayout, parent, false);
            bind.bind(view, item);
            parent.addView(view);
        }
    }

    public interface Bind<T> { void bind(View view, T item); }
}
```

```java
package com.example.libra.ui.common;

import android.view.View;
import android.view.ViewGroup;
import com.example.libra.R;

/** Segmented toggle dua tab (view_segmented.xml). */
public final class Segmented {
    private final View first, second;

    private Segmented(ViewGroup container) {
        first = container.findViewById(R.id.seg_first);
        second = container.findViewById(R.id.seg_second);
    }

    /** @param onSelect dipanggil setelah pilihan berubah; baca tab lewat selected() */
    public static Segmented bind(ViewGroup container, View.OnClickListener onSelect) {
        Segmented s = new Segmented(container);
        s.first.setOnClickListener(v -> { s.select(0); onSelect.onClick(v); });
        s.second.setOnClickListener(v -> { s.select(1); onSelect.onClick(v); });
        return s;
    }

    public void select(int index) {
        first.setSelected(index == 0);
        second.setSelected(index == 1);
    }

    public int selected() { return second.isSelected() ? 1 : 0; }
}
```

```java
package com.example.libra.ui.common;

import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import com.example.libra.R;

/** Cover buku tanpa gambar: warna solid dari judul dengan judul dan penulis di atasnya, seperti di desain. */
public final class Covers {
    private static final int[] BACKGROUNDS = {R.color.libra_burgundy, R.color.libra_wine, R.color.libra_blush,
            R.color.libra_graphite, R.color.libra_white};
    private static final int[] TEXT_COLORS = {R.color.libra_white, R.color.libra_white, R.color.libra_canvas,
            R.color.libra_white, R.color.libra_canvas};

    private Covers() {}

    public static void text(ViewGroup cover, String title, String author) {
        int variant = Math.abs(title.hashCode()) % BACKGROUNDS.length;
        int textColor = ContextCompat.getColor(cover.getContext(), TEXT_COLORS[variant]);
        ViewCompat.setBackgroundTintList(cover, ContextCompat.getColorStateList(cover.getContext(), BACKGROUNDS[variant]));
        TextView t = cover.findViewById(R.id.cover_title);
        TextView a = cover.findViewById(R.id.cover_author);
        t.setText(title);
        t.setTextColor(textColor);
        a.setText(author);
        a.setTextColor(textColor);
        cover.setContentDescription(author.isEmpty() ? title : title + " — " + author);
    }
}
```

- [x] **Step 6: `StatusChip` dan `Links`**

```java
package com.example.libra.util;

import android.content.Context;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.example.libra.R;
import com.example.libra.data.model.ReadingStatus;

/** Chip status baca: graphite (Want to Read), burgundy (Reading), putih (Finished). */
public final class StatusChip {
    private StatusChip() {}

    public static void bind(TextView view, ReadingStatus status) {
        int bg, color;
        if (status == ReadingStatus.READING) { bg = R.drawable.bg_status_reading; color = R.color.libra_white; }
        else if (status == ReadingStatus.FINISHED) { bg = R.drawable.bg_status_finished; color = R.color.libra_canvas; }
        else { bg = R.drawable.bg_status_want; color = R.color.libra_ink_muted; }
        view.setBackgroundResource(bg);
        view.setTextColor(ContextCompat.getColor(view.getContext(), color));
        view.setText(label(view.getContext(), status));
    }

    public static String label(Context context, ReadingStatus status) {
        int res = status == ReadingStatus.READING ? R.string.status_reading
                : status == ReadingStatus.FINISHED ? R.string.status_finished : R.string.status_want_to_read;
        return context.getString(res);
    }
}
```

```java
package com.example.libra.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import com.example.libra.R;

/** Membuka URL dari data eksternal. Hanya http/https yang diizinkan. */
public final class Links {
    private Links() {}

    public static void open(Context context, String url) {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) return;
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
```

- [x] **Step 7: Verifikasi** — `./gradlew assembleDebug`; `view_*` dan item layout tampil benar di preview dengan tema `Theme.Libra`. **Step 8: Pemeriksaan saat berjalan** — tanpa Android Studio, inflate keempat belas layout `view_*` dan `item_*` di layar sementara (ganti `MainActivity` untuk sementara, isi `cover_image` dengan bitmap), pasang di emulator, periksa lewat `adb exec-out screencap` dan `adb logcat -b crash`, lalu kembalikan `MainActivity` dan buang layar itu sebelum commit. Commit: `feat: add shared layouts and UI helpers`.

## Milestone 1 — Logika murni (TDD)

Hasil: tiga class logika teruji. Dikerjakan sebelum layar yang memakainya.

### Task 1.1: `Progress`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/Progress.java`
- Test: `app/src/test/java/com/example/libra/logic/ProgressTest.java`

- [x] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ProgressTest {
    @Test public void percentRoundsAndClamps() {
        assertEquals(26, Progress.percent(120, 464));
        assertEquals(100, Progress.percent(500, 464));
        assertEquals(0, Progress.percent(-3, 464));
    }

    @Test public void unknownTotalMeansZeroAndEmptyText() {
        assertEquals(0, Progress.percent(120, 0));
        assertEquals("", Progress.percentText(120, 0));
        assertFalse(Progress.isFinished(320, 0));
    }

    @Test public void percentTextKeepsOneDecimalWhenNotWhole() {
        assertEquals("37.5%", Progress.percentText(120, 320));
        assertEquals("25.9%", Progress.percentText(120, 464));
        assertEquals("100%", Progress.percentText(400, 320));
    }

    @Test public void remainingIsNeverNegative() {
        assertEquals(200, Progress.remaining(120, 320));
        assertEquals(0, Progress.remaining(330, 320));
    }

    @Test public void finishedOnlyWhenCurrentReachesTotal() {
        assertTrue(Progress.isFinished(320, 320));
        assertFalse(Progress.isFinished(319, 320));
    }
}
```

- [x] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.ProgressTest"`. Expected: FAIL — `cannot find symbol: class Progress`.
- [x] **Step 3: Implementasi minimal**

```java
package com.example.libra.logic;

import java.util.Locale;

/** Progres membaca. Total halaman tidak diketahui (<= 0) selalu berarti 0%. */
public final class Progress {
    private Progress() {}

    /** 0..100, dibulatkan. */
    public static int percent(int current, int total) {
        return total <= 0 ? 0 : (int) Math.round(clamp(current, total) * 100.0 / total);
    }

    /** "37.5%" atau "26%"; string kosong bila total tidak diketahui. */
    public static String percentText(int current, int total) {
        if (total <= 0) return "";
        double p = clamp(current, total) * 100.0 / total;
        return p == Math.rint(p) ? Math.round(p) + "%" : String.format(Locale.US, "%.1f%%", p);
    }

    /** Halaman tersisa, tidak pernah negatif. */
    public static int remaining(int current, int total) {
        return Math.max(0, total - Math.max(0, current));
    }

    public static boolean isFinished(int current, int total) {
        return total > 0 && current >= total;
    }

    private static int clamp(int current, int total) {
        return Math.max(0, Math.min(current, total));
    }
}
```

- [x] **Step 4: Jalankan** — Expected: PASS (5 test).
- [x] **Step 5: Commit** — `git add app/src/main/java/com/example/libra/logic app/src/test && git commit -m "feat: add reading progress calculations"`.

### Task 1.2: `ReadingStats`

**Files:**
- Create: `app/src/main/java/com/example/libra/data/model/ReadingSession.java`
- Create: `app/src/main/java/com/example/libra/logic/ReadingStats.java`
- Test: `app/src/test/java/com/example/libra/logic/ReadingStatsTest.java`

- [x] **Step 1: POJO** — semua POJO model `implements Serializable`, field publik, waktu dalam epoch millis (0 = tidak ada):

```java
package com.example.libra.data.model;

import java.io.Serializable;

/** Satu sesi baca. date memakai yyyy-MM-dd tanggal lokal. */
public class ReadingSession implements Serializable {
    public String id;
    public String bookKey;
    public String date;
    public int minutes;
    public int pagesRead;
    public String reflection;
    public long createdAt;
}
```

- [x] **Step 2: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import com.example.libra.data.model.ReadingSession;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class ReadingStatsTest {
    @Test public void streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        List<String> dates = Arrays.asList("2026-12-12", "2026-12-11", "2026-12-10", "2026-12-08");
        assertEquals(3, ReadingStats.streak(dates, LocalDate.of(2026, 12, 12)));
        assertEquals(3, ReadingStats.streak(dates, LocalDate.of(2026, 12, 13)));
        assertEquals(0, ReadingStats.streak(dates, LocalDate.of(2026, 12, 14)));
    }

    @Test public void duplicateDatesDoNotInflateStreak() {
        assertEquals(1, ReadingStats.streak(Arrays.asList("2026-12-12", "2026-12-12"), LocalDate.of(2026, 12, 12)));
    }

    @Test public void minutesAreSummedFromTheGivenDate() {
        List<ReadingSession> sessions = Arrays.asList(session("2026-12-01", 30, 0), session("2026-12-10", 45, 0), session("2026-11-30", 99, 0));
        assertEquals(75, ReadingStats.minutesSince(sessions, LocalDate.of(2026, 12, 1)));
    }

    @Test public void hoursTextUsesMinutesBelowOneHour() {
        assertEquals("45m", ReadingStats.hoursText(45));
        assertEquals("12 hrs", ReadingStats.hoursText(715));
    }

    @Test public void readingSpeedUsesOnlySessionsThatRecordedPages() {
        List<ReadingSession> sessions = Arrays.asList(session("2026-12-10", 60, 81), session("2026-12-11", 30, 40), session("2026-12-12", 45, 0));
        assertEquals(121.0 / 90, ReadingStats.pagesPerMinute(sessions), 1e-9);
        assertEquals(0.0, ReadingStats.pagesPerMinute(Arrays.asList(session("2026-12-12", 45, 0))), 1e-9);
    }

    @Test public void timeLeftRoundsToMinutesAndOmitsHoursWhenShort() {
        assertEquals("4h 15m", ReadingStats.timeLeftText(344, 344 / 255.0));
        assertEquals("41m", ReadingStats.timeLeftText(55, 81 / 60.0));
        assertEquals("", ReadingStats.timeLeftText(344, 0));
    }

    private static ReadingSession session(String date, int minutes, int pages) {
        ReadingSession s = new ReadingSession();
        s.date = date;
        s.minutes = minutes;
        s.pagesRead = pages;
        return s;
    }
}
```

- [x] **Step 3: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.ReadingStatsTest"`. Expected: FAIL — `cannot find symbol: class ReadingStats`.
- [x] **Step 4: Implementasi minimal**

```java
package com.example.libra.logic;

import com.example.libra.data.model.ReadingSession;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Statistik membaca dari daftar sesi. */
public final class ReadingStats {
    private ReadingStats() {}

    /** Hari berturut-turut yang punya sesi, berakhir hari ini atau kemarin. 0 bila tidak ada. */
    public static int streak(Collection<String> sessionDates, LocalDate today) {
        Set<String> days = new HashSet<>(sessionDates);
        LocalDate cursor = days.contains(today.toString()) ? today : today.minusDays(1);
        int count = 0;
        while (days.contains(cursor.toString())) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    public static int minutesSince(Collection<ReadingSession> sessions, LocalDate from) {
        String limit = from.toString();
        int sum = 0;
        for (ReadingSession s : sessions) {
            if (s.date != null && s.date.compareTo(limit) >= 0) sum += s.minutes;
        }
        return sum;
    }

    /** "45m" di bawah satu jam; selain itu dibulatkan ke jam: "12 hrs". */
    public static String hoursText(int minutes) {
        return minutes < 60 ? minutes + "m" : Math.round(minutes / 60.0) + " hrs";
    }

    /** Laju baca: halaman per menit dari sesi yang mencatat halaman. 0 bila belum ada. */
    public static double pagesPerMinute(Collection<ReadingSession> sessions) {
        int pages = 0, minutes = 0;
        for (ReadingSession s : sessions) {
            if (s.pagesRead > 0 && s.minutes > 0) {
                pages += s.pagesRead;
                minutes += s.minutes;
            }
        }
        return minutes == 0 ? 0 : pages / (double) minutes;
    }

    /** "4h 15m", "40m", atau "" bila laju belum diketahui. Dibulatkan ke menit terdekat. */
    public static String timeLeftText(int pagesLeft, double pagesPerMinute) {
        if (pagesPerMinute <= 0) return "";
        int minutes = (int) Math.round(pagesLeft / pagesPerMinute);
        int hours = minutes / 60;
        return hours > 0 ? hours + "h " + minutes % 60 + "m" : minutes + "m";
    }
}
```

- [x] **Step 5: Jalankan** — Expected: PASS (6 test).
- [x] **Step 6: Commit** — `git commit -am "feat: add reading streak, hours, and speed statistics"`.

### Task 1.3: `AuthValidator`

**Files:**
- Create: `app/src/main/java/com/example/libra/logic/AuthValidator.java`
- Test: `app/src/test/java/com/example/libra/logic/AuthValidatorTest.java`

- [x] **Step 1: Tulis test yang gagal**

```java
package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import com.example.libra.logic.AuthValidator.Error;
import org.junit.Test;

public class AuthValidatorTest {
    @Test public void emailRejectsMissingAtAndSpaces() {
        assertEquals(Error.EMAIL, AuthValidator.email("alex.morganlibra.app"));
        assertEquals(Error.EMAIL, AuthValidator.email("a b@libra.app"));
        assertEquals(Error.EMAIL, AuthValidator.email("alex@libra"));
        assertEquals(Error.NONE, AuthValidator.email("alex.morgan@libra.app"));
    }

    @Test public void blankFieldsReportRequiredBeforeFormat() {
        assertEquals(Error.REQUIRED, AuthValidator.email("  "));
        assertEquals(Error.REQUIRED, AuthValidator.password(""));
        assertEquals(Error.REQUIRED, AuthValidator.name(null));
    }

    @Test public void passwordNeedsEightCharacters() {
        assertEquals(Error.PASSWORD_SHORT, AuthValidator.password("secret7"));
        assertEquals(Error.NONE, AuthValidator.password("secret78"));
    }

    @Test public void registrationReportsFirstErrorInFieldOrder() {
        assertEquals(Error.MISMATCH, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret79", true));
        assertEquals(Error.TERMS, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret78", false));
        assertEquals(Error.REQUIRED, AuthValidator.registration("", "bad", "x", "y", false));
        assertEquals(Error.NONE, AuthValidator.registration("Alex", "a@b.co", "secret78", "secret78", true));
    }
}
```

- [x] **Step 2: Jalankan** — Run: `./gradlew testDebugUnitTest --tests "com.example.libra.logic.AuthValidatorTest"`. Expected: FAIL — `cannot find symbol`.
- [x] **Step 3: Implementasi minimal**

```java
package com.example.libra.logic;

/** Validasi form auth. Validasi di klien hanya untuk UX; Firebase memvalidasi ulang di server. */
public final class AuthValidator {
    public static final int MIN_PASSWORD = 8;

    public enum Error { NONE, REQUIRED, EMAIL, PASSWORD_SHORT, MISMATCH, TERMS }

    private AuthValidator() {}

    public static Error name(String name) { return isBlank(name) ? Error.REQUIRED : Error.NONE; }

    public static Error email(String email) {
        if (isBlank(email)) return Error.REQUIRED;
        String e = email.trim();
        int at = e.indexOf('@');
        boolean ok = at > 0 && at == e.lastIndexOf('@') && at < e.length() - 1
                && e.indexOf(' ') < 0 && e.indexOf('.', at + 1) > at + 1;
        return ok ? Error.NONE : Error.EMAIL;
    }

    public static Error password(String password) {
        if (isBlank(password)) return Error.REQUIRED;
        return password.length() >= MIN_PASSWORD ? Error.NONE : Error.PASSWORD_SHORT;
    }

    /** Validasi register; error pertama sesuai urutan field di form dikembalikan. */
    public static Error registration(String name, String email, String password, String confirm, boolean termsAccepted) {
        Error e = name(name);
        if (e == Error.NONE) e = email(email);
        if (e == Error.NONE) e = password(password);
        if (e == Error.NONE && !password.equals(confirm)) e = Error.MISMATCH;
        if (e == Error.NONE && !termsAccepted) e = Error.TERMS;
        return e;
    }

    public static Error login(String email, String password) {
        Error e = email(email);
        return e == Error.NONE ? password(password) : e;
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
```

- [x] **Step 4: Jalankan** — Expected: PASS (4 test).
- [x] **Step 5: Commit** — `git commit -am "feat: add auth form validation"`.

## Pemeriksaan akhir plan 1a

- [x] `./gradlew testDebugUnitTest` → 16 test lulus (15 dari plan ini + `ExampleUnitTest` bawaan template).
- [x] `./gradlew assembleDebug` lulus; aplikasi terbuka gelap dengan ikon aplikasi baru (system splash menampilkan ikon baru di latar hitam).
- [x] `./gradlew lintDebug` → 0 error. Sisa peringatan: `UnusedResources` (resource bersama menunggu dipakai di plan 1b) dan `AndroidGradlePluginVersion` (Gradle 9.9.4 tersedia; wrapper template sengaja tidak diubah).
- [x] Lanjutkan dengan plan 1b: `docs/superpowers/plans/2026-12-13-libra-1b-layar.md`.

## Hasil eksekusi (13–14 Des 2026)

Dieksekusi inline di branch `plan-1a-fondasi-logika`. Hasil: build lulus, 16 unit test lulus, Lint 0 error, semua layout bersama terbuka di emulator tanpa crash. Hal yang berbeda dari draf plan dan sudah dikoreksi di atas maupun di SDD:

1. **Aturan cadangan tidak dihapus.** Draf plan menyuruh menghapus `backup_rules.xml` dan `data_extraction_rules.xml`. Dokumentasi resmi menyatakan `allowBackup="false"` saja tidak selalu mematikan pemindahan data antar-perangkat di Android 12+, jadi kedua file dibuat ulang dengan pengecualian semua domain.
2. **Skrip ikon punya bug.** Sub-path SVG yang digabung ke satu `pathData` merusak 39 ikon. Skrip sekarang membuat satu `<path>` per elemen SVG dan mengujinya lewat `assert`.
3. **Ikon system bar.** Ikon mengikuti mode gelap sistem di Android 15+, jadi ditambah `LibraActivity` yang memaksanya terang.
4. **Sudut cover** memakai `ShapeableImageView`, bukan `android:clipToOutline` (baru berlaku di API 31+).
5. **Draf tema tidak ter-compile**: style text appearance butuh `parent=""`, atribut bentuk bottom sheet salah nama, `colorBackground` bukan atribut Material, dan tint switch bukan `materialSwitch*Tint`. Isi SDD §8.2, §8.3, §8.6 sudah diganti dengan file hasil build.
6. **`res/values/ids.xml`** ditambahkan agar `UiState` ter-compile sebelum ada layout layar yang memakai ID tersebut.
7. `item_activity_row.xml` dan `item_catalog_row.xml` tidak dibuat; `item_list_row.xml` dipakai untuk keduanya.
8. Ikon adaptif dipindah ke `res/mipmap-anydpi/` dan diberi tag `<monochrome>`.
