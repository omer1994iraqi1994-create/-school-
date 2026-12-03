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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersonAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel

@Composable
fun TeachersScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel,
    onNavigate: (AppSection) -> Unit
) {
    val canManage = state.currentUser?.role == UserRole.ADMIN
    var showForm by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherEntity?>(null) }
    var assigningTeacher by remember { mutableStateOf<TeacherEntity?>(null) }

    val classesMap = state.classes.associateBy { it.id }
    val sectionsMap = state.sections.associateBy { it.id }
    val subjectsMap = state.subjects.associateBy { it.id }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { editingTeacher = null; showForm = true },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = "إضافة معلم") },
                    text = { Text("معلم جديد") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.teachers.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.CoPresent,
                    title = "لا يوجد معلمون مسجلون",
                    description = "أضف المعلمين، تخصصاتهم، والمواد والصفوف المسندة إليهم."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.teachers, key = { it.id }) { teacher ->
                        val tAssignments = state.teacherAssignments.filter { it.teacherId == teacher.id }
                        val tSlots = state.scheduleSlots.filter { it.teacherId == teacher.id }
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    PersonAvatar(name = teacher.fullName, photoPath = teacher.photoPath, size = 50.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(teacher.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("التخصص: ${teacher.specialization} • ${teacher.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill("${tSlots.size} حصص", InfoBlue)
                                }
                                if (tAssignments.isNotEmpty()) {
                                    Text(
                                        "المواد والصفوف: " + tAssignments.joinToString(" | ") { a ->
                                            "${subjectsMap[a.subjectId]?.name ?: ""} (${classesMap[a.classId]?.name ?: ""}-${sectionsMap[a.sectionId]?.name ?: ""})"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(onClick = { onNavigate(AppSection.GRADES) }) { Text("الدرجات") }
                                        TextButton(onClick = { onNavigate(AppSection.ATTENDANCE) }) { Text("الحضور") }
                                        TextButton(onClick = { onNavigate(AppSection.HOMEWORK) }) { Text("الواجبات") }
                                    }
                                    if (canManage) {
                                        Row {
                                            IconButton(onClick = { assigningTeacher = teacher }) {
                                                Icon(Icons.Default.AddLink, contentDescription = "تعيين مادة وصف")
                                            }
                                            IconButton(onClick = { editingTeacher = teacher; showForm = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = "تعديل")
                                            }
                                            IconButton(onClick = { viewModel.deleteTeacher(teacher.id) }) {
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
    }

    if (showForm) {
        var fullName by remember { mutableStateOf(editingTeacher?.fullName.orEmpty()) }
        var spec by remember { mutableStateOf(editingTeacher?.specialization.orEmpty()) }
        var phone by remember { mutableStateOf(editingTeacher?.phone.orEmpty()) }
        var email by remember { mutableStateOf(editingTeacher?.email.orEmpty()) }
        var address by remember { mutableStateOf(editingTeacher?.address.orEmpty()) }
        var hireDate by remember { mutableStateOf(editingTeacher?.hireDate ?: "2026-09-01") }
        var createAcc by remember { mutableStateOf(false) }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var photoUri by remember { mutableStateOf<Uri?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photoUri = it }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingTeacher == null) "إضافة معلم جديد" else "تعديل بيانات المعلم") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri != null) "تم اختيار الصورة" else "صورة المعلم (اختياري)")
                    }
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("التخصص") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hireDate, onValueChange = { hireDate = it }, label = { Text("تاريخ التعيين") }, modifier = Modifier.fillMaxWidth())
                    if (editingTeacher == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = createAcc, onCheckedChange = { createAcc = it })
                            Text("إنشاء حساب دخول للمعلم")
                        }
                        if (createAcc) {
                            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور") }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveTeacher(
                        TeacherEntity(
                            id = editingTeacher?.id ?: 0L,
                            fullName = fullName,
                            specialization = spec,
                            phone = phone,
                            email = email,
                            address = address,
                            hireDate = hireDate,
                            photoPath = editingTeacher?.photoPath
                        ),
                        photoUri,
                        if (createAcc) username else null,
                        if (createAcc) password else null
                    )
                    showForm = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("إلغاء") } }
        )
    }

    assigningTeacher?.let { teacher ->
        var classId by remember { mutableStateOf(state.classes.firstOrNull()?.id ?: 0L) }
        val secs = state.sections.filter { it.classId == classId }
        var sectionId by remember { mutableStateOf(secs.firstOrNull()?.id ?: 0L) }
        var subjectId by remember { mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L) }

        LaunchedEffect(classId) {
            if (secs.none { it.id == sectionId }) sectionId = secs.firstOrNull()?.id ?: 0L
        }

        AlertDialog(
            onDismissRequest = { assigningTeacher = null },
            title = { Text("تعيين صف ومادة لـ ${teacher.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الصف:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.classes) { c -> FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) }) }
                    }
                    Text("الشعبة:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(secs) { s -> FilterChip(selected = sectionId == s.id, onClick = { sectionId = s.id }, label = { Text(s.name) }) }
                    }
                    Text("المادة:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.subjects) { sub -> FilterChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, label = { Text(sub.name) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.assignTeacher(teacher.id, classId, sectionId, subjectId)
                    assigningTeacher = null
                }) { Text("ربط") }
            },
            dismissButton = { TextButton(onClick = { assigningTeacher = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun ClassesSubjectsScheduleScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val canManage = state.currentUser?.role == UserRole.ADMIN
    var selectedTab by remember { mutableStateOf(0) }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddSectionDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddSlotDialog by remember { mutableStateOf(false) }

    val daysArabic = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس")
    val classesMap = state.classes.associateBy { it.id }
    val sectionsMap = state.sections.associateBy { it.id }
    val subjectsMap = state.subjects.associateBy { it.id }
    val teachersMap = state.teachers.associateBy { it.id }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الصفوف والشعب") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المواد") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الجدول الأسبوعي") })
        }

        when (selectedTab) {
            0 -> {
                if (canManage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showAddClassDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("صف جديد")
                        }
                        OutlinedButton(onClick = { showAddSectionDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("شعبة جديدة")
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.classes, key = { it.id }) { cls ->
                        val clsSecs = state.sections.filter { it.classId == cls.id }
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(cls.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("المرحلة: ${cls.stage}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (canManage) {
                                        IconButton(onClick = { viewModel.deleteClass(cls.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الصف", tint = DangerRed)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    clsSecs.forEach { sec ->
                                        InputChip(
                                            selected = false,
                                            onClick = {},
                                            label = { Text("شعبة ${sec.name} (${sec.capacity})") },
                                            trailingIcon = if (canManage) {
                                                {
                                                    IconButton(onClick = { viewModel.deleteSection(sec.id) }, modifier = Modifier.size(18.dp)) {
                                                        Icon(Icons.Default.Close, contentDescription = "حذف الشعبة", modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (canManage) {
                    Button(onClick = { showAddSubjectDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.MenuBook, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة مادة دراسية")
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.subjects, key = { it.id }) { sub ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${sub.name} (${sub.code})", fontWeight = FontWeight.Bold)
                                    Text("درجة النجاح: ${sub.passMark} من ${sub.maxMark}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (canManage) {
                                    IconButton(onClick = { viewModel.deleteSubject(sub.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف المادة", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (canManage) {
                    Button(onClick = { showAddSlotDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Schedule, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة حصة للجدول الأسبوعي")
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items((0..4).toList()) { dayIdx ->
                        val daySlots = state.scheduleSlots.filter { it.dayOfWeek == dayIdx }.sortedBy { it.periodNumber }
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(daysArabic[dayIdx], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                if (daySlots.isEmpty()) {
                                    Text("لا توجد حصص مجدولة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    daySlots.forEach { slot ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "حصة ${slot.periodNumber} (${slot.startTime}-${slot.endTime}): ${subjectsMap[slot.subjectId]?.name ?: ""} • ${classesMap[slot.classId]?.name ?: ""}-${sectionsMap[slot.sectionId]?.name ?: ""} (${teachersMap[slot.teacherId]?.fullName ?: ""})",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (canManage) {
                                                IconButton(onClick = { viewModel.deleteScheduleSlot(slot.id) }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = DangerRed, modifier = Modifier.size(16.dp))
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
        }
    }

    if (showAddClassDialog) {
        var name by remember { mutableStateOf("") }
        var stage by remember { mutableStateOf("إعدادي") }
        AlertDialog(
            onDismissRequest = { showAddClassDialog = false },
            title = { Text("إضافة صف دراسي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصف (مثال: الرابع العلمي)") })
                    OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("المرحلة (ابتدائي / إعدادي / ثانوي)") })
                }
            },
            confirmButton = { Button(onClick = { viewModel.saveClass(name, stage); showAddClassDialog = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { showAddClassDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddSectionDialog) {
        var classId by remember { mutableStateOf(state.classes.firstOrNull()?.id ?: 0L) }
        var name by remember { mutableStateOf("") }
        var cap by remember { mutableStateOf("35") }
        AlertDialog(
            onDismissRequest = { showAddSectionDialog = false },
            title = { Text("إضافة شعبة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.classes) { c -> FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) }) }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الشعبة (أ، ب، ج...)") })
                    OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text("السعة") })
                }
            },
            confirmButton = { Button(onClick = { viewModel.saveSection(classId, name, cap.toIntOrNull() ?: 35); showAddSectionDialog = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { showAddSectionDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var passMark by remember { mutableStateOf("50") }
        var maxMark by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("إضافة مادة دراسية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المادة *") })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("رمز المادة") })
                    OutlinedTextField(value = passMark, onValueChange = { passMark = it }, label = { Text("درجة النجاح") })
                    OutlinedTextField(value = maxMark, onValueChange = { maxMark = it }, label = { Text("الدرجة العظمى") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveSubject(name, code, passMark.toDoubleOrNull() ?: 50.0, maxMark.toDoubleOrNull() ?: 100.0)
                    showAddSubjectDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAddSlotDialog) {
        var classId by remember { mutableStateOf(state.classes.firstOrNull()?.id ?: 0L) }
        val secs = state.sections.filter { it.classId == classId }
        var sectionId by remember { mutableStateOf(secs.firstOrNull()?.id ?: 0L) }
        var subjectId by remember { mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L) }
        var teacherId by remember { mutableStateOf(state.teachers.firstOrNull()?.id ?: 0L) }
        var dayIdx by remember { mutableStateOf(0) }
        var periodNum by remember { mutableStateOf("1") }
        var startTime by remember { mutableStateOf("08:00") }
        var endTime by remember { mutableStateOf("08:45") }

        LaunchedEffect(classId) { if (secs.none { it.id == sectionId }) sectionId = secs.firstOrNull()?.id ?: 0L }

        AlertDialog(
            onDismissRequest = { showAddSlotDialog = false },
            title = { Text("إضافة حصة دراسية") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اليوم:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((0..4).toList()) { d -> FilterChip(selected = dayIdx == d, onClick = { dayIdx = d }, label = { Text(daysArabic[d]) }) }
                    }
                    Text("الصف والشعبة:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.classes) { c -> FilterChip(selected = classId == c.id, onClick = { classId = c.id }, label = { Text(c.name) }) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(secs) { s -> FilterChip(selected = sectionId == s.id, onClick = { sectionId = s.id }, label = { Text("شعبة ${s.name}") }) }
                    }
                    Text("المادة والمعلم:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.subjects) { sub -> FilterChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, label = { Text(sub.name) }) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.teachers) { t -> FilterChip(selected = teacherId == t.id, onClick = { teacherId = t.id }, label = { Text(t.fullName) }) }
                    }
                    OutlinedTextField(value = periodNum, onValueChange = { periodNum = it }, label = { Text("رقم الحصة") })
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("وقت البداية") })
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("وقت النهاية") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveScheduleSlot(
                        ScheduleSlotEntity(
                            classId = classId, sectionId = sectionId, subjectId = subjectId, teacherId = teacherId,
                            dayOfWeek = dayIdx, periodNumber = periodNum.toIntOrNull() ?: 1, startTime = startTime, endTime = endTime
                        )
                    )
                    showAddSlotDialog = false
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddSlotDialog = false }) { Text("إلغاء") } }
        )
    }
}
