package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test

class AuthenticationAttemptsTest {
    @Test fun cancelledPromptCannotCancelOrCompleteTheRetry() {
        val attempts = AuthenticationAttempts()
        val cancelled = attempts.begin()
        assertTrue(attempts.finish(cancelled))
        val retry = attempts.begin()
        assertFalse(attempts.finish(cancelled))
        assertTrue(attempts.isCurrent(retry))
        assertTrue(attempts.finish(retry))
        assertFalse(attempts.finish(retry))
    }

    @Test fun successWaitingForResumeCannotCompleteAfterLockOrAnotherPrompt() {
        val attempts = AuthenticationAttempts()
        val waiting = attempts.begin()
        attempts.invalidate()
        assertFalse(attempts.finish(waiting))
        val retry = attempts.begin()
        assertFalse(attempts.finish(waiting))
        assertTrue(attempts.isCurrent(retry))
    }
}
