package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsersOnce(): List<UserEntity>

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<UserEntity>)

    @Update
    suspend fun update(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM users")
    suspend fun clearAll()
}

@Dao
interface AcademicStructureDao {
    @Query("SELECT * FROM school_classes ORDER BY sortOrder ASC, id ASC")
    fun observeClasses(): Flow<List<SchoolClassEntity>>

    @Query("SELECT * FROM school_classes")
    suspend fun getClassesOnce(): List<SchoolClassEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(item: SchoolClassEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClasses(items: List<SchoolClassEntity>)

    @Update
    suspend fun updateClass(item: SchoolClassEntity)

    @Query("DELETE FROM school_classes WHERE id = :id")
    suspend fun deleteClass(id: Long)

    @Query("SELECT * FROM sections ORDER BY classId ASC, name ASC")
    fun observeSections(): Flow<List<SectionEntity>>

    @Query("SELECT * FROM sections")
    suspend fun getSectionsOnce(): List<SectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(item: SectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSections(items: List<SectionEntity>)

    @Query("DELETE FROM sections WHERE id = :id")
    suspend fun deleteSection(id: Long)

    @Query("SELECT * FROM subjects ORDER BY id ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getSubjectsOnce(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(item: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjects(items: List<SubjectEntity>)

    @Update
    suspend fun updateSubject(item: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubject(id: Long)

    @Query("SELECT * FROM schedule_slots ORDER BY dayOfWeek ASC, periodNumber ASC")
    fun observeScheduleSlots(): Flow<List<ScheduleSlotEntity>>

    @Query("SELECT * FROM schedule_slots")
    suspend fun getScheduleSlotsOnce(): List<ScheduleSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleSlot(slot: ScheduleSlotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduleSlots(slots: List<ScheduleSlotEntity>)

    @Query("DELETE FROM schedule_slots WHERE id = :id")
    suspend fun deleteScheduleSlot(id: Long)

    @Query("DELETE FROM schedule_slots")
    suspend fun clearScheduleSlots()

    @Query("DELETE FROM subjects")
    suspend fun clearSubjects()

    @Query("DELETE FROM sections")
    suspend fun clearSections()

    @Query("DELETE FROM school_classes")
    suspend fun clearClasses()
}

@Dao
interface TeacherDao {
    @Query("SELECT * FROM teachers ORDER BY fullName ASC")
    fun observeTeachers(): Flow<List<TeacherEntity>>

    @Query("SELECT * FROM teachers")
    suspend fun getTeachersOnce(): List<TeacherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacher(teacher: TeacherEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeachers(teachers: List<TeacherEntity>)

    @Update
    suspend fun updateTeacher(teacher: TeacherEntity)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun deleteTeacher(id: Long)

    @Query("SELECT * FROM teacher_assignments")
    fun observeAssignments(): Flow<List<TeacherAssignmentEntity>>

    @Query("SELECT * FROM teacher_assignments")
    suspend fun getAssignmentsOnce(): List<TeacherAssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: TeacherAssignmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignments(assignments: List<TeacherAssignmentEntity>)

    @Query("DELETE FROM teacher_assignments WHERE id = :id")
    suspend fun deleteAssignment(id: Long)

    @Query("DELETE FROM teacher_assignments")
    suspend fun clearAssignments()

    @Query("DELETE FROM teachers")
    suspend fun clearTeachers()
}

@Dao
interface ParentStudentDao {
    @Query("SELECT * FROM parents ORDER BY fullName ASC")
    fun observeParents(): Flow<List<ParentEntity>>

    @Query("SELECT * FROM parents")
    suspend fun getParentsOnce(): List<ParentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParent(parent: ParentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParents(parents: List<ParentEntity>)

    @Update
    suspend fun updateParent(parent: ParentEntity)

    @Query("DELETE FROM parents WHERE id = :id")
    suspend fun deleteParent(id: Long)

    @Query("SELECT * FROM students ORDER BY fullName ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students")
    suspend fun getStudentsOnce(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: Long): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("UPDATE students SET classId = :classId, sectionId = :sectionId WHERE id = :studentId")
    suspend fun transferStudent(studentId: Long, classId: Long, sectionId: Long)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: Long)

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("DELETE FROM parents")
    suspend fun clearParents()
}

@Dao
interface GradeDao {
    @Query("SELECT * FROM grades ORDER BY updatedAt DESC")
    fun observeGrades(): Flow<List<GradeEntity>>

    @Query("SELECT * FROM grades")
    suspend fun getGradesOnce(): List<GradeEntity>

    @Query("SELECT * FROM grades WHERE id = :id LIMIT 1")
    suspend fun getGradeById(id: Long): GradeEntity?

    @Query("SELECT * FROM grades WHERE studentId = :studentId AND subjectId = :subjectId AND semester = :semester AND academicYear = :academicYear LIMIT 1")
    suspend fun findExistingGrade(studentId: Long, subjectId: Long, semester: String, academicYear: String): GradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrade(grade: GradeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGrades(grades: List<GradeEntity>)

    @Update
    suspend fun updateGrade(grade: GradeEntity)

    @Query("DELETE FROM grades WHERE id = :id")
    suspend fun deleteGrade(id: Long)

    @Query("SELECT * FROM grade_audits ORDER BY editedAt DESC")
    fun observeAudits(): Flow<List<GradeAuditEntity>>

    @Query("SELECT * FROM grade_audits")
    suspend fun getAuditsOnce(): List<GradeAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(audit: GradeAuditEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudits(audits: List<GradeAuditEntity>)

    @Query("DELETE FROM grade_audits")
    suspend fun clearAudits()

    @Query("DELETE FROM grades")
    suspend fun clearGrades()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY date DESC, id DESC")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance")
    suspend fun getAttendanceOnce(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(item: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AttendanceEntity>)

    @Query("DELETE FROM attendance WHERE id = :id")
    suspend fun deleteAttendance(id: Long)

    @Query("DELETE FROM attendance")
    suspend fun clearAttendance()
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM questions ORDER BY createdAt DESC")
    fun observeQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions")
    suspend fun getQuestionsOnce(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: QuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Update
    suspend fun updateQuestion(question: QuestionEntity)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: Long)

    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams")
    suspend fun getExamsOnce(): List<ExamEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExams(exams: List<ExamEntity>)

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExam(id: Long)

    @Query("SELECT * FROM exam_submissions ORDER BY submittedAt DESC")
    fun observeSubmissions(): Flow<List<ExamSubmissionEntity>>

    @Query("SELECT * FROM exam_submissions")
    suspend fun getSubmissionsOnce(): List<ExamSubmissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: ExamSubmissionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubmissions(submissions: List<ExamSubmissionEntity>)

    @Update
    suspend fun updateSubmission(submission: ExamSubmissionEntity)

    @Query("DELETE FROM exam_submissions")
    suspend fun clearSubmissions()

    @Query("DELETE FROM exams")
    suspend fun clearExams()

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()
}

@Dao
interface HomeworkDao {
    @Query("SELECT * FROM homeworks ORDER BY createdAt DESC")
    fun observeHomeworks(): Flow<List<HomeworkEntity>>

    @Query("SELECT * FROM homeworks")
    suspend fun getHomeworksOnce(): List<HomeworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(homework: HomeworkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeworks(homeworks: List<HomeworkEntity>)

    @Update
    suspend fun updateHomework(homework: HomeworkEntity)

    @Query("DELETE FROM homeworks WHERE id = :id")
    suspend fun deleteHomework(id: Long)

    @Query("SELECT * FROM homework_submissions ORDER BY submittedAt DESC")
    fun observeHomeworkSubmissions(): Flow<List<HomeworkSubmissionEntity>>

    @Query("SELECT * FROM homework_submissions")
    suspend fun getHomeworkSubmissionsOnce(): List<HomeworkSubmissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeworkSubmission(submission: HomeworkSubmissionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeworkSubmissions(submissions: List<HomeworkSubmissionEntity>)

    @Query("DELETE FROM homework_submissions")
    suspend fun clearHomeworkSubmissions()

    @Query("DELETE FROM homeworks")
    suspend fun clearHomeworks()
}

@Dao
interface CommunicationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications")
    suspend fun getNotificationsOnce(): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: Long)

    @Query("SELECT * FROM messages ORDER BY sentAt DESC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages")
    suspend fun getMessagesOnce(): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<MessageEntity>)

    @Query("UPDATE messages SET isRead = 1 WHERE id = :id")
    suspend fun markMessageRead(id: Long)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()
}
