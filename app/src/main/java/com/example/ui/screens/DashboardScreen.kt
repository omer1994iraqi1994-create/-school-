package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.GradeStatus
import com.example.data.local.entity.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.components.*
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.SmartSchoolUiState
import java.io.File
import java.util.Locale

@Composable
fun DashboardScreen(
    state: SmartSchoolUiState,
    onNavigate: (AppSection) -> Unit
) {
    val today = SchoolRepository.todayIsoDate()
    val scopedStudents = state.scopedStudents()
    val scopedGrades = state.scopedGrades()
    val scopedAttendance = state.scopedAttendance()
    val todayRecords = scopedAttendance.filter { it.date == today }
    val presentToday = todayRecords.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
    val absentToday = todayRecords.count { it.status == AttendanceStatus.ABSENT }

    val passedCount = scopedGrades.count { it.status == GradeStatus.PASSED }
    val suppCount = scopedGrades.count { it.status == GradeStatus.SUPPLEMENTARY }
    val failedCount = scopedGrades.count { it.status == GradeStatus.FAILED }
    val passRate = if (scopedGrades.isEmpty()) 0 else ((passedCount * 100.0) / scopedGrades.size).toInt()

    val subjectPerformanceBars = state.subjects.take(5).mapIndexed { idx, sub ->
        val subGrades = scopedGrades.filter { it.subjectId == sub.id }
        val avg = if (subGrades.isEmpty()) 0f else subGrades.map { it.percentage }.average().toFloat()
        val colors = listOf(
            MaterialTheme.colorScheme.primary,
            SuccessGreen,
            InfoBlue,
            WarningAmber,
            MaterialTheme.colorScheme.secondary
        )
        ChartSegment(sub.name, avg, colors[idx % colors.size])
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero School Welcome Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_school_banner_1796278490989),
                        contentDescription = state.settings.schoolName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val logoFile = state.settings.schoolLogoPath?.let { File(it) }?.takeIf { it.exists() }
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = "شعار المدرسة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_school_emblem_1796278490630),
                                contentDescription = "شعار المدرسة",
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "مرحباً، ${state.currentUser?.fullName ?: ""}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${state.settings.schoolName} • ${state.settings.academicYear} (${state.settings.currentSemester})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "الصلاحية: ${state.currentUser?.role?.arabicTitle ?: ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = if (state.currentUser?.role == UserRole.STUDENT) "حسابي الطلابي" else "إجمالي الطلاب",
                        value = scopedStudents.size.toString(),
                        subtitle = "طالب مسجل",
                        icon = Icons.Default.School,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = if (AppSection.STUDENTS in state.allowedSections()) {
                            { onNavigate(AppSection.STUDENTS) }
                        } else null
                    )
                    KpiStatCard(
                        title = "المعلمون",
                        value = state.teachers.size.toString(),
                        subtitle = "معلم وكادر تدريسي",
                        icon = Icons.Default.CoPresent,
                        accentColor = InfoBlue,
                        modifier = Modifier.weight(1f),
                        onClick = if (AppSection.TEACHERS in state.allowedSections()) {
                            { onNavigate(AppSection.TEACHERS) }
                        } else null
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "الصفوف والشُعب",
                        value = "${state.classes.size} / ${state.sections.size}",
                        subtitle = "${state.subjects.size} مادة دراسية",
                        icon = Icons.Default.Class,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppSection.CLASSES_SUBJECTS) }
                    )
                    KpiStatCard(
                        title = "الحضور اليوم",
                        value = "$presentToday",
                        subtitle = "غائب اليوم: $absentToday",
                        icon = Icons.Default.EventAvailable,
                        accentColor = SuccessGreen,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(AppSection.ATTENDANCE) }
                    )
                }
            }
        }

        // Quick Action Shortcuts
        item {
            Text(
                text = "وصول سريع للأقسام",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val shortcuts = listOf(
                    Triple(AppSection.GRADES, Icons.Default.Grade, "الدرجات"),
                    Triple(AppSection.ATTENDANCE, Icons.Default.FactCheck, "الحضور"),
                    Triple(AppSection.EXAMS, Icons.Default.Quiz, "الامتحانات"),
                    Triple(AppSection.HOMEWORK, Icons.AutoMirrored.Filled.Assignment, "الواجبات"),
                    Triple(AppSection.NOTIFICATIONS_MESSAGES, Icons.Default.NotificationsActive, "الإشعارات"),
                    Triple(AppSection.REPORTS, Icons.Default.Assessment, "التقارير")
                ).filter { it.first in state.allowedSections() }

                items(shortcuts) { (section, icon, label) ->
                    FilledTonalButton(
                        onClick = { onNavigate(section) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label)
                    }
                }
            }
        }

        // Charts: Pass/Fail Donut + Subject Performance Bars
        item {
            DonutSummaryChart(
                title = "إحصائيات الدرجات والنجاح والرسوب",
                centerLabel = "النجاح $passRate%",
                segments = listOf(
                    ChartSegment("ناجح", passedCount.toFloat(), SuccessGreen),
                    ChartSegment("مكمل", suppCount.toFloat(), WarningAmber),
                    ChartSegment("راسب", failedCount.toFloat(), DangerRed)
                )
            )
        }

        item {
            BarPerformanceChart(
                title = "متوسط الأداء حسب المواد الدراسية",
                bars = subjectPerformanceBars
            )
        }

        // Attendance overview card
        item {
            val totalAtt = scopedAttendance.size.coerceAtLeast(1)
            val totalPresent = scopedAttendance.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
            val attRate = (totalPresent * 100.0) / totalAtt
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مؤشر الحضور العام", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(
                            label = "${"%.1f".format(Locale.US, attRate)}%",
                            color = if (attRate >= 85) SuccessGreen else WarningAmber
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (attRate / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "إجمالي السجلات: ${scopedAttendance.size} | الحضور: $totalPresent | الغياب: ${scopedAttendance.count { it.status == AttendanceStatus.ABSENT }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Latest Announcements
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("آخر الإعلانات والتنبيهات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onNavigate(AppSection.NOTIFICATIONS_MESSAGES) }) {
                    Text("عرض الكل")
                }
            }
        }

        val latestAlerts = state.scopedNotifications().take(4)
        if (latestAlerts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Campaign,
                    title = "لا توجد إعلانات حالياً",
                    description = "ستظهر هنا آخر الإعلانات المدرسية وتنبيهات الحضور والدرجات."
                )
            }
        } else {
            items(latestAlerts, key = { it.id }) { alert ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Campaign,
                                contentDescription = alert.category.arabicTitle,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(alert.category.arabicTitle, MaterialTheme.colorScheme.primary)
                            }
                            Text(alert.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
