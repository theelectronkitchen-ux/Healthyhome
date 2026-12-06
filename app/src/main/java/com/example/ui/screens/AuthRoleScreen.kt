package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.auth.FirebasePhoneAuthService
import com.example.data.auth.PhoneOtpSendOutcome
import com.example.data.auth.PhoneOtpValidator
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.model.CompanyDefaults
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.BrandMagentaPink
import com.example.ui.theme.BrandRoyalBlue
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class OtpLoginStep {
    ENTER_MOBILE,
    VERIFY_OTP
}

private val AuthNavyTop = Color(0xFF071A38)
private val AuthNavyMid = Color(0xFF0A2754)
private val AuthNavyBottom = Color(0xFF061630)
private val AuthTaglinePink = Color(0xFFF6A5D8)
private val AuthCardTitleInk = Color(0xFF0F1D32)
private val AuthCardSubtitleInk = Color(0xFF56677D)
private val AuthInputBorder = Color(0xFFCBD5E1)
private val AuthInputPlaceholder = Color(0xFF64748B)
private val AuthFooterSurface = Color(0xFF0E2544)
private val AuthFooterBorder = Color(0xFF284D7A)
private val AuthSkyBlue = Color(0xFF5FB8FF)

/**
 * First Screen of the Two-Step Mobile OTP Login Experience:
 *  - Pixel-matched to the uploaded mockup: deep royal navy hero backdrop with faded
 *    healthcare photography, official brand logo, crisp pure-white rounded card,
 *    unified `+91 ⌄ | Enter your mobile number` pill field, vibrant Royal Blue `Get OTP`
 *    gradient pill button, dark translucent Admin Security footer, and edge-to-edge
 *    Pink & Blue bottom waves.
 *  - Step 1A: Mobile Number (+91) -> Get OTP (Firebase Phone Auth)
 *  - Step 1B: 6-digit OTP Verification -> Verify OTP (with Resend timer & Change Number)
 *  - Legacy Google/Admin recovery remains accessible via the unobtrusive recovery dialog.
 */
@Composable
fun AuthRoleScreen(
    currentLanguage: AppLanguage,
    selectedRole: String,
    onSelectRole: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    onOtpAuthSuccess: () -> Unit = onAuthSuccess
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var step by rememberSaveable { mutableStateOf(OtpLoginStep.ENTER_MOBILE) }
    var mobileInput by rememberSaveable { mutableStateOf("") }
    var activeE164Phone by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsRemaining by rememberSaveable { mutableIntStateOf(0) }

    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Unobtrusive recovery dialog for existing Google/Admin accounts migrating to Phone OTP
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var isRecovering by remember { mutableStateOf(false) }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    if (step == OtpLoginStep.VERIFY_OTP) {
        BackHandler(enabled = !isVerifyingOtp) {
            step = OtpLoginStep.ENTER_MOBILE
            otpCode = ""
            errorMessage = null
            infoMessage = null
        }
    } else {
        ConfirmExitBackHandler()
    }

    LaunchedEffect(step, resendSecondsRemaining) {
        if (step == OtpLoginStep.VERIFY_OTP && resendSecondsRemaining > 0) {
            delay(1000L)
            resendSecondsRemaining -= 1
        }
    }

    fun dispatchOtp(isResend: Boolean) {
        if (isSendingOtp || isVerifyingOtp) return
        val e164 = PhoneOtpValidator.toE164IndianPhone(mobileInput)
        if (e164 == null) {
            errorMessage = s.t(
                "Please enter a valid 10-digit Indian mobile number starting with 6–9.",
                "कृपया 6–9 से शुरू होने वाला सही 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।"
            )
            return
        }
        errorMessage = null
        infoMessage = null
        isSendingOtp = true
        activeE164Phone = e164

        FirebasePhoneAuthService.requestOtp(
            context = context,
            e164PhoneNumber = e164,
            resendToken = if (isResend) resendToken else null
        ) { outcome ->
            when (outcome) {
                is PhoneOtpSendOutcome.CodeSent -> {
                    isSendingOtp = false
                    verificationId = outcome.verificationId
                    resendToken = outcome.resendToken
                    resendSecondsRemaining = PhoneOtpValidator.OTP_TIMEOUT_SECONDS.toInt()
                    otpCode = ""
                    step = OtpLoginStep.VERIFY_OTP
                    infoMessage = if (isResend) {
                        s.t("A new 6-digit OTP has been sent via SMS.", "नया 6 अंकों का OTP SMS द्वारा भेजा गया है।")
                    } else {
                        s.t("OTP sent to ${PhoneOtpValidator.maskE164Phone(e164)}.", "${PhoneOtpValidator.maskE164Phone(e164)} पर OTP भेजा गया है।")
                    }
                }
                is PhoneOtpSendOutcome.AutoVerified -> {
                    isSendingOtp = false
                    isVerifyingOtp = true
                    scope.launch {
                        val res = FirebasePhoneAuthService.signInWithPhoneCredential(outcome.credential)
                        isVerifyingOtp = false
                        res.onSuccess {
                            onOtpAuthSuccess()
                        }.onFailure { err ->
                            errorMessage = err.message ?: s.t("Automatic verification failed.", "स्वचालित सत्यापन विफल रहा।")
                        }
                    }
                }
                is PhoneOtpSendOutcome.Error -> {
                    isSendingOtp = false
                    errorMessage = outcome.message
                }
            }
        }
    }

    fun submitOtpVerification() {
        if (isVerifyingOtp || isSendingOtp) return
        val vId = verificationId
        if (vId.isNullOrBlank()) {
            errorMessage = s.t(
                "Verification session expired. Please request a new OTP.",
                "सत्यापन सत्र समाप्त हो गया। कृपया नया OTP मंगाएँ।"
            )
            return
        }
        if (!PhoneOtpValidator.isValidOtpCode(otpCode)) {
            errorMessage = s.t(
                "Please enter the complete 6-digit OTP sent to your mobile.",
                "कृपया अपने मोबाइल पर भेजा गया पूरा 6 अंकों का OTP दर्ज करें।"
            )
            return
        }
        errorMessage = null
        isVerifyingOtp = true
        val credential = FirebasePhoneAuthService.buildCredential(vId, otpCode)
        scope.launch {
            val res = FirebasePhoneAuthService.signInWithPhoneCredential(credential)
            isVerifyingOtp = false
            res.onSuccess {
                otpCode = ""
                onOtpAuthSuccess()
            }.onFailure { err ->
                errorMessage = err.message ?: s.t("Invalid or expired OTP.", "गलत या समाप्त OTP।")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AuthNavyTop, AuthNavyMid, AuthNavyBottom)
                )
            )
    ) {
        // Blended healthcare photography backdrop behind the upper brand section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .align(Alignment.TopCenter)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_care),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.28f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AuthNavyTop.copy(alpha = 0.50f),
                                AuthNavyMid.copy(alpha = 0.72f),
                                AuthNavyMid
                            )
                        )
                    )
            )
        }

        // Scrollable foreground content (padded above the edge-to-edge bottom waves)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Row: Est. Badge Pill + Translucent Royal Blue Language Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF1D3656).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = s.estBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                LanguageTogglePill(
                    currentLanguage = currentLanguage,
                    onToggle = onToggleLanguage,
                    onDarkBackground = true
                )
            }

            Spacer(Modifier.height(2.dp))

            // Official Brand Logo & Centered Welcome Hero
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BrandLogoBadge(
                    size = 94.dp,
                    showBorder = false,
                    modifier = Modifier.testTag("auth_brand_logo")
                )
                Text(
                    text = s.t(
                        "Welcome to\nHealthy Home Healthcare",
                        "हेल्दी होम हेल्थकेयर में\nआपका स्वागत है"
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        lineHeight = 31.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = s.tagline,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = AuthTaglinePink,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(2.dp))

            // Main Pure-White Rounded Card (Step 1A: Mobile Entry <-> Step 1B: 6-Digit OTP)
            AnimatedContent(
                targetState = step,
                label = "otp_step_transition"
            ) { currentStep ->
                when (currentStep) {
                    OtpLoginStep.ENTER_MOBILE -> {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = s.t("Login to Continue", "जारी रखने के लिए लॉगिन करें"),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AuthCardTitleInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = s.t(
                                            "Use your mobile number or Google account",
                                            "अपना मोबाइल नंबर या Google खाता उपयोग करें"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AuthCardSubtitleInk,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(Modifier.height(2.dp))

                                // Unified Pill-Shaped Mobile Input (+91 ⌄ | Enter your mobile number)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(
                                        width = 1.25.dp,
                                        color = if (mobileInput.isNotEmpty()) BrandRoyalBlue else AuthInputBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "+91",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = AuthCardTitleInk
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "India +91",
                                            tint = AuthCardTitleInk.copy(alpha = 0.78f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(26.dp)
                                                .background(AuthInputBorder)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (mobileInput.isEmpty()) {
                                                Text(
                                                    text = s.t(
                                                        "Enter your mobile number",
                                                        "अपना मोबाइल नंबर दर्ज करें"
                                                    ),
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                                    color = AuthInputPlaceholder
                                                )
                                            }
                                            BasicTextField(
                                                value = mobileInput,
                                                onValueChange = { raw ->
                                                    mobileInput = raw.filter { it.isDigit() }.take(10)
                                                    errorMessage = null
                                                },
                                                enabled = !isSendingOtp && !isVerifyingOtp,
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                textStyle = TextStyle(
                                                    color = AuthCardTitleInk,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                cursorBrush = SolidColor(BrandRoyalBlue),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("mobile_number_input")
                                            )
                                        }
                                    }
                                }

                                if (errorMessage != null) {
                                    AuthLightErrorBanner(message = errorMessage!!)
                                }

                                // Vibrant Royal Blue Pill "Get OTP" Button with Paper-Plane Icon
                                Button(
                                    onClick = { dispatchOtp(isResend = false) },
                                    enabled = !isSendingOtp && !isVerifyingOtp && !isGoogleSigningIn,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = Color.White,
                                        disabledContainerColor = Color.Transparent,
                                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("get_otp_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color(0xFF1A96FF),
                                                        Color(0xFF0A7CE0),
                                                        Color(0xFF0568C9)
                                                    )
                                                ),
                                                shape = RoundedCornerShape(50)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            if (isSendingOtp) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    color = Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = s.t("Sending OTP...", "OTP भेजा जा रहा है..."),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = s.t("Get OTP", "OTP प्राप्त करें"),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // OR Divider
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = Color(0xFFE2E8F0)
                                    )
                                    Text(
                                        text = s.t("OR", "या"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AuthCardSubtitleInk
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = Color(0xFFE2E8F0)
                                    )
                                }

                                // Continue with Google Pill Button (Firebase Google Auth)
                                OutlinedButton(
                                    onClick = {
                                        if (isGoogleSigningIn || isSendingOtp || isVerifyingOtp) return@OutlinedButton
                                        errorMessage = null
                                        isGoogleSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isGoogleSigningIn = false
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg ->
                                                isGoogleSigningIn = false
                                                errorMessage = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = { detail ->
                                                isGoogleSigningIn = false
                                                if (!detail.isNullOrBlank()) {
                                                    errorMessage = detail
                                                }
                                            }
                                        )
                                    },
                                    enabled = !isGoogleSigningIn && !isSendingOtp && !isVerifyingOtp,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.25.dp, AuthInputBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White,
                                        contentColor = AuthCardTitleInk
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("continue_with_google_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (isGoogleSigningIn) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = BrandRoyalBlue,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = s.signingIn,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AuthCardTitleInk
                                            )
                                        } else {
                                            GoogleGIcon(modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = s.continueWithGoogle,
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = AuthCardTitleInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OtpLoginStep.VERIFY_OTP -> {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (!isVerifyingOtp) {
                                                step = OtpLoginStep.ENTER_MOBILE
                                                otpCode = ""
                                                errorMessage = null
                                                infoMessage = null
                                            }
                                        },
                                        modifier = Modifier.testTag("change_mobile_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Change mobile number",
                                            tint = AuthCardTitleInk
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.t("Verify Your Mobile Number", "अपना मोबाइल नंबर सत्यापित करें"),
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = AuthCardTitleInk
                                        )
                                        Text(
                                            text = s.t(
                                                "Enter the 6-digit OTP sent to ${PhoneOtpValidator.maskE164Phone(activeE164Phone)}",
                                                "${PhoneOtpValidator.maskE164Phone(activeE164Phone)} पर भेजा गया 6 अंकों का OTP दर्ज करें"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AuthCardSubtitleInk
                                        )
                                    }
                                }

                                // 6-Digit Crisp White OTP Input Boxes
                                SixDigitOtpField(
                                    otpValue = otpCode,
                                    enabled = !isVerifyingOtp,
                                    onValueChange = { next ->
                                        otpCode = next.filter { it.isDigit() }.take(PhoneOtpValidator.OTP_LENGTH)
                                        errorMessage = null
                                    }
                                )

                                if (infoMessage != null && errorMessage == null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFE7F3FF),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = infoMessage!!,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF0656A6),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                if (errorMessage != null) {
                                    AuthLightErrorBanner(message = errorMessage!!)
                                }

                                Button(
                                    onClick = { submitOtpVerification() },
                                    enabled = PhoneOtpValidator.isValidOtpCode(otpCode) && !isVerifyingOtp && !isSendingOtp,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = Color.White,
                                        disabledContainerColor = Color.Transparent,
                                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("verify_otp_button")
                                ) {
                                    val isOtpReady = PhoneOtpValidator.isValidOtpCode(otpCode)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                brush = Brush.horizontalGradient(
                                                    colors = if (isOtpReady) {
                                                        listOf(Color(0xFF1A96FF), BrandMagentaPink)
                                                    } else {
                                                        listOf(
                                                            BrandRoyalBlue.copy(alpha = 0.45f),
                                                            BrandMagentaPink.copy(alpha = 0.45f)
                                                        )
                                                    }
                                                ),
                                                shape = RoundedCornerShape(50)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            if (isVerifyingOtp) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    color = Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = s.t("Verifying OTP...", "OTP सत्यापित हो रहा है..."),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = s.t("Verify OTP", "OTP सत्यापित करें"),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // Resend OTP & Change Mobile Controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            step = OtpLoginStep.ENTER_MOBILE
                                            otpCode = ""
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        enabled = !isVerifyingOtp && !isSendingOtp,
                                        modifier = Modifier.testTag("change_mobile_text_button")
                                    ) {
                                        Text(
                                            text = s.t("Change Number", "नंबर बदलें"),
                                            color = AuthCardSubtitleInk,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    if (resendSecondsRemaining > 0) {
                                        Text(
                                            text = s.t(
                                                "Resend in ${resendSecondsRemaining}s",
                                                "${resendSecondsRemaining} सेकंड में पुनः भेजें"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AuthCardSubtitleInk,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    } else {
                                        TextButton(
                                            onClick = { dispatchOtp(isResend = true) },
                                            enabled = !isSendingOtp && !isVerifyingOtp,
                                            modifier = Modifier.testTag("resend_otp_button")
                                        ) {
                                            Text(
                                                text = if (isSendingOtp) {
                                                    s.t("Resending...", "पुनः भेजा जा रहा है...")
                                                } else {
                                                    s.t("Resend OTP", "OTP पुनः भेजें")
                                                },
                                                color = BrandRoyalBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dark Translucent Admin Security & Official Ranchi HQ Information Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AuthFooterSurface.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, AuthFooterBorder.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = AuthSkyBlue,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = s.adminProtectedNotice,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = "${CompanyDefaults.ADDRESS} • ${CompanyDefaults.PHONE}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                ),
                                color = AuthSkyBlue
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = s.t(
                                "Existing Account / Admin Recovery",
                                "पुराना खाता / एडमिन रिकवरी"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = AuthTaglinePink,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    recoveryError = null
                                    showRecoveryDialog = true
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("account_recovery_link")
                        )
                    }
                }
            }

            // Generous bottom clearance so scrollable content never sits behind the bottom waves
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(86.dp)
            )
        }

        // Signature Edge-to-Edge Pink & Blue Bottom Waves (exact mockup footer)
        BrandBottomWaveOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            waveHeight = 76.dp,
            includeSystemNavInset = true
        )
    }

    // Legacy Account Migration & First-Time Admin Phone Linking Recovery Dialog
    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { if (!isRecovering) showRecoveryDialog = false },
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = s.t("Account Recovery & Phone Linking", "खाता रिकवरी एवं फ़ोन लिंकिंग"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.t(
                            "If you registered earlier using Google or are an authorized Admin linking your OTP mobile number for the first time, recover your existing account below. Your existing UID, role, bookings, and documents are preserved.",
                            "यदि आपने पहले Google से पंजीकरण किया था या आप पहली बार OTP मोबाइल नंबर लिंक करने वाले अधिकृत एडमिन हैं, तो नीचे से अपना मौजूदा खाता रिकवर करें। आपका UID, रोल, बुकिंग और दस्तावेज़ सुरक्षित रहेंगे।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recoveryError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = recoveryError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        recoveryError = null
                        isRecovering = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isRecovering = false
                                showRecoveryDialog = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isRecovering = false
                                recoveryError = msg
                            },
                            scope = scope,
                            onAuthCancelled = { detail ->
                                isRecovering = false
                                if (!detail.isNullOrBlank()) {
                                    recoveryError = detail
                                }
                            }
                        )
                    },
                    enabled = !isRecovering,
                    modifier = Modifier.testTag("recovery_google_button")
                ) {
                    if (isRecovering) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(s.t("Recover Existing Account", "मौजूदा खाता रिकवर करें"))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRecoveryDialog = false },
                    enabled = !isRecovering
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun SixDigitOtpField(
    otpValue: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    BasicTextField(
        value = otpValue,
        onValueChange = onValueChange,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        cursorBrush = SolidColor(BrandMagentaPink),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_code_input"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(PhoneOtpValidator.OTP_LENGTH) { index ->
                    val char = otpValue.getOrNull(index)?.toString().orEmpty()
                    val isFocused = index == otpValue.length
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(
                                width = if (isFocused) 2.dp else 1.2.dp,
                                color = when {
                                    isFocused -> BrandMagentaPink
                                    char.isNotEmpty() -> BrandRoyalBlue
                                    else -> AuthInputBorder
                                },
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                            fontWeight = FontWeight.Bold,
                            color = AuthCardTitleInk,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun AuthLightErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFEF2F2),
        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB91C1C),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
