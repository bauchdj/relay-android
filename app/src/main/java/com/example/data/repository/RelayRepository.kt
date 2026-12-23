package com.example.data.repository

import android.net.Uri
import com.example.data.db.BatchMediaItemEntity
import com.example.data.db.BatchStatus
import com.example.data.db.GroupDestinationEntity
import com.example.data.db.QueueStepEntity
import com.example.data.db.ShareBatchDao
import com.example.data.db.ShareBatchEntity
import com.example.data.db.ShareBatchWithDetails
import com.example.data.db.ShareGroupDao
import com.example.data.db.ShareGroupEntity
import com.example.data.db.ShareGroupWithDestinations
import com.example.data.db.StepStatus
import com.example.data.media.MediaStager
import com.example.data.media.StagedMedia
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class DestinationSlot(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val packageName: String,
    val activityName: String,
    val appName: String
)

class RelayRepository(
    private val groupDao: ShareGroupDao,
    private val batchDao: ShareBatchDao,
    val mediaStager: MediaStager
) {
    val groups: Flow<List<ShareGroupWithDestinations>> = groupDao.observeGroupsWithDestinations()
    val batches: Flow<List<ShareBatchWithDetails>> = batchDao.observeBatchesWithDetails()

    fun observeBatch(batchId: Long): Flow<ShareBatchWithDetails?> =
        batchDao.observeBatchWithDetails(batchId)

    suspend fun getBatch(batchId: Long): ShareBatchWithDetails? =
        batchDao.getBatchWithDetails(batchId)

    suspend fun saveGroup(
        existingId: Long = 0L,
        name: String,
        colorKey: String,
        iconKey: String,
        slots: List<DestinationSlot>
    ): Long {
        val group = ShareGroupEntity(
            id = existingId,
            name = name.trim(),
            colorKey = colorKey,
            iconKey = iconKey,
            updatedAt = System.currentTimeMillis()
        )
        val entities = slots.mapIndexed { idx, slot ->
            GroupDestinationEntity(
                groupId = existingId,
                label = slot.label.trim().ifBlank { slot.appName },
                packageName = slot.packageName,
                activityName = slot.activityName,
                appName = slot.appName,
                sortOrder = idx
            )
        }
        return groupDao.upsertGroupWithDestinations(group, entities)
    }

    suspend fun duplicateGroup(groupWithDestinations: ShareGroupWithDestinations): Long {
        val copyName = "${groupWithDestinations.group.name} Copy"
        val slots = groupWithDestinations.orderedDestinations.map {
            DestinationSlot(
                label = it.label,
                packageName = it.packageName,
                activityName = it.activityName,
                appName = it.appName
            )
        }
        return saveGroup(
            existingId = 0L,
            name = copyName,
            colorKey = groupWithDestinations.group.colorKey,
            iconKey = groupWithDestinations.group.iconKey,
            slots = slots
        )
    }

    suspend fun deleteGroup(groupId: Long) {
        groupDao.deleteGroupById(groupId)
    }

    suspend fun stageDraftUris(
        uris: List<Uri>,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<StagedMedia> {
        return mediaStager.stageDraftUris(uris, onProgress)
    }

    suspend fun createBatchAndQueue(
        draftMedia: List<StagedMedia>,
        caption: String,
        slots: List<DestinationSlot>
    ): Pair<Long, List<StagedMedia>> {
        val batchKey = "batch_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val promoted = mediaStager.promoteDraftsToBatch(batchKey, draftMedia)
        val totalSize = promoted.sumOf { it.sizeBytes }
        val now = System.currentTimeMillis()

        val batch = ShareBatchEntity(
            caption = caption.trim(),
            createdAt = now,
            lastUsedAt = now,
            totalSizeBytes = totalSize,
            status = BatchStatus.IN_PROGRESS
        )

        val mediaEntities = promoted.mapIndexed { idx, item ->
            BatchMediaItemEntity(
                batchId = 0L,
                localPath = item.localPath,
                displayName = item.displayName,
                mimeType = item.mimeType,
                sizeBytes = item.sizeBytes,
                sortOrder = idx
            )
        }

        val stepEntities = slots.mapIndexed { idx, slot ->
            QueueStepEntity(
                batchId = 0L,
                label = slot.label.trim().ifBlank { slot.appName },
                packageName = slot.packageName,
                activityName = slot.activityName,
                appName = slot.appName,
                sortOrder = idx,
                status = StepStatus.PENDING
            )
        }

        val batchId = batchDao.createBatchWithDetails(batch, mediaEntities, stepEntities)
        return batchId to promoted
    }

    suspend fun markStepStatus(batchId: Long, stepId: Long, status: String) {
        val sentAt = if (status == StepStatus.SENT) System.currentTimeMillis() else null
        batchDao.updateStepStatus(stepId, status, sentAt)
        refreshBatchStatus(batchId)
    }

    suspend fun resetUnsentSteps(batchId: Long) {
        batchDao.resetUnsentSteps(batchId)
        batchDao.updateBatchStatus(batchId, BatchStatus.IN_PROGRESS)
    }

    suspend fun resetAllSteps(batchId: Long) {
        batchDao.resetAllStepsForBatch(batchId)
        batchDao.updateBatchStatus(batchId, BatchStatus.IN_PROGRESS)
    }

    suspend fun updateBatchCaption(batchId: Long, caption: String) {
        batchDao.updateBatchCaption(batchId, caption.trim())
    }

    private suspend fun refreshBatchStatus(batchId: Long) {
        val details = batchDao.getBatchWithDetails(batchId) ?: return
        val hasPending = details.steps.any { it.status == StepStatus.PENDING }
        val newStatus = if (hasPending) BatchStatus.IN_PROGRESS else BatchStatus.COMPLETED
        batchDao.updateBatchStatus(batchId, newStatus)
    }

    suspend fun deleteBatch(batchId: Long) {
        val paths = batchDao.getMediaPathsForBatch(batchId)
        batchDao.deleteBatchById(batchId)
        mediaStager.deleteFilesSafely(paths)
    }

    suspend fun clearAllBatches() {
        batchDao.deleteAllBatches()
        mediaStager.clearAllBatchFiles()
    }
}
