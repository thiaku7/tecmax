package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class AttendanceRecord(
    val studentId: String = "",
    val status: String = "present" // "present", "absent", "justified"
)

data class DailyAttendance(
    @DocumentId val date: String = "", // Format: YYYY-MM-DD
    val records: Map<String, String> = emptyMap() // studentId -> status
)
