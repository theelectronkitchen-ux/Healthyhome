package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.model.CompanyDefaults
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun getAppSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
    }
}

fun isFirebaseInitialized(context: Context): Boolean {
    return try {
        if (FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
            true
        } else {
            FirebaseApp.initializeApp(context.applicationContext) != null
        }
    } catch (e: Exception) {
        Log.w("Auth", "FirebaseApp not initialized: ${e.message}")
        false
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun FirebaseUser?.isBootstrappedAdmin(): Boolean {
    if (this == null) return false
    val normalizedEmail = email?.trim()?.lowercase(java.util.Locale.US)
    val hasVerifiedAdminEmail = !normalizedEmail.isNullOrBlank() &&
        normalizedEmail in CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS &&
        isEmailVerified
    val normalizedPhone = phoneNumber?.trim()
    val hasAdminPhone = !normalizedPhone.isNullOrBlank() &&
        normalizedPhone in CompanyDefaults.BOOTSTRAPPED_ADMIN_PHONES
    return hasVerifiedAdminEmail || hasAdminPhone
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseInitialized(context)) {
        onUnauthenticated()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {}
) {
    if (!isFirebaseInitialized(context)) {
        onAuthError("Firebase config missing in this APK build. Add app/google-services.json in your GitHub repo (app/ folder) and rebuild.")
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onAuthError("Google Sign-In configuration missing: add app/google-services.json before building.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to start sign-in from non-activity context")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val sha1 = getAppSigningSha1(context)
            val detail = buildString {
                append("Google Sign-In dismissed or blocked by Play Services.")
                if (!e.message.isNullOrBlank()) append(" (${e.message})")
                if (!sha1.isNullOrBlank()) append("\nAPK SHA-1: $sha1")
            }
            onAuthCancelled(detail)
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials found: ${e.message}", e)
            val sha1 = getAppSigningSha1(context)
            onAuthError(
                "No Google account available or SHA-1 mismatch (${e.message ?: "NoCredential"})." +
                    if (!sha1.isNullOrBlank()) "\nAPK SHA-1: $sha1" else ""
            )
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            val sha1 = getAppSigningSha1(context)
            onAuthError(
                (e.localizedMessage ?: "Sign in failed") +
                    if (!sha1.isNullOrBlank()) "\nAPK SHA-1: $sha1" else ""
            )
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}

data class LinkedAuthProvidersInfo(
    val uid: String = "",
    val hasPhoneProvider: Boolean = false,
    val hasGoogleProvider: Boolean = false,
    val phoneNumber: String = "",
    val email: String = ""
)

fun getCurrentLinkedProviders(): LinkedAuthProvidersInfo {
    val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return LinkedAuthProvidersInfo()
    val providerIds = user.providerData.map { it.providerId }.toSet()
    val hasPhone = com.google.firebase.auth.PhoneAuthProvider.PROVIDER_ID in providerIds || !user.phoneNumber.isNullOrBlank()
    val hasGoogle = GoogleAuthProvider.PROVIDER_ID in providerIds
    return LinkedAuthProvidersInfo(
        uid = user.uid,
        hasPhoneProvider = hasPhone,
        hasGoogleProvider = hasGoogle,
        phoneNumber = user.phoneNumber.orEmpty(),
        email = user.email.orEmpty()
    )
}

/**
 * Links a Google account to the currently signed-in FirebaseUser (e.g., registered via Mobile OTP),
 * preserving the exact same Firebase UID, role, and profile records.
 * Never auto-merges two separate Firebase UIDs if credential-already-in-use occurs.
 */
fun linkGoogleToCurrentUser(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onLinked: (String) -> Unit,
    onError: (String) -> Unit
) {
    if (!isFirebaseInitialized(context)) {
        onError("Firebase configuration missing in this build.")
        return
    }
    val currentUser = Firebase.auth.currentUser
    if (currentUser == null) {
        onError("You must be signed in before linking a Google account.")
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
        onError("Google Sign-In configuration missing (default_web_client_id).")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to start Google linking from non-activity context.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                currentUser.linkWithCredential(firebaseCred).await()
                currentUser.reload().await()
                onLinked(currentUser.email.orEmpty())
            } else {
                onError("Unexpected Google credential type.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google account linking cancelled: ${e.message}")
            onError("Google linking was cancelled.")
        } catch (e: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
            Log.w("Auth", "Google credential already linked to another Firebase UID: ${e.errorCode}")
            onError(
                "This Google account is already associated with a separate Healthy Home account. " +
                    "For security, separate accounts are never auto-merged. Sign in with that Google account directly or contact Admin support for verified account recovery."
            )
        } catch (e: Exception) {
            Log.e("Auth", "linkGoogleToCurrentUser failed", e)
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("CREDENTIAL_ALREADY_IN_USE", ignoreCase = true) ||
                msg.contains("PROVIDER_ALREADY_LINKED", ignoreCase = true)
            ) {
                onError(
                    "This Google account is already linked to an existing account. Separate accounts are never auto-merged; use Account Recovery or contact Admin support."
                )
            } else {
                onError(msg.ifBlank { "Unable to link Google account right now." })
            }
        }
    }
}

