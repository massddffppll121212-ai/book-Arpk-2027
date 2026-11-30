package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.database.converter.DatabaseConverters
import com.example.database.dao.AiTutorMessageDao
import com.example.database.dao.AudioRecordingDao
import com.example.database.dao.BookDao
import com.example.database.dao.CurriculumAssetDao
import com.example.database.dao.LessonDao
import com.example.database.dao.PageDao
import com.example.database.dao.UnitDao
import com.example.database.entity.AiModelConfigEntity
import com.example.database.entity.AiTutorMessageEntity
import com.example.database.entity.AudioRecordingEntity
import com.example.database.entity.BookEntity
import com.example.database.entity.ContentVersionEntity
import com.example.database.entity.ExerciseEntity
import com.example.database.entity.IllustrationEntity
import com.example.database.entity.LessonEntity
import com.example.database.entity.PageEntity
import com.example.database.entity.UnitEntity

@Database(
  entities =
    [
      BookEntity::class,
      UnitEntity::class,
      LessonEntity::class,
      PageEntity::class,
      AudioRecordingEntity::class,
      IllustrationEntity::class,
      ExerciseEntity::class,
      ContentVersionEntity::class,
      AiModelConfigEntity::class,
      AiTutorMessageEntity::class,
    ],
  version = 4,
  exportSchema = false,
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun bookDao(): BookDao
  abstract fun unitDao(): UnitDao
  abstract fun lessonDao(): LessonDao
  abstract fun pageDao(): PageDao
  abstract fun audioRecordingDao(): AudioRecordingDao
  abstract fun curriculumAssetDao(): CurriculumAssetDao
  abstract fun aiTutorMessageDao(): AiTutorMessageDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `units` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `bookId` INTEGER,
              `grade` INTEGER NOT NULL,
              `subject` TEXT NOT NULL,
              `unitNumber` INTEGER NOT NULL,
              `title` TEXT NOT NULL,
              `startPage` INTEGER NOT NULL,
              `endPage` INTEGER NOT NULL,
              `verificationStatus` TEXT NOT NULL
            )
            """
              .trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `lessons` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `unitId` INTEGER NOT NULL,
              `bookId` INTEGER,
              `grade` INTEGER NOT NULL,
              `subject` TEXT NOT NULL,
              `lessonNumber` INTEGER NOT NULL,
              `title` TEXT NOT NULL,
              `startPage` INTEGER NOT NULL,
              `endPage` INTEGER NOT NULL,
              `verificationStatus` TEXT NOT NULL
            )
            """
              .trimIndent()
          )
        }
      }

    val MIGRATION_2_3: Migration =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `books` ADD COLUMN `stableId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `books` ADD COLUMN `sha256` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `books` ADD COLUMN `contentVersion` TEXT NOT NULL DEFAULT '1.0'")
          db.execSQL("ALTER TABLE `books` ADD COLUMN `verificationNotes` TEXT NOT NULL DEFAULT ''")

          db.execSQL("ALTER TABLE `units` ADD COLUMN `stableId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `units` ADD COLUMN `contentVersion` TEXT NOT NULL DEFAULT '1.0'")

          db.execSQL("ALTER TABLE `lessons` ADD COLUMN `stableId` TEXT NOT NULL DEFAULT ''")
          db.execSQL(
            "ALTER TABLE `lessons` ADD COLUMN `contentVersion` TEXT NOT NULL DEFAULT '1.0'"
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `pages` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `bookId` INTEGER NOT NULL,
              `unitId` INTEGER,
              `lessonId` INTEGER,
              `pageNumber` INTEGER NOT NULL,
              `extractedText` TEXT NOT NULL,
              `summaryNote` TEXT NOT NULL,
              `contentVersion` TEXT NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `audio_recordings` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `bookId` INTEGER,
              `unitId` INTEGER,
              `lessonId` INTEGER,
              `pageNumber` INTEGER,
              `grade` INTEGER NOT NULL,
              `subject` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `scopeType` TEXT NOT NULL,
              `sourceType` TEXT NOT NULL,
              `localFilePath` TEXT NOT NULL,
              `transcriptSegment` TEXT NOT NULL,
              `durationMs` INTEGER NOT NULL,
              `isOfflineCached` INTEGER NOT NULL,
              `verificationStatus` TEXT NOT NULL,
              `addedDate` INTEGER NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `illustrations` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `bookId` INTEGER NOT NULL,
              `lessonId` INTEGER,
              `pageNumber` INTEGER NOT NULL,
              `caption` TEXT NOT NULL,
              `localImagePath` TEXT NOT NULL,
              `verificationStatus` TEXT NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `exercises` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `bookId` INTEGER,
              `unitId` INTEGER,
              `lessonId` INTEGER,
              `pageNumber` INTEGER,
              `questionText` TEXT NOT NULL,
              `exerciseType` TEXT NOT NULL,
              `sourceRef` TEXT NOT NULL,
              `verificationStatus` TEXT NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `content_versions` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `bookId` INTEGER NOT NULL,
              `versionLabel` TEXT NOT NULL,
              `sha256` TEXT NOT NULL,
              `sourceDescription` TEXT NOT NULL,
              `verificationStatus` TEXT NOT NULL,
              `notes` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_models` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `modelKey` TEXT NOT NULL,
              `displayName` TEXT NOT NULL,
              `purpose` TEXT NOT NULL,
              `isActive` INTEGER NOT NULL,
              `requiresCloudConsent` INTEGER NOT NULL
            )
            """
              .trimIndent()
          )

          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ai_tutor_messages` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `stableId` TEXT NOT NULL,
              `grade` INTEGER NOT NULL,
              `subject` TEXT NOT NULL,
              `lessonId` INTEGER,
              `mode` TEXT NOT NULL,
              `role` TEXT NOT NULL,
              `text` TEXT NOT NULL,
              `isPlaceholder` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """
              .trimIndent()
          )
        }
      }

    val MIGRATION_3_4: Migration =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `units` ADD COLUMN `printedStartPage` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `units` ADD COLUMN `printedEndPage` INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE `units` ADD COLUMN `isPageMappingConfirmed` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "ALTER TABLE `units` ADD COLUMN `part` TEXT NOT NULL DEFAULT 'الجزء الأول'"
          )

          db.execSQL("ALTER TABLE `lessons` ADD COLUMN `printedStartPage` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `lessons` ADD COLUMN `printedEndPage` INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE `lessons` ADD COLUMN `isPageMappingConfirmed` INTEGER NOT NULL DEFAULT 1"
          )
          db.execSQL(
            "ALTER TABLE `lessons` ADD COLUMN `part` TEXT NOT NULL DEFAULT 'الجزء الأول'"
          )
        }
      }

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "yemen_curricula.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
              .build()
              .also { instance = it }
        }
  }
}
