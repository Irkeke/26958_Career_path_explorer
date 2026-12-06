package com.careerpathexplorer.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun email() {
        assertNull(Validators.email("student@example.com"))
        assertNull(Validators.email("  first.last+tag@school.ac.rw  "))
        assertEquals("Email is required", Validators.email("   "))
        assertNotNull(Validators.email("student@"))
        assertNotNull(Validators.email("student.example.com"))
        assertNotNull(Validators.email("a@b.c"))
    }

    @Test
    fun newPassword() {
        assertNull(Validators.newPassword("career2026"))
        assertEquals("Password is required", Validators.newPassword(""))
        assertNotNull(Validators.newPassword("abc12"))
        assertNotNull(Validators.newPassword("onlyletters"))
        assertNotNull(Validators.newPassword("12345678"))
    }

    @Test
    fun confirmPassword() {
        assertNull(Validators.confirmPassword("career2026", "career2026"))
        assertEquals("Passwords do not match", Validators.confirmPassword("career2026", "career2025"))
        assertEquals("Confirm your password", Validators.confirmPassword("career2026", ""))
    }

    @Test
    fun fullName() {
        assertNull(Validators.fullName("Aline Uwase"))
        assertNotNull(Validators.fullName(""))
        assertNotNull(Validators.fullName(" A "))
    }

    @Test
    fun comparisonNeedsTwoDifferentCareers() {
        assertNull(ComparisonRules.validate("software-developer", "data-analyst"))
        assertEquals("Choose two different careers", ComparisonRules.validate("nurse", "nurse"))
        assertEquals("Choose two careers to compare", ComparisonRules.validate("nurse", null))
        assertEquals("Choose two careers to compare", ComparisonRules.validate(null, null))
    }
}
