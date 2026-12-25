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
import com.example.model.AccountSummary
import com.example.model.StudentGrade
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_grades")
data class CachedGradeEntity(
    @PrimaryKey val cacheKey: String,
    val remoteId: String,
    val rowIndex: Int,
    val nim: String,
    val nama: String,
    val mataKuliah: String,
    val semester: String,
    val tugas: Double,
    val kuis: Double = 0.0,
    val uts: Double,
    val uas: Double,
    val nilaiAkhir: Double,
    val grade: String,
    val updatedAt: String,
) {
    fun toDomain(): StudentGrade = StudentGrade(
        id = remoteId,
        rowIndex = rowIndex,
        nim = nim,
        nama = nama,
        mataKuliah = mataKuliah,
        semester = semester,
        tugas = tugas,
        kuis = kuis,
        uts = uts,
        uas = uas,
        nilaiAkhir = nilaiAkhir,
        grade = grade,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(item: StudentGrade): CachedGradeEntity {
            val key = item.id.ifBlank { "${item.nim}_${item.mataKuliah}_${item.semester}_${item.rowIndex}" }
            return CachedGradeEntity(
                cacheKey = key,
                remoteId = item.id,
                rowIndex = item.rowIndex,
                nim = item.nim,
                nama = item.nama,
                mataKuliah = item.mataKuliah,
                semester = item.semester,
                tugas = item.tugas,
                kuis = item.kuis,
                uts = item.uts,
                uas = item.uas,
                nilaiAkhir = item.nilaiAkhir,
                grade = item.grade,
                updatedAt = item.updatedAt,
            )
        }
    }
}

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val usernameKey: String, // lowercased username or NIM
    val username: String,
    val nama: String,
    val role: String, // ADMIN or STUDENT
    val passwordHash: String,
    val salt: String,
    val updatedAt: String,
) {
    fun toSummary(): AccountSummary = AccountSummary(
        username = username,
        nama = nama,
        role = if (role.equals("ADMIN", ignoreCase = true)) UserRole.ADMIN else UserRole.STUDENT,
        updatedAt = updatedAt,
    )
}

@Dao
interface GradeCacheDao {
    @Query("SELECT * FROM cached_grades ORDER BY rowIndex DESC")
    fun observeAll(): Flow<List<CachedGradeEntity>>

    @Query("SELECT * FROM cached_grades WHERE LOWER(TRIM(nim)) = LOWER(TRIM(:nim)) ORDER BY mataKuliah ASC")
    fun observeByNim(nim: String): Flow<List<CachedGradeEntity>>

    @Query("SELECT * FROM cached_grades")
    suspend fun getAllNow(): List<CachedGradeEntity>

    @Query("SELECT COALESCE(MAX(rowIndex), 1) FROM cached_grades")
    suspend fun maxRowIndex(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CachedGradeEntity>)

    @Query("DELETE FROM cached_grades WHERE remoteId = :id OR cacheKey = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cached_grades")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(items: List<CachedGradeEntity>) {
        clearAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

@Dao
interface LocalAccountDao {
    @Query("SELECT COUNT(*) FROM local_accounts WHERE UPPER(role) = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT * FROM local_accounts WHERE LOWER(TRIM(usernameKey)) = LOWER(TRIM(:username)) AND UPPER(role) = UPPER(:role) LIMIT 1")
    suspend fun findByUsernameAndRole(username: String, role: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE UPPER(role) = 'STUDENT' ORDER BY username ASC")
    fun observeStudentAccounts(): Flow<List<LocalAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: LocalAccountEntity)

    @Query("DELETE FROM local_accounts WHERE LOWER(TRIM(usernameKey)) = LOWER(TRIM(:username)) AND UPPER(role) = 'STUDENT'")
    suspend fun deleteStudent(username: String)
}

@Database(
    entities = [CachedGradeEntity::class, LocalAccountEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class GradeCacheDatabase : RoomDatabase() {
    abstract fun gradeCacheDao(): GradeCacheDao
    abstract fun localAccountDao(): LocalAccountDao

    companion object {
        @Volatile
        private var INSTANCE: GradeCacheDatabase? = null

        fun getInstance(context: Context): GradeCacheDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GradeCacheDatabase::class.java,
                    "nilaisheet_cache.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
