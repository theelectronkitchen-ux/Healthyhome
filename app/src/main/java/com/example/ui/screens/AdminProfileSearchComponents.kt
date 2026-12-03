package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CaregiverProfile
import com.example.data.model.PatientProfile
import com.example.data.model.ServiceBooking
import com.example.data.model.UserDocument
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppFieldShape
import com.example.ui.components.StatusBadge
import com.example.ui.components.matchesMobileQuery

@Composable
fun AdminMobileSearchCard(
    mobileQuery: String,
    onMobileQueryChange: (String) -> Unit,
    patients: List<PatientProfile>,
    caregivers: List<CaregiverProfile>,
    onSelectPatient: (PatientProfile) -> Unit,
    onSelectNurse: (CaregiverProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val hasDigits = mobileQuery.any(Char::isDigit)

    val matchedPatients = remember(mobileQuery, patients) {
        if (!hasDigits) emptyList()
        else patients.filter { matchesMobileQuery(mobileQuery, it.mobile, it.alternateMobile) }
    }
    val matchedNurses = remember(mobileQuery, caregivers) {
        if (!hasDigits) emptyList()
        else caregivers.filter {
            matchesMobileQuery(mobileQuery, it.mobile, it.alternateMobile, it.emergencyContact)
        }
    }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Direct Profile Lookup by Mobile", "मोबाइल नंबर से प्रोफ़ाइल खोजें"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = s.t(
                            "Enter any patient or nurse mobile number to open full profile",
                            "मरीज या नर्स का मोबाइल नंबर डालकर सीधे पूरी प्रोफ़ाइल देखें"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = mobileQuery,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(16)
                    onMobileQueryChange(cleaned)
                },
                label = { Text(s.t("Search by Mobile Number", "मोबाइल नंबर से खोजें")) },
                placeholder = { Text(s.t("e.g. 9876543210", "जैसे 9876543210")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (mobileQuery.isNotBlank()) {
                        IconButton(onClick = { onMobileQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = s.t("Clear", "हटाएं"))
                        }
                    }
                },
                singleLine = true,
                shape = AppFieldShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_mobile_search_input")
            )

            if (hasDigits) {
                val totalMatches = matchedPatients.size + matchedNurses.size
                if (totalMatches == 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.t(
                                "No patient or nurse found matching \"$mobileQuery\".",
                                "\"$mobileQuery\" से कोई मरीज या नर्स नहीं मिला।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = s.t(
                            "$totalMatches profile(s) found — tap to inspect",
                            "$totalMatches प्रोफ़ाइल मिली — देखने के लिए टैप करें"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    matchedPatients.take(8).forEach { patient ->
                        ProfileLookupMatchRow(
                            roleLabel = s.t("PATIENT", "मरीज"),
                            isNurse = false,
                            name = patient.fullName,
                            code = patient.patientCode,
                            mobile = patient.mobile,
                            subtitle = "${patient.age}y ${patient.gender} • ${patient.city}",
                            status = patient.registrationStatus,
                            onClick = { onSelectPatient(patient) },
                            testTag = "mobile_match_patient_${patient.id}"
                        )
                    }

                    matchedNurses.take(8).forEach { nurse ->
                        ProfileLookupMatchRow(
                            roleLabel = s.t("NURSE", "नर्स"),
                            isNurse = true,
                            name = nurse.fullName,
                            code = nurse.nurseCode,
                            mobile = nurse.mobile,
                            subtitle = "${nurse.profession} • ${nurse.yearsExperience} yrs • ${nurse.preferredWorkingArea}",
                            status = nurse.verificationStatus,
                            onClick = { onSelectNurse(nurse) },
                            testTag = "mobile_match_nurse_${nurse.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileLookupMatchRow(
    roleLabel: String,
    isNurse: Boolean,
    name: String,
    code: String,
    mobile: String,
    subtitle: String,
    status: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isNurse) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = if (isNurse) Icons.Default.MedicalServices else Icons.Default.Person,
                    contentDescription = roleLabel,
                    tint = if (isNurse) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isNurse) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "$mobile • $code",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusBadge(status)
        }
    }
}

@Composable
fun AdminPatientProfileDialog(
    patient: PatientProfile,
    allDocuments: List<UserDocument>,
    allBookings: List<ServiceBooking>,
    onDismiss: () -> Unit,
    onPreviewDocument: (String, String) -> Unit,
    onVerifyDocument: (UserDocument) -> Unit,
    onManageBooking: (ServiceBooking) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current

    val linkedDocs = remember(patient, allDocuments) {
        allDocuments.filter {
            it.relatedProfileId == patient.id ||
                (it.userId == patient.userId && it.ownerRole.equals("PATIENT", ignoreCase = true))
        }
    }
    val linkedBookings = remember(patient, allBookings) {
        allBookings.filter {
            it.patientProfileId == patient.id || it.userId == patient.userId
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = patient.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(patient.registrationStatus)
                }
                Text(
                    text = "${s.t("Patient ID", "मरीज आईडी")}: ${patient.patientCode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ProfileDetailCard(title = s.t("Contact & Personal Info", "संपर्क एवं व्यक्तिगत जानकारी")) {
                        ProfileInfoLine(s.t("Mobile", "मोबाइल"), patient.mobile)
                        if (patient.alternateMobile.isNotBlank()) {
                            ProfileInfoLine(s.t("Alternate Mobile", "वैकल्पिक मोबाइल"), patient.alternateMobile)
                        }
                        ProfileInfoLine(s.t("Age / Gender", "उम्र / लिंग"), "${patient.age} yrs • ${patient.gender}")
                        ProfileInfoLine(s.t("Preferred Language", "भाषा"), patient.preferredLanguage)
                        ProfileInfoLine(s.t("Govt ID", "सरकारी पहचान"), "${patient.govIdType} (${patient.govIdMasked})")
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${patient.mobile}"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = AppButtonShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Call ${patient.mobile}", "${patient.mobile} पर कॉल करें"))
                        }
                    }
                }

                item {
                    ProfileDetailCard(title = s.t("Address & Care Details", "पता एवं देखभाल विवरण")) {
                        ProfileInfoLine(
                            s.t("Address", "पता"),
                            "${patient.completeAddress}, ${patient.city}, ${patient.district}, ${patient.state} - ${patient.pinCode}"
                        )
                        ProfileInfoLine(s.t("Service Needed", "आवश्यक सेवा"), patient.serviceRequired)
                        if (patient.medicalCondition.isNotBlank()) {
                            ProfileInfoLine(s.t("Medical Condition", "स्वास्थ्य स्थिति"), patient.medicalCondition)
                        }
                        if (patient.preferredStartDate.isNotBlank()) {
                            ProfileInfoLine(s.t("Start Date / Shift", "तिथि / शिफ्ट"), "${patient.preferredStartDate} • ${patient.shiftPreference}")
                        }
                        if (patient.additionalInstructions.isNotBlank()) {
                            ProfileInfoLine(s.t("Instructions", "निर्देश"), patient.additionalInstructions)
                        }
                    }
                }

                item {
                    Text(
                        text = s.t("Bookings (${linkedBookings.size})", "बुकिंग्स (${linkedBookings.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (linkedBookings.isEmpty()) {
                    item {
                        Text(
                            text = s.t("No bookings created yet.", "अभी कोई बुकिंग नहीं है।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(linkedBookings, key = { it.id }) { bk ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${bk.bookingCode} • ${bk.serviceName}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    StatusBadge(bk.status)
                                }
                                Text("₹${bk.finalAmount} • ${bk.paymentStatus} • ${bk.startDate}", style = MaterialTheme.typography.bodySmall)
                                FilledTonalButton(
                                    onClick = {
                                        onDismiss()
                                        onManageBooking(bk)
                                    },
                                    shape = AppButtonShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(s.t("Manage Booking", "बुकिंग प्रबंधित करें"))
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = s.t("Documents (${linkedDocs.size})", "दस्तावेज़ (${linkedDocs.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (linkedDocs.isEmpty()) {
                    item {
                        Text(
                            text = s.t("No uploaded documents found.", "कोई अपलोड दस्तावेज़ नहीं मिला।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(linkedDocs, key = { it.id }) { doc ->
                        ProfileDocumentMiniRow(
                            doc = doc,
                            onPreview = { onPreviewDocument(doc.category, doc.previewBase64) },
                            onVerify = {
                                onDismiss()
                                onVerifyDocument(doc)
                            }
                        )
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

@Composable
fun AdminNurseProfileDialog(
    nurse: CaregiverProfile,
    allDocuments: List<UserDocument>,
    allBookings: List<ServiceBooking>,
    onDismiss: () -> Unit,
    onPreviewDocument: (String, String) -> Unit,
    onVerifyDocument: (UserDocument) -> Unit,
    onReviewNurse: (CaregiverProfile) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current

    val linkedDocs = remember(nurse, allDocuments) {
        allDocuments.filter {
            it.relatedProfileId == nurse.id ||
                (it.userId == nurse.userId && it.ownerRole.equals("NURSE", ignoreCase = true))
        }
    }
    val assignedBookings = remember(nurse, allBookings) {
        allBookings.filter { it.assignedNurseUid == nurse.userId }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = nurse.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(nurse.verificationStatus)
                }
                Text(
                    text = "${nurse.nurseCode} • ${nurse.profession}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ProfileDetailCard(title = s.t("Contact & Identity", "संपर्क एवं पहचान")) {
                        ProfileInfoLine(s.t("Mobile", "मोबाइल"), nurse.mobile)
                        if (nurse.alternateMobile.isNotBlank()) {
                            ProfileInfoLine(s.t("Alternate Mobile", "वैकल्पिक मोबाइल"), nurse.alternateMobile)
                        }
                        if (nurse.emergencyContact.isNotBlank()) {
                            ProfileInfoLine(s.t("Emergency Contact", "आपातकालीन संपर्क"), nurse.emergencyContact)
                        }
                        if (nurse.fatherName.isNotBlank()) {
                            ProfileInfoLine(s.t("Father's Name", "पिता का नाम"), nurse.fatherName)
                        }
                        ProfileInfoLine(s.t("DOB / Gender", "जन्म तिथि / लिंग"), "${nurse.dateOfBirth} • ${nurse.gender}")
                        ProfileInfoLine(s.t("Govt ID", "सरकारी पहचान"), "${nurse.govIdType} (${nurse.govIdMasked})")
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${nurse.mobile}"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = AppButtonShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Call ${nurse.mobile}", "${nurse.mobile} पर कॉल करें"))
                        }
                    }
                }

                item {
                    ProfileDetailCard(title = s.t("Professional & Location Details", "पेशेवर एवं पता विवरण")) {
                        ProfileInfoLine(s.t("Category", "श्रेणी"), nurse.profession)
                        if (nurse.councilRegNumber.isNotBlank()) {
                            ProfileInfoLine(s.t("Council Reg #", "काउंसिल नंबर"), nurse.councilRegNumber)
                        }
                        ProfileInfoLine(s.t("Experience", "अनुभव"), "${nurse.yearsExperience} yrs")
                        ProfileInfoLine(s.t("Expected Salary", "अपेक्षित वेतन"), "₹${nurse.expectedSalary}/month")
                        ProfileInfoLine(s.t("Working Area / Shift", "क्षेत्र / शिफ्ट"), "${nurse.preferredWorkingArea} • ${nurse.preferredShift}")
                        if (nurse.languagesKnown.isNotEmpty()) {
                            ProfileInfoLine(s.t("Languages", "भाषाएँ"), nurse.languagesKnown.joinToString(", "))
                        }
                        ProfileInfoLine(
                            s.t("Address", "पता"),
                            "${nurse.completeAddress}, ${nurse.city}, ${nurse.district}, ${nurse.state} - ${nurse.pinCode}"
                        )
                        ProfileInfoLine(
                            s.t("Duty Availability", "ड्यूटी उपलब्धता"),
                            if (nurse.availableForDuty) s.t("Available", "उपलब्ध") else s.t("Unavailable", "अनुपलब्ध")
                        )
                        if (nurse.adminRemarks.isNotBlank()) {
                            ProfileInfoLine(s.t("Admin Remarks", "एडमिन टिप्पणी"), nurse.adminRemarks)
                        }
                    }
                }

                item {
                    Text(
                        text = s.t("Assigned Duties (${assignedBookings.size})", "नियुक्त ड्यूटी (${assignedBookings.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (assignedBookings.isEmpty()) {
                    item {
                        Text(
                            text = s.t("No duties assigned yet.", "अभी कोई ड्यूटी नियुक्त नहीं है।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(assignedBookings, key = { it.id }) { bk ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${bk.bookingCode} • ${bk.patientName}", style = MaterialTheme.typography.labelLarge)
                                    Text("${bk.serviceName} • ${bk.startDate}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(bk.status)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = s.t("Documents (${linkedDocs.size})", "दस्तावेज़ (${linkedDocs.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (linkedDocs.isEmpty()) {
                    item {
                        Text(
                            text = s.t("No uploaded documents found.", "कोई अपलोड दस्तावेज़ नहीं मिला।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(linkedDocs, key = { it.id }) { doc ->
                        ProfileDocumentMiniRow(
                            doc = doc,
                            onPreview = { onPreviewDocument(doc.category, doc.previewBase64) },
                            onVerify = {
                                onDismiss()
                                onVerifyDocument(doc)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onReviewNurse(nurse)
                },
                shape = AppButtonShape
            ) {
                Text(s.t("Approve / Reject", "स्वीकृत / अस्वीकृत"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
            }
        }
    )
}

@Composable
private fun ProfileDetailCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun ProfileInfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ProfileDocumentMiniRow(
    doc: UserDocument,
    onPreview: () -> Unit,
    onVerify: () -> Unit
) {
    val s = appStrings()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(doc.category.replace('_', ' '), style = MaterialTheme.typography.labelLarge)
                    Text(doc.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                StatusBadge(doc.verificationStatus)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doc.previewBase64.isNotBlank()) {
                    OutlinedButton(onClick = onPreview, shape = AppButtonShape) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.t("View", "देखें"))
                    }
                }
                FilledTonalButton(onClick = onVerify, shape = AppButtonShape, modifier = Modifier.weight(1f)) {
                    Text(s.t("Verify", "सत्यापित करें"))
                }
            }
        }
    }
}
