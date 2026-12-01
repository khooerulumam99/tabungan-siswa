package com.example

import com.example.ai.AiTargetContext
import com.example.ai.SavingsAiPromptBuilder
import com.example.auth.buildUserIdFromName
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.data.model.StudentStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.ui.viewmodel.ClassSummary
import com.example.ui.viewmodel.DashboardOverview
import com.example.ui.viewmodel.filterAndSortStudentTransactions
import com.example.ui.viewmodel.filterStudents
import com.example.util.buildRecapSummaryText
import com.example.util.buildReceiptText
import com.example.util.formatRupiah
import com.example.util.generateCsvReport
import com.example.util.studentInitials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatters_and_models_work_accurately() {
        val formatted = formatRupiah(150000L)
        assertTrue(formatted.contains("150"))
        assertEquals("AF", studentInitials("Ahmad Fauzan"))

        val student = Student(
            id = "stu_1",
            nis = "2026001",
            fullName = "Ahmad Fauzan",
            className = "Kelas 6A",
            balance = 50000L,
            totalDeposited = 50000L,
            targetAmount = 100000L
        )
        assertEquals(0.5f, student.progressFraction, 0.01f)

        val tx = SavingsTransaction(
            id = "tx_1",
            studentId = "stu_1",
            studentName = "Ahmad Fauzan",
            studentNis = "2026001",
            className = "Kelas 6A",
            type = TransactionType.SETOR.raw,
            amount = 50000L,
            balanceAfter = 50000L,
            paymentMethod = PaymentMethod.TUNAI.raw,
            note = "Setoran awal"
        )
        val receipt = buildReceiptText("SDN Merdeka", tx)
        assertTrue(receipt.contains("SDN MERDEKA"))
        assertTrue(receipt.contains("Ahmad Fauzan"))

        val recap = buildRecapSummaryText("SDN Merdeka", listOf(student), 50000L, 50000L, 0L)
        assertTrue(recap.contains("Kelas 6A"))

        val csv = generateCsvReport(listOf(student), listOf(tx))
        assertTrue(csv.contains("Ahmad Fauzan"))
        assertTrue(csv.contains("50000"))
    }

    @Test
    fun filterStudents_matches_by_name_and_student_id_case_insensitively() {
        val students = listOf(
            Student(
                id = "doc_001",
                nis = "2026001",
                fullName = "Ahmad Fauzan",
                className = "Kelas 6A",
                status = StudentStatus.AKTIF.raw
            ),
            Student(
                id = "doc_002",
                nis = "2026002",
                fullName = "Siti Rahma",
                className = "Kelas 6B",
                status = StudentStatus.AKTIF.raw
            ),
            Student(
                id = "doc_003",
                nis = "2025999",
                fullName = "Budi Santoso",
                className = "Kelas 6A",
                status = StudentStatus.NONAKTIF.raw
            )
        )

        // Blank query returns all
        assertEquals(3, filterStudents(students, "   ").size)

        // Filter by name (case-insensitive, trimmed)
        val byName = filterStudents(students, "  fauzan ")
        assertEquals(listOf("doc_001"), byName.map { it.id })

        // Filter by student ID (NIS)
        val byNis = filterStudents(students, "2026002")
        assertEquals(listOf("doc_002"), byNis.map { it.id })

        // Filter by document ID
        val byDocId = filterStudents(students, "doc_003")
        assertEquals(listOf("doc_003"), byDocId.map { it.id })

        // Combined with class and status filter
        val combined = filterStudents(
            students = students,
            query = "2026",
            classFilter = "Kelas 6A",
            statusFilter = StudentStatus.AKTIF.raw
        )
        assertEquals(listOf("doc_001"), combined.map { it.id })
    }

    @Test
    fun filterAndSortStudentTransactions_filters_by_student_and_sorts_by_date() {
        val transactions = listOf(
            SavingsTransaction(
                id = "tx_old",
                studentId = "stu_1",
                type = TransactionType.SETOR.raw,
                amount = 20000L,
                createdAt = 1_700_000_000_000L
            ),
            SavingsTransaction(
                id = "tx_other_student",
                studentId = "stu_2",
                type = TransactionType.SETOR.raw,
                amount = 99000L,
                createdAt = 1_700_000_300_000L
            ),
            SavingsTransaction(
                id = "tx_mid",
                studentId = "stu_1",
                type = TransactionType.TARIK.raw,
                amount = 5000L,
                createdAt = 1_700_000_100_000L
            ),
            SavingsTransaction(
                id = "tx_new",
                studentId = "stu_1",
                type = TransactionType.SETOR.raw,
                amount = 30000L,
                createdAt = 1_700_000_200_000L
            )
        )

        val newestFirst = filterAndSortStudentTransactions(
            transactions = transactions,
            studentId = "stu_1",
            newestFirst = true
        )
        assertEquals(listOf("tx_new", "tx_mid", "tx_old"), newestFirst.map { it.id })

        val oldestFirst = filterAndSortStudentTransactions(
            transactions = transactions,
            studentId = "stu_1",
            newestFirst = false
        )
        assertEquals(listOf("tx_old", "tx_mid", "tx_new"), oldestFirst.map { it.id })

        val withdrawalsOnly = filterAndSortStudentTransactions(
            transactions = transactions,
            studentId = "stu_1",
            typeFilter = TransactionType.TARIK,
            newestFirst = true
        )
        assertEquals(listOf("tx_mid"), withdrawalsOnly.map { it.id })
    }

    @Test
    fun buildUserIdFromName_normalizes_cleanly() {
        assertEquals("user_ibu_sari", buildUserIdFromName("  Ibu Sari  "))
        assertEquals("user_pak_budi_6a", buildUserIdFromName("Pak Budi (6A)"))
        assertEquals("user_petugas", buildUserIdFromName("   ---   "))
    }

    @Test
    fun savingsAiPromptBuilder_formats_school_and_student_context() {
        val student = Student(
            id = "stu_1",
            nis = "2026001",
            fullName = "Ahmad Fauzan",
            className = "Kelas 6A",
            guardianName = "Bpk. Hendra",
            balance = 75000L,
            totalDeposited = 100000L,
            totalWithdrawn = 25000L,
            targetAmount = 150000L
        )
        val tx = SavingsTransaction(
            id = "tx_1",
            studentId = "stu_1",
            studentName = "Ahmad Fauzan",
            type = TransactionType.SETOR.raw,
            amount = 25000L,
            balanceAfter = 75000L,
            note = "Uang saku"
        )
        val overview = DashboardOverview(
            profile = UserProfile(displayName = "Ibu Sari", schoolName = "SDN Nusantara"),
            classes = emptyList(),
            students = listOf(student),
            transactions = listOf(tx),
            totalBalance = 75000L,
            totalDeposited = 100000L,
            totalWithdrawn = 25000L,
            activeStudentsCount = 1,
            classSummaries = listOf(ClassSummary("Kelas 6A", 1, 75000L)),
            weeklyCashflow = emptyList(),
            topSavers = listOf(student)
        )

        val schoolCtx = AiTargetContext.SchoolOverview(overview)
        assertEquals(3, SavingsAiPromptBuilder.quickPromptsFor(schoolCtx).size)
        val schoolPrompt = SavingsAiPromptBuilder.buildPrompt(schoolCtx, "Ringkas kondisi tabungan")
        assertTrue(schoolPrompt.contains("SDN Nusantara"))
        assertTrue(schoolPrompt.contains("Kelas 6A"))
        assertTrue(schoolPrompt.contains("Ringkas kondisi tabungan"))

        val studentCtx = AiTargetContext.StudentFocus(student, listOf(tx), "SDN Nusantara")
        assertEquals(3, SavingsAiPromptBuilder.quickPromptsFor(studentCtx).size)
        val studentPrompt = SavingsAiPromptBuilder.buildPrompt(studentCtx, "Buat pesan wali")
        assertTrue(studentPrompt.contains("Ahmad Fauzan"))
        assertTrue(studentPrompt.contains("Bpk. Hendra"))
        assertTrue(studentPrompt.contains("50%"))
    }
}
