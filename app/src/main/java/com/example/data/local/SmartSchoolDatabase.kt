package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.*
import com.example.data.local.entity.*

@Database(
    entities = [
        UserEntity::class,
        SchoolClassEntity::class,
        SectionEntity::class,
        SubjectEntity::class,
        TeacherEntity::class,
        TeacherAssignmentEntity::class,
        ScheduleSlotEntity::class,
        ParentEntity::class,
        StudentEntity::class,
        GradeEntity::class,
        GradeAuditEntity::class,
        AttendanceEntity::class,
        QuestionEntity::class,
        ExamEntity::class,
        ExamSubmissionEntity::class,
        HomeworkEntity::class,
        HomeworkSubmissionEntity::class,
        NotificationEntity::class,
        MessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SmartSchoolDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun academicStructureDao(): AcademicStructureDao
    abstract fun teacherDao(): TeacherDao
    abstract fun parentStudentDao(): ParentStudentDao
    abstract fun gradeDao(): GradeDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun examDao(): ExamDao
    abstract fun homeworkDao(): HomeworkDao
    abstract fun communicationDao(): CommunicationDao

    companion object {
        @Volatile
        private var INSTANCE: SmartSchoolDatabase? = null

        fun getInstance(context: Context): SmartSchoolDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartSchoolDatabase::class.java,
                    "smart_school.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
