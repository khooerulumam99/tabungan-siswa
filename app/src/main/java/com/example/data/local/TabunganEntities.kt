package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.SavingsTransaction
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.UserProfile

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val schoolName: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): UserProfile = UserProfile(
        id = id,
        userId = userId,
        displayName = displayName,
        schoolName = schoolName,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "school_classes",
    indices = [Index(value = ["userId"])]
)
data class SchoolClassEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val homeroomTeacher: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): SchoolClass = SchoolClass(
        id = id,
        userId = userId,
        name = name,
        homeroomTeacher = homeroomTeacher,
        description = description,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "students",
    indices = [Index(value = ["userId"])]
)
data class StudentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val nis: String,
    val fullName: String,
    val classId: String,
    val className: String,
    val guardianName: String,
    val guardianPhone: String,
    val balance: Long,
    val totalDeposited: Long,
    val totalWithdrawn: Long,
    val targetAmount: Long,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Student = Student(
        id = id,
        userId = userId,
        nis = nis,
        fullName = fullName,
        classId = classId,
        className = className,
        guardianName = guardianName,
        guardianPhone = guardianPhone,
        balance = balance,
        totalDeposited = totalDeposited,
        totalWithdrawn = totalWithdrawn,
        targetAmount = targetAmount,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "savings_transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["studentId"])
    ]
)
data class SavingsTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val studentId: String,
    val studentName: String,
    val studentNis: String,
    val className: String,
    val type: String,
    val amount: Long,
    val balanceAfter: Long,
    val paymentMethod: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): SavingsTransaction = SavingsTransaction(
        id = id,
        userId = userId,
        studentId = studentId,
        studentName = studentName,
        studentNis = studentNis,
        className = className,
        type = type,
        amount = amount,
        balanceAfter = balanceAfter,
        paymentMethod = paymentMethod,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
