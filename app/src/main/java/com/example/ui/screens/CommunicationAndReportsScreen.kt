package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.GradeStatus
import com.example.data.local.entity.UserRole
import com.example.ui.components.ChartSegment
import com.example.ui.components.DonutSummaryChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsMessagesScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val role = state.currentUser?.role
    val canPublish = role == UserRole.ADMIN || role == UserRole.TEACHER
    var selectedTab by remember { mutableStateOf(0) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showComposeMsgDialog by remember { mutableStateOf(false) }

    val myNotifications = state.scopedNotifications()
    val myUserId = state.currentUser?.id ?: -1L
    val myMessages = state.messages.filter { it.senderUserId == myUserId || it.receiverUserId == myUserId }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0 && canPublish) {
                ExtendedFloatingActionButton(
                    onClick = { showAnnouncementDialog = true },
                    icon = { Icon(Icons.Default.Campaign, contentDescription = "نشر إعلان") },
                    text = { Text("إعلان جديد") }
                )
            } else if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = { showComposeMsgDialog = true },
                    icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "رسالة جديدة") },
                    text = { Text("رسالة خاصة") }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الإشعارات والإعلانات (${myNotifications.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الرسائل الخاصة (${myMessages.size})") })
            }

            if (selectedTab == 0) {
                if (myNotifications.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.NotificationsNone,
                        title = "لا توجد إشعارات",
                        description = "تظهر هنا إشعارات الغياب، الدرجات، الامتحانات، الواجبات، وإعلانات المدرسة."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(myNotifications, key = { it.id }) { n ->
                            ElevatedCard(
                                onClick = { viewModel.markNotificationRead(n.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(n.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(n.category.arabicTitle, if (n.isRead) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
                                    }
                                    Text(n.body, style = MaterialTheme.typography.bodyMedium)
                                    Text(fmt.format(Date(n.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                if (myMessages.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.MarkEmailUnread,
                        title = "صندوق الرسائل فارغ",
                        description = "تواصل مباشرة عبر الرسائل الخاصة بين الإدارة والمعلمين وأولياء الأمور والطلاب."
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(myMessages, key = { it.id }) { m ->
                            val isIncoming = m.receiverUserId == myUserId
                            ElevatedCard(
                                onClick = { if (isIncoming && !m.isRead) viewModel.markMessageRead(m.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(m.subject, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(if (isIncoming) "وارد" else "صادر", if (isIncoming) InfoBlue else SuccessGreen)
                                    }
                                    Text(
                                        if (isIncoming) "من: ${m.senderName} (${m.senderRole.arabicTitle})" else "إلى: ${m.receiverName} (${m.receiverRole.arabicTitle})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(m.body, style = MaterialTheme.typography.bodyMedium)
                                    Text(fmt.format(Date(m.sentAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var targetRole by remember { mutableStateOf("ALL") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("نشر إعلان مدرسي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الإعلان *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("نص الإعلان *") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Text("الفئة المستهدفة:")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ALL" to "الجميع", "PARENT" to "أولياء الأمور", "STUDENT" to "الطلاب", "TEACHER" to "المعلمون")) { (k, l) ->
                            FilterChip(selected = targetRole == k, onClick = { targetRole = k }, label = { Text(l) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.publishAnnouncement(title, body, targetRole); showAnnouncementDialog = false }) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showComposeMsgDialog) {
        val otherUsers = state.users.filter { it.id != myUserId && it.isActive }
        var receiverId by remember { mutableStateOf(otherUsers.firstOrNull()?.id ?: 0L) }
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showComposeMsgDialog = false },
            title = { Text("إرسال رسالة خاصة") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إلى:")
                    if (otherUsers.isEmpty()) {
                        Text("لا توجد حسابات أخرى متاحة للمراسلة.", color = DangerRed)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(otherUsers) { u ->
                                FilterChip(
                                    selected = receiverId == u.id,
                                    onClick = { receiverId = u.id },
                                    label = { Text("${u.fullName} (${u.role.arabicTitle})") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("الموضوع *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("نص الرسالة *") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val rec = otherUsers.firstOrNull { it.id == receiverId } ?: return@Button
                    viewModel.sendMessage(rec, subject, body)
                    showComposeMsgDialog = false
                }) { Text("إرسال") }
            },
            dismissButton = { TextButton(onClick = { showComposeMsgDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun ReportsScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val scopedStudents = state.scopedStudents()
    val scopedGrades = state.scopedGrades()
    val scopedAttendance = state.scopedAttendance()

    val passed = scopedGrades.count { it.status == GradeStatus.PASSED }
    val supp = scopedGrades.count { it.status == GradeStatus.SUPPLEMENTARY }
    val failed = scopedGrades.count { it.status == GradeStatus.FAILED }

    val topAchievers = scopedStudents.mapNotNull { st ->
        val g = scopedGrades.filter { it.studentId == st.id }
        if (g.isEmpty()) null else st to g.map { it.percentage }.average()
    }.filter { it.second >= 85.0 }.sortedByDescending { it.second }

    val needsFollowUp = scopedStudents.mapNotNull { st ->
        val g = scopedGrades.filter { it.studentId == st.id }
        val avg = if (g.isEmpty()) null else g.map { it.percentage }.average()
        val abs = scopedAttendance.count { it.studentId == st.id && it.status == AttendanceStatus.ABSENT }
        if ((avg != null && avg < 60.0) || abs >= 2) Triple(st, avg ?: 0.0, abs) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DonutSummaryChart(
                title = "إحصائيات النجاح والرسوب",
                centerLabel = "${scopedGrades.size} درجة",
                segments = listOf(
                    ChartSegment("ناجح", passed.toFloat(), SuccessGreen),
                    ChartSegment("مكمل", supp.toFloat(), WarningAmber),
                    ChartSegment("راسب", failed.toFloat(), DangerRed)
                )
            )
        }

        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تصدير التقارير الرسمية (PDF و Excel)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.exportFullSchoolReport("grades", asCsv = false) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("درجات PDF")
                        }
                        OutlinedButton(onClick = { viewModel.exportFullSchoolReport("grades", asCsv = true) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("درجات Excel")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.exportFullSchoolReport("attendance", asCsv = false) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حضور PDF")
                        }
                        OutlinedButton(onClick = { viewModel.exportFullSchoolReport("attendance", asCsv = true) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حضور Excel")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { viewModel.exportFullSchoolReport("top", asCsv = false) }, modifier = Modifier.weight(1f)) {
                            Text("تقرير المتفوقين PDF")
                        }
                        FilledTonalButton(onClick = { viewModel.exportFullSchoolReport("followup", asCsv = false) }, modifier = Modifier.weight(1f)) {
                            Text("تقرير المتابعة PDF")
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الطلاب المتفوقون (معدل ≥ 85%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    if (topAchievers.isEmpty()) {
                        Text("لا يوجد طلاب ضمن هذه الفئة حالياً.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        topAchievers.forEach { (st, avg) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${st.fullName} (${st.schoolCode})")
                                StatusPill("${"%.1f".format(Locale.US, avg)}%", SuccessGreen)
                            }
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("طلاب يحتاجون إلى متابعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DangerRed)
                    if (needsFollowUp.isEmpty()) {
                        Text("جميع الطلاب في وضع دراسي ومواظبة مستقرة.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        needsFollowUp.forEach { (st, avg, abs) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(st.fullName, modifier = Modifier.weight(1f))
                                Text("معدل: ${"%.1f".format(Locale.US, avg)}% | غياب: $abs", style = MaterialTheme.typography.labelMedium, color = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
