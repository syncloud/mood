package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class IntraOpThreadsTest {

    @Test
    fun callersPlusSharedWorkersFillTheCores() {
        listOf(
            ThreadCase("eight cores, four songs", cores = 8, concurrency = 4, expected = 5),
            ThreadCase("four cores, four songs", cores = 4, concurrency = 4, expected = 1),
            ThreadCase("more songs than cores", cores = 2, concurrency = 4, expected = 1),
            ThreadCase("one song gets every core", cores = 8, concurrency = 1, expected = 8),
            ThreadCase("no cores reported", cores = 0, concurrency = 4, expected = 1),
        ).forEach { case ->
            assertEquals(case.name, case.expected, IntraOpThreads.count(case.cores, case.concurrency))
        }
    }
}
