package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Student
import com.example.data.model.StudentStatus
import com.example.ui.components.EmptyStudentsState
import com.example.ui.components.StudentCard
import com.example.util.formatRupiah

@Composable
fun StudentsScreen(
    allStudentsCount: Int,
    filteredStudents: List<Student>,
    availableClasses: List<String>,
    searchQuery: String,
    selectedClassFilter: String,
    selectedStatusFilter: String,
    onSearchChange: (String) -> Unit,
    onClassFilterChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onManageClassesClick: () -> Unit,
    onAddStudentClick: () -> Unit,
    onStudentClick: (Student) -> Unit,
    onStudentTransactionsClick: (Student) -> Unit,
    onQuickDeposit: (Student) -> Unit,
    onQuickWithdraw: (Student) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daftar Siswa",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "$allStudentsCount siswa terdaftar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onManageClassesClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("students_manage_classes_button")
                        ) {
                            Icon(Icons.Filled.Class, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kelola Kelas")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(stringResource(R.string.student_search_placeholder))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.student_search_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("clear_student_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.student_search_clear_cd)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_search_input")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("student_list")
            ) {
                // Class & Status Filter Chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedClassFilter == "SEMUA",
                                onClick = { onClassFilterChange("SEMUA") },
                                label = { Text("Semua Kelas") }
                            )
                            availableClasses.forEach { cls ->
                                FilterChip(
                                    selected = selectedClassFilter.equals(cls, ignoreCase = true),
                                    onClick = { onClassFilterChange(cls) },
                                    label = { Text(cls) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedStatusFilter == "SEMUA",
                                onClick = { onStatusFilterChange("SEMUA") },
                                label = { Text("Semua Status") }
                            )
                            StudentStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = selectedStatusFilter == st.raw,
                                    onClick = { onStatusFilterChange(st.raw) },
                                    label = { Text(st.label) }
                                )
                            }
                        }
                    }
                }

                if (allStudentsCount == 0) {
                    item {
                        EmptyStudentsState(
                            title = "Belum Ada Siswa Terdaftar",
                            subtitle = "Daftarkan siswa beserta NIS, kelas, dan target tabungan mereka agar pencatatan lebih tertib.",
                            actionLabel = "Tambah Siswa",
                            onActionClick = onAddStudentClick
                        )
                    }
                } else if (filteredStudents.isEmpty()) {
                    item {
                        EmptyStudentsState(
                            title = "Siswa Tidak Ditemukan",
                            subtitle = "Tidak ada siswa yang cocok dengan pencarian atau filter kelas saat ini.",
                            actionLabel = "Reset Filter",
                            onActionClick = {
                                onSearchChange("")
                                onClassFilterChange("SEMUA")
                                onStatusFilterChange("SEMUA")
                            }
                        )
                    }
                } else {
                    item {
                        val filteredBalance = filteredStudents.sumOf { it.balance }
                        Text(
                            text = "Menampilkan ${filteredStudents.size} siswa • Total Saldo ${formatRupiah(filteredBalance)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(filteredStudents, key = { it.id }) { student ->
                        StudentCard(
                            student = student,
                            onClick = { onStudentClick(student) },
                            onQuickDeposit = { onQuickDeposit(student) },
                            onQuickWithdraw = { onQuickWithdraw(student) },
                            onHistoryClick = { onStudentTransactionsClick(student) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }
}
