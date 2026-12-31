package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeAssetDao {

  // Activities
  @Query("SELECT * FROM activities ORDER BY isDefault DESC, createdAt ASC, id ASC")
  fun observeAllActivities(): Flow<List<ActivityEntity>>

  @Query("SELECT * FROM activities ORDER BY isDefault DESC, createdAt ASC, id ASC")
  suspend fun getAllActivitiesOnce(): List<ActivityEntity>

  @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
  suspend fun getActivityById(id: Long): ActivityEntity?

  @Query("SELECT * FROM activities WHERE packageName = :packageName LIMIT 1")
  suspend fun getActivityByPackageName(packageName: String): ActivityEntity?

  @Query("SELECT COUNT(*) FROM activities")
  suspend fun getActivityCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertActivity(activity: ActivityEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertActivities(activities: List<ActivityEntity>)

  @Update
  suspend fun updateActivity(activity: ActivityEntity)

  @Delete
  suspend fun deleteActivity(activity: ActivityEntity)

  // Time Records
  @Query("SELECT * FROM time_records WHERE date = :date ORDER BY startTime DESC")
  fun observeRecordsForDate(date: String): Flow<List<TimeRecordEntity>>

  @Query("SELECT * FROM time_records WHERE date = :date ORDER BY startTime ASC")
  suspend fun getRecordsForDateOnce(date: String): List<TimeRecordEntity>

  @Query("SELECT * FROM time_records WHERE date IN (:dates) ORDER BY startTime ASC")
  fun observeRecordsForDates(dates: List<String>): Flow<List<TimeRecordEntity>>

  @Query("SELECT * FROM time_records ORDER BY startTime DESC")
  fun observeAllRecords(): Flow<List<TimeRecordEntity>>

  @Query("SELECT * FROM time_records WHERE id = :id LIMIT 1")
  suspend fun getRecordById(id: Long): TimeRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecord(record: TimeRecordEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecords(records: List<TimeRecordEntity>)

  @Update
  suspend fun updateRecord(record: TimeRecordEntity)

  @Delete
  suspend fun deleteRecord(record: TimeRecordEntity)

  @Query("DELETE FROM time_records WHERE id = :recordId")
  suspend fun deleteRecordById(recordId: Long)

  @Query("DELETE FROM time_records WHERE date = :date AND source = 'AUTO_APP'")
  suspend fun deleteAutoAppRecordsForDate(date: String)

  @Query("DELETE FROM time_records")
  suspend fun clearAllTimeRecords()

  // App Classification Rules
  @Query("SELECT * FROM app_classifications ORDER BY lastSeenSeconds DESC, appName ASC")
  fun observeAppClassifications(): Flow<List<AppClassificationEntity>>

  @Query("SELECT * FROM app_classifications")
  suspend fun getAppClassificationsOnce(): List<AppClassificationEntity>

  @Query("SELECT * FROM app_classifications WHERE packageName = :packageName LIMIT 1")
  suspend fun getAppClassification(packageName: String): AppClassificationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAppClassification(rule: AppClassificationEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAppClassificationsIgnore(rules: List<AppClassificationEntity>)
}
