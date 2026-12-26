package com.restandsip.app.data.repository

import com.restandsip.app.data.local.db.DailyLogDao
import com.restandsip.app.data.local.db.DailyLogEntity
import com.restandsip.app.data.local.db.WaterIntakeEntryEntity
import com.restandsip.app.data.local.db.toDomain
import com.restandsip.app.data.local.db.toEntity
import com.restandsip.app.domain.model.DailyLog
import com.restandsip.app.domain.model.WaterIntakeEntry
import com.restandsip.app.domain.repository.DailyLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Offline-first DailyLogRepository backed by Room.
 * Automatically switches date key when midnight passes so daily progress always resets cleanly.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DailyLogRepositoryImpl(
    private val dao: DailyLogDao,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val clockProvider: () -> Long = { System.currentTimeMillis() }
) : DailyLogRepository {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private fun todayKey(): String = todayProvider().format(dateFormatter)

    /**
     * Emits the current local date key and re-checks periodically so open screens
     * automatically roll over to a fresh day right after midnight.
     */
    private val currentDateKeyFlow: Flow<String> = flow {
        while (true) {
            emit(todayKey())
            delay(30_000L)
        }
    }.distinctUntilChanged()

    override fun observeTodayLog(): Flow<DailyLog> =
        currentDateKeyFlow.flatMapLatest { dateKey ->
            dao.observeLogByDate(dateKey).map { entity ->
                entity?.toDomain() ?: DailyLog(dateKey = dateKey)
            }
        }

    override fun observeRecentLogs(limitDays: Int): Flow<List<DailyLog>> =
        dao.observeRecentLogs(limitDays).map { list -> list.map { it.toDomain() } }

    override fun observeTodayWaterEntries(): Flow<List<WaterIntakeEntry>> =
        currentDateKeyFlow.flatMapLatest { dateKey ->
            dao.observeWaterEntriesForDate(dateKey).map { list -> list.map { it.toDomain() } }
        }

    override suspend fun getTodayLog(): DailyLog {
        val key = todayKey()
        return dao.getLogByDate(key)?.toDomain() ?: DailyLog(dateKey = key)
    }

    override suspend fun logWaterIntake(amountMl: Int, currentTargetMl: Int): DailyLog {
        val key = todayKey()
        val now = clockProvider()
        val existing = dao.getLogByDate(key) ?: DailyLogEntity(
            dateKey = key,
            waterTargetMl = currentTargetMl,
            updatedAtEpochMs = now
        )
        val updated = existing.copy(
            waterIntakeMl = existing.waterIntakeMl + amountMl,
            waterTargetMl = currentTargetMl,
            waterCupsCount = existing.waterCupsCount + 1,
            updatedAtEpochMs = now,
            isSynced = false
        )
        dao.upsertLog(updated)
        dao.insertWaterEntry(
            WaterIntakeEntryEntity(
                dateKey = key,
                amountMl = amountMl,
                timestampEpochMs = now
            )
        )
        return updated.toDomain()
    }

    override suspend fun undoLastWaterIntake(currentTargetMl: Int): DailyLog? {
        val key = todayKey()
        val latest = dao.getLatestWaterEntryForDate(key) ?: return null
        val existing = dao.getLogByDate(key) ?: return null
        dao.deleteWaterEntryById(latest.id)
        val updated = existing.copy(
            waterIntakeMl = (existing.waterIntakeMl - latest.amountMl).coerceAtLeast(0),
            waterTargetMl = currentTargetMl,
            waterCupsCount = (existing.waterCupsCount - 1).coerceAtLeast(0),
            updatedAtEpochMs = clockProvider(),
            isSynced = false
        )
        dao.upsertLog(updated)
        return updated.toDomain()
    }

    override suspend fun recordScreenBreakAlert(currentTargetMl: Int) {
        val key = todayKey()
        val now = clockProvider()
        val existing = dao.getLogByDate(key) ?: DailyLogEntity(
            dateKey = key,
            waterTargetMl = currentTargetMl,
            updatedAtEpochMs = now
        )
        dao.upsertLog(
            existing.copy(
                screenBreakAlertsCount = existing.screenBreakAlertsCount + 1,
                updatedAtEpochMs = now,
                isSynced = false
            )
        )
    }

    override suspend fun recordScreenBreakCompleted(currentTargetMl: Int) {
        val key = todayKey()
        val now = clockProvider()
        val existing = dao.getLogByDate(key) ?: DailyLogEntity(
            dateKey = key,
            waterTargetMl = currentTargetMl,
            updatedAtEpochMs = now
        )
        dao.upsertLog(
            existing.copy(
                screenBreaksCompleted = existing.screenBreaksCompleted + 1,
                updatedAtEpochMs = now,
                isSynced = false
            )
        )
    }

    override suspend fun ensureTodayLogExists(currentTargetMl: Int) {
        val key = todayKey()
        if (dao.getLogByDate(key) == null) {
            dao.upsertLog(
                DailyLogEntity(
                    dateKey = key,
                    waterIntakeMl = 0,
                    waterTargetMl = currentTargetMl,
                    updatedAtEpochMs = clockProvider(),
                    isSynced = false
                )
            )
        }
    }

    override suspend fun updateTodayTarget(targetMl: Int) {
        val key = todayKey()
        val now = clockProvider()
        val existing = dao.getLogByDate(key) ?: DailyLogEntity(
            dateKey = key,
            waterTargetMl = targetMl,
            updatedAtEpochMs = now
        )
        if (existing.waterTargetMl != targetMl) {
            dao.upsertLog(
                existing.copy(
                    waterTargetMl = targetMl,
                    updatedAtEpochMs = now,
                    isSynced = false
                )
            )
        }
    }

    override suspend fun getUnsyncedLogs(): List<DailyLog> =
        dao.getUnsyncedLogs().map { it.toDomain() }

    override suspend fun markLogsSynced(dateKeys: List<String>) {
        if (dateKeys.isNotEmpty()) {
            dao.markSynced(dateKeys)
        }
    }

    override suspend fun upsertRemoteLogs(remoteLogs: List<DailyLog>) {
        if (remoteLogs.isEmpty()) return
        val merged = remoteLogs.mapNotNull { remote ->
            val local = dao.getLogByDate(remote.dateKey)
            // Keep whichever version is newer; never overwrite newer unsynced local edits.
            if (local == null || (!local.isSynced && remote.updatedAtEpochMs > local.updatedAtEpochMs) ||
                (local.isSynced && remote.updatedAtEpochMs >= local.updatedAtEpochMs)
            ) {
                remote.copy(isSynced = true).toEntity()
            } else {
                null
            }
        }
        if (merged.isNotEmpty()) {
            dao.upsertLogs(merged)
        }
    }
}
