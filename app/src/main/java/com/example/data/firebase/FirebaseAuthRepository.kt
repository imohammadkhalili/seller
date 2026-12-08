package com.example.data.firebase

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.GoogleDriveBackupService
import com.example.data.findActivity
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class FirebaseAuthenticatedUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = ""
)

sealed interface AuthState {
    data object Loading : AuthState
    data object Unauthenticated : AuthState
    data class Authenticated(val user: FirebaseAuthenticatedUser) : AuthState
}

class GoogleSignInCancelledException : Exception("ورود به حساب گوگل لغو شد")

class FirebaseAuthRepository(private val context: Context) {

    private val appContext: Context = context.applicationContext

    private val auth: FirebaseAuth? by lazy {
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            Firebase.auth
        }.getOrNull()
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val current = firebaseAuth.currentUser
        _authState.value = if (current != null) {
            AuthState.Authenticated(current.toAuthenticatedUser())
        } else {
            AuthState.Unauthenticated
        }
    }

    init {
        val instance = auth
        if (instance != null) {
            val current = instance.currentUser
            _authState.value = if (current != null) {
                AuthState.Authenticated(current.toAuthenticatedUser())
            } else {
                AuthState.Unauthenticated
            }
            instance.addAuthStateListener(authListener)
        } else {
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun currentUser(): FirebaseAuthenticatedUser? =
        auth?.currentUser?.toAuthenticatedUser()

    fun currentUserId(): String? =
        auth?.currentUser?.uid

    /**
     * Silent auto sign-in using GetGoogleIdOption in a single-option GetCredentialRequest.
     * Fails silently if no authorized Google account exists.
     */
    suspend fun attemptSilentSignInIfNeeded(activityContext: Context): Result<FirebaseAuthenticatedUser?> {
        val instance = auth ?: return Result.success(null)
        instance.currentUser?.let { return Result.success(it.toAuthenticatedUser()) }

        val activity = activityContext.findActivity() ?: return Result.success(null)
        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = CredentialManager.create(activity).getCredential(
                context = activity,
                request = request
            )
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleId.idToken, null)
                val authResult = instance.signInWithCredential(firebaseCred).await()
                val signedUser = authResult.user?.toAuthenticatedUser()
                Result.success(signedUser)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            Result.success(null)
        } catch (_: GetCredentialCancellationException) {
            Result.success(null)
        } catch (e: Exception) {
            Log.d(TAG, "Silent Google Sign-In skipped: ${e.message}")
            Result.success(null)
        }
    }

    /**
     * Interactive Google Sign-In via Credential Manager using GetSignInWithGoogleOption exclusively
     * (single credential option per GetCredentialRequest for API 36 compatibility).
     */
    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseAuthenticatedUser> {
        val instance = auth ?: return Result.failure(
            IllegalStateException("سرویس احراز هویت فایربیس در دسترس نیست")
        )
        val activity = activityContext.findActivity() ?: return Result.failure(
            IllegalStateException("امکان باز کردن پنجره ورود گوگل وجود ندارد")
        )

        return try {
            val webClientId = activity.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val response = CredentialManager.create(activity).getCredential(
                context = activity,
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleId.idToken, null)
                val authResult = instance.signInWithCredential(firebaseCred).await()
                val firebaseUser = authResult.user
                    ?: return Result.failure(IllegalStateException("اطلاعات حساب کاربری از فایربیس دریافت نشد"))
                val mapped = firebaseUser.toAuthenticatedUser()
                _authState.value = AuthState.Authenticated(mapped)
                Result.success(mapped)
            } else {
                Result.failure(IllegalStateException("نوع اعتبارنامه گوگل پشتیبانی نمی‌شود"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or credential dialog dismissed", e)
            val detail = e.errorMessage?.toString().orEmpty()
            val isConfigFailure =
                detail.contains("28436") ||
                    detail.contains("DEVELOPER", ignoreCase = true) ||
                    detail.contains("reauth", ignoreCase = true) ||
                    detail.contains("matching credential", ignoreCase = true) ||
                    detail.contains("blocked", ignoreCase = true)
            if (isConfigFailure) {
                Result.failure(
                    IllegalStateException(detail.ifBlank { "تنظیمات ورود گوگل در دستگاه کامل نیست" })
                )
            } else {
                Result.failure(GoogleSignInCancelledException())
            }
        } catch (_: NoCredentialException) {
            Result.failure(IllegalStateException("حساب گوگل فعال روی دستگاه یافت نشد"))
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException(
                    e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                        ?: e.localizedMessage
                        ?: "خطا در ورود با حساب گوگل"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "خطا در ورود با حساب گوگل")
            )
        }
    }

    /**
     * Safely detaches listeners before signing out from Firebase Auth and clearing Credential Manager state.
     */
    suspend fun signOut(
        contextForClear: Context = appContext,
        onBeforeAuthSignOut: suspend () -> Unit = {}
    ) {
        withContext(NonCancellable) {
            runCatching { onBeforeAuthSignOut() }
            GoogleDriveBackupService.clearCachedAccessToken()
            runCatching {
                CredentialManager.create(contextForClear)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                auth?.signOut()
            }
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun release() {
        runCatching {
            auth?.removeAuthStateListener(authListener)
        }
    }

    private fun FirebaseUser.toAuthenticatedUser(): FirebaseAuthenticatedUser =
        FirebaseAuthenticatedUser(
            uid = uid,
            email = email.orEmpty(),
            displayName = displayName?.ifBlank { email.orEmpty() } ?: email.orEmpty(),
            photoUrl = photoUrl?.toString().orEmpty()
        )

    companion object {
        private const val TAG = "FirebaseAuthRepository"
    }
}
