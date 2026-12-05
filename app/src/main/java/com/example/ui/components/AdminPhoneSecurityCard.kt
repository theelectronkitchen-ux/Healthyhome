package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.auth.FirebasePhoneAuthService
import com.example.data.auth.PhoneOtpSendOutcome
import com.example.data.auth.PhoneOtpValidator
import com.example.data.model.CompanyDefaults
import com.example.i18n.appStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Authorized Admin-only OTP Phone Linking & Rotation card inside Admin Settings.
 * - Displays configured and linked Admin phone numbers in masked format.
 * - Preserves the existing Admin Firebase UID via Firebase `linkWithCredential` / `updatePhoneNumber`.
 * - Enforces live Firebase Phone OTP verification with a resend countdown timer to prevent
 *   duplicate OTP requests.
 * - Invokes [onPhoneVerifiedAndLinked] strictly after Firebase verification & linking succeed,
 *   passing the verified E.164 phone number. Never grants Admin privileges on its own.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPhoneSecurityCard(
    configuredAdminPhoneE164: String,
    isBusy: Boolean,
    onPhoneVerifiedAndLinked: (String) -> Unit
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()

    val currentAuthUser = remember { runCatching { Firebase.auth.currentUser }.getOrNull() }
    var linkedAuthPhone by remember { mutableStateOf(currentAuthUser?.phoneNumber.orEmpty()) }

    val resolvedConfiguredPhone = remember(configuredAdminPhoneE164) {
        configuredAdminPhoneE164.ifBlank { CompanyDefaults.INITIAL_TESTING_ADMIN_PHONE_E164 }
    }
    val initialTenDigits = remember(resolvedConfiguredPhone) {
        PhoneOtpValidator.normalizeTenDigitIndianMobile(resolvedConfiguredPhone)
    }

    var phoneInput by rememberSaveable(initialTenDigits) { mutableStateOf(initialTenDigits) }
    var activeE164Phone by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsRemaining by rememberSaveable { mutableIntStateOf(0) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var sendingOtp by remember { mutableStateOf(false) }
    var verifyingOtp by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(verificationId, resendSecondsRemaining) {
        if (verificationId != null && resendSecondsRemaining > 0) {
            delay(1000L)
            resendSecondsRemaining -= 1
        }
    }

    fun completePhoneLinking(e164: String, credential: PhoneAuthCredential) {
        if (verifyingOtp || isBusy) return
        verifyingOtp = true
        errorMessage = null
        scope.launch {
            val linkRes = FirebasePhoneAuthService.linkOrUpdatePhoneOnCurrentUser(credential)
            verifyingOtp = false
            linkRes.onSuccess { updatedPhone ->
                val resolved = updatedPhone.ifBlank { e164 }
                linkedAuthPhone = resolved
                verificationId = null
                resendToken = null
                resendSecondsRemaining = 0
                otpCode = ""
                statusMessage = s.t(
                    "Admin OTP number verified & linked (${PhoneOtpValidator.maskE164Phone(resolved)}). You can now log in directly with Mobile OTP.",
                    "एडमिन OTP नंबर सत्यापित और लिंक हो गया (${PhoneOtpValidator.maskE164Phone(resolved)})। अब आप सीधे मोबाइल OTP से लॉगिन कर सकते हैं।"
                )
                onPhoneVerifiedAndLinked(resolved)
            }.onFailure { err ->
                errorMessage = err.message ?: s.t(
                    "Failed to link Admin phone number.",
                    "एडमिन फ़ोन नंबर लिंक नहीं हो सका।"
                )
            }
        }
    }

    fun requestVerificationOtp(isResend: Boolean) {
        if (sendingOtp || verifyingOtp || isBusy) return
        if (isResend && resendSecondsRemaining > 0) return

        val e164 = PhoneOtpValidator.toE164IndianPhone(phoneInput)
        if (e164 == null) {
            errorMessage = s.t(
                "Enter a valid 10-digit Indian mobile number.",
                "सही 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।"
            )
            return
        }

        errorMessage = null
        statusMessage = null
        sendingOtp = true
        activeE164Phone = e164

        FirebasePhoneAuthService.requestOtp(
            context = context,
            e164PhoneNumber = e164,
            resendToken = if (isResend) resendToken else null
        ) { outcome ->
            when (outcome) {
                is PhoneOtpSendOutcome.CodeSent -> {
                    sendingOtp = false
                    verificationId = outcome.verificationId
                    resendToken = outcome.resendToken
                    resendSecondsRemaining = PhoneOtpValidator.OTP_TIMEOUT_SECONDS.toInt()
                    otpCode = ""
                    statusMessage = s.t(
                        "OTP sent to ${PhoneOtpValidator.maskE164Phone(e164)}. Enter the 6-digit code below to verify & link.",
                        "${PhoneOtpValidator.maskE164Phone(e164)} पर OTP भेजा गया। सत्यापित व लिंक करने के लिए नीचे 6 अंकों का कोड दर्ज करें।"
                    )
                }
                is PhoneOtpSendOutcome.AutoVerified -> {
                    sendingOtp = false
                    completePhoneLinking(e164, outcome.credential)
                }
                is PhoneOtpSendOutcome.Error -> {
                    sendingOtp = false
                    errorMessage = outcome.message
                }
            }
        }
    }

    ElevatedCard(
        shape = AppCardShape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_phone_security_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Admin Mobile OTP Access & Linking", "एडमिन मोबाइल OTP एक्सेस एवं लिंकिंग"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.t(
                            "Link or rotate the authorized Admin OTP number while preserving this Admin UID",
                            "इस एडमिन UID को सुरक्षित रखते हुए अधिकृत एडमिन OTP नंबर लिंक या बदलें"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val maskedLinked = if (linkedAuthPhone.isNotBlank()) {
                        PhoneOtpValidator.maskE164Phone(linkedAuthPhone)
                    } else {
                        s.t(
                            "Not linked yet (complete 1-time OTP link below)",
                            "अभी लिंक नहीं है (नीचे 1-बार OTP लिंक पूरा करें)"
                        )
                    }
                    val maskedConfigured = PhoneOtpValidator.maskE164Phone(resolvedConfiguredPhone)
                    Text(
                        text = s.t(
                            "Linked Auth Phone: $maskedLinked",
                            "लिंक किया गया Auth फ़ोन: $maskedLinked"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = s.t(
                            "Configured Admin Number: $maskedConfigured",
                            "कॉन्फ़िगर किया गया एडमिन नंबर: $maskedConfigured"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val testTen = PhoneOtpValidator.normalizeTenDigitIndianMobile(CompanyDefaults.INITIAL_TESTING_ADMIN_PHONE_E164)
                val officialTen = PhoneOtpValidator.normalizeTenDigitIndianMobile(CompanyDefaults.OFFICIAL_ADMIN_PHONE_E164)
                FilterChip(
                    selected = phoneInput == testTen,
                    enabled = !sendingOtp && !verifyingOtp && !isBusy,
                    onClick = {
                        phoneInput = testTen
                        verificationId = null
                        resendToken = null
                        resendSecondsRemaining = 0
                        otpCode = ""
                        errorMessage = null
                        statusMessage = null
                    },
                    label = {
                        Text(
                            "Testing: ${PhoneOtpValidator.maskE164Phone(CompanyDefaults.INITIAL_TESTING_ADMIN_PHONE_E164)}"
                        )
                    }
                )
                FilterChip(
                    selected = phoneInput == officialTen,
                    enabled = !sendingOtp && !verifyingOtp && !isBusy,
                    onClick = {
                        phoneInput = officialTen
                        verificationId = null
                        resendToken = null
                        resendSecondsRemaining = 0
                        otpCode = ""
                        errorMessage = null
                        statusMessage = null
                    },
                    label = {
                        Text(
                            "Official: ${PhoneOtpValidator.maskE164Phone(CompanyDefaults.OFFICIAL_ADMIN_PHONE_E164)}"
                        )
                    }
                )
            }

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { raw ->
                    val next = raw.filter { it.isDigit() }.take(10)
                    if (next != phoneInput) {
                        phoneInput = next
                        verificationId = null
                        resendToken = null
                        resendSecondsRemaining = 0
                        otpCode = ""
                        errorMessage = null
                    }
                },
                label = { Text(s.t("Admin Mobile Number (+91)", "एडमिन मोबाइल नंबर (+91)")) },
                prefix = { Text("+91 ") },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                singleLine = true,
                enabled = !sendingOtp && !verifyingOtp && !isBusy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = AppFieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_otp_phone_input")
            )

            if (verificationId != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = {
                        otpCode = it.filter { c -> c.isDigit() }.take(PhoneOtpValidator.OTP_LENGTH)
                        errorMessage = null
                    },
                    label = { Text(s.t("Enter 6-Digit Verification OTP", "6 अंकों का सत्यापन OTP दर्ज करें")) },
                    singleLine = true,
                    enabled = !verifyingOtp && !isBusy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = AppFieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_link_otp_input")
                )
            }

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            val isResendCoolingDown = verificationId != null && resendSecondsRemaining > 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { requestVerificationOtp(isResend = verificationId != null) },
                    enabled = PhoneOtpValidator.isValidIndianMobile(phoneInput) &&
                        !sendingOtp &&
                        !verifyingOtp &&
                        !isBusy &&
                        !isResendCoolingDown,
                    shape = AppButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_send_link_otp_button")
                ) {
                    if (sendingOtp) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(s.t("Sending...", "भेजा जा रहा..."))
                    } else if (isResendCoolingDown) {
                        Text(s.t("Resend (${resendSecondsRemaining}s)", "पुनः (${resendSecondsRemaining}s)"))
                    } else {
                        Text(
                            if (verificationId == null) s.t("Send OTP", "OTP भेजें")
                            else s.t("Resend OTP", "पुनः भेजें")
                        )
                    }
                }

                if (verificationId != null) {
                    Button(
                        onClick = {
                            val e164 = activeE164Phone.ifBlank {
                                PhoneOtpValidator.toE164IndianPhone(phoneInput).orEmpty()
                            }
                            if (e164.isBlank()) {
                                errorMessage = s.t(
                                    "Enter a valid 10-digit Indian mobile number.",
                                    "सही 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।"
                                )
                                return@Button
                            }
                            if (!PhoneOtpValidator.isValidOtpCode(otpCode)) {
                                errorMessage = s.t("Enter all 6 OTP digits.", "सभी 6 OTP अंक दर्ज करें।")
                                return@Button
                            }
                            val vId = verificationId ?: return@Button
                            val cred = FirebasePhoneAuthService.buildCredential(vId, otpCode)
                            completePhoneLinking(e164, cred)
                        },
                        enabled = PhoneOtpValidator.isValidOtpCode(otpCode) && !verifyingOtp && !sendingOtp && !isBusy,
                        shape = AppButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_verify_link_otp_button")
                    ) {
                        if (verifyingOtp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(s.t("Verify & Link", "सत्यापित व लिंक"))
                    }
                }
            }
        }
    }
}
