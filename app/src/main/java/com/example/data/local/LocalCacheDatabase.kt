package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "healthy_home_prefs")

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("preferred_language")
    private val pendingRoleKey = stringPreferencesKey("selected_role_intent")
    private val themeModeKey = stringPreferencesKey("app_theme_mode")

    val languageFlow: Flow<AppLanguage> = context.appDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[langKey])
    }

    val pendingRoleFlow: Flow<String> = context.appDataStore.data.map { prefs ->
        prefs[pendingRoleKey] ?: "PATIENT"
    }

    val themeModeFlow: Flow<ThemeMode> = context.appDataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[themeModeKey])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.appDataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }

    suspend fun setPendingRole(role: String) {
        context.appDataStore.edit { prefs ->
            prefs[pendingRoleKey] = if (role == "NURSE") "NURSE" else "PATIENT"
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.appDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.storageKey
        }
    }
}

@Entity(tableName = "cached_bookings")
data class CachedBookingEntity(
    @PrimaryKey val id: String,
    val bookingCode: String,
    val userId: String,
    val patientName: String,
    val serviceName: String,
    val startDate: String,
    val preferredShift: String,
    val status: String,
    val finalAmount: Long,
    val paymentStatus: String,
    val assignedNurseName: String,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface CachedBookingDao {
    @Query("SELECT * FROM cached_bookings WHERE userId = :userId ORDER BY cachedAtMillis DESC")
    fun observeCachedBookings(userId: String): Flow<List<CachedBookingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(bookings: List<CachedBookingEntity>)

    @Query("DELETE FROM cached_bookings WHERE userId = :userId")
    suspend fun clearForUser(userId: String)
}

@Database(entities = [CachedBookingEntity::class], version = 1, exportSchema = false)
abstract class LocalCacheDatabase : RoomDatabase() {
    abstract fun cachedBookingDao(): CachedBookingDao

    companion object {
        @Volatile
        private var INSTANCE: LocalCacheDatabase? = null

        fun getInstance(context: Context): LocalCacheDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalCacheDatabase::class.java,
                    "healthy_home_local_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
