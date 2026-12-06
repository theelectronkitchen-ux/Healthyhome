package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedBookingEntity
import com.example.data.model.AppNotification
import com.example.data.model.AppWallpaper
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanySettings
import com.example.data.model.HealthcareService
import com.example.data.model.MedicineOrder
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.PendingServiceImageDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.ServiceBooking
import com.example.data.model.ServiceImageUploadState
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePriceHistory
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.model.SupportComplaint
import com.example.data.model.UserDocument
import com.example.data.model.UserProfile
import com.example.data.model.WallpaperConstraints
import com.example.data.model.WallpaperUploadState
import com.example.data.remote.UiState
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.HealthcareRepository
import com.example.data.util.ProfilePictureStorageHelper
import com.example.data.util.ServiceImageStorageHelper
import com.example.data.util.UploadedProfilePhotoAsset
import com.example.data.util.UploadedServiceImageAsset
import com.example.data.util.WallpaperStorageHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HealthyHomeViewModel(
    private val repository: HealthcareRepository,
    val currentUserId: String,
    val isAdminUser: Boolean
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _wallpaperUploadState = MutableStateFlow(WallpaperUploadState())
    val wallpaperUploadState: StateFlow<WallpaperUploadState> = _wallpaperUploadState.asStateFlow()

    private val _profilePhotoUploadState = MutableStateFlow(ProfilePhotoUploadState())
    val profilePhotoUploadState: StateFlow<ProfilePhotoUploadState> = _profilePhotoUploadState.asStateFlow()

    private val _serviceImageUploadState = MutableStateFlow(ServiceImageUploadState())
    val serviceImageUploadState: StateFlow<ServiceImageUploadState> = _serviceImageUploadState.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w("HealthyHomeVM", "Stream error ($tag)", root)
                emit(UiState.Error(root.message ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<List<T>>.toSafeList(tag: String): StateFlow<List<T>> =
        catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w("HealthyHomeVM", "List stream error ($tag)", root)
            emit(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toSafeUiState("user_profile")

    val patientProfiles: StateFlow<List<PatientProfile>> =
        repository.observePatientProfiles(currentUserId).toSafeList("patient_profiles")

    val caregiverProfile: StateFlow<CaregiverProfile?> =
        repository.observeCaregiverProfile(currentUserId)
            .catch { error ->
                unwrapFirestoreError(error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myDocuments: StateFlow<List<UserDocument>> =
        repository.observeUserDocuments(currentUserId).toSafeList("my_documents")

    val patientBookings: StateFlow<List<ServiceBooking>> =
        repository.observePatientBookings(currentUserId).toSafeList("patient_bookings")

    val cachedBookings: StateFlow<List<CachedBookingEntity>> =
        repository.observeCachedBookings(currentUserId).toSafeList("cached_bookings")

    val nurseBookings: StateFlow<List<ServiceBooking>> =
        repository.observeNurseBookings(currentUserId).toSafeList("nurse_bookings")

    val nurseAttendance: StateFlow<List<AttendanceRecord>> =
        repository.observeNurseAttendance(currentUserId).toSafeList("nurse_attendance")

    val myMedicineOrders: StateFlow<List<MedicineOrder>> =
        repository.observePatientMedicineOrders(currentUserId).toSafeList("medicine_orders")

    val myNotifications: StateFlow<List<AppNotification>> =
        repository.observeNotifications(currentUserId).toSafeList("notifications")

    val myComplaints: StateFlow<List<SupportComplaint>> =
        repository.observeComplaints(currentUserId).toSafeList("complaints")

    val companySettings: StateFlow<CompanySettings> =
        repository.observeCompanySettings(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CompanySettings())

    // Admin-only streams (only subscribed when isAdminUser == true)
    val allPatients: StateFlow<List<PatientProfile>> =
        (if (isAdminUser) repository.observeAllPatientProfiles(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_patients")

    val allCaregivers: StateFlow<List<CaregiverProfile>> =
        (if (isAdminUser) repository.observeAllCaregivers(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_caregivers")

    val allDocuments: StateFlow<List<UserDocument>> =
        (if (isAdminUser) repository.observeAllDocuments(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_documents")

    val allBookings: StateFlow<List<ServiceBooking>> =
        (if (isAdminUser) repository.observeAllBookings(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_bookings")

    val allMedicineOrders: StateFlow<List<MedicineOrder>> =
        (if (isAdminUser) repository.observeAllMedicineOrders(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_medicine_orders")

    val allComplaints: StateFlow<List<SupportComplaint>> =
        (if (isAdminUser) repository.observeAllComplaints(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_complaints")

    val auditLogs: StateFlow<List<AuditLog>> =
        (if (isAdminUser) repository.observeAuditLogs(currentUserId) else flowOf(emptyList()))
            .toSafeList("audit_logs")

    val allWallpapers: StateFlow<List<AppWallpaper>> =
        (if (isAdminUser) repository.observeAllWallpapers(currentUserId) else flowOf(emptyList()))
            .toSafeList("wallpapers")

    // Active Admin-managed wallpapers available to all signed-in roles (Patient, Nurse, Admin)
    val activeWallpapers: StateFlow<List<AppWallpaper>> =
        repository.observeActiveWallpapers(currentUserId)
            .toSafeList("active_wallpapers")

    // Dynamic Service & Pricing Management streams
    val allServices: StateFlow<List<HealthcareService>> =
        (if (isAdminUser) repository.observeAllServices(currentUserId) else flowOf(emptyList()))
            .toSafeList("all_services")

    val publishedServices: StateFlow<List<HealthcareService>> =
        repository.observePublishedServices(currentUserId)
            .toSafeList("published_services")

    val servicePriceHistory: StateFlow<List<ServicePriceHistory>> =
        (if (isAdminUser) repository.observeServicePriceHistory(currentUserId) else flowOf(emptyList()))
            .toSafeList("service_price_history")

    // Phase 3-12 Duty, Geofencing, Breaks, Corrections, Location Changes & Payroll streams
    val nurseDutyAssignments: StateFlow<List<com.example.data.model.DutyAssignment>> =
        repository.dutyPayroll.observeNurseDutyAssignments(currentUserId).toSafeList("nurse_duty_assignments")

    val allDutyAssignments: StateFlow<List<com.example.data.model.DutyAssignment>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllDutyAssignments() else flowOf(emptyList()))
            .toSafeList("all_duty_assignments")

    val allAttendanceRecords: StateFlow<List<AttendanceRecord>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllAttendance() else flowOf(emptyList()))
            .toSafeList("all_attendance")

    val nurseGeofenceEvents: StateFlow<List<com.example.data.model.GeofenceEvent>> =
        repository.dutyPayroll.observeNurseGeofenceEvents(currentUserId).toSafeList("nurse_geofence_events")

    val allGeofenceEvents: StateFlow<List<com.example.data.model.GeofenceEvent>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllGeofenceEvents() else flowOf(emptyList()))
            .toSafeList("all_geofence_events")

    val nurseBreakRequests: StateFlow<List<com.example.data.model.DutyBreakRequest>> =
        repository.dutyPayroll.observeNurseBreakRequests(currentUserId).toSafeList("nurse_break_requests")

    val allBreakRequests: StateFlow<List<com.example.data.model.DutyBreakRequest>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllBreakRequests() else flowOf(emptyList()))
            .toSafeList("all_break_requests")

    val nurseAttendanceCorrections: StateFlow<List<com.example.data.model.AttendanceCorrection>> =
        repository.dutyPayroll.observeNurseCorrections(currentUserId).toSafeList("nurse_corrections")

    val allAttendanceCorrections: StateFlow<List<com.example.data.model.AttendanceCorrection>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllCorrections() else flowOf(emptyList()))
            .toSafeList("all_corrections")

    val patientLocationChanges: StateFlow<List<com.example.data.model.BookingLocationChangeRequest>> =
        repository.dutyPayroll.observePatientLocationChanges(currentUserId).toSafeList("patient_location_changes")

    val allLocationChanges: StateFlow<List<com.example.data.model.BookingLocationChangeRequest>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllLocationChanges() else flowOf(emptyList()))
            .toSafeList("all_location_changes")

    val nursePayrolls: StateFlow<List<com.example.data.model.PayrollRecord>> =
        repository.dutyPayroll.observeNursePayrolls(currentUserId).toSafeList("nurse_payrolls")

    val allPayrolls: StateFlow<List<com.example.data.model.PayrollRecord>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllPayrolls() else flowOf(emptyList()))
            .toSafeList("all_payrolls")

    val nurseSalaryPayments: StateFlow<List<com.example.data.model.SalaryPayment>> =
        repository.dutyPayroll.observeNurseSalaryPayments(currentUserId).toSafeList("nurse_salary_payments")

    val allSalaryPayments: StateFlow<List<com.example.data.model.SalaryPayment>> =
        (if (isAdminUser) repository.dutyPayroll.observeAllSalaryPayments() else flowOf(emptyList()))
            .toSafeList("all_salary_payments")

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun syncLanguagePreference(langCode: String) {
        viewModelScope.launch {
            repository.updateProfileLanguage(currentUserId, langCode)
        }
    }

    fun registerPatient(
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
        preferredAppLang: String,
        profilePhotoDraft: PendingProfilePhotoDraft? = null,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            var uploadedPhotoUrl = ""
            var uploadedStoragePath = ""
            var photoWarning: String? = null

            if (profilePhotoDraft != null) {
                _profilePhotoUploadState.value = ProfilePhotoUploadState(
                    inProgress = true,
                    progress = 0.08f,
                    statusLabel = "Uploading profile picture..."
                )
                val uploadRes: Result<UploadedProfilePhotoAsset> = ProfilePictureStorageHelper.uploadProfilePicture(
                    role = "PATIENT",
                    uid = currentUserId,
                    draft = profilePhotoDraft
                ) { fraction ->
                    _profilePhotoUploadState.value = ProfilePhotoUploadState(
                        inProgress = true,
                        progress = fraction,
                        statusLabel = "Uploading profile picture (${(fraction * 100).toInt()}%)..."
                    )
                }
                uploadRes.onSuccess { asset: UploadedProfilePhotoAsset ->
                    uploadedPhotoUrl = asset.photoUrl
                    uploadedStoragePath = asset.storagePath
                }.onFailure { err: Throwable ->
                    photoWarning = err.localizedMessage ?: "Profile photo upload skipped"
                }
                _profilePhotoUploadState.value = ProfilePhotoUploadState()
            }

            val result = repository.registerPatientProfile(
                fullName, age, gender, mobile, alternateMobile, completeAddress,
                country, state, district, city, pinCode, mapsLink, serviceRequired,
                medicalCondition, preferredStartDate, shiftPreference, preferredLanguage,
                additionalInstructions, govIdType, govIdRawNumber, documents, preferredAppLang,
                uploadedPhotoUrl, uploadedStoragePath
            )
            _busy.value = false
            result.onSuccess { code ->
                _toastMessage.value = if (photoWarning != null) {
                    "Registration successful! Patient ID: $code (Photo note: $photoWarning)"
                } else {
                    "Registration successful! Patient ID: $code"
                }
                onSuccess(code)
            }.onFailure { err ->
                if (uploadedStoragePath.isNotBlank()) {
                    ProfilePictureStorageHelper.deleteProfilePicture(uploadedStoragePath)
                }
                _toastMessage.value = err.localizedMessage ?: "Failed to complete patient registration"
            }
        }
    }

    fun updatePatient(
        patientId: String,
        fullName: String,
        age: Int,
        mobile: String,
        alternateMobile: String,
        completeAddress: String,
        city: String,
        district: String,
        state: String,
        pinCode: String,
        mapsLink: String,
        medicalCondition: String,
        additionalInstructions: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updatePatientProfile(
                patientId, fullName, age, mobile, alternateMobile, completeAddress,
                city, district, state, pinCode, mapsLink, medicalCondition, additionalInstructions
            )
            _busy.value = false
            result.onSuccess {
                _toastMessage.value = "Patient profile updated"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    fun registerCaregiver(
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
        preferredAppLang: String,
        profilePhotoDraft: PendingProfilePhotoDraft? = null,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            var uploadedPhotoUrl = ""
            var uploadedStoragePath = ""
            var photoWarning: String? = null

            if (profilePhotoDraft != null) {
                _profilePhotoUploadState.value = ProfilePhotoUploadState(
                    inProgress = true,
                    progress = 0.08f,
                    statusLabel = "Uploading profile picture..."
                )
                val uploadRes: Result<UploadedProfilePhotoAsset> = ProfilePictureStorageHelper.uploadProfilePicture(
                    role = "NURSE",
                    uid = currentUserId,
                    draft = profilePhotoDraft
                ) { fraction ->
                    _profilePhotoUploadState.value = ProfilePhotoUploadState(
                        inProgress = true,
                        progress = fraction,
                        statusLabel = "Uploading profile picture (${(fraction * 100).toInt()}%)..."
                    )
                }
                uploadRes.onSuccess { asset: UploadedProfilePhotoAsset ->
                    uploadedPhotoUrl = asset.photoUrl
                    uploadedStoragePath = asset.storagePath
                }.onFailure { err: Throwable ->
                    photoWarning = err.localizedMessage ?: "Profile photo upload skipped"
                }
                _profilePhotoUploadState.value = ProfilePhotoUploadState()
            }

            val result = repository.registerCaregiverProfile(
                fullName, fatherName, dateOfBirth, gender, mobile, alternateMobile,
                emergencyContact, completeAddress, profession, councilRegNumber,
                yearsExperience, languagesKnown, preferredWorkingArea, expectedSalary,
                preferredShift, country, state, district, city, pinCode, mapsLink,
                govIdType, govIdRawNumber, documents, preferredAppLang,
                uploadedPhotoUrl, uploadedStoragePath
            )
            _busy.value = false
            result.onSuccess { code ->
                _toastMessage.value = if (photoWarning != null) {
                    "Application submitted! Nurse ID: $code (Photo note: $photoWarning)"
                } else {
                    "Application submitted! Nurse ID: $code (Pending Admin Verification)"
                }
                onSuccess(code)
            }.onFailure { err ->
                if (uploadedStoragePath.isNotBlank()) {
                    ProfilePictureStorageHelper.deleteProfilePicture(uploadedStoragePath)
                }
                _toastMessage.value = err.localizedMessage ?: "Failed to submit nurse registration"
            }
        }
    }

    fun updatePatientProfilePhoto(patient: PatientProfile, draft: PendingProfilePhotoDraft) {
        if (patient.userId != currentUserId) {
            _toastMessage.value = "You can only update your own profile picture."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            _profilePhotoUploadState.value = ProfilePhotoUploadState(
                inProgress = true,
                progress = 0.08f,
                statusLabel = "Uploading profile picture..."
            )
            val storageRes: Result<UploadedProfilePhotoAsset> = ProfilePictureStorageHelper.uploadProfilePicture(
                role = "PATIENT",
                uid = currentUserId,
                draft = draft
            ) { fraction ->
                _profilePhotoUploadState.value = ProfilePhotoUploadState(
                    inProgress = true,
                    progress = fraction,
                    statusLabel = "Uploading profile picture (${(fraction * 100).toInt()}%)..."
                )
            }
            storageRes.onSuccess { asset: UploadedProfilePhotoAsset ->
                val saveRes = repository.updatePatientProfilePhoto(patient, asset.photoUrl, asset.storagePath)
                saveRes.onSuccess {
                    _toastMessage.value = "Profile picture updated successfully."
                }.onFailure { err: Throwable ->
                    ProfilePictureStorageHelper.deleteProfilePicture(asset.storagePath)
                    _toastMessage.value = err.localizedMessage ?: "Failed to save profile picture."
                }
            }.onFailure { err: Throwable ->
                _toastMessage.value = err.localizedMessage ?: "Failed to upload profile picture."
            }
            _profilePhotoUploadState.value = ProfilePhotoUploadState()
            _busy.value = false
        }
    }

    fun updateNurseProfilePhoto(nurse: CaregiverProfile, draft: PendingProfilePhotoDraft) {
        if (nurse.userId != currentUserId) {
            _toastMessage.value = "You can only update your own profile picture."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            _profilePhotoUploadState.value = ProfilePhotoUploadState(
                inProgress = true,
                progress = 0.08f,
                statusLabel = "Uploading profile picture..."
            )
            val storageRes: Result<UploadedProfilePhotoAsset> = ProfilePictureStorageHelper.uploadProfilePicture(
                role = "NURSE",
                uid = currentUserId,
                draft = draft
            ) { fraction ->
                _profilePhotoUploadState.value = ProfilePhotoUploadState(
                    inProgress = true,
                    progress = fraction,
                    statusLabel = "Uploading profile picture (${(fraction * 100).toInt()}%)..."
                )
            }
            storageRes.onSuccess { asset: UploadedProfilePhotoAsset ->
                val saveRes = repository.updateCaregiverProfilePhoto(nurse, asset.photoUrl, asset.storagePath)
                saveRes.onSuccess {
                    _toastMessage.value = "Profile picture updated successfully."
                }.onFailure { err: Throwable ->
                    ProfilePictureStorageHelper.deleteProfilePicture(asset.storagePath)
                    _toastMessage.value = err.localizedMessage ?: "Failed to save profile picture."
                }
            }.onFailure { err: Throwable ->
                _toastMessage.value = err.localizedMessage ?: "Failed to upload profile picture."
            }
            _profilePhotoUploadState.value = ProfilePhotoUploadState()
            _busy.value = false
        }
    }

    fun uploadAdditionalDocument(ownerRole: String, relatedProfileId: String, draft: PendingDocumentDraft) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.uploadDocument(currentUserId, ownerRole, relatedProfileId, draft)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Document uploaded for verification" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Document upload failed" }
        }
    }

    fun reuploadDocument(docId: String, draft: PendingDocumentDraft) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.reuploadDocument(docId, draft)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Document re-uploaded (Pending Review)" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Re-upload failed" }
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            val res = repository.deleteDocument(docId)
            res.onSuccess { _toastMessage.value = "Document deleted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Cannot delete verified document" }
        }
    }

    fun createBooking(
        patient: PatientProfile,
        serviceName: String,
        serviceAddress: String,
        mapsLink: String,
        startDate: String,
        preferredShift: String,
        durationDays: Int,
        medicalRequirements: String,
        additionalInstructions: String,
        paymentMethod: String,
        estimatedServiceAmount: Int,
        structuredLocation: com.example.data.model.StructuredServiceLocation? = null,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createBooking(
                patient, serviceName, serviceAddress, mapsLink, startDate,
                preferredShift, durationDays, medicalRequirements,
                additionalInstructions, paymentMethod, estimatedServiceAmount,
                structuredLocation
            )
            _busy.value = false
            res.onSuccess { code ->
                _toastMessage.value = "Booking $code created (PENDING Admin approval)"
                onSuccess(code)
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to create booking"
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            val res = repository.patientCancelBooking(bookingId)
            res.onSuccess { _toastMessage.value = "Booking cancelled" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to cancel booking" }
        }
    }

    fun submitPaymentProof(
        bookingId: String,
        paymentMethod: String,
        upiReference: String,
        screenshotBase64: String,
        notes: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.patientSubmitPaymentProof(
                bookingId, paymentMethod, upiReference, screenshotBase64, notes
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Payment submitted! Status: Pending Admin Verification"
                onDone()
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to submit payment proof. Please try again."
                _toastMessage.value = message
                onError(message)
            }
        }
    }

    fun submitReview(bookingId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            val res = repository.patientSubmitReview(bookingId, rating, comment)
            res.onSuccess { _toastMessage.value = "Thank you for your review!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save review" }
        }
    }

    fun createMedicineOrder(
        patientName: String,
        deliveryAddress: String,
        medicineList: String,
        prescriptionDraft: PendingDocumentDraft?,
        notes: String,
        paymentMethod: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createMedicineOrder(
                patientName, deliveryAddress, medicineList, prescriptionDraft, notes, paymentMethod
            )
            _busy.value = false
            res.onSuccess { code ->
                _toastMessage.value = "Medicine order $code submitted"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Order failed"
            }
        }
    }

    fun submitComplaint(userRole: String, subject: String, description: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.submitComplaint(userRole, subject, description)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Support ticket submitted"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to submit support request"
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    // Nurse actions
    fun toggleAvailability(available: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleNurseAvailability(currentUserId, available)
            res.onSuccess {
                _toastMessage.value = if (available) "You are now AVAILABLE for duty" else "Marked UNAVAILABLE"
            }.onFailure {
                _toastMessage.value = "Only admin-verified nurses can toggle duty availability"
            }
        }
    }

    fun startDuty(booking: ServiceBooking) {
        viewModelScope.launch {
            val res = repository.nurseStartDuty(booking)
            res.onSuccess { _toastMessage.value = "Service marked IN PROGRESS" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update duty" }
        }
    }

    fun checkIn(booking: ServiceBooking, notes: String) {
        viewModelScope.launch {
            val res = repository.nurseCheckIn(booking, notes)
            res.onSuccess { _toastMessage.value = "Attendance Checked In" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Check-in failed" }
        }
    }

    fun checkOut(attendanceId: String, notes: String) {
        viewModelScope.launch {
            val res = repository.nurseCheckOut(attendanceId, notes)
            res.onSuccess { _toastMessage.value = "Attendance Checked Out" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Check-out failed" }
        }
    }

    // Admin actions
    fun adminReviewCaregiver(nurseUid: String, status: String, remarks: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminReviewCaregiver(nurseUid, status, remarks)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Caregiver status updated to $status" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Admin update failed" }
        }
    }

    fun adminEditPatient(
        patient: PatientProfile,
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
        additionalInstructions: String,
        onDone: () -> Unit
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can edit profiles."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminEditPatientProfile(
                patient, fullName, age, gender, mobile, alternateMobile, completeAddress,
                city, district, state, pinCode, serviceRequired, medicalCondition,
                shiftPreference, additionalInstructions
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Patient profile ${patient.patientCode} updated."
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update patient profile."
            }
        }
    }

    fun adminEditCaregiver(
        nurse: CaregiverProfile,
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
        preferredShift: String,
        onDone: () -> Unit
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can edit profiles."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminEditCaregiverProfile(
                nurse, fullName, fatherName, mobile, alternateMobile, emergencyContact,
                completeAddress, city, district, state, pinCode, profession, councilRegNumber,
                yearsExperience, preferredWorkingArea, expectedSalary, dailySalaryRate, preferredShift
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Nurse profile ${nurse.nurseCode} updated."
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update nurse profile."
            }
        }
    }

    fun adminChangePatientStatus(
        patient: PatientProfile,
        newStatus: String,
        reason: String,
        onDone: () -> Unit
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can manage profile status."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminChangePatientAccountStatus(patient, newStatus, reason)
            _busy.value = false
            res.onSuccess {
                val label = when (newStatus) {
                    ProfileAccountStatus.SUSPENDED -> "suspended"
                    ProfileAccountStatus.ARCHIVED -> "archived"
                    ProfileAccountStatus.DELETED -> "moved to deleted (records preserved)"
                    else -> "reactivated"
                }
                _toastMessage.value = "Patient ${patient.fullName} $label."
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update patient status."
            }
        }
    }

    fun adminChangeCaregiverStatus(
        nurse: CaregiverProfile,
        newStatus: String,
        reason: String,
        onDone: () -> Unit
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can manage profile status."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminChangeCaregiverAccountStatus(nurse, newStatus, reason)
            _busy.value = false
            res.onSuccess {
                val label = when (newStatus) {
                    ProfileAccountStatus.SUSPENDED -> "suspended"
                    ProfileAccountStatus.ARCHIVED -> "archived"
                    ProfileAccountStatus.DELETED -> "moved to deleted (records preserved)"
                    else -> "reactivated"
                }
                _toastMessage.value = "Nurse ${nurse.fullName} $label."
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update nurse status."
            }
        }
    }

    fun adminVerifyDocument(doc: UserDocument, status: String, remarks: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminVerifyDocument(doc, status, remarks)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Document marked $status" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Document verification failed" }
        }
    }

    fun adminUpdateBooking(
        booking: ServiceBooking,
        newStatus: String,
        assignedNurse: CaregiverProfile?,
        adminNotes: String,
        serviceAmount: Int,
        additionalCharges: Int,
        discount: Int,
        paymentStatus: String,
        paymentNotes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminUpdateBooking(
                booking, newStatus, assignedNurse, adminNotes,
                serviceAmount, additionalCharges, discount,
                paymentStatus, paymentNotes, allBookings.value
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Booking ${booking.bookingCode} updated to $newStatus"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Booking update failed"
            }
        }
    }

    fun adminUpdateMedicineOrder(order: MedicineOrder, status: String, amount: Int, payStatus: String) {
        viewModelScope.launch {
            val res = repository.adminUpdateMedicineOrder(order, status, amount, payStatus)
            res.onSuccess { _toastMessage.value = "Medicine order updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminResolveComplaint(complaint: SupportComplaint, resolution: String, status: String) {
        viewModelScope.launch {
            val res = repository.adminResolveComplaint(complaint, resolution, status)
            res.onSuccess { _toastMessage.value = "Support ticket updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminSaveCompanySettings(settings: CompanySettings) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminUpdateCompanySettings(settings)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Company & UPI settings saved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save settings" }
        }
    }

    fun adminUploadPaymentQr(context: Context, imageUri: Uri) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin accounts can update the Payment QR code."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val current = companySettings.value
            val uploadRes = com.example.data.util.PaymentQrStorageHelper.uploadAdminQrImage(
                context = context,
                imageUri = imageUri,
                previousStoragePath = current.upiQrStoragePath
            )
            uploadRes.onSuccess { uploaded ->
                val saveRes = repository.adminUpdatePaymentQr(
                    currentSettings = current,
                    newQrImageUrl = uploaded.downloadUrl,
                    newQrStoragePath = uploaded.storagePath
                )
                saveRes.onSuccess {
                    _toastMessage.value = "Official Payment QR Code updated! Visible immediately to all patients."
                }.onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "QR uploaded, but failed to save settings."
                }
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to upload Payment QR image."
            }
            _busy.value = false
        }
    }

    fun adminRemovePaymentQr() {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin accounts can remove the Payment QR code."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val current = companySettings.value
            val oldPath = current.upiQrStoragePath
            val res = repository.adminUpdatePaymentQr(
                currentSettings = current,
                newQrImageUrl = "",
                newQrStoragePath = ""
            )
            if (res.isSuccess && oldPath.isNotBlank()) {
                com.example.data.util.PaymentQrStorageHelper.deleteStorageQrBestEffort(oldPath)
            }
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Payment QR Code removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to remove Payment QR Code." }
        }
    }

    // --- ADMIN WALLPAPER MANAGEMENT ---

    fun adminUploadWallpapers(context: Context, uris: List<Uri>) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin accounts can manage wallpapers."
            return
        }
        if (uris.isEmpty()) return

        viewModelScope.launch {
            val currentList = allWallpapers.value
            val remainingSlots = (WallpaperConstraints.MAX_WALLPAPERS - currentList.size).coerceAtLeast(0)
            if (remainingSlots <= 0) {
                _toastMessage.value = "Maximum ${WallpaperConstraints.MAX_WALLPAPERS} wallpapers reached. Delete or replace an existing image."
                return@launch
            }

            val toUpload = uris.take(remainingSlots)
            var nextSortOrder = (currentList.maxOfOrNull { it.sortOrder }?.toInt() ?: -1) + 1
            var successCount = 0
            var lastError: String? = null

            _busy.value = true
            toUpload.forEachIndexed { idx, uri ->
                _wallpaperUploadState.value = WallpaperUploadState(
                    inProgress = true,
                    progress = 0.05f,
                    statusLabel = "Uploading ${idx + 1} of ${toUpload.size}...",
                    currentIndex = idx + 1,
                    totalCount = toUpload.size
                )

                val storageRes = WallpaperStorageHelper.uploadWallpaperImage(context, uri) { fraction ->
                    _wallpaperUploadState.value = _wallpaperUploadState.value.copy(
                        progress = fraction,
                        statusLabel = "Uploading ${idx + 1} of ${toUpload.size} (${(fraction * 100).toInt()}%)"
                    )
                }

                storageRes.onSuccess { asset ->
                    val title = "Wallpaper ${currentList.size + successCount + 1}"
                    val firestoreRes = repository.adminCreateWallpaper(
                        asset = asset,
                        title = title,
                        sortOrder = nextSortOrder,
                        active = true
                    )
                    firestoreRes.onSuccess {
                        successCount++
                        nextSortOrder++
                    }.onFailure { err ->
                        // Roll back uploaded Storage file if Firestore metadata write fails
                        WallpaperStorageHelper.deleteWallpaperFile(asset.storagePath)
                        lastError = err.localizedMessage ?: "Failed to save wallpaper metadata"
                    }
                }.onFailure { err ->
                    lastError = err.localizedMessage ?: "Failed to upload image to Firebase Storage"
                }
            }

            _wallpaperUploadState.value = WallpaperUploadState()
            _busy.value = false

            _toastMessage.value = when {
                successCount == toUpload.size -> {
                    val skipped = uris.size - toUpload.size
                    if (skipped > 0) "$successCount wallpaper(s) uploaded ($skipped skipped due to max 10 limit)."
                    else "$successCount wallpaper(s) uploaded successfully."
                }
                successCount > 0 -> "$successCount of ${toUpload.size} uploaded. Error: ${lastError ?: "Unknown error"}"
                else -> lastError ?: "Wallpaper upload failed."
            }
        }
    }

    fun adminReplaceWallpaper(context: Context, existing: AppWallpaper, newUri: Uri) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin accounts can manage wallpapers."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            _wallpaperUploadState.value = WallpaperUploadState(
                inProgress = true,
                progress = 0.05f,
                statusLabel = "Replacing ${existing.title}...",
                currentIndex = 1,
                totalCount = 1
            )

            val storageRes = WallpaperStorageHelper.uploadWallpaperImage(context, newUri) { fraction ->
                _wallpaperUploadState.value = _wallpaperUploadState.value.copy(
                    progress = fraction,
                    statusLabel = "Replacing ${existing.title} (${(fraction * 100).toInt()}%)"
                )
            }

            storageRes.onSuccess { newAsset ->
                val updateRes = repository.adminReplaceWallpaper(existing, newAsset)
                updateRes.onSuccess {
                    _toastMessage.value = "Wallpaper replaced successfully."
                }.onFailure { err ->
                    WallpaperStorageHelper.deleteWallpaperFile(newAsset.storagePath)
                    _toastMessage.value = err.localizedMessage ?: "Failed to update wallpaper metadata."
                }
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to upload replacement image."
            }

            _wallpaperUploadState.value = WallpaperUploadState()
            _busy.value = false
        }
    }

    fun adminToggleWallpaperActive(wallpaper: AppWallpaper, active: Boolean) {
        if (!isAdminUser) return
        viewModelScope.launch {
            val res = repository.adminToggleWallpaperActive(wallpaper, active)
            res.onSuccess {
                _toastMessage.value = if (active) "${wallpaper.title} activated" else "${wallpaper.title} deactivated"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to update wallpaper status"
            }
        }
    }

    fun adminMoveWallpaper(wallpaperId: String, moveUp: Boolean) {
        if (!isAdminUser) return
        val current = allWallpapers.value.toMutableList()
        val idx = current.indexOfFirst { it.id == wallpaperId }
        if (idx < 0) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in current.indices) return

        val moved = current.removeAt(idx)
        current.add(targetIdx, moved)

        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminReorderWallpapers(current)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Wallpaper order updated"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to reorder wallpapers"
            }
        }
    }

    fun adminDeleteWallpaper(wallpaper: AppWallpaper) {
        if (!isAdminUser) return
        val remaining = allWallpapers.value.filter { it.id != wallpaper.id }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminDeleteWallpaper(wallpaper, remaining)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Wallpaper deleted"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to delete wallpaper"
            }
        }
    }

    // --- DYNAMIC SERVICE & PRICING MANAGEMENT ---

    fun adminSaveService(
        existing: HealthcareService?,
        draft: HealthcareService,
        pendingImageDraft: PendingServiceImageDraft?,
        changeReason: String,
        onDone: () -> Unit
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can manage services."
            return
        }
        val requirePublish = draft.status == ServiceLifecycleStatus.PUBLISHED || draft.active
        val validationError = ServicePricingEngine.validateServiceDraft(
            service = draft,
            hasPendingImage = pendingImageDraft != null,
            requirePublishReady = requirePublish
        )
        if (validationError != null) {
            _toastMessage.value = validationError
            return
        }

        viewModelScope.launch {
            _busy.value = true
            val targetServiceId = existing?.id?.takeIf { it.isNotBlank() } ?: repository.generateNewServiceId()
            var uploadedAsset: UploadedServiceImageAsset? = null

            if (pendingImageDraft != null) {
                _serviceImageUploadState.value = ServiceImageUploadState(
                    inProgress = true,
                    progress = 0.08f,
                    statusLabel = "Uploading service image..."
                )
                val uploadRes: Result<UploadedServiceImageAsset> = ServiceImageStorageHelper.uploadServiceImage(
                    serviceId = targetServiceId,
                    draft = pendingImageDraft
                ) { fraction ->
                    _serviceImageUploadState.value = ServiceImageUploadState(
                        inProgress = true,
                        progress = fraction,
                        statusLabel = "Uploading service image (${(fraction * 100).toInt()}%)..."
                    )
                }
                _serviceImageUploadState.value = ServiceImageUploadState()

                val assetOrNull = uploadRes.getOrElse { err ->
                    _busy.value = false
                    _toastMessage.value = err.localizedMessage
                        ?: "Service image upload failed. Service was NOT published."
                    return@launch
                }
                uploadedAsset = assetOrNull
            }

            val saveRes = repository.adminSaveService(
                existing = existing,
                draft = draft,
                targetServiceId = targetServiceId,
                uploadedImage = uploadedAsset,
                changeReason = changeReason
            )
            _busy.value = false
            saveRes.onSuccess {
                val verb = when {
                    draft.status == ServiceLifecycleStatus.PUBLISHED && draft.active -> "published live"
                    existing == null -> "saved as draft"
                    else -> "updated"
                }
                _toastMessage.value = "Service '${draft.name.trim()}' $verb."
                onDone()
            }.onFailure { err ->
                if (uploadedAsset != null) {
                    ServiceImageStorageHelper.deleteOrphanedUpload(uploadedAsset.storagePath)
                }
                _toastMessage.value = err.localizedMessage ?: "Failed to save service."
            }
        }
    }

    fun adminChangeServiceStatus(
        service: HealthcareService,
        newStatus: String,
        active: Boolean,
        reason: String = "",
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only authorized Admin users can change service status."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminChangeServiceStatus(service, newStatus, active, reason)
            _busy.value = false
            res.onSuccess {
                val msg = when (newStatus) {
                    ServiceLifecycleStatus.PUBLISHED -> "'${service.name}' is now Published & Active."
                    ServiceLifecycleStatus.INACTIVE -> "'${service.name}' has been deactivated (hidden from new bookings)."
                    ServiceLifecycleStatus.ARCHIVED -> "'${service.name}' has been archived (historical bookings preserved)."
                    else -> "'${service.name}' moved to Draft."
                }
                _toastMessage.value = msg
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to update service status."
            }
        }
    }

    fun createDynamicBooking(
        patient: PatientProfile,
        serviceId: String,
        pricingModel: ServicePricingModel,
        quantity: Long,
        couponCode: String,
        serviceAddress: String,
        mapsLink: String,
        startDate: String,
        preferredShift: String,
        medicalRequirements: String,
        additionalInstructions: String,
        paymentMethod: String,
        structuredLocation: com.example.data.model.StructuredServiceLocation? = null,
        onError: (String) -> Unit = {},
        onSuccess: (String) -> Unit
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createDynamicBooking(
                patientProfile = patient,
                serviceId = serviceId,
                pricingModel = pricingModel,
                quantity = quantity,
                couponCode = couponCode,
                serviceAddress = serviceAddress,
                mapsLink = mapsLink,
                startDate = startDate,
                preferredShift = preferredShift,
                medicalRequirements = medicalRequirements,
                additionalInstructions = additionalInstructions,
                paymentMethod = paymentMethod,
                structuredLocation = structuredLocation
            )
            _busy.value = false
            res.onSuccess { code ->
                _toastMessage.value = "Booking $code submitted successfully (Pending Admin Approval)"
                onSuccess(code)
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to submit booking request. Please try again."
                _toastMessage.value = message
                onError(message)
            }
        }
    }

    fun adminCompleteVerifiedPhoneLink(
        e164Phone: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminUser) {
            _toastMessage.value = "Only an authorized Admin can configure the Admin phone number."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repository.adminRecordLinkedPhone(e164Phone)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Verified Admin OTP phone saved ($e164Phone)."
                onSuccess()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to save Admin phone record."
            }
        }
    }

    fun logInvoiceExport(booking: ServiceBooking, actionType: String) {
        viewModelScope.launch {
            val role = if (isAdminUser) "ADMIN" else "PATIENT"
            repository.logInvoiceExport(
                actorRole = role,
                bookingId = booking.id,
                bookingCode = booking.bookingCode,
                actionType = actionType
            )
        }
    }

    // --- PHASE 3-12 ACTIONS ---

    fun adminCreateDutyAssignment(
        booking: ServiceBooking,
        nurse: CaregiverProfile,
        dutyType: String,
        scheduledStartDateTime: String,
        scheduledEndDateTime: String,
        scheduledStartEpochMs: Long,
        scheduledEndEpochMs: Long,
        patientLat: Double?,
        patientLng: Double?,
        approvedAddress: String,
        applicableDailyRateInr: Long,
        applicableHalfDayRateInr: Long,
        applicableOvertimeHourlyRateInr: Long,
        adminNotes: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminCreateDutyAssignment(
                booking = booking,
                nurse = nurse,
                dutyType = dutyType,
                scheduledStartDateTime = scheduledStartDateTime,
                scheduledEndDateTime = scheduledEndDateTime,
                scheduledStartEpochMs = scheduledStartEpochMs,
                scheduledEndEpochMs = scheduledEndEpochMs,
                patientLat = patientLat,
                patientLng = patientLng,
                approvedAddress = approvedAddress,
                applicableDailyRateInr = applicableDailyRateInr,
                applicableHalfDayRateInr = applicableHalfDayRateInr,
                applicableOvertimeHourlyRateInr = applicableOvertimeHourlyRateInr,
                adminNotes = adminNotes
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Duty assigned to ${nurse.fullName} (${booking.bookingCode})"
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to create duty assignment"
            }
        }
    }

    fun nursePerformGpsCheckIn(
        booking: ServiceBooking,
        assignment: com.example.data.model.DutyAssignment?,
        nurseLat: Double,
        nurseLng: Double,
        accuracyMeters: Double,
        notes: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.nurseGpsCheckIn(
                booking = booking,
                assignment = assignment,
                nurse = caregiverProfile.value,
                nurseLat = nurseLat,
                nurseLng = nurseLng,
                accuracyMeters = accuracyMeters,
                notes = notes
            )
            _busy.value = false
            res.onSuccess { attendanceId ->
                _toastMessage.value = "Check-In verified within 100m geofence!"
                onSuccess(attendanceId)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Check-In failed"
            }
        }
    }

    fun nursePerformGpsCheckOut(
        record: AttendanceRecord,
        booking: ServiceBooking?,
        assignment: com.example.data.model.DutyAssignment?,
        nurseLat: Double?,
        nurseLng: Double?,
        accuracyMeters: Double,
        isExceptionRequest: Boolean,
        exceptionReason: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.nurseGpsCheckOut(
                record = record,
                booking = booking,
                assignment = assignment,
                nurseLat = nurseLat,
                nurseLng = nurseLng,
                accuracyMeters = accuracyMeters,
                isExceptionRequest = isExceptionRequest,
                exceptionReason = exceptionReason,
                notes = notes
            )
            _busy.value = false
            res.onSuccess { eval ->
                _toastMessage.value = if (isExceptionRequest) {
                    "Check-Out Exception submitted for Admin review."
                } else {
                    "Checked Out! Result: ${eval.dayType} (${eval.fullDaysCredit}F / ${eval.halfDaysCredit}H)"
                }
                onSuccess()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Check-Out failed"
            }
        }
    }

    fun nurseSubmitBreakOrEmergency(
        record: AttendanceRecord,
        requestType: String,
        reason: String,
        requestedMinutes: Long,
        lat: Double?,
        lng: Double?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.nurseRequestBreakOrEmergency(
                record = record,
                requestType = requestType,
                reason = reason,
                requestedMinutes = requestedMinutes,
                lat = lat,
                lng = lng
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = if (requestType == com.example.data.model.BreakRequestType.EMERGENCY_EXIT) {
                    "Emergency Exit logged & Admin alerted."
                } else {
                    "Approved Break request sent to Admin."
                }
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Request failed"
            }
        }
    }

    fun adminReviewBreakOrEmergency(
        request: com.example.data.model.DutyBreakRequest,
        approve: Boolean,
        classification: String,
        adminRemarks: String
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminReviewBreakOrEmergency(request, approve, classification, adminRemarks)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = if (approve) "Request approved" else "Request rejected"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to update request"
            }
        }
    }

    fun nurseSubmitAttendanceCorrection(
        bookingId: String,
        bookingCode: String,
        patientUid: String,
        patientName: String,
        shiftDate: String,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val nurseName = caregiverProfile.value?.fullName ?: "Nurse"
            val res = repository.dutyPayroll.nurseSubmitAttendanceCorrection(
                bookingId = bookingId,
                bookingCode = bookingCode,
                patientUid = patientUid,
                patientName = patientName,
                nurseName = nurseName,
                shiftDate = shiftDate,
                reason = reason
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Attendance correction request sent to Admin (original record preserved)."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to submit correction request"
            }
        }
    }

    fun adminReviewAttendanceCorrection(
        correction: com.example.data.model.AttendanceCorrection,
        approve: Boolean,
        adminRemarks: String
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminReviewAttendanceCorrection(correction, approve, adminRemarks)
            _busy.value = false
            res.onSuccess { _toastMessage.value = "Correction request updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminAuditUpdateAttendance(
        record: AttendanceRecord,
        newDayType: String,
        newFullDaysCredit: Long,
        newHalfDaysCredit: Long,
        overtimeApproved: Boolean,
        approvedOvertimeMinutes: Long,
        adminVerified: Boolean,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminAuditUpdateAttendance(
                record, newDayType, newFullDaysCredit, newHalfDaysCredit,
                overtimeApproved, approvedOvertimeMinutes, adminVerified, reason
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Attendance updated with audit log entry."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to update attendance"
            }
        }
    }

    fun patientSubmitLocationChange(
        booking: ServiceBooking,
        newLocation: com.example.data.model.StructuredServiceLocation,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.patientSubmitLocationChange(booking, newLocation, reason)
            _busy.value = false
            res.onSuccess { appliedDirectly ->
                _toastMessage.value = if (appliedDirectly) {
                    "Service location updated and Admin notified."
                } else {
                    "Location change request sent to Admin for approval."
                }
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to submit location change"
            }
        }
    }

    fun adminReviewLocationChange(
        request: com.example.data.model.BookingLocationChangeRequest,
        approve: Boolean,
        adminRemarks: String
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminReviewLocationChange(request, approve, adminRemarks)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = if (approve) {
                    "Location approved! Booking & Nurse 100m geofence updated."
                } else {
                    "Location change rejected."
                }
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to review location change"
            }
        }
    }

    fun adminUpdateNurseSalaryRates(
        nurse: CaregiverProfile,
        dailyRate12Hour: Long,
        dailyRate24Hour: Long,
        halfDayRate: Long,
        overtimeHourlyRate: Long,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminUpdateNurseSalaryRates(
                nurse, dailyRate12Hour, dailyRate24Hour, halfDayRate, overtimeHourlyRate, reason
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Daily salary rates saved for ${nurse.fullName}."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to save salary rates"
            }
        }
    }

    fun adminCalculateDraftPayroll(
        nurse: CaregiverProfile,
        periodMonth: String,
        incentives: Long,
        allowances: Long,
        deductions: Long,
        adminNotes: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminCalculateDraftPayroll(
                nurse = nurse,
                periodMonth = periodMonth,
                attendanceRecords = allAttendanceRecords.value,
                incentives = incentives,
                allowances = allowances,
                deductions = deductions,
                adminNotes = adminNotes
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Draft payroll calculated for ${nurse.fullName} ($periodMonth)."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Payroll calculation failed"
            }
        }
    }

    fun adminApproveAndLockPayroll(payroll: com.example.data.model.PayrollRecord, notes: String) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminApproveAndLockPayroll(payroll, notes)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Payroll approved & locked (Status: APPROVED, not Paid yet)."
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to approve payroll"
            }
        }
    }

    fun adminPostLockPayrollAdjustment(
        payroll: com.example.data.model.PayrollRecord,
        deltaAmount: Long,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminPostLockPayrollAdjustment(payroll, deltaAmount, reason)
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Audited post-lock adjustment applied."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Adjustment failed"
            }
        }
    }

    fun adminRecordManualSalaryPayment(
        payroll: com.example.data.model.PayrollRecord,
        amount: Long,
        paymentMethod: String,
        paymentDate: String,
        utrReference: String,
        remarks: String,
        onDone: () -> Unit = {}
    ) {
        if (!isAdminUser) return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.dutyPayroll.adminRecordManualSalaryPayment(
                payroll, amount, paymentMethod, paymentDate, utrReference, remarks
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Manual salary payment of ₹$amount recorded."
                onDone()
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to record payment"
            }
        }
    }
}
