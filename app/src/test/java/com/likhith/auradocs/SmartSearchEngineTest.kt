package com.likhith.auradocs

import com.likhith.auradocs.pipeline.SmartSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSearchEngineTest {

    @Test
    fun fuzzyMatchesCommonTypos() {
        assertTrue(SmartSearchEngine.scoreFields("adhar", title = "Aadhaar Card Front") > 0)
        assertTrue(SmartSearchEngine.scoreFields("pasport", title = "Passport Photo Studio") > 0)
        assertTrue(SmartSearchEngine.scoreFields("kompres", title = "Compress PDF") > 0)
    }

    @Test
    fun understandsEverydayAndTeluguSynonyms() {
        assertTrue(SmartSearchEngine.matchesTool("small pdf", "Reduce PDF Size", "Make PDF smaller"))
        assertTrue(SmartSearchEngine.matchesTool("join", "Merge PDFs", "Combine 2 files"))
        assertTrue(SmartSearchEngine.matchesTool("bg", "Passport Photos", "Change background"))
        assertTrue(SmartSearchEngine.matchesTool("సంతకం", "Draw Signature", "Sign with finger"))
        assertTrue(SmartSearchEngine.matchesTool("పాస్‌పోర్ట్", "Passport Photos", "2, 4, 6 or 8 copies"))
    }

    @Test
    fun ranksExactTitleAboveBodyMatch() {
        val titleHit = SmartSearchEngine.scoreFields("resume", title = "Resume 2026", bodyText = "")
        val bodyHit = SmartSearchEngine.scoreFields("resume", title = "Random Scan", bodyText = "this is my resume")
        assertTrue("title=$titleHit should beat body=$bodyHit", titleHit > bodyHit)
    }

    @Test
    fun extractsContextSnippetAroundMatch() {
        val snippet = SmartSearchEngine.extractSnippet(
            "Department of Computer Science Roll No 22B91A0512 Final Year Project",
            "22b91",
        )
        assertNotNull(snippet)
        assertTrue(snippet!!.contains("22B91A0512"))
        assertEquals(1, SmartSearchEngine.levenshtein("pasport", "passport", 3))
    }
}
