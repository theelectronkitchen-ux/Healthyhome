package com.example.data.repository

import com.example.data.local.CachedBookingDao
import com.example.data.local.CachedBookingEntity
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.MedicineOrder
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.ServiceBooking
import com.example.data.model.SupportComplaint
import com.example.data.model.UserDocument
import com.example.data.model.UserProfile
import com.example.data.model.ValidationUtils
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HealthcareRepository(
    private val db: FirebaseFirestore,
    private val cachedBookingDao: CachedBookingDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val root = unwrapFirestoreError(error)
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- USER PROFILE ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("profiles").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "profiles/$uid", uid)

    suspend fun ensureUserProfile(
        role: String,
        preferredLanguage: String
    ): Result<UserProfile> {
        val safeRole = if (role == "NURSE") "NURSE" else "PATIENT"
        var path = "profiles/unauthenticated"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            path = "profiles/$uid"
            val docRef = db.collection("profiles").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, estimate)
                    ?: UserProfile(userId = uid, role = safeRole)
                Result.success(existing)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Member").take(120),
                    "email" to (user.email ?: "").take(160),
                    "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
                    "registrationComplete" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        role = safeRole,
                        displayName = payload["displayName"] as String,
                        email = payload["email"] as String,
                        preferredLanguage = payload["preferredLanguage"] as String,
                        registrationComplete = false
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileLanguage(uid: String, langCode: String): Result<Unit> {
        val path = "profiles/$uid"
        return try {
            require(requireUid() == uid)
            val snap = db.collection("profiles").document(uid).get().await()
            if (snap.exists()) {
                db.collection("profiles").document(uid).update(
                    mapOf(
                        "preferredLanguage" to if (langCode == "hi") "hi" else "en",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PATIENT REGISTRATION & FAMILY PROFILES ---

    fun observePatientProfiles(uid: String): Flow<List<PatientProfile>> =
        db.collection("patient_profiles")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PatientProfile::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "patient_profiles", uid)

    fun observeAllPatientProfiles(adminUid: String): Flow<List<PatientProfile>> =
        db.collection("patient_profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(PatientProfile::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "patient_profiles", adminUid)

    suspend fun registerPatientProfile(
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
        preferredAppLang: String
    ): Result<String> {
        var path = "patient_profiles"
        return try {
            val uid = requireUid()
            val user = auth.currentUser ?: error("Not signed in")
            val patientCode = ValidationUtils.generateCode("PT")
            val docRef = db.collection("patient_profiles").document()
            path = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "patientCode" to patientCode,
                "fullName" to fullName.trim().take(120),
                "age" to age.toLong(),
                "gender" to gender,
                "mobile" to ValidationUtils.normalizePhone(mobile),
                "alternateMobile" to alternateMobile.trim().take(15).takeIf { it.isNotEmpty() },
                "completeAddress" to completeAddress.trim().take(500),
                "country" to country.trim().take(80),
                "state" to state.trim().take(80),
                "district" to district.trim().take(80),
                "city" to city.trim().take(80),
                "pinCode" to pinCode.trim().take(6),
                "mapsLink" to mapsLink.trim().take(400).takeIf { it.isNotEmpty() },
                "serviceRequired" to serviceRequired.trim().take(100),
                "medicalCondition" to medicalCondition.trim().take(500).takeIf { it.isNotEmpty() },
                "preferredStartDate" to preferredStartDate.trim().take(40).takeIf { it.isNotEmpty() },
                "shiftPreference" to shiftPreference.trim().take(60).takeIf { it.isNotEmpty() },
                "preferredLanguage" to preferredLanguage.trim().take(60).takeIf { it.isNotEmpty() },
                "additionalInstructions" to additionalInstructions.trim().take(600).takeIf { it.isNotEmpty() },
                "govIdType" to govIdType.trim().take(60),
                "govIdMasked" to ValidationUtils.maskGovernmentId(govIdRawNumber),
                "govIdHash" to ValidationUtils.hashGovernmentId(govIdType, govIdRawNumber),
                "consentAccepted" to true,
                "registrationStatus" to "REGISTERED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            // Save or update parent UserProfile
            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                profileRef.update(
                    mapOf(
                        "displayName" to fullName.trim().take(120),
                        "phone" to ValidationUtils.normalizePhone(mobile),
                        "publicCode" to patientCode,
                        "registrationComplete" to true,
                        "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "role" to "PATIENT",
                        "displayName" to fullName.trim().take(120),
                        "email" to (user.email ?: "").take(160),
                        "phone" to ValidationUtils.normalizePhone(mobile),
                        "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                        "publicCode" to patientCode,
                        "registrationComplete" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Upload attached private documents
            for (draft in documents) {
                uploadDocument(uid, "PATIENT", docRef.id, draft)
            }

            sendNotification(
                targetUserId = uid,
                titleEn = "Patient Registration Complete",
                titleHi = "मरीज पंजीकरण पूर्ण हुआ",
                bodyEn = "Welcome! Your Patient ID is $patientCode. You can now book home healthcare services.",
                bodyHi = "स्वागत है! आपका मरीज आईडी $patientCode है। अब आप होम हेल्थकेयर सेवा बुक कर सकते हैं।",
                category = "REGISTRATION"
            )
            writeAuditLog("PATIENT", "PATIENT_REGISTERED", "patient_profiles", docRef.id, "Registered patient $patientCode")
            Result.success(patientCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePatientProfile(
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
        additionalInstructions: String
    ): Result<Unit> {
        val path = "patient_profiles/$patientId"
        return try {
            requireUid()
            val updates = mapOf<String, Any?>(
                "fullName" to fullName.trim().take(120),
                "age" to age.toLong(),
                "mobile" to ValidationUtils.normalizePhone(mobile),
                "alternateMobile" to alternateMobile.trim().take(15),
                "completeAddress" to completeAddress.trim().take(500),
                "city" to city.trim().take(80),
                "district" to district.trim().take(80),
                "state" to state.trim().take(80),
                "pinCode" to pinCode.trim().take(6),
                "mapsLink" to mapsLink.trim().take(400),
                "medicalCondition" to medicalCondition.trim().take(500),
                "additionalInstructions" to additionalInstructions.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("patient_profiles").document(patientId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- NURSE / CAREGIVER REGISTRATION ---

    fun observeCaregiverProfile(uid: String): Flow<CaregiverProfile?> =
        db.collection("caregiver_profiles").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(CaregiverProfile::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "caregiver_profiles/$uid", uid)

    fun observeAllCaregivers(adminUid: String): Flow<List<CaregiverProfile>> =
        db.collection("caregiver_profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(CaregiverProfile::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "caregiver_profiles", adminUid)

    suspend fun registerCaregiverProfile(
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
        preferredAppLang: String
    ): Result<String> {
        var path = "caregiver_profiles"
        return try {
            val uid = requireUid()
            val user = auth.currentUser ?: error("Not signed in")
            val nurseCode = ValidationUtils.generateCode("NR")
            val docRef = db.collection("caregiver_profiles").document(uid)
            path = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "nurseCode" to nurseCode,
                "fullName" to fullName.trim().take(120),
                "fatherName" to fatherName.trim().take(120),
                "dateOfBirth" to dateOfBirth.trim().take(30),
                "gender" to gender,
                "mobile" to ValidationUtils.normalizePhone(mobile),
                "alternateMobile" to alternateMobile.trim().take(15).takeIf { it.isNotEmpty() },
                "emergencyContact" to emergencyContact.trim().take(15).takeIf { it.isNotEmpty() },
                "completeAddress" to completeAddress.trim().take(500),
                "profession" to profession.trim().take(80),
                "councilRegNumber" to councilRegNumber.trim().take(80).takeIf { it.isNotEmpty() },
                "yearsExperience" to yearsExperience.toLong(),
                "languagesKnown" to languagesKnown.take(25),
                "preferredWorkingArea" to preferredWorkingArea.trim().take(150),
                "expectedSalary" to expectedSalary.toLong(),
                "preferredShift" to preferredShift.trim().take(60),
                "country" to country.trim().take(80),
                "state" to state.trim().take(80),
                "district" to district.trim().take(80),
                "city" to city.trim().take(80),
                "pinCode" to pinCode.trim().take(6),
                "mapsLink" to mapsLink.trim().take(400).takeIf { it.isNotEmpty() },
                "govIdType" to govIdType.trim().take(60),
                "govIdMasked" to ValidationUtils.maskGovernmentId(govIdRawNumber),
                "govIdHash" to ValidationUtils.hashGovernmentId(govIdType, govIdRawNumber),
                "consentAccepted" to true,
                "verificationStatus" to "PENDING",
                "availableForDuty" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                profileRef.update(
                    mapOf(
                        "displayName" to fullName.trim().take(120),
                        "phone" to ValidationUtils.normalizePhone(mobile),
                        "publicCode" to nurseCode,
                        "registrationComplete" to true,
                        "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                profileRef.set(
                    mapOf(
                        "userId" to uid,
                        "role" to "NURSE",
                        "displayName" to fullName.trim().take(120),
                        "email" to (user.email ?: "").take(160),
                        "phone" to ValidationUtils.normalizePhone(mobile),
                        "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                        "publicCode" to nurseCode,
                        "registrationComplete" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            for (draft in documents) {
                uploadDocument(uid, "NURSE", uid, draft)
            }

            sendNotification(
                targetUserId = uid,
                titleEn = "Nurse Application Submitted",
                titleHi = "नर्स आवेदन सफलतापूर्वक जमा",
                bodyEn = "Your Nurse ID is $nurseCode. Status is PENDING admin verification.",
                bodyHi = "आपका नर्स आईडी $nurseCode है। एडमिन सत्यापन के बाद ड्यूटी शुरू होगी।",
                category = "VERIFICATION"
            )
            writeAuditLog("NURSE", "NURSE_REGISTERED", "caregiver_profiles", uid, "Registered nurse $nurseCode ($profession)")
            Result.success(nurseCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleNurseAvailability(uid: String, available: Boolean): Result<Unit> {
        val path = "caregiver_profiles/$uid"
        return try {
            require(requireUid() == uid)
            db.collection("caregiver_profiles").document(uid).update(
                mapOf(
                    "availableForDuty" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewCaregiver(
        nurseUid: String,
        newStatus: String,
        remarks: String
    ): Result<Unit> {
        val path = "caregiver_profiles/$nurseUid"
        return try {
            requireUid()
            val updates = mapOf<String, Any>(
                "verificationStatus" to newStatus,
                "adminRemarks" to remarks.trim().take(500),
                "availableForDuty" to (newStatus == "VERIFIED"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("caregiver_profiles").document(nurseUid).update(updates).await()
            sendNotification(
                targetUserId = nurseUid,
                titleEn = "Verification Status: $newStatus",
                titleHi = "सत्यापन स्थिति: $newStatus",
                bodyEn = if (remarks.isNotBlank()) remarks else "Admin updated your profile verification to $newStatus.",
                bodyHi = if (remarks.isNotBlank()) remarks else "एडमिन ने आपकी सत्यापन स्थिति $newStatus कर दी है।",
                category = "VERIFICATION"
            )
            writeAuditLog("ADMIN", "CAREGIVER_$newStatus", "caregiver_profiles", nurseUid, "Set nurse status to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE DOCUMENT MANAGEMENT ---

    fun observeUserDocuments(uid: String): Flow<List<UserDocument>> =
        db.collection("documents")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserDocument::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "documents", uid)

    fun observeAllDocuments(adminUid: String): Flow<List<UserDocument>> =
        db.collection("documents")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserDocument::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "documents", adminUid)

    suspend fun uploadDocument(
        uid: String,
        ownerRole: String,
        relatedProfileId: String,
        draft: PendingDocumentDraft
    ): Result<String> {
        var path = "documents"
        return try {
            require(requireUid() == uid)
            val docRef = db.collection("documents").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "ownerRole" to if (ownerRole == "NURSE") "NURSE" else "PATIENT",
                "relatedProfileId" to relatedProfileId,
                "category" to draft.category.take(80),
                "fileName" to draft.fileName.take(200),
                "mimeType" to draft.mimeType.take(100),
                "fileSizeBytes" to draft.fileSizeBytes.coerceIn(1L, 10_485_760L),
                "localUri" to draft.localUri.take(500).takeIf { it.isNotEmpty() },
                "previewBase64" to draft.previewBase64.take(180_000).takeIf { it.isNotEmpty() },
                "verificationStatus" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reuploadDocument(docId: String, draft: PendingDocumentDraft): Result<Unit> {
        val path = "documents/$docId"
        return try {
            requireUid()
            val updates = mapOf<String, Any>(
                "fileName" to draft.fileName.take(200),
                "mimeType" to draft.mimeType.take(100),
                "fileSizeBytes" to draft.fileSizeBytes.coerceIn(1L, 10_485_760L),
                "localUri" to draft.localUri.take(500),
                "previewBase64" to draft.previewBase64.take(180_000),
                "verificationStatus" to "PENDING",
                "rejectionRemarks" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("documents").document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        val path = "documents/$docId"
        return try {
            requireUid()
            db.collection("documents").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyDocument(
        doc: UserDocument,
        newStatus: String,
        remarks: String
    ): Result<Unit> {
        val path = "documents/${doc.id}"
        return try {
            requireUid()
            db.collection("documents").document(doc.id).update(
                mapOf(
                    "verificationStatus" to newStatus,
                    "rejectionRemarks" to remarks.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUserId = doc.userId,
                titleEn = "Document ${doc.category}: $newStatus",
                titleHi = "दस्तावेज़ ${doc.category}: $newStatus",
                bodyEn = if (remarks.isNotBlank()) remarks else "Your uploaded document (${doc.fileName}) is now $newStatus.",
                bodyHi = if (remarks.isNotBlank()) remarks else "आपका अपलोड किया गया दस्तावेज़ (${doc.fileName}) अब $newStatus है।",
                category = "DOCUMENT"
            )
            writeAuditLog("ADMIN", "DOC_$newStatus", "documents", doc.id, "Marked ${doc.category} as $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SERVICE BOOKINGS & PHASE 1 PAYMENT MANAGEMENT ---

    fun observePatientBookings(uid: String): Flow<List<ServiceBooking>> =
        db.collection("bookings")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceBooking::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .onEach { list ->
                try {
                    cachedBookingDao.upsertAll(
                        list.map {
                            CachedBookingEntity(
                                id = it.id,
                                bookingCode = it.bookingCode,
                                userId = it.userId,
                                patientName = it.patientName,
                                serviceName = it.serviceName,
                                startDate = it.startDate,
                                preferredShift = it.preferredShift,
                                status = it.status,
                                finalAmount = it.finalAmount,
                                paymentStatus = it.paymentStatus,
                                assignedNurseName = it.assignedNurseName
                            )
                        }
                    )
                } catch (_: Exception) {
                    // Local cache write failure should not interrupt live stream
                }
            }
            .logFirestoreErrors(OperationType.LIST, "bookings", uid)

    fun observeCachedBookings(uid: String): Flow<List<CachedBookingEntity>> =
        cachedBookingDao.observeCachedBookings(uid)

    fun observeNurseBookings(nurseUid: String): Flow<List<ServiceBooking>> =
        db.collection("bookings")
            .whereEqualTo("assignedNurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceBooking::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "bookings", nurseUid)

    fun observeAllBookings(adminUid: String): Flow<List<ServiceBooking>> =
        db.collection("bookings")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceBooking::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "bookings", adminUid)

    suspend fun createBooking(
        patientProfile: PatientProfile,
        serviceName: String,
        serviceAddress: String,
        mapsLink: String,
        startDate: String,
        preferredShift: String,
        durationDays: Int,
        medicalRequirements: String,
        additionalInstructions: String,
        paymentMethod: String,
        estimatedServiceAmount: Int
    ): Result<String> {
        var path = "bookings"
        return try {
            val uid = requireUid()
            val bookingCode = ValidationUtils.generateCode("BK")
            val docRef = db.collection("bookings").document()
            path = docRef.path
            val safeDays = durationDays.coerceIn(1, 365)
            val safeAmount = estimatedServiceAmount.coerceIn(0, 1_000_000)

            val payload = mapOf<String, Any?>(
                "bookingCode" to bookingCode,
                "userId" to uid,
                "patientProfileId" to patientProfile.id,
                "patientName" to patientProfile.fullName.take(120),
                "patientMobile" to patientProfile.mobile.take(15),
                "serviceName" to serviceName.take(100),
                "serviceAddress" to serviceAddress.trim().take(500),
                "mapsLink" to mapsLink.trim().take(400).takeIf { it.isNotEmpty() },
                "startDate" to startDate.trim().take(40),
                "preferredShift" to preferredShift.trim().take(60),
                "durationDays" to safeDays.toLong(),
                "medicalRequirements" to medicalRequirements.trim().take(600).takeIf { it.isNotEmpty() },
                "additionalInstructions" to additionalInstructions.trim().take(600).takeIf { it.isNotEmpty() },
                "status" to "PENDING", // MANDATORY: never confirmed on submit
                "assignedNurseUid" to "",
                "serviceAmount" to safeAmount.toLong(),
                "additionalCharges" to 0L,
                "discount" to 0L,
                "finalAmount" to safeAmount.toLong(),
                "paymentMethod" to if (paymentMethod == "UPI") "UPI" else "CASH",
                "paymentStatus" to "UNPAID", // MANDATORY: never paid on submit
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            sendNotification(
                targetUserId = uid,
                titleEn = "Booking Received ($bookingCode)",
                titleHi = "बुकिंग प्राप्त हुई ($bookingCode)",
                bodyEn = "Your $serviceName request is PENDING admin review and staff assignment.",
                bodyHi = "आपका $serviceName अनुरोध एडमिन समीक्षा और नर्स नियुक्ति के लिए PENDING है।",
                category = "BOOKING"
            )
            writeAuditLog("PATIENT", "BOOKING_CREATED", "bookings", docRef.id, "Created booking $bookingCode ($serviceName)")
            Result.success(bookingCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun patientCancelBooking(bookingId: String): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUid()
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun patientSubmitPaymentProof(
        bookingId: String,
        paymentMethod: String,
        upiReference: String,
        screenshotBase64: String,
        notes: String
    ): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            val uid = requireUid()
            val method = if (paymentMethod == "UPI") "UPI" else "CASH"
            val updates = mapOf<String, Any>(
                "paymentMethod" to method,
                "paymentStatus" to "PENDING_VERIFICATION", // NEVER marked PAID by patient
                "upiReference" to upiReference.trim().take(100),
                "paymentScreenshotBase64" to screenshotBase64.take(180_000),
                "paymentNotes" to notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("bookings").document(bookingId).update(updates).await()
            sendNotification(
                targetUserId = uid,
                titleEn = "Payment Submitted for Verification",
                titleHi = "भुगतान सत्यापन के लिए भेजा गया",
                bodyEn = "Your $method payment reference is PENDING VERIFICATION by our admin team.",
                bodyHi = "आपका $method भुगतान विवरण एडमिन सत्यापन के लिए लंबित है।",
                category = "PAYMENT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun patientSubmitReview(bookingId: String, rating: Int, comment: String): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUid()
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "reviewComment" to comment.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun nurseStartDuty(booking: ServiceBooking): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUid()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to "IN_PROGRESS",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateBooking(
        booking: ServiceBooking,
        newStatus: String,
        assignedNurse: CaregiverProfile?,
        adminNotes: String,
        serviceAmount: Int,
        additionalCharges: Int,
        discount: Int,
        paymentStatus: String,
        paymentNotes: String,
        existingAllBookings: List<ServiceBooking>
    ): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUid()
            // Prevent scheduling conflict or unverified nurse assignment
            if (assignedNurse != null) {
                if (assignedNurse.verificationStatus != "VERIFIED") {
                    return Result.failure(IllegalStateException("Only VERIFIED nurses can be assigned."))
                }
                val conflict = existingAllBookings.any { other ->
                    other.id != booking.id &&
                        other.assignedNurseUid == assignedNurse.userId &&
                        other.status in setOf("CAREGIVER_ASSIGNED", "CONFIRMED", "IN_PROGRESS") &&
                        other.startDate == booking.startDate &&
                        other.preferredShift == booking.preferredShift
                }
                if (conflict) {
                    return Result.failure(
                        IllegalStateException("Scheduling conflict: ${assignedNurse.fullName} is already assigned on ${booking.startDate} (${booking.preferredShift}).")
                    )
                }
            }

            // Confirming requires an assigned nurse
            if (newStatus == "CONFIRMED" && assignedNurse == null && booking.assignedNurseUid.isBlank()) {
                return Result.failure(IllegalStateException("Assign a verified nurse before marking booking CONFIRMED."))
            }

            val finalAmt = (serviceAmount + additionalCharges - discount).coerceAtLeast(0)
            val nurseUid = assignedNurse?.userId ?: booking.assignedNurseUid
            val nurseName = assignedNurse?.fullName ?: booking.assignedNurseName
            val nurseCode = assignedNurse?.nurseCode ?: booking.assignedNurseCode

            val updates = mapOf<String, Any>(
                "status" to newStatus,
                "assignedNurseUid" to nurseUid,
                "assignedNurseName" to nurseName,
                "assignedNurseCode" to nurseCode,
                "adminNotes" to adminNotes.trim().take(500),
                "serviceAmount" to serviceAmount.coerceAtLeast(0).toLong(),
                "additionalCharges" to additionalCharges.coerceAtLeast(0).toLong(),
                "discount" to discount.coerceAtLeast(0).toLong(),
                "finalAmount" to finalAmt.toLong(),
                "paymentStatus" to paymentStatus,
                "paymentNotes" to paymentNotes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("bookings").document(booking.id).update(updates).await()

            sendNotification(
                targetUserId = booking.userId,
                titleEn = "Booking ${booking.bookingCode}: $newStatus",
                titleHi = "बुकिंग ${booking.bookingCode}: $newStatus",
                bodyEn = buildString {
                    append("Status updated to $newStatus. ")
                    if (nurseName.isNotBlank()) append("Assigned caregiver: $nurseName ($nurseCode). ")
                    append("Payment: $paymentStatus (₹$finalAmt).")
                },
                bodyHi = buildString {
                    append("स्थिति अब $newStatus है। ")
                    if (nurseName.isNotBlank()) append("नियुक्त नर्स: $nurseName ($nurseCode)। ")
                    append("भुगतान: $paymentStatus (₹$finalAmt)।")
                },
                category = "BOOKING"
            )

            if (nurseUid.isNotBlank() && nurseUid != booking.assignedNurseUid) {
                sendNotification(
                    targetUserId = nurseUid,
                    titleEn = "New Duty Assigned (${booking.bookingCode})",
                    titleHi = "नई ड्यूटी नियुक्त (${booking.bookingCode})",
                    bodyEn = "Patient: ${booking.patientName} • ${booking.serviceName} starting ${booking.startDate}.",
                    bodyHi = "मरीज: ${booking.patientName} • ${booking.serviceName}, आरंभ तिथि ${booking.startDate}।",
                    category = "ASSIGNMENT"
                )
            }

            writeAuditLog(
                "ADMIN",
                "BOOKING_UPDATED",
                "bookings",
                booking.id,
                "Booking ${booking.bookingCode} -> $newStatus | Payment: $paymentStatus | Nurse: ${nurseCode.ifBlank { "None" }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ATTENDANCE ---

    fun observeNurseAttendance(nurseUid: String): Flow<List<AttendanceRecord>> =
        db.collection("attendance")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceRecord::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "attendance", nurseUid)

    suspend fun nurseCheckIn(booking: ServiceBooking, notes: String): Result<Unit> {
        var path = "attendance"
        return try {
            val uid = requireUid()
            val docRef = db.collection("attendance").document()
            path = docRef.path
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            val payload = mapOf<String, Any?>(
                "nurseUid" to uid,
                "bookingId" to booking.id,
                "bookingCode" to booking.bookingCode,
                "patientName" to booking.patientName,
                "shiftDate" to dateFmt,
                "checkInTime" to timeFmt,
                "attendanceStatus" to "CHECKED_IN",
                "notes" to notes.trim().take(400).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun nurseCheckOut(attendanceId: String, notes: String): Result<Unit> {
        val path = "attendance/$attendanceId"
        return try {
            requireUid()
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            db.collection("attendance").document(attendanceId).update(
                mapOf(
                    "checkOutTime" to timeFmt,
                    "attendanceStatus" to "CHECKED_OUT",
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEDICINE ORDERS ---

    fun observePatientMedicineOrders(uid: String): Flow<List<MedicineOrder>> =
        db.collection("medicine_orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MedicineOrder::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "medicine_orders", uid)

    fun observeAllMedicineOrders(adminUid: String): Flow<List<MedicineOrder>> =
        db.collection("medicine_orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(MedicineOrder::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "medicine_orders", adminUid)

    suspend fun createMedicineOrder(
        patientName: String,
        deliveryAddress: String,
        medicineList: String,
        prescriptionDraft: PendingDocumentDraft?,
        notes: String,
        paymentMethod: String
    ): Result<String> {
        var path = "medicine_orders"
        return try {
            val uid = requireUid()
            val orderCode = ValidationUtils.generateCode("RX")
            val docRef = db.collection("medicine_orders").document()
            path = docRef.path

            val rxDocId = if (prescriptionDraft != null) {
                uploadDocument(uid, "PATIENT", docRef.id, prescriptionDraft).getOrNull() ?: ""
            } else {
                ""
            }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "orderCode" to orderCode,
                "patientName" to patientName.trim().take(120),
                "deliveryAddress" to deliveryAddress.trim().take(500),
                "medicineList" to medicineList.trim().take(1000),
                "prescriptionDocId" to rxDocId.takeIf { it.isNotEmpty() },
                "notes" to notes.trim().take(500).takeIf { it.isNotEmpty() },
                "status" to "PENDING",
                "estimatedAmount" to 0L,
                "paymentMethod" to if (paymentMethod == "UPI") "UPI" else "CASH",
                "paymentStatus" to "UNPAID",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(orderCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateMedicineOrder(
        order: MedicineOrder,
        newStatus: String,
        estimatedAmount: Int,
        paymentStatus: String
    ): Result<Unit> {
        val path = "medicine_orders/${order.id}"
        return try {
            requireUid()
            db.collection("medicine_orders").document(order.id).update(
                mapOf(
                    "status" to newStatus,
                    "estimatedAmount" to estimatedAmount.coerceAtLeast(0).toLong(),
                    "paymentStatus" to paymentStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUserId = order.userId,
                titleEn = "Medicine Order ${order.orderCode}: $newStatus",
                titleHi = "दवा ऑर्डर ${order.orderCode}: $newStatus",
                bodyEn = "Status: $newStatus • Amount: ₹$estimatedAmount • Payment: $paymentStatus",
                bodyHi = "स्थिति: $newStatus • राशि: ₹$estimatedAmount • भुगतान: $paymentStatus",
                category = "MEDICINE"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS, COMPLAINTS, AUDIT LOGS & COMPANY SETTINGS ---

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    suspend fun sendNotification(
        targetUserId: String,
        titleEn: String,
        titleHi: String,
        bodyEn: String,
        bodyHi: String,
        category: String
    ): Result<Unit> {
        var path = "notifications"
        return try {
            requireUid()
            val docRef = db.collection("notifications").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to targetUserId,
                    "titleEn" to titleEn.take(160),
                    "titleHi" to titleHi.take(200),
                    "bodyEn" to bodyEn.take(600),
                    "bodyHi" to bodyHi.take(800),
                    "category" to category.take(50),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUid()
            db.collection("notifications").document(notificationId).update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeComplaints(uid: String): Flow<List<SupportComplaint>> =
        db.collection("complaints")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportComplaint::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "complaints", uid)

    fun observeAllComplaints(adminUid: String): Flow<List<SupportComplaint>> =
        db.collection("complaints")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportComplaint::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "complaints", adminUid)

    suspend fun submitComplaint(userRole: String, subject: String, description: String): Result<Unit> {
        var path = "complaints"
        return try {
            val uid = requireUid()
            val docRef = db.collection("complaints").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userRole" to if (userRole == "NURSE") "NURSE" else "PATIENT",
                    "subject" to subject.trim().take(160),
                    "description" to description.trim().take(1200),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveComplaint(complaint: SupportComplaint, resolution: String, status: String): Result<Unit> {
        val path = "complaints/${complaint.id}"
        return try {
            requireUid()
            db.collection("complaints").document(complaint.id).update(
                mapOf(
                    "status" to status,
                    "adminResolution" to resolution.trim().take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCompanySettings(uid: String): Flow<CompanySettings> =
        db.collection("company_settings").document("main")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(CompanySettings::class.java, estimate) ?: CompanySettings()
                } else {
                    CompanySettings()
                }
            }
            .catch { error ->
                unwrapFirestoreError(error)
                emit(CompanySettings())
            }

    suspend fun adminUpdateCompanySettings(settings: CompanySettings): Result<Unit> {
        val path = "company_settings/main"
        return try {
            requireUid()
            db.collection("company_settings").document("main").set(
                mapOf(
                    "companyName" to settings.companyName.trim().ifBlank { CompanyDefaults.NAME }.take(120),
                    "tagline" to settings.tagline.trim().ifBlank { CompanyDefaults.TAGLINE }.take(160),
                    "address" to settings.address.trim().ifBlank { CompanyDefaults.ADDRESS }.take(300),
                    "phone" to settings.phone.trim().ifBlank { CompanyDefaults.PHONE }.take(30),
                    "email" to settings.email.trim().ifBlank { CompanyDefaults.EMAIL }.take(120),
                    "website" to settings.website.trim().ifBlank { CompanyDefaults.WEBSITE }.take(200),
                    "upiId" to settings.upiId.trim().ifBlank { CompanyDefaults.DEFAULT_UPI_ID }.take(100),
                    "upiPayeeName" to settings.upiPayeeName.trim().ifBlank { CompanyDefaults.DEFAULT_UPI_PAYEE }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("ADMIN", "SETTINGS_UPDATED", "company_settings", "main", "Updated company contact & UPI ID ${settings.upiId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAuditLogs(adminUid: String): Flow<List<AuditLog>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(100)
            }
            .logFirestoreErrors(OperationType.LIST, "audit_logs", adminUid)

    suspend fun writeAuditLog(
        actorRole: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorRole" to actorRole.take(40),
                    "action" to action.take(100),
                    "targetCollection" to targetCollection.take(80),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking audit trail write
        }
    }
}
