package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GradesScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val canEdit = state.currentUser?.role == UserRole.ADMIN || state.currentUser?.role == UserRole.TEACHER
    val scopedStudents = state.scopedStudents()
    val scopedGrades = state.scopedGrades()

    var selectedTab by remember { mutableStateOf(0) }
    var selectedStudentId by remember { mutableStateOf<Long?>(scopedStudents.firstOrNull()?.id) }
    var showGradeDialog by remember { mutableStateOf(false) }
    var editingGrade by remember { mutableStateOf<GradeEntity?>(null) }

    LaunchedEffect(scopedStudents) {
        if (selectedStudentId == null || scopedStudents.none { it.id == selectedStudentId }) {
            selectedStudentId = scopedStudents.firstOrNull()?.id
        }
    }

    val subjectsMap = state.subjects.associateBy { it.id }
    val studentsMap = scopedStudents.associateBy { it.id }

    Scaffold(
        floatingActionButton = {
            if (canEdit && selectedTab == 0 && scopedStudents.isNotEmpty() && state.subjects.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingGrade = null
                        showGradeDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = "رصد درجة") },
                    text = { Text("رصد / تعديل درجة") },
                    modifier = Modifier.testTag("add_grade_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("جدول الدرجات") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("سجل التعديلات (${state.gradeAudits.size})") })
            }

            if (selectedTab == 0) {
                // Student selector chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scopedStudents, key = { it.id }) { st ->
                        FilterChip(
                            selected = selectedStudentId == st.id,
                            onClick = { selectedStudentId = st.id },
                            label = { Text(st.fullName) }
                        )
                    }
                }

                val currentStudent = scopedStudents.firstOrNull { it.id == selectedStudentId }
                if (currentStudent == null) {
                    EmptyStateCard(
                        icon = Icons.Default.Grade,
                        title = "لا يوجد طلاب لعرض درجاتهم",
                        description = "أضف طلاباً ومواد دراسية لبدء رصد الدرجات واستخراج الكشوفات."
                    )
                } else {
                    val studentGrades = scopedGrades.filter { it.studentId == currentStudent.id }
                    val totalSum = studentGrades.sumOf { it.totalScore }
                    val avg = if (studentGrades.isEmpty()) 0.0 else studentGrades.map { it.percentage }.average()
                    val overallStatus = when {
                        studentGrades.isEmpty() -> "قيد الرصد"
                        studentGrades.any { it.status == GradeStatus.FAILED } -> "راسب"
                        studentGrades.any { it.status == GradeStatus.SUPPLEMENTARY } -> "مكمل"
                        else -> "ناجح"
                    }

                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(currentStudent.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "المجموع الكلي: ${"%.1f".format(Locale.US, totalSum)} | المعدل: ${"%.1f".format(Locale.US, avg)}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = overallStatus,
                                    color = when (overallStatus) {
                                        "ناجح" -> SuccessGreen
                                        "مكمل" -> WarningAmber
                                        "راسب" -> DangerRed
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.exportStudentGradesPdf(currentStudent) },
                                    modifier = Modifier.weight(1f).testTag("export_grades_pdf_button")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("استخراج ومشاركة PDF")
                                }
                            }
                        }
                    }

                    if (studentGrades.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Assessment,
                            title = "لا توجد درجات لهذا الطالب",
                            description = if (canEdit) "اضغط على زر \"رصد / تعديل درجة\" لإدخال درجات المواد." else "لم يتم نشر درجات بعد."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(studentGrades, key = { it.id }) { g ->
                                val subName = subjectsMap[g.subjectId]?.name ?: "مادة"
                                val statusColor = when (g.status) {
                                    GradeStatus.PASSED -> SuccessGreen
                                    GradeStatus.SUPPLEMENTARY -> WarningAmber
                                    GradeStatus.FAILED -> DangerRed
                                }
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(subName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StatusPill(g.status.arabicTitle, statusColor)
                                        }
                                        // Structured Score Grid
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            ScoreBox("الشهري (20)", g.monthlyScore)
                                            ScoreBox("نصف السنة (20)", g.midyearScore)
                                            ScoreBox("الواجبات (10)", g.homeworkScore)
                                            ScoreBox("النهائي (50)", g.finalScore)
                                        }
                                        HorizontalDivider()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "المجموع: ${g.totalScore}/100 (${"%.1f".format(Locale.US, g.percentage)}%)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (canEdit) {
                                                Row {
                                                    IconButton(onClick = {
                                                        editingGrade = g
                                                        showGradeDialog = true
                                                    }) {
                                                        Icon(Icons.Default.Edit, contentDescription = "تعديل الدرجة")
                                                    }
                                                    IconButton(onClick = { viewModel.deleteGrade(g.id) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "حذف الدرجة", tint = DangerRed)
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
            } else {
                // Audit Log Tab
                val allowedIds = scopedStudents.map { it.id }.toSet()
                val audits = state.gradeAudits.filter { it.studentId in allowedIds }
                if (audits.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.History,
                        title = "سجل التعديلات فارغ",
                        description = "يتم توثيق كل تعديل على درجات الطلاب هنا تلقائياً مع اسم المعدل والسبب."
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(audits, key = { it.id }) { audit ->
                            val stName = studentsMap[audit.studentId]?.fullName ?: "طالب"
                            val subName = subjectsMap[audit.subjectId]?.name ?: "مادة"
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("$stName • $subName", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("السابق: ${audit.previousSummary}", style = MaterialTheme.typography.bodySmall, color = DangerRed)
                                    Text("الجديد: ${audit.newSummary}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                                    Text("السبب: ${audit.reason} | المعدّل: ${audit.editorName} | ${fmt.format(Date(audit.editedAt))}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGradeDialog) {
        GradeEntryDialog(
            state = state,
            scopedStudents = scopedStudents,
            preselectedStudentId = editingGrade?.studentId ?: selectedStudentId,
            initialGrade = editingGrade,
            onDismiss = { showGradeDialog = false },
            onSave = { student, subject, m, mid, hw, fin, reason, notify ->
                viewModel.saveGrade(student, subject, m, mid, hw, fin, reason, notify)
                showGradeDialog = false
            }
        )
    }
}

@Composable
private fun ScoreBox(label: String, score: Double) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${"%.1f".format(Locale.US, score)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GradeEntryDialog(
    state: SmartSchoolUiState,
    scopedStudents: List<StudentEntity>,
    preselectedStudentId: Long?,
    initialGrade: GradeEntity?,
    onDismiss: () -> Unit,
    onSave: (StudentEntity, SubjectEntity, Double, Double, Double, Double, String, Boolean) -> Unit
) {
    var studentId by remember { mutableStateOf(preselectedStudentId ?: scopedStudents.firstOrNull()?.id ?: 0L) }
    var subjectId by remember { mutableStateOf(initialGrade?.subjectId ?: state.subjects.firstOrNull()?.id ?: 0L) }
    var monthly by remember { mutableStateOf(initialGrade?.monthlyScore?.toString() ?: "") }
    var midyear by remember { mutableStateOf(initialGrade?.midyearScore?.toString() ?: "") }
    var homework by remember { mutableStateOf(initialGrade?.homeworkScore?.toString() ?: "") }
    var finalScore by remember { mutableStateOf(initialGrade?.finalScore?.toString() ?: "") }
    var reason by remember { mutableStateOf("") }
    var notifyParent by remember { mutableStateOf(true) }

    val mVal = monthly.toDoubleOrNull() ?: 0.0
    val midVal = midyear.toDoubleOrNull() ?: 0.0
    val hwVal = homework.toDoubleOrNull() ?: 0.0
    val fVal = finalScore.toDoubleOrNull() ?: 0.0
    val previewTotal = mVal + midVal + hwVal + fVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialGrade == null) "رصد درجة مادة" else "تعديل درجة مادة") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("الطالب:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scopedStudents) { st ->
                        FilterChip(
                            selected = studentId == st.id,
                            onClick = { studentId = st.id },
                            label = { Text(st.fullName) }
                        )
                    }
                }
                Text("المادة:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.subjects) { sub ->
                        FilterChip(
                            selected = subjectId == sub.id,
                            onClick = { subjectId = sub.id },
                            label = { Text(sub.name) }
                        )
                    }
                }
                OutlinedTextField(value = monthly, onValueChange = { monthly = it }, label = { Text("الامتحان الشهري (من 20)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = midyear, onValueChange = { midyear = it }, label = { Text("نصف السنة (من 20)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = homework, onValueChange = { homework = it }, label = { Text("الواجبات والأنشطة (من 10)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = finalScore, onValueChange = { finalScore = it }, label = { Text("الامتحان النهائي (من 50)") }, modifier = Modifier.fillMaxWidth())
                Text(
                    "المجموع التلقائي: ${"%.1f".format(Locale.US, previewTotal)} / 100",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (initialGrade != null) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("سبب التعديل (يُحفظ في السجل)") }, modifier = Modifier.fillMaxWidth())
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = notifyParent, onCheckedChange = { notifyParent = it })
                    Text("إرسال إشعار لولي الأمر بالدرجة", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val st = scopedStudents.firstOrNull { it.id == studentId } ?: return@Button
                    val sub = state.subjects.firstOrNull { it.id == subjectId } ?: return@Button
                    onSave(st, sub, mVal, midVal, hwVal, fVal, reason, notifyParent)
                }
            ) { Text("حفظ الدرجة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
