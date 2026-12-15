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
