package com.tecmax.app.data.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "", // "super_admin", "school_admin", "teacher", "delegate", "student", "directivo", "preceptor"
    val schoolId: String? = null, // null for super_admin
    val active: Boolean = true,
    val superAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val photoUrl: String? = null,
    val grade: String? = null,
    val group: String? = null,
    val studentId: String? = null, // Matrícula
    val fcmToken: String? = null,
    val cargo: String? = null,
    val descripcion: String? = null
) {
    // Companion object for safe role evaluation
    companion object {
        const val ROLE_SUPER_ADMIN = "super_admin"
        const val ROLE_SCHOOL_ADMIN = "school_admin"
        const val ROLE_DIRECTIVO = "directivo"
        const val ROLE_PRECEPTOR = "preceptor"
        const val ROLE_TEACHER = "teacher"
        const val ROLE_DELEGATE = "delegate"
        const val ROLE_STUDENT = "student"
    }

    val isSuperAdmin: Boolean get() = role == ROLE_SUPER_ADMIN || superAdmin
    val isSchoolAdmin: Boolean get() = role == ROLE_SCHOOL_ADMIN
    val isDirectivo: Boolean get() = role == ROLE_DIRECTIVO
    val isPreceptor: Boolean get() = role == ROLE_PRECEPTOR
    val isTeacher: Boolean get() = role == ROLE_TEACHER
    val isDelegate: Boolean get() = role == ROLE_DELEGATE
    val isStudent: Boolean get() = role == ROLE_STUDENT

    // Roles authorized to register attendance
    val canRegisterAttendance: Boolean get() = role == ROLE_DIRECTIVO || role == ROLE_PRECEPTOR || role == ROLE_SCHOOL_ADMIN

    val isAnyStudentType: Boolean get() = role == ROLE_STUDENT || role == ROLE_DELEGATE
}
