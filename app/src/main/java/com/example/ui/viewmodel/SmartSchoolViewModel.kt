package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SmartSchoolDatabase
import com.example.data.local.entity.*
import com.example.data.preferences.SchoolPreferences
import com.example.data.preferences.SchoolSettingsState
import com.example.data.repository.DemoDataSeeder
import com.example.data.repository.SchoolRepository
import com.example.utils.BackupManager
import com.example.utils.CsvExcelExporter
import com.example.utils.MediaStorageHelper
import com.example.utils.PdfReportGenerator
import com.example.utils.SchoolNotificationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class AppSection(val arabicTitle: String) {
    DASHBOARD("لوحة التحكم"),
    STUDENTS("إدارة الطلاب"),
    GRADES("نظام الدرجات"),
    ATTENDANCE("الحضور والغياب"),
    EXAMS("بنك الأسئلة والامتحانات"),
    TEACHERS("إدارة المعلمين"),
    HOMEWORK("الواجبات والأنشطة"),
    CLASSES_SUBJECTS("الصفوف والمواد والجدول"),
    NOTIFICATIONS_MESSAGES("الإشعارات والرسائل"),
    REPORTS("التقارير والإحصائيات"),
    PARENT_PORTAL("بوابة ولي الأمر"),
    SETTINGS("الإعدادات والصلاحيات")
}

data class SmartSchoolUiState(
    val isLoading: Boolean = true,
    val currentUser: UserEntity? = null,
    val hasAnyUsers: Boolean = false,
    val settings: SchoolSettingsState = SchoolSettingsState(),
    val users: List<UserEntity> = emptyList(),
    val classes: List<SchoolClassEntity> = emptyList(),
    val sections: List<SectionEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val scheduleSlots: List<ScheduleSlotEntity> = emptyList(),
    val teachers: List<TeacherEntity> = emptyList(),
    val teacherAssignments: List<TeacherAssignmentEntity> = emptyList(),
    val parents: List<ParentEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val grades: List<GradeEntity> = emptyList(),
    val gradeAudits: List<GradeAuditEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val questions: List<QuestionEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val examSubmissions: List<ExamSubmissionEntity> = emptyList(),
    val homeworks: List<HomeworkEntity> = emptyList(),
    val homeworkSubmissions: List<HomeworkSubmissionEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val messages: List<MessageEntity> = emptyList()
) {
    /**
     * Role-based allowed sections (RBAC). Prevents unauthorized navigation.
     */
    fun allowedSections(): List<AppSection> {
        return when (currentUser?.role) {
            UserRole.ADMIN -> listOf(
                AppSection.DASHBOARD,
                AppSection.STUDENTS,
                AppSection.GRADES,
                AppSection.ATTENDANCE,
                AppSection.EXAMS,
                AppSection.TEACHERS,
                AppSection.HOMEWORK,
                AppSection.CLASSES_SUBJECTS,
                AppSection.NOTIFICATIONS_MESSAGES,
                AppSection.REPORTS,
                AppSection.SETTINGS
            )
            UserRole.TEACHER -> listOf(
                AppSection.DASHBOARD,
                AppSection.STUDENTS,
                AppSection.GRADES,
                AppSection.ATTENDANCE,
                AppSection.EXAMS,
                AppSection.HOMEWORK,
                AppSection.CLASSES_SUBJECTS,
                AppSection.NOTIFICATIONS_MESSAGES,
                AppSection.REPORTS
            )
            UserRole.STUDENT -> listOf(
                AppSection.DASHBOARD,
                AppSection.GRADES,
                AppSection.ATTENDANCE,
                AppSection.EXAMS,
                AppSection.HOMEWORK,
                AppSection.CLASSES_SUBJECTS,
                AppSection.NOTIFICATIONS_MESSAGES
            )
            UserRole.PARENT -> listOf(
                AppSection.PARENT_PORTAL,
                AppSection.GRADES,
                AppSection.ATTENDANCE,
                AppSection.HOMEWORK,
                AppSection.EXAMS,
                AppSection.NOTIFICATIONS_MESSAGES,
                AppSection.REPORTS
            )
            null -> emptyList()
        }
    }

    /**
     * Role-scoped students list:
     * - ADMIN: all students
     * - TEACHER: students in teacher's assigned classes/sections (or all if unassigned)
     * - STUDENT: only self
     * - PARENT: only linked children
     */
    fun scopedStudents(): List<StudentEntity> {
        val user = currentUser ?: return emptyList()
        return when (user.role) {
            UserRole.ADMIN -> students
            UserRole.TEACHER -> {
                val teacherId = user.linkedEntityId
                val assigned = if (teacherId != null) {
                    teacherAssignments.filter { it.teacherId == teacherId }
                } else emptyList()
                if (assigned.isEmpty()) students else {
                    students.filter { st ->
                        assigned.any { it.classId == st.classId && it.sectionId == st.sectionId }
                    }
                }
            }
            UserRole.STUDENT -> students.filter { it.id == user.linkedEntityId }
            UserRole.PARENT -> students.filter {
                it.parentId == user.linkedEntityId || (user.phone.isNotBlank() && it.parentPhone == user.phone)
            }
        }
    }

    fun scopedGrades(): List<GradeEntity> {
        val allowedStudentIds = scopedStudents().map { it.id }.toSet()
        return grades.filter { it.studentId in allowedStudentIds }
    }

    fun scopedAttendance(): List<AttendanceEntity> {
        val allowedStudentIds = scopedStudents().map { it.id }.toSet()
        return attendance.filter { it.studentId in allowedStudentIds }
    }

    fun scopedNotifications(): List<NotificationEntity> {
        val user = currentUser ?: return emptyList()
        val myStudentIds = scopedStudents().map { it.id }.toSet()
        return notifications.filter { n ->
            n.targetRole == "ALL" ||
                n.targetRole == user.role.name ||
                n.targetUserId == user.id ||
                (n.targetStudentId != null && n.targetStudentId in myStudentIds)
        }
    }
}

class SmartSchoolViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SmartSchoolDatabase.getInstance(application)
    private val repository = SchoolRepository(db)
    private val prefs = SchoolPreferences(application)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _exportedFile = MutableSharedFlow<Pair<File, String>>(extraBufferCapacity = 4)
    val exportedFile: SharedFlow<Pair<File, String>> = _exportedFile.asSharedFlow()

    private val baseDataFlow = combine(
        repository.users,
        repository.classes,
        repository.sections,
        repository.subjects,
        repository.scheduleSlots
    ) { users, classes, sections, subjects, slots ->
        BaseData(users, classes, sections, subjects, slots)
    }

    private val peopleDataFlow = combine(
        repository.teachers,
        repository.teacherAssignments,
        repository.parents,
        repository.students
    ) { teachers, assignments, parents, students ->
        PeopleData(teachers, assignments, parents, students)
    }

    private val academicDataFlow = combine(
        repository.grades,
        repository.gradeAudits,
        repository.attendance,
        repository.questions,
        repository.exams
    ) { grades, audits, attendance, questions, exams ->
        AcademicData(grades, audits, attendance, questions, exams)
    }

    private val activityDataFlow = combine(
        repository.examSubmissions,
        repository.homeworks,
        repository.homeworkSubmissions,
        repository.notifications,
        repository.messages
    ) { examSubs, homeworks, hwSubs, notifications, messages ->
        ActivityData(examSubs, homeworks, hwSubs, notifications, messages)
    }

    val uiState: StateFlow<SmartSchoolUiState> = combine(
        prefs.settingsFlow,
        baseDataFlow,
        peopleDataFlow,
        academicDataFlow,
        activityDataFlow
    ) { settings, base, people, academic, activity ->
        val loggedUser = settings.loggedInUserId?.let { uid -> base.users.firstOrNull { it.id == uid && it.isActive } }
        SmartSchoolUiState(
            isLoading = false,
            currentUser = loggedUser,
            hasAnyUsers = base.users.isNotEmpty(),
            settings = settings,
            users = base.users,
            classes = base.classes,
            sections = base.sections,
            subjects = base.subjects,
            scheduleSlots = base.slots,
            teachers = people.teachers,
            teacherAssignments = people.assignments,
            parents = people.parents,
            students = people.students,
            grades = academic.grades,
            gradeAudits = academic.audits,
            attendance = academic.attendance,
            questions = academic.questions,
            exams = academic.exams,
            examSubmissions = activity.examSubs,
            homeworks = activity.homeworks,
            homeworkSubmissions = activity.hwSubs,
            notifications = activity.notifications,
            messages = activity.messages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SmartSchoolUiState(isLoading = true)
    )

    private fun emitMsg(message: String) {
        _events.tryEmit(message)
    }

    private fun notifyPhone(title: String, body: String) {
        if (uiState.value.settings.notificationsEnabled) {
            SchoolNotificationHelper.showLocalNotification(getApplication(), title, body)
        }
    }

    // --- Authentication & Demo Setup ---
    fun login(username: String, password: String) {
        viewModelScope.launch {
            repository.authenticate(username, password)
                .onSuccess { user ->
                    prefs.setLoggedInUserId(user.id)
                    emitMsg("مرحباً بك، ${user.fullName}")
                }
                .onFailure { err ->
                    emitMsg(err.message ?: "تعذر تسجيل الدخول")
                }
        }
    }

    fun registerInitialAdmin(fullName: String, username: String, password: String, phone: String) {
        viewModelScope.launch {
            repository.createUserAccount(
                fullName = fullName,
                username = username,
                password = password,
                role = UserRole.ADMIN,
                phone = phone
            ).onSuccess { newId ->
                prefs.setLoggedInUserId(newId)
                emitMsg("تم إنشاء حساب المدير وتفعيل النظام بنجاح")
            }.onFailure { err ->
                emitMsg(err.message ?: "فشل إنشاء الحساب")
            }
        }
    }

    fun loadOptionalDemoData(autoLoginUsername: String? = null) {
        viewModelScope.launch {
            runCatching {
                DemoDataSeeder.loadOptionalTestData(db)
                if (autoLoginUsername != null) {
                    val user = db.userDao().getByUsername(autoLoginUsername)
                    prefs.setLoggedInUserId(user?.id)
                } else {
                    prefs.setLoggedInUserId(null)
                }
            }.onSuccess {
                emitMsg("تم تحميل البيانات التجريبية للاختبار بنجاح")
            }.onFailure {
                emitMsg("تعذر تحميل البيانات التجريبية: ${it.message}")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.setLoggedInUserId(null)
            emitMsg("تم تسجيل الخروج بأمان")
        }
    }

    // --- Settings & User Management ---
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkTheme(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    }

    fun updateSchoolBranding(name: String, logoUri: Uri?) {
        viewModelScope.launch {
            val savedLogo = if (logoUri != null) {
                MediaStorageHelper.copyUriToInternalMedia(getApplication(), logoUri, "school_logo")
            } else {
                uiState.value.settings.schoolLogoPath
            }
            prefs.updateSchoolBranding(name, savedLogo)
            emitMsg("تم تحديث اسم وشعار المدرسة")
        }
    }

    fun updateAcademicPeriod(year: String, semester: String) {
        viewModelScope.launch {
            prefs.updateAcademicPeriod(year, semester)
            emitMsg("تم تحديث العام الدراسي والفصل")
        }
    }

    fun createUser(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        phone: String,
        linkedEntityId: Long?
    ) {
        viewModelScope.launch {
            repository.createUserAccount(fullName, username, password, role, phone, linkedEntityId = linkedEntityId)
                .onSuccess { emitMsg("تم إنشاء حساب المستخدم بنجاح") }
                .onFailure { emitMsg(it.message ?: "خطأ في إنشاء الحساب") }
        }
    }

    fun toggleUserActive(user: UserEntity) {
        viewModelScope.launch {
            if (user.id == uiState.value.currentUser?.id) {
                emitMsg("لا يمكنك تعطيل حسابك الحالي")
                return@launch
            }
            repository.updateUserStatus(user, !user.isActive)
                .onSuccess { emitMsg("تم تحديث حالة الحساب") }
        }
    }

    fun resetUserPassword(user: UserEntity, newPassword: String) {
        viewModelScope.launch {
            repository.resetUserPassword(user, newPassword)
                .onSuccess { emitMsg("تم تغيير كلمة المرور بنجاح") }
                .onFailure { emitMsg(it.message ?: "فشل التغيير") }
        }
    }

    fun deleteUser(userId: Long) {
        viewModelScope.launch {
            if (userId == uiState.value.currentUser?.id) {
                emitMsg("لا يمكن حذف الحساب النشط حالياً")
                return@launch
            }
            repository.deleteUser(userId)
                .onSuccess { emitMsg("تم حذف المستخدم") }
        }
    }

    // --- Classes, Sections, Subjects, Schedule ---
    fun saveClass(name: String, stage: String, id: Long = 0) {
        viewModelScope.launch {
            repository.saveClass(name, stage, id)
                .onSuccess { emitMsg("تم حفظ الصف الدراسي") }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun deleteClass(id: Long) {
        viewModelScope.launch { repository.deleteClass(id).onSuccess { emitMsg("تم حذف الصف") } }
    }

    fun saveSection(classId: Long, name: String, capacity: Int, id: Long = 0) {
        viewModelScope.launch {
            repository.saveSection(classId, name, capacity, id)
                .onSuccess { emitMsg("تم حفظ الشعبة") }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun deleteSection(id: Long) {
        viewModelScope.launch { repository.deleteSection(id).onSuccess { emitMsg("تم حذف الشعبة") } }
    }

    fun saveSubject(name: String, code: String, passMark: Double, maxMark: Double, id: Long = 0) {
        viewModelScope.launch {
            repository.saveSubject(name, code, passMark, maxMark, id)
                .onSuccess { emitMsg("تم حفظ المادة الدراسية") }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun deleteSubject(id: Long) {
        viewModelScope.launch { repository.deleteSubject(id).onSuccess { emitMsg("تم حذف المادة") } }
    }

    fun saveScheduleSlot(slot: ScheduleSlotEntity) {
        viewModelScope.launch {
            repository.saveScheduleSlot(slot)
                .onSuccess { emitMsg("تمت إضافة الحصة للجدول الأسبوعي") }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun deleteScheduleSlot(id: Long) {
        viewModelScope.launch { repository.deleteScheduleSlot(id) }
    }

    // --- Teachers ---
    fun saveTeacher(
        teacher: TeacherEntity,
        photoUri: Uri?,
        username: String?,
        password: String?
    ) {
        viewModelScope.launch {
            val savedPath = photoUri?.let { MediaStorageHelper.copyUriToInternalMedia(getApplication(), it, "teacher") }
                ?: teacher.photoPath
            repository.saveTeacher(teacher.copy(photoPath = savedPath), username, password)
                .onSuccess { emitMsg("تم حفظ بيانات المعلم") }
                .onFailure { emitMsg(it.message ?: "خطأ في حفظ المعلم") }
        }
    }

    fun deleteTeacher(id: Long) {
        viewModelScope.launch { repository.deleteTeacher(id).onSuccess { emitMsg("تم حذف المعلم") } }
    }

    fun assignTeacher(teacherId: Long, classId: Long, sectionId: Long, subjectId: Long) {
        viewModelScope.launch {
            repository.assignTeacher(teacherId, classId, sectionId, subjectId)
                .onSuccess { emitMsg("تم ربط المعلم بالمادة والصف") }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun deleteTeacherAssignment(id: Long) {
        viewModelScope.launch { repository.deleteTeacherAssignment(id) }
    }

    // --- Students ---
    fun saveStudent(
        student: StudentEntity,
        photoUri: Uri?,
        studentUsername: String?,
        studentPassword: String?,
        createParentAccount: Boolean,
        parentUsername: String?,
        parentPassword: String?
    ) {
        viewModelScope.launch {
            val savedPath = photoUri?.let { MediaStorageHelper.copyUriToInternalMedia(getApplication(), it, "student") }
                ?: student.photoPath
            repository.saveStudent(
                student.copy(photoPath = savedPath),
                studentUsername,
                studentPassword,
                createParentAccount,
                parentUsername,
                parentPassword
            ).onSuccess {
                emitMsg("تم حفظ بيانات الطالب بنجاح")
            }.onFailure {
                emitMsg(it.message ?: "تعذر حفظ الطالب")
            }
        }
    }

    fun transferStudent(studentId: Long, targetClassId: Long, targetSectionId: Long) {
        viewModelScope.launch {
            repository.transferStudent(studentId, targetClassId, targetSectionId)
                .onSuccess { emitMsg("تم نقل الطالب إلى الصف والشعبة الجديدين") }
                .onFailure { emitMsg(it.message ?: "فشل النقل") }
        }
    }

    fun deleteStudent(id: Long) {
        viewModelScope.launch { repository.deleteStudent(id).onSuccess { emitMsg("تم حذف الطالب") } }
    }

    // --- Grades ---
    fun saveGrade(
        student: StudentEntity,
        subject: SubjectEntity,
        monthly: Double,
        midyear: Double,
        homework: Double,
        finalScore: Double,
        editReason: String,
        notifyParent: Boolean
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val editor = state.currentUser?.fullName ?: "النظام"
            repository.saveGrade(
                student = student,
                subject = subject,
                semester = state.settings.currentSemester,
                academicYear = state.settings.academicYear,
                monthlyScore = monthly,
                midyearScore = midyear,
                homeworkScore = homework,
                finalScore = finalScore,
                editorName = editor,
                editReason = editReason,
                notifyParent = notifyParent
            ).onSuccess {
                emitMsg("تم حفظ الدرجة وحساب المعدل والحالة بنجاح")
                if (notifyParent) {
                    notifyPhone("نشر درجة ${subject.name}", "تم نشر درجة الطالب ${student.fullName}")
                }
            }.onFailure {
                emitMsg(it.message ?: "تعذر حفظ الدرجة")
            }
        }
    }

    fun deleteGrade(id: Long) {
        viewModelScope.launch { repository.deleteGrade(id).onSuccess { emitMsg("تم حذف الدرجة") } }
    }

    // --- Attendance ---
    fun recordAttendance(
        student: StudentEntity,
        date: String,
        status: AttendanceStatus,
        reason: String,
        sendAlert: Boolean
    ) {
        viewModelScope.launch {
            val recorder = uiState.value.currentUser?.fullName ?: "المعلم"
            repository.recordAttendance(student, date, status, reason, recorder, sendAlert)
                .onSuccess {
                    emitMsg("تم تسجيل ${status.arabicTitle} للطالب ${student.fullName}")
                    if (sendAlert && (status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE)) {
                        notifyPhone("تنبيه حضور", "سُجل الطالب ${student.fullName} كـ ${status.arabicTitle} بتاريخ $date")
                    }
                }
                .onFailure { emitMsg(it.message ?: "خطأ في التسجيل") }
        }
    }

    fun markAllPresent(studentsList: List<StudentEntity>, date: String) {
        viewModelScope.launch {
            if (studentsList.isEmpty()) return@launch
            val recorder = uiState.value.currentUser?.fullName ?: "المعلم"
            repository.markBulkPresent(studentsList, date, recorder)
                .onSuccess { emitMsg("تم تسجيل الحضور الجماعي لـ ${studentsList.size} طالب") }
                .onFailure { emitMsg(it.message ?: "خطأ في الحضور الجماعي") }
        }
    }

    // --- Question Bank & Exams ---
    fun saveQuestion(question: QuestionEntity, imageUri: Uri?) {
        viewModelScope.launch {
            val savedImg = imageUri?.let { MediaStorageHelper.copyUriToInternalMedia(getApplication(), it, "question") }
                ?: question.imagePath
            val teacherId = uiState.value.currentUser?.linkedEntityId
            repository.saveQuestion(question.copy(imagePath = savedImg, createdByTeacherId = teacherId))
                .onSuccess { emitMsg("تم حفظ السؤال في البنك") }
                .onFailure { emitMsg(it.message ?: "تعذر حفظ السؤال") }
        }
    }

    fun deleteQuestion(id: Long) {
        viewModelScope.launch { repository.deleteQuestion(id).onSuccess { emitMsg("تم حذف السؤال") } }
    }

    fun createExam(
        title: String,
        subjectId: Long,
        classId: Long,
        sectionId: Long?,
        durationMinutes: Int,
        questionIds: List<Long>,
        isRandomized: Boolean,
        examDate: String
    ) {
        viewModelScope.launch {
            val teacherId = uiState.value.currentUser?.linkedEntityId
            repository.createExam(title, subjectId, classId, sectionId, durationMinutes, questionIds, isRandomized, examDate, teacherId)
                .onSuccess {
                    emitMsg("تم إنشاء ونشر الامتحان بنجاح")
                    notifyPhone("امتحان جديد", title)
                }
                .onFailure { emitMsg(it.message ?: "خطأ في إنشاء الامتحان") }
        }
    }

    fun deleteExam(id: Long) {
        viewModelScope.launch { repository.deleteExam(id).onSuccess { emitMsg("تم حذف الامتحان") } }
    }

    fun submitStudentExam(exam: ExamEntity, questionsInExam: List<QuestionEntity>, answers: Map<Long, String>) {
        viewModelScope.launch {
            val studentId = uiState.value.currentUser?.linkedEntityId
            if (studentId == null) {
                emitMsg("الحساب الحالي غير مرتبط بسجل طالب")
                return@launch
            }
            repository.submitStudentExam(exam, studentId, questionsInExam, answers)
                .onSuccess { sub ->
                    val statusMsg = if (sub.isFullyGraded) {
                        "تم تسليم وتصحيح الامتحان! نتيجتك: ${sub.totalScore} من ${exam.totalMarks}"
                    } else {
                        "تم تسليم الامتحان! الدرجة الموضوعية: ${sub.objectiveScore} وبانتظار تصحيح الأسئلة المقالية."
                    }
                    emitMsg(statusMsg)
                }
                .onFailure { emitMsg(it.message ?: "تعذر تسليم الامتحان") }
        }
    }

    fun gradeEssaySubmission(submission: ExamSubmissionEntity, scores: Map<Long, Double>, questionsInExam: List<QuestionEntity>) {
        viewModelScope.launch {
            repository.gradeEssayQuestions(submission, scores, questionsInExam)
                .onSuccess { emitMsg("تم اعتماد التصحيح الكامل للامتحان") }
                .onFailure { emitMsg(it.message ?: "خطأ في التصحيح") }
        }
    }

    // --- Homework ---
    fun saveHomework(hw: HomeworkEntity, attachmentUri: Uri?) {
        viewModelScope.launch {
            val savedFile = attachmentUri?.let { MediaStorageHelper.copyUriToInternalMedia(getApplication(), it, "homework") }
                ?: hw.attachmentPath
            repository.saveHomework(hw.copy(attachmentPath = savedFile, teacherId = uiState.value.currentUser?.linkedEntityId))
                .onSuccess {
                    emitMsg("تم نشر الواجب بنجاح")
                    notifyPhone("واجب جديد", hw.title)
                }
                .onFailure { emitMsg(it.message ?: "خطأ في نشر الواجب") }
        }
    }

    fun deleteHomework(id: Long) {
        viewModelScope.launch { repository.deleteHomework(id).onSuccess { emitMsg("تم حذف الواجب") } }
    }

    fun submitHomework(homeworkId: Long, notes: String, attachmentUri: Uri?) {
        viewModelScope.launch {
            val studentId = uiState.value.currentUser?.linkedEntityId
            if (studentId == null) {
                emitMsg("الحساب الحالي غير مرتبط بسجل طالب")
                return@launch
            }
            val savedPath = attachmentUri?.let { MediaStorageHelper.copyUriToInternalMedia(getApplication(), it, "hw_sub") }
            repository.submitHomework(homeworkId, studentId, notes, savedPath)
                .onSuccess { emitMsg("تم تسليم الواجب بنجاح") }
                .onFailure { emitMsg(it.message ?: "تعذر تسليم الواجب") }
        }
    }

    fun gradeHomeworkSubmission(submission: HomeworkSubmissionEntity, score: Double, feedback: String) {
        viewModelScope.launch {
            repository.gradeHomeworkSubmission(submission, score, feedback)
                .onSuccess { emitMsg("تم تسجيل درجة الواجب") }
        }
    }

    fun sendHomeworkReminder(hw: HomeworkEntity) {
        viewModelScope.launch {
            repository.publishAnnouncement(
                title = "تذكير بواجب: ${hw.title}",
                body = "يرجى تسليم الواجب قبل موعد الانتهاء: ${hw.dueDate}",
                category = NotificationCategory.HOMEWORK,
                targetRole = "STUDENT"
            ).onSuccess {
                emitMsg("تم إرسال التذكير للطلاب")
                notifyPhone("تذكير واجب", hw.title)
            }
        }
    }

    // --- Notifications & Messages ---
    fun publishAnnouncement(title: String, body: String, targetRole: String) {
        viewModelScope.launch {
            repository.publishAnnouncement(title, body, NotificationCategory.ANNOUNCEMENT, targetRole)
                .onSuccess {
                    emitMsg("تم نشر الإعلان")
                    notifyPhone(title, body)
                }
                .onFailure { emitMsg(it.message ?: "خطأ") }
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun sendMessage(receiver: UserEntity, subject: String, body: String) {
        viewModelScope.launch {
            val sender = uiState.value.currentUser ?: return@launch
            repository.sendMessage(sender, receiver, subject, body)
                .onSuccess {
                    emitMsg("تم إرسال الرسالة إلى ${receiver.fullName}")
                    notifyPhone("رسالة من ${sender.fullName}", subject)
                }
                .onFailure { emitMsg(it.message ?: "تعذر إرسال الرسالة") }
        }
    }

    fun markMessageRead(id: Long) {
        viewModelScope.launch { repository.markMessageRead(id) }
    }

    // --- PDF & Excel/CSV Reports ---
    fun exportStudentGradesPdf(student: StudentEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val subjectsMap = state.subjects.associateBy { it.id }
            val className = state.classes.firstOrNull { it.id == student.classId }?.name ?: "-"
            val sectionName = state.sections.firstOrNull { it.id == student.sectionId }?.name ?: "-"
            val studentGrades = state.grades.filter { it.studentId == student.id }
            val avg = if (studentGrades.isNotEmpty()) studentGrades.map { it.percentage }.average() else 0.0

            val lines = if (studentGrades.isEmpty()) {
                listOf("لا توجد درجات مسجلة لهذا الطالب حتى الآن.")
            } else {
                studentGrades.map { g ->
                    val subName = subjectsMap[g.subjectId]?.name ?: "مادة"
                    "$subName: شهري(${g.monthlyScore}) | نصفي(${g.midyearScore}) | واجب(${g.homeworkScore}) | نهائي(${g.finalScore}) => المجموع: ${g.totalScore} (${g.status.arabicTitle})"
                } + listOf("المعدل العام: ${"%.1f".format(Locale.US, avg)}%")
            }

            PdfReportGenerator.generateArabicReportPdf(
                context = getApplication(),
                fileName = "student_grades_${student.schoolCode}",
                schoolName = state.settings.schoolName,
                reportTitle = "كشف درجات الطالب: ${student.fullName}",
                subtitle = "الرقم المدرسي: ${student.schoolCode} | الصف: $className - $sectionName | ${state.settings.academicYear}",
                sections = listOf(PdfReportGenerator.PdfSection("الدرجات التفصيلية", lines))
            ).onSuccess { file ->
                _exportedFile.tryEmit(file to "application/pdf")
                emitMsg("تم إنشاء كشف الدرجات PDF بنجاح")
            }.onFailure { emitMsg("فشل إنشاء ملف PDF: ${it.message}") }
        }
    }

    fun exportExamPaperPdf(exam: ExamEntity, includeAnswerKey: Boolean) {
        viewModelScope.launch {
            val state = uiState.value
            val subName = state.subjects.firstOrNull { it.id == exam.subjectId }?.name ?: ""
            val clsName = state.classes.firstOrNull { it.id == exam.classId }?.name ?: ""
            val qMap = state.questions.associateBy { it.id }
            val qIds = exam.questionIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
            val qList = qIds.mapNotNull { qMap[it] }

            val questionLines = qList.mapIndexed { idx, q ->
                val opts = if (q.optionsJson.isNotBlank()) {
                    "\n   الخيارات: ${q.optionsJson.split("|").joinToString("  •  ")}"
                } else ""
                "س${idx + 1} (${q.type.arabicTitle} - ${q.marks} درجة): ${q.prompt}$opts"
            }

            val sections = mutableListOf(
                PdfReportGenerator.PdfSection("أسئلة الامتحان", questionLines)
            )
            if (includeAnswerKey) {
                val ansLines = qList.mapIndexed { idx, q ->
                    "ج${idx + 1}: ${q.correctAnswer} (${q.marks} درجة)"
                }
                sections.add(PdfReportGenerator.PdfSection("نموذج الإجابة المعتمد", ansLines))
            }

            PdfReportGenerator.generateArabicReportPdf(
                context = getApplication(),
                fileName = "exam_${exam.id}",
                schoolName = state.settings.schoolName,
                reportTitle = exam.title,
                subtitle = "المادة: $subName | الصف: $clsName | المدة: ${exam.durationMinutes} دقيقة | الدرجة: ${exam.totalMarks}",
                sections = sections
            ).onSuccess { file ->
                _exportedFile.tryEmit(file to "application/pdf")
                emitMsg("تم إنشاء نموذج الامتحان والإجابة PDF")
            }.onFailure { emitMsg("فشل إنشاء PDF: ${it.message}") }
        }
    }

    fun exportFullSchoolReport(reportKind: String, asCsv: Boolean) {
        viewModelScope.launch {
            val state = uiState.value
            val studentsMap = state.scopedStudents().associateBy { it.id }
            val subjectsMap = state.subjects.associateBy { it.id }
            val classesMap = state.classes.associateBy { it.id }

            if (asCsv) {
                val (headers, rows) = when (reportKind) {
                    "attendance" -> {
                        val h = listOf("الطالب", "الرقم المدرسي", "التاريخ", "الحالة", "السبب")
                        val r = state.scopedAttendance().map { a ->
                            val st = studentsMap[a.studentId]
                            listOf(st?.fullName ?: "-", st?.schoolCode ?: "-", a.date, a.status.arabicTitle, a.reason)
                        }
                        h to r
                    }
                    else -> {
                        val h = listOf("الطالب", "الرقم المدرسي", "الصف", "المادة", "الشهر", "النصف", "الواجب", "النهائي", "المجموع", "الحالة")
                        val r = state.scopedGrades().map { g ->
                            val st = studentsMap[g.studentId]
                            listOf(
                                st?.fullName ?: "-",
                                st?.schoolCode ?: "-",
                                classesMap[g.classId]?.name ?: "-",
                                subjectsMap[g.subjectId]?.name ?: "-",
                                g.monthlyScore.toString(),
                                g.midyearScore.toString(),
                                g.homeworkScore.toString(),
                                g.finalScore.toString(),
                                g.totalScore.toString(),
                                g.status.arabicTitle
                            )
                        }
                        h to r
                    }
                }
                CsvExcelExporter.exportCsv(getApplication(), "report_$reportKind", headers, rows)
                    .onSuccess { file ->
                        _exportedFile.tryEmit(file to "text/csv")
                        emitMsg("تم تصدير التقرير بصيغة Excel/CSV")
                    }
                    .onFailure { emitMsg("فشل التصدير: ${it.message}") }
            } else {
                val lines = when (reportKind) {
                    "attendance" -> state.scopedAttendance().map { a ->
                        val st = studentsMap[a.studentId]?.fullName ?: "-"
                        "$st | ${a.date} | ${a.status.arabicTitle} ${if (a.reason.isNotBlank()) "(${a.reason})" else ""}"
                    }
                    "top" -> state.scopedStudents().mapNotNull { st ->
                        val stGrades = state.grades.filter { it.studentId == st.id }
                        if (stGrades.isEmpty()) null else {
                            val avg = stGrades.map { it.percentage }.average()
                            st to avg
                        }
                    }.filter { it.second >= 85.0 }.sortedByDescending { it.second }
                        .map { "${it.first.fullName} (${it.first.schoolCode}) — المعدل: ${"%.1f".format(Locale.US, it.second)}%" }
                    "followup" -> state.scopedStudents().mapNotNull { st ->
                        val stGrades = state.grades.filter { it.studentId == st.id }
                        val avg = if (stGrades.isEmpty()) 0.0 else stGrades.map { it.percentage }.average()
                        val absences = state.attendance.count { it.studentId == st.id && it.status == AttendanceStatus.ABSENT }
                        if ((stGrades.isNotEmpty() && avg < 60.0) || absences >= 2) {
                            "${st.fullName} — المعدل: ${"%.1f".format(Locale.US, avg)}% | الغيابات: $absences"
                        } else null
                    }
                    else -> state.scopedGrades().map { g ->
                        val st = studentsMap[g.studentId]?.fullName ?: "-"
                        val sub = subjectsMap[g.subjectId]?.name ?: "-"
                        "$st | $sub | المجموع: ${g.totalScore} (${g.status.arabicTitle})"
                    }
                }.ifEmpty { listOf("لا توجد سجلات مطابقة لهذا التقرير حالياً.") }

                val titleMap = mapOf(
                    "grades" to "تقرير درجات الصفوف",
                    "attendance" to "تقرير الحضور والغياب",
                    "top" to "تقرير الطلاب المتفوقين",
                    "followup" to "تقرير الطلاب المحتاجين للمتابعة"
                )
                PdfReportGenerator.generateArabicReportPdf(
                    context = getApplication(),
                    fileName = "school_report_$reportKind",
                    schoolName = state.settings.schoolName,
                    reportTitle = titleMap[reportKind] ?: "تقرير المدرسة",
                    subtitle = "${state.settings.academicYear} - ${state.settings.currentSemester}",
                    sections = listOf(PdfReportGenerator.PdfSection("النتائج", lines))
                ).onSuccess { file ->
                    _exportedFile.tryEmit(file to "application/pdf")
                    emitMsg("تم إنشاء التقرير PDF بنجاح")
                }.onFailure { emitMsg("فشل إنشاء PDF: ${it.message}") }
            }
        }
    }

    // --- Backup & Restore ---
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            BackupManager.exportToJson(db)
                .onSuccess { json ->
                    runCatching {
                        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        emitMsg("تم تصدير النسخة الاحتياطية الكاملة بنجاح")
                    }.onFailure {
                        emitMsg("فشل حفظ ملف النسخة الاحتياطية: ${it.message}")
                    }
                }
                .onFailure { emitMsg("فشل تجهيز النسخة الاحتياطية: ${it.message}") }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("تعذر قراءة الملف")
            }.onSuccess { json ->
                BackupManager.restoreFromJson(db, json)
                    .onSuccess {
                        prefs.setLoggedInUserId(null)
                        emitMsg("تمت استعادة قاعدة البيانات بنجاح! يرجى تسجيل الدخول.")
                    }
                    .onFailure { emitMsg("فشل استعادة النسخة: ${it.message}") }
            }.onFailure {
                emitMsg("تعذر فتح الملف: ${it.message}")
            }
        }
    }

    fun clearAllDatabase() {
        viewModelScope.launch {
            repository.clearAllData()
            prefs.setLoggedInUserId(null)
            emitMsg("تم مسح كافة البيانات وإعادة ضبط المصنع")
        }
    }

    private data class BaseData(
        val users: List<UserEntity>,
        val classes: List<SchoolClassEntity>,
        val sections: List<SectionEntity>,
        val subjects: List<SubjectEntity>,
        val slots: List<ScheduleSlotEntity>
    )

    private data class PeopleData(
        val teachers: List<TeacherEntity>,
        val assignments: List<TeacherAssignmentEntity>,
        val parents: List<ParentEntity>,
        val students: List<StudentEntity>
    )

    private data class AcademicData(
        val grades: List<GradeEntity>,
        val audits: List<GradeAuditEntity>,
        val attendance: List<AttendanceEntity>,
        val questions: List<QuestionEntity>,
        val exams: List<ExamEntity>
    )

    private data class ActivityData(
        val examSubs: List<ExamSubmissionEntity>,
        val homeworks: List<HomeworkEntity>,
        val hwSubs: List<HomeworkSubmissionEntity>,
        val notifications: List<NotificationEntity>,
        val messages: List<MessageEntity>
    )
}
