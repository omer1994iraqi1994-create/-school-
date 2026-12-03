package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.HomeworkEntity
import com.example.data.local.entity.HomeworkSubmissionEntity
import com.example.data.local.entity.UserRole
import com.example.data.repository.SchoolRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.io.File

@Composable
fun HomeworkScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val role = state.currentUser?.role
    val canManage = role == UserRole.ADMIN || role == UserRole.TEACHER
    val isStudent = role == UserRole.STUDENT

    var showCreateDialog by remember { mutableStateOf(false) }
    var submittingHomework by remember { mutableStateOf<HomeworkEntity?>(null) }
    var reviewingHomework by remember { mutableStateOf<HomeworkEntity?>(null) }

    val subjectsMap = state.subjects.associateBy { it.id }
    val classesMap = state.classes.associateBy { it.id }
    val sectionsMap = state.sections.associateBy { it.id }
    val studentsMap = state.students.associateBy { it.id }

    val myStudent = if (isStudent) state.students.firstOrNull { it.id == state.currentUser?.linkedEntityId } else null
    val scopedHomeworks = remember(state.homeworks, state.currentUser) {
        if (myStudent != null) {
            state.homeworks.filter { it.classId == myStudent.classId && it.sectionId == myStudent.sectionId }
        } else if (role == UserRole.PARENT) {
            val children = state.scopedStudents()
            state.homeworks.filter { hw -> children.any { it.classId == hw.classId && it.sectionId == hw.sectionId } }
        } else {
            state.homeworks
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.AddTask, contentDescription = "نشر واجب") },
                    text = { Text("واجب جديد") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (scopedHomeworks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "لا توجد واجبات أو أنشطة حالياً",
                    description = if (canManage) "انشر واجباً جديداً مع موعد التسليم والمرفقات لمتابعة إنجاز الطلاب." else "لا توجد واجبات مطلوبة حالياً."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(scopedHomeworks, key = { it.id }) { hw ->
                        val subs = state.homeworkSubmissions.filter { it.homeworkId == hw.id }
                        val mySub = myStudent?.let { st -> subs.firstOrNull { it.studentId == st.id } }

                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusPill("التسليم: ${hw.dueDate}", WarningAmber)
                                }
                                Text(
                                    "${subjectsMap[hw.subjectId]?.name ?: ""} • ${classesMap[hw.classId]?.name ?: ""} - ${sectionsMap[hw.sectionId]?.name ?: ""} • الدرجة: ${hw.maxScore}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfoBlue
                                )
                                Text(hw.description, style = MaterialTheme.typography.bodyMedium)
                                hw.attachmentPath?.let { path ->
                                    val f = File(path)
                                    if (f.exists()) {
                                        AsyncImage(
                                            model = f,
                                            contentDescription = "مرفق الواجب",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                }

                                if (isStudent) {
                                    if (mySub != null) {
                                        StatusPill(
                                            label = if (mySub.score != null) "تم التسليم — الدرجة: ${mySub.score}/${hw.maxScore}" else "تم التسليم (بانتظار التقييم)",
                                            color = SuccessGreen
                                        )
                                        if (mySub.teacherFeedback.isNotBlank()) {
                                            Text("ملاحظة المعلم: ${mySub.teacherFeedback}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    } else {
                                        Button(onClick = { submittingHomework = hw }, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Default.UploadFile, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("تسليم الواجب")
                                        }
                                    }
                                } else if (canManage) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(onClick = { reviewingHomework = hw }, modifier = Modifier.weight(1f)) {
                                            Text("التسليمات (${subs.size})")
                                        }
                                        OutlinedButton(onClick = { viewModel.sendHomeworkReminder(hw) }) {
                                            Icon(Icons.Default.Notifications, contentDescription = "تذكير", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تذكير")
                                        }
                                        IconButton(onClick = { viewModel.deleteHomework(hw.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = DangerRed)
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

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var subjectId by remember { mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L) }
        var classId by remember { mutableStateOf(state.classes.firstOrNull()?.id ?: 0L) }
        val secs = state.sections.filter { it.classId == classId }
        var sectionId by remember { mutableStateOf(secs.firstOrNull()?.id ?: 0L) }
        var dueDate by remember { mutableStateOf(SchoolRepository.todayIsoDate()) }
        var maxScore by remember { mutableStateOf("10") }
        var attachmentUri by remember { mutableStateOf<Uri?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) attachmentUri = it }
        LaunchedEffect(classId) { if (secs.none { it.id == sectionId }) sectionId = secs.firstOrNull()?.id ?: 0L }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("نشر واجب / نشاط جديد") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الواجب *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("التفاصيل") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Text("المادة:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.subjects) { s -> FilterChip(selected = subjectId == s.id, onClick = { subjectId = s.id }, label = { Text(s.name) }) }
                    }
                    Text("الصف والشعبة:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.classes) { c -> FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) }) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(secs) { s -> FilterChip(selected = sectionId == s.id, onClick = { sectionId = s.id }, label = { Text("شعبة ${s.name}") }) }
                    }
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("موعد التسليم (YYYY-MM-DD)") })
                    OutlinedTextField(value = maxScore, onValueChange = { maxScore = it }, label = { Text("الدرجة العظمى") })
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (attachmentUri != null) "تم إرفاق صورة" else "إرفاق صورة للواجب")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveHomework(
                        HomeworkEntity(
                            title = title, description = desc, subjectId = subjectId, classId = classId,
                            sectionId = sectionId, dueDate = dueDate, maxScore = maxScore.toDoubleOrNull() ?: 10.0
                        ),
                        attachmentUri
                    )
                    showCreateDialog = false
                }) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("إلغاء") } }
        )
    }

    submittingHomework?.let { hw ->
        var notes by remember { mutableStateOf("") }
        var attachmentUri by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) attachmentUri = it }
        AlertDialog(
            onDismissRequest = { submittingHomework = null },
            title = { Text("تسليم واجب: ${hw.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات أو حل الواجب") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (attachmentUri != null) "تم إرفاق صورة الحل" else "إرفاق صورة الحل (اختياري)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.submitHomework(hw.id, notes, attachmentUri)
                    submittingHomework = null
                }) { Text("إرسال الحل") }
            },
            dismissButton = { TextButton(onClick = { submittingHomework = null }) { Text("إلغاء") } }
        )
    }

    reviewingHomework?.let { hw ->
        val subs = state.homeworkSubmissions.filter { it.homeworkId == hw.id }
        var gradingTarget by remember { mutableStateOf<HomeworkSubmissionEntity?>(null) }
        AlertDialog(
            onDismissRequest = { reviewingHomework = null },
            title = { Text("تسليمات: ${hw.title}") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (subs.isEmpty()) {
                        Text("لم يسلم أي طالب هذا الواجب بعد.")
                    } else {
                        subs.forEach { sub ->
                            val stName = studentsMap[sub.studentId]?.fullName ?: "طالب"
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stName, fontWeight = FontWeight.Bold)
                                    if (sub.notes.isNotBlank()) Text(sub.notes, style = MaterialTheme.typography.bodySmall)
                                    sub.attachmentPath?.let { p ->
                                        val f = File(p)
                                        if (f.exists()) {
                                            AsyncImage(model = f, contentDescription = null, modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(sub.score?.let { "الدرجة: $it/${hw.maxScore}" } ?: "غير مقيم", color = InfoBlue, style = MaterialTheme.typography.labelMedium)
                                        TextButton(onClick = { gradingTarget = sub }) { Text("تقييم") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { reviewingHomework = null }) { Text("إغلاق") } }
        )

        gradingTarget?.let { sub ->
            var score by remember { mutableStateOf(sub.score?.toString() ?: hw.maxScore.toString()) }
            var feedback by remember { mutableStateOf(sub.teacherFeedback) }
            AlertDialog(
                onDismissRequest = { gradingTarget = null },
                title = { Text("تقييم واجب ${studentsMap[sub.studentId]?.fullName ?: ""}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = score, onValueChange = { score = it }, label = { Text("الدرجة (من ${hw.maxScore})") })
                        OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("ملاحظة للطالب") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.gradeHomeworkSubmission(sub, score.toDoubleOrNull() ?: 0.0, feedback)
                        gradingTarget = null
                    }) { Text("حفظ التقييم") }
                },
                dismissButton = { TextButton(onClick = { gradingTarget = null }) { Text("إلغاء") } }
            )
        }
    }
}
