package com.snupkindeker.ezplorer.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMatcherTest {

    @Test fun wildcard_mp3_matches() {
        assertTrue(SearchMatcher.buildMatcher("*.mp3")("song.mp3"))
    }

    @Test fun wildcard_mp3_caseInsensitive() {
        assertTrue(SearchMatcher.buildMatcher("*.mp3")("song.MP3"))
    }

    @Test fun wildcard_mp3_doesNotMatchDoubleExtension() {
        assertFalse(SearchMatcher.buildMatcher("*.mp3")("song.mp3.bak"))
    }

    @Test fun wildcard_prefix_matches() {
        assertTrue(SearchMatcher.buildMatcher("photo_*.jpg")("photo_1.jpg"))
    }

    @Test fun wildcard_prefix_doesNotMatchOtherExt() {
        assertFalse(SearchMatcher.buildMatcher("photo_*.jpg")("photo_1.png"))
    }

    @Test fun questionMarks_matchExactLength() {
        assertTrue(SearchMatcher.buildMatcher("???.txt")("abc.txt"))
    }

    @Test fun questionMarks_tooShort() {
        assertFalse(SearchMatcher.buildMatcher("???.txt")("ab.txt"))
    }

    @Test fun questionMarks_tooLong() {
        assertFalse(SearchMatcher.buildMatcher("???.txt")("abcd.txt"))
    }

    @Test fun multipleTokens_allMustMatch() {
        assertTrue(SearchMatcher.buildMatcher("my song")("my_song.mp3"))
    }

    @Test fun multipleTokens_missingOne() {
        assertFalse(SearchMatcher.buildMatcher("my song")("m_s.mp3"))
    }

    @Test fun regexSpecialChars_escaped() {
        assertTrue(SearchMatcher.buildMatcher("A+B")("a+b.txt"))
        assertFalse(SearchMatcher.buildMatcher("A+B")("aab.txt"))
    }

    @Test fun questionMark_singleChar() {
        assertTrue(SearchMatcher.buildMatcher("file?.txt")("file1.txt"))
        assertFalse(SearchMatcher.buildMatcher("file?.txt")("file.txt"))
        assertFalse(SearchMatcher.buildMatcher("file?.txt")("file12.txt"))
    }

    @Test fun wildcard_tarGz() {
        assertTrue(SearchMatcher.buildMatcher("*.tar.gz")("archive.tar.gz"))
        assertFalse(SearchMatcher.buildMatcher("*.tar.gz")("archive.gz"))
    }

    @Test fun plainContains_caseInsensitive() {
        assertTrue(SearchMatcher.buildMatcher("SONG")("my_song.mp3"))
    }

    @Test fun plainContains_multipleWordsInAnyOrder() {
        assertTrue(SearchMatcher.buildMatcher("song my")("my_song.mp3"))
    }

    @Test fun plainContains_noPartialWordIssue() {
        assertFalse(SearchMatcher.buildMatcher("xyz")("song.mp3"))
    }
}