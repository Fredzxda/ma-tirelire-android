package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test

class SessionGraceTest {
    @Test fun noBackgroundSessionCannotGrantAResume() {
        val grace=SessionGrace();assertFalse(grace.pending);assertFalse(grace.mayResume(1));assertEquals(0L,grace.remaining(1))
    }
    @Test fun returnsBeforeThirtySecondsAreAllowedButTheBoundaryIsNot() {
        val grace=SessionGrace();grace.leave(1_000)
        assertTrue(grace.mayResume(30_999));assertEquals(1L,grace.remaining(30_999))
        assertFalse(grace.mayResume(31_000));assertEquals(0L,grace.remaining(31_000))
        assertFalse(grace.mayResume(90_000))
    }
    @Test fun repeatedBackgroundEventsNeverExtendTheSameAbsence() {
        val grace=SessionGrace();grace.leave(1_000);grace.leave(20_000)
        assertEquals(11_000L,grace.remaining(20_000));assertFalse(grace.mayResume(31_000))
    }
    @Test fun resetInvalidatesTheOldWindowAndNewAbsenceStartsFresh() {
        val grace=SessionGrace();grace.leave(1_000);grace.reset()
        assertFalse(grace.pending);assertFalse(grace.mayResume(2_000))
        grace.leave(90_000);assertTrue(grace.mayResume(90_001));assertFalse(grace.mayResume(120_000))
    }
    @Test fun aBackwardClockFailsClosed() {
        val grace=SessionGrace();grace.leave(1_000)
        assertFalse(grace.mayResume(999));assertEquals(0L,grace.remaining(999))
    }
}
