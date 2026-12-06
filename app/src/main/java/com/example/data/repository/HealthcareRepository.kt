package com.example.data.repository

import com.example.data.local.CachedBookingDao
import com.example.data.local.CachedBookingEntity
import com.example.data.model.AppNotification
import com.example.data.model.AppWallpaper
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.DiscountType
import com.example.data.model.HealthcareService
import com.example.data.model.MedicineOrder
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ServiceBooking
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePriceHistory
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.model.SupportComplaint
import com.example.data.model.UserDocument
import com.example.data.model.UserProfile
import com.example.data.model.ValidationUtils
import com.example.data.model.WallpaperConstraints
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.data.util.ProfilePictureStorageHelper
import com.example.data.util.UploadedServiceImageAsset
import com.example.data.util.UploadedWallpaperAsset
import com.example.data.util.WallpaperStorageHelper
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
    val dutyPayroll: DutyPayrollRepository = DutyPayrollRepository(db, auth)
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    suspend fun checkAdminDocumentExists(uid: String): Boolean {
        if (uid.isBlank()) return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val root = unwrapFirestoreError(error)
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- USER PROFILE ---

    fun observeAdminRecordExists(uid: String): Flow<Boolean> =
        db.collection("admins").document(uid)
            .snapshots()
            .map { snap -> snap.exists() }
            .catch { emit(false) }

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
        preferredAppLang: String,
        profilePhotoUrl: String = "",
        profilePhotoStoragePath: String = ""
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
                "profilePhotoUrl" to profilePhotoUrl.trim().take(1000).takeIf { it.isNotEmpty() },
                "profilePhotoStoragePath" to profilePhotoStoragePath.trim().take(300).takeIf { it.isNotEmpty() },
                "accountStatus" to ProfileAccountStatus.ACTIVE,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            // Save or update parent UserProfile
            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                val profileUpdates = mutableMapOf<String, Any>(
                    "displayName" to fullName.trim().take(120),
                    "phone" to ValidationUtils.normalizePhone(mobile),
                    "publicCode" to patientCode,
                    "registrationComplete" to true,
                    "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profilePhotoUrl.isNotBlank()) {
                    profileUpdates["profilePhotoUrl"] = profilePhotoUrl.trim().take(1000)
                    profileUpdates["profilePhotoStoragePath"] = profilePhotoStoragePath.trim().take(300)
                }
                profileRef.update(profileUpdates).await()
            } else {
                val profileCreate = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "role" to "PATIENT",
                    "displayName" to fullName.trim().take(120),
                    "email" to (user.email ?: "").take(160),
                    "phone" to ValidationUtils.normalizePhone(mobile),
                    "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                    "publicCode" to patientCode,
                    "registrationComplete" to true,
                    "accountStatus" to ProfileAccountStatus.ACTIVE,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profilePhotoUrl.isNotBlank()) {
                    profileCreate["profilePhotoUrl"] = profilePhotoUrl.trim().take(1000)
                    profileCreate["profilePhotoStoragePath"] = profilePhotoStoragePath.trim().take(300)
                }
                profileRef.set(profileCreate).await()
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
        preferredAppLang: String,
        profilePhotoUrl: String = "",
        profilePhotoStoragePath: String = ""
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
                "profilePhotoUrl" to profilePhotoUrl.trim().take(1000).takeIf { it.isNotEmpty() },
                "profilePhotoStoragePath" to profilePhotoStoragePath.trim().take(300).takeIf { it.isNotEmpty() },
                "accountStatus" to ProfileAccountStatus.ACTIVE,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            val profileRef = db.collection("profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                val profileUpdates = mutableMapOf<String, Any>(
                    "displayName" to fullName.trim().take(120),
                    "phone" to ValidationUtils.normalizePhone(mobile),
                    "publicCode" to nurseCode,
                    "registrationComplete" to true,
                    "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profilePhotoUrl.isNotBlank()) {
                    profileUpdates["profilePhotoUrl"] = profilePhotoUrl.trim().take(1000)
                    profileUpdates["profilePhotoStoragePath"] = profilePhotoStoragePath.trim().take(300)
                }
                profileRef.update(profileUpdates).await()
            } else {
                val profileCreate = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "role" to "NURSE",
                    "displayName" to fullName.trim().take(120),
                    "email" to (user.email ?: "").take(160),
                    "phone" to ValidationUtils.normalizePhone(mobile),
                    "preferredLanguage" to if (preferredAppLang == "hi") "hi" else "en",
                    "publicCode" to nurseCode,
                    "registrationComplete" to true,
                    "accountStatus" to ProfileAccountStatus.ACTIVE,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profilePhotoUrl.isNotBlank()) {
                    profileCreate["profilePhotoUrl"] = profilePhotoUrl.trim().take(1000)
                    profileCreate["profilePhotoStoragePath"] = profilePhotoStoragePath.trim().take(300)
                }
                profileRef.set(profileCreate).await()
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

    // --- PROFILE PICTURE UPDATES (STRICTLY SEPARATE FROM VERIFICATION DOCUMENTS) ---

    suspend fun updatePatientProfilePhoto(
        patient: PatientProfile,
        newPhotoUrl: String,
        newStoragePath: String
    ): Result<Unit> {
        val path = "patient_profiles/${patient.id}"
        return try {
            val uid = requireUid()
            require(uid == patient.userId) { "Only the profile owner can update their profile picture." }
            db.collection("patient_profiles").document(patient.id).update(
                mapOf(
                    "profilePhotoUrl" to newPhotoUrl.trim().take(1000),
                    "profilePhotoStoragePath" to newStoragePath.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userProfileRef = db.collection("profiles").document(uid)
            if (userProfileRef.get().await().exists()) {
                userProfileRef.update(
                    mapOf(
                        "profilePhotoUrl" to newPhotoUrl.trim().take(1000),
                        "profilePhotoStoragePath" to newStoragePath.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (patient.profilePhotoStoragePath.isNotBlank() && patient.profilePhotoStoragePath != newStoragePath) {
                ProfilePictureStorageHelper.deleteProfilePicture(patient.profilePhotoStoragePath)
            }
            writeAuditLog(
                actorRole = "PATIENT",
                action = "PATIENT_PHOTO_UPDATED",
                targetCollection = "patient_profiles",
                targetId = patient.id,
                summary = "Updated profile picture for patient ${patient.fullName} (${patient.patientCode})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaregiverProfilePhoto(
        nurse: CaregiverProfile,
        newPhotoUrl: String,
        newStoragePath: String
    ): Result<Unit> {
        val path = "caregiver_profiles/${nurse.userId}"
        return try {
            val uid = requireUid()
            require(uid == nurse.userId) { "Only the profile owner can update their profile picture." }
            db.collection("caregiver_profiles").document(nurse.userId).update(
                mapOf(
                    "profilePhotoUrl" to newPhotoUrl.trim().take(1000),
                    "profilePhotoStoragePath" to newStoragePath.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userProfileRef = db.collection("profiles").document(uid)
            if (userProfileRef.get().await().exists()) {
                userProfileRef.update(
                    mapOf(
                        "profilePhotoUrl" to newPhotoUrl.trim().take(1000),
                        "profilePhotoStoragePath" to newStoragePath.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (nurse.profilePhotoStoragePath.isNotBlank() && nurse.profilePhotoStoragePath != newStoragePath) {
                ProfilePictureStorageHelper.deleteProfilePicture(nurse.profilePhotoStoragePath)
            }
            writeAuditLog(
                actorRole = "NURSE",
                action = "NURSE_PHOTO_UPDATED",
                targetCollection = "caregiver_profiles",
                targetId = nurse.userId,
                summary = "Updated profile picture for nurse ${nurse.fullName} (${nurse.nurseCode})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN PROFILE MANAGEMENT (EDIT, SUSPEND, UNSUSPEND, ARCHIVE, REACTIVATE, SOFT DELETE) ---

    suspend fun adminEditPatientProfile(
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
        additionalInstructions: String
    ): Result<Unit> {
        val path = "patient_profiles/${patient.id}"
        return try {
            requireUid()
            val adminEmail = (auth.currentUser?.email ?: "admin").take(160)
            val normalizedMobile = ValidationUtils.normalizePhone(mobile)
            val safeGender = if (gender in setOf("MALE", "FEMALE", "OTHER")) gender else patient.gender.ifBlank { "MALE" }
            db.collection("patient_profiles").document(patient.id).update(
                mapOf(
                    "fullName" to fullName.trim().take(120),
                    "age" to age.coerceIn(0, 120).toLong(),
                    "gender" to safeGender,
                    "mobile" to normalizedMobile,
                    "alternateMobile" to alternateMobile.trim().take(15),
                    "completeAddress" to completeAddress.trim().take(500),
                    "city" to city.trim().take(80),
                    "district" to district.trim().take(80),
                    "state" to state.trim().take(80),
                    "pinCode" to pinCode.trim().take(6),
                    "serviceRequired" to serviceRequired.trim().take(100),
                    "medicalCondition" to medicalCondition.trim().take(500),
                    "shiftPreference" to shiftPreference.trim().take(60),
                    "additionalInstructions" to additionalInstructions.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAuditLog(
                actorRole = "ADMIN",
                action = "ADMIN_EDITED_PATIENT",
                targetCollection = "patient_profiles",
                targetId = patient.id,
                summary = "Admin ($adminEmail) updated patient ${patient.patientCode} (${fullName.trim()})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminEditCaregiverProfile(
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
        preferredShift: String
    ): Result<Unit> {
        val path = "caregiver_profiles/${nurse.userId}"
        return try {
            requireUid()
            val adminEmail = (auth.currentUser?.email ?: "admin").take(160)
            val normalizedMobile = ValidationUtils.normalizePhone(mobile)
            db.collection("caregiver_profiles").document(nurse.userId).update(
                mapOf(
                    "fullName" to fullName.trim().take(120),
                    "fatherName" to fatherName.trim().take(120),
                    "mobile" to normalizedMobile,
                    "alternateMobile" to alternateMobile.trim().take(15),
                    "emergencyContact" to emergencyContact.trim().take(15),
                    "completeAddress" to completeAddress.trim().take(500),
                    "city" to city.trim().take(80),
                    "district" to district.trim().take(80),
                    "state" to state.trim().take(80),
                    "pinCode" to pinCode.trim().take(6),
                    "profession" to profession.trim().take(80),
                    "councilRegNumber" to councilRegNumber.trim().take(80),
                    "yearsExperience" to yearsExperience.coerceIn(0, 60).toLong(),
                    "preferredWorkingArea" to preferredWorkingArea.trim().take(150),
                    "expectedSalary" to expectedSalary.coerceIn(0, 500000).toLong(),
                    "dailySalaryRate" to dailySalaryRate.coerceIn(0, 100000).toLong(),
                    "preferredShift" to preferredShift.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAuditLog(
                actorRole = "ADMIN",
                action = "ADMIN_EDITED_NURSE",
                targetCollection = "caregiver_profiles",
                targetId = nurse.userId,
                summary = "Admin ($adminEmail) updated nurse ${nurse.nurseCode} (${fullName.trim()})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Soft lifecycle transition for a Patient profile (ACTIVE, SUSPENDED, ARCHIVED, DELETED).
     * Never deletes bookings, payments, documents, medicine orders, complaints, or audit logs.
     */
    suspend fun adminChangePatientAccountStatus(
        patient: PatientProfile,
        newStatus: String,
        reason: String
    ): Result<Unit> {
        val path = "patient_profiles/${patient.id}"
        return try {
            requireUid()
            val safeStatus = newStatus.takeIf { it in ProfileAccountStatus.all } ?: ProfileAccountStatus.ACTIVE
            val adminEmail = (auth.currentUser?.email ?: "admin").take(160)
            val safeReason = reason.trim().take(500)

            db.collection("patient_profiles").document(patient.id).update(
                mapOf(
                    "accountStatus" to safeStatus,
                    "statusReason" to safeReason,
                    "statusUpdatedByEmail" to adminEmail,
                    "statusUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Sync parent UserProfile accountStatus so suspended/archived/deleted accounts are gated on login
            val userProfileRef = db.collection("profiles").document(patient.userId)
            if (userProfileRef.get().await().exists()) {
                val siblingsSnap = db.collection("patient_profiles")
                    .whereEqualTo("userId", patient.userId)
                    .get()
                    .await()
                val hasAnotherActiveProfile = siblingsSnap.documents.any { doc ->
                    doc.id != patient.id &&
                        (doc.getString("accountStatus").orEmpty().ifBlank { ProfileAccountStatus.ACTIVE } == ProfileAccountStatus.ACTIVE)
                }
                if (safeStatus == ProfileAccountStatus.ACTIVE || !hasAnotherActiveProfile) {
                    userProfileRef.update(
                        mapOf(
                            "accountStatus" to safeStatus,
                            "statusReason" to safeReason,
                            "statusUpdatedByEmail" to adminEmail,
                            "statusUpdatedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val actionCode = when (safeStatus) {
                ProfileAccountStatus.SUSPENDED -> "PATIENT_SUSPENDED"
                ProfileAccountStatus.ARCHIVED -> "PATIENT_ARCHIVED"
                ProfileAccountStatus.DELETED -> "PATIENT_SOFT_DELETED"
                else -> "PATIENT_REACTIVATED"
            }
            sendNotification(
                targetUserId = patient.userId,
                titleEn = "Profile Status: $safeStatus",
                titleHi = "प्रोफ़ाइल स्थिति: $safeStatus",
                bodyEn = if (safeReason.isNotBlank()) safeReason else "Admin updated patient profile ${patient.patientCode} to $safeStatus.",
                bodyHi = if (safeReason.isNotBlank()) safeReason else "एडमिन ने मरीज प्रोफ़ाइल ${patient.patientCode} की स्थिति $safeStatus कर दी है।",
                category = "ACCOUNT"
            )
            writeAuditLog(
                actorRole = "ADMIN",
                action = actionCode,
                targetCollection = "patient_profiles",
                targetId = patient.id,
                summary = "Admin ($adminEmail) set patient ${patient.fullName} (${patient.patientCode}) to $safeStatus" +
                    if (safeReason.isNotBlank()) " — $safeReason" else ""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Soft lifecycle transition for a Nurse / Caregiver profile (ACTIVE, SUSPENDED, ARCHIVED, DELETED).
     * Never deletes bookings, attendance, documents, payroll, or audit logs.
     */
    suspend fun adminChangeCaregiverAccountStatus(
        nurse: CaregiverProfile,
        newStatus: String,
        reason: String
    ): Result<Unit> {
        val path = "caregiver_profiles/${nurse.userId}"
        return try {
            requireUid()
            val safeStatus = newStatus.takeIf { it in ProfileAccountStatus.all } ?: ProfileAccountStatus.ACTIVE
            val adminEmail = (auth.currentUser?.email ?: "admin").take(160)
            val safeReason = reason.trim().take(500)
            val isRestricted = safeStatus != ProfileAccountStatus.ACTIVE

            db.collection("caregiver_profiles").document(nurse.userId).update(
                mapOf(
                    "accountStatus" to safeStatus,
                    "suspended" to (safeStatus == ProfileAccountStatus.SUSPENDED),
                    "availableForDuty" to if (isRestricted) false else (nurse.verificationStatus == "VERIFIED" && nurse.availableForDuty),
                    "statusReason" to safeReason,
                    "statusUpdatedByEmail" to adminEmail,
                    "statusUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userProfileRef = db.collection("profiles").document(nurse.userId)
            if (userProfileRef.get().await().exists()) {
                userProfileRef.update(
                    mapOf(
                        "accountStatus" to safeStatus,
                        "statusReason" to safeReason,
                        "statusUpdatedByEmail" to adminEmail,
                        "statusUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val actionCode = when (safeStatus) {
                ProfileAccountStatus.SUSPENDED -> "NURSE_SUSPENDED"
                ProfileAccountStatus.ARCHIVED -> "NURSE_ARCHIVED"
                ProfileAccountStatus.DELETED -> "NURSE_SOFT_DELETED"
                else -> "NURSE_REACTIVATED"
            }
            sendNotification(
                targetUserId = nurse.userId,
                titleEn = "Account Status: $safeStatus",
                titleHi = "खाता स्थिति: $safeStatus",
                bodyEn = if (safeReason.isNotBlank()) safeReason else "Admin updated caregiver profile ${nurse.nurseCode} to $safeStatus.",
                bodyHi = if (safeReason.isNotBlank()) safeReason else "एडमिन ने नर्स प्रोफ़ाइल ${nurse.nurseCode} की स्थिति $safeStatus कर दी है।",
                category = "ACCOUNT"
            )
            writeAuditLog(
                actorRole = "ADMIN",
                action = actionCode,
                targetCollection = "caregiver_profiles",
                targetId = nurse.userId,
                summary = "Admin ($adminEmail) set nurse ${nurse.fullName} (${nurse.nurseCode}) to $safeStatus" +
                    if (safeReason.isNotBlank()) " — $safeReason" else ""
            )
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
        estimatedServiceAmount: Int,
        structuredLocation: com.example.data.model.StructuredServiceLocation? = null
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
                "houseNo" to structuredLocation?.houseNo?.take(80)?.takeIf { it.isNotEmpty() },
                "street" to structuredLocation?.street?.take(120)?.takeIf { it.isNotEmpty() },
                "area" to structuredLocation?.area?.take(120)?.takeIf { it.isNotEmpty() },
                "landmark" to structuredLocation?.landmark?.take(120)?.takeIf { it.isNotEmpty() },
                "city" to structuredLocation?.city?.take(80)?.takeIf { it.isNotEmpty() },
                "pinCode" to structuredLocation?.pinCode?.take(10)?.takeIf { it.isNotEmpty() },
                "locationSource" to structuredLocation?.locationSource?.take(20)?.takeIf { it.isNotEmpty() },
                "latitude" to structuredLocation?.latitude,
                "longitude" to structuredLocation?.longitude,
                "locationVerified" to (structuredLocation?.hasCoordinates() == true),
                "mapsLink" to mapsLink.trim().take(400).takeIf { it.isNotEmpty() },
                "startDate" to startDate.trim().take(40),
                "preferredShift" to preferredShift.trim().take(60),
                "dutyType" to if (preferredShift.contains("24", ignoreCase = true)) "24_HOURS" else "12_HOURS",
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
            val cleanRef = upiReference.trim().take(100)
            val cleanScreenshot = screenshotBase64.take(180_000)
            val cleanNotes = notes.trim().take(400)

            val validationError = com.example.data.util.UpiPaymentHelper.validatePaymentProofInput(
                paymentMethod = method,
                upiReference = cleanRef,
                hasScreenshot = cleanScreenshot.isNotBlank()
            )
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }

            val bookingDocRef = db.collection("bookings").document(bookingId)
            db.runTransaction { txn ->
                val snap = txn.get(bookingDocRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Booking record not found.")
                }
                val ownerUid = snap.getString("userId").orEmpty()
                if (ownerUid != uid) {
                    throw IllegalStateException("You are not authorized to submit payment for this booking.")
                }
                val bookingStatus = snap.getString("status").orEmpty()
                if (bookingStatus in setOf("CANCELLED", "REJECTED")) {
                    throw IllegalStateException("Payment cannot be submitted for a $bookingStatus booking.")
                }
                val existingPaymentStatus = snap.getString("paymentStatus").orEmpty()
                if (existingPaymentStatus == "PAID") {
                    throw IllegalStateException("This booking is already verified as PAID. Duplicate payment submission blocked.")
                }
                val existingUtr = snap.getString("upiReference").orEmpty().trim()
                if (
                    existingPaymentStatus == "PENDING_VERIFICATION" &&
                    method == "UPI" &&
                    cleanRef.isNotBlank() &&
                    existingUtr.equals(cleanRef, ignoreCase = true) &&
                    cleanScreenshot.isBlank()
                ) {
                    throw IllegalStateException("This UPI UTR ($cleanRef) is already submitted and awaiting Admin verification.")
                }

                // NEVER mark PAID from client side — always require trusted server/Admin verification
                val updates = mapOf<String, Any>(
                    "paymentMethod" to method,
                    "paymentStatus" to "PENDING_VERIFICATION",
                    "upiReference" to cleanRef,
                    "paymentScreenshotBase64" to cleanScreenshot,
                    "paymentNotes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                txn.update(bookingDocRef, updates)
            }.await()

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

            val finalAmt = if (booking.pricingVersion > 0L) {
                (serviceAmount - discount).coerceAtLeast(0) + booking.gstAmount.toInt() + additionalCharges.coerceAtLeast(0)
            } else {
                (serviceAmount + additionalCharges - discount).coerceAtLeast(0)
            }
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
            val normalizedAdminPhone = settings.adminPhoneE164.trim()
                .ifBlank { CompanyDefaults.INITIAL_TESTING_ADMIN_PHONE_E164 }
                .take(20)
            val qrUrl = settings.upiQrImageUrl.trim().take(1000)
            val qrStoragePath = settings.upiQrStoragePath.trim().take(300)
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
                    "adminPhoneE164" to normalizedAdminPhone,
                    "upiQrImageUrl" to qrUrl,
                    "upiQrStoragePath" to qrStoragePath,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("ADMIN", "SETTINGS_UPDATED", "company_settings", "main", "Updated company contact, UPI ID ${settings.upiId} & QR settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePaymentQr(
        currentSettings: CompanySettings,
        newQrImageUrl: String,
        newQrStoragePath: String
    ): Result<Unit> {
        return adminUpdateCompanySettings(
            currentSettings.copy(
                upiQrImageUrl = newQrImageUrl.trim(),
                upiQrStoragePath = newQrStoragePath.trim()
            )
        )
    }

    /**
     * Records an OTP-verified Admin phone number on `/admins/{uid}` and `/company_settings/main`.
     * Must only be invoked by an already-authorized Admin after Firebase Phone OTP verification succeeds.
     */
    suspend fun adminRecordLinkedPhone(e164Phone: String): Result<Unit> {
        val path = "admins"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            val adminRef = db.collection("admins").document(uid)
            val existingAdmin = adminRef.get().await()
            val createdAtValue = existingAdmin.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()

            adminRef.set(
                mapOf(
                    "email" to (user.email?.trim()?.takeIf { it.length >= 3 } ?: CompanyDefaults.EMAIL).take(160),
                    "displayName" to (user.displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Authorized Admin").take(120),
                    "phoneNumber" to e164Phone.trim().take(20),
                    "createdAt" to createdAtValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val settingsSnap = db.collection("company_settings").document("main").get().await()
            val currentSettings = if (settingsSnap.exists()) {
                settingsSnap.toObject(CompanySettings::class.java, estimate) ?: CompanySettings()
            } else {
                CompanySettings()
            }
            adminUpdateCompanySettings(currentSettings.copy(adminPhoneE164 = e164Phone.trim()))
            writeAuditLog(
                actorRole = "ADMIN",
                action = "ADMIN_PHONE_LINKED",
                targetCollection = "admins",
                targetId = uid,
                summary = "Authorized Admin linked/updated verified OTP phone ending in ${e164Phone.takeLast(4)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logInvoiceExport(
        actorRole: String,
        bookingId: String,
        bookingCode: String,
        actionType: String
    ) {
        writeAuditLog(
            actorRole = actorRole,
            action = actionType,
            targetCollection = "bookings",
            targetId = bookingId.ifBlank { bookingCode },
            summary = "Invoice PDF $actionType for booking $bookingCode"
        )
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

    // --- ADMIN WALLPAPER MANAGEMENT ---

    fun observeAllWallpapers(adminUid: String): Flow<List<AppWallpaper>> =
        db.collection("wallpapers")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppWallpaper::class.java, estimate)
                    .sortedWith(
                        compareBy<AppWallpaper> { it.sortOrder }
                            .thenBy { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "wallpapers", adminUid)

    /**
     * Real-time stream of active Admin-managed wallpapers for Patient and Nurse dashboards.
     * Filters active == true in the Firestore query to satisfy zero-trust security rules
     * and sorts in-memory by sortOrder without requiring a composite index.
     */
    fun observeActiveWallpapers(uid: String): Flow<List<AppWallpaper>> =
        db.collection("wallpapers")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppWallpaper::class.java, estimate)
                    .filter { it.active && it.imageUrl.isNotBlank() }
                    .sortedWith(
                        compareBy<AppWallpaper> { it.sortOrder }
                            .thenBy { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "wallpapers", uid)

    suspend fun adminCreateWallpaper(
        asset: UploadedWallpaperAsset,
        title: String,
        sortOrder: Int,
        active: Boolean = true
    ): Result<String> {
        var path = "wallpapers"
        return try {
            val uid = requireUid()
            val docRef = db.collection("wallpapers").document()
            path = docRef.path
            val safeTitle = title.trim().ifBlank { asset.fileName.substringBeforeLast('.') }.take(120)
            val clampedOrder = sortOrder.coerceIn(0, WallpaperConstraints.MAX_WALLPAPERS)
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "imageUrl" to asset.imageUrl.take(1000),
                    "storagePath" to asset.storagePath.take(300),
                    "fileName" to asset.fileName.take(180),
                    "fileSizeBytes" to asset.fileSizeBytes.coerceIn(1L, WallpaperConstraints.MAX_IMAGE_BYTES),
                    "sortOrder" to clampedOrder.toLong(),
                    "active" to active,
                    "uploadedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("ADMIN", "WALLPAPER_ADDED", "wallpapers", docRef.id, "Uploaded wallpaper '$safeTitle' (${asset.fileName})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReplaceWallpaper(
        existing: AppWallpaper,
        newAsset: UploadedWallpaperAsset,
        updatedTitle: String? = null
    ): Result<Unit> {
        val path = "wallpapers/${existing.id}"
        return try {
            requireUid()
            val safeTitle = (updatedTitle ?: existing.title)
                .trim()
                .ifBlank { newAsset.fileName.substringBeforeLast('.') }
                .take(120)
            db.collection("wallpapers").document(existing.id).update(
                mapOf(
                    "title" to safeTitle,
                    "imageUrl" to newAsset.imageUrl.take(1000),
                    "storagePath" to newAsset.storagePath.take(300),
                    "fileName" to newAsset.fileName.take(180),
                    "fileSizeBytes" to newAsset.fileSizeBytes.coerceIn(1L, WallpaperConstraints.MAX_IMAGE_BYTES),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (existing.storagePath.isNotBlank() && existing.storagePath != newAsset.storagePath) {
                WallpaperStorageHelper.deleteWallpaperFile(existing.storagePath)
            }
            writeAuditLog("ADMIN", "WALLPAPER_REPLACED", "wallpapers", existing.id, "Replaced wallpaper '$safeTitle' with ${newAsset.fileName}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleWallpaperActive(wallpaper: AppWallpaper, active: Boolean): Result<Unit> {
        val path = "wallpapers/${wallpaper.id}"
        return try {
            requireUid()
            db.collection("wallpapers").document(wallpaper.id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                "ADMIN",
                if (active) "WALLPAPER_ACTIVATED" else "WALLPAPER_DEACTIVATED",
                "wallpapers",
                wallpaper.id,
                "${if (active) "Activated" else "Deactivated"} wallpaper '${wallpaper.title}'"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReorderWallpapers(orderedWallpapers: List<AppWallpaper>): Result<Unit> {
        val path = "wallpapers/batch_reorder"
        return try {
            requireUid()
            val batch = db.batch()
            orderedWallpapers.forEachIndexed { index, wallpaper ->
                val ref = db.collection("wallpapers").document(wallpaper.id)
                batch.update(
                    ref,
                    mapOf(
                        "sortOrder" to index.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAuditLog("ADMIN", "WALLPAPER_REORDERED", "wallpapers", "order", "Reordered ${orderedWallpapers.size} wallpapers")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteWallpaper(
        wallpaper: AppWallpaper,
        remainingOrdered: List<AppWallpaper>
    ): Result<Unit> {
        val path = "wallpapers/${wallpaper.id}"
        return try {
            requireUid()
            db.collection("wallpapers").document(wallpaper.id).delete().await()
            if (wallpaper.storagePath.isNotBlank()) {
                WallpaperStorageHelper.deleteWallpaperFile(wallpaper.storagePath)
            }
            if (remainingOrdered.isNotEmpty()) {
                val batch = db.batch()
                remainingOrdered.forEachIndexed { idx, item ->
                    batch.update(
                        db.collection("wallpapers").document(item.id),
                        mapOf(
                            "sortOrder" to idx.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            writeAuditLog("ADMIN", "WALLPAPER_DELETED", "wallpapers", wallpaper.id, "Deleted wallpaper '${wallpaper.title}' (${wallpaper.fileName})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DYNAMIC SERVICE & PRICING MANAGEMENT ---

    fun generateNewServiceId(): String = db.collection("services").document().id

    fun observeAllServices(adminUid: String): Flow<List<HealthcareService>> =
        db.collection("services")
            .snapshots()
            .map { snap ->
                snap.toObjects(HealthcareService::class.java, estimate)
                    .sortedWith(
                        compareBy<HealthcareService> {
                            when (it.status) {
                                ServiceLifecycleStatus.PUBLISHED -> 0
                                ServiceLifecycleStatus.DRAFT -> 1
                                ServiceLifecycleStatus.INACTIVE -> 2
                                else -> 3
                            }
                        }.thenBy { it.name.lowercase(Locale.US) }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "services", adminUid)

    /**
     * Real-time stream of PUBLISHED & active services for Customer Portal.
     * Uses two equality filters matching Firestore security rules (no composite index required).
     */
    fun observePublishedServices(uid: String): Flow<List<HealthcareService>> =
        db.collection("services")
            .whereEqualTo("status", ServiceLifecycleStatus.PUBLISHED)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(HealthcareService::class.java, estimate)
                    .filter { it.isCustomerBookable() }
                    .sortedBy { it.name.lowercase(Locale.US) }
            }
            .logFirestoreErrors(OperationType.LIST, "services", uid)

    fun observeServicePriceHistory(adminUid: String): Flow<List<ServicePriceHistory>> =
        db.collection("service_price_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServicePriceHistory::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "service_price_history", adminUid)

    suspend fun adminSaveService(
        existing: HealthcareService?,
        draft: HealthcareService,
        targetServiceId: String,
        uploadedImage: UploadedServiceImageAsset?,
        changeReason: String
    ): Result<String> {
        val docId = existing?.id?.takeIf { it.isNotBlank() } ?: targetServiceId.ifBlank { generateNewServiceId() }
        val path = "services/$docId"
        return try {
            val uid = requireUid()
            val adminEmail = (auth.currentUser?.email?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.phoneNumber?.takeIf { it.isNotBlank() }
                ?: "admin").take(160)

            val resolvedImageUrl = uploadedImage?.imageUrl ?: draft.imageUrl.trim()
            val resolvedStoragePath = uploadedImage?.storagePath ?: draft.imageStoragePath.trim()
            val resolvedFileName = uploadedImage?.fileName ?: draft.imageFileName.trim()
            val resolvedFileSize = uploadedImage?.fileSizeBytes ?: draft.imageFileSizeBytes.coerceAtLeast(0L)

            val safeStatus = draft.status.takeIf { it in ServiceLifecycleStatus.all } ?: ServiceLifecycleStatus.DRAFT
            val safeActive = safeStatus == ServiceLifecycleStatus.PUBLISHED && draft.active

            val candidate = draft.copy(
                id = docId,
                name = draft.name.trim().take(100),
                description = draft.description.trim().take(1000),
                imageUrl = resolvedImageUrl.take(1000),
                imageStoragePath = resolvedStoragePath.take(300),
                imageFileName = resolvedFileName.take(180),
                imageFileSizeBytes = resolvedFileSize.coerceIn(0L, 5_242_880L),
                fixedPrice = if (draft.fixedEnabled) draft.fixedPrice.coerceIn(0L, 1_000_000L) else 0L,
                dailyPrice = if (draft.dailyEnabled) draft.dailyPrice.coerceIn(0L, 1_000_000L) else 0L,
                weeklyPrice = if (draft.weeklyEnabled) draft.weeklyPrice.coerceIn(0L, 1_000_000L) else 0L,
                monthlyPrice = if (draft.monthlyEnabled) draft.monthlyPrice.coerceIn(0L, 1_000_000L) else 0L,
                gstRatePercent = if (draft.gstApplicable) draft.gstRatePercent.coerceIn(0.0, 28.0) else 0.0,
                gstLabel = draft.gstLabel.trim().take(60),
                travelChargesIncluded = true,
                discountType = if (draft.discountEnabled && draft.discountType in setOf(DiscountType.PERCENTAGE, DiscountType.FLAT)) {
                    draft.discountType
                } else {
                    DiscountType.NONE
                },
                discountValue = if (draft.discountEnabled) draft.discountValue.coerceAtLeast(0.0) else 0.0,
                discountStartDate = if (draft.discountEnabled) draft.discountStartDate.trim().take(20) else "",
                discountEndDate = if (draft.discountEnabled) draft.discountEndDate.trim().take(20) else "",
                minBookingAmount = if (draft.discountEnabled) draft.minBookingAmount.coerceIn(0L, 1_000_000L) else 0L,
                maxDiscountAmount = if (draft.discountEnabled) draft.maxDiscountAmount.coerceIn(0L, 500_000L) else 0L,
                couponCode = if (draft.discountEnabled) draft.couponCode.trim().uppercase(Locale.US).take(40) else "",
                status = safeStatus,
                active = safeActive,
                currency = "INR"
            )

            val validationError = ServicePricingEngine.validateServiceDraft(
                service = candidate,
                hasPendingImage = false,
                requirePublishReady = safeStatus == ServiceLifecycleStatus.PUBLISHED || safeActive
            )
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }

            val serviceRef = db.collection("services").document(docId)
            val safeReason = changeReason.trim().take(300)

            if (existing == null) {
                val serviceCode = ValidationUtils.generateCode("SV")
                val payload = mapOf<String, Any>(
                    "serviceCode" to serviceCode,
                    "name" to candidate.name,
                    "description" to candidate.description,
                    "imageUrl" to candidate.imageUrl,
                    "imageStoragePath" to candidate.imageStoragePath,
                    "imageFileName" to candidate.imageFileName,
                    "imageFileSizeBytes" to candidate.imageFileSizeBytes,
                    "fixedEnabled" to candidate.fixedEnabled,
                    "fixedPrice" to candidate.fixedPrice,
                    "dailyEnabled" to candidate.dailyEnabled,
                    "dailyPrice" to candidate.dailyPrice,
                    "weeklyEnabled" to candidate.weeklyEnabled,
                    "weeklyPrice" to candidate.weeklyPrice,
                    "monthlyEnabled" to candidate.monthlyEnabled,
                    "monthlyPrice" to candidate.monthlyPrice,
                    "gstApplicable" to candidate.gstApplicable,
                    "gstRatePercent" to candidate.gstRatePercent,
                    "gstLabel" to candidate.gstLabel,
                    "travelChargesIncluded" to true,
                    "discountEnabled" to candidate.discountEnabled,
                    "discountType" to candidate.discountType,
                    "discountValue" to candidate.discountValue,
                    "discountStartDate" to candidate.discountStartDate,
                    "discountEndDate" to candidate.discountEndDate,
                    "minBookingAmount" to candidate.minBookingAmount,
                    "maxDiscountAmount" to candidate.maxDiscountAmount,
                    "couponCode" to candidate.couponCode,
                    "status" to candidate.status,
                    "active" to candidate.active,
                    "pricingVersion" to 1L,
                    "currency" to "INR",
                    "createdByUid" to uid,
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                serviceRef.set(payload).await()

                val historyRef = db.collection("service_price_history").document()
                historyRef.set(
                    mapOf<String, Any>(
                        "serviceId" to docId,
                        "serviceName" to candidate.name,
                        "oldPricingSummary" to "Initial service creation",
                        "newPricingSummary" to ServicePricingEngine.formatPricingSummary(candidate).take(300),
                        "oldFixedPrice" to 0L,
                        "oldDailyPrice" to 0L,
                        "oldWeeklyPrice" to 0L,
                        "oldMonthlyPrice" to 0L,
                        "newFixedPrice" to candidate.fixedPrice,
                        "newDailyPrice" to candidate.dailyPrice,
                        "newWeeklyPrice" to candidate.weeklyPrice,
                        "newMonthlyPrice" to candidate.monthlyPrice,
                        "oldGstRatePercent" to 0.0,
                        "newGstRatePercent" to candidate.gstRatePercent,
                        "oldDiscountSummary" to "No Offer",
                        "newDiscountSummary" to ServicePricingEngine.formatDiscountSummary(candidate).take(200),
                        "changedByAdminUid" to uid,
                        "changedByAdminEmail" to adminEmail,
                        "changeReason" to safeReason.ifBlank { "Created service ($safeStatus)" },
                        "pricingVersion" to 1L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                writeAuditLog(
                    "ADMIN",
                    "SERVICE_CREATED",
                    "services",
                    docId,
                    "Created service '${candidate.name}' ($serviceCode) as $safeStatus — ${ServicePricingEngine.formatPricingSummary(candidate)}"
                )
            } else {
                // Transaction ensures atomic pricingVersion increment & immutable price history log
                val newVersion = db.runTransaction { tx ->
                    val currentSnap = tx.get(serviceRef)
                    val current = currentSnap.toObject(HealthcareService::class.java)
                        ?: existing
                    val pricingChanged = ServicePricingEngine.hasPricingChanged(current, candidate)
                    val nextVersion = if (pricingChanged) current.pricingVersion.coerceAtLeast(1L) + 1L else current.pricingVersion.coerceAtLeast(1L)

                    tx.update(
                        serviceRef,
                        mapOf<String, Any>(
                            "name" to candidate.name,
                            "description" to candidate.description,
                            "imageUrl" to candidate.imageUrl,
                            "imageStoragePath" to candidate.imageStoragePath,
                            "imageFileName" to candidate.imageFileName,
                            "imageFileSizeBytes" to candidate.imageFileSizeBytes,
                            "fixedEnabled" to candidate.fixedEnabled,
                            "fixedPrice" to candidate.fixedPrice,
                            "dailyEnabled" to candidate.dailyEnabled,
                            "dailyPrice" to candidate.dailyPrice,
                            "weeklyEnabled" to candidate.weeklyEnabled,
                            "weeklyPrice" to candidate.weeklyPrice,
                            "monthlyEnabled" to candidate.monthlyEnabled,
                            "monthlyPrice" to candidate.monthlyPrice,
                            "gstApplicable" to candidate.gstApplicable,
                            "gstRatePercent" to candidate.gstRatePercent,
                            "gstLabel" to candidate.gstLabel,
                            "travelChargesIncluded" to true,
                            "discountEnabled" to candidate.discountEnabled,
                            "discountType" to candidate.discountType,
                            "discountValue" to candidate.discountValue,
                            "discountStartDate" to candidate.discountStartDate,
                            "discountEndDate" to candidate.discountEndDate,
                            "minBookingAmount" to candidate.minBookingAmount,
                            "maxDiscountAmount" to candidate.maxDiscountAmount,
                            "couponCode" to candidate.couponCode,
                            "status" to candidate.status,
                            "active" to candidate.active,
                            "pricingVersion" to nextVersion,
                            "currency" to "INR",
                            "updatedByUid" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    if (pricingChanged) {
                        val historyRef = db.collection("service_price_history").document()
                        tx.set(
                            historyRef,
                            mapOf<String, Any>(
                                "serviceId" to docId,
                                "serviceName" to candidate.name,
                                "oldPricingSummary" to ServicePricingEngine.formatPricingSummary(current).take(300),
                                "newPricingSummary" to ServicePricingEngine.formatPricingSummary(candidate).take(300),
                                "oldFixedPrice" to current.fixedPrice,
                                "oldDailyPrice" to current.dailyPrice,
                                "oldWeeklyPrice" to current.weeklyPrice,
                                "oldMonthlyPrice" to current.monthlyPrice,
                                "newFixedPrice" to candidate.fixedPrice,
                                "newDailyPrice" to candidate.dailyPrice,
                                "newWeeklyPrice" to candidate.weeklyPrice,
                                "newMonthlyPrice" to candidate.monthlyPrice,
                                "oldGstRatePercent" to current.gstRatePercent,
                                "newGstRatePercent" to candidate.gstRatePercent,
                                "oldDiscountSummary" to ServicePricingEngine.formatDiscountSummary(current).take(200),
                                "newDiscountSummary" to ServicePricingEngine.formatDiscountSummary(candidate).take(200),
                                "changedByAdminUid" to uid,
                                "changedByAdminEmail" to adminEmail,
                                "changeReason" to safeReason.ifBlank { "Updated pricing/GST/offer (v$nextVersion)" },
                                "pricingVersion" to nextVersion,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    nextVersion
                }.await()

                writeAuditLog(
                    "ADMIN",
                    "SERVICE_UPDATED",
                    "services",
                    docId,
                    "Updated service '${candidate.name}' (${existing.serviceCode}) v$newVersion [$safeStatus]"
                )
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existing == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminChangeServiceStatus(
        service: HealthcareService,
        newStatus: String,
        active: Boolean,
        reason: String = ""
    ): Result<Unit> {
        val path = "services/${service.id}"
        return try {
            val uid = requireUid()
            val safeStatus = newStatus.takeIf { it in ServiceLifecycleStatus.all } ?: ServiceLifecycleStatus.INACTIVE
            val safeActive = safeStatus == ServiceLifecycleStatus.PUBLISHED && active

            if (safeStatus == ServiceLifecycleStatus.PUBLISHED || safeActive) {
                val err = ServicePricingEngine.validateServiceDraft(
                    service = service.copy(status = safeStatus, active = safeActive),
                    hasPendingImage = false,
                    requirePublishReady = true
                )
                if (err != null) {
                    return Result.failure(IllegalArgumentException(err))
                }
            }

            db.collection("services").document(service.id).update(
                mapOf<String, Any>(
                    "status" to safeStatus,
                    "active" to safeActive,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val action = when (safeStatus) {
                ServiceLifecycleStatus.PUBLISHED -> if (service.status == ServiceLifecycleStatus.ARCHIVED) "SERVICE_RESTORED" else "SERVICE_PUBLISHED"
                ServiceLifecycleStatus.INACTIVE -> "SERVICE_DEACTIVATED"
                ServiceLifecycleStatus.ARCHIVED -> "SERVICE_ARCHIVED"
                else -> "SERVICE_DRAFTED"
            }
            writeAuditLog(
                "ADMIN",
                action,
                "services",
                service.id,
                "Set service '${service.name}' (${service.serviceCode}) -> $safeStatus (active=$safeActive)" +
                    if (reason.isNotBlank()) " — ${reason.trim().take(200)}" else ""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Creates a booking using the latest published Firestore service document and stores a complete,
     * immutable pricing snapshot (unit price, quantity, discount, taxable amount, exclusive GST,
     * travel included, final payable, pricingVersion) so future Admin changes never alter this booking.
     */
    suspend fun createDynamicBooking(
        patientProfile: PatientProfile,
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
        structuredLocation: com.example.data.model.StructuredServiceLocation? = null
    ): Result<String> {
        var path = "bookings"
        return try {
            val uid = requireUid()
            val serviceSnap = db.collection("services").document(serviceId).get().await()
            if (!serviceSnap.exists()) {
                return Result.failure(IllegalStateException("Selected service is no longer available."))
            }
            val liveService = serviceSnap.toObject(HealthcareService::class.java, estimate)
                ?: return Result.failure(IllegalStateException("Could not load selected service details."))
            if (!liveService.isCustomerBookable()) {
                return Result.failure(IllegalStateException("This service is currently inactive or archived and cannot be booked."))
            }

            val quote = ServicePricingEngine.calculateQuote(
                service = liveService,
                pricingModel = pricingModel,
                requestedQuantity = quantity,
                enteredCouponCode = couponCode
            ).getOrElse { return Result.failure(it) }

            val bookingCode = ValidationUtils.generateCode("BK")
            val docRef = db.collection("bookings").document()
            path = docRef.path

            val payload = mapOf<String, Any?>(
                "bookingCode" to bookingCode,
                "userId" to uid,
                "patientProfileId" to patientProfile.id,
                "patientName" to patientProfile.fullName.take(120),
                "patientMobile" to patientProfile.mobile.take(15),
                "serviceName" to quote.serviceName.take(100),
                "serviceAddress" to serviceAddress.trim().take(500),
                "houseNo" to structuredLocation?.houseNo?.take(80)?.takeIf { it.isNotEmpty() },
                "street" to structuredLocation?.street?.take(120)?.takeIf { it.isNotEmpty() },
                "area" to structuredLocation?.area?.take(120)?.takeIf { it.isNotEmpty() },
                "landmark" to structuredLocation?.landmark?.take(120)?.takeIf { it.isNotEmpty() },
                "city" to structuredLocation?.city?.take(80)?.takeIf { it.isNotEmpty() },
                "pinCode" to structuredLocation?.pinCode?.take(10)?.takeIf { it.isNotEmpty() },
                "locationSource" to structuredLocation?.locationSource?.take(20)?.takeIf { it.isNotEmpty() },
                "latitude" to structuredLocation?.latitude,
                "longitude" to structuredLocation?.longitude,
                "locationVerified" to (structuredLocation?.hasCoordinates() == true),
                "mapsLink" to mapsLink.trim().take(400).takeIf { it.isNotEmpty() },
                "startDate" to startDate.trim().take(40),
                "preferredShift" to preferredShift.trim().take(60),
                "dutyType" to if (preferredShift.contains("24", ignoreCase = true)) "24_HOURS" else "12_HOURS",
                "durationDays" to quote.effectiveDurationDays.coerceIn(1L, 365L),
                "medicalRequirements" to medicalRequirements.trim().take(600).takeIf { it.isNotEmpty() },
                "additionalInstructions" to additionalInstructions.trim().take(600).takeIf { it.isNotEmpty() },
                "status" to "PENDING",
                "assignedNurseUid" to "",
                "serviceAmount" to quote.originalServiceAmount,
                "additionalCharges" to 0L,
                "discount" to quote.discountAmount,
                "finalAmount" to quote.finalPayableAmount,
                "paymentMethod" to if (paymentMethod == "UPI") "UPI" else "CASH",
                "paymentStatus" to "UNPAID",
                // Immutable Dynamic Pricing Snapshot
                "serviceId" to liveService.id,
                "serviceImageUrl" to quote.serviceImageUrl.take(1000).takeIf { it.isNotEmpty() },
                "pricingModel" to quote.pricingModel.code,
                "unitPrice" to quote.unitPrice,
                "quantity" to quote.quantity,
                "originalServiceAmount" to quote.originalServiceAmount,
                "discountType" to quote.discountType,
                "discountValue" to quote.discountValue,
                "discountCouponCode" to quote.discountCouponCode.take(40).takeIf { it.isNotEmpty() },
                "taxableAmount" to quote.taxableAmount,
                "gstApplicable" to quote.gstApplicable,
                "gstRatePercent" to quote.gstRatePercent,
                "gstAmount" to quote.gstAmount,
                "travelChargesIncluded" to true,
                "currency" to quote.currency,
                "pricingVersion" to quote.pricingVersion,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            sendNotification(
                targetUserId = uid,
                titleEn = "Booking Received ($bookingCode)",
                titleHi = "बुकिंग प्राप्त हुई ($bookingCode)",
                bodyEn = "Your ${quote.serviceName} (${quote.pricingModel.labelEn}) request for ₹${quote.finalPayableAmount} is PENDING admin review.",
                bodyHi = "आपका ${quote.serviceName} (₹${quote.finalPayableAmount}) अनुरोध एडमिन समीक्षा के लिए PENDING है।",
                category = "BOOKING"
            )
            writeAuditLog(
                "PATIENT",
                "BOOKING_CREATED",
                "bookings",
                docRef.id,
                "Created booking $bookingCode (${quote.serviceName}, ${quote.pricingModel.code} × ${quote.quantity}, ₹${quote.finalPayableAmount}, v${quote.pricingVersion})"
            )
            Result.success(bookingCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
