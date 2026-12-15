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
