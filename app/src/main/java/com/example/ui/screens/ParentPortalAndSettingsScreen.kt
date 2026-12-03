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
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.GradeStatus
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersonAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.util.Locale

@Composable
fun ParentPortalScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel,
    onNavigate: (AppSection) -> Unit
) {
    val children = state.scopedStudents()
    var selectedChildId by remember { mutableStateOf(children.firstOrNull()?.id) }

    LaunchedEffect(children) {
        if (selectedChildId == null || children.none { it.id == selectedChildId }) {
            selectedChildId = children.firstOrNull()?.id
        }
    }

    val child = children.firstOrNull { it.id == selectedChildId }
    val subjectsMap = state.subjects.associateBy { it.id }
    val classesMap = state.classes.associateBy { it.id }
    val sectionsMap = state.sections.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "بوابة ولي الأمر — ${state.currentUser?.fullName ?: ""}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (children.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.FamilyRestroom,
                    title = "لا يوجد أبناء مرتبطون بهذا الحساب",
                    description = "تأكد من مطابقة رقم هاتف ولي الأمر أو ربط الطالب بحساب ولي الأمر من لوحة الإدارة."
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(children, key = { it.id }) { st ->
                        FilterChip(
                            selected = st.id == selectedChildId,
                            onClick = { selectedChildId = st.id },
                            label = { Text(st.fullName) }
                        )
                    }
                }
            }

            child?.let { st ->
                val childGrades = state.grades.filter { it.studentId == st.id }
                val childAttendance = state.attendance.filter { it.studentId == st.id }
                val childHomeworks = state.homeworks.filter { it.classId == st.classId && it.sectionId == st.sectionId }
                val childExams = state.exams.filter { it.classId == st.classId }
                val avg = if (childGrades.isEmpty()) 0.0 else childGrades.map { it.percentage }.average()
                val absences = childAttendance.count { it.status == AttendanceStatus.ABSENT }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PersonAvatar(name = st.fullName, photoPath = st.photoPath, size = 54.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${classesMap[st.classId]?.name ?: ""} - شعبة ${sectionsMap[st.sectionId]?.name ?: ""} • ${st.schoolCode}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                StatusPill("${"%.1f".format(Locale.US, avg)}%", if (avg >= 50) SuccessGreen else DangerRed)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.exportStudentGradesPdf(st) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تقرير الدرجات PDF")
                                }
                                OutlinedButton(onClick = { onNavigate(AppSection.NOTIFICATIONS_MESSAGES) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("مراسلة الإدارة")
                                }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ملخص الحضور والمواظبة", fontWeight = FontWeight.Bold)
                            Text("أيام الغياب: $absences | إجمالي السجلات: ${childAttendance.size}")
                            childAttendance.take(4).forEach { a ->
                                Text("• ${a.date}: ${a.status.arabicTitle} ${if (a.reason.isNotBlank()) "(${a.reason})" else ""}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("درجات المواد (${childGrades.size})", fontWeight = FontWeight.Bold)
                            if (childGrades.isEmpty()) {
                                Text("لا توجد درجات مسجلة بعد.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                childGrades.forEach { g ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(subjectsMap[g.subjectId]?.name ?: "مادة")
                                        Text("${g.totalScore}/100 (${g.status.arabicTitle})", fontWeight = FontWeight.Bold, color = when (g.status) {
                                            GradeStatus.PASSED -> SuccessGreen
                                            GradeStatus.SUPPLEMENTARY -> WarningAmber
                                            GradeStatus.FAILED -> DangerRed
                                        })
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("الواجبات والامتحانات (${childHomeworks.size} واجب • ${childExams.size} امتحان)", fontWeight = FontWeight.Bold)
                            childHomeworks.take(4).forEach { hw ->
                                Text("• واجب: ${hw.title} (الموعد: ${hw.dueDate})", style = MaterialTheme.typography.bodySmall)
                            }
                            childExams.take(4).forEach { ex ->
                                Text("• امتحان: ${ex.title} (${ex.examDate})", style = MaterialTheme.typography.bodySmall, color = InfoBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    var schoolName by remember(state.settings.schoolName) { mutableStateOf(state.settings.schoolName) }
    var academicYear by remember(state.settings.academicYear) { mutableStateOf(state.settings.academicYear) }
    var semester by remember(state.settings.currentSemester) { mutableStateOf(state.settings.currentSemester) }
    var pickedLogoUri by remember { mutableStateOf<Uri?>(null) }

    var showCreateUserDialog by remember { mutableStateOf(false) }
    var resetPwdTarget by remember { mutableStateOf<UserEntity?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedLogoUri = uri
            viewModel.updateSchoolBranding(schoolName, uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Theme & Notifications
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("المظهر والإشعارات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("الوضع الليلي", fontWeight = FontWeight.Medium)
                            Text("تبديل بين النمط النهاري والليلي المريح للعين", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = state.settings.isDarkTheme, onCheckedChange = { viewModel.setDarkTheme(it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("إشعارات الهاتف", fontWeight = FontWeight.Medium)
                            Text("تنبيه فوري عند الغياب ونشر الدرجات", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = state.settings.notificationsEnabled,
                            onCheckedChange = {
                                viewModel.setNotificationsEnabled(it)
                                if (it) onRequestNotificationPermission()
                            }
                        )
                    }
                }
            }
        }

        // School Branding & Academic Period
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("هوية المدرسة والسنة الدراسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("اسم المدرسة") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("تغيير الشعار")
                        }
                        Button(onClick = { viewModel.updateSchoolBranding(schoolName, pickedLogoUri) }, modifier = Modifier.weight(1f)) {
                            Text("حفظ الاسم")
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("السنة الدراسية") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("الفصل الأول", "الفصل الثاني").forEach { sem ->
                            FilterChip(selected = semester == sem, onClick = { semester = sem }, label = { Text(sem) })
                        }
                    }
                    Button(onClick = { viewModel.updateAcademicPeriod(academicYear, semester) }, modifier = Modifier.fillMaxWidth()) {
                        Text("اعتماد السنة والفصل الدراسي")
                    }
                }
            }
        }

        // Users & Permissions
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إدارة الحسابات والصلاحيات (${state.users.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalButton(onClick = { showCreateUserDialog = true }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مستخدم")
                        }
                    }
                    state.users.forEach { u ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.fullName} (@${u.username})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text("${u.role.arabicTitle} • ${if (u.isActive) "نشط" else "معطل"}", style = MaterialTheme.typography.labelSmall)
                            }
                            Row {
                                IconButton(onClick = { resetPwdTarget = u }) {
                                    Icon(Icons.Default.Key, contentDescription = "تغيير كلمة المرور")
                                }
                                IconButton(onClick = { viewModel.toggleUserActive(u) }) {
                                    Icon(if (u.isActive) Icons.Default.Block else Icons.Default.CheckCircle, contentDescription = "تفعيل/تعطيل")
                                }
                                IconButton(onClick = { viewModel.deleteUser(u.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore + Demo Data
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("النسخ الاحتياطي والاستعادة والمزامنة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "قم بتصدير نسخة احتياطية شاملة بصيغة JSON لنقلها ومزامنتها بين الأجهزة أو استعادتها لاحقاً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تصدير نسخة")
                        }
                        OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("استعادة نسخة")
                        }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.loadOptionalDemoData("admin") }, modifier = Modifier.weight(1f)) {
                            Text("تعبئة بيانات تجريبية")
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("مسح كافة البيانات")
                        }
                    }
                }
            }
        }
    }

    if (showCreateUserDialog) {
        var fullName by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.TEACHER) }
        var linkedId by remember { mutableStateOf<Long?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateUserDialog = false },
            title = { Text("إنشاء حساب مستخدم جديد") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("الاسم الكامل *") })
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم *") })
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور *") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("الهاتف") })
                    Text("نوع الصلاحية:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UserRole.entries) { r ->
                            FilterChip(selected = role == r, onClick = { role = r; linkedId = null }, label = { Text(r.arabicTitle) })
                        }
                    }
                    when (role) {
                        UserRole.TEACHER -> if (state.teachers.isNotEmpty()) {
                            Text("ربط بملف المعلم:")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.teachers) { t -> FilterChip(selected = linkedId == t.id, onClick = { linkedId = t.id }, label = { Text(t.fullName) }) }
                            }
                        }
                        UserRole.STUDENT -> if (state.students.isNotEmpty()) {
                            Text("ربط بملف الطالب:")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.students) { st -> FilterChip(selected = linkedId == st.id, onClick = { linkedId = st.id }, label = { Text(st.fullName) }) }
                            }
                        }
                        UserRole.PARENT -> if (state.parents.isNotEmpty()) {
                            Text("ربط بملف ولي الأمر:")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.parents) { p -> FilterChip(selected = linkedId == p.id, onClick = { linkedId = p.id }, label = { Text(p.fullName) }) }
                            }
                        }
                        UserRole.ADMIN -> {}
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.createUser(fullName, username, password, role, phone, linkedId); showCreateUserDialog = false }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreateUserDialog = false }) { Text("إلغاء") } }
        )
    }

    resetPwdTarget?.let { u ->
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetPwdTarget = null },
            title = { Text("تغيير كلمة مرور ${u.fullName}") },
            text = { OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("كلمة المرور الجديدة") }) },
            confirmButton = { Button(onClick = { viewModel.resetUserPassword(u, newPass); resetPwdTarget = null }) { Text("تحديث") } },
            dismissButton = { TextButton(onClick = { resetPwdTarget = null }) { Text("إلغاء") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("تأكيد مسح البيانات") },
            text = { Text("سيتم حذف جميع الطلاب والدرجات والحضور والحسابات من هذا الجهاز. هل تريد المتابعة؟") },
            confirmButton = {
                Button(
                    onClick = { viewModel.clearAllDatabase(); showClearConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("مسح الكل") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("إلغاء") } }
        )
    }
}
