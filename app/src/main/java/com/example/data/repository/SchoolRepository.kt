package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.SmartSchoolDatabase
import com.example.data.local.entity.*
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SchoolRepository(private val db: SmartSchoolDatabase) {
    private val userDao = db.userDao()
    private val structureDao = db.academicStructureDao()
    private val teacherDao = db.teacherDao()
    private val parentStudentDao = db.parentStudentDao()
    private val gradeDao = db.gradeDao()
    private val attendanceDao = db.attendanceDao()
    private val examDao = db.examDao()
    private val homeworkDao = db.homeworkDao()
    private val communicationDao = db.communicationDao()

    val users: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val classes: Flow<List<SchoolClassEntity>> = structureDao.observeClasses()
    val sections: Flow<List<SectionEntity>> = structureDao.observeSections()
    val subjects: Flow<List<SubjectEntity>> = structureDao.observeSubjects()
    val scheduleSlots: Flow<List<ScheduleSlotEntity>> = structureDao.observeScheduleSlots()
    val teachers: Flow<List<TeacherEntity>> = teacherDao.observeTeachers()
    val teacherAssignments: Flow<List<TeacherAssignmentEntity>> = teacherDao.observeAssignments()
    val parents: Flow<List<ParentEntity>> = parentStudentDao.observeParents()
    val students: Flow<List<StudentEntity>> = parentStudentDao.observeStudents()
    val grades: Flow<List<GradeEntity>> = gradeDao.observeGrades()
    val gradeAudits: Flow<List<GradeAuditEntity>> = gradeDao.observeAudits()
    val attendance: Flow<List<AttendanceEntity>> = attendanceDao.observeAttendance()
    val questions: Flow<List<QuestionEntity>> = examDao.observeQuestions()
    val exams: Flow<List<ExamEntity>> = examDao.observeExams()
    val examSubmissions: Flow<List<ExamSubmissionEntity>> = examDao.observeSubmissions()
    val homeworks: Flow<List<HomeworkEntity>> = homeworkDao.observeHomeworks()
    val homeworkSubmissions: Flow<List<HomeworkSubmissionEntity>> = homeworkDao.observeHomeworkSubmissions()
    val notifications: Flow<List<NotificationEntity>> = communicationDao.observeNotifications()
    val messages: Flow<List<MessageEntity>> = communicationDao.observeMessages()

    suspend fun authenticate(username: String, password: String): Result<UserEntity> = runCatching {
        val cleanUser = username.trim()
        require(cleanUser.isNotEmpty() && password.isNotEmpty()) { "يرجى إدخال اسم المستخدم وكلمة المرور" }
        val user = userDao.getByUsername(cleanUser)
            ?: error("اسم المستخدم غير موجود")
        require(user.isActive) { "هذا الحساب معطل حالياً، يرجى مراجعة الإدارة" }
        require(PasswordHasher.verify(password, user.salt, user.passwordHash)) { "كلمة المرور غير صحيحة" }
        user
    }

    suspend fun getUserById(userId: Long): UserEntity? = userDao.getById(userId)

    suspend fun hasAnyUsers(): Boolean = userDao.countUsers() > 0

    suspend fun createUserAccount(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        phone: String = "",
        email: String = "",
        linkedEntityId: Long? = null
    ): Result<Long> = runCatching {
        val cleanUsername = username.trim()
        require(fullName.trim().isNotEmpty()) { "الاسم الكامل مطلوب" }
        require(cleanUsername.length >= 3) { "اسم المستخدم يجب أن يكون 3 أحرف على الأقل" }
        require(password.length >= 4) { "كلمة المرور يجب أن تكون 4 أحرف على الأقل" }
        if (userDao.getByUsername(cleanUsername) != null) {
            error("اسم المستخدم مستخدم مسبقاً")
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        userDao.insert(
            UserEntity(
                fullName = fullName.trim(),
                username = cleanUsername,
                passwordHash = hash,
                salt = salt,
                role = role,
                phone = phone.trim(),
                email = email.trim(),
                linkedEntityId = linkedEntityId
            )
        )
    }

    suspend fun updateUserStatus(user: UserEntity, active: Boolean): Result<Unit> = runCatching {
        userDao.update(user.copy(isActive = active))
    }

    suspend fun resetUserPassword(user: UserEntity, newPassword: String): Result<Unit> = runCatching {
        require(newPassword.length >= 4) { "كلمة المرور يجب أن تكون 4 أحرف على الأقل" }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        userDao.update(user.copy(salt = salt, passwordHash = hash))
    }

    suspend fun deleteUser(userId: Long): Result<Unit> = runCatching {
        userDao.deleteById(userId)
    }

    // --- Classes, Sections, Subjects, Schedule ---
    suspend fun saveClass(name: String, stage: String, existingId: Long = 0): Result<Long> = runCatching {
        require(name.trim().isNotEmpty()) { "اسم الصف مطلوب" }
        val item = SchoolClassEntity(id = existingId, name = name.trim(), stage = stage.trim().ifEmpty { "عام" })
        structureDao.insertClass(item)
    }

    suspend fun deleteClass(id: Long): Result<Unit> = runCatching { structureDao.deleteClass(id) }

    suspend fun saveSection(classId: Long, name: String, capacity: Int, existingId: Long = 0): Result<Long> = runCatching {
        require(classId > 0) { "يرجى اختيار الصف" }
        require(name.trim().isNotEmpty()) { "اسم الشعبة مطلوب" }
        structureDao.insertSection(SectionEntity(id = existingId, classId = classId, name = name.trim(), capacity = capacity.coerceAtLeast(1)))
    }

    suspend fun deleteSection(id: Long): Result<Unit> = runCatching { structureDao.deleteSection(id) }

    suspend fun saveSubject(
        name: String,
        code: String,
        passMark: Double,
        maxMark: Double,
        existingId: Long = 0
    ): Result<Long> = runCatching {
        require(name.trim().isNotEmpty()) { "اسم المادة مطلوب" }
        require(maxMark > 0 && passMark in 1.0..maxMark) { "درجة النجاح والدرجة العظمى غير صالحتين" }
        structureDao.insertSubject(
            SubjectEntity(id = existingId, name = name.trim(), code = code.trim(), passMark = passMark, maxMark = maxMark)
        )
    }

    suspend fun deleteSubject(id: Long): Result<Unit> = runCatching { structureDao.deleteSubject(id) }

    suspend fun saveScheduleSlot(slot: ScheduleSlotEntity): Result<Long> = runCatching {
        require(slot.classId > 0 && slot.sectionId > 0 && slot.subjectId > 0 && slot.teacherId > 0) {
            "يرجى تحديد الصف والشعبة والمادة والمعلم"
        }
        structureDao.insertScheduleSlot(slot)
    }

    suspend fun deleteScheduleSlot(id: Long): Result<Unit> = runCatching { structureDao.deleteScheduleSlot(id) }

    // --- Teachers ---
    suspend fun saveTeacher(
        teacher: TeacherEntity,
        createAccountUsername: String? = null,
        createAccountPassword: String? = null
    ): Result<Long> = runCatching {
        require(teacher.fullName.trim().isNotEmpty()) { "اسم المعلم مطلوب" }
        require(teacher.phone.trim().isNotEmpty()) { "رقم هاتف المعلم مطلوب" }
        val teacherId = teacherDao.insertTeacher(teacher.copy(fullName = teacher.fullName.trim()))
        if (!createAccountUsername.isNullOrBlank() && !createAccountPassword.isNullOrBlank()) {
            createUserAccount(
                fullName = teacher.fullName,
                username = createAccountUsername,
                password = createAccountPassword,
                role = UserRole.TEACHER,
                phone = teacher.phone,
                email = teacher.email,
                linkedEntityId = teacherId
            ).getOrThrow()
        }
        teacherId
    }

    suspend fun deleteTeacher(id: Long): Result<Unit> = runCatching { teacherDao.deleteTeacher(id) }

    suspend fun assignTeacher(teacherId: Long, classId: Long, sectionId: Long, subjectId: Long): Result<Long> = runCatching {
        require(teacherId > 0 && classId > 0 && sectionId > 0 && subjectId > 0) { "يرجى إكمال بيانات التعيين" }
        teacherDao.insertAssignment(
            TeacherAssignmentEntity(teacherId = teacherId, classId = classId, sectionId = sectionId, subjectId = subjectId)
        )
    }

    suspend fun deleteTeacherAssignment(id: Long): Result<Unit> = runCatching { teacherDao.deleteAssignment(id) }

    // --- Parents & Students ---
    suspend fun saveParent(
        parent: ParentEntity,
        createAccountUsername: String? = null,
        createAccountPassword: String? = null
    ): Result<Long> = runCatching {
        require(parent.fullName.trim().isNotEmpty()) { "اسم ولي الأمر مطلوب" }
        val parentId = parentStudentDao.insertParent(parent.copy(fullName = parent.fullName.trim()))
        if (!createAccountUsername.isNullOrBlank() && !createAccountPassword.isNullOrBlank()) {
            createUserAccount(
                fullName = parent.fullName,
                username = createAccountUsername,
                password = createAccountPassword,
                role = UserRole.PARENT,
                phone = parent.phone,
                email = parent.email,
                linkedEntityId = parentId
            ).getOrThrow()
        }
        parentId
    }

    suspend fun saveStudent(
        student: StudentEntity,
        createStudentUsername: String? = null,
        createStudentPassword: String? = null,
        createParentAccount: Boolean = false,
        parentUsername: String? = null,
        parentPassword: String? = null
    ): Result<Long> = runCatching {
        require(student.fullName.trim().isNotEmpty()) { "اسم الطالب الكامل مطلوب" }
        require(student.schoolCode.trim().isNotEmpty()) { "الرقم المدرسي مطلوب" }
        require(student.classId > 0 && student.sectionId > 0) { "يرجى اختيار الصف والشعبة" }
        require(student.parentName.trim().isNotEmpty() && student.parentPhone.trim().isNotEmpty()) {
            "اسم وهاتف ولي الأمر مطلوبان"
        }

        var resolvedParentId = student.parentId
        if (resolvedParentId == null) {
            val existingParent = parentStudentDao.getParentsOnce()
                .firstOrNull { it.phone == student.parentPhone.trim() }
            resolvedParentId = existingParent?.id ?: parentStudentDao.insertParent(
                ParentEntity(
                    fullName = student.parentName.trim(),
                    phone = student.parentPhone.trim(),
                    address = student.address.trim()
                )
            )
        }

        if (createParentAccount && !parentUsername.isNullOrBlank() && !parentPassword.isNullOrBlank()) {
            createUserAccount(
                fullName = student.parentName,
                username = parentUsername,
                password = parentPassword,
                role = UserRole.PARENT,
                phone = student.parentPhone,
                linkedEntityId = resolvedParentId
            ).getOrThrow()
        }

        val cleanStudent = student.copy(
            fullName = student.fullName.trim(),
            schoolCode = student.schoolCode.trim(),
            parentId = resolvedParentId,
            parentName = student.parentName.trim(),
            parentPhone = student.parentPhone.trim()
        )
        val studentId = if (cleanStudent.id == 0L) {
            parentStudentDao.insertStudent(cleanStudent)
        } else {
            parentStudentDao.updateStudent(cleanStudent)
            cleanStudent.id
        }

        if (!createStudentUsername.isNullOrBlank() && !createStudentPassword.isNullOrBlank()) {
            createUserAccount(
                fullName = cleanStudent.fullName,
                username = createStudentUsername,
                password = createStudentPassword,
                role = UserRole.STUDENT,
                phone = cleanStudent.parentPhone,
                linkedEntityId = studentId
            ).getOrThrow()
        }
        studentId
    }

    suspend fun transferStudent(studentId: Long, targetClassId: Long, targetSectionId: Long): Result<Unit> = runCatching {
        require(targetClassId > 0 && targetSectionId > 0) { "يرجى تحديد الصف والشعبة الجديدين" }
        parentStudentDao.transferStudent(studentId, targetClassId, targetSectionId)
    }

    suspend fun deleteStudent(id: Long): Result<Unit> = runCatching { parentStudentDao.deleteStudent(id) }

    // --- Grades & Audit Log ---
    suspend fun saveGrade(
        student: StudentEntity,
        subject: SubjectEntity,
        semester: String,
        academicYear: String,
        monthlyScore: Double,
        midyearScore: Double,
        homeworkScore: Double,
        finalScore: Double,
        editorName: String,
        editReason: String,
        notifyParent: Boolean = true
    ): Result<Long> = runCatching {
        require(monthlyScore in 0.0..20.0) { "الدرجة الشهرية يجب أن تكون بين 0 و 20" }
        require(midyearScore in 0.0..20.0) { "درجة نصف السنة يجب أن تكون بين 0 و 20" }
        require(homeworkScore in 0.0..10.0) { "درجة الواجبات والأنشطة يجب أن تكون بين 0 و 10" }
        require(finalScore in 0.0..50.0) { "درجة الامتحان النهائي يجب أن تكون بين 0 و 50" }

        val total = (monthlyScore + midyearScore + homeworkScore + finalScore).coerceAtMost(subject.maxMark)
        val percentage = ((total / subject.maxMark) * 100.0).coerceIn(0.0, 100.0)
        val status = when {
            total >= subject.passMark -> GradeStatus.PASSED
            total >= (subject.passMark - 10.0).coerceAtLeast(0.0) -> GradeStatus.SUPPLEMENTARY
            else -> GradeStatus.FAILED
        }

        val existing = gradeDao.findExistingGrade(student.id, subject.id, semester, academicYear)
        val newEntity = GradeEntity(
            id = existing?.id ?: 0L,
            studentId = student.id,
            subjectId = subject.id,
            classId = student.classId,
            semester = semester,
            academicYear = academicYear,
            monthlyScore = monthlyScore,
            midyearScore = midyearScore,
            homeworkScore = homeworkScore,
            finalScore = finalScore,
            totalScore = total,
            percentage = percentage,
            status = status,
            updatedByName = editorName,
            updatedAt = System.currentTimeMillis()
        )
        val gradeId = gradeDao.insertGrade(newEntity)

        if (existing != null) {
            val prevSummary = "شهري:${existing.monthlyScore}, نصفي:${existing.midyearScore}, واجب:${existing.homeworkScore}, نهائي:${existing.finalScore} => المجموع:${existing.totalScore}"
            val newSummary = "شهري:$monthlyScore, نصفي:$midyearScore, واجب:$homeworkScore, نهائي:$finalScore => المجموع:$total"
            gradeDao.insertAudit(
                GradeAuditEntity(
                    gradeId = gradeId,
                    studentId = student.id,
                    subjectId = subject.id,
                    editorName = editorName,
                    previousSummary = prevSummary,
                    newSummary = newSummary,
                    reason = editReason.ifBlank { "تحديث الدرجة" }
                )
            )
        }

        if (notifyParent) {
            communicationDao.insertNotification(
                NotificationEntity(
                    title = "نشر درجة مادة ${subject.name}",
                    body = "تم تسجيل/تحديث درجة الطالب ${student.fullName} في ${subject.name}: المجموع ${"%.1f".format(Locale.US, total)} (${status.arabicTitle})",
                    category = NotificationCategory.GRADE,
                    targetRole = "PARENT",
                    targetStudentId = student.id
                )
            )
        }
        gradeId
    }

    suspend fun deleteGrade(id: Long): Result<Unit> = runCatching { gradeDao.deleteGrade(id) }

    // --- Attendance ---
    suspend fun recordAttendance(
        student: StudentEntity,
        date: String,
        status: AttendanceStatus,
        reason: String,
        recordedByName: String,
        sendAbsenceNotification: Boolean = true
    ): Result<Long> = runCatching {
        val id = attendanceDao.upsertAttendance(
            AttendanceEntity(
                studentId = student.id,
                classId = student.classId,
                sectionId = student.sectionId,
                date = date,
                status = status,
                reason = reason.trim(),
                recordedByName = recordedByName
            )
        )
        if (sendAbsenceNotification && (status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE)) {
            val statusLabel = if (status == AttendanceStatus.ABSENT) "غائب" else "متأخر"
            val reasonPart = if (reason.isNotBlank()) " (السبب: ${reason.trim()})" else ""
            communicationDao.insertNotification(
                NotificationEntity(
                    title = "تنبيه حضور: الطالب ${student.fullName}",
                    body = "سُجل الطالب ${student.fullName} بتاريخ $date بحالة: $statusLabel$reasonPart.",
                    category = NotificationCategory.ABSENCE,
                    targetRole = "PARENT",
                    targetStudentId = student.id
                )
            )
        }
        id
    }

    suspend fun markBulkPresent(
        studentsList: List<StudentEntity>,
        date: String,
        recordedByName: String
    ): Result<Unit> = runCatching {
        val records = studentsList.map { st ->
            AttendanceEntity(
                studentId = st.id,
                classId = st.classId,
                sectionId = st.sectionId,
                date = date,
                status = AttendanceStatus.PRESENT,
                reason = "",
                recordedByName = recordedByName
            )
        }
        attendanceDao.upsertAll(records)
    }

    // --- Question Bank & Exams ---
    suspend fun saveQuestion(question: QuestionEntity): Result<Long> = runCatching {
        require(question.prompt.trim().isNotEmpty()) { "نص السؤال مطلوب" }
        require(question.marks > 0) { "درجة السؤال يجب أن تكون أكبر من صفر" }
        examDao.insertQuestion(question.copy(prompt = question.prompt.trim(), correctAnswer = question.correctAnswer.trim()))
    }

    suspend fun deleteQuestion(id: Long): Result<Unit> = runCatching { examDao.deleteQuestion(id) }

    suspend fun createExam(
        title: String,
        subjectId: Long,
        classId: Long,
        sectionId: Long?,
        durationMinutes: Int,
        selectedQuestionIds: List<Long>,
        isRandomized: Boolean,
        examDate: String,
        teacherId: Long?
    ): Result<Long> = runCatching {
        require(title.trim().isNotEmpty()) { "عنوان الامتحان مطلوب" }
        require(selectedQuestionIds.isNotEmpty()) { "يرجى اختيار سؤال واحد على الأقل" }
        val allQ = examDao.getQuestionsOnce().associateBy { it.id }
        val totalMarks = selectedQuestionIds.sumOf { allQ[it]?.marks ?: 0.0 }
        val examId = examDao.insertExam(
            ExamEntity(
                title = title.trim(),
                subjectId = subjectId,
                classId = classId,
                sectionId = sectionId,
                durationMinutes = durationMinutes.coerceAtLeast(5),
                questionIdsCsv = selectedQuestionIds.joinToString(","),
                totalMarks = totalMarks,
                isPublished = true,
                isRandomized = isRandomized,
                createdByTeacherId = teacherId,
                examDate = examDate
            )
        )
        communicationDao.insertNotification(
            NotificationEntity(
                title = "امتحان جديد: ${title.trim()}",
                body = "تم نشر امتحان جديد بتاريخ $examDate (المدة: $durationMinutes دقيقة، الدرجة الكلية: $totalMarks).",
                category = NotificationCategory.EXAM,
                targetRole = "STUDENT"
            )
        )
        examId
    }

    suspend fun deleteExam(id: Long): Result<Unit> = runCatching { examDao.deleteExam(id) }

    suspend fun submitStudentExam(
        exam: ExamEntity,
        studentId: Long,
        questionsInExam: List<QuestionEntity>,
        studentAnswers: Map<Long, String>
    ): Result<ExamSubmissionEntity> = runCatching {
        val answersJsonObj = JSONObject()
        val scoresJsonObj = JSONObject()
        var objectiveScore = 0.0
        var hasManualQuestions = false

        questionsInExam.forEach { q ->
            val ans = studentAnswers[q.id]?.trim().orEmpty()
            answersJsonObj.put(q.id.toString(), ans)
            when (q.type) {
                QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.FILL_BLANK -> {
                    val isCorrect = ans.equals(q.correctAnswer.trim(), ignoreCase = true)
                    val score = if (isCorrect) q.marks else 0.0
                    objectiveScore += score
                    scoresJsonObj.put(q.id.toString(), score)
                }
                QuestionType.DEFINITION, QuestionType.ESSAY -> {
                    hasManualQuestions = true
                    scoresJsonObj.put(q.id.toString(), 0.0)
                }
            }
        }

        val submission = ExamSubmissionEntity(
            examId = exam.id,
            studentId = studentId,
            answersJson = answersJsonObj.toString(),
            questionScoresJson = scoresJsonObj.toString(),
            objectiveScore = objectiveScore,
            essayScore = 0.0,
            totalScore = objectiveScore,
            isFullyGraded = !hasManualQuestions
        )
        val id = examDao.insertSubmission(submission)
        submission.copy(id = id)
    }

    suspend fun gradeEssayQuestions(
        submission: ExamSubmissionEntity,
        updatedQuestionScores: Map<Long, Double>,
        questionsInExam: List<QuestionEntity>
    ): Result<Unit> = runCatching {
        val scoresObj = JSONObject()
        var objSum = 0.0
        var essaySum = 0.0
        questionsInExam.forEach { q ->
            val sc = (updatedQuestionScores[q.id] ?: 0.0).coerceIn(0.0, q.marks)
            scoresObj.put(q.id.toString(), sc)
            if (q.type == QuestionType.DEFINITION || q.type == QuestionType.ESSAY) {
                essaySum += sc
            } else {
                objSum += sc
            }
        }
        examDao.updateSubmission(
            submission.copy(
                questionScoresJson = scoresObj.toString(),
                objectiveScore = objSum,
                essayScore = essaySum,
                totalScore = objSum + essaySum,
                isFullyGraded = true
            )
        )
    }

    // --- Homework & Submissions ---
    suspend fun saveHomework(homework: HomeworkEntity): Result<Long> = runCatching {
        require(homework.title.trim().isNotEmpty()) { "عنوان الواجب مطلوب" }
        val id = homeworkDao.insertHomework(homework.copy(title = homework.title.trim()))
        communicationDao.insertNotification(
            NotificationEntity(
                title = "واجب منزلي جديد: ${homework.title.trim()}",
                body = "آخر موعد للتسليم: ${homework.dueDate}",
                category = NotificationCategory.HOMEWORK,
                targetRole = "STUDENT"
            )
        )
        id
    }

    suspend fun deleteHomework(id: Long): Result<Unit> = runCatching { homeworkDao.deleteHomework(id) }

    suspend fun submitHomework(
        homeworkId: Long,
        studentId: Long,
        notes: String,
        attachmentPath: String?
    ): Result<Long> = runCatching {
        val existing = homeworkDao.getHomeworkSubmissionsOnce()
            .firstOrNull { it.homeworkId == homeworkId && it.studentId == studentId }
        homeworkDao.upsertHomeworkSubmission(
            HomeworkSubmissionEntity(
                id = existing?.id ?: 0L,
                homeworkId = homeworkId,
                studentId = studentId,
                notes = notes.trim(),
                attachmentPath = attachmentPath,
                isCompleted = true,
                score = existing?.score,
                teacherFeedback = existing?.teacherFeedback.orEmpty()
            )
        )
    }

    suspend fun gradeHomeworkSubmission(
        submission: HomeworkSubmissionEntity,
        score: Double,
        feedback: String
    ): Result<Unit> = runCatching {
        homeworkDao.upsertHomeworkSubmission(
            submission.copy(score = score, teacherFeedback = feedback.trim())
        )
    }

    // --- Notifications & Messages ---
    suspend fun publishAnnouncement(
        title: String,
        body: String,
        category: NotificationCategory = NotificationCategory.ANNOUNCEMENT,
        targetRole: String = "ALL"
    ): Result<Long> = runCatching {
        require(title.trim().isNotEmpty() && body.trim().isNotEmpty()) { "العنوان والمحتوى مطلوبان" }
        communicationDao.insertNotification(
            NotificationEntity(
                title = title.trim(),
                body = body.trim(),
                category = category,
                targetRole = targetRole
            )
        )
    }

    suspend fun markNotificationRead(id: Long) {
        communicationDao.markNotificationRead(id)
    }

    suspend fun sendMessage(
        sender: UserEntity,
        receiver: UserEntity,
        subject: String,
        body: String
    ): Result<Long> = runCatching {
        require(subject.trim().isNotEmpty() && body.trim().isNotEmpty()) { "الموضوع ونص الرسالة مطلوبان" }
        communicationDao.insertMessage(
            MessageEntity(
                senderUserId = sender.id,
                senderName = sender.fullName,
                senderRole = sender.role,
                receiverUserId = receiver.id,
                receiverName = receiver.fullName,
                receiverRole = receiver.role,
                subject = subject.trim(),
                body = body.trim()
            )
        )
    }

    suspend fun markMessageRead(id: Long) {
        communicationDao.markMessageRead(id)
    }

    suspend fun clearAllData() {
        db.withTransaction {
            communicationDao.clearMessages()
            communicationDao.clearNotifications()
            homeworkDao.clearHomeworkSubmissions()
            homeworkDao.clearHomeworks()
            examDao.clearSubmissions()
            examDao.clearExams()
            examDao.clearQuestions()
            attendanceDao.clearAttendance()
            gradeDao.clearAudits()
            gradeDao.clearGrades()
            parentStudentDao.clearStudents()
            parentStudentDao.clearParents()
            structureDao.clearScheduleSlots()
            teacherDao.clearAssignments()
            teacherDao.clearTeachers()
            structureDao.clearSubjects()
            structureDao.clearSections()
            structureDao.clearClasses()
            userDao.clearAll()
        }
    }

    companion object {
        fun todayIsoDate(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }
}
