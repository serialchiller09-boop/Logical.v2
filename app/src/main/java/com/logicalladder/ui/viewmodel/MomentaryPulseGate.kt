package com.logicalladder.ui.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One in-flight momentary press per tag. A newer press or an explicit write
 * cancels the older release so it cannot clear the tag afterwards.
 */
class MomentaryPulseGate(private val scope: CoroutineScope) {
    private val jobs = mutableMapOf<String, Job>()
    private val generation = mutableMapOf<String, Int>()

    fun pulse(tag: String, holdMillis: Long, press: () -> Unit, release: () -> Unit) {
        jobs.remove(tag)?.cancel()
        press()
        val next = (generation[tag] ?: 0) + 1
        generation[tag] = next
        jobs[tag] = scope.launch {
            delay(holdMillis)
            if (generation[tag] == next) {
                release()
            }
        }
    }

    /** Drops a pending release without writing the tag. */
    fun cancel(tag: String) {
        generation[tag] = (generation[tag] ?: 0) + 1
        jobs.remove(tag)?.cancel()
    }
}
