package com.tecmax.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.tecmax.app.data.model.LoginCode
import com.tecmax.app.data.model.School
import com.tecmax.app.data.model.Notice
import com.tecmax.app.data.model.User
import com.tecmax.app.data.model.Subject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    fun getSchools(): Flow<List<School>> = callbackFlow {
        val listener = firestore.collection("schools")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val schools = snapshot?.toObjects(School::class.java) ?: emptyList()
                trySend(schools)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createSchool(school: School): Result<Unit> {
        return try {
            firestore.collection("schools").document().set(school).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSchool(schoolId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection("schools").document(schoolId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSchoolStatus(schoolId: String, active: Boolean): Result<Unit> {
        return try {
            firestore.collection("schools").document(schoolId).update("active", active).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getUsers(schoolId: String? = null, role: String? = null): Flow<List<User>> = callbackFlow {
        var query: Query = firestore.collection("users")
        
        if (schoolId != null) query = query.whereEqualTo("schoolId", schoolId)
        if (role != null) query = query.whereEqualTo("role", role)
        
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val users = snapshot?.toObjects(User::class.java) ?: emptyList()
            trySend(users)
        }
        awaitClose { listener.remove() }
    }

    suspend fun updateUserRole(uid: String, newRole: String): Result<Unit> {
        return try {
            firestore.collection("users").document(uid).update("role", newRole).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(uid: String, active: Boolean): Result<Unit> {
        return try {
            firestore.collection("users").document(uid).update("active", active).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUser(uid: String): Result<Unit> {
        return try {
            firestore.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendGlobalNotice(title: String, content: String, author: String): Result<Unit> {
        return try {
            val notice = Notice(
                titulo = title,
                contenido = content,
                autor = author,
                escuelaId = "GLOBAL",
                tipo = "Comunicado",
                fecha = System.currentTimeMillis()
            )
            firestore.collection("avisos").add(notice).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getGlobalStats(): Flow<Map<String, Any>> = callbackFlow {
        val stats = mutableMapOf<String, Any>()
        try {
            val schools = firestore.collection("schools").get().await()
            val users = firestore.collection("users").get().await()
            val codes = firestore.collection("codigos").get().await()

            stats["activeSchools"] = schools.documents.count { it.getBoolean("active") == true }
            stats["totalUsers"] = users.size()
            stats["usedCodes"] = codes.documents.count { it.getBoolean("usado") == true }
            stats["totalCodes"] = codes.size()
            
            trySend(stats)
        } catch (_: Exception) {}
        awaitClose {}
    }

    suspend fun generateBatchCodes(schoolId: String, role: String, quantity: Int): Result<List<String>> {
        return try {
            val batch = firestore.batch()
            val codes = mutableListOf<String>()
            val charset = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"

            repeat(quantity) {
                val codeStr = (1..3).map { charset.random() }.joinToString("") + "-" +
                              (1..4).map { charset.random() }.joinToString("") + "-" +
                              (1..3).map { charset.random() }.joinToString("")
                
                codes.add(codeStr)
                val docRef = firestore.collection("codigos").document()
                val loginCode = LoginCode(
                    documentId = docRef.id,
                    codigo = codeStr,
                    escuela = schoolId,
                    rol = role,
                    usado = false
                )
                batch.set(docRef, loginCode)
            }
            batch.commit().await()
            Result.success(codes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createSubject(subject: Subject): Result<Unit> {
        return try {
            firestore.collection("subjects").document().set(subject).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        return try {
            firestore.collection("subjects").document(subjectId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSubject(subjectId: String, updates: Map<String, Any>): Result<Unit> {
        return try {
            firestore.collection("subjects").document(subjectId).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getSubjectsBySchool(schoolId: String): Flow<List<Subject>> = callbackFlow {
        val listener = firestore.collection("subjects")
            .whereEqualTo("schoolId", schoolId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val subjects = snapshot?.toObjects(Subject::class.java) ?: emptyList()
                trySend(subjects)
            }
        awaitClose { listener.remove() }
    }
}
