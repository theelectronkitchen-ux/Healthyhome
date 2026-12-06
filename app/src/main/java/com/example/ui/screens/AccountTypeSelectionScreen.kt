package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.BrandMagentaPink
import com.example.ui.theme.BrandRoyalBlue

private val Step2NavyTop = Color(0xFF071A38)
private val Step2NavyMid = Color(0xFF0A2754)
private val Step2NavyBottom = Color(0xFF061630)
private val Step2TaglinePink = Color(0xFFF6A5D8)
private val Step2TitleInk = Color(0xFF0F1D32)
private val Step2SubtitleInk = Color(0xFF475569)

// Tile palettes matching the reference screenshot
private val PatientPinkStart = Color(0xFFFFEFF7)
private val PatientPinkEnd = Color(0xFFFFE1F0)
private val PatientPinkBorder = Color(0xFFF8B4D9)
private val NurseBlueStart = Color(0xFFEAF6FF)
private val NurseBlueEnd = Color(0xFFD6EEFF)
private val NurseBlueBorder = Color(0xFF93C5FD)

/**
 * Pure authorization evaluator for Screen 2 (Choose Your Role).
 * Enforces strict role isolation:
 *  - A verified Customer cannot gain Nurse permissions by tapping Nurse.
 *  - A verified Nurse cannot gain Customer permissions by tapping Patient.
 *  - Brand-new users without any existing profile may enter Patient or Nurse registration.
 *  - Admin privileges are NEVER granted from this screen.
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
                    "This account is already registered as a Nurse / Caregiver account. A Nurse account cannot switch to Patient permissions."
                )
                else -> RoleDecision.StartPatientRegistration
            }
            "NURSE" -> when {
                isExistingNurse -> RoleDecision.OpenNursePortal
                isExistingPatient -> RoleDecision.Denied(
                    "This account is already registered as a Patient & Family account. A Patient account cannot switch to Nurse permissions."
                )
                else -> RoleDecision.StartNurseRegistration
            }
            else -> RoleDecision.Denied("Unsupported account type selected.")
        }
    }
}

/**
 * Redesigned "Choose Your Role" screen matching the supplied visual design:
 *  - Pink "I'm a Patient" tile with healthcare portrait illustration, icon, short description & right chevron
 *  - Blue "I'm a Nurse" tile with caregiver portrait illustration, icon, short description & right chevron
 *  - Separate "Are you an Admin? / Admin Login" option below the tiles (protected by strict Admin verification)
 */
@Composable
fun AccountTypeSelectionScreen(
    verifiedPhoneE164: String,
    verifiedEmail: String = "",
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
    var showAdminLoginDialog by remember { mutableStateOf(false) }

    ConfirmExitBackHandler()

    val isExistingPatient = hasPatientProfile || (registrationComplete && existingProfileRole == "PATIENT")
    val isExistingNurse = hasCaregiverProfile || (registrationComplete && existingProfileRole == "NURSE")

    val patientBadge: String? = when {
        isExistingPatient -> s.t("Your Registered Account", "आपका पंजीकृत खाता")
        isExistingNurse -> s.t("Locked (Nurse Account)", "लॉक (नर्स खाता)")
        else -> null
    }
    val nurseBadge: String? = when {
        isExistingNurse && nurseVerificationStatus == "VERIFIED" -> s.t("Verified Nurse", "सत्यापित नर्स")
        isExistingNurse -> s.t("Pending Verification", "सत्यापन लंबित")
        isExistingPatient -> s.t("Locked (Patient Account)", "लॉक (मरीज खाता)")
        else -> null
    }

    val identityBadgeLabel = when {
        verifiedPhoneE164.isNotBlank() -> s.t(
            "Verified: ${PhoneOtpValidator.maskE164Phone(verifiedPhoneE164)}",
            "सत्यापित: ${PhoneOtpValidator.maskE164Phone(verifiedPhoneE164)}"
        )
        verifiedEmail.isNotBlank() -> s.t(
            "Google: $verifiedEmail",
            "Google: $verifiedEmail"
        )
        else -> ""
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
        // Blended healthcare photography backdrop behind the upper brand hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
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
                                Step2NavyTop.copy(alpha = 0.48f),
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
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Row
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
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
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
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                BrandLogoBadge(
                    size = 86.dp,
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
                        lineHeight = 29.sp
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
                if (identityBadgeLabel.isNotBlank()) {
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
                                text = identityBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }
                }
            }

            // Main Pure-White Rounded Card matching Choose Your Role mockup
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = s.t("Choose Your Role", "अपनी भूमिका चुनें"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Step2TitleInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.t(
                                "Tell us how you want to use the app",
                                "बताएँ कि आप ऐप का उपयोग कैसे करना चाहते हैं"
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

                    // Tile 1: Pink Patient Tile
                    IllustratedRoleTile(
                        title = s.t("I'm a Patient", "मैं एक मरीज हूँ"),
                        description = s.t(
                            "Book home care services, manage appointments and track care.",
                            "होम केयर सेवाएँ बुक करें, अपॉइंटमेंट प्रबंधित करें और देखभाल ट्रैक करें।"
                        ),
                        imageRes = R.drawable.img_role_patient,
                        icon = Icons.Default.Groups,
                        iconTint = Color(0xFF0A7CE0),
                        gradientStart = PatientPinkStart,
                        gradientEnd = PatientPinkEnd,
                        borderColor = if (isExistingPatient) BrandMagentaPink else PatientPinkBorder,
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

                    // Tile 2: Blue Nurse Tile
                    IllustratedRoleTile(
                        title = s.t("I'm a Nurse", "मैं एक नर्स हूँ"),
                        description = s.t(
                            "Register as a caregiver, accept assignments and manage your schedule.",
                            "केयरगिवर के रूप में पंजीकरण करें, ड्यूटी स्वीकार करें और शेड्यूल संभालें।"
                        ),
                        imageRes = R.drawable.img_role_nurse,
                        icon = Icons.Default.MedicalServices,
                        iconTint = Color(0xFF0A7CE0),
                        gradientStart = NurseBlueStart,
                        gradientEnd = NurseBlueEnd,
                        borderColor = if (isExistingNurse) BrandRoyalBlue else NurseBlueBorder,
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

                    // Subtle Divider + Separate Admin Login Option below the tiles
                    HorizontalDivider(
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = s.t("Are you an Admin?", "क्या आप एडमिन हैं?"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Step2TitleInk
                        )
                        Text(
                            text = s.t("Admin Login", "एडमिन लॉगिन"),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = BrandRoyalBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAdminLoginDialog = true }
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("choose_role_admin_login_button")
                        )
                    }
                }
            }

            // Clearance above edge-to-edge Pink & Blue bottom waves
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(84.dp)
            )
        }

        BrandBottomWaveOverlay(
            modifier = Modifier.align(Alignment.BottomCenter),
            waveHeight = 74.dp,
            includeSystemNavInset = true
        )
    }

    if (showAdminLoginDialog) {
        AlertDialog(
            onDismissRequest = { showAdminLoginDialog = false },
            shape = RoundedCornerShape(22.dp),
            icon = {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = BrandRoyalBlue
                )
            },
            title = {
                Text(
                    text = s.t("Authorized Admin Login", "अधिकृत एडमिन लॉगिन"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.t(
                            "Admin access is strictly protected and verified by Firebase authorization. Regular Mobile or Google accounts are never automatically granted Admin access.",
                            "एडमिन एक्सेस पूरी तरह सुरक्षित है और Firebase प्राधिकरण से सत्यापित होता है। किसी भी सामान्य मोबाइल या Google खाते को अपने आप एडमिन एक्सेस नहीं मिलता।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = s.t(
                            "To enter the Admin Portal, sign out and log in using your authorized Admin Mobile OTP or authorized Admin Google account.",
                            "एडमिन पोर्टल खोलने के लिए साइन आउट करें और अपने अधिकृत एडमिन मोबाइल OTP या अधिकृत एडमिन Google खाते से लॉगिन करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdminLoginDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_switch_admin_login_button")
                ) {
                    Text(s.t("Switch to Admin Login", "एडमिन लॉगिन पर जाएं"))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAdminLoginDialog = false }) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun IllustratedRoleTile(
    title: String,
    description: String,
    imageRes: Int,
    icon: ImageVector,
    iconTint: Color,
    gradientStart: Color,
    gradientEnd: Color,
    borderColor: Color,
    badgeText: String?,
    isLocked: Boolean,
    isPrimaryRegistered: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLocked) 0.dp else 2.dp),
        border = BorderStroke(
            width = if (isPrimaryRegistered && !isLocked) 2.dp else 1.2.dp,
            color = if (isLocked) Color(0xFFE2E8F0) else borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (isLocked) {
                        Brush.horizontalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9)))
                    } else {
                        Brush.horizontalGradient(listOf(gradientStart, gradientEnd))
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(102.dp)
                        .height(106.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.65f))
                ) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isLocked) 0.45f else 1f)
                    )
                    if (isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isLocked) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLocked) Color(0xFF475569) else Color(0xFF0A4A8A),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Default.Lock else icon,
                            contentDescription = null,
                            tint = if (isLocked) Color(0xFF64748B) else iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLocked) Color(0xFF64748B) else Step2TitleInk
                        )
                    }

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = if (isLocked) Color(0xFF64748B) else Color(0xFF334155)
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
}
