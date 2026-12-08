package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleAccountProfile(
    val email: String,
    val displayName: String
)

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
}

sealed interface DriveIntentResult {
    data class Authorized(val accessToken: String) : DriveIntentResult
    data object Cancelled : DriveIntentResult
    data class Failed(val statusCode: Int?, val message: String) : DriveIntentResult
}

sealed interface GoogleSignInOutcome {
    data class SignedIn(val profile: GoogleAccountProfile) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Failed(val reason: String) : GoogleSignInOutcome
}

/**
 * Unwraps any [ContextWrapper] layers to locate the hosting [Activity].
 * Both Credential Manager and Play Services AuthorizationClient require an Activity context
 * to launch account pickers and consent UI reliably without immediate cancellation.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

/**
 * Handles Google Account Sign-In & Google Drive OAuth authorization (Play Services AuthorizationClient
 * with Credential Manager fallback), and HTTPS Drive REST v3 backup/restore.
 *
 * Security notes:
 * - Short-lived OAuth access tokens remain strictly in memory (~50 min TTL) and are never written to disk or logged.
 * - Only fixed HTTPS Google API hostnames (www.googleapis.com) are contacted.
 * - Minimal per-file Drive scope (drive.file) restricts access exclusively to Seller's backup file.
 */
object GoogleDriveBackupService {

    private const val BACKUP_FILE_NAME = "seller_cloud_backup.json"
    private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB guard
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    private const val GOOGLE_USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
    private const val TOKEN_TTL_MILLIS = 50L * 60L * 1000L

    // Clean OAuth2 scopes without bare "openid" (which causes Android Play Services AuthorizationClient
    // consent flows to immediately finish with RESULT_CANCELED after account selection).
    private val DRIVE_WITH_PROFILE_SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/drive.file"),
        Scope("https://www.googleapis.com/auth/userinfo.email"),
        Scope("https://www.googleapis.com/auth/userinfo.profile")
    )

    private val DRIVE_ONLY_SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/drive.file")
    )

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedTokenExpiresAt: Long = 0L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun getCachedAccessToken(): String? {
        val token = cachedAccessToken ?: return null
        return if (System.currentTimeMillis() < cachedTokenExpiresAt) token else null
    }

    fun cacheAccessToken(token: String) {
        if (token.isNotBlank()) {
            cachedAccessToken = token
            cachedTokenExpiresAt = System.currentTimeMillis() + TOKEN_TTL_MILLIS
        }
    }

    fun clearCachedAccessToken() {
        cachedAccessToken = null
        cachedTokenExpiresAt = 0L
    }

    /**
     * Requests Google Drive OAuth authorization (and user profile scopes when [includeProfileScopes] is true).
     * Shows a single native Google Account Picker + Drive consent screen if not already authorized.
     */
    suspend fun requestDriveAuthorization(
        context: Context,
        includeProfileScopes: Boolean = true
    ): DriveAuthOutcome {
        val activity = context.findActivity()
        val authClient = if (activity != null) {
            Identity.getAuthorizationClient(activity)
        } else {
            Identity.getAuthorizationClient(context)
        }

        val scopes = if (includeProfileScopes) DRIVE_WITH_PROFILE_SCOPES else DRIVE_ONLY_SCOPES
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()

        return suspendCancellableCoroutine { cont ->
            authClient
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    val token = result.accessToken
                    when {
                        result.hasResolution() && pendingIntent != null -> {
                            cont.resume(DriveAuthOutcome.NeedsConsent(pendingIntent))
                        }
                        !token.isNullOrBlank() -> {
                            cacheAccessToken(token)
                            cont.resume(DriveAuthOutcome.Authorized(token))
                        }
                        else -> {
                            cont.resumeWithException(IOException("مجوز دسترسی به گوگل درایو دریافت نشد"))
                        }
                    }
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) {
                        cont.resumeWithException(error)
                    }
                }
        }
    }

    /**
     * Parses the activity result from Play Services [AuthorizationClient] consent flow,
     * accurately separating true user cancellation from Play Services / OAuth errors.
     */
    fun extractAuthorizationResult(
        context: Context,
        resultCode: Int,
        intent: Intent?
    ): DriveIntentResult {
        val activity = context.findActivity()
        val authClient = if (activity != null) {
            Identity.getAuthorizationClient(activity)
        } else {
            Identity.getAuthorizationClient(context)
        }

        if (intent == null) {
            return if (resultCode == Activity.RESULT_CANCELED) {
                DriveIntentResult.Cancelled
            } else {
                DriveIntentResult.Failed(null, "پاسخی از سرویس گوگل دریافت نشد")
            }
        }

        return try {
            val result = authClient.getAuthorizationResultFromIntent(intent)
            val token = result.accessToken?.takeIf { it.isNotBlank() }
            if (token != null) {
                cacheAccessToken(token)
                DriveIntentResult.Authorized(token)
            } else if (resultCode == Activity.RESULT_CANCELED) {
                DriveIntentResult.Cancelled
            } else {
                DriveIntentResult.Failed(null, "توکن دسترسی گوگل درایو صادر نشد")
            }
        } catch (e: ApiException) {
            // Status 12501 = SIGN_IN_CANCELLED, 16 = CommonStatusCodes.CANCELED
            val msg = e.localizedMessage.orEmpty()
            val isExplicitUserCancel =
                e.statusCode == 12501 ||
                    (e.statusCode == CommonStatusCodes.CANCELED &&
                        !msg.contains("DEVELOPER", ignoreCase = true) &&
                        !msg.contains("28436"))
            if (isExplicitUserCancel && resultCode == Activity.RESULT_CANCELED) {
                DriveIntentResult.Cancelled
            } else {
                DriveIntentResult.Failed(
                    statusCode = e.statusCode,
                    message = mapPlayServicesError(e.statusCode, msg)
                )
            }
        } catch (e: Exception) {
            if (resultCode == Activity.RESULT_CANCELED) {
                DriveIntentResult.Cancelled
            } else {
                DriveIntentResult.Failed(null, e.localizedMessage ?: "خطا در احراز هویت گوگل")
            }
        }
    }

    /**
     * Fallback Sign-In with Google using Jetpack Credential Manager (real Activity context).
     * Tries [GetGoogleIdOption] first, then [GetSignInWithGoogleOption].
     */
    suspend fun signInWithGoogleCredential(
        context: Context,
        webClientId: String
    ): GoogleSignInOutcome {
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Failed("امکان باز کردن پنجره ورود گوگل وجود ندارد")

        val credentialManager = CredentialManager.create(activity)

        // Attempt 1: Bottom-sheet Google ID option (works smoothly on modern Play Services)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()
        val firstRes = attemptCredentialRequest(
            credentialManager = credentialManager,
            activity = activity,
            request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        )
        if (firstRes is GoogleSignInOutcome.SignedIn || firstRes is GoogleSignInOutcome.Cancelled) {
            return firstRes
        }

        // Attempt 2: Explicit Sign-In with Google button flow
        val siwgOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId)
            .build()
        return attemptCredentialRequest(
            credentialManager = credentialManager,
            activity = activity,
            request = GetCredentialRequest.Builder().addCredentialOption(siwgOption).build()
        )
    }

    private suspend fun attemptCredentialRequest(
        credentialManager: CredentialManager,
        activity: Activity,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
        return try {
            val response = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInOutcome.SignedIn(
                    GoogleAccountProfile(
                        email = googleId.id,
                        displayName = googleId.displayName?.ifBlank { googleId.id } ?: googleId.id
                    )
                )
            } else {
                GoogleSignInOutcome.Failed("نوع اعتبارنامه گوگل پشتیبانی نمی‌شود")
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString().orEmpty()
            // Play Services sometimes maps technical OAuth/config failures to CancellationException
            val isTechnicalFailure =
                detail.contains("28436") ||
                    detail.contains("DEVELOPER", ignoreCase = true) ||
                    detail.contains("reauth", ignoreCase = true) ||
                    detail.contains("matching credential", ignoreCase = true) ||
                    detail.contains("blocked", ignoreCase = true)
            if (isTechnicalFailure) {
                GoogleSignInOutcome.Failed(detail.ifBlank { "تنظیمات ورود گوگل در دستگاه کامل نیست" })
            } else {
                GoogleSignInOutcome.Cancelled
            }
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Failed("حساب گوگل فعال روی دستگاه یافت نشد")
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Failed(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage
                    ?: "خطا در ورود با حساب گوگل"
            )
        } catch (e: Exception) {
            GoogleSignInOutcome.Failed(e.localizedMessage ?: "خطا در ورود با حساب گوگل")
        }
    }

    private fun mapPlayServicesError(statusCode: Int, rawMessage: String): String = when (statusCode) {
        CommonStatusCodes.NETWORK_ERROR -> "اتصال اینترنت برقرار نیست"
        CommonStatusCodes.DEVELOPER_ERROR -> "خطای پیکربندی احراز هویت گوگل (کد ۱۰)"
        CommonStatusCodes.SIGN_IN_REQUIRED -> "لطفاً دوباره وارد حساب گوگل شوید"
        CommonStatusCodes.INTERNAL_ERROR -> "خطای موقت سرویس گوگل؛ لطفاً مجدد تلاش کنید"
        else -> rawMessage.ifBlank { "خطا در اتصال به گوگل (کد $statusCode)" }
    }

    suspend fun signOut(context: Context) {
        clearCachedAccessToken()
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    suspend fun fetchUserInfo(accessToken: String): GoogleAccountProfile? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(GOOGLE_USERINFO_URL)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@withContext null
            val json = JSONObject(body)
            val email = json.optString("email", "").trim()
            val name = json.optString("name", "").trim().ifBlank { email }
            if (email.isBlank()) null else GoogleAccountProfile(email = email, displayName = name)
        }
    }

    suspend fun uploadBackup(accessToken: String, jsonPayload: String) = withContext(Dispatchers.IO) {
        val existingFileId = findBackupFileId(accessToken)
        if (existingFileId != null) {
            updateExistingBackup(accessToken, existingFileId, jsonPayload)
        } else {
            createNewBackup(accessToken, jsonPayload)
        }
    }

    suspend fun downloadBackup(accessToken: String): String? = withContext(Dispatchers.IO) {
        val fileId = findBackupFileId(accessToken) ?: return@withContext null
        val safeFileId = URLEncoder.encode(fileId, "UTF-8")
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL/$safeFileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val bodyBytes = response.body?.bytes() ?: return@withContext null
            if (bodyBytes.size > MAX_BACKUP_BYTES) {
                throw IOException("حجم فایل پشتیبان بیش از حد مجاز است")
            }
            bodyBytes.toString(Charsets.UTF_8)
        }
    }

    private fun findBackupFileId(accessToken: String): String? {
        val query = URLEncoder.encode(
            "name = '$BACKUP_FILE_NAME' and trashed = false",
            "UTF-8"
        )
        val url = "$DRIVE_FILES_URL?q=$query&spaces=drive&fields=files(id,name,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        }
    }

    private fun createNewBackup(accessToken: String, jsonPayload: String) {
        val boundary = "seller_drive_boundary_${System.currentTimeMillis()}"
        val metadataJson = JSONObject().apply {
            put("name", BACKUP_FILE_NAME)
            put("mimeType", "application/json")
        }.toString()

        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(jsonPayload)
            append("\r\n--$boundary--")
        }

        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
        }
    }

    private fun updateExistingBackup(accessToken: String, fileId: String, jsonPayload: String) {
        val safeFileId = URLEncoder.encode(fileId, "UTF-8")
        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_URL/$safeFileId?uploadType=media")
            .header("Authorization", "Bearer $accessToken")
            .patch(jsonPayload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
        }
    }
}
