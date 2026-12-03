package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.SmartSchoolDatabase
import com.example.data.local.entity.*
import com.example.security.PasswordHasher
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DemoDataSeeder {
    /**
     * Optional sample data loader strictly for testing/evaluation as requested.
     * Creates realistic Arabic school records across all 4 user roles so every module works immediately.
     */
    suspend fun loadOptionalTestData(db: SmartSchoolDatabase) {
        db.withTransaction {
            val userDao = db.userDao()
            val structureDao = db.academicStructureDao()
            val teacherDao = db.teacherDao()
            val parentStudentDao = db.parentStudentDao()
            val gradeDao = db.gradeDao()
            val attendanceDao = db.attendanceDao()
            val examDao = db.examDao()
            val homeworkDao = db.homeworkDao()
            val commDao = db.communicationDao()

            // Clear existing to guarantee clean consistent test IDs
            commDao.clearMessages()
            commDao.clearNotifications()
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

            // 1. Classes & Sections
            val c1 = structureDao.insertClass(SchoolClassEntity(name = "الأول الإعدادي", stage = "إعدادي", sortOrder = 1))
            val c2 = structureDao.insertClass(SchoolClassEntity(name = "الثاني الإعدادي", stage = "إعدادي", sortOrder = 2))
            val c3 = structureDao.insertClass(SchoolClassEntity(name = "الثالث الإعدادي", stage = "إعدادي", sortOrder = 3))

            val s1a = structureDao.insertSection(SectionEntity(classId = c1, name = "أ", capacity = 30))
            val s1b = structureDao.insertSection(SectionEntity(classId = c1, name = "ب", capacity = 30))
            val s2a = structureDao.insertSection(SectionEntity(classId = c2, name = "أ", capacity = 30))
            val s3a = structureDao.insertSection(SectionEntity(classId = c3, name = "أ", capacity = 32))

            // 2. Subjects
            val subMath = structureDao.insertSubject(SubjectEntity(name = "الرياضيات", code = "MATH101", passMark = 50.0, maxMark = 100.0))
            val subArabic = structureDao.insertSubject(SubjectEntity(name = "اللغة العربية", code = "ARB101", passMark = 50.0, maxMark = 100.0))
            val subScience = structureDao.insertSubject(SubjectEntity(name = "العلوم", code = "SCI101", passMark = 50.0, maxMark = 100.0))
            val subEnglish = structureDao.insertSubject(SubjectEntity(name = "اللغة الإنجليزية", code = "ENG101", passMark = 50.0, maxMark = 100.0))

            // 3. Teachers
            val t1 = teacherDao.insertTeacher(
                TeacherEntity(
                    fullName = "أ. طارق المنصور",
                    specialization = "الرياضيات",
                    phone = "07701112233",
                    email = "tariq@smartschool.edu",
                    address = "حي الجامعة",
                    hireDate = "2021-09-01"
                )
            )
            val t2 = teacherDao.insertTeacher(
                TeacherEntity(
                    fullName = "أ. سارة العلي",
                    specialization = "اللغة العربية",
                    phone = "07704445566",
                    email = "sara@smartschool.edu",
                    address = "حي الربيع",
                    hireDate = "2022-09-15"
                )
            )
            val t3 = teacherDao.insertTeacher(
                TeacherEntity(
                    fullName = "أ. خالد الزبيدي",
                    specialization = "العلوم",
                    phone = "07707778899",
                    email = "khaled@smartschool.edu",
                    address = "حي السلام",
                    hireDate = "2020-10-01"
                )
            )

            // Teacher Assignments
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t1, classId = c1, sectionId = s1a, subjectId = subMath))
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t1, classId = c1, sectionId = s1b, subjectId = subMath))
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t1, classId = c2, sectionId = s2a, subjectId = subMath))
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t2, classId = c1, sectionId = s1a, subjectId = subArabic))
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t3, classId = c1, sectionId = s1a, subjectId = subScience))
            teacherDao.insertAssignment(TeacherAssignmentEntity(teacherId = t2, classId = c3, sectionId = s3a, subjectId = subEnglish))

            // Weekly Schedule
            structureDao.upsertScheduleSlots(
                listOf(
                    ScheduleSlotEntity(classId = c1, sectionId = s1a, subjectId = subMath, teacherId = t1, dayOfWeek = 0, periodNumber = 1, startTime = "08:00", endTime = "08:45"),
                    ScheduleSlotEntity(classId = c1, sectionId = s1a, subjectId = subArabic, teacherId = t2, dayOfWeek = 0, periodNumber = 2, startTime = "08:50", endTime = "09:35"),
                    ScheduleSlotEntity(classId = c1, sectionId = s1a, subjectId = subScience, teacherId = t3, dayOfWeek = 1, periodNumber = 1, startTime = "08:00", endTime = "08:45"),
                    ScheduleSlotEntity(classId = c1, sectionId = s1a, subjectId = subMath, teacherId = t1, dayOfWeek = 2, periodNumber = 2, startTime = "08:50", endTime = "09:35"),
                    ScheduleSlotEntity(classId = c1, sectionId = s1a, subjectId = subArabic, teacherId = t2, dayOfWeek = 3, periodNumber = 1, startTime = "08:00", endTime = "08:45"),
                    ScheduleSlotEntity(classId = c2, sectionId = s2a, subjectId = subMath, teacherId = t1, dayOfWeek = 1, periodNumber = 2, startTime = "08:50", endTime = "09:35")
                )
            )

            // 4. Parents & Students
            val p1 = parentStudentDao.insertParent(ParentEntity(fullName = "عبدالله السالم", phone = "07801234567", email = "abdullah@mail.com", address = "شارع النخيل 14", relation = "أب"))
            val p2 = parentStudentDao.insertParent(ParentEntity(fullName = "مريم الحسيني", phone = "07809876543", email = "mariam@mail.com", address = "حي الأندلس 8", relation = "أم"))

            val st1 = parentStudentDao.insertStudent(
                StudentEntity(
                    schoolCode = "2026001",
                    fullName = "يوسف عبدالله السالم",
                    birthDate = "2013-04-12",
                    classId = c1,
                    sectionId = s1a,
                    parentId = p1,
                    parentName = "عبدالله السالم",
                    parentPhone = "07801234567",
                    address = "شارع النخيل 14",
                    academicNotes = "متفوق في الرياضيات والمشاركات الصفية."
                )
            )
            val st2 = parentStudentDao.insertStudent(
                StudentEntity(
                    schoolCode = "2026002",
                    fullName = "ليلى عبدالله السالم",
                    birthDate = "2012-09-20",
                    classId = c2,
                    sectionId = s2a,
                    parentId = p1,
                    parentName = "عبدالله السالم",
                    parentPhone = "07801234567",
                    address = "شارع النخيل 14",
                    academicNotes = "متميزة في اللغة العربية والإنشاء."
                )
            )
            val st3 = parentStudentDao.insertStudent(
                StudentEntity(
                    schoolCode = "2026003",
                    fullName = "عمر حسن الحسيني",
                    birthDate = "2013-07-03",
                    classId = c1,
                    sectionId = s1a,
                    parentId = p2,
                    parentName = "مريم الحسيني",
                    parentPhone = "07809876543",
                    address = "حي الأندلس 8",
                    academicNotes = "يحتاج إلى متابعة إضافية في العلوم."
                )
            )
            val st4 = parentStudentDao.insertStudent(
                StudentEntity(
                    schoolCode = "2026004",
                    fullName = "نور الهدى كريم",
                    birthDate = "2013-02-18",
                    classId = c1,
                    sectionId = s1b,
                    parentId = p2,
                    parentName = "مريم الحسيني",
                    parentPhone = "07809876543",
                    address = "حي الزهور 5",
                    academicNotes = "مواظبة ممتازة."
                )
            )

            // 5. Users (All 4 Roles for testing)
            fun makeUser(name: String, username: String, pass: String, role: UserRole, phone: String, linkedId: Long?): UserEntity {
                val salt = PasswordHasher.generateSalt()
                return UserEntity(
                    fullName = name,
                    username = username,
                    passwordHash = PasswordHasher.hashPassword(pass, salt),
                    salt = salt,
                    role = role,
                    phone = phone,
                    linkedEntityId = linkedId
                )
            }
            val adminId = userDao.insert(makeUser("مدير المدرسة - أحمد العراقي", "admin", "1234", UserRole.ADMIN, "07700000001", null))
            val teacherUserId = userDao.insert(makeUser("أ. طارق المنصور", "teacher", "1234", UserRole.TEACHER, "07701112233", t1))
            val studentUserId = userDao.insert(makeUser("يوسف عبدالله السالم", "student", "1234", UserRole.STUDENT, "07801234567", st1))
            val parentUserId = userDao.insert(makeUser("عبدالله السالم", "parent", "1234", UserRole.PARENT, "07801234567", p1))

            // 6. Grades
            val sampleGrades = listOf(
                GradeEntity(studentId = st1, subjectId = subMath, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 19.0, midyearScore = 18.0, homeworkScore = 10.0, finalScore = 47.0, totalScore = 94.0, percentage = 94.0, status = GradeStatus.PASSED, updatedByName = "أ. طارق المنصور"),
                GradeEntity(studentId = st1, subjectId = subArabic, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 17.0, midyearScore = 16.0, homeworkScore = 9.0, finalScore = 43.0, totalScore = 85.0, percentage = 85.0, status = GradeStatus.PASSED, updatedByName = "أ. سارة العلي"),
                GradeEntity(studentId = st1, subjectId = subScience, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 18.0, midyearScore = 17.0, homeworkScore = 9.0, finalScore = 44.0, totalScore = 88.0, percentage = 88.0, status = GradeStatus.PASSED, updatedByName = "أ. خالد الزبيدي"),
                GradeEntity(studentId = st2, subjectId = subMath, classId = c2, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 16.0, midyearScore = 15.0, homeworkScore = 9.0, finalScore = 40.0, totalScore = 80.0, percentage = 80.0, status = GradeStatus.PASSED, updatedByName = "أ. طارق المنصور"),
                GradeEntity(studentId = st3, subjectId = subMath, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 9.0, midyearScore = 8.0, homeworkScore = 6.0, finalScore = 22.0, totalScore = 45.0, percentage = 45.0, status = GradeStatus.SUPPLEMENTARY, updatedByName = "أ. طارق المنصور"),
                GradeEntity(studentId = st3, subjectId = subScience, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 6.0, midyearScore = 7.0, homeworkScore = 5.0, finalScore = 18.0, totalScore = 36.0, percentage = 36.0, status = GradeStatus.FAILED, updatedByName = "أ. خالد الزبيدي"),
                GradeEntity(studentId = st4, subjectId = subMath, classId = c1, semester = "الفصل الأول", academicYear = "2026-2027", monthlyScore = 18.0, midyearScore = 19.0, homeworkScore = 10.0, finalScore = 45.0, totalScore = 92.0, percentage = 92.0, status = GradeStatus.PASSED, updatedByName = "أ. طارق المنصور")
            )
            gradeDao.upsertGrades(sampleGrades)

            // 7. Attendance (today and past 2 days)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val today = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = sdf.format(cal.time)

            attendanceDao.upsertAll(
                listOf(
                    AttendanceEntity(studentId = st1, classId = c1, sectionId = s1a, date = today, status = AttendanceStatus.PRESENT, recordedByName = "أ. طارق المنصور"),
                    AttendanceEntity(studentId = st2, classId = c2, sectionId = s2a, date = today, status = AttendanceStatus.PRESENT, recordedByName = "أ. طارق المنصور"),
                    AttendanceEntity(studentId = st3, classId = c1, sectionId = s1a, date = today, status = AttendanceStatus.ABSENT, reason = "ظرف صحي", recordedByName = "أ. طارق المنصور"),
                    AttendanceEntity(studentId = st4, classId = c1, sectionId = s1b, date = today, status = AttendanceStatus.LATE, reason = "ازدحام مروري", recordedByName = "أ. طارق المنصور"),
                    AttendanceEntity(studentId = st1, classId = c1, sectionId = s1a, date = yesterday, status = AttendanceStatus.PRESENT, recordedByName = "أ. طارق المنصور"),
                    AttendanceEntity(studentId = st3, classId = c1, sectionId = s1a, date = yesterday, status = AttendanceStatus.PRESENT, recordedByName = "أ. طارق المنصور")
                )
            )

            // 8. Question Bank & Sample Exam
            val q1 = examDao.insertQuestion(
                QuestionEntity(
                    subjectId = subMath,
                    classId = c1,
                    type = QuestionType.MCQ,
                    prompt = "ما ناتج المعادلة: 3س + 5 = 20 ؟",
                    optionsJson = "س = 3|س = 5|س = 7|س = 15",
                    correctAnswer = "س = 5",
                    marks = 5.0,
                    createdByTeacherId = t1
                )
            )
            val q2 = examDao.insertQuestion(
                QuestionEntity(
                    subjectId = subMath,
                    classId = c1,
                    type = QuestionType.TRUE_FALSE,
                    prompt = "مجموع قياسات زوايا المثلث الداخلية يساوي 180 درجة.",
                    optionsJson = "صح|خطأ",
                    correctAnswer = "صح",
                    marks = 3.0,
                    createdByTeacherId = t1
                )
            )
            val q3 = examDao.insertQuestion(
                QuestionEntity(
                    subjectId = subMath,
                    classId = c1,
                    type = QuestionType.FILL_BLANK,
                    prompt = "العدد الأولي الزوجي الوحيد هو ______.",
                    optionsJson = "",
                    correctAnswer = "2",
                    marks = 2.0,
                    createdByTeacherId = t1
                )
            )
            val q4 = examDao.insertQuestion(
                QuestionEntity(
                    subjectId = subMath,
                    classId = c1,
                    type = QuestionType.DEFINITION,
                    prompt = "عرّف العدد النسبي مع ذكر مثال واحد.",
                    optionsJson = "",
                    correctAnswer = "هو كل عدد يمكن كتابته على صورة أ/ب حيث ب لا تساوي صفراً.",
                    marks = 5.0,
                    createdByTeacherId = t1
                )
            )
            examDao.insertExam(
                ExamEntity(
                    title = "اختبار الشهر الأول - الجبر والهندسة",
                    subjectId = subMath,
                    classId = c1,
                    sectionId = s1a,
                    durationMinutes = 25,
                    questionIdsCsv = "$q1,$q2,$q3,$q4",
                    totalMarks = 15.0,
                    isPublished = true,
                    isRandomized = false,
                    createdByTeacherId = t1,
                    examDate = today
                )
            )

            // 9. Homeworks
            cal.time = DateCompat.todayDate()
            cal.add(Calendar.DAY_OF_YEAR, 3)
            val dueDate = sdf.format(cal.time)
            homeworkDao.insertHomework(
                HomeworkEntity(
                    title = "حل تمارين المعادلات الخطية (ص 24)",
                    description = "يرجى حل التمارين من 1 إلى 6 في الدفتر وإرفاق صورة واضحة للحل.",
                    subjectId = subMath,
                    classId = c1,
                    sectionId = s1a,
                    teacherId = t1,
                    dueDate = dueDate,
                    maxScore = 10.0
                )
            )

            // 10. Announcements & Messages
            commDao.insertNotification(
                NotificationEntity(
                    title = "انطلاق امتحانات الشهر الأول",
                    body = "تعلن إدارة المدرسة عن بدء جدول امتحانات الشهر الأول لجميع الصفوف الأسبوع القادم.",
                    category = NotificationCategory.ANNOUNCEMENT,
                    targetRole = "ALL"
                )
            )
            commDao.insertNotification(
                NotificationEntity(
                    title = "تنبيه غياب: الطالب عمر حسن الحسيني",
                    body = "تم تسجيل غياب الطالب عمر حسن الحسيني بتاريخ $today (السبب: ظرف صحي).",
                    category = NotificationCategory.ABSENCE,
                    targetRole = "PARENT",
                    targetStudentId = st3
                )
            )
            commDao.insertMessage(
                MessageEntity(
                    senderUserId = parentUserId,
                    senderName = "عبدالله السالم",
                    senderRole = UserRole.PARENT,
                    receiverUserId = teacherUserId,
                    receiverName = "أ. طارق المنصور",
                    receiverRole = UserRole.TEACHER,
                    subject = "استفسار حول واجب الرياضيات",
                    body = "السلام عليكم أستاذ طارق، هل يتضمن الواجب تمرين التحقق من الحل؟"
                )
            )
            commDao.insertMessage(
                MessageEntity(
                    senderUserId = adminId,
                    senderName = "مدير المدرسة - أحمد العراقي",
                    senderRole = UserRole.ADMIN,
                    receiverUserId = teacherUserId,
                    receiverName = "أ. طارق المنصور",
                    receiverRole = UserRole.TEACHER,
                    subject = "رفع درجات الشهر الأول",
                    body = "يرجى استكمال إدخال درجات الشهر الأول قبل نهاية الأسبوع."
                )
            )
        }
    }

    private object DateCompat {
        fun todayDate() = java.util.Date()
    }
}
