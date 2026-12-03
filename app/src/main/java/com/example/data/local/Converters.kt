package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.GradeStatus
import com.example.data.local.entity.NotificationCategory
import com.example.data.local.entity.QuestionType
import com.example.data.local.entity.UserRole

class Converters {
    @TypeConverter
    fun fromUserRole(value: UserRole): String = value.name

    @TypeConverter
    fun toUserRole(value: String): UserRole =
        UserRole.entries.firstOrNull { it.name == value } ?: UserRole.STUDENT

    @TypeConverter
    fun fromGradeStatus(value: GradeStatus): String = value.name

    @TypeConverter
    fun toGradeStatus(value: String): GradeStatus =
        GradeStatus.entries.firstOrNull { it.name == value } ?: GradeStatus.FAILED

    @TypeConverter
    fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

    @TypeConverter
    fun toAttendanceStatus(value: String): AttendanceStatus =
        AttendanceStatus.entries.firstOrNull { it.name == value } ?: AttendanceStatus.PRESENT

    @TypeConverter
    fun fromQuestionType(value: QuestionType): String = value.name

    @TypeConverter
    fun toQuestionType(value: String): QuestionType =
        QuestionType.entries.firstOrNull { it.name == value } ?: QuestionType.MCQ

    @TypeConverter
    fun fromNotificationCategory(value: NotificationCategory): String = value.name

    @TypeConverter
    fun toNotificationCategory(value: String): NotificationCategory =
        NotificationCategory.entries.firstOrNull { it.name == value } ?: NotificationCategory.GENERAL
}
