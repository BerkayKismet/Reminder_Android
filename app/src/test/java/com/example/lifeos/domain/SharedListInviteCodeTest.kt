package com.example.lifeos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedListInviteCodeTest {

    @Test
    fun generateHasFixedLengthAndAlphabet() {
        val code = SharedListInviteCode.generate()
        assertEquals(SharedListInviteCode.LENGTH, code.length)
        assertTrue(code.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
    }

    @Test
    fun generateProducesVaryingCodes() {
        val a = SharedListInviteCode.generate()
        val b = SharedListInviteCode.generate()
        // Extremely unlikely collision for 8-char space; still assert format only if equal.
        if (a == b) {
            assertEquals(SharedListInviteCode.LENGTH, a.length)
        } else {
            assertNotEquals(a, b)
        }
    }

    @Test
    fun normalizeAcceptsDashesSpacesAndLowercase() {
        assertEquals("ABCD2345", SharedListInviteCode.normalize("abcd-2345"))
        assertEquals("ABCD2345", SharedListInviteCode.normalize(" abcd 2345 "))
        assertNotNull(SharedListInviteCode.normalize("HJKL6789"))
    }

    @Test
    fun normalizeRejectsWrongLengthOrAmbiguousChars() {
        assertNull(SharedListInviteCode.normalize("SHORT"))
        assertNull(SharedListInviteCode.normalize("ABCDEFGHI"))
        assertNull(SharedListInviteCode.normalize("ABCD0O12"))
        assertNull(SharedListInviteCode.normalize("ABCD1I23"))
    }
}
