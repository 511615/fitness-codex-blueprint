package com.example.workoutapp.core.database

import com.example.workoutapp.core.model.SyncEntityType
import com.example.workoutapp.core.model.SyncState

suspend fun SyncQueueDao.enqueue(
    entityType: SyncEntityType,
    entityId: String,
    nowEpochMillis: Long,
) {
    val existing = getByEntity(entityType = entityType.name, entityId = entityId)
    val entity =
        if (existing == null) {
            SyncQueueEntity(
                entityType = entityType.name,
                entityId = entityId,
                syncState = SyncState.PENDING.name,
                attemptCount = 0,
                queuedAtEpochMillis = nowEpochMillis,
                updatedAtEpochMillis = nowEpochMillis,
            )
        } else {
            existing.copy(
                syncState = SyncState.PENDING.name,
                updatedAtEpochMillis = nowEpochMillis,
                lastErrorMessage = null,
            )
        }
    insert(entity)
}
