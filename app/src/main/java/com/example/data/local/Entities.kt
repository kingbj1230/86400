package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.Activity
import com.example.model.ActivityCategory
import com.example.model.AppClassificationRule
import com.example.model.RecordSource
import com.example.model.TimeRecord

@Entity(tableName = "activities")
data class ActivityEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val category: ActivityCategory,
  val source: RecordSource = RecordSource.MANUAL,
  val packageName: String? = null,
  val isDefault: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "time_records",
  foreignKeys =
    [
      ForeignKey(
        entity = ActivityEntity::class,
        parentColumns = ["id"],
        childColumns = ["activityId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("activityId"), Index("date")],
)
data class TimeRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val activityId: Long,
  val startTime: Long,
  val endTime: Long,
  val duration: Long,
  val source: RecordSource,
  val date: String,
)

@Entity(tableName = "app_classifications")
data class AppClassificationEntity(
  @PrimaryKey val packageName: String,
  val appName: String,
  val category: ActivityCategory?,
  val isExcluded: Boolean = false,
  val lastSeenSeconds: Long = 0L,
)

fun ActivityEntity.toDomain(): Activity =
  Activity(
    id = id,
    name = name,
    category = category,
    source = source,
    packageName = packageName,
    isDefault = isDefault,
  )

fun Activity.toEntity(): ActivityEntity =
  ActivityEntity(
    id = id,
    name = name,
    category = category,
    source = source,
    packageName = packageName,
    isDefault = isDefault,
  )

fun TimeRecordEntity.toDomain(): TimeRecord =
  TimeRecord(
    id = id,
    activityId = activityId,
    startTime = startTime,
    endTime = endTime,
    duration = duration,
    source = source,
    date = date,
  )

fun TimeRecord.toEntity(): TimeRecordEntity =
  TimeRecordEntity(
    id = id,
    activityId = activityId,
    startTime = startTime,
    endTime = endTime,
    duration = duration,
    source = source,
    date = date,
  )

fun AppClassificationEntity.toDomain(): AppClassificationRule =
  AppClassificationRule(
    packageName = packageName,
    appName = appName,
    category = category,
    isExcluded = isExcluded,
    lastSeenSeconds = lastSeenSeconds,
  )

fun AppClassificationRule.toEntity(): AppClassificationEntity =
  AppClassificationEntity(
    packageName = packageName,
    appName = appName,
    category = category,
    isExcluded = isExcluded,
    lastSeenSeconds = lastSeenSeconds,
  )
