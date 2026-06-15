package com.tecmax.app.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object PasswordSetup : Screen("password_setup/{code}/{studentName}/{role}/{schoolId}") {
        fun createRoute(code: String, studentName: String, role: String, schoolId: String): String {
            val encodedName = Uri.encode(studentName)
            val encodedRole = Uri.encode(role)
            val encodedSchoolId = Uri.encode(schoolId)
            return "password_setup/$code/$encodedName/$encodedRole/$encodedSchoolId"
        }
    }

    // Main App Sections (Bottom Nav)
    object Home : Screen("home")
    object Attendance : Screen("attendance")
    object Academic : Screen("academic")
    object Subjects : Screen("subjects")
    object Notices : Screen("notices")
    object Profile : Screen("profile")

    // Canal anónimo de denuncias
    object Complaints : Screen("complaints")
    object NewComplaint : Screen("new_complaint")
    object ComplaintDetail : Screen("complaint_detail/{complaintId}") {
        fun createRoute(complaintId: String): String = "complaint_detail/$complaintId"
    }
    object AdminComplaints : Screen("admin_complaints")
    object Staff : Screen("staff")
    object DelegatePanel : Screen("delegate_panel")
}
