package com.example.util

import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.data.model.TransactionType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId = Locale("in", "ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(localeId)
    return "Rp ${formatter.format(amount)}"
}

fun formatRupiahCompact(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return when {
        abs >= 1_000_000_000L -> {
            val v = abs / 1_000_000_000.0
            "$prefix${String.format(localeId, "%.1f", v)}M"
        }
        abs >= 1_000_000L -> {
            val v = abs / 1_000_000.0
            "$prefix${String.format(localeId, "%.1f", v)}Jt"
        }
        abs >= 1_000L -> {
            val v = abs / 1_000.0
            "$prefix${String.format(localeId, "%.0f", v)}Rb"
        }
        else -> "$prefix$abs"
    }
}

fun formatTimestamp(timestampMillis: Long?): String {
    val date = Date(timestampMillis ?: System.currentTimeMillis())
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", localeId)
    return sdf.format(date)
}

fun formatShortDate(timestampMillis: Long?): String {
    val date = Date(timestampMillis ?: System.currentTimeMillis())
    val sdf = SimpleDateFormat("dd MMM", localeId)
    return sdf.format(date)
}

fun formatDayLabel(date: Date): String {
    val sdf = SimpleDateFormat("EEE", localeId)
    return sdf.format(date).replaceFirstChar { it.uppercase() }
}

fun studentInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "S"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

fun buildReceiptText(
    schoolName: String,
    tx: SavingsTransaction
): String {
    val header = if (schoolName.isNotBlank()) schoolName else "Tabungan Siswa"
    val typeLabel = if (tx.transactionType == TransactionType.SETOR) "SETORAN TABUNGAN" else "PENARIKAN TABUNGAN"
    val sign = if (tx.transactionType == TransactionType.SETOR) "+" else "-"
    return buildString {
        appendLine("================================")
        appendLine(header.uppercase())
        appendLine("BUKTI TRANSAKSI TABUNGAN SISWA")
        appendLine("================================")
        appendLine("Jenis     : $typeLabel")
        appendLine("Nama Siswa: ${tx.studentName}")
        if (tx.studentNis.isNotBlank()) appendLine("NIS       : ${tx.studentNis}")
        appendLine("Kelas     : ${tx.className}")
        appendLine("Nominal   : $sign${formatRupiah(tx.amount)}")
        appendLine("Metode    : ${tx.method.label}")
        appendLine("Saldo Akhir: ${formatRupiah(tx.balanceAfter)}")
        appendLine("Tanggal   : ${formatTimestamp(tx.createdAt)}")
        if (tx.note.isNotBlank()) appendLine("Catatan   : ${tx.note}")
        appendLine("================================")
        append("Dicatat melalui Aplikasi Tabungan Siswa")
    }
}

fun buildRecapSummaryText(
    schoolName: String,
    students: List<Student>,
    totalBalance: Long,
    totalDeposited: Long,
    totalWithdrawn: Long
): String {
    val header = if (schoolName.isNotBlank()) schoolName else "Laporan Tabungan Siswa"
    return buildString {
        appendLine("*$header*")
        appendLine("Tanggal: ${SimpleDateFormat("dd MMM yyyy", localeId).format(Date())}")
        appendLine("--------------------------------")
        appendLine("Total Siswa     : ${students.size} siswa")
        appendLine("Total Saldo     : ${formatRupiah(totalBalance)}")
        appendLine("Total Setoran   : ${formatRupiah(totalDeposited)}")
        appendLine("Total Penarikan : ${formatRupiah(totalWithdrawn)}")
        if (students.isNotEmpty()) {
            appendLine()
            appendLine("Ringkasan Saldo per Kelas:")
            students.groupBy { it.className }
                .toSortedMap()
                .forEach { (cls, list) ->
                    val clsTotal = list.sumOf { it.balance }
                    appendLine("- $cls (${list.size} siswa): ${formatRupiah(clsTotal)}")
                }
        }
    }
}

fun generateCsvReport(
    students: List<Student>,
    transactions: List<SavingsTransaction>
): String {
    fun esc(value: String): String = "\"${value.replace("\"", "\"\"")}\""
    return buildString {
        appendLine("LAPORAN SALDO SISWA")
        appendLine("NIS,Nama Siswa,Kelas,Wali,No HP Wali,Status,Saldo,Total Setor,Total Tarik,Target Tabungan")
        students.sortedWith(compareBy({ it.className }, { it.fullName })).forEach { s ->
            appendLine(
                listOf(
                    esc(s.nis),
                    esc(s.fullName),
                    esc(s.className),
                    esc(s.guardianName),
                    esc(s.guardianPhone),
                    esc(s.status),
                    s.balance.toString(),
                    s.totalDeposited.toString(),
                    s.totalWithdrawn.toString(),
                    s.targetAmount.toString()
                ).joinToString(",")
            )
        }
        appendLine()
        appendLine("RIWAYAT TRANSAKSI")
        appendLine("Tanggal,NIS,Nama Siswa,Kelas,Jenis,Nominal,Saldo Setelah,Metode,Catatan")
        transactions.forEach { t ->
            appendLine(
                listOf(
                    esc(formatTimestamp(t.createdAt)),
                    esc(t.studentNis),
                    esc(t.studentName),
                    esc(t.className),
                    esc(t.type),
                    t.amount.toString(),
                    t.balanceAfter.toString(),
                    esc(t.paymentMethod),
                    esc(t.note)
                ).joinToString(",")
            )
        }
    }
}
