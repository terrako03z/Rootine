package com.rootine.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RoutineEntity::class,
        RoutineScheduleEntity::class,
        TaskEntity::class,
        TaskAttachmentEntity::class,
        RoutineExecutionEntity::class,
        TaskExecutionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RootineDatabase : RoomDatabase() {
    abstract fun rootineDao(): RootineDao

    companion object {
        @Volatile
        private var INSTANCE: RootineDatabase? = null

        fun getInstance(context: Context): RootineDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RootineDatabase::class.java,
                    "rootine.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
