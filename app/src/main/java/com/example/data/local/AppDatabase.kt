package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.model.ActivityCategory
import com.example.model.RecordSource

@Database(
  entities = [ActivityEntity::class, TimeRecordEntity::class, AppClassificationEntity::class],
  version = 1,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun timeAssetDao(): TimeAssetDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "time_asset_86400.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }

    val DEFAULT_ACTIVITIES =
      listOf(
        // 오프라인/학습 투자 (INVEST)
        ActivityEntity(
          name = "종이책 독서",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "종이 교재 공부",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "수학 공부",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "영어 공부",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "코딩",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "운동",
          category = ActivityCategory.INVEST,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        // 소비 (CONSUME)
        ActivityEntity(
          name = "SNS",
          category = ActivityCategory.CONSUME,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "게임",
          category = ActivityCategory.CONSUME,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "영상 시청",
          category = ActivityCategory.CONSUME,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        // 유지 (NEUTRAL)
        ActivityEntity(
          name = "수면",
          category = ActivityCategory.NEUTRAL,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "식사",
          category = ActivityCategory.NEUTRAL,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
        ActivityEntity(
          name = "휴식",
          category = ActivityCategory.NEUTRAL,
          source = RecordSource.MANUAL,
          isDefault = true,
        ),
      )

    /**
     * Reasonable default classifications for well-known Android apps.
     * Any app NOT in this list discovered via UsageStatsManager stays unclassified (category = null).
     */
    val DEFAULT_KNOWN_APP_RULES =
      listOf(
        AppClassificationEntity("com.google.android.youtube", "YouTube", ActivityCategory.CONSUME),
        AppClassificationEntity("com.instagram.android", "Instagram", ActivityCategory.CONSUME),
        AppClassificationEntity("com.zhiliaoapp.musically", "TikTok", ActivityCategory.CONSUME),
        AppClassificationEntity("com.netflix.mediaclient", "Netflix", ActivityCategory.CONSUME),
        AppClassificationEntity("com.twitter.android", "X (Twitter)", ActivityCategory.CONSUME),
        AppClassificationEntity("tv.twitch.android.app", "Twitch", ActivityCategory.CONSUME),
        AppClassificationEntity("com.navercorp.game.android.community", "치지직", ActivityCategory.CONSUME),
        AppClassificationEntity("com.duolingo", "Duolingo", ActivityCategory.INVEST),
        AppClassificationEntity("notion.id", "Notion", ActivityCategory.INVEST),
        AppClassificationEntity("com.ichi2.anki", "AnkiDroid", ActivityCategory.INVEST),
        AppClassificationEntity("com.samsung.android.app.notes", "Samsung Notes", ActivityCategory.INVEST),
        AppClassificationEntity("com.nhn.android.naverdic", "네이버 사전", ActivityCategory.INVEST),
        AppClassificationEntity("org.coursera.android", "Coursera", ActivityCategory.INVEST),
        AppClassificationEntity("com.kakao.talk", "카카오톡", ActivityCategory.NEUTRAL),
        AppClassificationEntity("com.nhn.android.nmap", "네이버 지도", ActivityCategory.NEUTRAL),
        AppClassificationEntity("com.skt.tmap.ku", "티맵", ActivityCategory.NEUTRAL),
      )
  }
}
