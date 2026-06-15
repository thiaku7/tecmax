package com.tecmax.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.Query
import com.tecmax.app.data.model.User
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AttendanceRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    /**
     * Structure: asistencia_records/{docId}
     * Fields: schoolId, studentId, date (YYYY-MM-DD), status, timestamp
     */
    suspend fun saveAttendance(
        schoolId: String,
        date: String,
        records: Map<String, String>
    ): Result<Unit> {
        return try {
            val batch = firestore.batch()
            
            records.forEach { (studentId, status) ->
                val docId = "${schoolId}_${studentId}_${date}"
                val docRef = firestore.collection("asistencia_records").document(docId)
                batch.set(docRef, mapOf(
                    "schoolId" to schoolId,
                    "studentId" to studentId,
                    "date" to date,
                    "status" to status,
                    "timestamp" to System.currentTimeMillis()
                ))
            }
            
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getAttendanceByDate(
        schoolId: String,
        date: String
    ): Flow<Map<String, String>> = callbackFlow {
        val listener = firestore.collection("asistencia_records")
            .whereEqualTo("schoolId", schoolId)
            .whereEqualTo("date", date)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val records = snapshot?.documents?.associate { 
                    it.getString("studentId")!! to it.getString("status")!!
                } ?: emptyMap()
                trySend(records)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getSchoolStudents(schoolId: String): List<User> {
        return try {
            val snapshot = firestore.collection("users")
                .whereEqualTo("schoolId", schoolId)
                .get()
                .await()
            snapshot.toObjects(User::class.java)
                .filter { it.isAnyStudentType }
                .sortedBy { it.name }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Fetches all attendance records for a specific student
     */
    fun getStudentAttendanceHistory(schoolId: String, studentId: String): Flow<Map<String, String>> = callbackFlow {
        val listener = firestore.collection("asistencia_records")
            .whereEqualTo("schoolId", schoolId)
            .whereEqualTo("studentId", studentId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val history = snapshot?.documents?.associate { 
                    it.getString("date")!! to it.getString("status")!!
                } ?: emptyMap()
                trySend(history)
            }
        awaitClose { listener.remove() }
    }
}
