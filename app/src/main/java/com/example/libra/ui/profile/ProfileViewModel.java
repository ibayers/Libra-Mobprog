package com.example.libra.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.DummyData;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.ReadingStatus;
import com.example.libra.data.model.ShelfEntry;
import com.example.libra.data.model.UserProfile;

import java.util.ArrayList;
import java.util.List;

/** ViewModel Profile & Settings: identitas, minat, dan statistik baca/riset. */
public class ProfileViewModel extends ViewModel {
    enum State { LOADING, CONTENT, ERROR }

    static final class ProfileUi {
        final State state;
        final UserProfile user;
        final int booksRead;
        final int projectCount;
        final int noteCount;

        private ProfileUi(State state, UserProfile user, int booksRead, int projectCount, int noteCount) {
            this.state = state;
            this.user = user;
            this.booksRead = booksRead;
            this.projectCount = projectCount;
            this.noteCount = noteCount;
        }

        static ProfileUi loading() {
            return new ProfileUi(State.LOADING, null, 0, 0, 0);
        }

        static ProfileUi error() {
            return new ProfileUi(State.ERROR, null, 0, 0, 0);
        }

        static ProfileUi content(UserProfile user, int booksRead, int projectCount, int noteCount) {
            return new ProfileUi(State.CONTENT, user, booksRead, projectCount, noteCount);
        }
    }

    private final MutableLiveData<ProfileUi> ui = new MutableLiveData<>(ProfileUi.loading());

    public LiveData<ProfileUi> getUi() {
        return ui;
    }

    private static final class LoadResult {
        UserProfile user;
        List<ShelfEntry> shelf;
        List<Project> projects;
        boolean failed;
        int remaining = 3;
    }

    public void load() {
        if (ui.getValue() == null || ui.getValue().state != State.CONTENT) {
            ui.setValue(ProfileUi.loading());
        }
        LoadResult result = new LoadResult();

        DummyData.user((user, error) -> {
            if (error != null || user == null) {
                result.failed = true;
            } else {
                result.user = user;
            }
            if (--result.remaining == 0) {
                publish(result.failed, result.user, result.shelf, result.projects);
            }
        });
        DummyData.shelf((shelf, error) -> {
            if (error != null || shelf == null) {
                result.failed = true;
            } else {
                result.shelf = shelf;
            }
            if (--result.remaining == 0) {
                publish(result.failed, result.user, result.shelf, result.projects);
            }
        });
        DummyData.projects((projects, error) -> {
            if (error != null || projects == null) {
                result.failed = true;
            } else {
                result.projects = projects;
            }
            if (--result.remaining == 0) {
                publish(result.failed, result.user, result.shelf, result.projects);
            }
        });
    }

    public void updateProfile(String name, List<String> interests) {
        DummyData.USER.name = name;
        DummyData.USER.interests.clear();
        DummyData.USER.interests.addAll(interests);
        ProfileUi current = ui.getValue();
        if (current != null && current.state == State.CONTENT) {
            ui.setValue(ProfileUi.content(DummyData.USER, current.booksRead, current.projectCount, current.noteCount));
        } else {
            load();
        }
    }

    private void publish(boolean failed, UserProfile user, List<ShelfEntry> shelf, List<Project> projects) {
        if (failed || user == null) {
            ui.setValue(ProfileUi.error());
            return;
        }
        int finished = 0;
        if (shelf != null) {
            for (ShelfEntry entry : shelf) {
                if (ReadingStatus.FINISHED == entry.status) {
                    finished++;
                }
            }
        }
        List<Project> projectList = projects == null ? new ArrayList<>() : projects;
        int notes = 0;
        for (Project p : projectList) {
            notes += p.noteCount;
        }
        ui.setValue(ProfileUi.content(user, finished, projectList.size(), notes));
    }
}
