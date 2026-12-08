package com.skar.worklog.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.skar.worklog.AppContainer
import com.skar.worklog.data.Entry
import com.skar.worklog.data.LocationFix
import com.skar.worklog.data.locationFix
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class LocationStatus { Idle, Acquiring, Ready, Unavailable, PermissionDenied }

data class EditState(
    val loaded: Boolean = false,
    val timestamp: Long,
    /** Set once a task has ended. */
    val endTimestamp: Long? = null,
    /** A started task that has not ended yet. */
    val running: Boolean = false,
    val note: String = "",
    val includeLocation: Boolean = false,
    val location: LocationFix? = null,
    val locationStatus: LocationStatus = LocationStatus.Idle,
    val closed: Boolean = false,
)

class EditEntryViewModel(
    savedState: SavedStateHandle,
    private val container: AppContainer,
) : ViewModel() {

    private val entryId: Long = savedState.get<Long>("id") ?: -1L
    val isNew: Boolean = entryId <= 0
    private val zone: ZoneId = ZoneId.systemDefault()
    private var original: Entry? = null

    var state by mutableStateOf(
        EditState(timestamp = savedState.get<Long>("time")?.takeIf { it > 0 } ?: System.currentTimeMillis()),
    )
        private set

    /** Runs in the app scope so a fix that arrives after Save can still be attached. */
    private var locationJob: Deferred<LocationFix?>? = null

    init {
        viewModelScope.launch {
            state = if (isNew) {
                val settings = container.settings.settings.first()
                state.copy(loaded = true, includeLocation = settings.includeLocationByDefault)
            } else {
                val entry = container.entries.get(entryId)
                original = entry
                if (entry == null) {
                    state.copy(closed = true)
                } else {
                    val fix = entry.locationFix
                    state.copy(
                        loaded = true,
                        timestamp = entry.timestamp,
                        endTimestamp = entry.endTimestamp,
                        running = entry.running,
                        note = entry.note,
                        includeLocation = fix != null,
                        location = fix,
                        locationStatus = if (fix != null) LocationStatus.Ready else LocationStatus.Idle,
                    )
                }
            }
        }
    }

    val isDirty: Boolean
        get() {
            val o = original
            return if (o == null) {
                state.note.isNotBlank()
            } else {
                o.note != state.note || o.timestamp != state.timestamp ||
                    o.endTimestamp != state.endTimestamp ||
                    o.locationFix != state.location.takeIf { state.includeLocation }
            }
        }

    /** False when an ended task's end lies before its start. */
    val endValid: Boolean
        get() = state.endTimestamp.let { it == null || it >= state.timestamp }

    fun hasLocationPermission() = container.location.hasPermission()

    fun setNote(value: String) {
        state = state.copy(note = value)
    }

    fun setDate(date: LocalDate) {
        state = state.copy(timestamp = withDate(state.timestamp, date))
    }

    fun setTime(hour: Int, minute: Int) {
        state = state.copy(timestamp = withTime(state.timestamp, hour, minute))
    }

    fun setNow() {
        state = state.copy(timestamp = System.currentTimeMillis())
    }

    fun setEndDate(date: LocalDate) {
        val end = state.endTimestamp ?: return
        state = state.copy(endTimestamp = withDate(end, date))
    }

    fun setEndTime(hour: Int, minute: Int) {
        val end = state.endTimestamp ?: return
        state = state.copy(endTimestamp = withTime(end, hour, minute))
    }

    fun setEndNow() {
        if (state.endTimestamp == null) return
        state = state.copy(endTimestamp = System.currentTimeMillis())
    }

    private fun withDate(millis: Long, date: LocalDate): Long =
        Instant.ofEpochMilli(millis).atZone(zone).with(date).toInstant().toEpochMilli()

    private fun withTime(millis: Long, hour: Int, minute: Int): Long =
        Instant.ofEpochMilli(millis).atZone(zone)
            .withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            .toInstant().toEpochMilli()

    /** Call with true only once location permission is granted. */
    fun setIncludeLocation(include: Boolean) {
        if (include) {
            state = state.copy(includeLocation = true)
            if (state.location == null) startLocation()
        } else {
            locationJob?.cancel()
            locationJob = null
            state = state.copy(includeLocation = false, location = null, locationStatus = LocationStatus.Idle)
        }
        if (isNew) rememberLocationChoice(include)
    }

    fun onLocationPermissionDenied() {
        state = state.copy(includeLocation = false, locationStatus = LocationStatus.PermissionDenied)
        if (isNew) rememberLocationChoice(false)
    }

    private fun rememberLocationChoice(include: Boolean) {
        container.appScope.launch { container.settings.setIncludeLocationByDefault(include) }
    }

    private fun startLocation() {
        state = state.copy(locationStatus = LocationStatus.Acquiring)
        val job = container.appScope.async { container.location.current() }
        locationJob = job
        viewModelScope.launch {
            val fix = job.await()
            if (locationJob !== job || !state.includeLocation) return@launch
            state = if (fix != null) {
                state.copy(location = fix, locationStatus = LocationStatus.Ready)
            } else {
                state.copy(locationStatus = LocationStatus.Unavailable)
            }
        }
    }

    /** New entry only: saves it as a running task. */
    fun start() {
        if (!isNew) return
        state = state.copy(running = true, endTimestamp = null)
        save()
    }

    /** Running task only: stamps the end now and saves any other edits with it. */
    fun endNow() {
        if (!state.running) return
        state = state.copy(running = false, endTimestamp = maxOf(System.currentTimeMillis(), state.timestamp))
        save()
    }

    fun save() {
        val s = state
        if (!s.loaded || s.closed || !endValid) return
        val fix = s.location.takeIf { s.includeLocation }
        val pending = locationJob.takeIf { s.includeLocation && fix == null && it?.isActive == true }
        val entries = container.entries
        val base = original
        container.appScope.launch {
            val id = if (base == null) {
                entries.insert(
                    Entry(
                        timestamp = s.timestamp,
                        endTimestamp = s.endTimestamp,
                        running = s.running,
                        note = s.note.trim(),
                        latitude = fix?.latitude,
                        longitude = fix?.longitude,
                        accuracy = fix?.accuracy,
                    ),
                )
            } else {
                entries.update(
                    base.copy(
                        timestamp = s.timestamp,
                        endTimestamp = s.endTimestamp,
                        running = s.running,
                        note = s.note.trim(),
                        latitude = fix?.latitude,
                        longitude = fix?.longitude,
                        accuracy = fix?.accuracy,
                    ),
                )
                base.id
            }
            pending?.await()?.let { entries.setLocation(id, it) }
        }
        state = s.copy(closed = true)
    }

    fun delete() {
        val id = original?.id ?: return
        locationJob?.cancel()
        container.appScope.launch { container.entries.delete(id) }
        state = state.copy(closed = true)
    }

    fun discard() {
        locationJob?.cancel()
        state = state.copy(closed = true)
    }
}
