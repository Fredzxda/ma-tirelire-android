package org.matirelire.android

/** Monotonic time only; this gate never grants access to a closed vault. */
internal class SessionGrace(private val timeoutMillis: Long = 30_000L) {
    init { require(timeoutMillis > 0) }
    private var leftAt: Long? = null
    val pending get() = leftAt != null
    fun leave(now: Long) { if(leftAt == null) leftAt = now }
    fun mayResume(now: Long): Boolean {
        val start = leftAt ?: return false
        return now >= start && now - start in 0 until timeoutMillis
    }
    fun remaining(now: Long): Long {
        val start = leftAt ?: return 0
        if(now < start) return 0
        return (timeoutMillis - (now - start)).coerceIn(0,timeoutMillis)
    }
    fun reset() { leftAt = null }
}
