package com.example.data.model

enum class TransactionType(val raw: String, val label: String) {
    SETOR("SETOR", "Setoran"),
    TARIK("TARIK", "Penarikan");

    companion object {
        fun fromRaw(value: String?): TransactionType =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: SETOR
    }
}

enum class PaymentMethod(val raw: String, val label: String) {
    TUNAI("TUNAI", "Tunai"),
    TRANSFER("TRANSFER", "Transfer"),
    QRIS("QRIS", "QRIS");

    companion object {
        fun fromRaw(value: String?): PaymentMethod =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: TUNAI
    }
}

enum class StudentStatus(val raw: String, val label: String) {
    AKTIF("AKTIF", "Aktif"),
    NONAKTIF("NONAKTIF", "Nonaktif");

    companion object {
        fun fromRaw(value: String?): StudentStatus =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: AKTIF
    }
}

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val schoolName: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class SchoolClass(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val homeroomTeacher: String = "",
    val description: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

data class Student(
    val id: String = "",
    val userId: String = "",
    val nis: String = "",
    val fullName: String = "",
    val classId: String = "",
    val className: String = "",
    val guardianName: String = "",
    val guardianPhone: String = "",
    val balance: Long = 0L,
    val totalDeposited: Long = 0L,
    val totalWithdrawn: Long = 0L,
    val targetAmount: Long = 0L,
    val status: String = StudentStatus.AKTIF.raw,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val studentStatus: StudentStatus
        get() = StudentStatus.fromRaw(status)

    val progressFraction: Float
        get() = if (targetAmount > 0L) {
            (balance.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class SavingsTransaction(
    val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentNis: String = "",
    val className: String = "",
    val type: String = TransactionType.SETOR.raw,
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val paymentMethod: String = PaymentMethod.TUNAI.raw,
    val note: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val transactionType: TransactionType
        get() = TransactionType.fromRaw(type)

    val method: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)
}
