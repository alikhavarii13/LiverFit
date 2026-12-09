package com.alikhavarii.liverfit.data
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
@Entity(tableName = "weight_entries")
data class WeightEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val kilograms: Double, val recordedAt: Long = System.currentTimeMillis())
@Entity(tableName = "daily_state")
data class DailyState(@PrimaryKey val dayKey: String, val waterGlasses: Int = 0, val completedMeals: String = "")
@Dao
interface LiverFitDao {
 @Query("SELECT * FROM weight_entries ORDER BY recordedAt DESC LIMIT 30") fun observeWeights(): Flow<List<WeightEntry>>
 @Insert suspend fun insertWeight(entry: WeightEntry)
 @Query("SELECT * FROM daily_state WHERE dayKey = :day LIMIT 1") suspend fun getDay(day: String): DailyState?
 @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveDay(state: DailyState)
}
@Database(entities = [WeightEntry::class, DailyState::class], version = 1, exportSchema = false)
abstract class LiverFitDatabase : RoomDatabase() {
 abstract fun dao(): LiverFitDao
 companion object {
  @Volatile private var INSTANCE: LiverFitDatabase? = null
  fun get(context: Context): LiverFitDatabase = INSTANCE ?: synchronized(this) {
   INSTANCE ?: Room.databaseBuilder(context.applicationContext, LiverFitDatabase::class.java, "liverfit.db").build().also { INSTANCE = it }
  }
 }
}
