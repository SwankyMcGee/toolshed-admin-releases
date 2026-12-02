package com.learningtoolshed.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/* The update banner decides "newer" from version names whenever a
   release was published without the `versionCode:` line. That
   comparison used to be done on a made-up number (v1.15 → 1015 against
   a real versionCode of 16), so the same build was offered forever.
   These pin the name comparison down. JSON parsing isn't tested here:
   org.json is Android's, and on the JVM it is only a stub. */

class UpdateCheckerTest {

    private fun cmp(a: String, b: String) = UpdateChecker.compareVersionNames(a, b)

    @Test
    fun `a higher minor is newer even when it is longer`() {
        assertTrue(cmp("1.15", "1.9") > 0)
        assertTrue(cmp("1.9", "1.15") < 0)
    }

    @Test
    fun `the same version is not newer`() {
        assertEquals(0, cmp("1.15", "1.15"))
    }

    @Test
    fun `missing parts count as zero`() {
        assertEquals(0, cmp("1.2", "1.2.0"))
        assertTrue(cmp("1.2.1", "1.2") > 0)
    }

    @Test
    fun `a major bump wins over any minor`() {
        assertTrue(cmp("2.0", "1.99") > 0)
    }

    @Test
    fun `junk in a part reads as zero instead of throwing`() {
        assertTrue(cmp("1.16-beta", "1.15") > 0)
        assertEquals(0, cmp("", ""))
    }
}
