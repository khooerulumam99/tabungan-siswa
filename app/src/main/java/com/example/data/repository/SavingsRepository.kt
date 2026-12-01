package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.SchoolClassEntity
import com.example.data.local.StudentEntity
import com.example.data.local.TabunganDatabase
import com.example.data.local.UserProfileEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsTransaction
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

class SavingsRepository(
    private val database: TabunganDatabase
) {
    constructor(context: Context) : this(TabunganDatabase.getInstance(context))

    private val dao = database.tabunganDao()

    fun observeAllProfiles(): Flow<List<UserProfile>> =
        dao.observeAllProfiles().map { list -> list.map { it.toDomain() } }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeUserProfile(userId).map { it?.toDomain() }
    }

    fun observeClasses(userId: String): Flow<List<SchoolClass>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeClasses(userId).map { list -> list.map { it.toDomain() } }
    }

    fun observeStudents(userId: String): Flow<List<Student>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeStudents(userId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun getStudent(userId: String, studentId: String): Result<Student?> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            require(studentId.isNotBlank()) { "ID siswa tidak valid." }
            Result.success(dao.getStudentById(userId, studentId)?.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeTransactions(userId: String): Flow<List<SavingsTransaction>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeTransactions(userId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        schoolName: String = ""
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "ID pengguna tidak valid." }
            val safeName = displayName.trim().ifBlank { "Petugas Tabungan" }.take(100)
            val safeSchool = schoolName.trim().take(120)
            val now = System.currentTimeMillis()
            val existing = dao.getUserProfile(userId)

            if (existing == null) {
                dao.upsertUserProfile(
                    UserProfileEntity(
                        id = userId,
                        userId = userId,
                        displayName = safeName,
                        schoolName = safeSchool,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val updatedSchool = if (safeSchool.isNotEmpty() && existing.schoolName.isBlank()) safeSchool else existing.schoolName
                dao.upsertUserProfile(
                    existing.copy(
                        displayName = safeName,
                        schoolName = updatedSchool,
                        updatedAt = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSchoolProfile(
        userId: String,
        displayName: String,
        schoolName: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Nama petugas tidak boleh kosong." }
            val cleanSchool = schoolName.trim().take(120)
            val now = System.currentTimeMillis()
            val existing = dao.getUserProfile(userId)

            dao.upsertUserProfile(
                UserProfileEntity(
                    id = userId,
                    userId = userId,
                    displayName = cleanName,
                    schoolName = cleanSchool,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveSchoolClass(
        userId: String,
        classId: String?,
        name: String,
        homeroomTeacher: String,
        description: String
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            val cleanName = name.trim().take(40)
            require(cleanName.isNotEmpty()) { "Nama kelas wajib diisi." }
            val cleanTeacher = homeroomTeacher.trim().take(80)
            val cleanDesc = description.trim().take(200)
            val now = System.currentTimeMillis()

            val targetId = classId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val existing = if (!classId.isNullOrBlank()) dao.getClassById(userId, classId) else null

            dao.upsertClass(
                SchoolClassEntity(
                    id = targetId,
                    userId = userId,
                    name = cleanName,
                    homeroomTeacher = cleanTeacher,
                    description = cleanDesc,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSchoolClass(userId: String, classId: String): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            require(classId.isNotBlank()) { "ID kelas tidak valid." }
            dao.deleteClass(userId, classId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveStudent(
        userId: String,
        studentId: String?,
        nis: String,
        fullName: String,
        classId: String,
        className: String,
        guardianName: String,
        guardianPhone: String,
        targetAmount: Long,
        status: StudentStatus,
        initialBalance: Long = 0L
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            val cleanNis = nis.trim().take(30)
            val cleanName = fullName.trim().take(80)
            val cleanClassId = classId.trim().take(128)
            val cleanClassName = className.trim().take(50)
            val cleanGuardian = guardianName.trim().take(80)
            val cleanPhone = guardianPhone.trim().take(30)

            require(cleanNis.isNotEmpty()) { "NIS wajib diisi." }
            require(cleanName.isNotEmpty()) { "Nama lengkap siswa wajib diisi." }
            require(cleanClassName.isNotEmpty()) { "Nama kelas wajib diisi." }
            require(targetAmount in 0L..10_000_000_000L) { "Target tabungan tidak valid." }

            val now = System.currentTimeMillis()
            database.withTransaction {
                if (studentId.isNullOrBlank()) {
                    require(initialBalance in 0L..1_000_000_000L) { "Saldo awal tidak valid." }
                    val newStudentId = UUID.randomUUID().toString()
                    dao.upsertStudent(
                        StudentEntity(
                            id = newStudentId,
                            userId = userId,
                            nis = cleanNis,
                            fullName = cleanName,
                            classId = cleanClassId,
                            className = cleanClassName,
                            guardianName = cleanGuardian,
                            guardianPhone = cleanPhone,
                            balance = initialBalance,
                            totalDeposited = initialBalance,
                            totalWithdrawn = 0L,
                            targetAmount = targetAmount,
                            status = status.raw,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    if (initialBalance > 0L) {
                        dao.upsertTransaction(
                            SavingsTransactionEntity(
                                id = UUID.randomUUID().toString(),
                                userId = userId,
                                studentId = newStudentId,
                                studentName = cleanName,
                                studentNis = cleanNis,
                                className = cleanClassName,
                                type = TransactionType.SETOR.raw,
                                amount = initialBalance,
                                balanceAfter = initialBalance,
                                paymentMethod = PaymentMethod.TUNAI.raw,
                                note = "Saldo awal tabungan",
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                } else {
                    val existing = dao.getStudentById(userId, studentId)
                        ?: throw IllegalStateException("Data siswa tidak ditemukan.")
                    dao.upsertStudent(
                        existing.copy(
                            nis = cleanNis,
                            fullName = cleanName,
                            classId = cleanClassId,
                            className = cleanClassName,
                            guardianName = cleanGuardian,
                            guardianPhone = cleanPhone,
                            targetAmount = targetAmount,
                            status = status.raw,
                            updatedAt = now
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(userId: String, studentId: String): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            require(studentId.isNotBlank()) { "ID siswa tidak valid." }
            database.withTransaction {
                dao.deleteTransactionsForStudent(userId, studentId)
                dao.deleteStudent(userId, studentId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordTransaction(
        userId: String,
        studentId: String,
        type: TransactionType,
        amount: Long,
        paymentMethod: PaymentMethod,
        note: String
    ): Result<SavingsTransaction> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            require(studentId.isNotBlank()) { "Pilih siswa terlebih dahulu." }
            require(amount in 1L..1_000_000_000L) { "Nominal harus lebih dari Rp 0." }
            val cleanNote = note.trim().take(200)
            val now = System.currentTimeMillis()

            val recorded = database.withTransaction {
                val student = dao.getStudentById(userId, studentId)
                    ?: throw IllegalStateException("Data siswa tidak ditemukan.")

                val newBalance = when (type) {
                    TransactionType.SETOR -> student.balance + amount
                    TransactionType.TARIK -> {
                        if (amount > student.balance) {
                            throw IllegalArgumentException("Saldo siswa tidak mencukupi untuk penarikan ini.")
                        }
                        student.balance - amount
                    }
                }
                val newDeposited = if (type == TransactionType.SETOR) {
                    student.totalDeposited + amount
                } else {
                    student.totalDeposited
                }
                val newWithdrawn = if (type == TransactionType.TARIK) {
                    student.totalWithdrawn + amount
                } else {
                    student.totalWithdrawn
                }

                dao.upsertStudent(
                    student.copy(
                        balance = newBalance,
                        totalDeposited = newDeposited,
                        totalWithdrawn = newWithdrawn,
                        updatedAt = now
                    )
                )

                val txEntity = SavingsTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    studentId = studentId,
                    studentName = student.fullName.take(80),
                    studentNis = student.nis.take(30),
                    className = student.className.ifBlank { "-" }.take(50),
                    type = type.raw,
                    amount = amount,
                    balanceAfter = newBalance,
                    paymentMethod = paymentMethod.raw,
                    note = cleanNote,
                    createdAt = now,
                    updatedAt = now
                )
                dao.upsertTransaction(txEntity)
                txEntity.toDomain()
            }
            Result.success(recorded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseAndDeleteTransaction(
        userId: String,
        transaction: SavingsTransaction
    ): Result<Unit> {
        return try {
            require(userId.isNotBlank()) { "Pengguna belum masuk." }
            require(transaction.id.isNotBlank()) { "ID transaksi tidak valid." }
            val now = System.currentTimeMillis()

            database.withTransaction {
                val txSnap = dao.getTransactionById(userId, transaction.id)
                    ?: throw IllegalStateException("Transaksi sudah tidak tersedia.")
                val student = dao.getStudentById(userId, txSnap.studentId)
                if (student != null) {
                    val txType = TransactionType.fromRaw(txSnap.type)
                    val updatedBalance: Long
                    val updatedDeposited: Long
                    val updatedWithdrawn: Long

                    if (txType == TransactionType.SETOR) {
                        if (student.balance < txSnap.amount) {
                            throw IllegalStateException("Setoran tidak dapat dibatalkan karena saldo siswa sudah ditarik.")
                        }
                        updatedBalance = student.balance - txSnap.amount
                        updatedDeposited = (student.totalDeposited - txSnap.amount).coerceAtLeast(0L)
                        updatedWithdrawn = student.totalWithdrawn
                    } else {
                        updatedBalance = student.balance + txSnap.amount
                        updatedDeposited = student.totalDeposited
                        updatedWithdrawn = (student.totalWithdrawn - txSnap.amount).coerceAtLeast(0L)
                    }

                    dao.upsertStudent(
                        student.copy(
                            balance = updatedBalance,
                            totalDeposited = updatedDeposited,
                            totalWithdrawn = updatedWithdrawn,
                            updatedAt = now
                        )
                    )
                }
                dao.deleteTransaction(userId, txSnap.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
