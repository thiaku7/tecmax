package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class LoginCode(
    @DocumentId var documentId: String = "",
    var codigo: String = "",
    var escuela: String = "",
    var rol: String = "student",
    var usado: Boolean = false,
    var usedAt: Long? = null,
    var usedBy: String? = null,
    var nombreAlumno: String = ""
) {
    // Helper properties to maintain compatibility with existing UI and Auth logic
    val code get() = codigo
    val schoolId get() = escuela
    val role get() = rol
    val used get() = usado
    val studentName get() = nombreAlumno
}
