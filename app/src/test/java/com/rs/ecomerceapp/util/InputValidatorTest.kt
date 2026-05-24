package com.rs.ecomerceapp.util

import org.junit.Assert.*
import org.junit.Test

class InputValidatorTest {

    // ── sanitize ────────────────────────────────────────────────────────────

    @Test fun `sanitize trims whitespace`() =
        assertEquals("hello", InputValidator.sanitize("  hello  "))

    @Test fun `sanitize strips HTML tags`() =
        assertEquals("bold text", InputValidator.sanitize("<b>bold</b> text"))

    @Test fun `sanitize strips script tags leaving inner text`() =
        assertEquals("alert('xss')", InputValidator.sanitize("<script>alert('xss')</script>"))

    // ── validateTitle ────────────────────────────────────────────────────────

    @Test fun `validateTitle null for valid input`() =
        assertNull(InputValidator.validateTitle("Nice jacket"))

    @Test fun `validateTitle error for blank`() =
        assertNotNull(InputValidator.validateTitle("   "))

    @Test fun `validateTitle error when over max length`() =
        assertNotNull(InputValidator.validateTitle("A".repeat(InputValidator.MAX_TITLE_LEN + 1)))

    // ── validateDescription ──────────────────────────────────────────────────

    @Test fun `validateDescription null for valid input`() =
        assertNull(InputValidator.validateDescription("Great condition."))

    @Test fun `validateDescription error for blank`() =
        assertNotNull(InputValidator.validateDescription(""))

    @Test fun `validateDescription error when over max length`() =
        assertNotNull(InputValidator.validateDescription("A".repeat(InputValidator.MAX_DESCRIPTION_LEN + 1)))

    // ── validatePrice ────────────────────────────────────────────────────────

    @Test fun `validatePrice null for valid price`() =
        assertNull(InputValidator.validatePrice("199.99"))

    @Test fun `validatePrice error for blank`() =
        assertNotNull(InputValidator.validatePrice(""))

    @Test fun `validatePrice error for non-numeric`() =
        assertNotNull(InputValidator.validatePrice("abc"))

    @Test fun `validatePrice error for zero`() =
        assertNotNull(InputValidator.validatePrice("0"))

    @Test fun `validatePrice error for negative`() =
        assertNotNull(InputValidator.validatePrice("-5.00"))

    @Test fun `validatePrice error when over max`() =
        assertNotNull(InputValidator.validatePrice((InputValidator.MAX_PRICE + 1).toString()))

    // ── isFormValid ──────────────────────────────────────────────────────────

    @Test fun `isFormValid true when all valid`() =
        assertTrue(InputValidator.isFormValid("Title", "Desc", "10.0", "Alice", "NY"))

    @Test fun `isFormValid false when title blank`() =
        assertFalse(InputValidator.isFormValid("", "Desc", "10.0", "Alice", "NY"))

    @Test fun `isFormValid false when price negative`() =
        assertFalse(InputValidator.isFormValid("Title", "Desc", "-1", "Alice", "NY"))
}