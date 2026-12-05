package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.example.data.model.ValidationUtils
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Pure phone formatting, validation, and error-mapping helpers for Firebase Phone OTP.
 * Never generates OTPs locally, never stores OTPs, and never logs OTP codes.
 */
object PhoneOtpValidator {
    const val DEFAULT_COUNTRY_CODE = "+91"
    const val OTP_LENGTH = 6
    const val OTP_TIMEOUT_SECONDS = 60L

    fun normalizeTenDigitIndianMobile(raw: String): String =
        ValidationUtils.normalizePhone(raw)

    fun isValidIndianMobile(raw: String): Boolean =
        ValidationUtils.isValidIndianMobile(raw)

    fun toE164IndianPhone(raw: String): String? {
        val digits = normalizeTenDigitIndianMobile(raw)
        return if (ValidationUtils.isValidIndianMobile(digits)) {
            "$DEFAULT_COUNTRY_CODE$digits"
        } else {
            null
        }
    }

    fun isValidOtpCode(raw: String): Boolean {
        val cleaned = raw.filter { it.isDigit() }
        return cleaned.length == OTP_LENGTH
    }

    fun maskE164Phone(e164OrRaw: String): String {
        val digits = e164OrRaw.filter { it.isDigit() }
        val localTen = if (digits.length > 10 && digits.startsWith("91")) digits.takeLast(10) else digits
        if (localTen.length < 4) return "+91 XXXXXX"
        val lastFour = localTen.takeLast(4)
        return "+91 ••••• •$lastFour"
    }

    fun mapPhoneAuthException(error: Throwable): String {
        if (error is FirebaseNetworkException) {
            return "Network error. Please check your internet connection and try again."
        }
        if (error is FirebaseTooManyRequestsException) {
            return "Too many OTP requests right now. Please wait a few minutes before requesting another SMS."
        }
        if (error is FirebaseAuthMissingActivityForRecaptchaException) {
            return "App verification could not launch. Please try again from the active screen."
        }
        if (error is FirebaseAuthUserCollisionException) {
            return "This mobile number is already linked to another account. Please sign in directly using Mobile OTP or contact Admin support."
        }
        if (error is FirebaseAuthInvalidCredentialsException) {
            val code = error.errorCode.uppercase()
            return when {
                code.contains("INVALID_VERIFICATION_CODE") ->
                    "Invalid 6-digit OTP. Please check the SMS and enter the correct code."
                code.contains("SESSION_EXPIRED") ->
                    "This OTP has expired. Please tap Resend OTP to receive a new code."
                code.contains("INVALID_PHONE_NUMBER") ->
                    "Invalid mobile number format. Please enter a valid 10-digit Indian mobile number."
                else ->
                    "Verification failed (${error.errorCode}). Please verify the mobile number or OTP and retry."
            }
        }
        if (error is FirebaseAuthException) {
            val code = error.errorCode.uppercase()
            return when {
                code.contains("QUOTA_EXCEEDED") ->
                    "SMS quota limit reached for this Firebase project. Please try again later or check Firebase Blaze SMS quota."
                code.contains("CAPTCHA_CHECK_FAILED") || code.contains("APP_NOT_AUTHORIZED") ->
                    "App verification failed (Play Integrity / reCAPTCHA). Ensure this build's SHA-1/SHA-256 is registered in Firebase Console."
                code.contains("OPERATION_NOT_ALLOWED") ->
                    "Phone Authentication or India (+91) SMS region is not enabled in Firebase Console."
                code.contains("CREDENTIAL_ALREADY_IN_USE") ->
                    "This mobile number is already associated with an existing account."
                else ->
                    error.localizedMessage ?: "Authentication error (${error.errorCode}). Please try again."
            }
        }
        return error.localizedMessage ?: "Unable to verify mobile number right now. Please try again."
    }
}

sealed interface PhoneOtpSendOutcome {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken
    ) : PhoneOtpSendOutcome

    data class AutoVerified(val credential: PhoneAuthCredential) : PhoneOtpSendOutcome
    data class Error(val message: String) : PhoneOtpSendOutcome
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Official Firebase Phone Authentication wrapper supporting:
 * - Standard Mobile OTP Sign-In
 * - Secure Phone Linking (`linkWithCredential`) for existing Google accounts & Admin bootstrap
 * - Secure Admin Phone Update (`updatePhoneNumber`) with fresh OTP verification
 */
object FirebasePhoneAuthService {

    fun requestOtp(
        context: Context,
        e164PhoneNumber: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onOutcome: (PhoneOtpSendOutcome) -> Unit
    ) {
        if (!isFirebaseInitialized(context)) {
            onOutcome(
                PhoneOtpSendOutcome.Error(
                    "Firebase configuration is missing in this build. Please ensure app/google-services.json is configured."
                )
            )
            return
        }
        val activity = context.findHostActivity()
        if (activity == null) {
            onOutcome(PhoneOtpSendOutcome.Error("Unable to start SMS verification from this screen."))
            return
        }
        if (!e164PhoneNumber.startsWith("+") || e164PhoneNumber.length < 11) {
            onOutcome(PhoneOtpSendOutcome.Error("Please enter a valid 10-digit Indian mobile number."))
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.i("PhoneAuth", "Instant/auto phone verification completed.")
                onOutcome(PhoneOtpSendOutcome.AutoVerified(credential))
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w("PhoneAuth", "Phone verification failed: ${e.javaClass.simpleName}")
                onOutcome(PhoneOtpSendOutcome.Error(PhoneOtpValidator.mapPhoneAuthException(e)))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.i("PhoneAuth", "Verification SMS dispatched successfully.")
                onOutcome(PhoneOtpSendOutcome.CodeSent(verificationId, token))
            }
        }

        try {
            val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
                .setPhoneNumber(e164PhoneNumber)
                .setTimeout(PhoneOtpValidator.OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)

            if (resendToken != null) {
                optionsBuilder.setForceResendingToken(resendToken)
            }
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            Log.e("PhoneAuth", "Failed to initiate verifyPhoneNumber", e)
            onOutcome(PhoneOtpSendOutcome.Error(PhoneOtpValidator.mapPhoneAuthException(e)))
        }
    }

    fun buildCredential(verificationId: String, smsCode: String): PhoneAuthCredential =
        PhoneAuthProvider.getCredential(verificationId, smsCode.trim())

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): Result<String> {
        return try {
            val authResult = Firebase.auth.signInWithCredential(credential).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(IllegalStateException("Authentication succeeded but user session was unavailable."))
            Result.success(uid)
        } catch (e: Exception) {
            Log.w("PhoneAuth", "signInWithPhoneCredential failed: ${e.javaClass.simpleName}")
            Result.failure(IllegalStateException(PhoneOtpValidator.mapPhoneAuthException(e), e))
        }
    }

    /**
     * Links or updates the verified phone number on the currently signed-in FirebaseUser,
     * preserving the exact existing Firebase UID and all Firestore data relationships.
     */
    suspend fun linkOrUpdatePhoneOnCurrentUser(credential: PhoneAuthCredential): Result<String> {
        val currentUser = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You must be signed in before linking a mobile number."))
        return try {
            if (currentUser.phoneNumber.isNullOrBlank()) {
                currentUser.linkWithCredential(credential).await()
            } else {
                currentUser.updatePhoneNumber(credential).await()
            }
            currentUser.reload().await()
            Result.success(currentUser.phoneNumber.orEmpty())
        } catch (e: Exception) {
            Log.w("PhoneAuth", "linkOrUpdatePhoneOnCurrentUser failed: ${e.javaClass.simpleName}")
            Result.failure(IllegalStateException(PhoneOtpValidator.mapPhoneAuthException(e), e))
        }
    }
}
