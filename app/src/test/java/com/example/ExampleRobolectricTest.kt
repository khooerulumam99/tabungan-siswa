package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.data.model.TransactionType
import com.example.util.buildReceiptText
import com.example.util.formatRupiah
import com.example.util.generateCsvReport
import com.example.util.studentInitials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Tabungan Siswa", appName)
    }

    @Test
    fun `formatters and csv report work accurately`() {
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

        val csv = generateCsvReport(listOf(student), listOf(tx))
        assertTrue(csv.contains("Ahmad Fauzan"))
        assertTrue(csv.contains("50000"))
    }
}
