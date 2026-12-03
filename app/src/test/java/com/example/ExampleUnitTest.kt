package com.example

import com.example.data.model.CompanyDefaults
import com.example.data.model.HealthcareCatalog
import com.example.data.model.ValidationUtils
import com.example.data.util.UpiPaymentHelper
import com.example.ui.components.calculateAgeFromIsoDate
import com.example.ui.components.matchesMobileQuery
import com.example.ui.components.normalizeMobileDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun mobileValidation_acceptsValidIndianNumbers() {
        assertTrue(ValidationUtils.isValidIndianMobile("8210540780"))
        assertTrue(ValidationUtils.isValidIndianMobile("+91 8210540780"))
        assertFalse(ValidationUtils.isValidIndianMobile("12345"))
    }

    @Test
    fun pinCodeValidation_requiresSixDigits() {
        assertTrue(ValidationUtils.isValidPinCode("834008"))
        assertFalse(ValidationUtils.isValidPinCode("83400"))
        assertFalse(ValidationUtils.isValidPinCode("ABCDEF"))
    }

    @Test
    fun govIdValidationAndMasking_protectsSensitiveNumbers() {
        assertEquals(null, ValidationUtils.validateGovernmentId("Aadhaar Card", "123456789012"))
        assertTrue(ValidationUtils.validateGovernmentId("Aadhaar Card", "12345") != null)
        assertEquals(null, ValidationUtils.validateGovernmentId("PAN Card", "ABCDE1234F"))

        val masked = ValidationUtils.maskGovernmentId("123456789012")
        assertTrue(masked.endsWith("9012"))
        assertFalse(masked.contains("12345678"))

        val hash1 = ValidationUtils.hashGovernmentId("Aadhaar Card", "123456789012")
        val hash2 = ValidationUtils.hashGovernmentId("Aadhaar Card", "123456789012")
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals("123456789012", hash1)
    }

    @Test
    fun generatedCodes_matchPrefixFormat() {
        val pt = ValidationUtils.generateCode("PT")
        val nr = ValidationUtils.generateCode("NR")
        val bk = ValidationUtils.generateCode("BK")
        assertTrue(pt.startsWith("HHH-PT-"))
        assertTrue(nr.startsWith("HHH-NR-"))
        assertTrue(bk.startsWith("HHH-BK-"))
    }

    @Test
    fun upiResponseParser_extractsStatusAndUtr() {
        val success = UpiPaymentHelper.parseUpiResponseString(
            "txnId=UPI123456&responseCode=00&ApprovalRefNo=412345678901&Status=SUCCESS&txnRef=HHH-BK-100001"
        )
        assertEquals("SUCCESS", success.status)
        assertEquals("412345678901", success.bestReference)

        val cancelled = UpiPaymentHelper.parseUpiResponseString("")
        assertEquals("CANCELLED", cancelled.status)
        assertEquals("", cancelled.bestReference)
    }

    @Test
    fun dropdownCatalogAndDobHelpers_workCorrectly() {
        assertEquals(0, HealthcareCatalog.parseExperienceYears("0 Years (Fresher)"))
        assertEquals(20, HealthcareCatalog.parseExperienceYears("20+ Years"))
        assertTrue(HealthcareCatalog.districtsForState("Jharkhand").contains("Ranchi"))
        val age = calculateAgeFromIsoDate("1995-05-15")
        assertTrue(age != null && age in 25..45)
    }

    @Test
    fun mobileLookupAndAdminEmails_workCorrectly() {
        assertEquals("8210540780", normalizeMobileDigits("+91 82105-40780"))
        assertTrue(matchesMobileQuery("821054", "+91 8210540780"))
        assertTrue(matchesMobileQuery("+918210540780", "8210540780"))
        assertFalse(matchesMobileQuery("99999", "8210540780"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("siddhubidh1@gmail.com"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("healthyhomehealthcare24@gmail.com"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("healthyhomehelathcare24@gmail.com"))
    }
}
