package com.maximasoft.ecosystemsudoku.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One finished (won) or abandoned game. */
@Entity(tableName = "results")
data class GameResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val finishedAt: Long,
    val difficulty: String,
    val won: Boolean,
    val seconds: Int,
    val mistakes: Int,
    val hints: Int,
    val score: Int,
    /** yyyymmdd for daily games, 0 otherwise. */
    val daily: Int,
)

@Dao
interface ResultDao {
    @Insert
    suspend fun insert(r: GameResult): Long

    @Query("SELECT * FROM results ORDER BY finishedAt ASC")
    fun all(): Flow<List<GameResult>>

    @Query("SELECT * FROM results ORDER BY finishedAt ASC")
    suspend fun allOnce(): List<GameResult>

    @Query("SELECT * FROM results WHERE daily != 0 AND won = 1 ORDER BY daily ASC")
    fun dailyWins(): Flow<List<GameResult>>
}

@Database(entities = [GameResult::class], version = 1, exportSchema = true)
abstract class EcoDatabase : RoomDatabase() {
    abstract fun results(): ResultDao

    companion object {
        fun create(context: Context): EcoDatabase =
            Room.databaseBuilder(context, EcoDatabase::class.java, "ecosystem_sudoku.db").build()
    }
}
