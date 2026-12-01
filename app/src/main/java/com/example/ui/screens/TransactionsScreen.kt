package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SavingsTransaction
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyStudentsState
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.DepositGreen
import com.example.ui.theme.DepositGreenBg
import com.example.ui.theme.WithdrawCoral
import com.example.ui.theme.WithdrawCoralBg
import com.example.util.formatRupiah

@Composable
fun TransactionsScreen(
    allTransactionsCount: Int,
    filteredTransactions: List<SavingsTransaction>,
    searchQuery: String,
    selectedTypeFilter: String,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (String) -> Unit,
    onNewTransactionClick: () -> Unit,
    onTransactionClick: (SavingsTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalIn = filteredTransactions
        .filter { it.transactionType == TransactionType.SETOR }
        .sumOf { it.amount }
    val totalOut = filteredTransactions
        .filter { it.transactionType == TransactionType.TARIK }
        .sumOf { it.amount }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Buku Mutasi Transaksi",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$allTransactionsCount total catatan setoran & penarikan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari nama siswa, kelas, atau catatan...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari transaksi") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTypeFilter == "SEMUA",
                        onClick = { onTypeFilterChange("SEMUA") },
                        label = { Text("Semua") }
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedTypeFilter == t.raw,
                            onClick = { onTypeFilterChange(t.raw) },
                            label = { Text(t.label) }
                        )
                    }
                }
            }

            if (filteredTransactions.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = DepositGreenBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, DepositGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Total Setoran",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DepositGreen
                                )
                                Text(
                                    text = formatRupiah(totalIn),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DepositGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            color = WithdrawCoralBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, WithdrawCoral.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Total Penarikan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WithdrawCoral
                                )
                                Text(
                                    text = formatRupiah(totalOut),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WithdrawCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (filteredTransactions.isEmpty()) {
                item {
                    EmptyStudentsState(
                        title = if (allTransactionsCount == 0) "Belum Ada Transaksi" else "Mutasi Tidak Ditemukan",
                        subtitle = if (allTransactionsCount == 0) {
                            "Catat setoran atau penarikan siswa untuk melihat mutasi dan mencetak struk digital."
                        } else {
                            "Tidak ada transaksi yang cocok dengan filter pencarian Anda."
                        },
                        actionLabel = if (allTransactionsCount == 0) "Catat Transaksi" else "Reset Filter",
                        onActionClick = {
                            if (allTransactionsCount == 0) onNewTransactionClick()
                            else {
                                onSearchChange("")
                                onTypeFilterChange("SEMUA")
                            }
                        }
                    )
                }
            } else {
                items(filteredTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        onClick = { onTransactionClick(tx) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
