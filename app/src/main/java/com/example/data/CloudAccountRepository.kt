package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val TAG = "CloudAccountRepo"

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
): Nothing {
    val auth = Firebase.auth
    val user = auth.currentUser

    val providerInfo = user?.providerData?.map { info ->
        mapOf(
            "providerId" to info.providerId,
            "displayName" to info.displayName,
            "email" to info.email,
            "photoUrl" to info.photoUrl?.toString()
        )
    } ?: emptyList()

    val errorJson = JSONObject(
        mapOf(
            "error" to (exception.localizedMessage ?: exception.message ?: "Unknown error"),
            "operationType" to operationType.name.lowercase(),
            "path" to path,
            "authInfo" to mapOf(
                "userId" to user?.uid,
                "email" to user?.email,
                "emailVerified" to user?.isEmailVerified,
                "isAnonymous" to user?.isAnonymous,
                "tenantId" to user?.tenantId,
                "providerInfo" to providerInfo
            )
        )
    ).toString()

    Log.e("FirestoreError", errorJson, exception)
    throw exception
}

@Keep
@IgnoreExtraProperties
data class UserAccountProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val occupation: String = "",
    val careerFocus: String = "",
    val needs: List<String> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val preferredLanguage: String = "auto",
    val activePersonaId: String = "general",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkedDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platform: String = "Android Phone",
    val status: String = "ACTIVE",
    val lastSeenAt: Timestamp? = null,
    val createdAt: Timestamp? = null
)

sealed interface CloudSyncUiState<out T> {
    data object Idle : CloudSyncUiState<Nothing>
    data object Loading : CloudSyncUiState<Nothing>
    data class Success<T>(val data: T) : CloudSyncUiState<T>
    data class Error(val message: String) : CloudSyncUiState<Nothing>
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleCredentialAuthHelper {

    suspend fun attemptSilentSignIn(context: Context): Result<FirebaseUser?> {
        val webClientId = context.getString(R.string.default_web_client_id)
        val activity = context.findActivity()
        if (activity == null) {
            return Result.success(Firebase.auth.currentUser)
        }
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val user = exchangeCredentialWithFirebase(result.credential)
            Result.success(user)
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No authorized Google credential cached for auto sign-in")
            Result.success(null)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Silent Google sign-in cancelled by user")
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.w("Auth", "Auto sign-in credential error: ${e.message}")
            Result.success(null)
        } catch (e: Exception) {
            Log.w("Auth", "Auto sign-in failed", e)
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity context unavailable for Google Sign-In."))
        val webClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(context)

        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val user = exchangeCredentialWithFirebase(result.credential)
                ?: return Result.failure(IllegalStateException("Google authentication succeeded but returned no user."))
            Result.success(user)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "User cancelled Google Sign-In")
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In failed: ${e.type}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e("Auth", "Unexpected Google Sign-In error", e)
            Result.failure(e)
        }
    }

    private suspend fun exchangeCredentialWithFirebase(credential: androidx.credentials.Credential): FirebaseUser? {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(authCredential).await()
            return authResult.user
        }
        return null
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { err ->
                Log.w("Auth", "clearCredentialState warning", err)
            }
            Firebase.auth.signOut()
        }
    }
}

class CloudAccountRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud account sync.")

    fun observeProfile(uid: String): Flow<CloudSyncUiState<UserAccountProfile?>> {
        val docRef = db.collection("users").document(uid)
        return docRef.snapshots()
            .map<DocumentSnapshot, CloudSyncUiState<UserAccountProfile?>> { snapshot ->
                val profile = if (snapshot.exists()) {
                    snapshot.toObject(
                        UserAccountProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
                CloudSyncUiState.Success(profile)
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    Log.e(TAG, "Profile listener failed for users/$uid", firestoreErr)
                    emit(CloudSyncUiState.Error(firestoreErr.localizedMessage ?: "Failed to sync cloud profile."))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    emit(CloudSyncUiState.Error(error.localizedMessage ?: "Unexpected cloud profile error."))
                }
            }
    }

    fun observeLinkedDevices(uid: String): Flow<CloudSyncUiState<List<LinkedDevice>>> {
        val devicesRef = db.collection("users").document(uid).collection("devices")
        return devicesRef.snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, CloudSyncUiState<List<LinkedDevice>>> { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        LinkedDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.lastSeenAt?.seconds ?: 0L }
                CloudSyncUiState.Success(list)
            }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr != null) {
                    Log.e(TAG, "Devices listener failed for users/$uid/devices", firestoreErr)
                    emit(CloudSyncUiState.Error(firestoreErr.localizedMessage ?: "Failed to load linked devices."))
                } else if (error is CancellationException) {
                    throw error
                } else {
                    emit(CloudSyncUiState.Error(error.localizedMessage ?: "Unexpected device sync error."))
                }
            }
    }

    suspend fun saveUserProfile(
        displayName: String,
        occupation: String,
        careerFocus: String,
        needs: List<String>,
        hobbies: List<String>,
        preferredLanguage: String,
        activePersonaId: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val safeName = displayName.trim().ifBlank { "Kairo Member" }.take(80)
            val safeOccupation = occupation.trim().take(100)
            val safeCareer = careerFocus.trim().take(160)
            val safeNeeds = needs.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(10)
            val safeHobbies = hobbies.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(15)
            val safeLang = preferredLanguage.trim().ifBlank { "auto" }.take(40)
            val safePersona = activePersonaId.trim().ifBlank { "general" }.take(60)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "displayName" to safeName,
                    "occupation" to safeOccupation,
                    "careerFocus" to safeCareer,
                    "needs" to safeNeeds,
                    "hobbies" to safeHobbies,
                    "preferredLanguage" to safeLang,
                    "activePersonaId" to safePersona,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "occupation" to safeOccupation,
                    "careerFocus" to safeCareer,
                    "needs" to safeNeeds,
                    "hobbies" to safeHobbies,
                    "preferredLanguage" to safeLang,
                    "activePersonaId" to safePersona,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    suspend fun linkOrUpdateDevice(
        deviceId: String,
        deviceName: String,
        platform: String,
        status: String = "ACTIVE"
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeId = deviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            .ifBlank { "device_${System.currentTimeMillis()}" }
        val path = "users/$uid/devices/$safeId"
        return try {
            val safeName = deviceName.trim().ifBlank { "${Build.MANUFACTURER} ${Build.MODEL}" }.take(80)
            val safePlatform = platform.trim().ifBlank { "Android Phone" }.take(40)
            val safeStatus = if (status == "PAUSED") "PAUSED" else "ACTIVE"
            val docRef = db.collection("users").document(uid).collection("devices").document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "deviceName" to safeName,
                        "platform" to safePlatform,
                        "status" to safeStatus,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "deviceName" to safeName,
                        "platform" to safePlatform,
                        "status" to safeStatus,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    suspend fun toggleDeviceStatus(deviceId: String, newStatus: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeStatus = if (newStatus == "PAUSED") "PAUSED" else "ACTIVE"
        val path = "users/$uid/devices/$deviceId"
        return try {
            db.collection("users").document(uid).collection("devices").document(deviceId)
                .update(
                    mapOf(
                        "status" to safeStatus,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    suspend fun removeLinkedDevice(deviceId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/devices/$deviceId"
        return try {
            db.collection("users").document(uid).collection("devices").document(deviceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
            Result.failure(e)
        }
    }

    suspend fun deleteFullCloudAccount(context: Context): Result<Unit> {
        val user = Firebase.auth.currentUser
            ?: return Result.success(Unit)
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val devicesRef = db.collection("users").document(uid).collection("devices")
            val deviceDocs = devicesRef.get().await()
            if (!deviceDocs.isEmpty) {
                val batch = db.batch()
                deviceDocs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            db.collection("users").document(uid).delete().await()

            withContext(NonCancellable) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
                user.delete().await()
            }
            Result.success(Unit)
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Log.w(TAG, "Recent login required before deleting Firebase Auth account", e)
            Result.failure(
                IllegalStateException("For security, please sign in with Google once more and tap Delete Account again.")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
            Result.failure(e)
        }
    }

    companion object {
        fun currentHardwareDeviceId(): String {
            val raw = "${Build.MANUFACTURER}_${Build.MODEL}_${Build.DEVICE}"
            return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "android_device" }
        }

        fun currentHardwareDeviceName(): String {
            val m = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
            val model = Build.MODEL.orEmpty()
            return if (model.startsWith(m, ignoreCase = true)) model else "$m $model".trim().ifBlank { "Android Device" }
        }
    }
}
