package com.example.libra.ui.research;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.libra.data.DummyData;
import com.example.libra.data.model.Project;
import com.example.libra.data.model.Reference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** State Reference Detail: reference yang dibuka dan judul project yang terhubung. */
public class ReferenceDetailViewModel extends ViewModel {
    public static final class RefUi {
        public final List<String> projectTitles;
        public final boolean read;

        RefUi(List<String> projectTitles, boolean read) {
            this.projectTitles = projectTitles;
            this.read = read;
        }
    }

    private final MutableLiveData<RefUi> ui = new MutableLiveData<>(new RefUi(Collections.emptyList(), false));
    private Reference reference;
    private List<Project> projects = Collections.emptyList();

    public LiveData<RefUi> getUi() {
        return ui;
    }

    public void load(Reference value) {
        reference = value;
        reload();
    }

    /** Daftar project bisa berubah dari layar lain. */
    public void reload() {
        DummyData.projects((list, error) -> {
            if (error != null) {
                return;
            }
            projects = list;
            publish();
        });
    }

    public void setRead(boolean read) {
        reference.read = read;
        publish();
    }

    /** Menautkan reference ke project yang dipilih di lembar pilih project. */
    public void link(List<String> projectIds) {
        DummyData.link(reference, projectIds);
        publish();
    }

    private void publish() {
        List<String> titles = new ArrayList<>();
        for (Project p : projects) {
            if (reference.projectIds.contains(p.id)) {
                titles.add(p.title);
            }
        }
        ui.setValue(new RefUi(Collections.unmodifiableList(titles), reference.read));
    }
}
