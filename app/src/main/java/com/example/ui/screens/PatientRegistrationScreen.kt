package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.HealthcareCatalog
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.ValidationUtils
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.DateOfBirthDropdownSection
import com.example.ui.components.DatePickerDropdownField
import com.example.ui.components.DocumentUploadSection
import com.example.ui.components.DropdownField
import com.example.ui.components.DropdownWithOtherField
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LocationCaptureField
import com.example.ui.components.ProfilePhotoRegistrationCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.calculateAgeFromIsoDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientRegistrationScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    isBusy: Boolean,
    isAddingFamilyMember: Boolean,
    onBack: (() -> Unit)?,
    onSwitchToNurse: (() -> Unit)?,
    onMessage: (String) -> Unit,
    onSubmit: (
        fullName: String,
        age: Int,
        gender: String,
        mobile: String,
        alternateMobile: String,
        completeAddress: String,
        country: String,
        state: String,
        district: String,
        city: String,
        pinCode: String,
        mapsLink: String,
        serviceRequired: String,
        medicalCondition: String,
        preferredStartDate: String,
        shiftPreference: String,
        preferredLanguage: String,
        additionalInstructions: String,
        govIdType: String,
        govIdRawNumber: String,
        documents: List<PendingDocumentDraft>,
        profilePhotoDraft: PendingProfilePhotoDraft?
    ) -> Unit
) {
    val s = appStrings()
    if (onBack != null) {
        BackHandler { onBack() }
    } else {
        ConfirmExitBackHandler()
    }

    val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    // RememberSaveable preserves all entered form data seamlessly across language switches!
    var fullName by rememberSaveable { mutableStateOf("") }
    var dateOfBirth by rememberSaveable { mutableStateOf("1970-01-15") }
    var ageText by rememberSaveable { mutableStateOf((calculateAgeFromIsoDate("1970-01-15") ?: 55).toString()) }
    var gender by rememberSaveable { mutableStateOf("MALE") }
    val verifiedPhoneDigits = remember {
        runCatching {
            val raw = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.phoneNumber.orEmpty()
            com.example.data.auth.PhoneOtpValidator.normalizeTenDigitIndianMobile(raw)
        }.getOrDefault("")
    }
    var mobile by rememberSaveable { mutableStateOf(verifiedPhoneDigits) }
    var alternateMobile by rememberSaveable { mutableStateOf("") }

    var completeAddress by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("India") }
    var state by rememberSaveable { mutableStateOf("Jharkhand") }
    var district by rememberSaveable { mutableStateOf("Ranchi") }
    var city by rememberSaveable { mutableStateOf("Ranchi") }
    var pinCode by rememberSaveable { mutableStateOf("834008") }
    var mapsLink by rememberSaveable { mutableStateOf("") }

    var serviceRequired by rememberSaveable { mutableStateOf(HealthcareCatalog.services.first().nameEn) }
    var medicalCondition by rememberSaveable { mutableStateOf("") }
    var preferredStartDate by rememberSaveable { mutableStateOf(defaultDate) }
    var shiftPreference by rememberSaveable { mutableStateOf(HealthcareCatalog.shiftOptions.first()) }
    var preferredLanguage by rememberSaveable { mutableStateOf("Hindi") }
    var additionalInstructions by rememberSaveable { mutableStateOf("") }

    var govIdType by rememberSaveable { mutableStateOf(HealthcareCatalog.governmentIdTypes.first()) }
    var govIdNumber by rememberSaveable { mutableStateOf("") }
    var consentChecked by rememberSaveable { mutableStateOf(false) }

    var drafts by remember { mutableStateOf<List<PendingDocumentDraft>>(emptyList()) }
    var profilePhotoDraft by remember { mutableStateOf<PendingProfilePhotoDraft?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isAddingFamilyMember) s.t("Add Family Patient Profile", "परिवार मरीज प्रोफ़ाइल जोड़ें")
                        else s.patientRegTitle
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    LanguageTogglePill(
                        currentLanguage = currentLanguage,
                        onToggle = onToggleLanguage,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )
        },
        bottomBar = {
            BrandBottomWaveOverlay(
                waveHeight = 24.dp,
                includeSystemNavInset = true
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isAddingFamilyMember && onSwitchToNurse != null) {
                Surface(
                    onClick = onSwitchToNurse,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_to_nurse_reg_banner")
                ) {
                    Text(
                        text = s.t(
                            "Registering as a Nurse / Caregiver instead? Tap here →",
                            "क्या आप नर्स / केयरगिवर के रूप में पंजीकरण करना चाहते हैं? यहाँ टैप करें →"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 1. PERSONAL INFORMATION
            SectionHeader(Icons.Default.Person, s.personalInfo)

            ProfilePhotoRegistrationCard(
                draft = profilePhotoDraft,
                displayName = fullName,
                isNurse = false,
                onDraftSelected = { profilePhotoDraft = it },
                onRemoveDraft = { profilePhotoDraft = null },
                onError = onMessage
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text(s.fullName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("patient_name_input")
            )

            DateOfBirthDropdownSection(
                label = s.dobLabel,
                isoDate = dateOfBirth,
                onDateChange = { newDob ->
                    dateOfBirth = newDob
                    calculateAgeFromIsoDate(newDob)?.let { computed ->
                        ageText = computed.toString()
                    }
                },
                minYear = 1920,
                testTag = "patient_dob_dropdown"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(s.ageLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.38f).testTag("patient_age_input")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text(s.mobileLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.62f).testTag("patient_mobile_input")
                )
            }

            val genderOptions = listOf(
                "MALE" to s.t("Male", "पुरुष"),
                "FEMALE" to s.t("Female", "महिला"),
                "OTHER" to s.t("Other", "अन्य")
            )
            DropdownField(
                label = s.genderLabel,
                selected = genderOptions.firstOrNull { it.first == gender }?.second ?: genderOptions.first().second,
                options = genderOptions.map { it.second },
                onSelect = { chosen ->
                    gender = genderOptions.firstOrNull { it.second == chosen }?.first ?: "MALE"
                },
                testTag = "patient_gender_dropdown"
            )

            OutlinedTextField(
                value = alternateMobile,
                onValueChange = { alternateMobile = it.filter { c -> c.isDigit() }.take(10) },
                label = { Text(s.altMobileLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. SERVICE ADDRESS & LOCATION
            SectionHeader(
                Icons.Default.Home,
                s.serviceAddressSection,
                s.t("Where home care will be provided (separate from company office)", "जहाँ होम केयर सेवा दी जानी है")
            )

            OutlinedTextField(
                value = completeAddress,
                onValueChange = { completeAddress = it },
                label = { Text(s.completeAddressLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("patient_address_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField(
                    label = s.countryLabel,
                    selected = country,
                    options = HealthcareCatalog.countries,
                    onSelect = { country = it },
                    modifier = Modifier.weight(1f),
                    testTag = "patient_country_dropdown"
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(s.pinCodeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("patient_pin_input")
                )
            }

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
                },
                testTag = "patient_state_dropdown"
            )

            DropdownWithOtherField(
                label = s.districtLabel,
                value = district,
                options = HealthcareCatalog.districtsForState(state),
                onValueChange = { district = it },
                otherLabel = s.t("Enter District Name", "जिला का नाम लिखें"),
                testTag = "patient_district_dropdown"
            )

            DropdownWithOtherField(
                label = s.cityLabel,
                value = city,
                options = HealthcareCatalog.citiesForState(state),
                onValueChange = { city = it },
                otherLabel = s.t("Enter City Name", "शहर का नाम लिखें"),
                testTag = "patient_city_dropdown"
            )

            LocationCaptureField(
                mapsLink = mapsLink,
                onMapsLinkChange = { mapsLink = it },
                onMessage = onMessage
            )

            // 3. HEALTHCARE REQUIREMENTS
            SectionHeader(Icons.Default.MedicalServices, s.healthcareNeedsSection)

            DropdownField(
                label = s.serviceRequiredLabel,
                selected = serviceRequired,
                options = HealthcareCatalog.services.map { it.nameEn },
                onSelect = { serviceRequired = it },
                testTag = "patient_service_dropdown"
            )

            OutlinedTextField(
                value = medicalCondition,
                onValueChange = { medicalCondition = it },
                label = { Text(s.medicalConditionLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            DatePickerDropdownField(
                label = s.startDateLabel,
                isoDate = preferredStartDate,
                onDateChange = { preferredStartDate = it },
                testTag = "patient_start_date_picker"
            )

            DropdownField(
                label = s.prefLanguageLabel,
                selected = preferredLanguage,
                options = HealthcareCatalog.allRegionalLanguages,
                onSelect = { preferredLanguage = it },
                testTag = "patient_language_dropdown"
            )

            DropdownField(
                label = s.shiftLabel,
                selected = shiftPreference,
                options = HealthcareCatalog.shiftOptions,
                onSelect = { shiftPreference = it },
                testTag = "patient_shift_dropdown"
            )

            OutlinedTextField(
                value = additionalInstructions,
                onValueChange = { additionalInstructions = it },
                label = { Text(s.instructionsLabel) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // 4. GOVERNMENT ID
            SectionHeader(
                Icons.Default.Badge,
                s.governmentIdSection,
                s.t("Masked & hashed securely — never shared in logs or WhatsApp", "सुरक्षित रूप से मास्क व संरक्षित — कभी लॉग में साझा नहीं किया जाता")
            )

            DropdownField(
                label = s.govIdTypeLabel,
                selected = govIdType,
                options = HealthcareCatalog.governmentIdTypes,
                onSelect = { govIdType = it },
                testTag = "patient_gov_id_type_dropdown"
            )

            OutlinedTextField(
                value = govIdNumber,
                onValueChange = { govIdNumber = it },
                label = { Text(s.govIdNumberLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("patient_gov_id_input")
            )

            // 5. DOCUMENT UPLOAD
            SectionHeader(
                Icons.Default.CloudUpload,
                s.documentsSection,
                s.t("Upload Govt ID front/back, prescription, medical reports (multiple allowed)", "सरकारी पहचान पत्र, डॉक्टर का पर्चा और मेडिकल रिपोर्ट अपलोड करें")
            )

            DocumentUploadSection(
                categories = HealthcareCatalog.patientDocumentCategories,
                drafts = drafts,
                onAddDraft = { drafts = drafts + it },
                onRemoveDraft = { id -> drafts = drafts.filterNot { it.localId == id } },
                onError = onMessage
            )

            // 6. CONSENT
            SectionHeader(Icons.Default.CheckCircle, s.consentSection)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = { consentChecked = it },
                        modifier = Modifier.testTag("patient_consent_checkbox")
                    )
                    Text(
                        text = s.consentText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val age = ageText.toIntOrNull()
                    val idErr = ValidationUtils.validateGovernmentId(govIdType, govIdNumber)
                    validationError = when {
                        fullName.trim().length < 2 -> s.t("Please enter patient full name.", "कृपया मरीज का पूरा नाम दर्ज करें।")
                        age == null || age !in 0..120 -> s.t("Enter a valid patient age (0-120).", "कृपया मान्य आयु (0-120) दर्ज करें।")
                        !ValidationUtils.isValidIndianMobile(mobile) -> s.t("Enter a valid 10-digit Indian mobile number.", "कृपया 10 अंकों का मान्य भारतीय मोबाइल नंबर दर्ज करें।")
                        alternateMobile.isNotBlank() && !ValidationUtils.isValidIndianMobile(alternateMobile) -> s.t("Alternate mobile must be a valid 10-digit number.", "वैकल्पिक नंबर 10 अंकों का होना चाहिए।")
                        completeAddress.trim().length < 4 -> s.t("Enter complete service address.", "कृपया पूरा सेवा पता दर्ज करें।")
                        !ValidationUtils.isValidPinCode(pinCode) -> s.t("Enter a valid 6-digit PIN code.", "कृपया 6 अंकों का मान्य पिन कोड दर्ज करें।")
                        !ValidationUtils.isValidSafeMapsUrl(mapsLink) -> s.t("Maps link must start with https:// or http://", "मैप्स लिंक https:// से शुरू होना चाहिए")
                        idErr != null -> idErr
                        !consentChecked -> s.t("Please accept the mandatory consent declaration.", "कृपया अनिवार्य सहमति घोषणा स्वीकार करें।")
                        else -> null
                    }
                    if (validationError == null) {
                        onSubmit(
                            fullName, age!!, gender, mobile, alternateMobile, completeAddress,
                            country, state, district, city, pinCode, mapsLink, serviceRequired,
                            medicalCondition, preferredStartDate, shiftPreference, preferredLanguage,
                            additionalInstructions, govIdType, govIdNumber, drafts, profilePhotoDraft
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("patient_register_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isAddingFamilyMember) s.t("Save Patient Profile", "मरीज प्रोफ़ाइल सहेजें")
                    else s.t("Complete Patient Registration", "मरीज पंजीकरण पूरा करें"),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
