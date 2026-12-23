package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShareGroupEntity::class,
        GroupDestinationEntity::class,
        ShareBatchEntity::class,
        BatchMediaItemEntity::class,
        QueueStepEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RelayDatabase : RoomDatabase() {
    abstract fun shareGroupDao(): ShareGroupDao
    abstract fun shareBatchDao(): ShareBatchDao

    companion object {
        @Volatile
        private var INSTANCE: RelayDatabase? = null

        fun getInstance(context: Context): RelayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RelayDatabase::class.java,
                    "relay_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
