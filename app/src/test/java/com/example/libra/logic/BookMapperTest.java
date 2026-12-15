package com.example.libra.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.example.libra.data.api.dto.OlDoc;
import com.example.libra.data.api.dto.OlLanguage;
import com.example.libra.data.api.dto.OlWork;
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

    @Test public void firstEditionDescriptionSkipsEditionsWithoutOne() {
        OlWork plain = new OlWork();
        plain.description = "From the back cover.";
        OlWork missing = new OlWork();

        assertEquals("From the back cover.", BookMapper.firstEditionDescription(Arrays.asList(null, missing, plain)));
        assertEquals("", BookMapper.firstEditionDescription(null));
    }

    @Test public void editionDescriptionPrefersEnglish() {
        OlWork french = edition("/languages/fre", "Texte français");
        OlWork english = edition("/languages/eng", "English text");

        assertEquals("English text", BookMapper.firstEditionDescription(Arrays.asList(french, english)));
        assertEquals("Texte français", BookMapper.firstEditionDescription(Arrays.asList(french)));
    }

    private static OlWork edition(String language, String description) {
        OlLanguage lang = new OlLanguage();
        lang.key = language;
        OlWork edition = new OlWork();
        edition.description = description;
        edition.languages = Arrays.asList(lang);
        return edition;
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
