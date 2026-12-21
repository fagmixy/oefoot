package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "fixtures")
data class FixtureEntity(
  @PrimaryKey val id: String,
  val leagueKey: String,
  val priorityOrder: Int,
  val leagueLogoUrl: String?,
  val countryCode: String?,
  val countryFlagUrl: String?,
  val homeTeamAr: String,
  val homeTeamEn: String,
  val homeLogoUrl: String?,
  val awayTeamAr: String,
  val awayTeamEn: String,
  val awayLogoUrl: String?,
  val homeScore: Int?,
  val awayScore: Int?,
  val kickoffTime24: String,
  val kickoffEpochMillis: Long,
  val localDateCasablanca: String,
  val statusRaw: String,
  val minute: String?,
  val sourceIdsRaw: String? = null,
  val sourceSnapshotsJson: String? = null,
)

@Entity(tableName = "cache_meta")
data class CacheMetaEntity(
  @PrimaryKey val id: Int = 1,
  val lastUpdatedEpochMillis: Long,
  val sourceType: String,
  val sourceUrl: String,
  val matchCount: Int,
)

@Entity(tableName = "standings_cache")
data class StandingsEntity(
  @PrimaryKey val id: Int = 1,
  val payloadJson: String,
  val updatedAtEpochMillis: Long,
  val sourceType: String,
)

@Dao
interface FixtureDao {

  @Query("SELECT * FROM fixtures ORDER BY priorityOrder ASC, kickoffEpochMillis ASC")
  fun observeAllFixtures(): Flow<List<FixtureEntity>>

  @Query("SELECT * FROM cache_meta WHERE id = 1")
  fun observeMeta(): Flow<CacheMetaEntity?>

  @Query("SELECT COUNT(*) FROM fixtures")
  suspend fun countFixtures(): Int

  @Query("SELECT COUNT(*) FROM fixtures WHERE localDateCasablanca IN (:validDates)")
  suspend fun countInWindow(validDates: List<String>): Int

  @Query("DELETE FROM fixtures")
  suspend fun clearFixtures()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFixtures(items: List<FixtureEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMeta(meta: CacheMetaEntity)

  @Transaction
  suspend fun replaceAllFixtures(items: List<FixtureEntity>, meta: CacheMetaEntity) {
    clearFixtures()
    insertFixtures(items)
    upsertMeta(meta)
  }

  @Query("SELECT * FROM standings_cache WHERE id = 1")
  fun observeStandings(): Flow<StandingsEntity?>

  @Query("SELECT COUNT(*) FROM standings_cache")
  suspend fun countStandings(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStandings(entity: StandingsEntity)
}

@Database(
  entities = [FixtureEntity::class, CacheMetaEntity::class, StandingsEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class FixturesDatabase : RoomDatabase() {
  abstract fun fixtureDao(): FixtureDao

  companion object {
    @Volatile private var instance: FixturesDatabase? = null

    fun getInstance(context: Context): FixturesDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          FixturesDatabase::class.java,
          "oelive_fixtures.db",
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { instance = it }
      }
  }
}
