package com.example

import com.example.data.model.ValidationUtils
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
}
