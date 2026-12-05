package com.skar.worklog

import com.skar.worklog.data.FtsQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FtsQueryTest {
    @Test fun blankGivesNull() {
        assertNull(FtsQuery.build(""))
        assertNull(FtsQuery.build("   "))
        assertNull(FtsQuery.build("\"*-()"))
    }

    @Test fun wordsBecomePrefixTerms() {
        assertEquals("meet* bob*", FtsQuery.build("  Meet  Bob "))
    }

    @Test fun operatorsAndQuotesAreNeutralised() {
        assertEquals("a* or* b* not* c*", FtsQuery.build("a OR b NOT \"c\""))
        assertEquals("near* x*", FtsQuery.build("NEAR(x)"))
    }

    @Test fun keepsNonAsciiLettersAndDigits() {
        assertEquals("tööpäev* 2026*", FtsQuery.build("Tööpäev, 2026!"))
    }
}
