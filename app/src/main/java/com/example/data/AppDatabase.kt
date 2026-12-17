package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SemesterEntity::class,
        SubjectEntity::class,
        AttendanceLogEntity::class,
        ActionHistoryEntity::class,
        HolidayEntity::class,
        AppSettingsEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subjects ADD COLUMN odMlClasses INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN countOdMlAsPresent INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN semesterEndDateMillis INTEGER")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN remainingWorkingDays INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS semesters (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        isArchived INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        archivedAt INTEGER
                    )
                    """.trimIndent(),
                )
                val now = System.currentTimeMillis()
                db.execSQL(
                    "INSERT INTO semesters (id, name, isArchived, createdAt, archivedAt) VALUES (1, 'Semester 3', 0, $now, NULL)",
                )
                db.execSQL("ALTER TABLE subjects ADD COLUMN semesterId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE subjects ADD COLUMN periodWeight INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE attendance_logs ADD COLUMN semesterId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE attendance_logs ADD COLUMN delta INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN condonationPercentage INTEGER NOT NULL DEFAULT 65")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN activeSemesterId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 18")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS action_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        semesterId INTEGER NOT NULL DEFAULT 1,
                        subjectId INTEGER NOT NULL,
                        subjectName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        delta INTEGER NOT NULL,
                        createdLogId INTEGER,
                        isReverted INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS holidays (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateKey TEXT NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        label TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("ALTER TABLE app_settings ADD COLUMN languageCode TEXT NOT NULL DEFAULT 'en'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subjects ADD COLUMN facultyName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN roomNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subjects ADD COLUMN resourceLink TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN accentTheme TEXT NOT NULL DEFAULT 'ELECTRIC_BLUE'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bunksmart_database",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
