package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class UserRole(val arabicTitle: String) {
    ADMIN("المدير"),
    TEACHER("المعلم"),
    STUDENT("الطالب"),
    PARENT("ولي الأمر")
}

enum class GradeStatus(val arabicTitle: String) {
    PASSED("ناجح"),
    SUPPLEMENTARY("مكمل"),
    FAILED("راسب")
}

enum class AttendanceStatus(val arabicTitle: String) {
    PRESENT("حاضر"),
    ABSENT("غائب"),
    LATE("متأخر"),
    EXCUSED("مجاز")
}

enum class QuestionType(val arabicTitle: String) {
    MCQ("اختيار من متعدد"),
    TRUE_FALSE("صح وخطأ"),
    FILL_BLANK("أكمل الفراغ"),
    DEFINITION("تعاريف"),
    ESSAY("سؤال مقالي / قصير")
}

enum class NotificationCategory(val arabicTitle: String) {
    ANNOUNCEMENT("إعلان مدرسي"),
    ABSENCE("إشعار غياب"),
    GRADE("إشعار درجات"),
    EXAM("إشعار امتحان"),
    HOMEWORK("إشعار واجب"),
    GENERAL("تنبيه عام")
}

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val passwordHash: String,
    val salt: String,
    val role: UserRole,
    val phone: String = "",
    val email: String = "",
    val linkedEntityId: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "school_classes")
data class SchoolClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stage: String,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "sections",
    foreignKeys = [
        ForeignKey(
            entity = SchoolClassEntity::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("classId")]
)
data class SectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val name: String,
    val capacity: Int = 35
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String = "",
    val passMark: Double = 50.0,
    val maxMark: Double = 100.0
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val specialization: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    val hireDate: String = "",
    val photoPath: String? = null
)

@Entity(
    tableName = "teacher_assignments",
    foreignKeys = [
        ForeignKey(entity = TeacherEntity::class, parentColumns = ["id"], childColumns = ["teacherId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SchoolClassEntity::class, parentColumns = ["id"], childColumns = ["classId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SectionEntity::class, parentColumns = ["id"], childColumns = ["sectionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SubjectEntity::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("teacherId"), Index("classId"), Index("sectionId"), Index("subjectId")]
)
data class TeacherAssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: Long,
    val classId: Long,
    val sectionId: Long,
    val subjectId: Long
)

@Entity(
    tableName = "schedule_slots",
    indices = [Index("classId"), Index("sectionId"), Index("teacherId")]
)
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val sectionId: Long,
    val subjectId: Long,
    val teacherId: Long,
    val dayOfWeek: Int,
    val periodNumber: Int,
    val startTime: String,
    val endTime: String
)

@Entity(tableName = "parents")
data class ParentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    val relation: String = "ولي أمر"
)

@Entity(
    tableName = "students",
    indices = [Index(value = ["schoolCode"], unique = true), Index("classId"), Index("sectionId"), Index("parentId")]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolCode: String,
    val fullName: String,
    val birthDate: String,
    val classId: Long,
    val sectionId: Long,
    val parentId: Long? = null,
    val parentName: String,
    val parentPhone: String,
    val address: String,
    val photoPath: String? = null,
    val academicNotes: String = "",
    val enrolledAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "grades",
    foreignKeys = [
        ForeignKey(entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SubjectEntity::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("studentId"), Index("subjectId")]
)
data class GradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val subjectId: Long,
    val classId: Long,
    val semester: String,
    val academicYear: String,
    val monthlyScore: Double,
    val midyearScore: Double,
    val homeworkScore: Double,
    val finalScore: Double,
    val totalScore: Double,
    val percentage: Double,
    val status: GradeStatus,
    val updatedByName: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "grade_audits",
    indices = [Index("gradeId"), Index("studentId")]
)
data class GradeAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gradeId: Long,
    val studentId: Long,
    val subjectId: Long,
    val editorName: String,
    val previousSummary: String,
    val newSummary: String,
    val reason: String,
    val editedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("studentId"), Index("date"), Index(value = ["studentId", "date"], unique = true)]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val classId: Long,
    val sectionId: Long,
    val date: String,
    val status: AttendanceStatus,
    val reason: String = "",
    val recordedByName: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "questions",
    indices = [Index("subjectId"), Index("classId")]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val classId: Long,
    val type: QuestionType,
    val prompt: String,
    val optionsJson: String = "",
    val correctAnswer: String,
    val marks: Double = 2.0,
    val imagePath: String? = null,
    val createdByTeacherId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exams",
    indices = [Index("subjectId"), Index("classId")]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectId: Long,
    val classId: Long,
    val sectionId: Long? = null,
    val durationMinutes: Int = 30,
    val questionIdsCsv: String,
    val totalMarks: Double,
    val isPublished: Boolean = true,
    val isRandomized: Boolean = false,
    val createdByTeacherId: Long? = null,
    val examDate: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exam_submissions",
    foreignKeys = [
        ForeignKey(entity = ExamEntity::class, parentColumns = ["id"], childColumns = ["examId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("examId"), Index("studentId")]
)
data class ExamSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long,
    val answersJson: String,
    val questionScoresJson: String,
    val objectiveScore: Double,
    val essayScore: Double,
    val totalScore: Double,
    val isFullyGraded: Boolean,
    val submittedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "homeworks",
    indices = [Index("subjectId"), Index("classId"), Index("sectionId")]
)
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val subjectId: Long,
    val classId: Long,
    val sectionId: Long,
    val teacherId: Long? = null,
    val dueDate: String,
    val maxScore: Double = 10.0,
    val attachmentPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "homework_submissions",
    foreignKeys = [
        ForeignKey(entity = HomeworkEntity::class, parentColumns = ["id"], childColumns = ["homeworkId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("homeworkId"), Index("studentId")]
)
data class HomeworkSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val homeworkId: Long,
    val studentId: Long,
    val notes: String = "",
    val attachmentPath: String? = null,
    val isCompleted: Boolean = true,
    val score: Double? = null,
    val teacherFeedback: String = "",
    val submittedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: NotificationCategory,
    val targetRole: String = "ALL",
    val targetUserId: Long? = null,
    val targetStudentId: Long? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    indices = [Index("senderUserId"), Index("receiverUserId")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderUserId: Long,
    val senderName: String,
    val senderRole: UserRole,
    val receiverUserId: Long,
    val receiverName: String,
    val receiverRole: UserRole,
    val subject: String,
    val body: String,
    val isRead: Boolean = false,
    val sentAt: Long = System.currentTimeMillis()
)
