package com.milkrecord.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "milk_entries")
data class MilkEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val litres: Double
)

@Dao
interface MilkDao {
    @Query("SELECT * FROM milk_entries ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<MilkEntry>>

    @Insert
    suspend fun insert(entry: MilkEntry)

    @Update
    suspend fun update(entry: MilkEntry)

    @Delete
    suspend fun delete(entry: MilkEntry)
}

@Database(entities = [MilkEntry::class], version = 1, exportSchema = false)
abstract class MilkDatabase : RoomDatabase() {
    abstract fun milkDao(): MilkDao
    companion object {
        @Volatile private var INSTANCE: MilkDatabase? = null
        fun get(context: Context): MilkDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MilkDatabase::class.java,
                    "milk_record.db"
                ).build().also { INSTANCE = it }
            }
    }
}
