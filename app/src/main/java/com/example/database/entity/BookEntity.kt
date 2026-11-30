package com.example.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.VerificationStatus

@Entity(tableName = "books")
data class BookEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val grade: Int,
  val subject: String,
  val part: String,
  val edition: String,
  val source: String,
  val addedDate: Long,
  val verificationStatus: VerificationStatus,
  val localFilePath: String = "",
  val lastReadPage: Int = -1,
  val totalPages: Int = 0,
  val stableId: String = "",
  val sha256: String = "",
  val contentVersion: String = "1.0",
  val verificationNotes: String = "",
)
