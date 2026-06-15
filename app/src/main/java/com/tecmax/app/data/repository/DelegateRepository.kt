package com.tecmax.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.tecmax.app.data.model.ClassResource
import com.tecmax.app.data.model.HomeworkReminder
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class DelegateRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    // ─── RECORDATORIOS DE TAREAS / ENTREGA ────────────────────────────────────

    fun getHomeworkReminders(schoolId: String, grade: String, group: String): Flow<List<HomeworkReminder>> = callbackFlow {
        val listener = firestore.collection("homework_reminders")
            .whereEqualTo("schoolId", schoolId)
            .whereEqualTo("grade", grade)
            .whereEqualTo("group", group)
            .orderBy("dueDate", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val reminders = snapshot?.toObjects(HomeworkReminder::class.java) ?: emptyList()
                trySend(reminders)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveHomeworkReminder(reminder: HomeworkReminder): Result<Unit> {
        return try {
            val docRef = if (reminder.id.isEmpty()) {
                firestore.collection("homework_reminders").document()
            } else {
                firestore.collection("homework_reminders").document(reminder.id)
            }
            val toSave = reminder.copy(id = docRef.id)
            docRef.set(toSave).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHomeworkReminder(id: String): Result<Unit> {
        return try {
            firestore.collection("homework_reminders").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── RECURSOS E INFORMACIÓN ORGANIZATIVA DEL CURSO ────────────────────────

    fun getClassResources(schoolId: String, grade: String, group: String): Flow<List<ClassResource>> = callbackFlow {
        val listener = firestore.collection("class_resources")
            .whereEqualTo("schoolId", schoolId)
            .whereEqualTo("grade", grade)
            .whereEqualTo("group", group)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val resources = snapshot?.toObjects(ClassResource::class.java) ?: emptyList()
                trySend(resources)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveClassResource(resource: ClassResource): Result<Unit> {
        return try {
            val docRef = if (resource.id.isEmpty()) {
                firestore.collection("class_resources").document()
            } else {
                firestore.collection("class_resources").document(resource.id)
            }
            val toSave = resource.copy(id = docRef.id)
            docRef.set(toSave).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteClassResource(id: String): Result<Unit> {
        return try {
            firestore.collection("class_resources").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
