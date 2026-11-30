package com.example.database.converter

import androidx.room.TypeConverter
import com.example.data.model.VerificationStatus

class DatabaseConverters {
  @TypeConverter
  fun fromVerificationStatus(status: VerificationStatus): String = status.name

  @TypeConverter
  fun toVerificationStatus(value: String): VerificationStatus =
    VerificationStatus.fromName(value)
}
