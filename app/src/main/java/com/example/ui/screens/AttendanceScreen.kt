package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersonAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AttendanceScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val canEdit = state.currentUser?.role == UserRole.ADMIN || state.currentUser?.role == UserRole.TEACHER
    val scopedStudents = state.scopedStudents()
    val scopedAttendance = state.scopedAttendance()

    var selectedTab by remember { mutableStateOf(0) }
    var selectedDate by remember { mutableStateOf(SchoolRepository.todayIsoDate()) }
    var selectedClassId by remember { mutableStateOf<Long?>(null) }
    var absenceReasonTarget by remember { mutableStateOf<Pair<StudentEntity, AttendanceStatus>?>(null) }
    var reportPeriod by remember { mutableStateOf("daily") }

    val filteredStudents = scopedStudents.filter { selectedClassId == null || it.classId == selectedClassId }
    val todayMap = scopedAttendance.filter { it.date == selectedDate }.associateBy { it.studentId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("attendance_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("تسجيل اليوم") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("التقارير والنسب") })
        }

        if (selectedTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = selectedDate,
                    onValueChange = { selectedDate = it },
                    label = { Text("التاريخ (YYYY-MM-DD)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                if (canEdit && filteredStudents.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = { viewModel.markAllPresent(filteredStudents, selectedDate) },
                        modifier = Modifier.testTag("bulk_present_button")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحضير الكل")
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClassId == null,
                        onClick = { selectedClassId = null },
                        label = { Text("جميع الصفوف") }
                    )
                }
                items(state.classes) { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = { selectedClassId = cls.id },
                        label = { Text(cls.name) }
                    )
                }
            }

            if (filteredStudents.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.EventAvailable,
                    title = "لا يوجد طلاب لتسجيل الحضور",
                    description = "أضف طلاباً أولاً لتتمكن من متابعة الحضور والغياب اليومي."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredStudents, key = { it.id }) { st ->
                        val record = todayMap[st.id]
                        val allForStudent = scopedAttendance.filter { it.studentId == st.id }
                        val presRate = if (allForStudent.isEmpty()) 100.0 else {
                            (allForStudent.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE } * 100.0) / allForStudent.size
                        }

                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PersonAvatar(name = st.fullName, photoPath = st.photoPath, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "نسبة الحضور: ${"%.1f".format(Locale.US, presRate)}% (${allForStudent.size} أيام)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (record != null) {
                                        val c = when (record.status) {
                                            AttendanceStatus.PRESENT -> SuccessGreen
                                            AttendanceStatus.ABSENT -> DangerRed
                                            AttendanceStatus.LATE -> WarningAmber
                                            AttendanceStatus.EXCUSED -> InfoBlue
                                        }
                                        StatusPill(record.status.arabicTitle, c)
                                    }
                                }
                                if (record?.reason?.isNotBlank() == true) {
                                    Text("السبب: ${record.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (canEdit) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceStatus.entries.forEach { stStatus ->
                                            val isSelected = record?.status == stStatus
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    if (stStatus == AttendanceStatus.ABSENT || stStatus == AttendanceStatus.LATE || stStatus == AttendanceStatus.EXCUSED) {
                                                        absenceReasonTarget = st to stStatus
                                                    } else {
                                                        viewModel.recordAttendance(st, selectedDate, stStatus, "", false)
                                                    }
                                                },
                                                label = { Text(stStatus.arabicTitle, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Reports & History Tab (Daily / Weekly / Monthly)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("daily" to "يومي", "weekly" to "أسبوعي", "monthly" to "شهري").forEach { (key, title) ->
                    FilterChip(
                        selected = reportPeriod == key,
                        onClick = { reportPeriod = key },
                        label = { Text(title) }
                    )
                }
            }

            val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
            val cutoffDate = remember(reportPeriod, selectedDate) {
                val cal = Calendar.getInstance()
                runCatching { cal.time = sdf.parse(selectedDate) ?: cal.time }
                when (reportPeriod) {
                    "weekly" -> cal.add(Calendar.DAY_OF_YEAR, -7)
                    "monthly" -> cal.add(Calendar.DAY_OF_YEAR, -30)
                }
                sdf.format(cal.time)
            }

            val periodRecords = scopedAttendance.filter {
                if (reportPeriod == "daily") it.date == selectedDate else it.date >= cutoffDate
            }

            val presentCount = periodRecords.count { it.status == AttendanceStatus.PRESENT }
            val absentCount = periodRecords.count { it.status == AttendanceStatus.ABSENT }
            val lateCount = periodRecords.count { it.status == AttendanceStatus.LATE }
            val excusedCount = periodRecords.count { it.status == AttendanceStatus.EXCUSED }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ملخص الفترة (${if (reportPeriod == "daily") selectedDate else "من $cutoffDate"})", fontWeight = FontWeight.Bold)
                    Text("حاضر: $presentCount  •  غائب: $absentCount  •  متأخر: $lateCount  •  مجاز: $excusedCount")
                }
            }

            val studentsMap = scopedStudents.associateBy { it.id }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(periodRecords, key = { it.id }) { rec ->
                    val name = studentsMap[rec.studentId]?.fullName ?: "طالب"
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${rec.date}${if (rec.reason.isNotBlank()) " — ${rec.reason}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = rec.status.arabicTitle,
                                color = when (rec.status) {
                                    AttendanceStatus.PRESENT -> SuccessGreen
                                    AttendanceStatus.ABSENT -> DangerRed
                                    AttendanceStatus.LATE -> WarningAmber
                                    AttendanceStatus.EXCUSED -> InfoBlue
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    absenceReasonTarget?.let { (student, status) ->
        var reason by remember { mutableStateOf("") }
        var notifyParent by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { absenceReasonTarget = null },
            title = { Text("تسجيل ${status.arabicTitle}: ${student.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("السبب (اختياري)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = notifyParent, onCheckedChange = { notifyParent = it })
                        Text("إرسال إشعار فوري لولي الأمر", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.recordAttendance(student, selectedDate, status, reason, notifyParent)
                    absenceReasonTarget = null
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { absenceReasonTarget = null }) { Text("إلغاء") }
            }
        )
    }
}
