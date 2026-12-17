package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HomeItemEntity::class,
        FolderChildEntity::class,
        AppOverrideEntity::class,
        HiddenAppEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var instance: LauncherDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_overrides` (
                        `uniqueKey` TEXT NOT NULL,
                        `customLabel` TEXT,
                        `customIconType` TEXT,
                        `customIconValue` TEXT,
                        PRIMARY KEY(`uniqueKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hidden_apps` (
                        `uniqueKey` TEXT NOT NULL,
                        `hiddenAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`uniqueKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LauncherDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "aero_launcher.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
