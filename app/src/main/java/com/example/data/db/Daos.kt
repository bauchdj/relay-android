package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShareGroupDao {
    @Transaction
    @Query("SELECT * FROM share_groups ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeGroupsWithDestinations(): Flow<List<ShareGroupWithDestinations>>

    @Transaction
    @Query("SELECT * FROM share_groups WHERE id = :groupId")
    suspend fun getGroupWithDestinations(groupId: Long): ShareGroupWithDestinations?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: ShareGroupEntity): Long

    @Update
    suspend fun updateGroup(group: ShareGroupEntity)

    @Query("DELETE FROM share_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDestinations(destinations: List<GroupDestinationEntity>)

    @Query("DELETE FROM group_destinations WHERE groupId = :groupId")
    suspend fun deleteDestinationsForGroup(groupId: Long)

    @Transaction
    suspend fun upsertGroupWithDestinations(
        group: ShareGroupEntity,
        destinations: List<GroupDestinationEntity>
    ): Long {
        val groupId = if (group.id == 0L) {
            insertGroup(group)
        } else {
            updateGroup(group.copy(updatedAt = System.currentTimeMillis()))
            deleteDestinationsForGroup(group.id)
            group.id
        }
        val mapped = destinations.mapIndexed { index, dest ->
            dest.copy(id = 0, groupId = groupId, sortOrder = index)
        }
        if (mapped.isNotEmpty()) {
            insertDestinations(mapped)
        }
        return groupId
    }
}

@Dao
interface ShareBatchDao {
    @Transaction
    @Query("SELECT * FROM share_batches ORDER BY lastUsedAt DESC")
    fun observeBatchesWithDetails(): Flow<List<ShareBatchWithDetails>>

    @Transaction
    @Query("SELECT * FROM share_batches WHERE id = :batchId")
    fun observeBatchWithDetails(batchId: Long): Flow<ShareBatchWithDetails?>

    @Transaction
    @Query("SELECT * FROM share_batches WHERE id = :batchId")
    suspend fun getBatchWithDetails(batchId: Long): ShareBatchWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: ShareBatchEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItems(items: List<BatchMediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<QueueStepEntity>)

    @Query("UPDATE share_batches SET status = :status, lastUsedAt = :lastUsedAt WHERE id = :batchId")
    suspend fun updateBatchStatus(batchId: Long, status: String, lastUsedAt: Long = System.currentTimeMillis())

    @Query("UPDATE share_batches SET caption = :caption, lastUsedAt = :lastUsedAt WHERE id = :batchId")
    suspend fun updateBatchCaption(batchId: Long, caption: String, lastUsedAt: Long = System.currentTimeMillis())

    @Query("UPDATE queue_steps SET status = :status, sentAt = :sentAt WHERE id = :stepId")
    suspend fun updateStepStatus(stepId: Long, status: String, sentAt: Long?)

    @Query("UPDATE queue_steps SET status = :status, sentAt = NULL WHERE batchId = :batchId")
    suspend fun resetAllStepsForBatch(batchId: Long, status: String = StepStatus.PENDING)

    @Query("UPDATE queue_steps SET status = :pendingStatus, sentAt = NULL WHERE batchId = :batchId AND status != :sentStatus")
    suspend fun resetUnsentSteps(
        batchId: Long,
        pendingStatus: String = StepStatus.PENDING,
        sentStatus: String = StepStatus.SENT
    )

    @Query("DELETE FROM share_batches WHERE id = :batchId")
    suspend fun deleteBatchById(batchId: Long)

    @Query("DELETE FROM share_batches")
    suspend fun deleteAllBatches()

    @Query("SELECT localPath FROM batch_media_items WHERE batchId = :batchId")
    suspend fun getMediaPathsForBatch(batchId: Long): List<String>

    @Query("SELECT localPath FROM batch_media_items")
    suspend fun getAllMediaPaths(): List<String>

    @Transaction
    suspend fun createBatchWithDetails(
        batch: ShareBatchEntity,
        mediaItems: List<BatchMediaItemEntity>,
        steps: List<QueueStepEntity>
    ): Long {
        val batchId = insertBatch(batch)
        if (mediaItems.isNotEmpty()) {
            insertMediaItems(
                mediaItems.mapIndexed { index, item ->
                    item.copy(id = 0, batchId = batchId, sortOrder = index)
                }
            )
        }
        if (steps.isNotEmpty()) {
            insertSteps(
                steps.mapIndexed { index, step ->
                    step.copy(id = 0, batchId = batchId, sortOrder = index)
                }
            )
        }
        return batchId
    }
}
