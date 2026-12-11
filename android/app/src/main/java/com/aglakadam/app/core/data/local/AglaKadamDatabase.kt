package com.aglakadam.app.core.data.local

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
import com.aglakadam.app.core.security.DatabaseKeyProvider
import kotlinx.coroutines.flow.Flow
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Entity(tableName = "form_drafts")
data class FormDraftEntity(
    @PrimaryKey val draftId: String,
    val serviceCode: String,
    val formName: String,
    val currentBoxIndex: Int,
    val totalBoxes: Int,
    val safeAnswersJson: String,
    val updatedAtMillis: Long
)

@Dao
interface FormDraftDao {
    @Query("SELECT * FROM form_drafts ORDER BY updatedAtMillis DESC")
    fun observeDrafts(): Flow<List<FormDraftEntity>>

    @Query("SELECT * FROM form_drafts WHERE draftId = :draftId LIMIT 1")
    suspend fun getDraft(draftId: String): FormDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: FormDraftEntity)

    @Query("DELETE FROM form_drafts WHERE updatedAtMillis < :cutoffMillis")
    suspend fun deleteExpiredDrafts(cutoffMillis: Long)

    @Query("DELETE FROM form_drafts")
    suspend fun deleteAll()
}

@Entity(tableName = "local_profile")
data class LocalProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String,
    val guardianName: String,
    val dateOfBirth: String,
    val address: String,
    val pinCode: String,
    val homeState: String,
    val updatedAtMillis: Long
)

@Dao
interface LocalProfileDao {
    @Query("SELECT * FROM local_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalProfileEntity)

    @Query("DELETE FROM local_profile")
    suspend fun deleteAll()
}

@Database(
    entities = [FormDraftEntity::class, LocalProfileEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AglaKadamDatabase : RoomDatabase() {
    abstract fun formDraftDao(): FormDraftDao
    abstract fun localProfileDao(): LocalProfileDao

    companion object {
        private const val DB_NAME = "aglakadam_encrypted.db"

        fun createEncrypted(
            context: Context,
            keyProvider: DatabaseKeyProvider
        ): AglaKadamDatabase {
            val passphrase = keyProvider.getOrCreateDatabasePassphrase()
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                AglaKadamDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
