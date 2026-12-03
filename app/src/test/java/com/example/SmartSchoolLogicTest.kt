package com.example

import com.example.data.local.Converters
import com.example.data.local.entity.*
import com.example.security.PasswordHasher
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.SmartSchoolUiState
import org.junit.Assert.*
import org.junit.Test

class SmartSchoolLogicTest {

    @Test
    fun `password hashing and verification works securely`() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Secret123!", salt)
        assertTrue(PasswordHasher.verify("Secret123!", salt, hash))
        assertFalse(PasswordHasher.verify("WrongPass", salt, hash))
    }

    @Test
    fun `rbac scoping enforces strict role isolation`() {
        val admin = UserEntity(1, "Admin", "admin", "h", "s", UserRole.ADMIN)
        val teacher = UserEntity(2, "Teacher", "t1", "h", "s", UserRole.TEACHER, linkedEntityId = 10L)
        val student = UserEntity(3, "Student", "s1", "h", "s", UserRole.STUDENT, linkedEntityId = 100L)
        val parent = UserEntity(4, "Parent", "p1", "h", "s", UserRole.PARENT, phone = "0770", linkedEntityId = 50L)

        val students = listOf(
            StudentEntity(100L, "001", "طالب 1", "2013-01-01", 1L, 1L, parentId = 50L, parentName = "ولي", parentPhone = "0770", address = "بغداد"),
            StudentEntity(101L, "002", "طالب 2", "2013-01-01", 2L, 2L, parentId = 51L, parentName = "ولي 2", parentPhone = "0780", address = "البصرة")
        )
        val assignments = listOf(TeacherAssignmentEntity(1L, 10L, 1L, 1L, 1L))

        val adminState = SmartSchoolUiState(isLoading = false, currentUser = admin, students = students)
        assertEquals(2, adminState.scopedStudents().size)
        assertTrue(AppSection.SETTINGS in adminState.allowedSections())

        val teacherState = SmartSchoolUiState(isLoading = false, currentUser = teacher, students = students, teacherAssignments = assignments)
        assertEquals(listOf(100L), teacherState.scopedStudents().map { it.id })
        assertFalse(AppSection.SETTINGS in teacherState.allowedSections())

        val studentState = SmartSchoolUiState(isLoading = false, currentUser = student, students = students)
        assertEquals(listOf(100L), studentState.scopedStudents().map { it.id })
        assertFalse(AppSection.STUDENTS in studentState.allowedSections())

        val parentState = SmartSchoolUiState(isLoading = false, currentUser = parent, students = students)
        assertEquals(listOf(100L), parentState.scopedStudents().map { it.id })
        assertTrue(AppSection.PARENT_PORTAL in parentState.allowedSections())
    }

    @Test
    fun `room enum converters roundtrip cleanly`() {
        val conv = Converters()
        UserRole.entries.forEach { assertEquals(it, conv.toUserRole(conv.fromUserRole(it))) }
        GradeStatus.entries.forEach { assertEquals(it, conv.toGradeStatus(conv.fromGradeStatus(it))) }
        AttendanceStatus.entries.forEach { assertEquals(it, conv.toAttendanceStatus(conv.fromAttendanceStatus(it))) }
        QuestionType.entries.forEach { assertEquals(it, conv.toQuestionType(conv.fromQuestionType(it))) }
    }
}
