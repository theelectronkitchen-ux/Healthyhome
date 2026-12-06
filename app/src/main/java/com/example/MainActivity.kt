package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.auth.isBootstrappedAdmin
import com.example.data.auth.isFirebaseInitialized
import com.example.data.auth.signOutUser
import com.example.data.local.LanguagePreferences
import com.example.data.local.LocalCacheDatabase
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.effectiveAccountStatus
import com.example.data.remote.UiState
import com.example.data.repository.HealthcareRepository
import com.example.i18n.AppLanguage
import com.example.i18n.BilingualStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BrandSplashLoadingScreen
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.SuspendedAccountScreen
import com.example.ui.components.screenTransitionSpec
import androidx.compose.runtime.produceState
import com.example.ui.screens.AccountTypeSelectionScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthRoleScreen
import com.example.ui.screens.NurseDashboardScreen
import com.example.ui.screens.NurseRegistrationScreen
import com.example.ui.screens.PatientDashboardScreen
import com.example.ui.screens.PatientRegistrationScreen
import com.example.ui.theme.HealthyHomeTheme
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.ThemeController
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.HealthyHomeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthyHomeAppRoot()
        }
    }
}

private enum class AppWorkspaceRoute {
    ADMIN_DASHBOARD,
    ACCOUNT_RESTRICTED,
    ACCOUNT_TYPE_SELECTION,
    LOADING,
    ERROR_PATIENT_REG,
    ADD_FAMILY_PATIENT,
    NURSE_REGISTRATION,
    NURSE_DASHBOARD,
    PATIENT_REGISTRATION,
    PATIENT_DASHBOARD
}

@Composable
fun HealthyHomeAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val selectedRoleIntent by prefs.pendingRoleFlow.collectAsStateWithLifecycle(initialValue = "PATIENT")
    val themeMode by prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val authFlow = remember(firebaseReady) {
        if (firebaseReady) Firebase.auth.authStateFlow() else flowOf(null)
    }
    val initialUser = remember(firebaseReady) {
        if (firebaseReady) Firebase.auth.currentUser else null
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)
    var requireAccountTypeStepAfterOtp by rememberSaveable { mutableStateOf(false) }

    val toggleLanguage: () -> Unit = {
        val next = if (language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        scope.launch { prefs.setLanguage(next) }
    }

    val themeController = remember(themeMode) {
        ThemeController(
            currentMode = themeMode,
            onSelectMode = { mode -> scope.launch { prefs.setThemeMode(mode) } }
        )
    }

    CompositionLocalProvider(
        LocalAppStrings provides BilingualStrings(language),
        LocalThemeController provides themeController
    ) {
        HealthyHomeTheme(themeMode = themeMode) {
            AnimatedContent(
                targetState = currentUser?.uid,
                transitionSpec = { screenTransitionSpec() },
                label = "root_auth_transition"
            ) { activeUid ->
                val user = currentUser
                if (activeUid == null || user == null) {
                    AuthRoleScreen(
                        currentLanguage = language,
                        selectedRole = selectedRoleIntent,
                        onSelectRole = { role -> scope.launch { prefs.setPendingRole(role) } },
                        onToggleLanguage = toggleLanguage,
                        onAuthSuccess = { requireAccountTypeStepAfterOtp = false },
                        onOtpAuthSuccess = { requireAccountTypeStepAfterOtp = true }
                    )
                } else {
                    val isBootstrappedAdmin = user.isBootstrappedAdmin()
                    // Resolve dynamic /admins/{uid} record so Admin accounts with rotated phone numbers
                    // bypass Account Type Selection and route straight to Admin Dashboard.
                    val adminResolution by produceState<Boolean?>(
                        initialValue = if (isBootstrappedAdmin) true else null,
                        key1 = activeUid,
                        key2 = isBootstrappedAdmin
                    ) {
                        if (isBootstrappedAdmin) {
                            value = true
                        } else {
                            value = runCatching {
                                val databaseId = context.getString(R.string.firestore_database_id)
                                FirebaseFirestore.getInstance(databaseId)
                                    .collection("admins")
                                    .document(activeUid)
                                    .get()
                                    .await()
                                    .exists()
                            }.getOrDefault(false)
                        }
                    }

                    val resolvedIsAdmin = adminResolution
                    if (resolvedIsAdmin == null) {
                        ConfirmExitBackHandler()
                        BrandSplashLoadingScreen()
                    } else {
                        // Strictly keyed by UID & admin privilege so account switches tear down listeners cleanly
                        key(activeUid, resolvedIsAdmin) {
                            AuthenticatedSessionHost(
                                uid = activeUid,
                                isAdminUser = resolvedIsAdmin,
                                verifiedPhoneE164 = user.phoneNumber.orEmpty(),
                                verifiedEmail = user.email.orEmpty(),
                                requireAccountTypeStep = requireAccountTypeStepAfterOtp && !resolvedIsAdmin,
                                onConsumeAccountTypeStep = { requireAccountTypeStepAfterOtp = false },
                                initialRoleIntent = selectedRoleIntent,
                                currentLanguage = language,
                                onToggleLanguage = toggleLanguage,
                                onUpdateRoleIntent = { role -> scope.launch { prefs.setPendingRole(role) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedSessionHost(
    uid: String,
    isAdminUser: Boolean,
    verifiedPhoneE164: String,
    verifiedEmail: String,
    requireAccountTypeStep: Boolean,
    onConsumeAccountTypeStep: () -> Unit,
    initialRoleIntent: String,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onUpdateRoleIntent: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HealthyHomeViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val cacheDao = LocalCacheDatabase.getInstance(app).cachedBookingDao()
                HealthyHomeViewModel(
                    repository = HealthcareRepository(db, cacheDao),
                    currentUserId = uid,
                    isAdminUser = isAdminUser
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val patientProfiles by viewModel.patientProfiles.collectAsStateWithLifecycle()
    val caregiverProfile by viewModel.caregiverProfile.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(currentLanguage) {
        viewModel.syncLanguagePreference(currentLanguage.code)
    }

    val currentProfile = (profileState as? UiState.Success)?.data

    LaunchedEffect(uid, isAdminUser, currentProfile?.role) {
        com.example.data.notifications.LocalNotificationDispatcher.ensureChannels(context.applicationContext)
        com.example.data.notifications.LocalNotificationDispatcher.syncCurrentFcmToken(
            context = context.applicationContext,
            role = if (isAdminUser) "ADMIN" else (currentProfile?.role ?: "USER")
        )
    }

    // For authorized Admin only, allow toggling between Admin Dashboard and inspecting Patient/Nurse views.
    // Regular users are strictly locked to their own registered role.
    var adminWorkspaceOverride by rememberSaveable { mutableStateOf(if (isAdminUser) "ADMIN" else "AUTO") }
    var addingFamilyPatient by rememberSaveable { mutableStateOf(false) }
    var hasPickedAccountType by rememberSaveable(uid) { mutableStateOf(false) }

    val handleSignOut: () -> Unit = {
        onConsumeAccountTypeStep()
        signOutUser(credentialManager, scope)
    }

    val restrictedStatusInfo: Pair<String, String>? = remember(isAdminUser, currentProfile, caregiverProfile, patientProfiles) {
        if (isAdminUser) {
            null
        } else {
            val userStatus = currentProfile?.effectiveAccountStatus ?: ProfileAccountStatus.ACTIVE
            val nurseStatus = caregiverProfile?.effectiveAccountStatus ?: ProfileAccountStatus.ACTIVE
            val allPatientsRestricted = patientProfiles.isNotEmpty() &&
                patientProfiles.all { it.effectiveAccountStatus != ProfileAccountStatus.ACTIVE }
            when {
                userStatus != ProfileAccountStatus.ACTIVE ->
                    userStatus to (currentProfile?.statusReason.orEmpty())
                nurseStatus != ProfileAccountStatus.ACTIVE ->
                    nurseStatus to (caregiverProfile?.statusReason.orEmpty())
                allPatientsRestricted -> {
                    val primary = patientProfiles.first()
                    primary.effectiveAccountStatus to primary.statusReason
                }
                else -> null
            }
        }
    }

    val route = remember(
        isAdminUser,
        adminWorkspaceOverride,
        profileState,
        addingFamilyPatient,
        caregiverProfile,
        patientProfiles,
        initialRoleIntent,
        restrictedStatusInfo,
        hasPickedAccountType,
        requireAccountTypeStep
    ) {
        if (isAdminUser && adminWorkspaceOverride == "ADMIN") {
            AppWorkspaceRoute.ADMIN_DASHBOARD
        } else if (restrictedStatusInfo != null) {
            AppWorkspaceRoute.ACCOUNT_RESTRICTED
        } else {
            when (val state = profileState) {
                is UiState.Loading -> AppWorkspaceRoute.LOADING
                is UiState.Error -> AppWorkspaceRoute.ERROR_PATIENT_REG
                is UiState.Success -> {
                    val profile = state.data
                    val hasAnyRegistration = (profile?.registrationComplete == true) ||
                        patientProfiles.isNotEmpty() ||
                        caregiverProfile != null
                    val needsAccountTypeStep = !isAdminUser &&
                        !hasPickedAccountType &&
                        (requireAccountTypeStep || !hasAnyRegistration)
                    val effectiveRole = when {
                        isAdminUser && adminWorkspaceOverride == "PATIENT" -> "PATIENT"
                        isAdminUser && adminWorkspaceOverride == "NURSE" -> "NURSE"
                        profile != null && profile.registrationComplete -> profile.role
                        caregiverProfile != null && patientProfiles.isEmpty() -> "NURSE"
                        patientProfiles.isNotEmpty() && caregiverProfile == null -> "PATIENT"
                        else -> initialRoleIntent
                    }
                    when {
                        needsAccountTypeStep -> AppWorkspaceRoute.ACCOUNT_TYPE_SELECTION
                        addingFamilyPatient -> AppWorkspaceRoute.ADD_FAMILY_PATIENT
                        effectiveRole == "NURSE" && caregiverProfile == null -> AppWorkspaceRoute.NURSE_REGISTRATION
                        effectiveRole == "NURSE" -> AppWorkspaceRoute.NURSE_DASHBOARD
                        patientProfiles.isEmpty() && (profile == null || !profile.registrationComplete) -> AppWorkspaceRoute.PATIENT_REGISTRATION
                        else -> AppWorkspaceRoute.PATIENT_DASHBOARD
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = route,
                transitionSpec = { screenTransitionSpec() },
                label = "workspace_route_transition"
            ) { currentRoute ->
                when (currentRoute) {
                    AppWorkspaceRoute.ADMIN_DASHBOARD -> {
                        AdminDashboardScreen(
                            viewModel = viewModel,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            onOpenPatientWorkspace = { adminWorkspaceOverride = "PATIENT" },
                            onOpenNurseWorkspace = { adminWorkspaceOverride = "NURSE" },
                            onSignOut = handleSignOut
                        )
                    }

                    AppWorkspaceRoute.ACCOUNT_RESTRICTED -> {
                        val (acctStatus, reason) = restrictedStatusInfo
                            ?: (ProfileAccountStatus.SUSPENDED to "")
                        SuspendedAccountScreen(
                            accountStatus = acctStatus,
                            reason = reason,
                            companySettings = companySettings,
                            onSignOut = handleSignOut
                        )
                    }

                    AppWorkspaceRoute.ACCOUNT_TYPE_SELECTION -> {
                        AccountTypeSelectionScreen(
                            verifiedPhoneE164 = verifiedPhoneE164,
                            verifiedEmail = verifiedEmail,
                            existingProfileRole = currentProfile?.role,
                            registrationComplete = currentProfile?.registrationComplete == true,
                            hasPatientProfile = patientProfiles.isNotEmpty(),
                            hasCaregiverProfile = caregiverProfile != null,
                            nurseVerificationStatus = caregiverProfile?.verificationStatus,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            onSelectPatient = {
                                onUpdateRoleIntent("PATIENT")
                                hasPickedAccountType = true
                                onConsumeAccountTypeStep()
                            },
                            onSelectNurse = {
                                onUpdateRoleIntent("NURSE")
                                hasPickedAccountType = true
                                onConsumeAccountTypeStep()
                            },
                            onSignOut = handleSignOut
                        )
                    }

                    AppWorkspaceRoute.LOADING -> {
                        ConfirmExitBackHandler()
                        BrandSplashLoadingScreen()
                    }

                    AppWorkspaceRoute.ERROR_PATIENT_REG -> {
                        PatientRegistrationScreen(
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            isBusy = isBusy,
                            isAddingFamilyMember = false,
                            onBack = if (isAdminUser) ({ adminWorkspaceOverride = "ADMIN" }) else null,
                            onSwitchToNurse = { onUpdateRoleIntent("NURSE") },
                            onMessage = viewModel::showToast,
                            onSubmit = { fullName, age, gender, mobile, alt, addr, country, st, dist, city, pin, maps, svc, cond, dt, shift, lang, instr, idType, idNum, docs, photoDraft ->
                                viewModel.registerPatient(
                                    fullName, age, gender, mobile, alt, addr, country, st, dist,
                                    city, pin, maps, svc, cond, dt, shift, lang, instr, idType,
                                    idNum, docs, currentLanguage.code, photoDraft
                                ) {}
                            }
                        )
                    }

                    AppWorkspaceRoute.ADD_FAMILY_PATIENT -> {
                        PatientRegistrationScreen(
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            isBusy = isBusy,
                            isAddingFamilyMember = true,
                            onBack = { addingFamilyPatient = false },
                            onSwitchToNurse = null,
                            onMessage = viewModel::showToast,
                            onSubmit = { fullName, age, gender, mobile, alt, addr, country, st, dist, city, pin, maps, svc, cond, dt, shift, lang, instr, idType, idNum, docs, photoDraft ->
                                viewModel.registerPatient(
                                    fullName, age, gender, mobile, alt, addr, country, st, dist,
                                    city, pin, maps, svc, cond, dt, shift, lang, instr, idType,
                                    idNum, docs, currentLanguage.code, photoDraft
                                ) { addingFamilyPatient = false }
                            }
                        )
                    }

                    AppWorkspaceRoute.NURSE_REGISTRATION -> {
                        NurseRegistrationScreen(
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            isBusy = isBusy,
                            onBack = if (isAdminUser) {
                                { adminWorkspaceOverride = "ADMIN" }
                            } else {
                                { hasPickedAccountType = false }
                            },
                            onSwitchToPatient = if (currentProfile == null || !currentProfile.registrationComplete) {
                                {
                                    onUpdateRoleIntent("PATIENT")
                                    if (isAdminUser) adminWorkspaceOverride = "PATIENT"
                                }
                            } else null,
                            onMessage = viewModel::showToast,
                            onSubmit = { fullName, father, dob, gender, mobile, alt, emerg, addr, prof, council, exp, langs, area, salary, shift, country, st, dist, city, pin, maps, idType, idNum, docs, photoDraft ->
                                viewModel.registerCaregiver(
                                    fullName, father, dob, gender, mobile, alt, emerg, addr,
                                    prof, council, exp, langs, area, salary, shift, country,
                                    st, dist, city, pin, maps, idType, idNum, docs, currentLanguage.code,
                                    photoDraft
                                ) {}
                            }
                        )
                    }

                    AppWorkspaceRoute.NURSE_DASHBOARD -> {
                        NurseDashboardScreen(
                            viewModel = viewModel,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            onOpenAdminPortal = if (isAdminUser) ({ adminWorkspaceOverride = "ADMIN" }) else null,
                            onSignOut = handleSignOut
                        )
                    }

                    AppWorkspaceRoute.PATIENT_REGISTRATION -> {
                        PatientRegistrationScreen(
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            isBusy = isBusy,
                            isAddingFamilyMember = false,
                            onBack = if (isAdminUser) {
                                { adminWorkspaceOverride = "ADMIN" }
                            } else {
                                { hasPickedAccountType = false }
                            },
                            onSwitchToNurse = if (currentProfile == null || !currentProfile.registrationComplete) {
                                {
                                    onUpdateRoleIntent("NURSE")
                                    if (isAdminUser) adminWorkspaceOverride = "NURSE"
                                }
                            } else null,
                            onMessage = viewModel::showToast,
                            onSubmit = { fullName, age, gender, mobile, alt, addr, country, st, dist, city, pin, maps, svc, cond, dt, shift, lang, instr, idType, idNum, docs, photoDraft ->
                                viewModel.registerPatient(
                                    fullName, age, gender, mobile, alt, addr, country, st, dist,
                                    city, pin, maps, svc, cond, dt, shift, lang, instr, idType,
                                    idNum, docs, currentLanguage.code, photoDraft
                                ) {}
                            }
                        )
                    }

                    AppWorkspaceRoute.PATIENT_DASHBOARD -> {
                        PatientDashboardScreen(
                            viewModel = viewModel,
                            currentLanguage = currentLanguage,
                            onToggleLanguage = onToggleLanguage,
                            onAddFamilyPatient = { addingFamilyPatient = true },
                            onOpenAdminPortal = if (isAdminUser) ({ adminWorkspaceOverride = "ADMIN" }) else null,
                            onSignOut = handleSignOut
                        )
                    }
                }
            }
        }
    }
}
