package fr.senshin.ia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactPhoneMatcherTest {
    @Test fun matchesFrenchMobileSavedNationallyAgainstInternationalCallNumber() {
        assertTrue(ContactPhoneMatcher.matches("+33658809600", "06 58 80 96 00"))
        assertTrue(ContactPhoneMatcher.matches("+33 6 58 80 96 00", "0658809600"))
        assertTrue(ContactPhoneMatcher.matches("0033 6 58 80 96 00", "06.58.80.96.00"))
    }
    @Test fun supportsFrenchNumbersSavedWithOptionalZeroAfterCountryCode() {
        assertTrue(ContactPhoneMatcher.matches("+33 (0)6 58 80 96 00", "06 58 80 96 00"))
    }
    @Test fun doesNotMatchDifferentOrEmptyNumbers() {
        assertFalse(ContactPhoneMatcher.matches("+33658809600", "06 58 80 96 01"))
        assertFalse(ContactPhoneMatcher.matches("", "06 58 80 96 00"))
    }
    @Test fun normalizesInternationalPrefixWithoutChangingNationalNumbers() {
        assertEquals("442071838750", ContactPhoneMatcher.normalize("+44 20 7183 8750"))
        assertEquals("0658809600", ContactPhoneMatcher.normalize("06 58 80 96 00"))
    }
}
