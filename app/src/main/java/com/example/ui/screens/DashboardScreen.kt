package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SavingsTransaction
import com.example.data.model.Student
import com.example.ui.components.AiAdvisorBannerCard
import com.example.ui.components.EmptyStudentsState
import com.example.ui.components.HeroBalanceCard
import com.example.ui.components.QuickActionRow
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DepositGreen
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.viewmodel.DashboardOverview
import com.example.util.formatRupiah
import com.example.util.formatRupiahCompact

@Composable
fun DashboardScreen(
    overview: DashboardOverview,
    onDepositClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onAddStudentClick: () -> Unit,
    onManageClassesClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onOpenAiAssistantClick: () -> Unit,
    onViewAllStudents: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onStudentClick: (Student) -> Unit,
    onTransactionClick: (SavingsTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Halo, ${overview.profile?.displayName?.ifBlank { "Petugas" } ?: "Petugas"}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = overview.profile?.schoolName?.ifBlank { "Kelola tabungan siswa dengan mudah" }
                                ?: "Kelola tabungan siswa dengan mudah",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Profil dan Pengaturan Sekolah",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Hero Balance Card
            item {
                HeroBalanceCard(
                    schoolName = overview.profile?.schoolName.orEmpty(),
                    totalBalance = overview.totalBalance,
                    totalDeposited = overview.totalDeposited,
                    totalWithdrawn = overview.totalWithdrawn,
                    activeStudentsCount = overview.activeStudentsCount,
                    classesCount = overview.classSummaries.size
                )
            }

            // Quick Actions
            item {
                QuickActionRow(
                    onDepositClick = onDepositClick,
                    onWithdrawClick = onWithdrawClick,
                    onAddStudentClick = onAddStudentClick,
                    onManageClassesClick = onManageClassesClick
                )
            }

            // Gemini AI Assistant Banner
            item {
                AiAdvisorBannerCard(
                    title = "Asisten Tabungan AI",
                    subtitle = "Analisis tren tabungan kelas, strategi target & draf pesan wali",
                    buttonLabel = "Tanya AI",
                    onClick = onOpenAiAssistantClick,
                    testTag = "dashboard_ai_assistant_button"
                )
            }

            // Empty State if no students yet
            if (overview.students.isEmpty()) {
                item {
                    EmptyStudentsState(
                        title = "Mulai Buku Tabungan Kelas",
                        subtitle = "Tambahkan kelas dan daftarkan siswa pertama Anda untuk mulai mencatat setoran maupun penarikan tabungan.",
                        actionLabel = "Tambah Siswa Pertama",
                        onActionClick = onAddStudentClick
                    )
                }
            } else {
                // Target Menabung Spotlight
                val targetStudents = overview.students
                    .filter { it.targetAmount > 0L }
                    .sortedByDescending { it.progressFraction }
                    .take(6)

                if (targetStudents.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Progres Target Siswa",
                            actionText = "Lihat Siswa",
                            onAction = onViewAllStudents
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            targetStudents.forEach { student ->
                                TargetSpotlightCard(
                                    student = student,
                                    onClick = { onStudentClick(student) }
                                )
                            }
                        }
                    }
                }

                // Class Summary Strip
                if (overview.classSummaries.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Ringkasan per Kelas",
                            actionText = "Kelola",
                            onAction = onManageClassesClick
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            overview.classSummaries.forEach { cls ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .width(156.dp)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            RoundedCornerShape(18.dp)
                                        )
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(onClick = onViewAllStudents)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = cls.className,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cls.studentCount} siswa",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = formatRupiahCompact(cls.totalBalance),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Transactions
                item {
                    SectionHeader(
                        title = "Transaksi Terbaru",
                        actionText = "Semua",
                        onAction = onViewAllTransactions
                    )
                }

                if (overview.transactions.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada transaksi tercatat. Tekan tombol Setor di atas untuk mencatat tabungan perdana.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(overview.transactions.take(6), key = { it.id }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            onClick = { onTransactionClick(tx) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(actionText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TargetSpotlightCard(
    student: Student,
    onClick: () -> Unit
) {
    val pct = (student.progressFraction * 100).toInt()
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .width(200.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudentAvatarBadge(name = student.fullName, size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = student.className,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRupiah(student.balance),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pct >= 100) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Target tercapai",
                            tint = AmberGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pct >= 100) DepositGreen else AmberGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { student.progressFraction },
                color = if (pct >= 100) DepositGreen else EmeraldVibrant,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Target ${formatRupiahCompact(student.targetAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
