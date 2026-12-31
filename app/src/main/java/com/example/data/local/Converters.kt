package com.example.data.local

import androidx.room.TypeConverter
import com.example.model.ActivityCategory
import com.example.model.RecordSource

class Converters {
  @TypeConverter
  fun fromCategory(value: ActivityCategory?): String? = value?.name

  @TypeConverter
  fun toCategory(value: String?): ActivityCategory? =
    value?.let { runCatching { ActivityCategory.valueOf(it) }.getOrNull() }

  @TypeConverter
  fun fromSource(value: RecordSource): String = value.name

  @TypeConverter
  fun toSource(value: String): RecordSource =
    runCatching { RecordSource.valueOf(value) }.getOrDefault(RecordSource.MANUAL)
}
