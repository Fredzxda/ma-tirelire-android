package org.matirelire.android

/** Only the current Android prompt may finish or change authentication UI state. */
internal class AuthenticationAttempts {
    private var generation = 0L
    private var active = false

    fun begin(): Long { generation++; active = true; return generation }
    fun isCurrent(ticket: Long): Boolean = active && ticket == generation
    fun finish(ticket: Long): Boolean {
        if (!isCurrent(ticket)) return false
        active = false
        return true
    }
    fun invalidate() { generation++; active = false }
}
