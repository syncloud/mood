package org.syncloud.mood.engine.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseYearTest {

    @Test
    fun takesTheYearOfAReleaseDate() {
        listOf(
            ReleaseYearCase("1997-06-17", 1997),
            ReleaseYearCase("1997", 1997),
            ReleaseYearCase("2026-12", 2026),
            ReleaseYearCase("0000-00-00", 0),
            ReleaseYearCase("", 0),
            ReleaseYearCase("97", 0),
            ReleaseYearCase("abcd-01-01", 0),
            ReleaseYearCase("1850-01-01", 0),
            ReleaseYearCase("１９９７", 0),
            ReleaseYearCase("+199", 0),
        ).forEach { case ->
            assertEquals(case.date, case.year, ReleaseYear.of(case.date))
        }
    }
}
