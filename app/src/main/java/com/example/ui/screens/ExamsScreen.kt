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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.entity.*
import com.example.data.repository.SchoolRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.File

@Composable
fun ExamsScreen(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val role = state.currentUser?.role
    val canManage = role == UserRole.ADMIN || role == UserRole.TEACHER
    val isStudent = role == UserRole.STUDENT

    var selectedTab by remember { mutableStateOf(if (canManage) 0 else 1) }
    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionEntity?>(null) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var activeExamToTake by remember { mutableStateOf<ExamEntity?>(null) }
    var gradingSubmission by remember { mutableStateOf<ExamSubmissionEntity?>(null) }
    var filterSubjectId by remember { mutableStateOf<Long?>(null) }

    val subjectsMap = state.subjects.associateBy { it.id }
    val classesMap = state.classes.associateBy { it.id }
    val studentsMap = state.students.associateBy { it.id }
    val questionsMap = state.questions.associateBy { it.id }

    val myStudent = if (isStudent) state.students.firstOrNull { it.id == state.currentUser?.linkedEntityId } else null
    val visibleExams = remember(state.exams, state.currentUser, filterSubjectId) {
        state.exams.filter { ex ->
            val matchesSub = filterSubjectId == null || ex.subjectId == filterSubjectId
            val matchesStudent = if (myStudent != null) {
                ex.classId == myStudent.classId && (ex.sectionId == null || ex.sectionId == myStudent.sectionId)
            } else true
            matchesSub && matchesStudent
        }
    }

    if (activeExamToTake != null) {
        val exam = activeExamToTake!!
        val examQuestions = exam.questionIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.mapNotNull { questionsMap[it] }
        InteractiveExamTaker(
            exam = exam,
            questions = examQuestions,
            onCancel = { activeExamToTake = null },
            onSubmit = { answers ->
                viewModel.submitStudentExam(exam, examQuestions, answers)
                activeExamToTake = null
            }
        )
        return
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                if (selectedTab == 0) {
                    ExtendedFloatingActionButton(
                        onClick = { editingQuestion = null; showQuestionDialog = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = "إضافة سؤال") },
                        text = { Text("سؤال جديد") },
                        modifier = Modifier.testTag("add_question_fab")
                    )
                } else if (selectedTab == 1) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateExamDialog = true },
                        icon = { Icon(Icons.Default.PostAdd, contentDescription = "إنشاء امتحان") },
                        text = { Text("إنشاء امتحان") },
                        modifier = Modifier.testTag("create_exam_fab")
                    )
                }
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
            TabRow(selectedTabIndex = if (canManage) selectedTab else (selectedTab - 1).coerceAtLeast(0)) {
                if (canManage) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("بنك الأسئلة (${state.questions.size})") })
                }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الامتحانات (${visibleExams.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("النتائج والتصحيح") })
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = filterSubjectId == null, onClick = { filterSubjectId = null }, label = { Text("كل المواد") })
                }
                items(state.subjects) { sub ->
                    FilterChip(selected = filterSubjectId == sub.id, onClick = { filterSubjectId = sub.id }, label = { Text(sub.name) })
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredQ = state.questions.filter { filterSubjectId == null || it.subjectId == filterSubjectId }
                    if (filteredQ.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.LibraryBooks,
                            title = "بنك الأسئلة فارغ",
                            description = "أضف أسئلة اختيار من متعدد، صح وخطأ، أكمل الفراغ، تعاريف، وأسئلة مقالية مع إمكانية إرفاق صور."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredQ, key = { it.id }) { q ->
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            StatusPill(q.type.arabicTitle, InfoBlue)
                                            StatusPill("${q.marks} درجة", SuccessGreen)
                                        }
                                        Text(q.prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        q.imagePath?.let { path ->
                                            val f = File(path)
                                            if (f.exists()) {
                                                AsyncImage(
                                                    model = f,
                                                    contentDescription = "صورة السؤال",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                                                )
                                            }
                                        }
                                        if (q.optionsJson.isNotBlank()) {
                                            Text(
                                                "الخيارات: ${q.optionsJson.split("|").joinToString(" • ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("الإجابة النموذجية: ${q.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${subjectsMap[q.subjectId]?.name ?: ""} • ${classesMap[q.classId]?.name ?: ""}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            Row {
                                                IconButton(onClick = { editingQuestion = q; showQuestionDialog = true }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "تعديل")
                                                }
                                                IconButton(onClick = { viewModel.deleteQuestion(q.id) }) {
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

                1 -> {
                    if (visibleExams.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Quiz,
                            title = "لا توجد امتحانات منشورة",
                            description = if (canManage) "أنشئ امتحاناً يدوياً أو عشوائياً من بنك الأسئلة وحدد مدته." else "لا توجد امتحانات متاحة لصفك حالياً."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleExams, key = { it.id }) { exam ->
                                val alreadySubmitted = myStudent != null && state.examSubmissions.any { it.examId == exam.id && it.studentId == myStudent.id }
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            StatusPill(if (exam.isRandomized) "عشوائي" else "مختار", MaterialTheme.colorScheme.secondary)
                                        }
                                        Text(
                                            "${subjectsMap[exam.subjectId]?.name ?: ""} • ${classesMap[exam.classId]?.name ?: ""} • التاريخ: ${exam.examDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("المدة: ${exam.durationMinutes} دقيقة • الدرجة الكلية: ${exam.totalMarks}", style = MaterialTheme.typography.labelMedium)

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (isStudent) {
                                                Button(
                                                    onClick = { activeExamToTake = exam },
                                                    enabled = !alreadySubmitted,
                                                    modifier = Modifier.weight(1f).testTag("start_exam_${exam.id}")
                                                ) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (alreadySubmitted) "تم التسليم" else "بدء الامتحان")
                                                }
                                            }
                                            if (canManage) {
                                                OutlinedButton(
                                                    onClick = { viewModel.exportExamPaperPdf(exam, includeAnswerKey = true) },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("نموذج + إجابة PDF")
                                                }
                                                IconButton(onClick = { viewModel.deleteExam(exam.id) }) {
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

                else -> {
                    val scopedSubs = if (isStudent && myStudent != null) {
                        state.examSubmissions.filter { it.studentId == myStudent.id }
                    } else if (role == UserRole.PARENT) {
                        val childIds = state.scopedStudents().map { it.id }.toSet()
                        state.examSubmissions.filter { it.studentId in childIds }
                    } else {
                        state.examSubmissions
                    }
                    val examsMap = state.exams.associateBy { it.id }

                    if (scopedSubs.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Grading,
                            title = "لا توجد إجابات مرسلة بعد",
                            description = "ستظهر هنا نتائج الامتحانات الموضوعية وتصحيح الأسئلة المقالية."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(scopedSubs, key = { it.id }) { sub ->
                                val exam = examsMap[sub.examId]
                                val student = studentsMap[sub.studentId]
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${exam?.title ?: "امتحان"} — ${student?.fullName ?: ""}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            StatusPill(
                                                if (sub.isFullyGraded) "مصحح بالكامل" else "بانتظار تصحيح المقالي",
                                                if (sub.isFullyGraded) SuccessGreen else WarningAmber
                                            )
                                        }
                                        Text("الدرجة الموضوعية: ${sub.objectiveScore} | المقالية: ${sub.essayScore} | الإجمالي: ${sub.totalScore} / ${exam?.totalMarks ?: 0.0}")
                                        if (canManage) {
                                            OutlinedButton(onClick = { gradingSubmission = sub }) {
                                                Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("مراجعة وتصحيح الأسئلة المقالية")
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

    if (showQuestionDialog) {
        QuestionFormDialog(
            initial = editingQuestion,
            state = state,
            onDismiss = { showQuestionDialog = false },
            onSave = { q, imgUri ->
                viewModel.saveQuestion(q, imgUri)
                showQuestionDialog = false
            }
        )
    }

    if (showCreateExamDialog) {
        CreateExamDialog(
            state = state,
            onDismiss = { showCreateExamDialog = false },
            onCreate = { title, subId, clsId, secId, dur, qIds, isRand, date ->
                viewModel.createExam(title, subId, clsId, secId, dur, qIds, isRand, date)
                showCreateExamDialog = false
            }
        )
    }

    gradingSubmission?.let { sub ->
        val exam = state.exams.firstOrNull { it.id == sub.examId }
        val qList = exam?.questionIdsCsv?.split(",")?.mapNotNull { it.trim().toLongOrNull() }?.mapNotNull { questionsMap[it] } ?: emptyList()
        EssayGradingDialog(
            submission = sub,
            questions = qList,
            onDismiss = { gradingSubmission = null },
            onSave = { scores ->
                viewModel.gradeEssaySubmission(sub, scores, qList)
                gradingSubmission = null
            }
        )
    }
}

@Composable
private fun QuestionFormDialog(
    initial: QuestionEntity?,
    state: SmartSchoolUiState,
    onDismiss: () -> Unit,
    onSave: (QuestionEntity, Uri?) -> Unit
) {
    var subjectId by remember { mutableStateOf(initial?.subjectId ?: state.subjects.firstOrNull()?.id ?: 0L) }
    var classId by remember { mutableStateOf(initial?.classId ?: state.classes.firstOrNull()?.id ?: 0L) }
    var type by remember { mutableStateOf(initial?.type ?: QuestionType.MCQ) }
    var prompt by remember { mutableStateOf(initial?.prompt.orEmpty()) }
    var optionsPipe by remember { mutableStateOf(initial?.optionsJson ?: "خيار 1|خيار 2|خيار 3|خيار 4") }
    var correctAnswer by remember { mutableStateOf(initial?.correctAnswer.orEmpty()) }
    var marks by remember { mutableStateOf(initial?.marks?.toString() ?: "2.0") }
    var pickedImage by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedImage = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة سؤال إلى البنك" else "تعديل السؤال") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("المادة:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.subjects) { sub ->
                        FilterChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, label = { Text(sub.name) })
                    }
                }
                Text("الصف:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.classes) { cls ->
                        FilterChip(selected = classId == cls.id, onClick = { classId = cls.id }, label = { Text(cls.name) })
                    }
                }
                Text("نوع السؤال:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QuestionType.entries) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                if (t == QuestionType.TRUE_FALSE) {
                                    optionsPipe = "صح|خطأ"
                                    if (correctAnswer !in listOf("صح", "خطأ")) correctAnswer = "صح"
                                }
                            },
                            label = { Text(t.arabicTitle) }
                        )
                    }
                }
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("نص السؤال *") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                if (type == QuestionType.MCQ || type == QuestionType.TRUE_FALSE) {
                    OutlinedTextField(value = optionsPipe, onValueChange = { optionsPipe = it }, label = { Text("الخيارات مفصولة بـ |") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = correctAnswer, onValueChange = { correctAnswer = it }, label = { Text("الإجابة الصحيحة / النموذجية *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("الدرجة") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedImage != null) "تم إرفاق صورة" else "إرفاق صورة للسؤال (اختياري)")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    QuestionEntity(
                        id = initial?.id ?: 0L,
                        subjectId = subjectId,
                        classId = classId,
                        type = type,
                        prompt = prompt,
                        optionsJson = if (type == QuestionType.MCQ || type == QuestionType.TRUE_FALSE) optionsPipe else "",
                        correctAnswer = correctAnswer,
                        marks = marks.toDoubleOrNull() ?: 2.0,
                        imagePath = initial?.imagePath
                    ),
                    pickedImage
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun CreateExamDialog(
    state: SmartSchoolUiState,
    onDismiss: () -> Unit,
    onCreate: (String, Long, Long, Long?, Int, List<Long>, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subjectId by remember { mutableStateOf(state.subjects.firstOrNull()?.id ?: 0L) }
    var classId by remember { mutableStateOf(state.classes.firstOrNull()?.id ?: 0L) }
    var duration by remember { mutableStateOf("30") }
    var examDate by remember { mutableStateOf(SchoolRepository.todayIsoDate()) }
    var isRandomMode by remember { mutableStateOf(false) }
    var randomCount by remember { mutableStateOf("4") }
    val selectedIds = remember { mutableStateListOf<Long>() }

    val availableQuestions = state.questions.filter { it.subjectId == subjectId && it.classId == classId }
        .ifEmpty { state.questions.filter { it.subjectId == subjectId } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء امتحان جديد") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الامتحان *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("تاريخ الامتحان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("المدة (بالدقائق)") }, modifier = Modifier.fillMaxWidth())
                Text("المادة:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.subjects) { sub ->
                        FilterChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, label = { Text(sub.name) })
                    }
                }
                Text("الصف:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.classes) { cls ->
                        FilterChip(selected = classId == cls.id, onClick = { classId = cls.id }, label = { Text(cls.name) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = isRandomMode, onCheckedChange = { isRandomMode = it })
                    Spacer(Modifier.width(8.dp))
                    Text("توليد امتحان عشوائي من البنك")
                }
                if (isRandomMode) {
                    OutlinedTextField(
                        value = randomCount,
                        onValueChange = { randomCount = it },
                        label = { Text("عدد الأسئلة العشوائية (المتاح: ${availableQuestions.size})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("اختر الأسئلة (${selectedIds.size} محدد):", style = MaterialTheme.typography.labelLarge)
                    availableQuestions.forEach { q ->
                        val checked = q.id in selectedIds
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (it) selectedIds.add(q.id) else selectedIds.remove(q.id)
                            })
                            Text("${q.prompt} (${q.marks} د)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalIds = if (isRandomMode) {
                    val count = (randomCount.toIntOrNull() ?: 3).coerceIn(1, availableQuestions.size.coerceAtLeast(1))
                    availableQuestions.shuffled().take(count).map { it.id }
                } else {
                    selectedIds.toList()
                }
                onCreate(title, subjectId, classId, null, duration.toIntOrNull() ?: 30, finalIds, isRandomMode, examDate)
            }) { Text("نشر الامتحان") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun InteractiveExamTaker(
    exam: ExamEntity,
    questions: List<QuestionEntity>,
    onCancel: () -> Unit,
    onSubmit: (Map<Long, String>) -> Unit
) {
    val answers = remember { mutableStateMapOf<Long, String>() }
    var remainingSeconds by remember(exam.id) { mutableStateOf(exam.durationMinutes * 60) }

    LaunchedEffect(exam.id) {
        while (remainingSeconds > 0) {
            delay(1000)
            remainingSeconds--
        }
        onSubmit(answers.toMap())
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("الدرجة الكلية: ${exam.totalMarks}", style = MaterialTheme.typography.bodySmall)
                }
                StatusPill(
                    label = String.format("%02d:%02d", mins, secs),
                    color = if (remainingSeconds < 60) DangerRed else MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(questions.indices.toList()) { idx ->
                val q = questions[idx]
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("سؤال ${idx + 1} (${q.marks} درجة) — ${q.type.arabicTitle}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        q.imagePath?.let { p ->
                            val f = File(p)
                            if (f.exists()) {
                                AsyncImage(model = f, contentDescription = null, modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            }
                        }
                        if (q.type == QuestionType.MCQ || q.type == QuestionType.TRUE_FALSE) {
                            val opts = q.optionsJson.split("|").filter { it.isNotBlank() }
                            opts.forEach { opt ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = answers[q.id] == opt, onClick = { answers[q.id] = opt })
                                    Text(opt)
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = answers[q.id].orEmpty(),
                                onValueChange = { answers[q.id] = it },
                                label = { Text("اكتب إجابتك هنا") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = if (q.type == QuestionType.ESSAY || q.type == QuestionType.DEFINITION) 3 else 1
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("إلغاء") }
            Button(onClick = { onSubmit(answers.toMap()) }, modifier = Modifier.weight(2f)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("تسليم الإجابات")
            }
        }
    }
}

@Composable
private fun EssayGradingDialog(
    submission: ExamSubmissionEntity,
    questions: List<QuestionEntity>,
    onDismiss: () -> Unit,
    onSave: (Map<Long, Double>) -> Unit
) {
    val ansJson = remember(submission) { runCatching { JSONObject(submission.answersJson) }.getOrNull() ?: JSONObject() }
    val existingScoresJson = remember(submission) { runCatching { JSONObject(submission.questionScoresJson) }.getOrNull() ?: JSONObject() }
    val scoreMap = remember(submission) {
        mutableStateMapOf<Long, String>().apply {
            questions.forEach { q ->
                put(q.id, existingScoresJson.optDouble(q.id.toString(), 0.0).toString())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تصحيح إجابات الامتحان") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                questions.forEachIndexed { idx, q ->
                    val stAns = ansJson.optString(q.id.toString(), "لم يُجب")
                    Text("س${idx + 1}: ${q.prompt}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Text("إجابة الطالب: $stAns", style = MaterialTheme.typography.bodySmall, color = InfoBlue)
                    Text("الإجابة النموذجية: ${q.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                    OutlinedTextField(
                        value = scoreMap[q.id].orEmpty(),
                        onValueChange = { scoreMap[q.id] = it },
                        label = { Text("الدرجة (من ${q.marks})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = questions.associate { q -> q.id to (scoreMap[q.id]?.toDoubleOrNull() ?: 0.0) }
                onSave(parsed)
            }) { Text("اعتماد التصحيح") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
