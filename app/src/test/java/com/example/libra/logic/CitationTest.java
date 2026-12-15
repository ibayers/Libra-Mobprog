package com.example.libra.logic;

import static org.junit.Assert.assertEquals;

import com.example.libra.data.model.Reference;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

public class CitationTest {
    private Reference paper() {
        Reference r = new Reference();
        r.title = "Attention Is All You Need";
        r.authors = new ArrayList<>(Arrays.asList("Vaswani, A.", "Shazeer, N."));
        r.year = 2017;
        r.publisher = "NeurIPS";
        r.doi = "10.48550/arXiv.1706.03762";
        return r;
    }

    @Test
    public void buildsApaWithDoi() {
        assertEquals("Vaswani, A., Shazeer, N. (2017). Attention Is All You Need. NeurIPS. "
                + "https://doi.org/10.48550/arXiv.1706.03762", Citation.apa(paper()));
    }

    @Test
    public void omitsMissingParts() {
        Reference r = paper();
        r.authors.clear();
        r.year = null;
        r.publisher = "";
        r.doi = "";
        assertEquals("Attention Is All You Need.", Citation.apa(r));
    }

    @Test
    public void keepsVenueWithoutYear() {
        Reference r = paper();
        r.year = null;
        assertEquals("Vaswani, A., Shazeer, N. (n.d.). Attention Is All You Need. NeurIPS. "
                + "https://doi.org/10.48550/arXiv.1706.03762", Citation.apa(r));
    }
}
