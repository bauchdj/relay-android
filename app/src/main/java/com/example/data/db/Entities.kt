package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

object BatchStatus {
    const val STAGED = "STAGED"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
}

object StepStatus {
    const val PENDING = "PENDING"
    const val SENT = "SENT"
    const val SKIPPED = "SKIPPED"
}

@Entity(tableName = "share_groups")
data class ShareGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorKey: String = "cobalt",
    val iconKey: String = "group",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "group_destinations",
    foreignKeys = [
        ForeignKey(
            entity = ShareGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class GroupDestinationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val label: String,
    val packageName: String,
    val activityName: String,
    val appName: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "share_batches")
data class ShareBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caption: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis(),
    val totalSizeBytes: Long = 0L,
    val status: String = BatchStatus.STAGED
)

@Entity(
    tableName = "batch_media_items",
    foreignKeys = [
        ForeignKey(
            entity = ShareBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class BatchMediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "queue_steps",
    foreignKeys = [
        ForeignKey(
            entity = ShareBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class QueueStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val label: String,
    val packageName: String,
    val activityName: String,
    val appName: String,
    val sortOrder: Int = 0,
    val status: String = StepStatus.PENDING,
    val sentAt: Long? = null
)

data class ShareGroupWithDestinations(
    @Embedded val group: ShareGroupEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val destinations: List<GroupDestinationEntity>
) {
    val orderedDestinations: List<GroupDestinationEntity>
        get() = destinations.sortedBy { it.sortOrder }
}

data class ShareBatchWithDetails(
    @Embedded val batch: ShareBatchEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "batchId"
    )
    val mediaItems: List<BatchMediaItemEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "batchId"
    )
    val steps: List<QueueStepEntity>
) {
    val orderedMedia: List<BatchMediaItemEntity>
        get() = mediaItems.sortedBy { it.sortOrder }

    val orderedSteps: List<QueueStepEntity>
        get() = steps.sortedBy { it.sortOrder }

    val sentCount: Int
        get() = steps.count { it.status == StepStatus.SENT }

    val skippedCount: Int
        get() = steps.count { it.status == StepStatus.SKIPPED }

    val pendingCount: Int
        get() = steps.count { it.status == StepStatus.PENDING }
}
