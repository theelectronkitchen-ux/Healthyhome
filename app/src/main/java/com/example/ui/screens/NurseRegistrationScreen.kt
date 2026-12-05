package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HealthcareCatalog
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.ValidationUtils
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.DateOfBirthDropdownSection
import com.example.ui.components.DocumentUploadSection
import com.example.ui.components.DropdownField
import com.example.ui.components.DropdownWithOtherField
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LocationCaptureField
import com.example.ui.components.MultiSelectDropdownField
import com.example.ui.components.ProfilePhotoRegistrationCard
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseRegistrationScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    isBusy: Boolean,
    onBack: (() -> Unit)?,
    onSwitchToPatient: (() -> Unit)?,
    onMessage: (String) -> Unit,
    onSubmit: (
        fullName: String,
        fatherName: String,
        dateOfBirth: String,
        gender: String,
        mobile: String,
        alternateMobile: String,
        emergencyContact: String,
        completeAddress: String,
        profession: String,
        councilRegNumber: String,
        yearsExperience: Int,
        languagesKnown: List<String>,
        preferredWorkingArea: String,
        expectedSalary: Int,
        preferredShift: String,
        country: String,
        state: String,
        district: String,
        city: String,
        pinCode: String,
        mapsLink: String,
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

    var fullName by rememberSaveable { mutableStateOf("") }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var dateOfBirth by rememberSaveable { mutableStateOf("1995-05-15") }
    var gender by rememberSaveable { mutableStateOf("FEMALE") }
    val verifiedPhoneDigits = remember {
        runCatching {
            val raw = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.phoneNumber.orEmpty()
            com.example.data.auth.PhoneOtpValidator.normalizeTenDigitIndianMobile(raw)
        }.getOrDefault("")
    }
    var mobile by rememberSaveable { mutableStateOf(verifiedPhoneDigits) }
    var alternateMobile by rememberSaveable { mutableStateOf("") }
    var emergencyContact by rememberSaveable { mutableStateOf("") }

    var profession by rememberSaveable { mutableStateOf(HealthcareCatalog.nurseProfessions.first()) }
    var councilRegNumber by rememberSaveable { mutableStateOf("") }
    var experienceOption by rememberSaveable { mutableStateOf("2 Years") }
    var selectedLanguagesCsv by rememberSaveable { mutableStateOf("Hindi,English") }
    var preferredWorkingArea by rememberSaveable { mutableStateOf("Ranchi (All Areas)") }
    var expectedSalaryText by rememberSaveable { mutableStateOf("15000") }
    var preferredShift by rememberSaveable { mutableStateOf(HealthcareCatalog.shiftOptions.first()) }

    var completeAddress by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("India") }
    var state by rememberSaveable { mutableStateOf("Jharkhand") }
    var district by rememberSaveable { mutableStateOf("Ranchi") }
    var city by rememberSaveable { mutableStateOf("Ranchi") }
    var pinCode by rememberSaveable { mutableStateOf("834001") }
    var mapsLink by rememberSaveable { mutableStateOf("") }

    var govIdType by rememberSaveable { mutableStateOf(HealthcareCatalog.governmentIdTypes.first()) }
    var govIdNumber by rememberSaveable { mutableStateOf("") }
    var consentChecked by rememberSaveable { mutableStateOf(false) }

    var drafts by remember { mutableStateOf<List<PendingDocumentDraft>>(emptyList()) }
    var profilePhotoDraft by remember { mutableStateOf<PendingProfilePhotoDraft?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedLanguages = remember(selectedLanguagesCsv) {
        selectedLanguagesCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.nurseRegTitle) },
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
            Image(
                painter = painterResource(id = R.drawable.img_nurse_team),
                contentDescription = s.nurseRegTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.nursePendingBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (onSwitchToPatient != null) {
                Surface(
                    onClick = onSwitchToPatient,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_to_patient_reg_banner")
                ) {
                    Text(
                        text = s.t(
                            "Looking to book care as a Patient instead? Tap here →",
                            "क्या आप मरीज के रूप में सेवा बुक करना चाहते हैं? यहाँ टैप करें →"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 1. PERSONAL DETAILS
            SectionHeader(Icons.Default.Person, s.personalInfo)

            ProfilePhotoRegistrationCard(
                draft = profilePhotoDraft,
                displayName = fullName,
                isNurse = true,
                onDraftSelected = { profilePhotoDraft = it },
                onRemoveDraft = { profilePhotoDraft = null },
                onError = onMessage
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text(s.fullName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("nurse_name_input")
            )

            OutlinedTextField(
                value = fatherName,
                onValueChange = { fatherName = it },
                label = { Text(s.fatherName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("nurse_father_input")
            )

            DateOfBirthDropdownSection(
                label = s.dobLabel,
                isoDate = dateOfBirth,
                onDateChange = { dateOfBirth = it },
                minYear = 1955,
                maxYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - 18,
                testTag = "nurse_dob_dropdown"
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                label = { Text(s.mobileLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("nurse_mobile_input")
            )

            val nurseGenderOptions = listOf(
                "FEMALE" to s.t("Female", "महिला"),
                "MALE" to s.t("Male", "पुरुष"),
                "OTHER" to s.t("Other", "अन्य")
            )
            DropdownField(
                label = s.genderLabel,
                selected = nurseGenderOptions.firstOrNull { it.first == gender }?.second ?: nurseGenderOptions.first().second,
                options = nurseGenderOptions.map { it.second },
                onSelect = { chosen ->
                    gender = nurseGenderOptions.firstOrNull { it.second == chosen }?.first ?: "FEMALE"
                },
                testTag = "nurse_gender_dropdown"
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = alternateMobile,
                    onValueChange = { alternateMobile = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text(s.altMobileLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text(s.emergencyContactLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. PROFESSIONAL DETAILS
            SectionHeader(
                Icons.Default.MedicalServices,
                s.professionalInfo,
                s.t("Includes ANM, GNM, B.Sc Nursing, Physiotherapist & GDS (Ground Duty Staff)", "ANM, GNM, B.Sc नर्सिंग, फिजियोथेरेपिस्ट और GDS शामिल")
            )

            DropdownField(
                label = s.professionLabel,
                selected = profession,
                options = HealthcareCatalog.nurseProfessions,
                onSelect = { profession = it },
                testTag = "nurse_profession_dropdown"
            )

            val councilRequired = profession in HealthcareCatalog.councilRequiredProfessions
            OutlinedTextField(
                value = councilRegNumber,
                onValueChange = { councilRegNumber = it },
                label = {
                    Text(
                        if (councilRequired) "${s.councilRegLabel} *" else s.councilRegLabel
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("nurse_council_input")
            )

            DropdownField(
                label = s.experienceLabel,
                selected = experienceOption,
                options = HealthcareCatalog.experienceOptions,
                onSelect = { experienceOption = it },
                testTag = "nurse_experience_dropdown"
            )

            OutlinedTextField(
                value = expectedSalaryText,
                onValueChange = { expectedSalaryText = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text(s.expectedSalaryLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            DropdownWithOtherField(
                label = s.workingAreaLabel,
                value = preferredWorkingArea,
                options = HealthcareCatalog.workingAreas,
                onValueChange = { preferredWorkingArea = it },
                otherLabel = s.t("Enter Preferred Working Area", "पसंदीदा कार्य क्षेत्र लिखें"),
                testTag = "nurse_working_area_dropdown"
            )

            DropdownField(
                label = s.shiftLabel,
                selected = preferredShift,
                options = HealthcareCatalog.shiftOptions,
                onSelect = { preferredShift = it },
                testTag = "nurse_shift_dropdown"
            )

            // Multi-select Dropdown for all 20 Indian & Jharkhand Regional Languages
            MultiSelectDropdownField(
                label = s.languagesKnownLabel,
                selectedItems = selectedLanguages,
                options = HealthcareCatalog.allRegionalLanguages,
                onSelectionChange = { updated ->
                    selectedLanguagesCsv = updated.joinToString(",")
                },
                testTag = "nurse_languages_dropdown"
            )

            // 3. HOME ADDRESS & LOCATION
            SectionHeader(Icons.Default.Home, s.homeAddressSection)

            OutlinedTextField(
                value = completeAddress,
                onValueChange = { completeAddress = it },
                label = { Text(s.completeAddressLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("nurse_address_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField(
                    label = s.countryLabel,
                    selected = country,
                    options = HealthcareCatalog.countries,
                    onSelect = { country = it },
                    modifier = Modifier.weight(1f),
                    testTag = "nurse_country_dropdown"
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text(s.pinCodeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("nurse_pin_input")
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
                testTag = "nurse_state_dropdown"
            )

            DropdownWithOtherField(
                label = s.districtLabel,
                value = district,
                options = HealthcareCatalog.districtsForState(state),
                onValueChange = { district = it },
                otherLabel = s.t("Enter District Name", "जिला का नाम लिखें"),
                testTag = "nurse_district_dropdown"
            )

            DropdownWithOtherField(
                label = s.cityLabel,
                value = city,
                options = HealthcareCatalog.citiesForState(state),
                onValueChange = { city = it },
                otherLabel = s.t("Enter City Name", "शहर का नाम लिखें"),
                testTag = "nurse_city_dropdown"
            )

            LocationCaptureField(
                mapsLink = mapsLink,
                onMapsLinkChange = { mapsLink = it },
                onMessage = onMessage
            )

            // 4. GOVERNMENT ID
            SectionHeader(Icons.Default.Badge, s.governmentIdSection)

            DropdownField(
                label = s.govIdTypeLabel,
                selected = govIdType,
                options = HealthcareCatalog.governmentIdTypes,
                onSelect = { govIdType = it }
            )

            OutlinedTextField(
                value = govIdNumber,
                onValueChange = { govIdNumber = it },
                label = { Text(s.govIdNumberLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("nurse_gov_id_input")
            )

            // 5. DOCUMENT UPLOAD (All 14 Nurse Categories)
            SectionHeader(
                Icons.Default.CloudUpload,
                s.documentsSection,
                s.t(
                    "Attach Aadhaar/Voter/PAN/DL, passport photo, Nursing & Council certificates, Police verification",
                    "आधार/वोटर/पैन, पासपोर्ट फोटो, नर्सिंग प्रमाणपत्र और पुलिस सत्यापन अपलोड करें"
                )
            )

            DocumentUploadSection(
                categories = HealthcareCatalog.nurseDocumentCategories,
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
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = { consentChecked = it },
                        modifier = Modifier.testTag("nurse_consent_checkbox")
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
                    val exp = HealthcareCatalog.parseExperienceYears(experienceOption)
                    val sal = expectedSalaryText.toIntOrNull()
                    val idErr = ValidationUtils.validateGovernmentId(govIdType, govIdNumber)
                    validationError = when {
                        fullName.trim().length < 2 -> s.t("Please enter full name.", "कृपया पूरा नाम दर्ज करें।")
                        fatherName.trim().length < 2 -> s.t("Please enter father's name.", "कृपया पिता का नाम दर्ज करें।")
                        dateOfBirth.trim().length < 6 -> s.t("Please select date of birth.", "कृपया जन्म तिथि चुनें।")
                        !ValidationUtils.isValidIndianMobile(mobile) -> s.t("Enter a valid 10-digit Indian mobile number.", "कृपया 10 अंकों का मान्य मोबाइल नंबर दर्ज करें।")
                        councilRequired && councilRegNumber.trim().length < 3 -> s.t("Nursing Council Registration No. is required for $profession.", "$profession के लिए नर्सिंग काउंसिल पंजीकरण संख्या आवश्यक है।")
                        exp !in 0..60 -> s.t("Select valid years of experience.", "कृपया मान्य अनुभव वर्ष चुनें।")
                        selectedLanguages.isEmpty() -> s.t("Select at least one language known.", "कम से कम एक भाषा चुनें।")
                        preferredWorkingArea.trim().length < 2 -> s.t("Select or enter preferred working area.", "कृपया कार्य क्षेत्र चुनें या लिखें।")
                        sal == null || sal !in 0..500000 -> s.t("Enter a valid expected monthly salary.", "कृपया मान्य अपेक्षित वेतन दर्ज करें।")
                        completeAddress.trim().length < 4 -> s.t("Enter complete home address.", "कृपया पूरा घर का पता दर्ज करें।")
                        district.trim().length < 2 -> s.t("Select or enter district.", "कृपया जिला चुनें या लिखें।")
                        city.trim().length < 2 -> s.t("Select or enter city.", "कृपया शहर चुनें या लिखें।")
                        !ValidationUtils.isValidPinCode(pinCode) -> s.t("Enter a valid 6-digit PIN code.", "कृपया 6 अंकों का पिन कोड दर्ज करें।")
                        !ValidationUtils.isValidSafeMapsUrl(mapsLink) -> s.t("Maps link must start with https:// or http://", "मैप्स लिंक https:// से शुरू होना चाहिए")
                        idErr != null -> idErr
                        !consentChecked -> s.t("Please accept the mandatory registration consent.", "कृपया पंजीकरण सहमति स्वीकार करें।")
                        else -> null
                    }
                    if (validationError == null) {
                        onSubmit(
                            fullName, fatherName, dateOfBirth, gender, mobile,
                            alternateMobile, emergencyContact, completeAddress,
                            profession, councilRegNumber, exp, selectedLanguages.toList(),
                            preferredWorkingArea, sal!!, preferredShift,
                            country, state, district, city, pinCode, mapsLink,
                            govIdType, govIdNumber, drafts, profilePhotoDraft
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("nurse_register_submit_button")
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
                    text = s.t("Submit Nurse Application", "नर्स आवेदन जमा करें"),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
