package fr.senshin.ia

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyNumberPolicyTest {
    @Test fun recognizesFrenchEmergencyNumbersAfterFormatting() {
        listOf("15", "17", "18", "112", "114", "115", "119", "191", "196", "197", "116 000", "116-117")
            .forEach { assertTrue("Should recognize $it", EmergencyNumberPolicy.isEmergency(it)) }
    }

    @Test fun doesNotClassifyOrdinaryNumbersAsEmergency() {
        assertFalse(EmergencyNumberPolicy.isEmergency("06 12 34 56 78"))
        assertFalse(EmergencyNumberPolicy.isEmergency("+33 6 12 34 56 78"))
        assertFalse(EmergencyNumberPolicy.isEmergency("1120"))
    }

    @Test fun refusesEmergencyNumbersAsPhysicalTestContacts() {
        assertFalse(EmergencyNumberPolicy.isValidPersonalTestNumber("112"))
        assertFalse(EmergencyNumberPolicy.isValidPersonalTestNumber("116 000"))
        assertTrue(EmergencyNumberPolicy.isValidPersonalTestNumber("06 12 34 56 78"))
    }

    @Test fun normalizesDialableCharactersOnly() {
        assertTrue(EmergencyNumberPolicy.normalize("+33 (0)6 12-34.56/78") == "+330612345678")
    }
}
