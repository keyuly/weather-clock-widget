package com.workbuddy.weatherclock.util

/** Pure arithmetic for media seek commands, kept free of Android types so it can be unit tested. */
object SeekUtil {

    const val SEEK_MS = 15_000L

    /**
     * Compute the target position for a relative seek.
     *
     * @param positionMs last reported playback position, or a negative value when unavailable
     * @param deltaMs    signed offset, e.g. -15000 for rewind 15s
     * @param elapsedMs  time elapsed since the position was reported (only while playing)
     * @return the clamped target, or -1 when the player did not report a position
     */
    fun targetPosition(positionMs: Long, deltaMs: Long, elapsedMs: Long = 0L): Long {
        if (positionMs < 0L) return -1L
        val current = positionMs + elapsedMs.coerceAtLeast(0L)
        return (current + deltaMs).coerceAtLeast(0L)
    }
}
