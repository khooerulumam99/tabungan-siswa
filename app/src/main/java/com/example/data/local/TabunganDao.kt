package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TabunganDao {
    // Profiles
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeUserProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles ORDER BY updatedAt DESC")
    fun observeAllProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getUserProfile(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    // Classes
    @Query("SELECT * FROM school_classes WHERE userId = :userId ORDER BY name COLLATE NOCASE ASC")
    fun observeClasses(userId: String): Flow<List<SchoolClassEntity>>

    @Query("SELECT * FROM school_classes WHERE id = :classId AND userId = :userId LIMIT 1")
    suspend fun getClassById(userId: String, classId: String): SchoolClassEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClass(schoolClass: SchoolClassEntity)

    @Query("DELETE FROM school_classes WHERE id = :classId AND userId = :userId")
    suspend fun deleteClass(userId: String, classId: String)

    // Students
    @Query("SELECT * FROM students WHERE userId = :userId ORDER BY fullName COLLATE NOCASE ASC")
    fun observeStudents(userId: String): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :studentId AND userId = :userId LIMIT 1")
    suspend fun getStudentById(userId: String, studentId: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :studentId AND userId = :userId")
    suspend fun deleteStudent(userId: String, studentId: String)

    // Transactions
    @Query("SELECT * FROM savings_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeTransactions(userId: String): Flow<List<SavingsTransactionEntity>>

    @Query("SELECT * FROM savings_transactions WHERE id = :txId AND userId = :userId LIMIT 1")
    suspend fun getTransactionById(userId: String, txId: String): SavingsTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: SavingsTransactionEntity)

    @Query("DELETE FROM savings_transactions WHERE id = :txId AND userId = :userId")
    suspend fun deleteTransaction(userId: String, txId: String)

    @Query("DELETE FROM savings_transactions WHERE studentId = :studentId AND userId = :userId")
    suspend fun deleteTransactionsForStudent(userId: String, studentId: String)
}
