package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CaregiverProfile
import com.example.data.model.HealthcareCatalog
import com.example.data.model.PatientProfile
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ValidationUtils
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppFieldShape
import com.example.ui.components.DropdownField
import com.example.ui.components.DropdownWithOtherField
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HealthyHomeThemeTokens

data class AdminMessageTarget(
    val name: String,
    val code: String,
    val mobile: String,
    val photoUrl: String,
    val isNurse: Boolean
)

data class AdminLifecyclePendingAction(
    val patient: PatientProfile? = null,
    val nurse: CaregiverProfile? = null,
    val targetStatus: String
) {
    val isNurse: Boolean get() = nurse != null
    val displayName: String get() = nurse?.fullName ?: patient?.fullName.orEmpty()
    val displayCode: String get() = nurse?.nurseCode ?: patient?.patientCode.orEmpty()
}

/**
 * Long-press and menu action dialog for Admin Profile Management (Patient & Nurse).
 * Offers Edit Profile, Message (UI entry point), Suspend/Unsuspend, Archive/Reactivate, and Soft Delete.
 */
@Composable
fun AdminProfileActionDialog(
    name: String,
    code: String,
    mobile: String,
    photoUrl: String,
    accountStatus: String,
    isNurse: Boolean,
    onDismiss: () -> Unit,
    onViewPhoto: () -> Unit,
    onEditProfile: () -> Unit,
    onMessage: () -> Unit,
    onToggleSuspend: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteOrRestore: () -> Unit
) {
    val s = appStrings()
    val isSuspended = accountStatus == ProfileAccountStatus.SUSPENDED
    val isArchived = accountStatus == ProfileAccountStatus.ARCHIVED
    val isDeleted = accountStatus == ProfileAccountStatus.DELETED

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoUrl = photoUrl,
                    name = name,
                    isNurse = isNurse,
                    size = 52.dp,
                    onClick = onViewPhoto
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$code • $mobile",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusBadge(accountStatus)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProfileActionRow(
                    icon = Icons.Default.Edit,
                    title = s.t("Edit Profile", "प्रोफ़ाइल संपादित करें"),
                    subtitle = s.t("Update name, mobile, address & profile fields", "नाम, मोबाइल, पता व विवरण अपडेट करें"),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onEditProfile,
                    testTag = "admin_action_edit_profile"
                )
                ProfileActionRow(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    title = s.t("Message", "संदेश भेजें"),
                    subtitle = s.t("Internal Messenger entry point & quick call", "आंतरिक संदेश एंट्री व त्वरित कॉल"),
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onMessage,
                    testTag = "admin_action_message"
                )
                if (!isDeleted) {
                    ProfileActionRow(
                        icon = if (isSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                        title = if (isSuspended) s.t("Unsuspend Account", "निलंबन हटाएँ (Unsuspend)")
                        else s.t("Suspend Account", "खाता निलंबित करें (Suspend)"),
                        subtitle = if (isSuspended) s.t("Restore normal app access for this user", "उपयोगकर्ता की ऐप पहुँच बहाल करें")
                        else s.t("Block restricted app access until reactivated", "पुनः सक्रिय करने तक ऐप पहुँच रोकें"),
                        tint = if (isSuspended) MaterialTheme.colorScheme.primary else HealthyHomeThemeTokens.colors.warningAccent,
                        onClick = onToggleSuspend,
                        testTag = "admin_action_toggle_suspend"
                    )
                    ProfileActionRow(
                        icon = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                        title = if (isArchived) s.t("Reactivate Profile", "प्रोफ़ाइल पुनः सक्रिय करें")
                        else s.t("Archive Profile", "प्रोफ़ाइल आर्काइव करें"),
                        subtitle = if (isArchived) s.t("Return profile to normal active lists", "सामान्य सक्रिय सूची में वापस लाएँ")
                        else s.t("Move out of active lists; viewable in Archived", "सक्रिय सूची से हटाकर आर्काइव में रखें"),
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = onToggleArchive,
                        testTag = "admin_action_toggle_archive"
                    )
                }
                ProfileActionRow(
                    icon = if (isDeleted) Icons.Default.Restore else Icons.Default.DeleteOutline,
                    title = if (isDeleted) s.t("Restore Deleted Profile", "हटाई गई प्रोफ़ाइल बहाल करें")
                    else s.t("Delete Profile (Soft Delete)", "प्रोफ़ाइल हटाएँ (Soft Delete)"),
                    subtitle = if (isDeleted) s.t("Reactivate profile back to Active status", "प्रोफ़ाइल को पुनः सक्रिय करें")
                    else s.t("Remove from active lists; keeps all bookings, payments & logs", "सक्रिय सूची से हटाएँ; सभी बुकिंग, भुगतान व लॉग सुरक्षित रहेंगे"),
                    tint = if (isDeleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    onClick = onDeleteOrRestore,
                    testTag = "admin_action_delete_profile"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
            }
        }
    )
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tint.copy(alpha = 0.14f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Confirmation modal with reason input for Suspend, Unsuspend, Archive, Reactivate, and Soft Delete.
 */
@Composable
fun AdminLifecycleConfirmDialog(
    action: AdminLifecyclePendingAction,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val s = appStrings()
    var reason by remember(action) { mutableStateOf("") }

    val roleWord = if (action.isNurse) s.t("Nurse", "नर्स") else s.t("Patient", "मरीज")
    val isDestructive = action.targetStatus in setOf(ProfileAccountStatus.SUSPENDED, ProfileAccountStatus.DELETED)

    val title = when (action.targetStatus) {
        ProfileAccountStatus.SUSPENDED -> s.t("Suspend $roleWord Profile?", "$roleWord प्रोफ़ाइल निलंबित करें?")
        ProfileAccountStatus.ARCHIVED -> s.t("Archive $roleWord Profile?", "$roleWord प्रोफ़ाइल आर्काइव करें?")
        ProfileAccountStatus.DELETED -> s.t("Delete $roleWord Profile?", "$roleWord प्रोफ़ाइल हटाएँ?")
        else -> s.t("Reactivate $roleWord Profile?", "$roleWord प्रोफ़ाइल पुनः सक्रिय करें?")
    }

    val description = when (action.targetStatus) {
        ProfileAccountStatus.SUSPENDED -> s.t(
            "${action.displayName} (${action.displayCode}) will be marked SUSPENDED and immediately blocked from restricted app functionality until an Admin unsuspends the account.",
            "${action.displayName} (${action.displayCode}) को SUSPENDED चिह्नित किया जाएगा और पुनः सक्रिय करने तक ऐप पहुँच बंद रहेगी।"
        )
        ProfileAccountStatus.ARCHIVED -> s.t(
            "${action.displayName} (${action.displayCode}) will be moved out of normal active lists into the Archived view. You can reactivate this profile anytime.",
            "${action.displayName} (${action.displayCode}) को सामान्य सक्रिय सूची से हटाकर आर्काइव में रखा जाएगा। आप कभी भी पुनः सक्रिय कर सकते हैं।"
        )
        ProfileAccountStatus.DELETED -> s.t(
            "${action.displayName} (${action.displayCode}) will be soft-deleted and removed from active lists.",
            "${action.displayName} (${action.displayCode}) को सक्रिय सूची से हटा दिया जाएगा (Soft Delete)।"
        )
        else -> s.t(
            "${action.displayName} (${action.displayCode}) will be restored to ACTIVE status with normal app access.",
            "${action.displayName} (${action.displayCode}) को सामान्य पहुँच के साथ पुनः ACTIVE किया जाएगा।"
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)

                if (action.targetStatus == ProfileAccountStatus.DELETED) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.t(
                                    "Data Retention Guaranteed: All historical bookings, invoices/payment records, documents, medicine orders, complaints, and audit logs will remain preserved.",
                                    "डेटा सुरक्षा गारंटी: सभी पुराने बुकिंग, भुगतान रिकॉर्ड, दस्तावेज़, दवा ऑर्डर, शिकायतें और ऑडिट लॉग सुरक्षित रहेंगे।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(350) },
                    label = {
                        Text(
                            if (isDestructive) s.t("Reason / Remarks (Recorded in Audit Log)", "कारण / टिप्पणी (ऑडिट लॉग में दर्ज)")
                            else s.t("Remarks (Optional)", "टिप्पणी (वैकल्पिक)")
                        )
                    },
                    minLines = 2,
                    shape = AppFieldShape,
                    modifier = Modifier.fillMaxWidth().testTag("admin_lifecycle_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = !isBusy,
                shape = AppButtonShape,
                colors = if (action.targetStatus == ProfileAccountStatus.DELETED) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("admin_lifecycle_confirm_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    when (action.targetStatus) {
                        ProfileAccountStatus.SUSPENDED -> s.t("Confirm Suspend", "निलंबित करें")
                        ProfileAccountStatus.ARCHIVED -> s.t("Confirm Archive", "आर्काइव करें")
                        ProfileAccountStatus.DELETED -> s.t("Confirm Delete", "हटाएँ")
                        else -> s.t("Confirm Reactivate", "पुनः सक्रिय करें")
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(s.cancel)
            }
        }
    )
}

/**
 * Admin Edit Patient Profile Dialog with input validation and Firestore persistence.
 */
@Composable
fun AdminEditPatientDialog(
    patient: PatientProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        age: Int,
        gender: String,
        mobile: String,
        alternateMobile: String,
        completeAddress: String,
        city: String,
        district: String,
        state: String,
        pinCode: String,
        serviceRequired: String,
        medicalCondition: String,
        shiftPreference: String,
        additionalInstructions: String
    ) -> Unit
) {
    val s = appStrings()
    var fullName by remember(patient.id) { mutableStateOf(patient.fullName) }
    var ageText by remember(patient.id) { mutableStateOf(patient.age.toString()) }
    var gender by remember(patient.id) { mutableStateOf(patient.gender.ifBlank { "MALE" }) }
    var mobile by remember(patient.id) { mutableStateOf(patient.mobile) }
    var altMobile by remember(patient.id) { mutableStateOf(patient.alternateMobile) }
    var address by remember(patient.id) { mutableStateOf(patient.completeAddress) }
    var state by remember(patient.id) { mutableStateOf(patient.state.ifBlank { "Jharkhand" }) }
    var district by remember(patient.id) { mutableStateOf(patient.district.ifBlank { "Ranchi" }) }
    var city by remember(patient.id) { mutableStateOf(patient.city.ifBlank { "Ranchi" }) }
    var pinCode by remember(patient.id) { mutableStateOf(patient.pinCode) }
    var serviceRequired by remember(patient.id) { mutableStateOf(patient.serviceRequired.ifBlank { HealthcareCatalog.services.first().nameEn }) }
    var medicalCondition by remember(patient.id) { mutableStateOf(patient.medicalCondition) }
    var shiftPreference by remember(patient.id) { mutableStateOf(patient.shiftPreference.ifBlank { HealthcareCatalog.shiftOptions.first() }) }
    var instructions by remember(patient.id) { mutableStateOf(patient.additionalInstructions) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(s.t("Edit Patient Profile", "मरीज प्रोफ़ाइल संपादित करें"), style = MaterialTheme.typography.titleLarge)
                Text(patient.patientCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorMsg != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(s.fullName) },
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_patient_name")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                            label = { Text(s.ageLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.weight(0.4f)
                        )
                        DropdownField(
                            label = s.genderLabel,
                            selected = gender,
                            options = listOf("MALE", "FEMALE", "OTHER"),
                            onSelect = { gender = it },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                        label = { Text(s.mobileLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_patient_mobile")
                    )
                }
                item {
                    OutlinedTextField(
                        value = altMobile,
                        onValueChange = { altMobile = it.filter(Char::isDigit).take(10) },
                        label = { Text(s.altMobileLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(s.completeAddressLabel) },
                        minLines = 2,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    DropdownField(
                        label = s.stateLabel,
                        selected = state,
                        options = HealthcareCatalog.indianStates,
                        onSelect = { newState ->
                            state = newState
                            val validDistricts = HealthcareCatalog.districtsForState(newState)
                            if (district !in validDistricts) district = validDistricts.first()
                            val validCities = HealthcareCatalog.citiesForState(newState)
                            if (city !in validCities) city = validCities.first()
                        }
                    )
                }
                item {
                    DropdownWithOtherField(
                        label = s.districtLabel,
                        value = district,
                        options = HealthcareCatalog.districtsForState(state),
                        onValueChange = { district = it },
                        otherLabel = s.t("Enter District", "जिला लिखें")
                    )
                }
                item {
                    DropdownWithOtherField(
                        label = s.cityLabel,
                        value = city,
                        options = HealthcareCatalog.citiesForState(state),
                        onValueChange = { city = it },
                        otherLabel = s.t("Enter City", "शहर लिखें")
                    )
                }
                item {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                        label = { Text(s.pinCodeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    DropdownField(
                        label = s.serviceRequiredLabel,
                        selected = serviceRequired,
                        options = HealthcareCatalog.services.map { it.nameEn },
                        onSelect = { serviceRequired = it }
                    )
                }
                item {
                    DropdownField(
                        label = s.shiftLabel,
                        selected = shiftPreference,
                        options = HealthcareCatalog.shiftOptions,
                        onSelect = { shiftPreference = it }
                    )
                }
                item {
                    OutlinedTextField(
                        value = medicalCondition,
                        onValueChange = { medicalCondition = it },
                        label = { Text(s.medicalConditionLabel) },
                        minLines = 2,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text(s.instructionsLabel) },
                        minLines = 2,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val age = ageText.toIntOrNull()
                    errorMsg = when {
                        fullName.trim().length < 2 -> s.t("Name must be at least 2 characters.", "नाम कम से कम 2 अक्षरों का होना चाहिए।")
                        age == null || age !in 0..120 -> s.t("Enter a valid age (0-120).", "कृपया मान्य आयु (0-120) दर्ज करें।")
                        !ValidationUtils.isValidIndianMobile(mobile) -> s.t("Enter a valid 10-digit mobile number.", "कृपया मान्य 10 अंकों का मोबाइल नंबर दर्ज करें।")
                        altMobile.isNotBlank() && !ValidationUtils.isValidIndianMobile(altMobile) -> s.t("Alternate mobile must be 10 digits.", "वैकल्पिक नंबर 10 अंकों का होना चाहिए।")
                        address.trim().length < 4 -> s.t("Enter complete address.", "कृपया पूरा पता दर्ज करें।")
                        !ValidationUtils.isValidPinCode(pinCode) -> s.t("Enter a valid 6-digit PIN code.", "कृपया 6 अंकों का पिन कोड दर्ज करें।")
                        else -> null
                    }
                    if (errorMsg == null) {
                        onSave(
                            fullName, age!!, gender, mobile, altMobile, address,
                            city, district, state, pinCode, serviceRequired,
                            medicalCondition, shiftPreference, instructions
                        )
                    }
                },
                enabled = !isBusy,
                shape = AppButtonShape,
                modifier = Modifier.testTag("admin_edit_patient_save")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(s.cancel)
            }
        }
    )
}

/**
 * Admin Edit Nurse / Caregiver Profile Dialog with validation and Firestore persistence.
 */
@Composable
fun AdminEditNurseDialog(
    nurse: CaregiverProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        fatherName: String,
        mobile: String,
        alternateMobile: String,
        emergencyContact: String,
        completeAddress: String,
        city: String,
        district: String,
        state: String,
        pinCode: String,
        profession: String,
        councilRegNumber: String,
        yearsExperience: Int,
        preferredWorkingArea: String,
        expectedSalary: Int,
        dailySalaryRate: Int,
        preferredShift: String
    ) -> Unit
) {
    val s = appStrings()
    var fullName by remember(nurse.id) { mutableStateOf(nurse.fullName) }
    var fatherName by remember(nurse.id) { mutableStateOf(nurse.fatherName) }
    var mobile by remember(nurse.id) { mutableStateOf(nurse.mobile) }
    var altMobile by remember(nurse.id) { mutableStateOf(nurse.alternateMobile) }
    var emergencyContact by remember(nurse.id) { mutableStateOf(nurse.emergencyContact) }
    var address by remember(nurse.id) { mutableStateOf(nurse.completeAddress) }
    var state by remember(nurse.id) { mutableStateOf(nurse.state.ifBlank { "Jharkhand" }) }
    var district by remember(nurse.id) { mutableStateOf(nurse.district.ifBlank { "Ranchi" }) }
    var city by remember(nurse.id) { mutableStateOf(nurse.city.ifBlank { "Ranchi" }) }
    var pinCode by remember(nurse.id) { mutableStateOf(nurse.pinCode) }
    var profession by remember(nurse.id) { mutableStateOf(nurse.profession.ifBlank { HealthcareCatalog.nurseProfessions.first() }) }
    var councilReg by remember(nurse.id) { mutableStateOf(nurse.councilRegNumber) }
    var yearsExpText by remember(nurse.id) { mutableStateOf(nurse.yearsExperience.toString()) }
    var workingArea by remember(nurse.id) { mutableStateOf(nurse.preferredWorkingArea) }
    var expectedSalaryText by remember(nurse.id) { mutableStateOf(nurse.expectedSalary.toString()) }
    var dailyRateText by remember(nurse.id) { mutableStateOf(nurse.dailySalaryRate.toString()) }
    var preferredShift by remember(nurse.id) { mutableStateOf(nurse.preferredShift.ifBlank { HealthcareCatalog.shiftOptions.first() }) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(s.t("Edit Nurse Profile", "नर्स प्रोफ़ाइल संपादित करें"), style = MaterialTheme.typography.titleLarge)
                Text(nurse.nurseCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorMsg != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(s.fullName) },
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_nurse_name")
                    )
                }
                item {
                    OutlinedTextField(
                        value = fatherName,
                        onValueChange = { fatherName = it },
                        label = { Text(s.fatherName) },
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                        label = { Text(s.mobileLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_nurse_mobile")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = altMobile,
                            onValueChange = { altMobile = it.filter(Char::isDigit).take(10) },
                            label = { Text(s.altMobileLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = emergencyContact,
                            onValueChange = { emergencyContact = it.filter(Char::isDigit).take(10) },
                            label = { Text(s.emergencyContactLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    DropdownField(
                        label = s.professionLabel,
                        selected = profession,
                        options = HealthcareCatalog.nurseProfessions,
                        onSelect = { profession = it }
                    )
                }
                item {
                    OutlinedTextField(
                        value = councilReg,
                        onValueChange = { councilReg = it },
                        label = { Text(s.councilRegLabel) },
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yearsExpText,
                            onValueChange = { yearsExpText = it.filter(Char::isDigit).take(2) },
                            label = { Text(s.t("Exp (Yrs)", "अनुभव (वर्ष)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.weight(0.35f)
                        )
                        OutlinedTextField(
                            value = expectedSalaryText,
                            onValueChange = { expectedSalaryText = it.filter(Char::isDigit).take(6) },
                            label = { Text(s.t("Monthly ₹", "मासिक ₹")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.weight(0.65f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = dailyRateText,
                        onValueChange = { dailyRateText = it.filter(Char::isDigit).take(5) },
                        label = { Text(s.t("Daily Salary Rate ₹", "दैनिक वेतन दर ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    DropdownWithOtherField(
                        label = s.workingAreaLabel,
                        value = workingArea,
                        options = HealthcareCatalog.workingAreas,
                        onValueChange = { workingArea = it },
                        otherLabel = s.t("Enter Working Area", "कार्य क्षेत्र लिखें")
                    )
                }
                item {
                    DropdownField(
                        label = s.shiftLabel,
                        selected = preferredShift,
                        options = HealthcareCatalog.shiftOptions,
                        onSelect = { preferredShift = it }
                    )
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(s.completeAddressLabel) },
                        minLines = 2,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    DropdownField(
                        label = s.stateLabel,
                        selected = state,
                        options = HealthcareCatalog.indianStates,
                        onSelect = { newState ->
                            state = newState
                            val validDistricts = HealthcareCatalog.districtsForState(newState)
                            if (district !in validDistricts) district = validDistricts.first()
                            val validCities = HealthcareCatalog.citiesForState(newState)
                            if (city !in validCities) city = validCities.first()
                        }
                    )
                }
                item {
                    DropdownWithOtherField(
                        label = s.districtLabel,
                        value = district,
                        options = HealthcareCatalog.districtsForState(state),
                        onValueChange = { district = it },
                        otherLabel = s.t("Enter District", "जिला लिखें")
                    )
                }
                item {
                    DropdownWithOtherField(
                        label = s.cityLabel,
                        value = city,
                        options = HealthcareCatalog.citiesForState(state),
                        onValueChange = { city = it },
                        otherLabel = s.t("Enter City", "शहर लिखें")
                    )
                }
                item {
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { pinCode = it.filter(Char::isDigit).take(6) },
                        label = { Text(s.pinCodeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = AppFieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val exp = yearsExpText.toIntOrNull()
                    val salary = expectedSalaryText.toIntOrNull()
                    val daily = dailyRateText.toIntOrNull() ?: 0
                    errorMsg = when {
                        fullName.trim().length < 2 -> s.t("Name must be at least 2 characters.", "नाम कम से कम 2 अक्षरों का होना चाहिए।")
                        fatherName.trim().length < 2 -> s.t("Enter father's name.", "कृपया पिता का नाम दर्ज करें।")
                        !ValidationUtils.isValidIndianMobile(mobile) -> s.t("Enter a valid 10-digit mobile number.", "कृपया 10 अंकों का मान्य मोबाइल नंबर दर्ज करें।")
                        altMobile.isNotBlank() && !ValidationUtils.isValidIndianMobile(altMobile) -> s.t("Alternate mobile must be 10 digits.", "वैकल्पिक नंबर 10 अंकों का होना चाहिए।")
                        emergencyContact.isNotBlank() && !ValidationUtils.isValidIndianMobile(emergencyContact) -> s.t("Emergency contact must be 10 digits.", "आपातकालीन नंबर 10 अंकों का होना चाहिए।")
                        exp == null || exp !in 0..60 -> s.t("Enter valid experience (0-60).", "कृपया मान्य अनुभव (0-60) दर्ज करें।")
                        salary == null || salary !in 0..500_000 -> s.t("Enter valid expected salary.", "कृपया मान्य वेतन दर्ज करें।")
                        address.trim().length < 4 -> s.t("Enter complete address.", "कृपया पूरा पता दर्ज करें।")
                        !ValidationUtils.isValidPinCode(pinCode) -> s.t("Enter a valid 6-digit PIN code.", "कृपया 6 अंकों का पिन कोड दर्ज करें।")
                        else -> null
                    }
                    if (errorMsg == null) {
                        onSave(
                            fullName, fatherName, mobile, altMobile, emergencyContact,
                            address, city, district, state, pinCode, profession,
                            councilReg, exp!!, workingArea, salary!!, daily, preferredShift
                        )
                    }
                },
                enabled = !isBusy,
                shape = AppButtonShape,
                modifier = Modifier.testTag("admin_edit_nurse_save")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(s.cancel)
            }
        }
    )
}

/**
 * Clean UI entry point for upcoming Internal Messenger (no fake chat history or simulated messages).
 */
@Composable
fun AdminMessageEntryDialog(
    target: AdminMessageTarget,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoUrl = target.photoUrl,
                    name = target.name,
                    isNurse = target.isNurse,
                    size = 52.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Message ${target.name}", "${target.name} को संदेश"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${target.code} • ${target.mobile}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.t(
                            "Internal Messenger is ready as a profile entry point and will connect directly to this ${if (target.isNurse) "Nurse" else "Patient"} conversation thread once messaging is enabled.",
                            "आंतरिक मैसेंजर एंट्री पॉइंट तैयार है और मैसेंजर सक्रिय होने पर सीधे इस ${if (target.isNurse) "नर्स" else "मरीज"} चैट से जुड़ेगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (target.mobile.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${target.mobile}"))
                            runCatching { context.startActivity(intent) }
                        },
                        shape = AppButtonShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.t("Call ${target.mobile} Now", "अभी कॉल करें: ${target.mobile}"))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = AppButtonShape) {
                Text(s.close)
            }
        }
    )
}
