package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsTransaction
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.StudentStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.ui.theme.DepositGreen
import com.example.ui.theme.DepositGreenBg
import com.example.ui.theme.WithdrawCoral
import com.example.ui.theme.WithdrawCoralBg
import com.example.util.formatRupiah
import com.example.util.formatTimestamp

@Composable
fun TransactionFormDialog(
    students: List<Student>,
    initialStudentId: String? = null,
    initialType: TransactionType = TransactionType.SETOR,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        studentId: String,
        type: TransactionType,
        amount: Long,
        paymentMethod: PaymentMethod,
        note: String
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedStudent by remember(students, initialStudentId) {
        mutableStateOf(
            students.firstOrNull { it.id == initialStudentId } ?: students.firstOrNull()
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var note by remember { mutableStateOf("") }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val currentBalance = selectedStudent?.balance ?: 0L
    val isInsufficient = selectedType == TransactionType.TARIK && parsedAmount > currentBalance
    val canSubmit = selectedStudent != null && parsedAmount > 0L && !isInsufficient && !isLoading

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Catat Transaksi",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                // Type Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TransactionType.entries.forEach { t ->
                        val selected = selectedType == t
                        val bg = when {
                            selected && t == TransactionType.SETOR -> DepositGreen
                            selected && t == TransactionType.TARIK -> WithdrawCoral
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedType = t }
                                .testTag("tx_type_${t.raw.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Student Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedStudent?.let { "${it.fullName} (${it.className})" }
                            ?: "Belum ada siswa",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Siswa") },
                        trailingIcon = {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih siswa")
                        },
                        supportingText = {
                            selectedStudent?.let {
                                Text("Saldo saat ini: ${formatRupiah(it.balance)}")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = students.isNotEmpty()) { dropdownExpanded = true }
                    )
                    // Transparent overlay to catch clicks reliably on readOnly TextField
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(enabled = students.isNotEmpty()) { dropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        students.forEach { student ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(student.fullName, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${student.className} • Saldo ${formatRupiah(student.balance)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    selectedStudent = student
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Quick Amount Chips
                Text(
                    text = "Nominal Cepat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5000L, 10000L, 20000L, 50000L, 100000L).forEach { preset ->
                        FilterChip(
                            selected = parsedAmount == preset,
                            onClick = { amountText = preset.toString() },
                            label = { Text(formatRupiah(preset)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() }.take(10)
                    },
                    label = { Text("Nominal (Rp)") },
                    placeholder = { Text("Contoh: 25000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = isInsufficient,
                    supportingText = {
                        when {
                            isInsufficient -> Text("Saldo tidak mencukupi (tersedia ${formatRupiah(currentBalance)})")
                            parsedAmount > 0L -> Text("Terbaca: ${formatRupiah(parsedAmount)}")
                            else -> Text("Masukkan angka nominal tanpa titik/koma")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input")
                )

                // Payment Method
                Text(
                    text = "Metode Pembayaran",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Misal: Tabungan mingguan / Buku tulis") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input")
                )

                Button(
                    onClick = {
                        selectedStudent?.let { st ->
                            onSubmit(st.id, selectedType, parsedAmount, paymentMethod, note)
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedType == TransactionType.SETOR) DepositGreen else WithdrawCoral
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_transaction_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (selectedType == TransactionType.SETOR) "Simpan Setoran" else "Simpan Penarikan",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentFormDialog(
    classes: List<SchoolClass>,
    existingStudent: Student? = null,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        studentId: String?,
        nis: String,
        fullName: String,
        classId: String,
        className: String,
        guardianName: String,
        guardianPhone: String,
        targetAmount: Long,
        status: StudentStatus,
        initialBalance: Long
    ) -> Unit
) {
    val isEdit = existingStudent != null
    var fullName by remember { mutableStateOf(existingStudent?.fullName ?: "") }
    var nis by remember { mutableStateOf(existingStudent?.nis ?: "") }
    var selectedClassId by remember {
        mutableStateOf(existingStudent?.classId ?: classes.firstOrNull()?.id.orEmpty())
    }
    var className by remember {
        mutableStateOf(existingStudent?.className ?: classes.firstOrNull()?.name.orEmpty())
    }
    var guardianName by remember { mutableStateOf(existingStudent?.guardianName ?: "") }
    var guardianPhone by remember { mutableStateOf(existingStudent?.guardianPhone ?: "") }
    var targetText by remember {
        mutableStateOf(
            if ((existingStudent?.targetAmount ?: 0L) > 0L) existingStudent?.targetAmount.toString() else ""
        )
    }
    var initialBalanceText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(existingStudent?.studentStatus ?: StudentStatus.AKTIF) }
    var showValidationErrors by remember { mutableStateOf(false) }

    val targetAmount = targetText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val initialBalance = initialBalanceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isNameInvalid = showValidationErrors && fullName.trim().isEmpty()
    val isNisInvalid = showValidationErrors && nis.trim().isEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_student_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) "Edit Data Siswa" else "Tambah Siswa",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80) },
                    label = { Text("Nama Lengkap Siswa *") },
                    placeholder = { Text("Contoh: Ahmad Fauzan") },
                    isError = isNameInvalid,
                    supportingText = if (isNameInvalid) {
                        { Text("Nama siswa wajib diisi") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_name_input")
                )

                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it.take(30) },
                    label = { Text("ID Siswa / NIS *") },
                    placeholder = { Text("Contoh: 2026001") },
                    isError = isNisInvalid,
                    supportingText = if (isNisInvalid) {
                        { Text("ID / NIS siswa wajib diisi") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_nis_input")
                )

                if (classes.isNotEmpty()) {
                    Text(
                        text = "Pilih Kelas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        classes.forEach { cls ->
                            FilterChip(
                                selected = className.equals(cls.name, ignoreCase = true),
                                onClick = {
                                    selectedClassId = cls.id
                                    className = cls.name
                                },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = className,
                    onValueChange = {
                        className = it.take(50)
                        val match = classes.firstOrNull { c -> c.name.equals(it.trim(), ignoreCase = true) }
                        selectedClassId = match?.id ?: ""
                    },
                    label = { Text("Kelas (Opsional)") },
                    placeholder = { Text("Contoh: Kelas 6A (default: Umum)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_class_input")
                )

                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it.take(80) },
                    label = { Text("Nama Orang Tua / Wali") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = guardianPhone,
                    onValueChange = { guardianPhone = it.take(30) },
                    label = { Text("No. HP / WhatsApp Wali") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Target Tabungan (Rp, Opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        if (targetAmount > 0L) Text("Target: ${formatRupiah(targetAmount)}")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isEdit) {
                    OutlinedTextField(
                        value = initialBalanceText,
                        onValueChange = { initialBalanceText = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Saldo Awal (Rp, Opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            if (initialBalance > 0L) Text("Setoran awal: ${formatRupiah(initialBalance)}")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_initial_balance_input")
                    )
                } else {
                    Text(
                        text = "Status Siswa",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudentStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("cancel_student_button")
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            showValidationErrors = true
                            if (fullName.trim().isNotEmpty() && nis.trim().isNotEmpty()) {
                                val resolvedClassName = className.trim().ifEmpty { "Umum" }
                                val resolvedClassId = if (className.trim().isEmpty()) "" else selectedClassId
                                onSubmit(
                                    existingStudent?.id,
                                    nis,
                                    fullName,
                                    resolvedClassId,
                                    resolvedClassName,
                                    guardianName,
                                    guardianPhone,
                                    targetAmount,
                                    status,
                                    initialBalance
                                )
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("save_student_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (isEdit) "Simpan Perubahan" else "Simpan Siswa")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManageClassesDialog(
    classes: List<SchoolClass>,
    students: List<Student>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSaveClass: (classId: String?, name: String, teacher: String, desc: String, onDone: () -> Unit) -> Unit,
    onDeleteClass: (classId: String) -> Unit
) {
    var editingClass by remember { mutableStateOf<SchoolClass?>(null) }
    var name by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kelola Daftar Kelas",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(if (editingClass == null) "Nama Kelas Baru *" else "Edit Nama Kelas *") },
                    placeholder = { Text("Misal: Kelas 5A") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("class_name_input")
                )

                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it.take(80) },
                    label = { Text("Wali Kelas (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingClass != null) {
                        OutlinedButton(
                            onClick = {
                                editingClass = null
                                name = ""
                                teacher = ""
                                desc = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batal")
                        }
                    }
                    Button(
                        onClick = {
                            onSaveClass(editingClass?.id, name, teacher, desc) {
                                editingClass = null
                                name = ""
                                teacher = ""
                                desc = ""
                            }
                        },
                        enabled = name.trim().isNotEmpty() && !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_class_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingClass == null) "Tambah Kelas" else "Simpan")
                    }
                }

                HorizontalDivider()

                if (classes.isEmpty()) {
                    Text(
                        text = "Belum ada kelas terdaftar. Tambahkan kelas pertama Anda di atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(classes, key = { it.id }) { cls ->
                            val count = students.count { it.className.equals(cls.name, ignoreCase = true) }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cls.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("$count siswa")
                                                if (cls.homeroomTeacher.isNotBlank()) {
                                                    append(" • Wali: ${cls.homeroomTeacher}")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingClass = cls
                                            name = cls.name
                                            teacher = cls.homeroomTeacher
                                            desc = cls.description
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit ${cls.name}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteClass(cls.id) }
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Hapus ${cls.name}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionReceiptDialog(
    transaction: SavingsTransaction,
    schoolName: String,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onShareReceipt: () -> Unit,
    onReverseTransaction: () -> Unit
) {
    var showConfirmReverse by remember { mutableStateOf(false) }
    val isDeposit = transaction.transactionType == TransactionType.SETOR
    val accent = if (isDeposit) DepositGreen else WithdrawCoral
    val bgAccent = if (isDeposit) DepositGreenBg else WithdrawCoralBg

    if (showConfirmReverse) {
        AlertDialog(
            onDismissRequest = { showConfirmReverse = false },
            title = { Text("Batalkan Transaksi?") },
            text = {
                Text(
                    "Saldo siswa ${transaction.studentName} akan otomatis disesuaikan kembali sebesar ${formatRupiah(transaction.amount)} dan catatan transaksi ini dihapus."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmReverse = false
                        onReverseTransaction()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WithdrawCoral)
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReverse = false }) {
                    Text("Kembali")
                }
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(bgAccent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = if (isDeposit) "Bukti Setoran Tabungan" else "Bukti Penarikan Tabungan",
                    style = MaterialTheme.typography.titleLarge
                )
                if (schoolName.isNotBlank()) {
                    Text(
                        text = schoolName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = (if (isDeposit) "+" else "-") + formatRupiah(transaction.amount),
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiptDetailRow("Siswa", transaction.studentName)
                        if (transaction.studentNis.isNotBlank()) {
                            ReceiptDetailRow("NIS", transaction.studentNis)
                        }
                        ReceiptDetailRow("Kelas", transaction.className)
                        ReceiptDetailRow("Metode", transaction.method.label)
                        ReceiptDetailRow("Saldo Akhir", formatRupiah(transaction.balanceAfter))
                        ReceiptDetailRow("Waktu", formatTimestamp(transaction.createdAt))
                        if (transaction.note.isNotBlank()) {
                            ReceiptDetailRow("Catatan", transaction.note)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showConfirmReverse = true },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Koreksi")
                    }
                    Button(
                        onClick = onShareReceipt,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ProfileSettingsDialog(
    profile: UserProfile?,
    activeUserName: String,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (displayName: String, schoolName: String) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember(profile, activeUserName) {
        mutableStateOf(profile?.displayName?.ifBlank { activeUserName } ?: activeUserName)
    }
    var schoolName by remember(profile) { mutableStateOf(profile?.schoolName ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profil & Sekolah",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pengguna aktif: ${profile?.displayName?.ifBlank { activeUserName } ?: activeUserName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(100) },
                    label = { Text("Nama Petugas / Guru *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it.take(120) },
                    label = { Text("Nama Sekolah / Lembaga") },
                    placeholder = { Text("Contoh: SDN Harapan Bangsa 01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSaveProfile(displayName, schoolName) },
                    enabled = displayName.trim().isNotEmpty() && !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Simpan Pengaturan")
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WithdrawCoral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar / Ganti Pengguna")
                }
            }
        }
    }
}
