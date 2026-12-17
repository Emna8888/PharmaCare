package com.pharmacare.app.common.sync

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the sync ProgressBar shows. */
sealed class SyncState {
    object Idle : SyncState()

    data class Running(val done: Int, val total: Int) : SyncState() {
        val percent: Int get() = if (total == 0) 0 else done * 100 / total
    }

    data class Finished(val at: Long) : SyncState()
    data class Failed(val message: String) : SyncState()
}

/**
 * Shared by both of us. Each owner registers their SyncTask once:
 *     SyncManager.register(MyTreatmentSyncTask(...))
 * The UI calls syncAll() (app start, pull-to-refresh, network back) and
 * observes `state` to drive the sync ProgressBar.
 */
object SyncManager {
    private val tasks = mutableListOf<SyncTask>()
    private val running = AtomicBoolean(false)
    private val _state = MutableStateFlow<SyncState>(SyncState.Idle)

    val state: StateFlow<SyncState> = _state.asStateFlow()

    fun register(task: SyncTask) {
        synchronized(tasks) {
            tasks.removeAll { it.name == task.name }
            tasks.add(task)
        }
    }

    suspend fun syncAll() {
        if (!running.compareAndSet(false, true)) return   // already syncing
        try {
            val snapshot = synchronized(tasks) { tasks.toList() }
            val total = snapshot.size * 2                   // push + pull per task
            var done = 0
            val errors = mutableListOf<String>()
            _state.value = SyncState.Running(done, total)

            for (task in snapshot) {
                try {
                    task.push()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errors.add("${task.name} push: ${e.message}")
                }
                done++
                _state.value = SyncState.Running(done, total)

                try {
                    task.pull()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errors.add("${task.name} pull: ${e.message}")
                }
                done++
                _state.value = SyncState.Running(done, total)
            }

            _state.value = if (errors.isEmpty()) {
                SyncState.Finished(System.currentTimeMillis())
            } else {
                SyncState.Failed(errors.joinToString("; "))
            }
        } finally {
            running.set(false)
        }
    }
}
