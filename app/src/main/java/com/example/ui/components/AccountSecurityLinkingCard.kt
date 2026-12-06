package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.FirebasePhoneAuthService
import com.example.data.auth.PhoneOtpSendOutcome
import com.example.data.auth.PhoneOtpValidator
import com.example.data.auth.getCurrentLinkedProviders
import com.example.data.auth.linkGoogleToCurrentUser
import com.example.i18n.appStrings
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch

/**
 * Clean vector-drawn authentic 4-color Google "G" emblem for "Continue with Google" buttons.
 */
@Composable
fun GoogleGIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left-bottom arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -12f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.52f, this.size.height * 0.50f),
            end = Offset(this.size.width - inset * 0.5f, this.size.height * 0.50f),
            strokeWidth = strokeWidth * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Reusable Account Linking & Duplicate Prevention Card for Patient and Nurse profiles.
 * Allows Mobile-registered users to link Google and Google-registered users to link
 * their verified mobile number under the exact same Firebase UID.
 */
@Composable
fun AccountSecurityLinkingCard(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var providerInfo by remember { mutableStateOf(getCurrentLinkedProviders()) }
    var linkingGoogle by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    // Phone linking dialog state
    var showPhoneLinkDialog by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var sendingOtp by remember { mutableStateOf(false) }
    var verifyingOtp by remember { mutableStateOf(false) }
    var phoneLinkError by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("account_security_linking_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Linked Login Methods", "जुड़े हुए लॉगिन माध्यम"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.t(
                            "Link both Mobile OTP and Google to sign in either way with the same profile.",
                            "मोबाइल OTP और Google दोनों जोड़ें ताकि दोनों तरीकों से एक ही प्रोफ़ाइल खुले।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Mobile status row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (providerInfo.hasPhoneProvider) Icons.Default.CheckCircle else Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = if (providerInfo.hasPhoneProvider) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = s.t("Mobile OTP", "मोबाइल OTP"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (providerInfo.hasPhoneProvider) {
                                    PhoneOtpValidator.maskE164Phone(providerInfo.phoneNumber)
                                } else {
                                    s.t("Not linked yet", "अभी जुड़ा नहीं है")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!providerInfo.hasPhoneProvider) {
                        FilledTonalButton(
                            onClick = {
                                phoneLinkError = null
                                verificationId = null
                                otpInput = ""
                                showPhoneLinkDialog = true
                            },
                            shape = AppButtonShape,
                            modifier = Modifier.testTag("link_mobile_button")
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.t("Link Mobile", "मोबाइल जोड़ें"))
                        }
                    }
                }
            }

            // Google status row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (providerInfo.hasGoogleProvider) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            GoogleGIcon(size = 18.dp)
                        }
                        Column {
                            Text(
                                text = s.t("Google Account", "Google खाता"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (providerInfo.hasGoogleProvider) {
                                    providerInfo.email.ifBlank { s.t("Linked", "जुड़ा हुआ") }
                                } else {
                                    s.t("Not linked yet", "अभी जुड़ा नहीं है")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!providerInfo.hasGoogleProvider) {
                        OutlinedButton(
                            onClick = {
                                statusError = null
                                linkingGoogle = true
                                linkGoogleToCurrentUser(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onLinked = { email ->
                                        linkingGoogle = false
                                        providerInfo = getCurrentLinkedProviders()
                                        onMessage(
                                            s.t(
                                                "Google account ($email) linked securely to your profile!",
                                                "Google खाता ($email) आपके प्रोफ़ाइल से सुरक्षित रूप से जुड़ गया!"
                                            )
                                        )
                                    },
                                    onError = { msg ->
                                        linkingGoogle = false
                                        statusError = msg
                                    }
                                )
                            },
                            enabled = !linkingGoogle,
                            shape = AppButtonShape,
                            modifier = Modifier.testTag("link_google_button")
                        ) {
                            if (linkingGoogle) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(s.t("Link Google", "Google जोड़ें"))
                        }
                    }
                }
            }

            if (statusError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    if (showPhoneLinkDialog) {
        AlertDialog(
            onDismissRequest = { if (!sendingOtp && !verifyingOtp) showPhoneLinkDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text(s.t("Link Mobile Number", "मोबाइल नंबर जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.t(
                            "Verify your 10-digit mobile number with OTP to link it to this account. Duplicate accounts are prevented.",
                            "इस खाते से जोड़ने के लिए अपना 10 अंकों का मोबाइल नंबर OTP से सत्यापित करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it.filter(Char::isDigit).take(10)
                            phoneLinkError = null
                        },
                        label = { Text(s.t("10-Digit Mobile (+91)", "10 अंकों का मोबाइल (+91)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        enabled = verificationId == null && !sendingOtp,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth().testTag("link_phone_input")
                    )
                    if (verificationId != null) {
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = {
                                otpInput = it.filter(Char::isDigit).take(6)
                                phoneLinkError = null
                            },
                            label = { Text(s.t("6-Digit OTP", "6 अंकों का OTP")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !verifyingOtp,
                            shape = AppFieldShape,
                            modifier = Modifier.fillMaxWidth().testTag("link_phone_otp_input")
                        )
                    }
                    if (phoneLinkError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = phoneLinkError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (verificationId == null) {
                    Button(
                        onClick = {
                            val e164 = PhoneOtpValidator.toE164IndianPhone(phoneInput)
                            if (e164 == null) {
                                phoneLinkError = s.t("Enter a valid 10-digit Indian mobile number.", "मान्य 10 अंकों का मोबाइल नंबर दर्ज करें।")
                                return@Button
                            }
                            sendingOtp = true
                            phoneLinkError = null
                            FirebasePhoneAuthService.requestOtp(context, e164, resendToken) { outcome ->
                                sendingOtp = false
                                when (outcome) {
                                    is PhoneOtpSendOutcome.CodeSent -> {
                                        verificationId = outcome.verificationId
                                        resendToken = outcome.resendToken
                                    }
                                    is PhoneOtpSendOutcome.AutoVerified -> {
                                        verifyingOtp = true
                                        scope.launch {
                                            val res = FirebasePhoneAuthService.linkOrUpdatePhoneOnCurrentUser(outcome.credential)
                                            verifyingOtp = false
                                            res.onSuccess { linked ->
                                                providerInfo = getCurrentLinkedProviders()
                                                showPhoneLinkDialog = false
                                                onMessage(s.t("Mobile $linked linked securely!", "मोबाइल $linked सुरक्षित रूप से जुड़ गया!"))
                                            }.onFailure { err ->
                                                phoneLinkError = err.message ?: "Failed to link mobile number."
                                            }
                                        }
                                    }
                                    is PhoneOtpSendOutcome.Error -> phoneLinkError = outcome.message
                                }
                            }
                        },
                        enabled = !sendingOtp,
                        shape = AppButtonShape
                    ) {
                        if (sendingOtp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(s.t("Send OTP", "OTP भेजें"))
                    }
                } else {
                    Button(
                        onClick = {
                            if (!PhoneOtpValidator.isValidOtpCode(otpInput)) {
                                phoneLinkError = s.t("Enter the 6-digit OTP.", "6 अंकों का OTP दर्ज करें।")
                                return@Button
                            }
                            verifyingOtp = true
                            phoneLinkError = null
                            val cred = FirebasePhoneAuthService.buildCredential(verificationId!!, otpInput)
                            scope.launch {
                                val res = FirebasePhoneAuthService.linkOrUpdatePhoneOnCurrentUser(cred)
                                verifyingOtp = false
                                res.onSuccess { linked ->
                                    providerInfo = getCurrentLinkedProviders()
                                    showPhoneLinkDialog = false
                                    onMessage(s.t("Mobile $linked linked securely!", "मोबाइल $linked सुरक्षित रूप से जुड़ गया!"))
                                }.onFailure { err ->
                                    phoneLinkError = err.message ?: "Failed to verify and link mobile number."
                                }
                            }
                        },
                        enabled = !verifyingOtp,
                        shape = AppButtonShape
                    ) {
                        if (verifyingOtp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(s.t("Verify & Link", "सत्यापित करें और जोड़ें"))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPhoneLinkDialog = false },
                    enabled = !sendingOtp && !verifyingOtp
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}
