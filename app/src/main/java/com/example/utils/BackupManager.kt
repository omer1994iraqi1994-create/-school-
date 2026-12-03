package com.example.utils

import androidx.room.withTransaction
import com.example.data.local.SmartSchoolDatabase
import com.example.data.local.entity.*
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    suspend fun exportToJson(db: SmartSchoolDatabase): Result<String> = runCatching {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("users", JSONArray().apply {
            db.userDao().getAllUsersOnce().forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("fullName", u.fullName)
                    put("username", u.username)
                    put("passwordHash", u.passwordHash)
                    put("salt", u.salt)
                    put("role", u.role.name)
                    put("phone", u.phone)
                    put("email", u.email)
                    put("linkedEntityId", u.linkedEntityId ?: JSONObject.NULL)
                    put("isActive", u.isActive)
                    put("createdAt", u.createdAt)
                })
            }
        })

        root.put("classes", JSONArray().apply {
            db.academicStructureDao().getClassesOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("stage", c.stage); put("sortOrder", c.sortOrder)
                })
            }
        })

        root.put("sections", JSONArray().apply {
            db.academicStructureDao().getSectionsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("classId", s.classId); put("name", s.name); put("capacity", s.capacity)
                })
            }
        })

        root.put("subjects", JSONArray().apply {
            db.academicStructureDao().getSubjectsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("code", s.code); put("passMark", s.passMark); put("maxMark", s.maxMark)
                })
            }
        })

        root.put("teachers", JSONArray().apply {
            db.teacherDao().getTeachersOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("fullName", t.fullName); put("specialization", t.specialization)
                    put("phone", t.phone); put("email", t.email); put("address", t.address)
                    put("hireDate", t.hireDate); put("photoPath", t.photoPath ?: JSONObject.NULL)
                })
            }
        })

        root.put("teacherAssignments", JSONArray().apply {
            db.teacherDao().getAssignmentsOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("teacherId", a.teacherId); put("classId", a.classId)
                    put("sectionId", a.sectionId); put("subjectId", a.subjectId)
                })
            }
        })

        root.put("scheduleSlots", JSONArray().apply {
            db.academicStructureDao().getScheduleSlotsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("classId", s.classId); put("sectionId", s.sectionId)
                    put("subjectId", s.subjectId); put("teacherId", s.teacherId)
                    put("dayOfWeek", s.dayOfWeek); put("periodNumber", s.periodNumber)
                    put("startTime", s.startTime); put("endTime", s.endTime)
                })
            }
        })

        root.put("parents", JSONArray().apply {
            db.parentStudentDao().getParentsOnce().forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("fullName", p.fullName); put("phone", p.phone)
                    put("email", p.email); put("address", p.address); put("relation", p.relation)
                })
            }
        })

        root.put("students", JSONArray().apply {
            db.parentStudentDao().getStudentsOnce().forEach { st ->
                put(JSONObject().apply {
                    put("id", st.id); put("schoolCode", st.schoolCode); put("fullName", st.fullName)
                    put("birthDate", st.birthDate); put("classId", st.classId); put("sectionId", st.sectionId)
                    put("parentId", st.parentId ?: JSONObject.NULL); put("parentName", st.parentName)
                    put("parentPhone", st.parentPhone); put("address", st.address)
                    put("photoPath", st.photoPath ?: JSONObject.NULL); put("academicNotes", st.academicNotes)
                    put("enrolledAt", st.enrolledAt)
                })
            }
        })

        root.put("grades", JSONArray().apply {
            db.gradeDao().getGradesOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id); put("studentId", g.studentId); put("subjectId", g.subjectId)
                    put("classId", g.classId); put("semester", g.semester); put("academicYear", g.academicYear)
                    put("monthlyScore", g.monthlyScore); put("midyearScore", g.midyearScore)
                    put("homeworkScore", g.homeworkScore); put("finalScore", g.finalScore)
                    put("totalScore", g.totalScore); put("percentage", g.percentage)
                    put("status", g.status.name); put("updatedByName", g.updatedByName); put("updatedAt", g.updatedAt)
                })
            }
        })

        root.put("gradeAudits", JSONArray().apply {
            db.gradeDao().getAuditsOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("gradeId", a.gradeId); put("studentId", a.studentId)
                    put("subjectId", a.subjectId); put("editorName", a.editorName)
                    put("previousSummary", a.previousSummary); put("newSummary", a.newSummary)
                    put("reason", a.reason); put("editedAt", a.editedAt)
                })
            }
        })

        root.put("attendance", JSONArray().apply {
            db.attendanceDao().getAttendanceOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("studentId", a.studentId); put("classId", a.classId)
                    put("sectionId", a.sectionId); put("date", a.date); put("status", a.status.name)
                    put("reason", a.reason); put("recordedByName", a.recordedByName); put("recordedAt", a.recordedAt)
                })
            }
        })

        root.put("questions", JSONArray().apply {
            db.examDao().getQuestionsOnce().forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id); put("subjectId", q.subjectId); put("classId", q.classId)
                    put("type", q.type.name); put("prompt", q.prompt); put("optionsJson", q.optionsJson)
                    put("correctAnswer", q.correctAnswer); put("marks", q.marks)
                    put("imagePath", q.imagePath ?: JSONObject.NULL)
                    put("createdByTeacherId", q.createdByTeacherId ?: JSONObject.NULL)
                    put("createdAt", q.createdAt)
                })
            }
        })

        root.put("exams", JSONArray().apply {
            db.examDao().getExamsOnce().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("title", e.title); put("subjectId", e.subjectId)
                    put("classId", e.classId); put("sectionId", e.sectionId ?: JSONObject.NULL)
                    put("durationMinutes", e.durationMinutes); put("questionIdsCsv", e.questionIdsCsv)
                    put("totalMarks", e.totalMarks); put("isPublished", e.isPublished)
                    put("isRandomized", e.isRandomized); put("createdByTeacherId", e.createdByTeacherId ?: JSONObject.NULL)
                    put("examDate", e.examDate); put("createdAt", e.createdAt)
                })
            }
        })

        root.put("examSubmissions", JSONArray().apply {
            db.examDao().getSubmissionsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("examId", s.examId); put("studentId", s.studentId)
                    put("answersJson", s.answersJson); put("questionScoresJson", s.questionScoresJson)
                    put("objectiveScore", s.objectiveScore); put("essayScore", s.essayScore)
                    put("totalScore", s.totalScore); put("isFullyGraded", s.isFullyGraded)
                    put("submittedAt", s.submittedAt)
                })
            }
        })

        root.put("homeworks", JSONArray().apply {
            db.homeworkDao().getHomeworksOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id); put("title", h.title); put("description", h.description)
                    put("subjectId", h.subjectId); put("classId", h.classId); put("sectionId", h.sectionId)
                    put("teacherId", h.teacherId ?: JSONObject.NULL); put("dueDate", h.dueDate)
                    put("maxScore", h.maxScore); put("attachmentPath", h.attachmentPath ?: JSONObject.NULL)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("homeworkSubmissions", JSONArray().apply {
            db.homeworkDao().getHomeworkSubmissionsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("homeworkId", s.homeworkId); put("studentId", s.studentId)
                    put("notes", s.notes); put("attachmentPath", s.attachmentPath ?: JSONObject.NULL)
                    put("isCompleted", s.isCompleted); put("score", s.score ?: JSONObject.NULL)
                    put("teacherFeedback", s.teacherFeedback); put("submittedAt", s.submittedAt)
                })
            }
        })

        root.put("notifications", JSONArray().apply {
            db.communicationDao().getNotificationsOnce().forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id); put("title", n.title); put("body", n.body)
                    put("category", n.category.name); put("targetRole", n.targetRole)
                    put("targetUserId", n.targetUserId ?: JSONObject.NULL)
                    put("targetStudentId", n.targetStudentId ?: JSONObject.NULL)
                    put("isRead", n.isRead); put("createdAt", n.createdAt)
                })
            }
        })

        root.put("messages", JSONArray().apply {
            db.communicationDao().getMessagesOnce().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("senderUserId", m.senderUserId); put("senderName", m.senderName)
                    put("senderRole", m.senderRole.name); put("receiverUserId", m.receiverUserId)
                    put("receiverName", m.receiverName); put("receiverRole", m.receiverRole.name)
                    put("subject", m.subject); put("body", m.body); put("isRead", m.isRead); put("sentAt", m.sentAt)
                })
            }
        })

        root.toString(2)
    }

    suspend fun restoreFromJson(db: SmartSchoolDatabase, jsonText: String): Result<Unit> = runCatching {
        val root = JSONObject(jsonText)
        require(root.has("users") && root.has("classes")) { "ملف النسخة الاحتياطية غير صالح" }

        db.withTransaction {
            db.communicationDao().clearMessages()
            db.communicationDao().clearNotifications()
            db.homeworkDao().clearHomeworkSubmissions()
            db.homeworkDao().clearHomeworks()
            db.examDao().clearSubmissions()
            db.examDao().clearExams()
            db.examDao().clearQuestions()
            db.attendanceDao().clearAttendance()
            db.gradeDao().clearAudits()
            db.gradeDao().clearGrades()
            db.parentStudentDao().clearStudents()
            db.parentStudentDao().clearParents()
            db.academicStructureDao().clearScheduleSlots()
            db.teacherDao().clearAssignments()
            db.teacherDao().clearTeachers()
            db.academicStructureDao().clearSubjects()
            db.academicStructureDao().clearSections()
            db.academicStructureDao().clearClasses()
            db.userDao().clearAll()

            fun JSONArray?.objects(): List<JSONObject> =
                if (this == null) emptyList() else List(length()) { getJSONObject(it) }

            db.academicStructureDao().upsertClasses(root.optJSONArray("classes").objects().map {
                SchoolClassEntity(it.getLong("id"), it.getString("name"), it.getString("stage"), it.optInt("sortOrder", 0))
            })
            db.academicStructureDao().upsertSections(root.optJSONArray("sections").objects().map {
                SectionEntity(it.getLong("id"), it.getLong("classId"), it.getString("name"), it.optInt("capacity", 35))
            })
            db.academicStructureDao().upsertSubjects(root.optJSONArray("subjects").objects().map {
                SubjectEntity(it.getLong("id"), it.getString("name"), it.optString("code"), it.optDouble("passMark", 50.0), it.optDouble("maxMark", 100.0))
            })
            db.teacherDao().upsertTeachers(root.optJSONArray("teachers").objects().map {
                TeacherEntity(
                    it.getLong("id"), it.getString("fullName"), it.getString("specialization"),
                    it.getString("phone"), it.optString("email"), it.optString("address"),
                    it.optString("hireDate"), it.optString("photoPath").takeIf { p -> p.isNotEmpty() && p != "null" }
                )
            })
            db.teacherDao().upsertAssignments(root.optJSONArray("teacherAssignments").objects().map {
                TeacherAssignmentEntity(it.getLong("id"), it.getLong("teacherId"), it.getLong("classId"), it.getLong("sectionId"), it.getLong("subjectId"))
            })
            db.academicStructureDao().upsertScheduleSlots(root.optJSONArray("scheduleSlots").objects().map {
                ScheduleSlotEntity(it.getLong("id"), it.getLong("classId"), it.getLong("sectionId"), it.getLong("subjectId"), it.getLong("teacherId"), it.getInt("dayOfWeek"), it.getInt("periodNumber"), it.getString("startTime"), it.getString("endTime"))
            })
            db.parentStudentDao().upsertParents(root.optJSONArray("parents").objects().map {
                ParentEntity(it.getLong("id"), it.getString("fullName"), it.getString("phone"), it.optString("email"), it.optString("address"), it.optString("relation", "ولي أمر"))
            })
            db.parentStudentDao().upsertStudents(root.optJSONArray("students").objects().map {
                StudentEntity(
                    it.getLong("id"), it.getString("schoolCode"), it.getString("fullName"), it.getString("birthDate"),
                    it.getLong("classId"), it.getLong("sectionId"),
                    if (it.isNull("parentId")) null else it.getLong("parentId"),
                    it.getString("parentName"), it.getString("parentPhone"), it.getString("address"),
                    it.optString("photoPath").takeIf { p -> p.isNotEmpty() && p != "null" },
                    it.optString("academicNotes"), it.optLong("enrolledAt", System.currentTimeMillis())
                )
            })
            db.userDao().upsertAll(root.optJSONArray("users").objects().map {
                UserEntity(
                    it.getLong("id"), it.getString("fullName"), it.getString("username"),
                    it.getString("passwordHash"), it.getString("salt"),
                    UserRole.valueOf(it.getString("role")),
                    it.optString("phone"), it.optString("email"),
                    if (it.isNull("linkedEntityId")) null else it.getLong("linkedEntityId"),
                    it.optBoolean("isActive", true), it.optLong("createdAt", System.currentTimeMillis())
                )
            })
            db.gradeDao().upsertGrades(root.optJSONArray("grades").objects().map {
                GradeEntity(
                    it.getLong("id"), it.getLong("studentId"), it.getLong("subjectId"), it.getLong("classId"),
                    it.getString("semester"), it.getString("academicYear"),
                    it.getDouble("monthlyScore"), it.getDouble("midyearScore"), it.getDouble("homeworkScore"),
                    it.getDouble("finalScore"), it.getDouble("totalScore"), it.getDouble("percentage"),
                    GradeStatus.valueOf(it.getString("status")), it.getString("updatedByName"), it.optLong("updatedAt", System.currentTimeMillis())
                )
            })
            db.gradeDao().upsertAudits(root.optJSONArray("gradeAudits").objects().map {
                GradeAuditEntity(
                    it.getLong("id"), it.getLong("gradeId"), it.getLong("studentId"), it.getLong("subjectId"),
                    it.getString("editorName"), it.getString("previousSummary"), it.getString("newSummary"),
                    it.getString("reason"), it.optLong("editedAt", System.currentTimeMillis())
                )
            })
            db.attendanceDao().upsertAll(root.optJSONArray("attendance").objects().map {
                AttendanceEntity(
                    it.getLong("id"), it.getLong("studentId"), it.getLong("classId"), it.getLong("sectionId"),
                    it.getString("date"), AttendanceStatus.valueOf(it.getString("status")),
                    it.optString("reason"), it.getString("recordedByName"), it.optLong("recordedAt", System.currentTimeMillis())
                )
            })
            db.examDao().upsertQuestions(root.optJSONArray("questions").objects().map {
                QuestionEntity(
                    it.getLong("id"), it.getLong("subjectId"), it.getLong("classId"),
                    QuestionType.valueOf(it.getString("type")), it.getString("prompt"),
                    it.optString("optionsJson"), it.getString("correctAnswer"), it.getDouble("marks"),
                    it.optString("imagePath").takeIf { p -> p.isNotEmpty() && p != "null" },
                    if (it.isNull("createdByTeacherId")) null else it.getLong("createdByTeacherId"),
                    it.optLong("createdAt", System.currentTimeMillis())
                )
            })
            db.examDao().upsertExams(root.optJSONArray("exams").objects().map {
                ExamEntity(
                    it.getLong("id"), it.getString("title"), it.getLong("subjectId"), it.getLong("classId"),
                    if (it.isNull("sectionId")) null else it.getLong("sectionId"),
                    it.getInt("durationMinutes"), it.getString("questionIdsCsv"), it.getDouble("totalMarks"),
                    it.optBoolean("isPublished", true), it.optBoolean("isRandomized", false),
                    if (it.isNull("createdByTeacherId")) null else it.getLong("createdByTeacherId"),
                    it.getString("examDate"), it.optLong("createdAt", System.currentTimeMillis())
                )
            })
            db.examDao().upsertSubmissions(root.optJSONArray("examSubmissions").objects().map {
                ExamSubmissionEntity(
                    it.getLong("id"), it.getLong("examId"), it.getLong("studentId"),
                    it.getString("answersJson"), it.getString("questionScoresJson"),
                    it.getDouble("objectiveScore"), it.getDouble("essayScore"), it.getDouble("totalScore"),
                    it.getBoolean("isFullyGraded"), it.optLong("submittedAt", System.currentTimeMillis())
                )
            })
            db.homeworkDao().upsertHomeworks(root.optJSONArray("homeworks").objects().map {
                HomeworkEntity(
                    it.getLong("id"), it.getString("title"), it.getString("description"),
                    it.getLong("subjectId"), it.getLong("classId"), it.getLong("sectionId"),
                    if (it.isNull("teacherId")) null else it.getLong("teacherId"),
                    it.getString("dueDate"), it.getDouble("maxScore"),
                    it.optString("attachmentPath").takeIf { p -> p.isNotEmpty() && p != "null" },
                    it.optLong("createdAt", System.currentTimeMillis())
                )
            })
            db.homeworkDao().upsertHomeworkSubmissions(root.optJSONArray("homeworkSubmissions").objects().map {
                HomeworkSubmissionEntity(
                    it.getLong("id"), it.getLong("homeworkId"), it.getLong("studentId"),
                    it.optString("notes"), it.optString("attachmentPath").takeIf { p -> p.isNotEmpty() && p != "null" },
                    it.optBoolean("isCompleted", true),
                    if (it.isNull("score")) null else it.getDouble("score"),
                    it.optString("teacherFeedback"), it.optLong("submittedAt", System.currentTimeMillis())
                )
            })
            db.communicationDao().upsertNotifications(root.optJSONArray("notifications").objects().map {
                NotificationEntity(
                    it.getLong("id"), it.getString("title"), it.getString("body"),
                    NotificationCategory.valueOf(it.getString("category")),
                    it.optString("targetRole", "ALL"),
                    if (it.isNull("targetUserId")) null else it.getLong("targetUserId"),
                    if (it.isNull("targetStudentId")) null else it.getLong("targetStudentId"),
                    it.optBoolean("isRead", false), it.optLong("createdAt", System.currentTimeMillis())
                )
            })
            db.communicationDao().upsertMessages(root.optJSONArray("messages").objects().map {
                MessageEntity(
                    it.getLong("id"), it.getLong("senderUserId"), it.getString("senderName"),
                    UserRole.valueOf(it.getString("senderRole")), it.getLong("receiverUserId"),
                    it.getString("receiverName"), UserRole.valueOf(it.getString("receiverRole")),
                    it.getString("subject"), it.getString("body"), it.optBoolean("isRead", false),
                    it.optLong("sentAt", System.currentTimeMillis())
                )
            })
        }
    }
}
