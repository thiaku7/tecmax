package com.tecmax.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.tecmax.app.data.model.Subject
import com.tecmax.app.data.model.Topic
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SubjectRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    fun getSubjectsByGroup(grado: String, grupo: String): Flow<List<Subject>> = callbackFlow {
        val listener = firestore.collection("subjects")
            .whereEqualTo("grado", grado)
            .whereEqualTo("grupo", grupo)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val subjects = snapshot?.toObjects(Subject::class.java) ?: emptyList()
                trySend(subjects)
            }
        awaitClose { listener.remove() }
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

    fun getTopicsBySubject(subjectId: String): Flow<List<Topic>> = callbackFlow {
        val listener = firestore.collection("subjects")
            .document(subjectId)
            .collection("temas")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val topics = snapshot?.toObjects(Topic::class.java) ?: emptyList()
                trySend(topics)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createSubject(subject: Subject): Result<Unit> {
        return try {
            firestore.collection("subjects").add(subject).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        return try {
            // First delete all topics in subcollection (Firestore doesn't do this automatically)
            val topics = firestore.collection("subjects")
                .document(subjectId)
                .collection("temas")
                .get().await()
            
            val batch = firestore.batch()
            topics.documents.forEach { batch.delete(it.reference) }
            batch.delete(firestore.collection("subjects").document(subjectId))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveTopic(subjectId: String, topic: Topic): Result<Unit> {
        return try {
            if (topic.id.isEmpty()) {
                firestore.collection("subjects")
                    .document(subjectId)
                    .collection("temas")
                    .add(topic)
                    .await()
            } else {
                firestore.collection("subjects")
                    .document(subjectId)
                    .collection("temas")
                    .document(topic.id)
                    .set(topic)
                    .await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTopic(subjectId: String, topicId: String): Result<Unit> {
        return try {
            firestore.collection("subjects")
                .document(subjectId)
                .collection("temas")
                .document(topicId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
