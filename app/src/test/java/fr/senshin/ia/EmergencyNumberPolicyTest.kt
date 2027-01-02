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


class EmergencyTriggerGateTest {
    @Test fun blocksOnlyNearSimultaneousDuplicateEvents() {
        val gate = EmergencyTriggerGate(2_500L)
        assertTrue(gate.accept(10_000L))
        assertFalse(gate.accept(11_000L))
        assertFalse(gate.accept(12_499L))
        assertTrue(gate.accept(12_500L))
    }

    @Test fun allowsRetryAfterProcessLocalDebounceWindow() {
        val gate = EmergencyTriggerGate(2_500L)
        assertTrue(gate.accept(100L))
        assertTrue(gate.accept(2_600L))
        assertTrue(gate.accept(5_100L))
    }
}
