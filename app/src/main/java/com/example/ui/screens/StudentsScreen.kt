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
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.UserRole
import com.example.ui.components.*
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.util.Locale

@Composable
fun StudentsScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val canManage = state.currentUser?.role == UserRole.ADMIN
    var searchQuery by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<Long?>(null) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var transferringStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var inspectingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var deletingStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val classesMap = state.classes.associateBy { it.id }
    val sectionsMap = state.sections.associateBy { it.id }

    val filteredStudents = remember(state.students, searchQuery, selectedClassId, state.currentUser) {
        state.scopedStudents().filter { st ->
            val matchesClass = selectedClassId == null || st.classId == selectedClassId
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                st.fullName.contains(q, ignoreCase = true) ||
                st.schoolCode.contains(q, ignoreCase = true) ||
                st.parentName.contains(q, ignoreCase = true)
            matchesClass && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingStudent = null
                        showFormDialog = true
                    },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = "إضافة طالب") },
                    text = { Text("طالب جديد") },
                    modifier = Modifier.testTag("add_student_fab")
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
            Spacer(Modifier.height(4.dp))
            ArabicSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث بالاسم أو الرقم المدرسي أو اسم ولي الأمر...",
                testTag = "student_search_input"
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClassId == null,
                        onClick = { selectedClassId = null },
                        label = { Text("الكل (${state.scopedStudents().size})") }
                    )
                }
                items(state.classes, key = { it.id }) { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = { selectedClassId = cls.id },
                        label = { Text(cls.name) }
                    )
                }
            }

            if (filteredStudents.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "لا يوجد طلاب مطابقون",
                    description = if (canManage) "اضغط على زر \"طالب جديد\" لإضافة أول طالب أو تأكد من إنشاء الصفوف والشعب أولاً." else "لا توجد سجلات طلاب مطابقة لبحثك.",
                    actionLabel = if (canManage) "إضافة طالب" else null,
                    onAction = if (canManage) {
                        { editingStudent = null; showFormDialog = true }
                    } else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredStudents, key = { it.id }) { student ->
                        val clsName = classesMap[student.classId]?.name ?: "غير محدد"
                        val secName = sectionsMap[student.sectionId]?.name ?: "-"
                        val stGrades = state.grades.filter { it.studentId == student.id }
                        val avg = if (stGrades.isEmpty()) null else stGrades.map { it.percentage }.average()

                        ElevatedCard(
                            onClick = { inspectingStudent = student },
                            modifier = Modifier.fillMaxWidth().testTag("student_card_${student.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PersonAvatar(name = student.fullName, photoPath = student.photoPath, size = 52.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "الرقم المدرسي: ${student.schoolCode} • $clsName - شعبة $secName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "ولي الأمر: ${student.parentName} (${student.parentPhone})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (avg != null) {
                                        StatusPill(
                                            label = "${"%.1f".format(Locale.US, avg)}%",
                                            color = if (avg >= 50) SuccessGreen else DangerRed
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { inspectingStudent = student }) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("السجل الدراسي")
                                    }
                                    if (canManage) {
                                        TextButton(onClick = { transferringStudent = student }) {
                                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("نقل")
                                        }
                                        IconButton(onClick = {
                                            editingStudent = student
                                            showFormDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل")
                                        }
                                        IconButton(onClick = { deletingStudent = student }) {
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

    if (showFormDialog) {
        StudentFormDialog(
            initial = editingStudent,
            state = state,
            onDismiss = { showFormDialog = false },
            onSave = { st, photoUri, sUser, sPass, createParentAcc, pUser, pPass ->
                viewModel.saveStudent(st, photoUri, sUser, sPass, createParentAcc, pUser, pPass)
                showFormDialog = false
            }
        )
    }

    transferringStudent?.let { st ->
        TransferStudentDialog(
            student = st,
            state = state,
            onDismiss = { transferringStudent = null },
            onConfirm = { newClassId, newSectionId ->
                viewModel.transferStudent(st.id, newClassId, newSectionId)
                transferringStudent = null
            }
        )
    }

    inspectingStudent?.let { st ->
        StudentRecordDialog(
            student = st,
            state = state,
            onDismiss = { inspectingStudent = null },
            onExportPdf = { viewModel.exportStudentGradesPdf(st) }
        )
    }

    deletingStudent?.let { st ->
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text("حذف الطالب") },
            text = { Text("هل أنت متأكد من حذف الطالب ${st.fullName}؟ سيتم حذف جميع درجاته وسجلات حضوره.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStudent(st.id)
                        deletingStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingStudent = null }) { Text("إلغاء") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentFormDialog(
    initial: StudentEntity?,
    state: SmartSchoolUiState,
    onDismiss: () -> Unit,
    onSave: (StudentEntity, Uri?, String?, String?, Boolean, String?, String?) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var schoolCode by remember { mutableStateOf(initial?.schoolCode ?: "2026${(100..999).random()}") }
    var birthDate by remember { mutableStateOf(initial?.birthDate ?: "2013-01-01") }
    var selectedClassId by remember { mutableStateOf(initial?.classId ?: state.classes.firstOrNull()?.id ?: 0L) }
    val classSections = state.sections.filter { it.classId == selectedClassId }
    var selectedSectionId by remember { mutableStateOf(initial?.sectionId ?: classSections.firstOrNull()?.id ?: 0L) }
    var parentName by remember { mutableStateOf(initial?.parentName.orEmpty()) }
    var parentPhone by remember { mutableStateOf(initial?.parentPhone.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var academicNotes by remember { mutableStateOf(initial?.academicNotes.orEmpty()) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    var createStudentAccount by remember { mutableStateOf(false) }
    var studentUsername by remember { mutableStateOf("") }
    var studentPassword by remember { mutableStateOf("") }

    var createParentAccount by remember { mutableStateOf(false) }
    var parentUsername by remember { mutableStateOf("") }
    var parentPassword by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedPhotoUri = uri
    }

    LaunchedEffect(selectedClassId) {
        if (classSections.none { it.id == selectedSectionId }) {
            selectedSectionId = classSections.firstOrNull()?.id ?: 0L
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة طالب جديد" else "تعديل بيانات الطالب") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PersonAvatar(name = fullName.ifBlank { "ط" }, photoPath = initial?.photoPath, size = 56.dp)
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedPhotoUri != null) "تم اختيار الصورة" else "اختيار صورة الطالب")
                    }
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل *") }, modifier = Modifier.fillMaxWidth().testTag("student_name_input"))
                OutlinedTextField(value = schoolCode, onValueChange = { schoolCode = it }, label = { Text("الرقم المدرسي *") }, modifier = Modifier.fillMaxWidth().testTag("student_code_input"))
                OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("تاريخ الميلاد (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())

                Text("الصف الدراسي:", style = MaterialTheme.typography.labelLarge)
                if (state.classes.isEmpty()) {
                    Text("يرجى إنشاء صفوف وشعب أولاً من قسم الصفوف والمواد.", color = DangerRed, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.classes) { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = cls.id },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                    Text("الشعبة:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classSections) { sec ->
                            FilterChip(
                                selected = selectedSectionId == sec.id,
                                onClick = { selectedSectionId = sec.id },
                                label = { Text("شعبة ${sec.name}") }
                            )
                        }
                    }
                }

                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("اسم ولي الأمر *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("هاتف ولي الأمر *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = academicNotes, onValueChange = { academicNotes = it }, label = { Text("سجل الطالب وملاحظات دراسية") }, modifier = Modifier.fillMaxWidth(), minLines = 2)

                if (initial == null) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = createStudentAccount, onCheckedChange = { createStudentAccount = it })
                        Text("إنشاء حساب دخول للطالب", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (createStudentAccount) {
                        OutlinedTextField(value = studentUsername, onValueChange = { studentUsername = it }, label = { Text("اسم مستخدم الطالب") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = studentPassword, onValueChange = { studentPassword = it }, label = { Text("كلمة مرور الطالب") }, modifier = Modifier.fillMaxWidth())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = createParentAccount, onCheckedChange = { createParentAccount = it })
                        Text("إنشاء حساب دخول لولي الأمر", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (createParentAccount) {
                        OutlinedTextField(value = parentUsername, onValueChange = { parentUsername = it }, label = { Text("اسم مستخدم ولي الأمر") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = parentPassword, onValueChange = { parentPassword = it }, label = { Text("كلمة مرور ولي الأمر") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = StudentEntity(
                        id = initial?.id ?: 0L,
                        schoolCode = schoolCode,
                        fullName = fullName,
                        birthDate = birthDate,
                        classId = selectedClassId,
                        sectionId = selectedSectionId,
                        parentId = initial?.parentId,
                        parentName = parentName,
                        parentPhone = parentPhone,
                        address = address,
                        photoPath = initial?.photoPath,
                        academicNotes = academicNotes
                    )
                    onSave(
                        entity,
                        pickedPhotoUri,
                        if (createStudentAccount) studentUsername else null,
                        if (createStudentAccount) studentPassword else null,
                        createParentAccount,
                        if (createParentAccount) parentUsername else null,
                        if (createParentAccount) parentPassword else null
                    )
                },
                modifier = Modifier.testTag("save_student_button")
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun TransferStudentDialog(
    student: StudentEntity,
    state: SmartSchoolUiState,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    var targetClassId by remember { mutableStateOf(student.classId) }
    val targetSections = state.sections.filter { it.classId == targetClassId }
    var targetSectionId by remember { mutableStateOf(student.sectionId) }

    LaunchedEffect(targetClassId) {
        if (targetSections.none { it.id == targetSectionId }) {
            targetSectionId = targetSections.firstOrNull()?.id ?: 0L
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نقل الطالب: ${student.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر الصف الجديد:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.classes) { cls ->
                        FilterChip(
                            selected = targetClassId == cls.id,
                            onClick = { targetClassId = cls.id },
                            label = { Text(cls.name) }
                        )
                    }
                }
                Text("اختر الشعبة الجديدة:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(targetSections) { sec ->
                        FilterChip(
                            selected = targetSectionId == sec.id,
                            onClick = { targetSectionId = sec.id },
                            label = { Text("شعبة ${sec.name}") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(targetClassId, targetSectionId) }) { Text("تأكيد النقل") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun StudentRecordDialog(
    student: StudentEntity,
    state: SmartSchoolUiState,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit
) {
    val clsName = state.classes.firstOrNull { it.id == student.classId }?.name ?: "-"
    val secName = state.sections.firstOrNull { it.id == student.sectionId }?.name ?: "-"
    val stGrades = state.grades.filter { it.studentId == student.id }
    val stAttendance = state.attendance.filter { it.studentId == student.id }
    val subjectsMap = state.subjects.associateBy { it.id }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("السجل الدراسي: ${student.fullName}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الرقم المدرسي: ${student.schoolCode}")
                Text("الصف والشعبة: $clsName - شعبة $secName")
                Text("تاريخ الميلاد: ${student.birthDate}")
                Text("ولي الأمر: ${student.parentName} (${student.parentPhone})")
                Text("العنوان: ${student.address}")
                if (student.academicNotes.isNotBlank()) {
                    Text("ملاحظات السجل: ${student.academicNotes}", color = InfoBlue)
                }
                HorizontalDivider()
                Text("ملخص الحضور:", fontWeight = FontWeight.Bold)
                val present = stAttendance.count { it.status == AttendanceStatus.PRESENT }
                val absent = stAttendance.count { it.status == AttendanceStatus.ABSENT }
                val late = stAttendance.count { it.status == AttendanceStatus.LATE }
                Text("حاضر: $present | غائب: $absent | متأخر: $late")

                HorizontalDivider()
                Text("الدرجات المسجلة:", fontWeight = FontWeight.Bold)
                if (stGrades.isEmpty()) {
                    Text("لا توجد درجات مسجلة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    stGrades.forEach { g ->
                        val subName = subjectsMap[g.subjectId]?.name ?: "مادة"
                        Text("• $subName: ${g.totalScore}/100 (${g.status.arabicTitle})")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onExportPdf) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("كشف PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
