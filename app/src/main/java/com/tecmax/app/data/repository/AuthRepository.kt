package com.tecmax.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tecmax.app.data.model.LoginCode
import com.tecmax.app.data.model.School
import com.tecmax.app.data.model.User
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val firestore: FirebaseFirestore = Firebase.firestore
) {

    // Helper to format code to email format
    private fun formatCodeToEmail(code: String): String {
        return "student_${code.trim().lowercase()}@tecmax.com"
    }

    /**
     * Verifies if a student code exists and check if it has been used.
     */
    suspend fun verifyCode(code: String): Result<LoginCode> {
        return try {
            val snapshot = firestore.collection("codigos").whereEqualTo("codigo", code.trim()).get().await()
            if (!snapshot.isEmpty) {
                val docRef = snapshot.documents.first()
                val loginCode = docRef.toObject(LoginCode::class.java)
                if (loginCode != null) {
                    // Check if school is active before allowing anything
                    val schoolDoc = firestore.collection("schools").document(loginCode.schoolId).get().await()
                    val school = schoolDoc.toObject(School::class.java)
                    if (school != null && !school.active) {
                        Result.failure(Exception("La escuela asociada está desactivada"))
                    } else {
                        Result.success(loginCode)
                    }
                } else {
                    Result.failure(Exception("Código inválido"))
                }
            } else {
                Result.failure(Exception("El código no existe"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Registers a student for the first time by associating a password to their code.
     */
    suspend fun registerCodeWithPassword(code: String, password: String, loginCode: LoginCode): Result<User> {
        return try {
            val email = formatCodeToEmail(code)
            
            // 1. Create firebase auth user
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: throw Exception("No se pudo crear el usuario")
            val uid = firebaseUser.uid

            // 2. Create user profile in Firestore
            val userProfile = User(
                uid = uid,
                name = loginCode.studentName,
                email = email,
                role = loginCode.role,
                schoolId = loginCode.schoolId,
                active = true,
                createdAt = System.currentTimeMillis()
            )
            
            firestore.collection("users").document(uid).set(userProfile).await()

            // 3. Mark the code as used in Firestore
            val snapshot = firestore.collection("codigos").whereEqualTo("codigo", code.trim()).get().await()
            if (!snapshot.isEmpty) {
                val documentId = snapshot.documents.first().id
                firestore.collection("codigos").document(documentId).update(
                    mapOf(
                        "usado" to true,
                        "usedAt" to System.currentTimeMillis(),
                        "usedBy" to uid
                    )
                ).await()
            }

            Result.success(userProfile)
        } catch (e: Exception) {
            // Rollback auth user creation if firestore setup failed
            try {
                auth.currentUser?.delete()?.await()
            } catch (_: Exception) {}
            Result.failure(e)
        }
    }

    /**
     * Logs in a student who has already registered their password for the code.
     */
    suspend fun loginWithCode(code: String, password: String): Result<User> {
        return try {
            val email = formatCodeToEmail(code)
            
            // Sign in
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: throw Exception("No se pudo iniciar sesión")
            
            // Retrieve profile
            val userDoc = firestore.collection("users").document(firebaseUser.uid).get().await()
            val userProfile = userDoc.toObject(User::class.java)
            
            if (userProfile != null) {
                if (!userProfile.active) {
                    auth.signOut()
                    throw Exception("Su cuenta de usuario está desactivada")
                }
                
                // Verify school is active (if not super admin)
                if (userProfile.schoolId != null) {
                    val schoolDoc = firestore.collection("schools").document(userProfile.schoolId).get().await()
                    val school = schoolDoc.toObject(School::class.java)
                    if (school != null && !school.active) {
                        auth.signOut()
                        throw Exception("La escuela asociada está desactivada")
                    }
                }
                
                Result.success(userProfile)
            } else {
                auth.signOut()
                throw Exception("El perfil de usuario no existe")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Logs in staff/admins using email and password.
     */
    suspend fun loginWithEmail(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = authResult.user ?: throw Exception("No se pudo iniciar sesión")
            
            val userDoc = firestore.collection("users").document(firebaseUser.uid).get().await()
            val userProfile = userDoc.toObject(User::class.java)
            
            if (userProfile != null) {
                if (!userProfile.active) {
                    auth.signOut()
                    throw Exception("Su cuenta de usuario está desactivada")
                }
                
                // Verify school is active (if not super admin)
                if (userProfile.schoolId != null && userProfile.role != User.ROLE_SUPER_ADMIN) {
                    val schoolDoc = firestore.collection("schools").document(userProfile.schoolId).get().await()
                    val school = schoolDoc.toObject(School::class.java)
                    if (school != null && !school.active) {
                        auth.signOut()
                        throw Exception("La escuela asociada está desactivada")
                    }
                }
                
                Result.success(userProfile)
            } else {
                auth.signOut()
                throw Exception("El perfil de usuario no existe")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get details of currently authenticated user.
     */
    suspend fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser ?: return null
        return try {
            val userDoc = firestore.collection("users").document(firebaseUser.uid).get().await()
            val userProfile = userDoc.toObject(User::class.java)
            if (userProfile != null && userProfile.active) {
                // Verify school status
                if (userProfile.schoolId != null && userProfile.role != User.ROLE_SUPER_ADMIN) {
                    val schoolDoc = firestore.collection("schools").document(userProfile.schoolId).get().await()
                    val school = schoolDoc.toObject(School::class.java)
                    if (school != null && !school.active) {
                        auth.signOut()
                        return null
                    }
                }
                userProfile
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Updates user profile data in Firestore.
     */
    suspend fun updateProfile(uid: String, updates: Map<String, Any?>): Result<Unit> {
        return try {
            firestore.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Updates user's FCM token in Firestore.
     */
    suspend fun updateFcmToken(uid: String, token: String): Result<Unit> {
        return try {
            firestore.collection("users").document(uid).update("fcmToken", token).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Devuelve el personal institucional de una escuela (directivos, preceptores, docentes, school_admin).
     */
    fun getStaffMembers(schoolId: String): kotlinx.coroutines.flow.Flow<List<User>> = kotlinx.coroutines.flow.callbackFlow {
        val listener = firestore.collection("users")
            .whereEqualTo("schoolId", schoolId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val allUsers = snapshot?.toObjects(User::class.java) ?: emptyList()
                val staff = allUsers.filter { user ->
                    user.role == User.ROLE_DIRECTIVO ||
                    user.role == User.ROLE_PRECEPTOR ||
                    user.role == User.ROLE_TEACHER ||
                    user.role == User.ROLE_SCHOOL_ADMIN
                }
                trySend(staff)
            }
        kotlinx.coroutines.channels.awaitClose { listener.remove() }
    }

    /**
     * Logs in as Super Admin using the secret code.
     */
    suspend fun loginAsSuperAdmin(code: String): Result<User> {
        return try {
            val inputCode = code.trim()
            val masterCode = "TXM#4891-SADM-K2Z7"
            
            // Verificación local inmediata para evitar problemas de permisos de Firestore
            if (inputCode == masterCode) {
                val email = "admin.tecmax@system.com"
                val pass = "SuperAdmin777#" 
                
                val authResult = try {
                    auth.signInWithEmailAndPassword(email, pass).await()
                } catch (e: Exception) {
                    auth.createUserWithEmailAndPassword(email, pass).await()
                }

                val firebaseUser = authResult.user ?: throw Exception("Error de autenticación")

                val userProfile = User(
                    uid = firebaseUser.uid,
                    name = "Super Admin",
                    email = email,
                    role = User.ROLE_SUPER_ADMIN,
                    active = true,
                    superAdmin = true
                )
                
                // Actualizar Firestore silenciosamente
                try {
                    firestore.collection("users").document(firebaseUser.uid).set(userProfile).await()
                    firestore.collection("superadmin").document("config").set(mapOf("codigo" to masterCode))
                } catch (_: Exception) {}

                Result.success(userProfile)
            } else {
                Result.failure(Exception("Código de acceso incorrecto"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sign out.
     */
    fun logout() {
        auth.signOut()
    }
}
