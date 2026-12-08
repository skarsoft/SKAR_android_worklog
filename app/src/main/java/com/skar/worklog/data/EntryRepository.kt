package com.skar.worklog.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

data class EntryFilter(
    val query: String = "",
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val withLocation: Boolean = false,
) {
    val isActive: Boolean get() = query.isNotBlank() || from != null || to != null || withLocation
}

class EntryRepository(private val dao: EntryDao) {

    fun paged(filter: EntryFilter, zone: ZoneId = ZoneId.systemDefault()): Flow<PagingData<Entry>> {
        val from = filter.from?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE
        val to = filter.to?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE
        val match = FtsQuery.build(filter.query)
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                initialLoadSize = PAGE_SIZE * 2,
                enablePlaceholders = false,
            ),
        ) {
            if (match == null) dao.paged(from, to, filter.withLocation)
            else dao.pagedMatching(match, from, to, filter.withLocation)
        }.flow
    }

    suspend fun get(id: Long): Entry? = dao.get(id)
    suspend fun insert(entry: Entry): Long = dao.insert(entry)
    suspend fun update(entry: Entry) = dao.update(entry)
    suspend fun delete(id: Long) = dao.delete(id)
    fun runningTasks(): Flow<List<Entry>> = dao.runningTasks()
    suspend fun endTask(id: Long, at: Long = System.currentTimeMillis()) = dao.endTask(id, at)
    suspend fun reopenTask(id: Long) = dao.reopenTask(id)
    suspend fun setLocation(id: Long, fix: LocationFix) =
        dao.setLocation(id, fix.latitude, fix.longitude, fix.accuracy)

    private companion object {
        const val PAGE_SIZE = 50
    }
}

data class LocationFix(val latitude: Double, val longitude: Double, val accuracy: Float?)

val Entry.locationFix: LocationFix?
    get() = if (latitude != null && longitude != null) LocationFix(latitude, longitude, accuracy) else null
