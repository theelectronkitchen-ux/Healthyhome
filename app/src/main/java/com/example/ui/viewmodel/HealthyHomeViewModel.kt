package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedBookingEntity
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanySettings
import com.example.data.model.MedicineOrder
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.ServiceBooking
import com.example.data.model.SupportComplaint
import com.example.data.model.UserDocument
import com.example.data.model.UserProfile
import com.example.data.remote.UiState
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.HealthcareRepository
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
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.registerPatientProfile(
                fullName, age, gender, mobile, alternateMobile, completeAddress,
                country, state, district, city, pinCode, mapsLink, serviceRequired,
                medicalCondition, preferredStartDate, shiftPreference, preferredLanguage,
                additionalInstructions, govIdType, govIdRawNumber, documents, preferredAppLang
            )
            _busy.value = false
            result.onSuccess { code ->
                _toastMessage.value = "Registration successful! Patient ID: $code"
                onSuccess(code)
            }.onFailure { err ->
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
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.registerCaregiverProfile(
                fullName, fatherName, dateOfBirth, gender, mobile, alternateMobile,
                emergencyContact, completeAddress, profession, councilRegNumber,
                yearsExperience, languagesKnown, preferredWorkingArea, expectedSalary,
                preferredShift, country, state, district, city, pinCode, mapsLink,
                govIdType, govIdRawNumber, documents, preferredAppLang
            )
            _busy.value = false
            result.onSuccess { code ->
                _toastMessage.value = "Application submitted! Nurse ID: $code (Pending Admin Verification)"
                onSuccess(code)
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to submit nurse registration"
            }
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
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createBooking(
                patient, serviceName, serviceAddress, mapsLink, startDate,
                preferredShift, durationDays, medicalRequirements,
                additionalInstructions, paymentMethod, estimatedServiceAmount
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
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.patientSubmitPaymentProof(
                bookingId, paymentMethod, upiReference, screenshotBase64, notes
            )
            _busy.value = false
            res.onSuccess {
                _toastMessage.value = "Payment submitted (Pending Admin Verification)"
                onDone()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to submit payment proof"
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
}
