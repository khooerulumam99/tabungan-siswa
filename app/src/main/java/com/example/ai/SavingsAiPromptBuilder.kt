package com.example.ai

import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.data.model.TransactionType
import com.example.ui.viewmodel.DashboardOverview
import com.example.util.formatRupiah
import com.example.util.formatTimestamp

data class AiQuickPrompt(
    val id: String,
    val label: String,
    val instruction: String
)

sealed interface AiTargetContext {
    data class SchoolOverview(val overview: DashboardOverview) : AiTargetContext
    data class StudentFocus(
        val student: Student,
        val transactions: List<SavingsTransaction>,
        val schoolName: String
    ) : AiTargetContext
}

object SavingsAiPromptBuilder {

    fun quickPromptsFor(context: AiTargetContext): List<AiQuickPrompt> = when (context) {
        is AiTargetContext.SchoolOverview -> listOf(
            AiQuickPrompt(
                id = "overview_analysis",
                label = "Analisis Tabungan",
                instruction = "Berikan analisis menyeluruh tentang kondisi tabungan siswa saat ini, tren arus kas 7 hari terakhir, perbandingan antar kelas, serta 3 rekomendasi praktis untuk meningkatkan partisipasi menabung minggu ini."
            ),
            AiQuickPrompt(
                id = "target_strategy",
                label = "Strategi Target",
                instruction = "Identifikasi siswa atau kelas yang masih jauh dari target menabung atau belum memiliki saldo, lalu sarankan langkah edukatif yang menyenangkan bagi guru/petugas tabungan untuk mendorong mereka menabung rutin."
            ),
            AiQuickPrompt(
                id = "parent_broadcast",
                label = "Pengumuman Wali",
                instruction = "Buatkan draf pesan pengumuman yang sopan, hangat, dan siap dikirim ke grup WhatsApp orang tua/wali murid berisi ringkasan perkembangan tabungan kelas dan ajakan menabung rutin."
            )
        )
        is AiTargetContext.StudentFocus -> listOf(
            AiQuickPrompt(
                id = "student_progress",
                label = "Evaluasi Progres",
                instruction = "Evaluasi perkembangan tabungan siswa ini berdasarkan saldo, total setoran, penarikan, dan target menabungnya. Berikan rencana setoran mingguan yang realistis agar targetnya tercapai."
            ),
            AiQuickPrompt(
                id = "student_parent_msg",
                label = "Pesan Orang Tua",
                instruction = "Buatkan draf pesan WhatsApp yang ramah, sopan, dan informatif untuk orang tua/wali siswa mengenai perkembangan saldo dan pencapaian target tabungan anak."
            ),
            AiQuickPrompt(
                id = "student_motivation",
                label = "Motivasi Siswa",
                instruction = "Tuliskan pesan apresiasi dan motivasi singkat dengan bahasa yang ceria dan mendidik untuk disampaikan langsung kepada siswa agar semakin semangat menabung."
            )
        )
    }

    fun buildPrompt(
        targetContext: AiTargetContext,
        userInstruction: String
    ): String {
        val contextSection = when (targetContext) {
            is AiTargetContext.SchoolOverview -> formatOverviewContext(targetContext.overview)
            is AiTargetContext.StudentFocus -> formatStudentContext(
                student = targetContext.student,
                transactions = targetContext.transactions,
                schoolName = targetContext.schoolName
            )
        }
        return buildString {
            appendLine("Berikut data tabungan terkini dari aplikasi Tabungan Siswa:")
            appendLine(contextSection)
            appendLine()
            appendLine("Permintaan pengguna:")
            appendLine(userInstruction.trim())
        }
    }

    fun formatOverviewContext(overview: DashboardOverview): String {
        val school = overview.profile?.schoolName?.ifBlank { "Sekolah" } ?: "Sekolah"
        val officer = overview.profile?.displayName?.ifBlank { "Petugas" } ?: "Petugas"
        val belowTargetCount = overview.students.count {
            it.targetAmount > 0L && it.balance < it.targetAmount
        }
        val zeroBalanceCount = overview.students.count { it.balance == 0L }

        return buildString {
            appendLine("- Sekolah: $school | Pengelola: $officer")
            appendLine("- Jumlah siswa: ${overview.students.size} (aktif: ${overview.activeStudentsCount}, saldo Rp0: $zeroBalanceCount, belum capai target: $belowTargetCount)")
            appendLine("- Total saldo terhimpun: ${formatRupiah(overview.totalBalance)}")
            appendLine("- Total setoran kumulatif: ${formatRupiah(overview.totalDeposited)}")
            appendLine("- Total penarikan kumulatif: ${formatRupiah(overview.totalWithdrawn)}")
            appendLine("- Total transaksi tercatat: ${overview.transactions.size}")

            if (overview.classSummaries.isNotEmpty()) {
                appendLine("- Ringkasan per kelas:")
                overview.classSummaries.take(10).forEach { cls ->
                    appendLine("  * ${cls.className}: ${cls.studentCount} siswa, saldo ${formatRupiah(cls.totalBalance)}")
                }
            }

            if (overview.weeklyCashflow.isNotEmpty()) {
                val weekDeposit = overview.weeklyCashflow.sumOf { it.depositTotal }
                val weekWithdraw = overview.weeklyCashflow.sumOf { it.withdrawTotal }
                appendLine("- Arus kas 7 hari terakhir: Setor ${formatRupiah(weekDeposit)}, Tarik ${formatRupiah(weekWithdraw)}")
            }

            if (overview.topSavers.isNotEmpty()) {
                appendLine("- Penabung teratas:")
                overview.topSavers.take(5).forEachIndexed { idx, s ->
                    appendLine("  ${idx + 1}. ${s.fullName} (${s.className}): ${formatRupiah(s.balance)}")
                }
            }
        }.trimEnd()
    }

    fun formatStudentContext(
        student: Student,
        transactions: List<SavingsTransaction>,
        schoolName: String
    ): String {
        val pct = (student.progressFraction * 100).toInt()
        val remaining = (student.targetAmount - student.balance).coerceAtLeast(0L)
        val studentTxs = transactions
            .filter { it.studentId == student.id }
            .sortedByDescending { it.createdAt ?: it.updatedAt ?: 0L }
        val depositCount = studentTxs.count { it.transactionType == TransactionType.SETOR }
        val withdrawCount = studentTxs.count { it.transactionType == TransactionType.TARIK }

        return buildString {
            if (schoolName.isNotBlank()) {
                appendLine("- Sekolah: $schoolName")
            }
            appendLine("- Nama siswa: ${student.fullName} (NIS: ${student.nis}, Kelas: ${student.className}, Status: ${student.studentStatus.label})")
            if (student.guardianName.isNotBlank()) {
                appendLine("- Orang tua/wali: ${student.guardianName}")
            }
            appendLine("- Saldo saat ini: ${formatRupiah(student.balance)}")
            appendLine("- Total setoran: ${formatRupiah(student.totalDeposited)} ($depositCount kali)")
            appendLine("- Total penarikan: ${formatRupiah(student.totalWithdrawn)} ($withdrawCount kali)")
            if (student.targetAmount > 0L) {
                appendLine("- Target tabungan: ${formatRupiah(student.targetAmount)} (progres $pct%, kurang ${formatRupiah(remaining)})")
            } else {
                appendLine("- Target tabungan: Belum ditetapkan")
            }
            if (studentTxs.isNotEmpty()) {
                appendLine("- Transaksi terbaru (maks 5):")
                studentTxs.take(5).forEach { tx ->
                    val sign = if (tx.transactionType == TransactionType.SETOR) "+" else "-"
                    val notePart = if (tx.note.isNotBlank()) " (${tx.note})" else ""
                    appendLine("  * ${formatTimestamp(tx.createdAt)}: ${tx.transactionType.label} $sign${formatRupiah(tx.amount)}$notePart")
                }
            } else {
                appendLine("- Belum ada transaksi tercatat.")
            }
        }.trimEnd()
    }
}
