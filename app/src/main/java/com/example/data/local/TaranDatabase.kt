package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ServiceEntity::class,
        AreaEntity::class,
        BookingEntity::class,
        BookingHistoryEntity::class,
        PartnerProfileEntity::class,
        PartnerDocumentEntity::class,
        ComplaintEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TaranDatabase : RoomDatabase() {
    abstract fun dao(): TaranDao

    companion object {
        @Volatile
        private var INSTANCE: TaranDatabase? = null

        fun getInstance(context: Context): TaranDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaranDatabase::class.java,
                    "taran_midwife_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build().also { INSTANCE = it }
            }
    }
}
