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

/**
 * Host 5 tab. Semua Fragment di-add sekali lalu di-show/hide agar scroll dan state tiap tab dipertahankan
 * (spec §4.1). Tombol back mengikuti riwayat tab, bukan selalu ke Home.
 */
public class MainActivity extends LibraActivity {
    public static final String EXTRA_TAB = "tab";
    public static final int TAB_HOME = 0;
    public static final int TAB_DISCOVER = 1;
    public static final int TAB_MY_BOOKS = 2;
    public static final int TAB_RESEARCH = 3;
    public static final int TAB_PROFILE = 4;
    private static final String STATE_TAB = "tab";
    private static final String STATE_HISTORY = "history";
    private static final String[] TAGS = {"home", "discover", "mybooks", "research", "profile"};

    private final Fragment[] tabs = new Fragment[TAGS.length];
    /** Tab yang ditinggalkan pengguna, untuk tombol back. */
    private final Deque<Integer> history = new ArrayDeque<>();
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
            // getOrder() tidak dipakai: semua item memakai urutan 0. ID menu yang membedakan tab.
            select(indexOf(item.getItemId()), true);
            return true;
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!history.isEmpty()) {
                    select(history.pollLast(), false);
                    return;
                }
                // Tidak ada riwayat: serahkan ke perilaku bawaan (keluar). Callback diaktifkan lagi
                // setelahnya agar riwayat tab tetap berfungsi bila Activity ini tidak ikut tertutup.
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
        if (savedInstanceState != null) {
            int[] savedHistory = savedInstanceState.getIntArray(STATE_HISTORY);
            if (savedHistory != null) {
                for (int tab : savedHistory) {
                    history.add(tab);
                }
            }
        }
        select(savedInstanceState == null
                ? getIntent().getIntExtra(EXTRA_TAB, TAB_HOME)
                : savedInstanceState.getInt(STATE_TAB), false);
    }

    private static int indexOf(int menuItemId) {
        if (menuItemId == R.id.nav_discover) return TAB_DISCOVER;
        if (menuItemId == R.id.nav_mybooks) return TAB_MY_BOOKS;
        if (menuItemId == R.id.nav_research) return TAB_RESEARCH;
        if (menuItemId == R.id.nav_profile) return TAB_PROFILE;
        return TAB_HOME;
    }

    private Fragment createTab(int index) {
        switch (index) {
            case TAB_DISCOVER:
                return new DiscoverFragment();
            case TAB_MY_BOOKS:
                return new MyBooksFragment();
            case TAB_RESEARCH:
                return new ResearchFragment();
            case TAB_PROFILE:
                return new ProfileFragment();
            default:
                return new HomeFragment();
        }
    }

    /**
     * Dipakai juga oleh Fragment di dalam Activity ini untuk pindah tab.
     *
     * @param remember true bila perpindahan berasal dari pengguna — tab yang ditinggalkan masuk riwayat back
     */
    public void select(int index, boolean remember) {
        if (remember && index != current) {
            history.add(current);
        }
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
