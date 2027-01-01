package fr.senshin.ia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmergencyVoiceRouterTest {
    @Test fun routesFirefightersBeforeContacts() {
        assertEquals("18", EmergencyVoiceRouter.resolve("appelle les pompiers")?.number)
        assertEquals("18", EmergencyVoiceRouter.resolve("Senshin appelle les sapeurs-pompiers")?.number)
        assertEquals("18", EmergencyVoiceRouter.resolve("appelle le 18 s'il te plaît")?.number)
    }

    @Test fun handlesFrenchRecognitionVariantsWithTrailingWords() {
        assertEquals("18", EmergencyVoiceRouter.resolve("appelle le pompier maintenant")?.number)
        assertEquals("18", EmergencyVoiceRouter.resolve("appelle un pompier vite")?.number)
        assertEquals("18", EmergencyVoiceRouter.resolve("appelle les sapeurs pompiers tout de suite")?.number)
        assertEquals("17", EmergencyVoiceRouter.resolve("appelle la police tout de suite")?.number)
        assertEquals("17", EmergencyVoiceRouter.resolve("appelle les gendarmes maintenant")?.number)
    }

    @Test fun routesPoliceAndGendarmerieToSeventeen() {
        assertEquals("17", EmergencyVoiceRouter.resolve("appelle les forces de l'ordre")?.number)
        assertEquals("17", EmergencyVoiceRouter.resolve("contacte la gendarmerie")?.number)
        assertEquals("17", EmergencyVoiceRouter.resolve("appelle la police nationale")?.number)
    }

    @Test fun routesSamuAndGeneralEmergencyNumbers() {
        assertEquals("15", EmergencyVoiceRouter.resolve("appelle le SAMU")?.number)
        assertEquals("115", EmergencyVoiceRouter.resolve("appelle le SAMU social")?.number)
        assertEquals("197", EmergencyVoiceRouter.resolve("appelle le 197")?.number)
        assertEquals("197", EmergencyVoiceRouter.resolve("197")?.number)
        assertEquals("197", EmergencyVoiceRouter.resolve("cent quatre-vingt-dix-sept")?.number)
        assertEquals("197", EmergencyVoiceRouter.resolve("appelle le numéro d'alerte attentat")?.number)
        assertEquals("116000", EmergencyVoiceRouter.resolve("appelle le 116 000")?.number)
        assertEquals("116000", EmergencyVoiceRouter.resolve("appelle les enfants disparus")?.number)
        assertEquals("116117", EmergencyVoiceRouter.resolve("appelle le 116 117")?.number)
        assertEquals("116117", EmergencyVoiceRouter.resolve("appelle le médecin de garde")?.number)
        assertEquals("112", EmergencyVoiceRouter.resolve("appelle les secours")?.number)
        assertEquals("112", EmergencyVoiceRouter.resolve("appelle le 112")?.number)
        assertEquals("114", EmergencyVoiceRouter.resolve("appelle le 114")?.number)
        assertEquals("115", EmergencyVoiceRouter.resolve("appelle le 115")?.number)
        assertEquals("119", EmergencyVoiceRouter.resolve("appelle le 119")?.number)
        assertEquals("191", EmergencyVoiceRouter.resolve("appelle le 191")?.number)
        assertEquals("196", EmergencyVoiceRouter.resolve("appelle le 196")?.number)
    }

    @Test fun doesNotRedirectMunicipalPoliceOrOrdinarySpeech() {
        assertNull(EmergencyVoiceRouter.resolve("appelle la police municipale"))
        assertNull(EmergencyVoiceRouter.resolve("j'ai vu les pompiers"))
        assertNull(EmergencyVoiceRouter.resolve("pompiers"))
        assertNull(EmergencyVoiceRouter.resolve("appelle Anna"))
    }
}
