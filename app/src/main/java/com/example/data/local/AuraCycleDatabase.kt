package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PeriodCycleEntity::class, DailyLogEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AuraCycleDatabase : RoomDatabase() {
    abstract fun auraCycleDao(): AuraCycleDao

    companion object {
        @Volatile
        private var instance: AuraCycleDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_logs ADD COLUMN energy TEXT")
                db.execSQL("ALTER TABLE daily_logs ADD COLUMN discharge TEXT")
            }
        }

        /**
         * Explicit, non-destructive migration registry for schema versions.
         * Never enable fallbackToDestructiveMigration() so user logs always persist across updates.
         */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun getInstance(context: Context): AuraCycleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuraCycleDatabase::class.java,
                    "auracycle.db"
                )
                    .addMigrations(*MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
