package com.example.libra.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Hanya bagian murni (tanpa class Android) yang diuji di JVM; span diuji lewat emulator. */
public class NoteFormatterTest {
    @Test
    public void wordCountSplitsOnWhitespaceAndHandlesEmpty() {
        assertEquals(0, NoteFormatter.wordCount(null));
        assertEquals(0, NoteFormatter.wordCount("   "));
        assertEquals(5, NoteFormatter.wordCount("  functions should\ndo one thing  "));
    }
}
