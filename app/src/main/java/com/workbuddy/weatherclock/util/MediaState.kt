package com.workbuddy.weatherclock.util

import android.media.session.PlaybackState

/** Single source of truth for "is a player currently playing". */
object MediaState {

    @JvmStatic
    fun isPlaying(state: Int?): Boolean = state == PlaybackState.STATE_PLAYING

    /** State after a play/pause press: playing toggles to paused and vice versa. */
    @JvmStatic
    fun toggled(isPlaying: Boolean): Boolean = !isPlaying
}
