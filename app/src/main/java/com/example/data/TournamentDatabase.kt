package com.example.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tournament_meta")
data class TournamentMetaEntity(
    @PrimaryKey val id: Int = 1,
    val matchCount: Int = 2,
    val customPosterPath: String? = null,
)

@Entity(tableName = "team_slots")
data class TeamSlotEntity(
    @PrimaryKey val slotIndex: Int,
    val name: String,
)

@Entity(
    tableName = "match_results",
    primaryKeys = ["matchIndex", "slotIndex"],
)
data class MatchResultEntity(
    val matchIndex: Int,
    val slotIndex: Int,
    val rank: Int?,
    val kills: Int,
)

@Dao
interface TournamentDao {
    @Query("SELECT * FROM tournament_meta WHERE id = 1")
    fun observeMeta(): Flow<TournamentMetaEntity?>

    @Query("SELECT * FROM tournament_meta WHERE id = 1")
    suspend fun getMetaOnce(): TournamentMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: TournamentMetaEntity)

    @Query("SELECT * FROM team_slots ORDER BY slotIndex ASC")
    fun observeTeams(): Flow<List<TeamSlotEntity>>

    @Query("SELECT COUNT(*) FROM team_slots")
    suspend fun getTeamCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeam(team: TeamSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeams(teams: List<TeamSlotEntity>)

    @Query("SELECT * FROM match_results ORDER BY matchIndex ASC, slotIndex ASC")
    fun observeAllResults(): Flow<List<MatchResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResult(result: MatchResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResults(results: List<MatchResultEntity>)

    @Query("DELETE FROM match_results WHERE matchIndex = :matchIndex")
    suspend fun deleteResultsForMatch(matchIndex: Int)

    @Query("DELETE FROM match_results")
    suspend fun deleteAllResults()
}

@Database(
    entities = [
        TournamentMetaEntity::class,
        TeamSlotEntity::class,
        MatchResultEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TournamentDatabase : RoomDatabase() {
    abstract fun tournamentDao(): TournamentDao

    companion object {
        @Volatile
        private var INSTANCE: TournamentDatabase? = null

        fun getInstance(context: Context): TournamentDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TournamentDatabase::class.java,
                    "seven_h_tournament.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
