package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.PhoneOtpValidator
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.BrandRoyalBlue

private val Step2NavyTop = Color(0xFF071A38)
private val Step2NavyMid = Color(0xFF0A2754)
private val Step2NavyBottom = Color(0xFF061630)
private val Step2TaglinePink = Color(0xFFF6A5D8)
private val Step2TitleInk = Color(0xFF0F1D32)
private val Step2SubtitleInk = Color(0xFF56677D)
private val Step2OptionBorder = Color(0xFFE2E8F0)
private val Step2InfoBg = Color(0xFFE7F3FF)
private val Step2InfoInk = Color(0xFF1A3554)

/**
 * Pure authorization evaluator for Screen 2 (Account Type Selection).
 * Enforces strict role isolation:
 *  - A verified Customer cannot gain Nurse permissions by tapping Nurse.
 *  - A verified Nurse cannot gain Customer permissions by tapping Patient.
 *  - Multi-role existing accounts may choose between their assigned roles only.
 *  - Brand-new users without any existing profile may enter Patient or Nurse registration.
 */
object AccountRoleAccessGuard {
    sealed interface RoleDecision {
        data object OpenPatientPortal : RoleDecision
        data object StartPatientRegistration : RoleDecision
        data object OpenNursePortal : RoleDecision
        data object StartNurseRegistration : RoleDecision
        data class Denied(val reason: String) : RoleDecision
    }

    fun evaluateSelection(
        requestedRole: String,
        existingProfileRole: String?,
        registrationComplete: Boolean,
        hasPatientProfile: Boolean,
        hasCaregiverProfile: Boolean
    ): RoleDecision {
        val isExistingPatient = hasPatientProfile || (registrationComplete && existingProfileRole == "PATIENT")
        val isExistingNurse = hasCaregiverProfile || (registrationComplete && existingProfileRole == "NURSE")

        return when (requestedRole) {
            "PATIENT" -> when {
                isExistingPatient -> RoleDecision.OpenPatientPortal
                isExistingNurse -> RoleDecision.Denied(
                    "This mobile number is already registered as a Nurse / Caregiver account. A Nurse account cannot switch to Patient permissions."
                )
                else -> RoleDecision.StartPatientRegistration
            }
            "NURSE" -> when {
                isExistingNurse -> RoleDecision.OpenNursePortal
                isExistingPatient -> RoleDecision.Denied(
                    "This mobile number is already registered as a Patient & Family account. A Customer account cannot switch to Nurse permissions."
                )
                else -> RoleDecision.StartNurseRegistration
            }
            else -> RoleDecision.Denied("Unsupported account type selected.")
        }
    }
}

/**
 * Second Screen of the Two-Step Login Experience (shown after OTP verification for non-Admin users).
 * Pixel-matched to the uploaded mockup: deep royal navy backdrop with blended healthcare photography,
 * official logo, pure-white rounded card containing two crisp white bordered role cards with solid
 * royal blue circular icons, a soft light-blue info box, and edge-to-edge Pink & Blue bottom waves.
 * Admin accounts NEVER see this screen — they route straight to the Admin Dashboard.
 */
@Composable
fun AccountTypeSelectionScreen(
    verifiedPhoneE164: String,
    existingProfileRole: String?,
    registrationComplete: Boolean,
    hasPatientProfile: Boolean,
    hasCaregiverProfile: Boolean,
    nurseVerificationStatus: String?,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSelectPatient: () -> Unit,
    onSelectNurse: () -> Unit,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    var roleError by remember { mutableStateOf<String?>(null) }

    ConfirmExitBackHandler()

    val isExistingPatient = hasPatientProfile || (registrationComplete && existingProfileRole == "PATIENT")
    val isExistingNurse = hasCaregiverProfile || (registrationComplete && existingProfileRole == "NURSE")

    val patientBadge: String? = when {
        isExistingPatient -> s.t("Your Registered Account", "आपका पंजीकृत खाता")
        isExistingNurse -> s.t("Locked (Nurse Account)", "लॉक (नर्स खाता)")
        else -> null
    }
    val nurseBadge: String? = when {
        isExistingNurse && nurseVerificationStatus == "VERIFIED" -> s.t("Verified Nurse Account", "सत्यापित नर्स खाता")
        isExistingNurse -> s.t("Pending Verification", "सत्यापन लंबित")
        isExistingPatient -> s.t("Locked (Patient Account)", "लॉक (मरीज खाता)")
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Step2NavyTop, Step2NavyMid, Step2NavyBottom)
                )
            )
    ) {
        // Blended healthcare photography backdrop behind the upper brand section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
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
                                Step2NavyTop.copy(alpha = 0.50f),
                                Step2NavyMid.copy(alpha = 0.72f),
                                Step2NavyMid
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LanguageTogglePill(
                        currentLanguage = currentLanguage,
                        onToggle = onToggleLanguage,
                        onDarkBackground = true
                    )
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("account_selection_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = s.signOut,
                            tint = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Brand Logo & Welcome Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrandLogoBadge(
                    size = 90.dp,
                    showBorder = false,
                    modifier = Modifier.testTag("step2_brand_logo")
                )
                Text(
                    text = s.t(
                        "Welcome to\nHealthy Home Healthcare",
                        "हेल्दी होम हेल्थकेयर में\nआपका स्वागत है"
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        lineHeight = 30.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = s.tagline,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Step2TaglinePink,
                    textAlign = TextAlign.Center
                )
                if (verifiedPhoneE164.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF103B2C).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = s.t(
                                    "Verified: ${PhoneOtpValidator.maskE164Phone(verifiedPhoneE164)}",
                                    "सत्यापित: ${PhoneOtpValidator.maskE164Phone(verifiedPhoneE164)}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }
                }
            }

            // Main Pure-White Rounded Card holding Account Type Options & Info Banner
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
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = s.t("Choose Your Account Type", "अपना खाता प्रकार चुनें"),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                            fontWeight = FontWeight.Bold,
                            color = Step2TitleInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.t(
                                "Select how you want to use the app",
                                "चुनें कि आप ऐप का उपयोग कैसे करना चाहते हैं"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Step2SubtitleInk,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (roleError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = roleError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB91C1C),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Option 1: Patient & Family
                    AccountTypeWhiteOptionCard(
                        title = s.t("Patient & Family", "मरीज एवं परिवार"),
                        description = s.t(
                            "Book verified nurses, elderly care, physiotherapy & medicine delivery",
                            "सत्यापित नर्स, बुजुर्ग देखभाल, फिजियोथेरेपी और दवा डिलीवरी बुक करें"
                        ),
                        icon = Icons.Default.Favorite,
                        badgeText = patientBadge,
                        isLocked = isExistingNurse && !isExistingPatient,
                        isPrimaryRegistered = isExistingPatient,
                        testTag = "account_type_patient_card",
                        onClick = {
                            when (
                                val decision = AccountRoleAccessGuard.evaluateSelection(
                                    requestedRole = "PATIENT",
                                    existingProfileRole = existingProfileRole,
                                    registrationComplete = registrationComplete,
                                    hasPatientProfile = hasPatientProfile,
                                    hasCaregiverProfile = hasCaregiverProfile
                                )
                            ) {
                                AccountRoleAccessGuard.RoleDecision.OpenPatientPortal,
                                AccountRoleAccessGuard.RoleDecision.StartPatientRegistration -> {
                                    roleError = null
                                    onSelectPatient()
                                }
                                is AccountRoleAccessGuard.RoleDecision.Denied -> {
                                    roleError = decision.reason
                                }
                                else -> Unit
                            }
                        }
                    )

                    // Option 2: Nurse / Caregiver
                    AccountTypeWhiteOptionCard(
                        title = s.t("Nurse / Caregiver", "नर्स / केयरगिवर"),
                        description = s.t(
                            "Register as ANM, GNM, B.Sc Nursing, Attendant, Physiotherapist or GDS",
                            "ANM, GNM, B.Sc नर्सिंग, अटेंडेंट, फिजियोथेरेपिस्ट या GDS के रूप में पंजीकरण करें"
                        ),
                        icon = Icons.Default.MedicalServices,
                        badgeText = nurseBadge,
                        isLocked = isExistingPatient && !isExistingNurse,
                        isPrimaryRegistered = isExistingNurse,
                        testTag = "account_type_nurse_card",
                        onClick = {
                            when (
                                val decision = AccountRoleAccessGuard.evaluateSelection(
                                    requestedRole = "NURSE",
                                    existingProfileRole = existingProfileRole,
                                    registrationComplete = registrationComplete,
                                    hasPatientProfile = hasPatientProfile,
                                    hasCaregiverProfile = hasCaregiverProfile
                                )
                            ) {
                                AccountRoleAccessGuard.RoleDecision.OpenNursePortal,
                                AccountRoleAccessGuard.RoleDecision.StartNurseRegistration -> {
                                    roleError = null
                                    onSelectNurse()
                                }
                                is AccountRoleAccessGuard.RoleDecision.Denied -> {
                                    roleError = decision.reason
                                }
                                else -> Unit
                            }
                        }
                    )

                    // Soft Light-Blue Info Box inside the white card (matching mockup)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Step2InfoBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = BrandRoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (!isExistingPatient && !isExistingNurse) {
                                    s.t(
                                        "Choose your account type to get started. Already registered earlier with Google? Sign out and use Account Recovery.",
                                        "शुरू करने के लिए अपना खाता प्रकार चुनें। पहले Google से पंजीकृत थे? साइन आउट करके खाता रिकवरी का उपयोग करें।"
                                    )
                                } else {
                                    s.t(
                                        "Your verified mobile number is securely linked to your existing Healthy Home Healthcare account.",
                                        "आपका सत्यापित मोबाइल नंबर आपके मौजूदा Healthy Home Healthcare खाते से सुरक्षित रूप से जुड़ा है।"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = Step2InfoInk
                            )
                        }
                    }
                }
            }

            // Clearance above the edge-to-edge bottom waves
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(86.dp)
            )
        }

        // Signature Edge-to-Edge Pink & Blue Bottom Waves
        BrandBottomWaveOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            waveHeight = 76.dp,
            includeSystemNavInset = true
        )
    }
}

@Composable
private fun AccountTypeWhiteOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    badgeText: String?,
    isLocked: Boolean,
    isPrimaryRegistered: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLocked) Color(0xFFF8FAFC) else Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isLocked) 0.dp else 2.dp
        ),
        border = BorderStroke(
            width = if (isPrimaryRegistered && !isLocked) 1.8.dp else 1.dp,
            color = when {
                isLocked -> Step2OptionBorder
                isPrimaryRegistered -> BrandRoyalBlue
                else -> Step2OptionBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (isLocked) {
                            Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFF289EFF), Color(0xFF0A7AE0)))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Default.Lock else icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isLocked) Color(0xFFE2E8F0) else Color(0xFFDCEEFF)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLocked) Color(0xFF475569) else Color(0xFF055494),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isLocked) Color(0xFF64748B) else Step2TitleInk
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = Step2SubtitleInk
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isLocked) Color(0xFF94A3B8) else Step2TitleInk,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
